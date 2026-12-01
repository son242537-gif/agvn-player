/* Copyright (c) 2026 agvn.io — MIT License (see LICENSE). */
/*
 * Wine 9's case-insensitive lookup (dlls/ntdll/unix/file.c: lookup_unix_name, find_file_in_dir,
 * get_dir_case_sensitivity_stat), the calls in the same order, for run-test.sh to run with and without
 * libagvnfastdir.so. Usage: wine-lookup ROOT [probes]: prints what each case finds; with probes, does Mono's
 * 8 paths for a missing assembly that many times.
 */
#define _GNU_SOURCE
#include <ctype.h>
#include <dirent.h>
#include <fcntl.h>
#include <stdio.h>
#include <stdlib.h>
#include <string.h>
#include <sys/ioctl.h>
#include <sys/stat.h>
#include <sys/vfs.h>
#include <sys/wait.h>
#include <time.h>
#include <unistd.h>

static int is_8dot3(const char *n, size_t len) { /* Wine's is_legal_8dot3_name, for ASCII */
  const char *dot = memchr(n, '.', len);
  size_t base = dot ? (size_t)(dot - n) : len, ext = dot ? len - base - 1 : 0;
  if (!base || base > 8 || ext > 3 || (dot && memchr(dot + 1, '.', ext))) return 0;
  for (size_t i = 0; i < len; i++) if (strchr("*?<>|\"+=,;[] ~", n[i])) return 0;
  return 1;
}

static int case_sensitive(const char *dir) {
  struct statfs sfs;
  struct stat st;
  int flags, sens = 1, fd = open(dir, O_RDONLY | O_NONBLOCK);
  if (fd == -1) return 1;
  if (ioctl(fd, 0x80086601, &flags) != -1 && (flags & 0x40000000)) sens = 0;
  else if (fstatfs(fd, &sfs) == 0 && sfs.f_type == 0x65735546 && fstatat(fd, ".ciopfs", &st, 0) == 0) sens = 0;
  close(fd);
  return sens;
}

/* 0 found (unix_name extended), 1 not found */
static int find_file_in_dir(char *unix_name, int pos, const char *name, int len) {
  struct stat st;
  unix_name[pos++] = '/';
  memcpy(unix_name + pos, name, len);
  unix_name[pos + len] = 0;
  if (!stat(unix_name, &st)) return 0;
  unix_name[pos - 1] = 0;
  int short_name = is_8dot3(name, len);
  if (!short_name && !case_sensitive(unix_name)) goto not_found;
  if (short_name) {
    int fd = open(unix_name, O_RDONLY | O_DIRECTORY);
    if (fd != -1) {
      char kde[2 * 280];
      if (ioctl(fd, 0x82307201, kde) != -1) { printf("  (READDIR_BOTH answered)\n"); }
      close(fd);
    }
  }
  DIR *dir = opendir(unix_name);
  if (!dir) return 1;
  unix_name[pos - 1] = '/';
  for (struct dirent *de; (de = readdir(dir));) {
    if ((int)strlen(de->d_name) == len && !strncasecmp(de->d_name, name, len)) {
      strcpy(unix_name + pos, de->d_name);
      closedir(dir);
      return 0;
    }
  }
  closedir(dir);
not_found:
  unix_name[pos - 1] = 0;
  return 1;
}

/* Windows name under the drive: "Managed\x.dll" */
static const char *lookup(const char *drive, const char *name, char *unix_name) {
  struct stat st;
  int pos = sprintf(unix_name, "%s/", drive);
  for (const char *p = name; *p; p++) unix_name[pos++] = *p == '\\' ? '/' : *p;
  unix_name[pos] = 0;
  if (!stat(unix_name, &st)) return "found";
  pos = strlen(drive);
  unix_name[pos] = 0;
  for (const char *p = name; *p;) {
    const char *end = strchr(p, '\\');
    int len = end ? end - p : (int)strlen(p);
    if (find_file_in_dir(unix_name, pos, p, len)) return end ? "path not found" : "not found";
    pos += strlen(unix_name + pos);
    p += len + (end != NULL);
  }
  return "found";
}

static void show(const char *drive, const char *name) {
  char unix_name[4096];
  const char *r = lookup(drive, name, unix_name);
  printf("%-55s %s%s%s\n", name, r, *r == 'f' ? ": " : "", *r == 'f' ? unix_name + strlen(drive) : "");
}

static void listing(const char *dir) {
  DIR *d = opendir(dir);
  int n = 0, dirs = 0;
  for (struct dirent *de; d && (de = readdir(d));) n++, dirs += de->d_type == DT_DIR;
  if (d) closedir(d);
  printf("opendir %s: %d entries, %d folders\n", strrchr(dir, '/') + 1, n, dirs);
}

int main(int argc, char **argv) {
  char drive[4096], path[4096], to[4096];
  snprintf(drive, sizeof drive, "%s/prefix/dosdevices/d:", argv[1]);
  if (argc > 2) { /* Mono looking for UnityEditor.CoreModule, as Kameko did 250,000 times */
    static const char *paths[] = {"G\\Managed\\UnityEditor.CoreModule.dll", "G\\Managed\\UnityEditor.CoreModule.exe",
        "G\\Managed\\UnityEditor.CoreModule\\UnityEditor.CoreModule.dll",
        "G\\Managed\\UnityEditor.CoreModule\\UnityEditor.CoreModule.exe", "G\\Managed\\Facades\\UnityEditor.CoreModule.dll",
        "G\\Managed\\Facades\\UnityEditor.CoreModule.exe", "G\\Managed\\FACADES\\UnityEditor.CoreModule.dll",
        "G\\Managed\\facades\\UnityEditor.CoreModule.exe"};
    struct timespec a, b;
    clock_gettime(CLOCK_MONOTONIC, &a);
    for (int i = 0, n = atoi(argv[2]); i < n; i++) for (int k = 0; k < 8; k++) lookup(drive, paths[k], path);
    clock_gettime(CLOCK_MONOTONIC, &b);
    fprintf(stderr, "%s probes: %.0f ms\n", argv[2], (b.tv_sec - a.tv_sec) * 1e3 + (b.tv_nsec - a.tv_nsec) / 1e6);
    return 0;
  }
  const char *names[] = {"G\\Managed\\UnityEngine.dll", "g\\managed\\unityengine.DLL", "G\\Managed\\UnityEditor.CoreModule.dll",
      "G\\Managed\\UnityEditor.CoreModule\\UnityEditor.CoreModule.dll", "G\\Managed\\Facades\\netstandard.dll",
      "G\\Managed\\FACADES\\netstandard.dll", "G\\Managed\\Facades\\nothere.dll", "G\\Managed\\Nope\\nothere.dll",
      "G\\Managed\\mscorlib.dll", "G\\Managed\\new.txt", "G\\Managed\\NEW.TXT", "G\\Managed\\renamed.txt",
      "G\\Managed\\byjava.txt", "G\\STRASSE.txt", NULL};
  for (int round = 0; round < 4; round++) {
    printf("-- round %d\n", round);
    for (const char **n = names; *n; n++) show(drive, *n);
    listing(strcat(strcpy(path, drive), "/G/Managed"));
    if (round == 0) { /* the game creates a file itself */
      int fd = open(strcat(strcpy(path, drive), "/G/Managed/new.txt"), O_CREAT | O_WRONLY, 0644);
      close(fd);
    } else if (round == 1) { /* wineserver renames it: another process with the library */
      if (fork() == 0) {
        rename(strcat(strcpy(path, drive), "/G/Managed/new.txt"), strcat(strcpy(to, drive), "/G/Managed/renamed.txt"));
        _exit(0);
      }
      wait(NULL);
    } else if (round == 2) { /* the Android app (no library) adds a file: seen within a second */
      if (fork() == 0) {
        unsetenv("LD_PRELOAD");
        execl("/bin/touch", "touch", strcat(strcpy(path, drive), "/G/Managed/byjava.txt"), (char *)NULL);
        _exit(1);
      }
      wait(NULL);
      lookup(drive, "G\\Managed\\byjava.txt", to);
      fprintf(stderr, "right after the app added byjava.txt: %s\n", lookup(drive, "G\\Managed\\byjava.txt", to));
      usleep(1100000);
    }
  }
  return 0;
}
