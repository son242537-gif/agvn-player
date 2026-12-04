/* Copyright (c) 2026 agvn.io — MIT License (see LICENSE). */
/* opendir on a folder libagvnfastdir.so keeps (fast-dir.h): a handle that reads its list, as readdir would read it. */
#define _GNU_SOURCE
#include "fast-dir.h"

#include <errno.h>
#include <fcntl.h>
#include <stddef.h>
#include <stdlib.h>
#include <string.h>
#include <unistd.h>

#define FAKES 64 /* open at once; more go to the disk */

typedef struct {
  int used, pos, fd;
  fd_names *names;
  char *path;
  struct dirent ent;
} fake_t;

static fake_t fakes[FAKES];

DIR *fd_opendir(const char *path, int *handled) {
  int err;
  *handled = 0;
  fd_names *n = fd_names_of(path, &err);
  if (!n) {
    if (err) *handled = 1, errno = err; /* the folder is not there, as its parent's list says */
    return NULL;
  }
  for (int i = 0; i < FAKES; i++) {
    fake_t *f = &fakes[i];
    int free_slot = 0;
    if (!__atomic_compare_exchange_n(&f->used, &free_slot, 1, 0, __ATOMIC_ACQ_REL, __ATOMIC_RELAXED)) continue;
    if (!(f->path = strdup(path))) { __atomic_store_n(&f->used, 0, __ATOMIC_RELEASE); break; }
    f->names = n;
    f->pos = 0;
    f->fd = -1;
    *handled = 1;
    return (DIR *)f;
  }
  fd_names_release(n);
  return NULL;
}

int fd_is_fake(DIR *d) {
  char *p = (char *)d, *start = (char *)fakes;
  return p >= start && p < start + sizeof fakes && (size_t)(p - start) % sizeof(fake_t) == 0;
}

struct dirent *fd_readdir(DIR *d) {
  fake_t *f = (fake_t *)d;
  if (f->pos >= f->names->count) return NULL;
  const char *name = f->names->names[f->pos];
  size_t n = strlen(name);
  memset(&f->ent, 0, offsetof(struct dirent, d_name));
  f->ent.d_ino = f->names->inos[f->pos];
  f->ent.d_off = f->pos + 1;
  f->ent.d_reclen = sizeof f->ent;
  f->ent.d_type = f->names->types[f->pos++];
  memcpy(f->ent.d_name, name, n < sizeof f->ent.d_name ? n + 1 : sizeof f->ent.d_name);
  f->ent.d_name[sizeof f->ent.d_name - 1] = 0;
  return &f->ent;
}

int fd_closedir(DIR *d) {
  fake_t *f = (fake_t *)d;
  if (f->fd >= 0) fd_real.close(f->fd);
  fd_names_release(f->names);
  free(f->path);
  f->names = NULL;
  f->path = NULL;
  __atomic_store_n(&f->used, 0, __ATOMIC_RELEASE);
  return 0;
}

/* The handle's own fd, opened on the disk when someone asks for it */
int fd_dirfd(DIR *d) {
  fake_t *f = (fake_t *)d;
  if (f->fd < 0) f->fd = fd_real.open(f->path, O_RDONLY | O_DIRECTORY | O_CLOEXEC);
  return f->fd;
}

long fd_telldir(DIR *d) {
  return ((fake_t *)d)->pos;
}

void fd_seekdir(DIR *d, long at) {
  fake_t *f = (fake_t *)d;
  f->pos = at < 0 ? 0 : at > f->names->count ? f->names->count : (int)at;
}
