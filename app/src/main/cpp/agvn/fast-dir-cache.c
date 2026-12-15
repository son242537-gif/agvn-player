/* Copyright (c) 2026 agvn.io — MIT License (see LICENSE). */
/* The folders' lists of libagvnfastdir.so (fast-dir.h): which name a folder has, kept 1 s or until a change. */
#define _GNU_SOURCE
#include "fast-dir.h"

#include <errno.h>
#include <fcntl.h>
#include <pthread.h>
#include <stdio.h>
#include <stdlib.h>
#include <string.h>
#include <sys/mman.h>
#include <sys/stat.h>
#include <time.h>
#include <unistd.h>

#define PREFIXES 16

fd_real_t fd_real;
int fd_anyfs;
static char *prefix[PREFIXES];
static size_t prefix_len[PREFIXES];
static int prefixes, active;
static volatile uint64_t *gen, *opens;
static pthread_mutex_t mutex = PTHREAD_MUTEX_INITIALIZER;
static int inited, fork_got;

/* fork: the lock is tried, never waited for. With it, the child's lists are whole and it goes on as its parent.
 * Without it another thread was changing them: the child, where that thread is not, has the library off. */
static void fork_before(void) {
  fork_got = pthread_mutex_trylock(&mutex) == 0;
}

static void fork_parent(void) {
  if (fork_got) pthread_mutex_unlock(&mutex);
}

static void fork_child(void) {
  if (!fork_got) __atomic_store_n(&active, 0, __ATOMIC_RELEASE);
  pthread_mutex_init(&mutex, NULL);
}

void fd_init(void) {
  if (inited) return; /* from the constructor only: one thread */
  inited = 1;
  const char *list = getenv("AGVN_FASTDIR"), *at = getenv("AGVN_FASTDIR_GEN");
  if (!list || !*list || !strcmp(list, "0") || !at || !*at) return;
  for (const char *p = list; *p && prefixes < PREFIXES;) {
    const char *end = strchr(p, '|');
    size_t n = end ? (size_t)(end - p) : strlen(p);
    if (n > 1 && p[0] == '/' && (prefix[prefixes] = malloc(n + 2))) {
      memcpy(prefix[prefixes], p, n);
      if (p[n - 1] != '/') prefix[prefixes][n++] = '/';
      prefix[prefixes][n] = 0;
      prefix_len[prefixes++] = n;
    }
    p += end ? n + 1 : n;
  }
  int fd = fd_real.open(at, O_RDWR | O_CLOEXEC);
  if (fd < 0) return;
  struct stat st;
  /* the second counter, files opened, only in a file the app made long enough for it (AgvnFastDir.java) */
  int two = fstat(fd, &st) == 0 && st.st_size >= (off_t)(2 * sizeof(uint64_t));
  void *map = mmap(NULL, (two ? 2 : 1) * sizeof(uint64_t), PROT_READ | PROT_WRITE, MAP_SHARED, fd, 0);
  fd_real.close(fd);
  if (map == MAP_FAILED) return;
  gen = map;
  if (two) opens = (uint64_t *)map + 1;
  if (pthread_atfork(fork_before, fork_parent, fork_child)) return;
  fd_anyfs = getenv("AGVN_FASTDIR_ANYFS") && !strcmp(getenv("AGVN_FASTDIR_ANYFS"), "1"); /* tests on a PC's disk */
  __atomic_store_n(&active, prefixes > 0, __ATOMIC_RELEASE);
}

int fd_active(void) {
  return __atomic_load_n(&active, __ATOMIC_ACQUIRE);
}

int fd_trylock(void) {
  return pthread_mutex_trylock(&mutex) == 0;
}

void fd_unlock(void) {
  pthread_mutex_unlock(&mutex);
}

int64_t fd_now_ns(void) {
  struct timespec t;
  clock_gettime(CLOCK_MONOTONIC, &t);
  return (int64_t)t.tv_sec * 1000000000LL + t.tv_nsec;
}

void fd_opened(const char *path) {
  if (fd_active() && opens && path && path[0] == '/' && fd_in_scope(path, strlen(path)))
    __atomic_add_fetch(opens, 1, __ATOMIC_RELAXED);
}

uint64_t fd_gen_now(void) {
  return __atomic_load_n(gen, __ATOMIC_ACQUIRE);
}

int fd_in_scope(const char *path, size_t len) {
  for (int i = 0; i < prefixes; i++) {
    size_t n = prefix_len[i];
    if (len >= n ? !memcmp(path, prefix[i], n) : len == n - 1 && !memcmp(path, prefix[i], len)) return 1;
  }
  return 0;
}

void fd_changed(const char *path) {
  if (fd_active() && (!path || path[0] != '/' || fd_in_scope(path, strlen(path))))
    __atomic_add_fetch(gen, 1, __ATOMIC_SEQ_CST);
}

int fd_ascii(const char *s, size_t n) {
  for (size_t i = 0; i < n; i++) if ((unsigned char)s[i] >= 0x80) return 0;
  return 1;
}

int fd_dots(const char *s, size_t n) {
  return (n == 1 && s[0] == '.') || (n == 2 && s[0] == '.' && s[1] == '.');
}

/* ß ẞ ſ K and the ﬀ-ﬆ ligatures fold into ASCII letters: with one in the folder, a miss is not sure */
static int folds(const char *s) {
  return strstr(s, "\xC3\x9F") || strstr(s, "\xE1\xBA\x9E") || strstr(s, "\xC5\xBF") || strstr(s, "\xE2\x84\xAA")
      || strstr(s, "\xEF\xAC\x80") || strstr(s, "\xEF\xAC\x81") || strstr(s, "\xEF\xAC\x82") || strstr(s, "\xEF\xAC\x83")
      || strstr(s, "\xEF\xAC\x84") || strstr(s, "\xEF\xAC\x85") || strstr(s, "\xEF\xAC\x86");
}

static unsigned char lower(unsigned char c) {
  return c >= 'A' && c <= 'Z' ? c + 32 : c;
}

int fd_has(const fd_names *n, const char *name, size_t len) {
  for (int i = 0; i < n->count; i++) {
    const char *e = n->names[i];
    size_t k = 0;
    while (k < len && e[k] && lower(e[k]) == lower(name[k])) k++;
    if (k == len && !e[len]) return 1;
  }
  return 0;
}

void fd_names_release(fd_names *n) {
  if (!n || __atomic_sub_fetch(&n->refs, 1, __ATOMIC_ACQ_REL)) return;
  for (int i = 0; i < n->count; i++) free(n->names[i]);
  free(n->names);
  free(n->inos);
  free(n->types);
  free(n);
}

/* Every entry of the open folder fd; NULL when it could not be read whole */
fd_names *fd_read_names(int fd, int *foldy) {
  int copy = fcntl(fd, F_DUPFD_CLOEXEC, 0);
  DIR *dir = copy < 0 ? NULL : fd_real.fdopendir(copy);
  fd_names *n = dir ? calloc(1, sizeof *n) : NULL;
  int cap = 0, ok = n != NULL;
  if (!dir && copy >= 0) fd_real.close(copy);
  if (!n) return NULL;
  n->refs = 1;
  *foldy = 0;
  errno = 0;
  for (struct dirent *de; ok && (de = fd_real.readdir(dir));) {
    if (n->count == cap) {
      cap = cap ? cap * 2 : 64;
      char **names = realloc(n->names, cap * sizeof *names);
      uint64_t *inos = names ? realloc(n->inos, cap * sizeof *inos) : NULL;
      unsigned char *types = inos ? realloc(n->types, cap) : NULL;
      if (names) n->names = names;
      if (inos) n->inos = inos;
      if (!types) { ok = 0; break; }
      n->types = types;
    }
    if (!(n->names[n->count] = strdup(de->d_name))) { ok = 0; break; }
    n->inos[n->count] = de->d_ino;
    n->types[n->count++] = de->d_type;
    *foldy |= folds(de->d_name);
  }
  if (errno) ok = 0; /* readdir failed partway: a partial list would say names are missing */
  fd_real.closedir(dir);
  if (!ok) { fd_names_release(n); return NULL; }
  return n;
}
