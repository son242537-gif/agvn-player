/* Copyright (c) 2026 agvn.io — MIT License (see LICENSE). */
/* For build-winhandler-zig.py: what mingw-w64's runtime has for msvcrt.dll and zig's copy of it leaves out, over the
   msvcrt.dll and kernel32.dll functions mingw-w64 itself uses for it. */
#include <windows.h>
#include <errno.h>
#include <stdio.h>
#include <wchar.h>

extern int *__imp__fmode, *__imp__commode;
extern char **__imp__acmdln;
int *__cdecl __p__fmode(void) { return __imp__fmode; }
int *__cdecl __p__commode(void) { return __imp__commode; }
char **__cdecl __p__acmdln(void) { return __imp__acmdln; }
int _MINGW_INSTALL_DEBUG_MATHERR = 0;

/* msvcrt.dll has no such handler: kept, never called */
typedef void(__cdecl *Invalid)(const wchar_t *, const wchar_t *, const wchar_t *, unsigned, uintptr_t);
static Invalid invalid;
Invalid __cdecl _set_invalid_parameter_handler(Invalid handler) {
  return (Invalid)InterlockedExchangePointer((void **)&invalid, (void *)handler);
}

#undef __iob_func
extern FILE *(__cdecl *__imp___iob_func)(void);
FILE *__cdecl __acrt_iob_func(unsigned i) { return __imp___iob_func() + i; }
FILE *(__cdecl *__imp___acrt_iob_func)(unsigned) = __acrt_iob_func;

/* A file's lock as msvcrt.dll keeps it: 16 + the index of one of its own 20 files, else beside the file */
extern void(__cdecl *__imp__lock)(int);
extern void(__cdecl *__imp__unlock)(int);
typedef struct {
  FILE file;
  CRITICAL_SECTION lock;
} LockedFile;
void __cdecl _lock_file(FILE *file) {
  FILE *own = __imp___iob_func();
  if (file >= own && file < own + 20) __imp__lock(16 + (int)(file - own));
  else EnterCriticalSection(&((LockedFile *)file)->lock);
}
void __cdecl _unlock_file(FILE *file) {
  FILE *own = __imp___iob_func();
  if (file >= own && file < own + 20) __imp__unlock(16 + (int)(file - own));
  else LeaveCriticalSection(&((LockedFile *)file)->lock);
}

/* printf's %ls and %lc, in the C locale's code page (0: Latin-1, as msvcrt.dll's "C") */
extern unsigned(__cdecl *__imp____lc_codepage_func)(void);
extern int(__cdecl *__imp____mb_cur_max_func)(void);
extern int *(__cdecl *__imp__errno)(void);
static size_t illegal(void) {
  *__imp__errno() = EILSEQ;
  return (size_t)-1;
}
size_t __cdecl wcrtomb(char *to, wchar_t c, mbstate_t *state) {
  char none[MB_LEN_MAX];
  BOOL lost = FALSE;
  unsigned page = __imp____lc_codepage_func();
  (void)state;
  if (!to) to = none, c = 0;
  if (page == 0) {
    if (c > 255) return illegal();
    *to = (char)c;
    return 1;
  }
  int size = WideCharToMultiByte(page, 0, &c, 1, to, __imp____mb_cur_max_func(), NULL, &lost);
  return size > 0 && !lost ? (size_t)size : illegal();
}
size_t __cdecl mbrtowc(wchar_t *to, const char *from, size_t n, mbstate_t *state) {
  wchar_t none;
  unsigned page = __imp____lc_codepage_func();
  (void)state; /* a letter cut in two is asked for again whole (-2), never kept */
  if (!from) return 0;
  if (!to) to = &none;
  if (n == 0) return (size_t)-2;
  if (page == 0 || !*from) {
    *to = (unsigned char)*from;
    return *from != 0;
  }
  int size = __imp____mb_cur_max_func() > 1 && IsDBCSLeadByteEx(page, (BYTE)*from) ? 2 : 1;
  if (n < (size_t)size) return (size_t)-2;
  return MultiByteToWideChar(page, MB_ERR_INVALID_CHARS, from, size, to, 1) ? (size_t)size : illegal();
}

/* The probe of each stack page before a frame larger than one: its size in rax, every register kept */
__asm__(".text\n.globl ___chkstk_ms\n___chkstk_ms:\n"
        "  pushq %rcx\n  pushq %rax\n  cmpq $0x1000, %rax\n  leaq 24(%rsp), %rcx\n  jb 2f\n"
        "1:\n  subq $0x1000, %rcx\n  orq $0, (%rcx)\n  subq $0x1000, %rax\n  cmpq $0x1000, %rax\n  ja 1b\n"
        "2:\n  subq %rax, %rcx\n  orq $0, (%rcx)\n  popq %rax\n  popq %rcx\n  retq\n");
