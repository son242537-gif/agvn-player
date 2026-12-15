/* AGVN Player (agvn.io) - MIT License (see LICENSE). */
/* For run-test.sh: a library loaded before libagvnfastdir.so that opens a file whenever libagvnfastdir.so reads its
 * settings, as a phone maker's own hooks in the C library may open a file at any call. The open comes back into
 * libagvnfastdir.so while it sets itself up: a library that sets up under pthread_once at its first open waits for
 * itself for good there (0.1.124 to 0.1.139 did; the check stops at its time limit with that library). */
#define _GNU_SOURCE
#include <dlfcn.h>
#include <fcntl.h>
#include <string.h>
#include <unistd.h>

__attribute__((visibility("default"))) char *getenv(const char *name) {
  static char *(*real)(const char *);
  if (!real) *(void **)&real = dlsym(RTLD_NEXT, "getenv");
  if (name && !strcmp(name, "AGVN_FASTDIR")) {
    int fd = open("/etc/hostname", O_RDONLY);
    if (fd >= 0) close(fd);
  }
  return real(name);
}
