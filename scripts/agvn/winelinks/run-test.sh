#!/bin/bash
# AGVN Player (agvn.io) - MIT License (see LICENSE).
# Checks libagvnwinelinks.so (app/src/main/cpp/agvn/wine-links.c) on a Linux PC, without a phone:
#   bash scripts/agvn/winelinks/run-test.sh
# as-wineserver.c does what Wine's server does to a file of system32 that is a link to Wine's own. Without the library
# it must fail (Wine's files change); with it every case must pass.
set -euo pipefail
here=$(cd "$(dirname "$0")" && pwd)
work=$(mktemp -d)
trap 'rm -rf "$work"' EXIT
gcc -O2 -Wall -Wextra -fPIC -shared -fvisibility=hidden -U_FORTIFY_SOURCE -D_FORTIFY_SOURCE=0 \
  -o "$work/libagvnwinelinks.so" "$here/../../../app/src/main/cpp/agvn/wine-links.c" -ldl
gcc -O2 -Wall -U_FORTIFY_SOURCE -D_FORTIFY_SOURCE=0 -D_GNU_SOURCE -o "$work/as-wineserver" "$here/as-wineserver.c"
folder() { rm -rf "$work/t" && mkdir -p "$work/t/lib/wine/aarch64-windows" "$work/t/system32"; }
folder
if "$work/as-wineserver" "$work/t" > "$work/without.txt"; then echo "FAIL: the cases pass without the library"; exit 1; fi
folder
LD_PRELOAD="$work/libagvnwinelinks.so" "$work/as-wineserver" "$work/t"
