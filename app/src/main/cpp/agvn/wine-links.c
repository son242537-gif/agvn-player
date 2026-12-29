/* Copyright (c) 2026 agvn.io — MIT License (see LICENSE). */
/*
 * libagvnwinelinks.so, preloaded into Wine (LD_PRELOAD, AgvnWineLinks.java) for a Windows environment whose system32
 * and syswow64 hold links to Wine's own files instead of 450 MB of copies. A program must be able to change what it
 * finds there, as Windows lets it, and must never reach Wine's own file behind the link: every game's Wine reads it.
 *
 * Every file a Windows program opens is opened by the wineserver, with open(). It then asks realpath() for the name it
 * later deletes or renames, and that is the file behind the link: deleting system32\msvcp140.dll, as an installer does,
 * would take the DLL away from every environment (server/fd.c: open_fd, set_fd_name, inode_destroy; read in the
 * wineserver of Proton 9.0 as the app ships it, 29/12/2026, and Proton 10.0-4 calls the same functions). So here
 *   - an open for writing puts a copy in place of the link first, and opens that;
 *   - realpath() of a link gives the link's own path: deleting and renaming act on the link;
 *   - and whatever else would write, delete or rename one of Wine's own files is refused (EACCES), its mode kept.
 * Any other path goes straight through. No lock, no memory of its own: the answer is read from the disk each time.
 */
#define _GNU_SOURCE
#include <dlfcn.h>
#include <errno.h>
#include <fcntl.h>
#include <limits.h>
#include <stdarg.h>
#include <stdio.h>
#include <stdlib.h>
#include <string.h>
#include <sys/stat.h>
#include <sys/syscall.h>
#include <unistd.h>

#define EXPORT __attribute__((visibility("default")))
#define REAL(name) (r_##name ? r_##name : (*(void **)&r_##name = dlsym(RTLD_NEXT, #name), r_##name))

static int (*r_open)(const char *, int, ...), (*r_unlink)(const char *), (*r_fchmod)(int, mode_t);
static int (*r_rename)(const char *, const char *);
static char *(*r_realpath)(const char *, char *);

/* As the library is loaded, before the program's threads */
__attribute__((constructor)) static void loaded(void) {
  (void)REAL(open), (void)REAL(unlink), (void)REAL(fchmod), (void)REAL(rename), (void)REAL(realpath);
}

/* One of Wine's own files: .../lib/wine/<arch>-windows/<file> (AgvnWineLinks.wineFile says the same) */
static int wine_file(const char *path) {
  static const char dir[] = "/lib/wine/", end[] = "-windows";
  const char *at = path ? strstr(path, dir) : NULL;
  if (!at) return 0;
  at += sizeof(dir) - 1;
  const char *slash = strchr(at, '/');
  size_t n = sizeof(end) - 1;
  return slash && (size_t)(slash - at) > n && !strncmp(slash - n, end, n) && slash[1] && !strchr(slash + 1, '/');
}

/* path is a link to one of Wine's own files: to gets that file */
static int linked(const char *path, char to[PATH_MAX]) {
  ssize_t n = path ? readlink(path, to, PATH_MAX - 1) : -1;
  if (n <= 0) return 0;
  to[n] = 0;
  return wine_file(to);
}

static int refused(void) {
  errno = EACCES;
  return -1;
}

static int copy(int in, int out) {
  char buffer[65536];
  for (;;) {
    ssize_t n = read(in, buffer, sizeof(buffer));
    if (n < 0 && errno == EINTR) continue;
    if (n <= 0) return (int)n;
    for (ssize_t done = 0; done < n;) {
      ssize_t w = write(out, buffer + done, n - done);
      if (w < 0 && errno == EINTR) continue;
      if (w <= 0) return -1;
      done += w;
    }
  }
}

/* A copy of Wine's file in place of the link at path, whole or not at all; a link to nothing just goes */
static int own(const char *path, const char *wine) {
  char part[PATH_MAX];
  struct stat st;
  int n = snprintf(part, sizeof(part), "%s.agvn-%ld", path, (long)syscall(SYS_gettid));
  if (n < 0 || n >= (int)sizeof(part)) return refused();
  int in = REAL(open)(wine, O_RDONLY | O_CLOEXEC);
  if (in < 0) return errno == ENOENT ? REAL(unlink)(path) : refused();
  REAL(unlink)(part);
  int out = REAL(open)(part, O_WRONLY | O_CREAT | O_EXCL | O_CLOEXEC, 0600), bad = out < 0 || fstat(in, &st);
  if (!bad) {
    struct timespec times[2] = {st.st_atim, st.st_mtim};
    bad = copy(in, out) || REAL(fchmod)(out, (st.st_mode & 0777) | 0600) || futimens(out, times);
  }
  int why = errno;
  close(in);
  if (out >= 0 && close(out) && !bad) bad = 1, why = errno;
  if (!bad && REAL(rename)(part, path)) bad = 1, why = errno;
  if (!bad) return 0;
  REAL(unlink)(part);
  errno = why;
  return -1;
}

EXPORT int open(const char *path, int flags, ...) {
  mode_t mode = 0;
  if ((flags & O_CREAT) || (flags & O_TMPFILE) == O_TMPFILE) {
    va_list ap;
    va_start(ap, flags);
    mode = va_arg(ap, int);
    va_end(ap);
  }
  if (((flags & O_ACCMODE) != O_RDONLY || (flags & O_TRUNC)) && !(flags & O_DIRECTORY)) {
    char wine[PATH_MAX];
    if (wine_file(path)) return refused();
    if (!((flags & O_CREAT) && (flags & O_EXCL)) && linked(path, wine) && own(path, wine)) return -1;
  }
  return REAL(open)(path, flags, mode);
}

EXPORT char *realpath(const char *path, char *resolved) {
  char wine[PATH_MAX], dir[PATH_MAX];
  if (!linked(path, wine)) return REAL(realpath)(path, resolved);
  if (access(path, F_OK)) return NULL;
  const char *slash = strrchr(path, '/'), *name = slash ? slash + 1 : path;
  size_t n = slash ? (size_t)(slash - path) : 1;
  memcpy(dir, slash ? path : ".", n);
  dir[n] = 0;
  char out[PATH_MAX];
  if (!REAL(realpath)(n ? dir : "/", out)) return NULL;
  size_t at = strlen(out);
  if (at > 1) out[at++] = '/';
  if (at + strlen(name) >= PATH_MAX) {
    errno = ENAMETOOLONG;
    return NULL;
  }
  strcpy(out + at, name);
  return resolved ? strcpy(resolved, out) : strdup(out);
}

EXPORT int unlink(const char *path) {
  return wine_file(path) ? refused() : REAL(unlink)(path);
}

EXPORT int rename(const char *from, const char *to) {
  return wine_file(from) || wine_file(to) ? refused() : REAL(rename)(from, to);
}

/* Read-only, set through a link: the file behind it stays as it is, and the program is told it worked */
EXPORT int fchmod(int fd, mode_t mode) {
  char at[32], path[PATH_MAX];
  snprintf(at, sizeof(at), "/proc/self/fd/%d", fd);
  return linked(at, path) ? 0 : REAL(fchmod)(fd, mode);
}
