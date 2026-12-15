/* Copyright (c) 2026 agvn.io — MIT License (see LICENSE). */
/*
 * libagvnfastdir.so, preloaded into Wine's processes (LD_PRELOAD, AgvnFastDir.java): a game's folder on Android's
 * shared storage, read once a second instead of on every lookup of a file that is not there.
 *
 * Wine looks up a Windows name case-insensitively. When the exact name is missing it opens the folder, asks it for
 * its case rules (ioctl, fstatfs, ".ciopfs"), tries the VFAT ioctl that SELinux refuses, and reads every entry
 * (Wine 9's find_file_in_dir, in Proton 9's and 10's ntdll.so as is). On /storage (FUSE) each of these is a trip to
 * Android's storage service. Kameko (Unity 6000.0 Mono, POCO F8 Pro, 01/12/2026) and Fuck Everything (Unity 6000.3,
 * vivo V2453A, 30/11/2026) stood black or still for 3.5 minutes: Mono looked for UnityEditor.CoreModule, which only
 * the Unity Editor has, about 250,000 times, 8 paths each, in Kameko_Data/Managed (WINEDEBUG=+file). Windows answers
 * each in microseconds; here each took a millisecond.
 *
 * Under the prefixes AGVN_FASTDIR names, on a FUSE or sdcardfs folder only:
 *   - a stat of a name the folder's list does not have, in any letter case, fails at once (ENOENT);
 *   - Wine's two opens of a listed folder to look a name up get a copy (dup) of the folder kept open, whose case
 *     rules, statfs and names are answered from the list; Wine's VFAT ioctl on it fails at once, as on any non-VFAT
 *     disk (ENOTTY);
 *   - opendir of a listed folder reads the list.
 * Every file opened there adds to a second counter in the same shared file, when the app made it long enough: the
 * app reads it to tell a game that loads (Huyết Long, Wolf RPG, opening 2,000 icons for 90 s) from one that froze.
 * A list is kept 1 s. Creating, renaming or removing anything there, in any process (wineserver renames and deletes
 * for the game), adds to a counter all processes share (AGVN_FASTDIR_GEN), and the lists made before are read anew.
 * Names with non-ASCII letters, and names a folder may fold into ASCII (ß, ſ, K, ligatures), go to the disk as before.
 * Without both variables, or anything it cannot set up, every call goes straight through.
 *
 * The library never waits (0.1.140). On OPPO and OnePlus phones with Android 16 and 17 no game came up with it and
 * every game did without it (11-14/12/2026, AgvnSafeStart); on an OPPO CPH2699 Wine wrote not one line, not even its
 * server's first. Which wait it was is not known: no phone at hand has it. So every place the library could wait for
 * good is gone, whichever it was:
 *   - no pthread_once: the C library's functions are found and the settings read when the library is loaded
 *     (a constructor, one thread). A call that comes before that finds them without a lock (the same answers,
 *     whoever asks first) and takes the library as off;
 *   - the lock is only ever tried (fd_trylock). A thread that does not get it goes to the disk, as without the
 *     library: a signal handler, a second thread, a child of fork;
 *   - fork never waits for the lock. A child forked while another thread had it has the library off until it
 *     runs another program.
 */
#ifndef AGVN_FAST_DIR_H
#define AGVN_FAST_DIR_H

#include <dirent.h>
#include <stdint.h>
#include <sys/stat.h>
#include <sys/vfs.h>

#define FD_FUSE_MAGIC 0x65735546
#define FD_SDCARDFS_MAGIC 0x5DCA2DF5
#define FD_VFAT_READDIR_BOTH 0x82307201u /* _IOR('r', 1, struct __fat_dirent[2]) */
#define FD_EXT2_GETFLAGS 0x80086601u     /* FS_IOC_GETFLAGS */
#define FD_TTL_NS 1000000000LL
#define FD_BUSY_LISTS 20 /* lists of a folder in a second, after which it goes to the disk for a second */

/* The C library's own functions (dlsym RTLD_NEXT), filled by fast-dir.c */
typedef struct {
  int (*open)(const char *, int, ...);
  int (*close)(int);
  int (*fstatfs)(int, struct statfs *);
  int (*fstatat)(int, const char *, struct stat *, int);
  int (*ioctl_getflags)(int, int *);
  DIR *(*fdopendir)(int);
  struct dirent *(*readdir)(DIR *);
  int (*closedir)(DIR *);
} fd_real_t;
extern fd_real_t fd_real;

/* A folder's names, as readdir gave them; shared by its list and the opendir handles reading it */
typedef struct fd_names {
  int refs, count;
  uint64_t *inos;
  unsigned char *types;
  char **names;
} fd_names;

/* fast-dir.c */
void fd_ready(void);                                 /* the library's own functions found, fd_real filled */
int fd_fail(int e);                                  /* -1 with errno e; 1 when e is 0 */

/* fast-dir-cache.c: settings, lock, shared counter, names */
extern int fd_anyfs;                                 /* AGVN_FASTDIR_ANYFS=1: any disk (tests on a PC) */
void fd_init(void);                                  /* the settings, read once when the library is loaded */
void fd_calls_ready(void);                           /* fast-dir-calls.c: its own functions found */
int fd_active(void);                                 /* configured and working */
int fd_trylock(void);                                /* 1 with the lock; 0 at once when it is taken: go to the disk */
void fd_unlock(void);
int64_t fd_now_ns(void);
uint64_t fd_gen_now(void);
int fd_in_scope(const char *path, size_t len);
void fd_changed(const char *path);                   /* something under path was created, renamed or removed */
void fd_opened(const char *path);                    /* a file under path was opened: the count the app reads */
int fd_ascii(const char *s, size_t n);
int fd_dots(const char *s, size_t n);
int fd_has(const fd_names *n, const char *name, size_t len); /* in any ASCII letter case */
fd_names *fd_read_names(int fd, int *foldy);
void fd_names_release(fd_names *n);

/* fast-dir-table.c: the folders kept */
#define FD_SERIAL(s) ((s) & 0x7FFFFF)
typedef struct {
  char *path;
  size_t len;
  unsigned serial;           /* changes when the slot gets another folder */
  int fuse;                  /* -1 not known, 0 not FUSE (never kept), 1 FUSE */
  int valid, fd, err, foldy; /* err: ENOENT or ENOTDIR when it is not a folder; foldy: a name may fold into ASCII */
  uint64_t gen;
  int64_t at;
  fd_names *names;
  struct statfs sfs;
  int sfs_ok, flags_done, flags_ret, flags_err, flags_val;
  int lists;                 /* lists read since lists_at; too many: changes come faster than they help */
  int64_t lists_at, busy_until;
} fd_dir;
extern fd_dir *fd_dirs;
fd_dir *fd_slot(const char *path, size_t len, int add);   /* its slot, added when asked; NULL when full */
int fd_fresh(const fd_dir *d);
fd_dir *fd_get(const char *path, size_t len, int depth);  /* kept and read anew when stale, or NULL */
int fd_sure(const fd_dir *d, const char *name, size_t n); /* errno a lookup of name in d gets for sure, or 0 */
int fd_absent(const char *path);                     /* errno a stat of path gets for sure (ENOENT, ENOTDIR), or 0 */
int fd_listed(const char *path);                     /* a fresh list has this very name: opening it creates nothing */
fd_names *fd_names_of(const char *path, int *err);   /* a reference to a folder's names, or NULL (err: errno or 0) */

/* fast-dir-copies.c */
int fd_dup_dir(const char *path, int flags);         /* a copy of the kept folder fd, or -2: not one */
int fd_tracked(int fd);                              /* fd is such a copy */
void fd_untrack(int fd);
int fd_tracked_absent(int fd, const char *name);     /* as fd_absent, for name in the folder of a copy */
int fd_tracked_statfs(int fd, struct statfs *out);   /* 0 answered, -2 not */
int fd_tracked_getflags(int fd, int *flags, int *err); /* ioctl result, or -2 */

/* fast-dir-dirs.c: opendir handles reading a kept list */
DIR *fd_opendir(const char *path, int *handled);
int fd_is_fake(DIR *d);
struct dirent *fd_readdir(DIR *d);
int fd_closedir(DIR *d);
int fd_dirfd(DIR *d);
long fd_telldir(DIR *d);
void fd_seekdir(DIR *d, long at);

#endif
