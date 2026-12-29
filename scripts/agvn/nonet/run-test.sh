#!/bin/bash
# AGVN Player (agvn.io) - MIT License (see LICENSE).
# Checks libagvnnonetwork.so (app/src/main/cpp/agvn/no-network.c) on a Linux PC, without a phone:
#   bash scripts/agvn/nonet/run-test.sh
# as-wine.c opens sockets as Wine's server and a game do. Without the library it must fail (they reach the network, or
# try to); with it every case must pass. 192.0.2.1 is nobody's address (RFC 5737).
set -euo pipefail
here=$(cd "$(dirname "$0")" && pwd)
work=$(mktemp -d)
trap 'rm -rf "$work"' EXIT
gcc -O2 -Wall -Wextra -fPIC -shared -fvisibility=hidden \
  -o "$work/libagvnnonetwork.so" "$here/../../../app/src/main/cpp/agvn/no-network.c" -ldl
gcc -O2 -Wall -D_GNU_SOURCE -o "$work/as-wine" "$here/as-wine.c"
if "$work/as-wine" server 192.0.2.1 > "$work/without.txt"; then echo "FAIL: the cases pass without the library"; exit 1; fi
LD_PRELOAD="$work/libagvnnonetwork.so" "$work/as-wine" server 192.0.2.1
