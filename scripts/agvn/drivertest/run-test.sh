#!/bin/bash
# AGVN Player (agvn.io) - MIT License (see LICENSE).
# Runs the app's driver test (app/src/main/cpp/agvn/drivertest) on a Windows PC, in Git Bash: a driver that draws right
# passes, and one square left out of one picture is found.
#   CXX="zig c++" CXXFLAGS=-I<folder of the Vulkan headers> bash scripts/agvn/drivertest/run-test.sh
# glslangValidator (Vulkan SDK, or the Android emulator's lib64/vulkan) must be on PATH.
set -euo pipefail
here=$(cd "$(dirname "$0")" && pwd)
src=$here/../../../app/src/main/cpp/agvn/drivertest
work=$(mktemp -d)
trap 'rm -rf "$work"' EXIT
for s in vert frag; do
    glslangValidator -V --vn drivertest_$s -o "$work/drivertest_$s.h" "$src/picture.$s" > /dev/null
done
${CXX:-g++} -std=c++17 -O2 -Wall -Wextra -Wno-missing-field-initializers ${CXXFLAGS:-} -I"$work" -I"$src" \
    -o "$work/drivertest.exe" "$src"/{gpu,picture,draw-test}.cpp "$here/pc-main.cpp"
good=$("$work/drivertest.exe")
echo "$good"
for line in wrong-plain=0 wrong-cut=0 wrong-interrupted=0 rounds=12; do
    grep -qx "$line" <<< "$good" || { echo "not $line"; exit 1; }
done
bad=$("$work/drivertest.exe" spoil)
grep -qx "wrong-interrupted=4096" <<< "$bad" || { echo "a square left out was not found:"; echo "$bad"; exit 1; }
echo "one square left out: $(grep wrong-interrupted <<< "$bad")"
