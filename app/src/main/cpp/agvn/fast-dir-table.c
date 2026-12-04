/* Copyright (c) 2026 agvn.io — MIT License (see LICENSE). */
/* The folders libagvnfastdir.so keeps (fast-dir.h), and the copies of their fds it gave out. */
#define _GNU_SOURCE
#include "fast-dir.h"

#include <errno.h>
#include <fcntl.h>
#include <limits.h>
#include <stdio.h>
#include <stdlib.h>
#include <string.h>
#include <unistd.h>

#define SLOTS 256 /* folders kept (each with its fd open); the table empties when three quarters are used */


static fd_dir dirs_[SLOTS];
fd_dir *fd_dirs = dirs_;
static int used;
static unsigned serials;
static uint64_t served, report = 10000;

static void empty(fd_dir *d) {
  if (d->fd >= 0) fd_real.close(d->fd);
  fd_names_release(d->names);
  d->fd = -1;
  d->names = NULL;
  d->valid = d->err = 0;
}

fd_dir *fd_slot(const char *path, size_t len, int add) {
  uint32_t h = 2166136261u;
  for (size_t i = 0; i < len; i++) h = (h ^ (unsigned char)path[i]) * 16777619u;
  if (add && used >= SLOTS * 3 / 4) {
    for (int i = 0; i < SLOTS; i++) if (dirs_[i].path) { empty(&dirs_[i]); free(dirs_[i].path); dirs_[i].path = NULL; }
    used = 0;
  }
  for (unsigned i = h % SLOTS;; i = (i + 1) % SLOTS) {
    fd_dir *d = &dirs_[i];
    if (d->path && d->len == len && !memcmp(d->path, path, len)) return d;
    if (d->path) continue;
    char *copy = add ? malloc(len + 1) : NULL;
    if (!copy) return NULL;
    memset(d, 0, sizeof *d); /* nothing of the folder that had the slot before */
    d->path = copy;
    memcpy(d->path, path, len);
    d->path[len] = 0;
    d->len = len;
    d->serial = FD_SERIAL(++serials) ? serials : ++serials;
    d->fuse = -1;
    d->fd = -1;
    used++;
    return d;
  }
}

int fd_fresh(const fd_dir *d) {
  return d->valid && d->gen == fd_gen_now() && fd_now_ns() - d->at < FD_TTL_NS;
}

/* Reads the folder anew: 0 kept (maybe as missing), -1 not kept */
static int list(fd_dir *d) {
  if (d->fuse == 0) return -1;
  uint64_t g = fd_gen_now(); /* before reading: a change made meanwhile makes the list stale */
  int64_t t = fd_now_ns();
  if (t - d->lists_at > FD_TTL_NS) d->lists = 0, d->lists_at = t;
  if (++d->lists > FD_BUSY_LISTS) { /* files there change all the time: a list would be stale before it helps */
    d->busy_until = t + FD_TTL_NS;
    empty(d);
    return -1;
  }
  empty(d);
  int fd = fd_real.open(d->path, O_RDONLY | O_DIRECTORY | O_CLOEXEC);
  if (fd < 0) {
    if (errno != ENOENT && errno != ENOTDIR) return -1;
    d->err = errno;
  } else {
    d->sfs_ok = fd_real.fstatfs(fd, &d->sfs) == 0;
    if (d->fuse < 0)
      d->fuse = fd_anyfs || (d->sfs_ok && (d->sfs.f_type == FD_FUSE_MAGIC || d->sfs.f_type == FD_SDCARDFS_MAGIC));
    if (!d->fuse || !(d->names = fd_read_names(fd, &d->foldy))) { fd_real.close(fd); return -1; }
    d->fd = fd;
  }
  d->gen = g;
  d->at = t;
  d->valid = 1;
  return 0;
}

/* The kept folder path[0..len), read anew when stale; its parent's list may tell it is missing without the disk */
fd_dir *fd_get(const char *path, size_t len, int depth) {
  if (!fd_in_scope(path, len)) return NULL;
  fd_dir *d = fd_slot(path, len, 0);
  if (d && (d->fuse == 0 || d->busy_until > fd_now_ns())) return NULL;
  if (d && fd_fresh(d)) return d;
  const char *slash = memrchr(path, '/', len);
  int missing = 0;
  fd_dir *p = NULL;
  if (depth < 16 && slash && slash > path) {
    size_t at = slash - path, n = len - at - 1;
    if (n && !fd_dots(slash + 1, n) && fd_ascii(slash + 1, n) && (p = fd_get(path, at, depth + 1))) {
      if (p->err) missing = ENOENT;
      else if (!p->foldy && !fd_has(p->names, slash + 1, n)) missing = ENOENT;
    }
  }
  uint64_t g = p ? p->gen : 0;
  int64_t t = p ? p->at : 0;
  if (!(d = fd_slot(path, len, 1))) return NULL; /* again: the parent's lookup may have emptied the table */
  if (missing) {
    empty(d);
    d->err = missing;
    d->gen = g;
    d->at = t;
    d->valid = 1;
    return d;
  }
  return list(d) ? NULL : d;
}

int fd_sure(const fd_dir *d, const char *name, size_t n) {
  if (d->err) return d->err == ENOTDIR ? ENOTDIR : ENOENT;
  return !d->foldy && !fd_has(d->names, name, n) ? ENOENT : 0;
}

static void count(const char *path) {
  if (++served < report) return;
  char line[PATH_MAX + 200];
  int n = snprintf(line, sizeof line, "[AGVN] Tra tệp: %llu lần tìm tệp không có trong thư mục game được trả lời từ danh"
                   " sách đã đọc, lần cuối: %s\n", (unsigned long long)served, path);
  if (n > 0) (void)!write(2, line, n < (int)sizeof line ? (size_t)n : sizeof line - 1);
  report *= 10;
}

int fd_absent(const char *path) {
  if (!path || path[0] != '/' || !fd_active()) return 0;
  size_t len = strnlen(path, PATH_MAX);
  const char *slash = strrchr(path, '/');
  size_t at = slash - path, n = len - at - 1;
  if (len >= PATH_MAX || !at || !n || fd_dots(slash + 1, n) || !fd_ascii(slash + 1, n) || !fd_in_scope(path, at)
      || fd_locked_here()) return 0;
  fd_lock();
  fd_dir *d = fd_get(path, at, 0);
  int e = d ? fd_sure(d, slash + 1, n) : 0;
  if (e) count(path);
  fd_unlock();
  return e;
}

int fd_listed(const char *path) {
  if (!path || path[0] != '/' || !fd_active()) return 0;
  size_t len = strnlen(path, PATH_MAX);
  const char *slash = strrchr(path, '/');
  size_t at = slash - path;
  if (len >= PATH_MAX || !at || !fd_in_scope(path, at) || fd_locked_here()) return 0;
  fd_lock();
  fd_dir *d = fd_slot(path, at, 0);
  int r = 0;
  for (int i = 0; d && fd_fresh(d) && !d->err && !r && i < d->names->count; i++) r = !strcmp(d->names->names[i], slash + 1);
  fd_unlock();
  return r;
}

fd_names *fd_names_of(const char *path, int *err) {
  *err = 0;
  if (!path || path[0] != '/' || !fd_active()) return NULL;
  size_t len = strnlen(path, PATH_MAX);
  if (len >= PATH_MAX || !fd_in_scope(path, len) || fd_locked_here()) return NULL;
  fd_lock();
  fd_dir *d = fd_get(path, len, 0);
  fd_names *n = d && !d->err ? d->names : NULL;
  if (d && d->err) *err = d->err;
  if (n) __atomic_add_fetch(&n->refs, 1, __ATOMIC_ACQ_REL);
  fd_unlock();
  return n;
}
