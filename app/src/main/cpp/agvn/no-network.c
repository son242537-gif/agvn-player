/* Copyright (c) 2026 agvn.io — MIT License (see LICENSE). */
/*
 * libagvnnonetwork.so, preloaded into Wine (LD_PRELOAD, AgvnNoNetwork.java) for a game the player keeps off the network.
 * Only the phone itself (127.0.0.1, ::1) answers: winhandler.exe talks to the app there, and some games to themselves.
 *
 * Where Wine's network is (imports of the .so files of Proton 9.0 and 10.0-4 as the app ships them, 29/12/2026):
 *   - every socket of a Windows program is made, bound and connected by the wineserver, a program of Wine's that runs no
 *     code of the game: the calls below let it reach the phone itself, and nothing else;
 *   - ntdll.so sends through that socket in the game's own process, to an address too (UDP): sendmsg() below looks at it.
 *     On Linux 5.7 and newer such a socket is also held to "lo" by the kernel, whatever the game does with it;
 *   - names, ping and films open sockets of their own in the game's process. Every program Wine starts gets a filter in
 *     the kernel (seccomp) that refuses it any but a local one. It needs no root, goes to the program's children too, and
 *     cannot be taken off. Names Android would look up for the program are off by ANDROID_DNS_MODE (AgvnNoNetwork).
 * It is no sandbox: the game runs as the app, and one written to break out of Wine could ask Android itself.
 */
#define _GNU_SOURCE
#include <dlfcn.h>
#include <errno.h>
#include <linux/audit.h>
#include <linux/filter.h>
#include <linux/seccomp.h>
#include <netinet/in.h>
#include <stddef.h>
#include <stdio.h>
#include <stdlib.h>
#include <string.h>
#include <sys/prctl.h>
#include <sys/socket.h>
#include <sys/syscall.h>
#include <unistd.h>

#if defined(__aarch64__)
#define ARCH AUDIT_ARCH_AARCH64
#else
#define ARCH AUDIT_ARCH_X86_64
#endif
#define IO_URING_SETUP 425
#define EXPORT __attribute__((visibility("default")))
#define REAL(name) (r_##name ? r_##name : (*(void **)&r_##name = dlsym(RTLD_NEXT, #name), r_##name))
#define LOAD(what) BPF_STMT(BPF_LD | BPF_W | BPF_ABS, offsetof(struct seccomp_data, what))
#define IF(value, yes, no) BPF_JUMP(BPF_JMP | BPF_JEQ | BPF_K, value, yes, no)
#define END(with) BPF_STMT(BPF_RET | BPF_K, with)

static int (*r_socket)(int, int, int), (*r_connect)(int, const struct sockaddr *, socklen_t);
static int (*r_bind)(int, const struct sockaddr *, socklen_t);
static ssize_t (*r_sendmsg)(int, const struct msghdr *, int);

/* Before the program's own code, and its only thread yet */
__attribute__((constructor)) static void seal(void) {
  if (!getenv("WINESERVERSOCKET")) return; /* the first Wine, which still has to start the wineserver, or that itself */
  int fd = (int)syscall(SYS_socket, AF_INET, SOCK_DGRAM | SOCK_CLOEXEC, 0);
  if (fd < 0 && errno == EACCES) return; /* the program that started this one was sealed */
  if (fd >= 0) close(fd);
  struct sock_filter filter[] = {
      LOAD(arch), IF(ARCH, 0, 5),
      LOAD(nr), IF(SYS_socket, 0, 4),
      LOAD(args[0]), IF(AF_UNIX, 3, 0), IF(AF_NETLINK, 2, 0),
      END(SECCOMP_RET_ERRNO | EACCES),
      IF(IO_URING_SETUP, 1, 0),
      END(SECCOMP_RET_ALLOW),
      END(SECCOMP_RET_ERRNO | ENOSYS),
  };
  struct sock_fprog program = {sizeof(filter) / sizeof(filter[0]), filter};
  if (prctl(PR_SET_NO_NEW_PRIVS, 1, 0, 0, 0) || prctl(PR_SET_SECCOMP, SECCOMP_MODE_FILTER, &program))
    fprintf(stderr, "agvn: no network, but without the kernel's filter: %s\n", strerror(errno));
}

/* An address that leaves the phone, or another program's way in. Disconnecting (AF_UNSPEC) is the caller's to allow. */
static int outside(const struct sockaddr *a, socklen_t size) {
  if (a->sa_family == AF_INET6) {
    const struct in6_addr *to = &((const struct sockaddr_in6 *)a)->sin6_addr;
    if (size < offsetof(struct sockaddr_in6, sin6_addr) + sizeof(*to)) return 1;
    return !IN6_IS_ADDR_LOOPBACK(to) && !(IN6_IS_ADDR_V4MAPPED(to) && to->s6_addr[12] == 127);
  }
  if (a->sa_family != AF_INET && a->sa_family != AF_UNSPEC) return 0;
  if (size < offsetof(struct sockaddr_in, sin_zero)) return 1;
  return ntohl(((const struct sockaddr_in *)a)->sin_addr.s_addr) >> 24 != 127;
}

static int refused(int why) {
  errno = why;
  return -1;
}

EXPORT int socket(int domain, int type, int protocol) {
  int fd = REAL(socket)(domain, type, protocol);
  int why = errno;
  if (fd >= 0 && (domain == AF_INET || domain == AF_INET6))
    setsockopt(fd, SOL_SOCKET, SO_BINDTODEVICE, "lo", 3); /* EPERM before Linux 5.7: then the calls below alone */
  errno = why;
  return fd;
}

EXPORT int connect(int fd, const struct sockaddr *to, socklen_t size) {
  if (to && size >= sizeof(to->sa_family) && to->sa_family != AF_UNSPEC && outside(to, size)) return refused(ENETUNREACH);
  return REAL(connect)(fd, to, size);
}

/* "Every address of the phone" becomes the phone itself; one of its own on the network is not there. */
EXPORT int bind(int fd, const struct sockaddr *at, socklen_t size) {
  if (at && size >= sizeof(struct sockaddr_in) && at->sa_family == AF_INET) {
    struct sockaddr_in own = *(const struct sockaddr_in *)at;
    if (own.sin_addr.s_addr == htonl(INADDR_ANY)) {
      own.sin_addr.s_addr = htonl(INADDR_LOOPBACK);
      return REAL(bind)(fd, (struct sockaddr *)&own, sizeof(own));
    }
  } else if (at && size >= sizeof(struct sockaddr_in6) && at->sa_family == AF_INET6) {
    struct sockaddr_in6 own = *(const struct sockaddr_in6 *)at;
    if (IN6_IS_ADDR_UNSPECIFIED(&own.sin6_addr)) {
      own.sin6_addr = in6addr_loopback;
      return REAL(bind)(fd, (struct sockaddr *)&own, sizeof(own));
    }
  }
  if (at && size >= sizeof(at->sa_family) && at->sa_family != AF_UNSPEC && outside(at, size)) return refused(EADDRNOTAVAIL);
  return REAL(bind)(fd, at, size);
}

EXPORT ssize_t sendmsg(int fd, const struct msghdr *m, int flags) {
  if (m && m->msg_name && m->msg_namelen >= sizeof(sa_family_t) && outside(m->msg_name, m->msg_namelen))
    return refused(ENETUNREACH);
  return REAL(sendmsg)(fd, m, flags);
}
