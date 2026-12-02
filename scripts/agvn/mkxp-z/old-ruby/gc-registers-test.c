/*
 * AGVN Player - run by build-old-ruby.sh under qemu, as an Android program linked with the Ruby just built: does the
 * garbage collector keep an object whose only reference is a callee-saved register? A string is made, its value left
 * in one of x19..x28 alone (the stack below is wiped by hand, so no stale copy of it stays), and a full collection
 * runs. Android's C library scrambles what setjmp saves, so the collector cannot read a register out of a jmp_buf; it
 * sees only what some function on the way pushed on the stack. Three places, each for every register:
 *   current  the collection runs in the code that holds the string;
 *   parked   the code that holds the string is switched out (Ruby 1.9: a fiber that yielded; Ruby 1.8: the thread
 *            that started another one), and the collection runs in the code switched to;
 *   blocked  Ruby 1.9 only: a second thread holds the string and waits in a blocking call (a read).
 * Ruby 1.9.3 without ruby-1.9-registers.patch frees the parked string for x26-x28 and the blocked one for x24-x28.
 * Ruby 1.8.7 keeps them all even without its patch, in this build: the functions on the way push every register.
 * Prints one line per register and returns 1 when any string was freed. Build with -DAGVN_RUBY_18 for Ruby 1.8.
 * Copyright (c) 2026 agvn.io - MIT License.
 */
#include <errno.h>
#include <stdio.h>
#include <sys/time.h>
#include <unistd.h>
#include <ruby.h>

#define ROUNDS 20
#define HIDE 0x5a5a5a5a5a5a5a5aUL /* a value XOR this refers to nothing: how the test remembers what it must not keep */
static volatile VALUE hidden;
static volatile int alive;

/* A string too long to live inside its object, so nothing but the object refers to it. */
__attribute__((noinline)) static VALUE make(int n) {
    char text[96];
    snprintf(text, sizeof(text), "agvn register test %d: kept only in a callee-saved register, nowhere else", n);
    return rb_str_new2(text);
}

/* Zeroes 32 KB below the stack pointer: what the calls so far left there of the string's value. */
#define WIPE_BELOW_STACK \
    __asm__ volatile("mov x9, sp\n\tsub x10, x9, #32768\n1:\tstr xzr, [x10], #8\n\tcmp x10, x9\n\tb.lo 1b" \
                     : : : "x9", "x10", "cc", "memory")
/* Makes the string, leaves it in the register `keep` alone, and its scrambled value in `hidden`. */
#define HOLD(n) \
    keep = make(n); \
    hidden = keep ^ HIDE; \
    __asm__ volatile("mov x0, xzr" : "+r"(keep) : : "x0"); /* the copy the call returned in */ \
    WIPE_BELOW_STACK
#define STILL_HELD __asm__ volatile("" : "+r"(keep))
#define IS_ALIVE (RBASIC(hidden ^ HIDE)->flags != 0) /* a freed object's flags are 0 */

__attribute__((noinline)) static VALUE collect_and_look(void) {
    WIPE_BELOW_STACK;
    rb_gc();
    alive = IS_ALIVE;
    return Qnil;
}

#ifdef AGVN_RUBY_18
static VALUE look_from_new_thread(void* unused) { return (void)unused, collect_and_look(); }
#define PARK rb_thread_create(look_from_new_thread, 0) /* runs it at once; this thread is saved until it ends */
#else
#define PARK rb_fiber_yield(0, 0)
#endif

#define PROBES(reg) \
    __attribute__((noinline)) static int current_##reg(int n) { \
        register VALUE keep __asm__(#reg); \
        HOLD(n); \
        rb_gc(); \
        STILL_HELD; \
        return IS_ALIVE; \
    } \
    __attribute__((noinline)) static VALUE parked_##reg(VALUE n) { \
        register VALUE keep __asm__(#reg); \
        HOLD(FIX2INT(n)); \
        PARK; \
        STILL_HELD; \
        return Qnil; \
    }
#define EACH(kind) {kind##_x19, kind##_x20, kind##_x21, kind##_x22, kind##_x23, kind##_x24, kind##_x25, kind##_x26, \
                    kind##_x27, kind##_x28}
PROBES(x19) PROBES(x20) PROBES(x21) PROBES(x22) PROBES(x23) PROBES(x24) PROBES(x25) PROBES(x26) PROBES(x27) PROBES(x28)
static int (*const current[])(int) = EACH(current);
static VALUE (*const parked[])(VALUE) = EACH(parked);

static int run_parked(int reg, int n) {
#ifdef AGVN_RUBY_18
    parked[reg](INT2FIX(n)); /* the look happens inside, in the thread it starts */
#else
    volatile VALUE fiber = rb_fiber_new((VALUE (*)(ANYARGS))parked[reg], Qnil);
    VALUE arg = INT2FIX(n);
    rb_fiber_resume(fiber, 1, &arg); /* back here when it yields, holding the string */
    collect_and_look();
    rb_fiber_resume(fiber, 0, 0); /* lets it end */
#endif
    return alive;
}

#ifndef AGVN_RUBY_18
static volatile int entered;
static int wake[2];

static VALUE wait_for_byte(void* unused) {
    char c;
    (void)unused;
    entered = 1;
    while (read(wake[0], &c, 1) < 0 && errno == EINTR) {}
    return Qnil;
}

#define BLOCKED(reg) \
    __attribute__((noinline)) static VALUE blocked_##reg(void* n) { \
        register VALUE keep __asm__(#reg); \
        HOLD((int)(long)n); \
        rb_thread_blocking_region(wait_for_byte, 0, RUBY_UBF_IO, 0); \
        STILL_HELD; \
        return Qnil; \
    }
BLOCKED(x19) BLOCKED(x20) BLOCKED(x21) BLOCKED(x22) BLOCKED(x23) BLOCKED(x24) BLOCKED(x25) BLOCKED(x26) BLOCKED(x27)
BLOCKED(x28)
static VALUE (*const blocked[])(void*) = EACH(blocked);

static int run_blocked(int reg, int n) {
    struct timeval nap = {0, 2000};
    volatile VALUE thread;
    entered = 0;
    thread = rb_thread_create((VALUE (*)(ANYARGS))blocked[reg], (void*)(long)n);
    while (!entered) rb_thread_wait_for(nap); /* until the other thread sits in its read */
    collect_and_look();
    if (write(wake[1], "", 1) != 1) return 0;
    rb_funcall(thread, rb_intern("join"), 0);
    return alive;
}
#endif

/* The same as current, but the register holds the value scrambled: the collector must free the string. */
__attribute__((noinline)) static int control(int n) {
    register VALUE keep __asm__("x27");
    HOLD(n);
    keep ^= HIDE;
    STILL_HELD;
    rb_gc();
    STILL_HELD;
    return IS_ALIVE;
}

static int report(const char* place, int reg, int kept) {
    printf("%-8s x%d: kept %d of %d\n", place, 19 + reg, kept, ROUNDS);
    return kept != ROUNDS;
}

/* Runs as a Ruby method, the way a game's script calls into C: fibers and threads need that frame. */
static VALUE run(VALUE self) {
    int reg, round, kept, lost = 0;
    (void)self;
    for (kept = 0, round = 0; round < ROUNDS; round++) kept += control(9000 + round);
    printf("control (no reference left): kept %d of %d\n", kept, ROUNDS);
    if (kept == ROUNDS) {
        puts("gc-registers-test: the control was never freed, the test tells nothing");
        return INT2FIX(2);
    }
    for (reg = 0; reg < 10; reg++) {
        for (kept = 0, round = 0; round < ROUNDS; round++) kept += current[reg](reg * 100 + round);
        lost |= report("current", reg, kept);
        for (kept = 0, round = 0; round < ROUNDS; round++) kept += run_parked(reg, 1000 + reg * 100 + round);
        lost |= report("parked", reg, kept);
#ifndef AGVN_RUBY_18
        for (kept = 0, round = 0; round < ROUNDS; round++) kept += run_blocked(reg, 2000 + reg * 100 + round);
        lost |= report("blocked", reg, kept);
#endif
    }
    puts(lost ? "gc-registers-test: the collector freed objects held in registers" : "gc-registers-test: all kept");
    return INT2FIX(lost);
}

int main(int argc, char** argv) {
    VALUE result;
    int failed = 0;
#ifdef RUBY_INIT_STACK
    RUBY_INIT_STACK;
#endif
    (void)argc;
    (void)argv;
    setvbuf(stdout, 0, _IONBF, 0);
    ruby_init();
#ifndef AGVN_RUBY_18
    if (pipe(wake) != 0) return 3;
#endif
    rb_define_global_function("agvn_registers", run, 0);
    result = rb_eval_string_protect("agvn_registers", &failed);
    if (failed) {
        puts("gc-registers-test: stopped by a Ruby error");
        return 3;
    }
    return FIX2INT(result);
}
