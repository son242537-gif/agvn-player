/*
 * AGVN Player - run by build-old-ruby.sh under qemu, as an Android program: what a conservative garbage collector
 * (Ruby's) can see of the callee-saved registers. Ruby saves them with setjmp and scans the jmp_buf; Android's C
 * library stores them scrambled there, so that scan finds nothing. Written to memory by hand they are readable.
 * Copyright (c) 2026 agvn.io - MIT License.
 */
#include <setjmp.h>
#include <stdio.h>
#include <string.h>

static int seen(const void* memory, size_t size, unsigned long value) {
    const unsigned long* word = memory;
    size_t i;
    for (i = 0; i < size / sizeof(unsigned long); i++) if (word[i] == value) return 1;
    return 0;
}

__attribute__((noinline)) static int in_jmp_buf(unsigned long value) {
    register unsigned long keep asm("x27") = value; /* a callee-saved register */
    jmp_buf saved;
    int found;
    asm volatile("" : "+r"(keep));
    memset(&saved, 0, sizeof(saved));
    _setjmp(saved);
    found = seen(&saved, sizeof(saved), value);
    asm volatile("" : : "r"(keep));
    return found;
}

__attribute__((noinline)) static int written_by_hand(unsigned long value) {
    register unsigned long keep asm("x27") = value;
    unsigned long registers[12];
    int found;
    asm volatile("" : "+r"(keep));
    __asm__ volatile("stp x19, x20, [%0]\n\tstp x21, x22, [%0, #16]\n\tstp x23, x24, [%0, #32]\n\t"
                     "stp x25, x26, [%0, #48]\n\tstp x27, x28, [%0, #64]\n\tstp x29, x30, [%0, #80]"
                     : : "r"(registers) : "memory");
    found = seen(registers, sizeof(registers), value);
    asm volatile("" : : "r"(keep));
    return found;
}

int main(void) {
    unsigned long value = 0x5a17c0de12345678UL;
    printf("x27 readable in the jmp_buf after _setjmp: %s\n", in_jmp_buf(value) ? "yes" : "no");
    printf("x27 readable when written by hand: %s\n", written_by_hand(value) ? "yes" : "no");
    return 0;
}
