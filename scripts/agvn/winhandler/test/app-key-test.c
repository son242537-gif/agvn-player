/* Copyright (c) 2026 agvn.io — MIT License (see LICENSE). */
/* Tests app/src/main/cpp/agvn/app-key.h on the PC: gcc -o /tmp/t app-key-test.c && /tmp/t */
#include <assert.h>
#include <stdio.h>
#include <string.h>
#include "../../../../app/src/main/cpp/agvn/app-key.h"

static void take(const char *ascii) {
  unsigned short hex[40] = {0};
  for (int i = 0; ascii[i]; i++) hex[i] = (unsigned char)ascii[i];
  memset(agvnKey, 0, sizeof(agvnKey));
  agvnTakeKey(hex);
}

int main(void) {
  char packet[64 + AGVN_KEY_SIZE] = {2}; /* RC_EXEC */
  const unsigned char key[AGVN_KEY_SIZE] = {0x00, 0x1f, 0x7f, 0x80, 0xab, 0xcd, 0xef, 0xff};

  /* no /key: every packet, as before */
  assert(agvnRequest(packet, 64) == 64 && agvnRequest(packet, 2) == 2 && agvnRequest(packet, -1) == -1);

  take("001f7f80abcdefff");
  assert(!memcmp(agvnKey, key, AGVN_KEY_SIZE));
  assert(agvnRequest(packet, 64) == 0);                /* an app that knows no key */
  assert(agvnRequest(packet, sizeof(packet)) == 0);    /* 8 zero bytes for one */
  memcpy(packet + 64, key, AGVN_KEY_SIZE);
  assert(agvnRequest(packet, sizeof(packet)) == 64);   /* the app: its 64 bytes */
  assert(agvnRequest(packet, sizeof(packet) - 1) == 0); /* the key not at the end */
  assert(agvnRequest(packet, -1) <= 0 && agvnRequest(packet, 0) <= 0);
  assert(agvnRequest((const char *)key, AGVN_KEY_SIZE) == 0); /* the key alone asks for nothing */
  for (int bit = 0; bit < 8 * AGVN_KEY_SIZE; bit++) { /* one bit wrong, wherever it is */
    packet[64 + bit / 8] ^= (char)(1 << bit % 8);
    assert(agvnRequest(packet, sizeof(packet)) == 0);
    packet[64 + bit / 8] ^= (char)(1 << bit % 8);
  }

  take("001F7F80ABCDEFFF");
  assert(agvnRequest(packet, sizeof(packet)) == 64); /* capital letters read the same */
  const char *broken[] = {"", "001f7f80abcdeff", "001f7f80abcdefff0", "001f7f80abcdefg0", 0};
  memset(packet + 64, 0, AGVN_KEY_SIZE);
  for (int i = 0; broken[i]; i++) { /* a key lost on the way: nothing fits, not even zeros */
    take(broken[i]);
    assert(agvnRequest(packet, 64) == 0 && agvnRequest(packet, sizeof(packet)) == 0);
  }
  puts("app-key.h: all cases passed");
  return 0;
}
