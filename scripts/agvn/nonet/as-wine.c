/* Copyright (c) 2026 agvn.io — MIT License (see LICENSE). */
/*
 * Opens sockets where Wine does. "server <address>": as the wineserver, for a Windows program; then the same file runs
 * again as "game <address> <socket>", as Wine starts a program (WINESERVERSOCKET), with a socket the server made. With
 * libagvnnonetwork.so preloaded nothing may leave for <address>, and 127.0.0.1 must work. run-test.sh runs it.
 */
#include <arpa/inet.h>
#include <errno.h>
#include <fcntl.h>
#include <netdb.h>
#include <netinet/in.h>
#include <stdio.h>
#include <stdlib.h>
#include <string.h>
#include <sys/socket.h>
#include <sys/syscall.h>
#include <sys/wait.h>
#include <unistd.h>

static int failed;

static void check(const char *what, int ok) {
  printf("%-4s %s\n", ok ? "ok" : "FAIL", what);
  if (!ok) failed = 1;
}

static struct sockaddr_in at(const char *address, int port) {
  struct sockaddr_in a = {.sin_family = AF_INET, .sin_port = htons(port)};
  a.sin_addr.s_addr = inet_addr(address);
  return a;
}

static ssize_t to(int fd, struct sockaddr_in a) {
  struct iovec part = {"x", 1};
  struct msghdr m = {.msg_name = &a, .msg_namelen = sizeof(a), .msg_iov = &part, .msg_iovlen = 1};
  return sendmsg(fd, &m, 0);
}

static int own_port(int fd, struct sockaddr_in *a) {
  socklen_t n = sizeof(*a);
  return !getsockname(fd, (struct sockaddr *)a, &n);
}

static int gets(int fd) {
  char c = 0;
  return recv(fd, &c, 1, 0) == 1 && c == 'x';
}

static int as_game(const char *out, int fd) {
  struct sockaddr_in mine;
  puts("-- the game");
  check("no socket of its own", socket(AF_INET, SOCK_STREAM, 0) < 0 && errno == EACCES);
  check("... nor by the bare system call", syscall(SYS_socket, AF_INET6, SOCK_DGRAM, 0) < 0 && errno == EACCES);
  check("... nor a packet one", syscall(SYS_socket, AF_PACKET, SOCK_DGRAM, 0) < 0 && errno == EACCES);
  int local = socket(AF_UNIX, SOCK_STREAM, 0), pair[2];
  check("a local one, for the screen, the sound and Wine", local >= 0 && !socketpair(AF_UNIX, SOCK_STREAM, 0, pair));
  check("the server's socket sends nothing out", to(fd, at(out, 9)) < 0 && errno == ENETUNREACH);
  struct sockaddr_in none = at(out, 9);
  none.sin_family = AF_UNSPEC;
  check("... nor to an address without its kind", to(fd, none) < 0 && errno == ENETUNREACH);
  check("... and sends to the phone itself", own_port(fd, &mine) && to(fd, at("127.0.0.1", ntohs(mine.sin_port))) == 1 && gets(fd));
  pid_t child = fork();
  if (!child) _exit(syscall(SYS_socket, AF_INET, SOCK_STREAM, 0) < 0 && errno == EACCES ? 0 : 1);
  int status = 1;
  waitpid(child, &status, 0);
  check("a program it starts has none either", !status);
  return failed;
}

int main(int argc, char **argv) {
  setvbuf(stdout, NULL, _IONBF, 0);
  if (argc == 4) return as_game(argv[2], atoi(argv[3]));
  const char *out = argc > 2 ? argv[2] : "192.0.2.1";
  char device[16] = "", fd[12];
  socklen_t size = sizeof(device);
  puts("-- the server");
  int udp = socket(AF_INET, SOCK_DGRAM, 0), tcp = socket(AF_INET, SOCK_STREAM | SOCK_NONBLOCK, 0);
  check("sockets are made", udp >= 0 && tcp >= 0);
  getsockopt(udp, SOL_SOCKET, SO_BINDTODEVICE, device, &size);
  printf("     held to the phone itself by the kernel: %s\n", !strcmp(device, "lo") ? "yes" : "no");
  struct sockaddr_in a = at(out, 80), any = at("0.0.0.0", 0), got;
  check("no connection out", connect(tcp, (struct sockaddr *)&a, sizeof(a)) < 0 && errno == ENETUNREACH);
  check("... nor for UDP", connect(udp, (struct sockaddr *)&a, sizeof(a)) < 0 && errno == ENETUNREACH);
  struct sockaddr_in6 six = {.sin6_family = AF_INET6, .sin6_port = htons(80)};
  char mapped[64];
  snprintf(mapped, sizeof(mapped), "::ffff:%s", out);
  inet_pton(AF_INET6, mapped, &six.sin6_addr);
  int tcp6 = socket(AF_INET6, SOCK_STREAM | SOCK_NONBLOCK, 0);
  check("... nor written as IPv6", tcp6 < 0 || (connect(tcp6, (struct sockaddr *)&six, sizeof(six)) < 0 && errno == ENETUNREACH));
  int listens = socket(AF_INET, SOCK_STREAM, 0);
  check("a port for every address is the phone's own", !bind(listens, (struct sockaddr *)&any, sizeof(any))
      && own_port(listens, &got) && got.sin_addr.s_addr == htonl(INADDR_LOOPBACK));
  listen(listens, 1);
  int c = socket(AF_INET, SOCK_STREAM, 0);
  got.sin_addr.s_addr = htonl(INADDR_LOOPBACK);
  check("... and is reached there", !connect(c, (struct sockaddr *)&got, sizeof(got)) && accept(listens, NULL, NULL) >= 0);
  struct sockaddr none = {.sa_family = AF_UNSPEC};
  check("a UDP socket is let go", !connect(udp, &none, sizeof(none)));
  check("... and bound", !bind(udp, (struct sockaddr *)&any, sizeof(any)));
  snprintf(fd, sizeof(fd), "%d", udp);
  pid_t child = fork();
  if (!child) {
    setenv("WINESERVERSOCKET", "3", 1);
    execl("/proc/self/exe", "as-wine", "game", out, fd, NULL);
    _exit(127);
  }
  int status = 1;
  waitpid(child, &status, 0);
  if (status) failed = 1;
  puts(failed ? "FAIL" : "all passed");
  return failed;
}
