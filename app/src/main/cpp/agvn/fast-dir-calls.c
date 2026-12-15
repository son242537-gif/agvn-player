/* Copyright (c) 2026 agvn.io — MIT License (see LICENSE). */
/* The directory and change calls libagvnfastdir.so stands in for (fast-dir.h); each goes on to the library's own. */
#define _GNU_SOURCE
#include "fast-dir.h"

#include <dlfcn.h>
#include <errno.h>
#include <pthread.h>
#include <unistd.h>

#define EXPORT __attribute__((visibility("default")))

static DIR *(*r_opendir)(const char *);
static struct dirent *(*r_readdir)(DIR *);
static int (*r_readdir_r)(DIR *, struct dirent *, struct dirent **), (*r_closedir)(DIR *), (*r_dirfd)(DIR *);
static long (*r_telldir)(DIR *);
static void (*r_seekdir)(DIR *, long), (*r_rewinddir)(DIR *);
static int (*r_mkdir)(const char *, mode_t), (*r_mkdirat)(int, const char *, mode_t), (*r_rmdir)(const char *);
static int (*r_unlink)(const char *), (*r_unlinkat)(int, const char *, int), (*r_rename)(const char *, const char *);
static int (*r_renameat)(int, const char *, int, const char *);
static int (*r_renameat2)(int, const char *, int, const char *, unsigned);
static int (*r_link)(const char *, const char *), (*r_linkat)(int, const char *, int, const char *, int);
static int (*r_symlink)(const char *, const char *), (*r_symlinkat)(const char *, int, const char *);
static int resolved;

#define REAL(name) (*(void **)&r_##name = dlsym(RTLD_NEXT, #name))
static void resolve(void) {
  REAL(opendir), REAL(readdir), REAL(readdir_r), REAL(closedir), REAL(dirfd), REAL(telldir), REAL(seekdir);
  REAL(rewinddir), REAL(mkdir), REAL(mkdirat), REAL(rmdir), REAL(unlink), REAL(unlinkat), REAL(rename);
  REAL(renameat), REAL(renameat2), REAL(link), REAL(linkat), REAL(symlink), REAL(symlinkat);
  fd_ready();
  __atomic_store_n(&resolved, 1, __ATOMIC_RELEASE);
}

void fd_calls_ready(void) { /* no lock, as fd_ready */
  if (!__atomic_load_n(&resolved, __ATOMIC_ACQUIRE)) resolve();
}
#define ready fd_calls_ready

EXPORT DIR *opendir(const char *path) {
  int handled;
  ready();
  DIR *d = fd_opendir(path, &handled);
  return handled ? d : r_opendir(path);
}

EXPORT struct dirent *readdir(DIR *d) { ready(); return fd_is_fake(d) ? fd_readdir(d) : r_readdir(d); }
EXPORT struct dirent64 *readdir64(DIR *d) { return (struct dirent64 *)readdir(d); }
EXPORT int closedir(DIR *d) { ready(); return fd_is_fake(d) ? fd_closedir(d) : r_closedir(d); }
EXPORT int dirfd(DIR *d) { ready(); return fd_is_fake(d) ? fd_dirfd(d) : r_dirfd(d); }
EXPORT long telldir(DIR *d) { ready(); return fd_is_fake(d) ? fd_telldir(d) : r_telldir(d); }
EXPORT void seekdir(DIR *d, long to) { ready(); if (fd_is_fake(d)) fd_seekdir(d, to); else r_seekdir(d, to); }
EXPORT void rewinddir(DIR *d) { ready(); if (fd_is_fake(d)) fd_seekdir(d, 0); else r_rewinddir(d); }

EXPORT int readdir_r(DIR *d, struct dirent *entry, struct dirent **result) {
  ready();
  if (!fd_is_fake(d)) return r_readdir_r(d, entry, result);
  struct dirent *e = fd_readdir(d);
  if (e) *entry = *e;
  *result = e ? entry : NULL;
  return 0;
}

EXPORT int readdir64_r(DIR *d, struct dirent64 *entry, struct dirent64 **result) {
  return readdir_r(d, (struct dirent *)entry, (struct dirent **)result);
}

/* Changes: the lists made before them are read anew, in every process */
static int changed(int r, const char *path) {
  if (r == 0) fd_changed(path);
  return r;
}
#define CHANGED(r, path) changed(r, path)
#define REL(path) ((path) && (path)[0] == '/' ? (path) : NULL)
EXPORT int mkdir(const char *p, mode_t m) { ready(); return CHANGED(r_mkdir(p, m), p); }
EXPORT int mkdirat(int d, const char *p, mode_t m) { ready(); return CHANGED(r_mkdirat(d, p, m), REL(p)); }
EXPORT int rmdir(const char *p) { ready(); return CHANGED(r_rmdir(p), p); }
EXPORT int unlink(const char *p) { ready(); return CHANGED(r_unlink(p), p); }
EXPORT int unlinkat(int d, const char *p, int f) { ready(); return CHANGED(r_unlinkat(d, p, f), REL(p)); }
EXPORT int link(const char *a, const char *b) { ready(); return CHANGED(r_link(a, b), b); }
EXPORT int symlink(const char *a, const char *b) { ready(); return CHANGED(r_symlink(a, b), b); }
EXPORT int symlinkat(const char *a, int d, const char *b) { ready(); return CHANGED(r_symlinkat(a, d, b), REL(b)); }

EXPORT int linkat(int da, const char *a, int db, const char *b, int f) {
  ready();
  return CHANGED(r_linkat(da, a, db, b, f), REL(b));
}

EXPORT int rename(const char *a, const char *b) {
  ready();
  int r = r_rename(a, b);
  if (!r) fd_changed(a), fd_changed(b);
  return r;
}

EXPORT int renameat(int da, const char *a, int db, const char *b) {
  ready();
  int r = r_renameat(da, a, db, b);
  if (!r) fd_changed(REL(a)), fd_changed(REL(b));
  return r;
}

EXPORT int renameat2(int da, const char *a, int db, const char *b, unsigned flags) {
  ready();
  if (!r_renameat2) return fd_fail(ENOSYS);
  int r = r_renameat2(da, a, db, b, flags);
  if (!r) fd_changed(REL(a)), fd_changed(REL(b));
  return r;
}
