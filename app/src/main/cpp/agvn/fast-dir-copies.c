/* Copyright (c) 2026 agvn.io — MIT License (see LICENSE). */
/* Copies (dup) of the folder fds libagvnfastdir.so keeps (fast-dir.h): what a folder's case rules, statfs and names
 * are, answered from its list. */
#define _GNU_SOURCE
#include "fast-dir.h"

#include <errno.h>
#include <fcntl.h>
#include <limits.h>
#include <string.h>

#define TRACK 4096 /* copies known by fd number */

static uint32_t tracked[TRACK]; /* FD_SERIAL(serial) << 9 | slot */

/* Only Wine's own two opens of a folder to look a name up (find_file_in_dir: O_DIRECTORY alone, for the VFAT ioctl;
 * get_dir_case_sensitivity: O_NONBLOCK alone), which never read from it: a copy shares where reading has got to. */
int fd_dup_dir(const char *path, int flags) {
  if (!path || path[0] != '/' || (flags != O_DIRECTORY && flags != O_NONBLOCK) || !fd_active()) return -2;
  size_t len = strnlen(path, PATH_MAX);
  if (len >= PATH_MAX || !fd_in_scope(path, len) || fd_locked_here()) return -2;
  fd_lock();
  fd_dir *d = fd_slot(path, len, 0);
  int fd = d && fd_fresh(d) && !d->err && d->fd >= 0 ? fcntl(d->fd, F_DUPFD, 0) : -1;
  if (fd >= 0 && fd < TRACK) __atomic_store_n(&tracked[fd], FD_SERIAL(d->serial) << 9 | (uint32_t)(d - fd_dirs), __ATOMIC_RELEASE);
  fd_unlock();
  return fd >= 0 ? fd : -2;
}

int fd_tracked(int fd) {
  return fd >= 0 && fd < TRACK && __atomic_load_n(&tracked[fd], __ATOMIC_ACQUIRE);
}

void fd_untrack(int fd) {
  if (fd >= 0 && fd < TRACK) __atomic_store_n(&tracked[fd], 0, __ATOMIC_RELEASE);
}

/* The folder a copy came from, read anew when stale; NULL when it is gone (the copy goes to the disk then) */
static fd_dir *of(int fd) {
  uint32_t v = __atomic_load_n(&tracked[fd], __ATOMIC_ACQUIRE);
  fd_dir *d = &fd_dirs[v & 511]; /* 9 bits: SLOTS is at most 512 */
  if (!v || !d->path || FD_SERIAL(d->serial) != v >> 9) { fd_untrack(fd); return NULL; }
  if (fd_fresh(d)) return d->err ? NULL : d;
  char path[PATH_MAX];
  memcpy(path, d->path, d->len + 1);
  d = fd_get(path, strlen(path), 0);
  return d && !d->err ? d : NULL;
}

int fd_tracked_absent(int fd, const char *name) {
  size_t n = name ? strnlen(name, NAME_MAX + 1) : 0;
  if (!fd_tracked(fd) || !n || n > NAME_MAX || strchr(name, '/') || fd_dots(name, n) || !fd_ascii(name, n)
      || fd_locked_here()) return 0;
  fd_lock();
  fd_dir *d = of(fd);
  int e = d ? fd_sure(d, name, n) : 0;
  fd_unlock();
  return e;
}

int fd_tracked_statfs(int fd, struct statfs *out) {
  if (!fd_tracked(fd) || fd_locked_here()) return -2;
  fd_lock();
  fd_dir *d = of(fd);
  int r = d && d->sfs_ok ? (*out = d->sfs, 0) : -2;
  fd_unlock();
  return r;
}

int fd_tracked_getflags(int fd, int *flags, int *err) {
  if (!fd_tracked(fd) || fd_locked_here()) return -2;
  fd_lock();
  fd_dir *d = of(fd);
  if (d && !d->flags_done) {
    errno = 0;
    d->flags_ret = fd_real.ioctl_getflags(fd, &d->flags_val);
    d->flags_err = errno;
    d->flags_done = 1;
  }
  int r = d ? d->flags_ret : -2;
  if (d) *flags = d->flags_val, *err = d->flags_err;
  fd_unlock();
  return r;
}
