/* Copyright (c) 2026 agvn.io — MIT License (see LICENSE). */
/* The C library functions libagvnfastdir.so stands in for (fast-dir.h); each goes on to the library's own. */
#define _GNU_SOURCE
#include "fast-dir.h"

#include <dlfcn.h>
#include <errno.h>
#include <fcntl.h>
#include <pthread.h>
#include <stdarg.h>
#include <stdio.h>
#include <sys/ioctl.h>
#include <unistd.h>

#define EXPORT __attribute__((visibility("default")))
#ifdef __BIONIC__
typedef int request_t;
#else
typedef unsigned long request_t;
#endif

static int (*r_open)(const char *, int, ...), (*r_open64)(const char *, int, ...), (*r___open_2)(const char *, int);
static int (*r_openat)(int, const char *, int, ...), (*r_openat64)(int, const char *, int, ...);
static int (*r___openat_2)(int, const char *, int), (*r_creat)(const char *, mode_t);
static int (*r_stat)(const char *, struct stat *), (*r_lstat)(const char *, struct stat *);
static int (*r_fstatat)(int, const char *, struct stat *, int), (*r_fstatfs)(int, struct statfs *);
static int (*r_ioctl)(int, request_t, ...), (*r_close)(int), (*r_dup2)(int, int), (*r_dup3)(int, int, int);
static int resolved;

static int getflags(int fd, int *flags) {
  return r_ioctl(fd, (request_t)FD_EXT2_GETFLAGS, flags);
}

#define REAL(name) (*(void **)&r_##name = dlsym(RTLD_NEXT, #name))
#define REAL_OR(name, other) (REAL(name) || (*(void **)&r_##name = (void *)r_##other))
static void resolve(void) {
  REAL(open), REAL_OR(open64, open), REAL(__open_2), REAL(openat), REAL_OR(openat64, openat), REAL(__openat_2);
  REAL(creat), REAL(stat), REAL(lstat), REAL(fstatat), REAL(fstatfs), REAL(ioctl), REAL(close), REAL(dup2), REAL(dup3);
  fd_real.open = r_open;
  fd_real.close = r_close;
  fd_real.fstatfs = r_fstatfs;
  fd_real.fstatat = r_fstatat;
  fd_real.ioctl_getflags = getflags;
  *(void **)&fd_real.fdopendir = dlsym(RTLD_NEXT, "fdopendir");
  *(void **)&fd_real.readdir = dlsym(RTLD_NEXT, "readdir");
  *(void **)&fd_real.closedir = dlsym(RTLD_NEXT, "closedir");
  __atomic_store_n(&resolved, 1, __ATOMIC_RELEASE);
}

/* No lock: whoever comes first, in whatever thread or signal handler, finds the same functions */
void fd_ready(void) {
  if (!__atomic_load_n(&resolved, __ATOMIC_ACQUIRE)) resolve();
}

/* As the library is loaded, before the program's own code and its threads */
__attribute__((constructor)) static void loaded(void) {
  fd_ready();
  fd_calls_ready();
  fd_init();
}
#define ready fd_ready

int fd_fail(int e) {
  if (!e) return 1;
  errno = e;
  return -1;
}
#define absent fd_fail

#ifdef __O_TMPFILE
#define TMPFILE_FLAG __O_TMPFILE
#else
#define TMPFILE_FLAG 0
#endif
#define MODE(flags) va_list ap; mode_t mode = 0; \
  if ((flags) & (O_CREAT | TMPFILE_FLAG)) { va_start(ap, flags); mode = va_arg(ap, int); va_end(ap); }

/* Opening a file a fresh list has (a log appended to) creates nothing: the lists stay */
static int known(int flags, const char *path) {
  return (flags & O_CREAT) && !(flags & O_EXCL) && fd_listed(path);
}

static int opened(int fd, int flags, const char *path, int was) {
  if (fd >= 0 && (flags & O_CREAT) && !was) fd_changed(path);
  if (fd >= 0 && !(flags & O_DIRECTORY)) fd_opened(path);
  return fd;
}

EXPORT int open(const char *path, int flags, ...) {
  MODE(flags);
  ready();
  int fd = flags & O_CREAT ? -2 : fd_dup_dir(path, flags), was = known(flags, path);
  return fd != -2 ? fd : opened(r_open(path, flags, mode), flags, path, was);
}

EXPORT int open64(const char *path, int flags, ...) {
  MODE(flags);
  ready();
  int fd = flags & O_CREAT ? -2 : fd_dup_dir(path, flags), was = known(flags, path);
  return fd != -2 ? fd : opened(r_open64(path, flags, mode), flags, path, was);
}

EXPORT int __open_2(const char *path, int flags) {
  ready();
  int fd = fd_dup_dir(path, flags);
  return fd != -2 ? fd : opened(r___open_2(path, flags), flags, path, 1);
}

static int at(const char *path, int flags, int was, int fd) {
  return opened(fd, flags, path && path[0] == '/' ? path : NULL, was);
}

EXPORT int openat(int dirfd, const char *path, int flags, ...) {
  MODE(flags);
  ready();
  int fd = flags & O_CREAT || !path || path[0] != '/' ? -2 : fd_dup_dir(path, flags), was = known(flags, path);
  return fd != -2 ? fd : at(path, flags, was, r_openat(dirfd, path, flags, mode));
}

EXPORT int openat64(int dirfd, const char *path, int flags, ...) {
  MODE(flags);
  ready();
  int fd = flags & O_CREAT || !path || path[0] != '/' ? -2 : fd_dup_dir(path, flags), was = known(flags, path);
  return fd != -2 ? fd : at(path, flags, was, r_openat64(dirfd, path, flags, mode));
}

EXPORT int __openat_2(int dirfd, const char *path, int flags) {
  ready();
  int fd = !path || path[0] != '/' ? -2 : fd_dup_dir(path, flags);
  return fd != -2 ? fd : at(path, flags, 1, r___openat_2(dirfd, path, flags));
}

EXPORT int creat(const char *path, mode_t mode) {
  ready();
  int was = known(O_CREAT, path);
  return opened(r_creat(path, mode), O_CREAT, path, was);
}

EXPORT int stat(const char *path, struct stat *st) {
  ready();
  int r = absent(fd_absent(path));
  return r < 0 ? r : r_stat(path, st);
}

EXPORT int lstat(const char *path, struct stat *st) {
  ready();
  int r = absent(fd_absent(path));
  return r < 0 ? r : r_lstat(path, st);
}

EXPORT int fstatat(int dirfd, const char *path, struct stat *st, int flags) {
  ready();
  int r = absent(path && path[0] == '/' ? fd_absent(path) : fd_tracked_absent(dirfd, path));
  return r < 0 ? r : r_fstatat(dirfd, path, st, flags);
}

EXPORT int stat64(const char *path, struct stat64 *st) { return stat(path, (struct stat *)st); }
EXPORT int lstat64(const char *path, struct stat64 *st) { return lstat(path, (struct stat *)st); }
EXPORT int fstatat64(int d, const char *p, struct stat64 *st, int f) { return fstatat(d, p, (struct stat *)st, f); }

EXPORT int fstatfs(int fd, struct statfs *out) {
  ready();
  return fd_tracked_statfs(fd, out) == 0 ? 0 : r_fstatfs(fd, out);
}

EXPORT int fstatfs64(int fd, struct statfs64 *out) { return fstatfs(fd, (struct statfs *)out); }

EXPORT int ioctl(int fd, request_t request, ...) {
  va_list ap;
  va_start(ap, request);
  void *arg = va_arg(ap, void *);
  va_end(ap);
  ready();
  if (fd_tracked(fd) && (unsigned)request == FD_VFAT_READDIR_BOTH) return absent(ENOTTY); /* as on any non-VFAT disk */
  if (fd_tracked(fd) && (unsigned)request == FD_EXT2_GETFLAGS && arg) {
    int flags, err, r = fd_tracked_getflags(fd, &flags, &err);
    if (r != -2) return r < 0 ? absent(err ? err : ENOTTY) : (*(int *)arg = flags, r);
  }
  return r_ioctl(fd, request, arg);
}

EXPORT int close(int fd) { ready(); fd_untrack(fd); return r_close(fd); }
EXPORT int dup2(int fd, int to) { ready(); if (fd != to) fd_untrack(to); return r_dup2(fd, to); }
EXPORT int dup3(int fd, int to, int flags) { ready(); fd_untrack(to); return r_dup3(fd, to, flags); }
