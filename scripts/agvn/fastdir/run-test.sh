#!/bin/bash
# AGVN Player (agvn.io) - MIT License (see LICENSE).
# Checks libagvnfastdir.so (app/src/main/cpp/agvn/fast-dir*.c) on a Linux PC, without a phone:
#   bash scripts/agvn/fastdir/run-test.sh
# wine-lookup.c does Wine 9's lookups. Every case must print the same with and without the library, and Mono's
# probing for a missing assembly must make far fewer calls to the disk with it.
set -euo pipefail
here=$(cd "$(dirname "$0")" && pwd)
src=$here/../../../app/src/main/cpp/agvn
work=$(mktemp -d)
trap 'rm -rf "$work"' EXIT
gcc -O2 -Wall -Wextra -Wno-nonnull-compare -Wno-deprecated-declarations -fPIC -shared -fvisibility=hidden \
  -U_FORTIFY_SOURCE -D_FORTIFY_SOURCE=0 -o "$work/libagvnfastdir.so" "$src"/fast-dir*.c -ldl -lpthread
gcc -O2 -Wall -o "$work/wine-lookup" "$here/wine-lookup.c"

make_game() { # a Unity game's Managed folder, the drive a symlink as in Wine's dosdevices
  rm -rf "$work/t" && mkdir -p "$work/t/prefix/dosdevices" "$work/t/storage/Download/G/Managed/Facades"
  ln -s "$work/t/storage/Download" "$work/t/prefix/dosdevices/d:"
  for i in $(seq 1 150); do : > "$work/t/storage/Download/G/Managed/Assembly$i.dll"; done
  : > "$work/t/storage/Download/G/Managed/UnityEngine.dll"
  : > "$work/t/storage/Download/G/Managed/mscorlib.dll"
  : > "$work/t/storage/Download/G/Managed/Facades/netstandard.dll"
  : > "$work/t/storage/Download/G/Straße.txt"
  head -c 8 /dev/zero > "$work/t/gen"
}
with() {
  env LD_PRELOAD="$work/libagvnfastdir.so" AGVN_FASTDIR_ANYFS=1 AGVN_FASTDIR_GEN="$work/t/gen" \
    AGVN_FASTDIR="$work/t/prefix/dosdevices/d:/|$work/t/storage/Download/" "$@"
}

make_game; "$work/wine-lookup" "$work/t" > "$work/without.txt"
make_game; with "$work/wine-lookup" "$work/t" > "$work/with.txt"
if ! diff -u "$work/without.txt" "$work/with.txt"; then echo "FAIL: the library changed what Wine finds"; exit 1; fi
grep -q "byjava.txt *found" "$work/with.txt" || { echo "FAIL: a file the app added was not seen"; exit 1; }
grep -q "renamed.txt *found" "$work/with.txt" || { echo "FAIL: a rename in another process was not seen"; exit 1; }
cat "$work/with.txt"

# Calls that reach the folder (on a phone, each a trip to Android's storage service): opening and reading it, its
# statfs and ioctls, and a stat that finds nothing. dup and close of a copy, and a stat that finds the file, do not.
calls() {
  strace -f -c -o "$work/strace.txt" "$@" 2>/dev/null
  awk '$NF ~ /^(openat|getdents64|fstatfs|statfs|ioctl|fstat)$/ {n += $4} $NF == "newfstatat" && NF == 6 {n += $5}
       END {print n + 0}' "$work/strace.txt"
}
make_game; before=$(calls "$work/wine-lookup" "$work/t" 2000)
make_game; after=$(calls env LD_PRELOAD="$work/libagvnfastdir.so" AGVN_FASTDIR_ANYFS=1 AGVN_FASTDIR_GEN="$work/t/gen" \
  AGVN_FASTDIR="$work/t/prefix/dosdevices/d:/|$work/t/storage/Download/" "$work/wine-lookup" "$work/t" 2000)
echo "Mono's 8 paths x 2000: $before calls to the folder without the library, $after with it"
[ "$after" -lt $((before / 10)) ] || { echo "FAIL: not ten times fewer calls to the folder"; exit 1; }
LD_PRELOAD="$work/libagvnfastdir.so" ls / > /dev/null || { echo "FAIL: a program without the settings broke"; exit 1; }

# Files opened under the game's folders, counted in the shared file's second slot (AgvnFastDir.opens), and none in
# an 8-byte file made by an older app
make_game; head -c 16 /dev/zero > "$work/t/gen"
with sh -c 'for i in 1 2 3; do cat "$0/t/storage/Download/G/Managed/Assembly$i.dll" /etc/hostname > /dev/null; done' "$work"
opened=$(od -An -t u8 -j 8 -N 8 "$work/t/gen" | tr -d ' ')
[ "$opened" = 3 ] || { echo "FAIL: $opened files counted as opened, 3 wanted"; exit 1; }
make_game; with cat "$work/t/storage/Download/G/Managed/Assembly1.dll" > /dev/null
[ "$(stat -c %s "$work/t/gen")" = 8 ] || { echo "FAIL: the 8-byte counter file grew"; exit 1; }
echo "files opened: counted"
echo "all passed"
