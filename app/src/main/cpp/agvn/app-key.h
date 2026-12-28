/* Copyright (c) 2026 agvn.io — MIT License (see LICENSE). */
/* AGVN 7 (agvn-winhandler.exe): which packets are the app's. Any app on the phone can send to 127.0.0.1:7946, and
   RC_EXEC there runs a program as AGVN Player, with all it may read and write. So the app starts winhandler with /key
   and 16 hex digits, new at each start, and ends each packet with those 8 bytes: one without them is dropped. Without
   /key (the tests, an app before AGVN 7) every packet is taken, as before. Pure C, no Windows header;
   scripts/agvn/winhandler/test/app-key-test.c tests it on the PC. */
#ifndef AGVN_APP_KEY_H
#define AGVN_APP_KEY_H

#define AGVN_KEY_SIZE 8

static unsigned char agvnKey[AGVN_KEY_SIZE];
static int agvnKeyed; /* 0: no /key; 1: agvnKey; -1: /key with something else than 16 hex digits, no packet fits */

/* /key's argument, as UTF-16 code units */
static void agvnTakeKey(const unsigned short *hex) {
  agvnKeyed = -1;
  for (int i = 0; i < 2 * AGVN_KEY_SIZE; i++) {
    unsigned short c = hex[i];
    int digit = c >= '0' && c <= '9' ? c - '0' : (c | 32) >= 'a' && (c | 32) <= 'f' ? (c | 32) - 'a' + 10 : -1;
    if (digit < 0) return;
    agvnKey[i / 2] = (unsigned char)(agvnKey[i / 2] << 4 | digit);
  }
  if (!hex[2 * AGVN_KEY_SIZE]) agvnKeyed = 1;
}

/* How long the request in a packet of {len} bytes is: without the key it ends with; 0 when it is not the app's */
static int agvnRequest(const char *packet, int len) {
  if (!agvnKeyed || len <= 0) return len;
  if (agvnKeyed < 0 || len <= AGVN_KEY_SIZE) return 0;
  len -= AGVN_KEY_SIZE;
  unsigned char differ = 0;
  for (int i = 0; i < AGVN_KEY_SIZE; i++) differ |= (unsigned char)packet[len + i] ^ agvnKey[i];
  return differ ? 0 : len;
}

#endif
