/* Copyright (c) 2026 agvn.io — MIT License (see LICENSE). */
/*
 * Opens, writes, deletes and renames files as Wine's server does for a Windows program (server/fd.c), in <folder>:
 * lib/wine/aarch64-windows holds Wine's files, system32 links to them. With libagvnwinelinks.so preloaded no case may
 * change one of Wine's files, and the program must find in system32 what it did there. run-test.sh runs it.
 */
#include <errno.h>
#include <fcntl.h>
#include <limits.h>
#include <stdio.h>
#include <stdlib.h>
#include <string.h>
#include <sys/stat.h>
#include <unistd.h>

static char lib[PATH_MAX], sys[PATH_MAX];
static int failed;

static const char *in(const char *dir, const char *name) {
  static char path[4][PATH_MAX];
  static int at;
  at = (at + 1) % 4;
  snprintf(path[at], PATH_MAX, "%s/%s", dir, name);
  return path[at];
}

static void check(const char *what, int ok) {
  printf("%-4s %s\n", ok ? "ok" : "FAIL", what);
  if (!ok) failed = 1;
}

static int holds(const char *path, const char *text) {
  char now[256] = "";
  int fd = open(path, O_RDONLY);
  if (fd < 0) return 0;
  ssize_t n = read(fd, now, sizeof(now) - 1);
  close(fd);
  return n >= 0 && !strcmp(now, text);
}

static int is_link(const char *path) {
  struct stat st;
  return !lstat(path, &st) && S_ISLNK(st.st_mode);
}

static int gone(const char *path) {
  struct stat st;
  return lstat(path, &st) && errno == ENOENT;
}

/* Wine's file, and the link to it in system32 */
static void put(const char *name) {
  char text[256];
  int n = snprintf(text, sizeof(text), "Wine's %s", name), fd;
  unlink(in(sys, name));
  if ((fd = open(in(lib, name), O_RDONLY)) >= 0) close(fd);
  else {
    /* under another name first: the library refuses to write one of Wine's files by its own name */
    fd = open(in(sys, "making"), O_WRONLY | O_CREAT | O_TRUNC, 0644);
    if (write(fd, text, n) != n) perror("write");
    close(fd);
    if (renameat(AT_FDCWD, in(sys, "making"), AT_FDCWD, in(lib, name))) perror("renameat");
  }
  if (symlink(in(lib, name), in(sys, name))) perror("symlink");
}

static int untouched(const char *name) {
  char text[256];
  snprintf(text, sizeof(text), "Wine's %s", name);
  return holds(in(lib, name), text);
}

int main(int argc, char **argv) {
  char real[PATH_MAX], *found;
  struct stat st, was;
  int fd;
  if (argc != 2) return 2;
  snprintf(lib, sizeof(lib), "%s/lib/wine/aarch64-windows", argv[1]);
  snprintf(sys, sizeof(sys), "%s/system32", argv[1]);

  put("read.dll");
  check("reading goes through the link", holds(in(sys, "read.dll"), "Wine's read.dll") && is_link(in(sys, "read.dll")));

  /* CopyFile over it: open_fd leaves O_TRUNC out, looks at sharing, then truncates */
  put("over.dll");
  fd = open(in(sys, "over.dll"), O_WRONLY | O_CREAT, 0666);
  check("opened to be written over", fd >= 0 && !ftruncate(fd, 0) && write(fd, "the game's", 10) == 10 && !close(fd));
  check("... the game's file is there", holds(in(sys, "over.dll"), "the game's") && !is_link(in(sys, "over.dll")));
  check("... Wine's is as it was", untouched("over.dll"));

  /* a program that patches a few bytes finds the rest as it was */
  put("patch.dll");
  fd = open(in(sys, "patch.dll"), O_RDWR);
  check("opened to be patched", fd >= 0 && pwrite(fd, "W", 1, 7) == 1 && !close(fd));
  check("... the rest was copied", holds(in(sys, "patch.dll"), "Wine's Watch.dll"));
  check("... Wine's is as it was", untouched("patch.dll"));

  put("time.dll");
  struct timespec then[2] = {{.tv_sec = 1000000000}, {.tv_sec = 1000000000}};
  utimensat(AT_FDCWD, in(lib, "time.dll"), then, 0);
  close(open(in(sys, "time.dll"), O_RDWR));
  check("a copy keeps the file's time", !stat(in(sys, "time.dll"), &st) && st.st_mtim.tv_sec == 1000000000
      && !is_link(in(sys, "time.dll")));

  /* DeleteFile: the name to delete is realpath's */
  put("gone.dll");
  fd = open(in(sys, "gone.dll"), O_RDONLY);
  found = realpath(in(sys, "gone.dll"), NULL);
  fstat(fd, &was);
  check("deleted: the server finds the same file", found && !stat(found, &st) && st.st_ino == was.st_ino);
  check("... and deletes it", found && !unlink(found) && gone(in(sys, "gone.dll")));
  check("... Wine's is as it was", untouched("gone.dll"));
  close(fd);
  free(found);

  /* MoveFile, and an installer that puts the new file in the old one's place */
  put("old.dll");
  found = realpath(in(sys, "old.dll"), real);
  check("renamed", found == real && !rename(real, in(sys, "old.dll.bak")) && gone(in(sys, "old.dll")));
  check("... the program finds it under the new name", holds(in(sys, "old.dll.bak"), "Wine's old.dll"));
  put("old.dll");
  fd = open(in(sys, "new.tmp"), O_WRONLY | O_CREAT | O_EXCL, 0666);
  check("another file moved over it", write(fd, "newer", 5) == 5 && !close(fd) && !rename(in(sys, "new.tmp"), in(sys, "old.dll")));
  check("... is there, Wine's is as it was", holds(in(sys, "old.dll"), "newer") && untouched("old.dll"));

  /* SetFileAttributes(read-only) */
  put("mode.dll");
  fd = open(in(sys, "mode.dll"), O_RDONLY);
  check("read-only set through the link", !fchmod(fd, 0444) && !stat(in(lib, "mode.dll"), &st) && (st.st_mode & 0200));
  close(fd);

  /* by the folder's own name: Z:\ shows it */
  put("own.dll");
  check("Wine's own file is not written", open(in(lib, "own.dll"), O_RDWR) < 0 && errno == EACCES);
  check("... nor deleted", unlink(in(lib, "own.dll")) < 0 && errno == EACCES);
  check("... nor renamed", rename(in(lib, "own.dll"), in(sys, "x")) < 0 && errno == EACCES);
  check("... nor written over", rename(in(sys, "old.dll"), in(lib, "own.dll")) < 0 && untouched("own.dll"));

  /* the link's file went with another version of Wine */
  if (symlink(in(lib, "never.dll"), in(sys, "never.dll"))) perror("symlink");
  check("a link to nothing: not there", open(in(sys, "never.dll"), O_RDONLY) < 0 && errno == ENOENT);
  fd = open(in(sys, "never.dll"), O_WRONLY | O_CREAT, 0666);
  check("... and a program can make the file", fd >= 0 && write(fd, "made", 4) == 4 && !close(fd)
      && holds(in(sys, "never.dll"), "made") && gone(in(lib, "never.dll")));

  put("excl.dll");
  check("made only when it is not there: refused, the link stays", open(in(sys, "excl.dll"), O_RDWR | O_CREAT | O_EXCL, 0666) < 0
      && errno == EEXIST && is_link(in(sys, "excl.dll")));

  /* from the folder, as the server opens what a program names from a folder it has open */
  put("here.dll");
  check("chdir", !chdir(sys));
  found = realpath("here.dll", NULL);
  check("a name in the current folder", found && !strcmp(found + strlen(found) - 18, "/system32/here.dll"));
  fd = open("here.dll", O_RDWR);
  check("... opened to be written", fd >= 0 && !close(fd) && !is_link("here.dll") && untouched("here.dll"));
  free(found);

  /* any other link is followed as before */
  fd = open(in(argv[1], "plain.txt"), O_WRONLY | O_CREAT | O_TRUNC, 0644);
  close(fd);
  if (symlink(in(argv[1], "plain.txt"), in(argv[1], "plain-link"))) perror("symlink");
  fd = open(in(argv[1], "plain-link"), O_WRONLY | O_TRUNC);
  check("another link is written through", write(fd, "plain", 5) == 5 && !close(fd) && holds(in(argv[1], "plain.txt"), "plain")
      && is_link(in(argv[1], "plain-link")));
  found = realpath(in(argv[1], "plain-link"), NULL);
  check("... and leads to its file", found && !strcmp(found + strlen(found) - 10, "/plain.txt"));
  puts(failed ? "FAIL" : "all passed");
  return failed;
}
