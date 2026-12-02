#!/usr/bin/env bash
# AGVN Player - Ruby 1.9.3 or 1.8.7 as a static library for Android arm64, for an mkxp-z that runs RPG Maker XP/VX/VX
# Ace scripts on the Ruby they were written for (scripts/agvn/mkxp-z/old-ruby/README.md). Usage:
#   build-old-ruby.sh 1.9|1.8
# Builds the Ruby for this computer first (its minimal interpreter drives the cross build), then for Android with
# zlib and the encodings inside (ext.sh), then runs the Android build itself under qemu: its version line,
# ruby-stress.rb, ext-check.rb, test-old-preload.rb and gc-registers-test.c. Output, for mkxp-z's
# -Dmri_version=<version> -Druby_system=enabled: $WORK/ruby-<version>/{include,lib/libruby-static.a,lib/pkgconfig}.
# Linux x86_64 only. Copyright (c) 2026 agvn.io - MIT License.
set -euo pipefail

ROOT=$(git -C "$(dirname "$0")" rev-parse --show-toplevel)
HERE="$ROOT/scripts/agvn/mkxp-z/old-ruby"
LOCK="$ROOT/scripts/agvn/mkxp-z/sources.lock"
WORK="${AGVN_MKXPZ_WORK:-$ROOT/build/agvn-mkxp-z}"
V="${1:-}"
log() { echo "[AGVN ruby $V] $*"; }
fail() { echo "[AGVN ruby $V] LỖI: $*" >&2; exit 1; }
lock() { awk -v k="$1" '$1 == k { $1 = ""; sub(/^ /, ""); print; exit }' "$LOCK"; }
case "$V" in 1.9|1.8) ;; *) fail "cách dùng: build-old-ruby.sh 1.9|1.8";; esac

read -r URL SHA <<< "$(lock "ruby-$V")"
NDK_VERSION=$(lock ndk); API=$(lock api)
TC="${ANDROID_HOME:-/opt/android-sdk}/ndk/$NDK_VERSION/toolchains/llvm/prebuilt/linux-x86_64"
for t in gcc make curl sha256sum tar qemu-aarch64-static automake; do
    command -v "$t" > /dev/null || fail "thiếu $t. Cài: apt-get install -y gcc make curl automake qemu-user-static"
done
[ -x "$TC/bin/clang" ] || fail "không thấy NDK $NDK_VERSION (chạy scripts/agvn/cloud-setup.sh)"
JOBS=$(nproc)
SRC="$WORK/ruby-src-$V"; HOST="$WORK/ruby-host-$V"; AND="$WORK/ruby-android-$V"; OUT="$WORK/ruby-$V"

# --- 1. the release tarball, checked, AGVN's patch, and a config.sub that knows aarch64 ------------------------------
mkdir -p "$WORK/dl"
TGZ="$WORK/dl/$(basename "$URL")"
[ -s "$TGZ" ] || curl -sSfL --retry 3 -o "$TGZ" "$URL" || fail "không tải được $URL"
[ "$(sha256sum "$TGZ" | cut -c1-64)" = "$SHA" ] || fail "$(basename "$TGZ") không khớp SHA-256 trong sources.lock"
rm -rf "$SRC" "$HOST" "$AND" "$OUT" && mkdir -p "$SRC" "$HOST" "$AND"
tar -xf "$TGZ" -C "$SRC" --strip-components=1
patch -d "$SRC" -p1 --forward --fuzz=0 --no-backup-if-mismatch -s < "$HERE/ruby-$V-registers.patch" \
    || fail "không áp được ruby-$V-registers.patch"
AUX=$(automake --print-libdir)
for f in config.sub config.guess; do
    [ "$V" = 1.9 ] && cp "$AUX/$f" "$SRC/tool/$f" || cp "$AUX/$f" "$SRC/$f"
done

# --- 2. for this computer: miniruby, which runs the cross build's scripts --------------------------------------------
log "dựng cho máy này"
NO_EXT=openssl,readline,tk,dbm,gdbm,fiddle,dl,curses,syslog,zlib,psych,nkf,ripper
if [ "$V" = 1.9 ]; then HOST_ARGS=("--with-out-ext=$NO_EXT"); HOST_CFLAGS="-O1 -fcommon -Wno-error"
else HOST_ARGS=(--disable-pthread); HOST_CFLAGS="-O1 -fcommon -fno-strict-aliasing -std=gnu89 -Wno-error"; fi
(cd "$HOST" && "$SRC/configure" --disable-install-doc --disable-shared "${HOST_ARGS[@]}" CFLAGS="$HOST_CFLAGS" \
    > configure.log 2>&1 && make -j "$JOBS" miniruby > make.log 2>&1) || fail "Ruby $V cho máy này (xem $HOST/make.log)"
"$HOST/miniruby" "$HERE/ruby-stress.rb" > /dev/null || fail "miniruby của máy này không qua ruby-stress.rb"

# --- 3. for Android arm64: libruby-static.a --------------------------------------------------------------------------
log "dựng cho Android"
LENIENT="-Wno-error=implicit-function-declaration -Wno-error=int-conversion -Wno-error=incompatible-pointer-types"
LENIENT="$LENIENT -Wno-error=implicit-int -Wno-error=return-type -Wno-error=incompatible-function-pointer-types"
CROSS=(--host=aarch64-linux-android --build=x86_64-pc-linux-gnu --disable-shared --disable-install-doc
    "CC=$TC/bin/aarch64-linux-android$API-clang" "AR=$TC/bin/llvm-ar" "RANLIB=$TC/bin/llvm-ranlib" "NM=$TC/bin/llvm-nm"
    "STRIP=$TC/bin/llvm-strip" ac_cv_func_setpgrp_void=yes ac_cv_func_getpgrp_void=yes ac_cv_func_memcmp_working=yes
    rb_cv_binary_elf=yes)
if [ "$V" = 1.9 ]; then
    ANDROID_CFLAGS="-O2 -fPIC $LENIENT"
    MINI="$HOST/miniruby -I$SRC/lib -I. -r./aarch64-linux-android-fake"
    (cd "$AND" && "$SRC/configure" "${CROSS[@]}" "--with-baseruby=$HOST/miniruby" --disable-rubygems \
        "--with-out-ext=$NO_EXT" "OBJDUMP=$TC/bin/llvm-objdump" "CFLAGS=$ANDROID_CFLAGS" > configure.log 2>&1 \
        && make -j "$JOBS" "MINIRUBY=$MINI" "BASERUBY=$HOST/miniruby -I$SRC/lib" libruby-static.a main.o \
        > make.log 2>&1) || fail "Ruby 1.9 cho Android (xem $AND/make.log)"
else
    ANDROID_CFLAGS="-O1 -fPIC -fno-strict-aliasing -std=gnu89 $LENIENT"
    MINI="$HOST/miniruby -I$SRC/lib"
    (cd "$AND" && "$SRC/configure" "${CROSS[@]}" --disable-pthread rb_cv_stack_grow_dir=-1 ac_cv_c_bigendian=no \
        "CFLAGS=$ANDROID_CFLAGS" > configure.log 2>&1 \
        && make -j "$JOBS" "MINIRUBY=$MINI" libruby-static.a main.o > make.log 2>&1) \
        || fail "Ruby 1.8 cho Android (xem $AND/make.log)"
fi
# shellcheck source=/dev/null
. "$HERE/ext.sh" # zlib, and for Ruby 1.9 the encodings, into libruby-static.a

# --- 4. the Android build runs, under qemu: its own version, the stress script with the same answer, what ext.sh
#        built in, and the collector keeps what only a register refers to ----------------------------------------------
"$TC/bin/aarch64-linux-android$API-clang" -static -O1 -o "$AND/ruby-static" "$AND/main.o" "$AND/libruby-static.a" \
    -lz -ldl -lm || fail "không liên kết được bản chạy thử"
version=$(qemu-aarch64-static "$AND/ruby-static" -v)
grep -q 'aarch64-linux-android' <<< "$version" || fail "bản Android không chạy dưới qemu: $version"
want=$("$HOST/miniruby" "$HERE/ruby-stress.rb" | sed 's/ on .*//')
got=$(qemu-aarch64-static "$AND/ruby-static" "$HERE/ruby-stress.rb" | sed 's/ on .*//')
[ -n "$want" ] && [ "$got" = "$want" ] || fail "ruby-stress.rb trên bản Android: '$got', trên máy này: '$want'"
log "$version: ruby-stress.rb qua ($got)"
qemu-aarch64-static "$AND/ruby-static" "$HERE/ext-check.rb" > "$AND/ext-check.log" 2>&1 \
    || fail "zlib hoặc bảng mã dựng sẵn không chạy đúng (xem $AND/ext-check.log)"
log "$(tail -n 1 "$AND/ext-check.log")"
# the scripts mkxp-z loads before a game on this Ruby (app/src/main/assets/agvn/mkxp-z/old)
qemu-aarch64-static "$AND/ruby-static" "$HERE/test-old-preload.rb" > "$AND/test-old-preload.log" 2>&1 \
    || fail "script nạp trước cho Ruby cũ không chạy đúng (xem $AND/test-old-preload.log)"
log "$(tail -n 1 "$AND/test-old-preload.log")"
"$TC/bin/aarch64-linux-android$API-clang" -static -O2 -o "$AND/registers-probe" "$HERE/registers-probe.c"
qemu-aarch64-static "$AND/registers-probe" | sed "s/^/[AGVN ruby $V] /"
if [ "$V" = 1.9 ]; then TEST_FLAGS=("-I$SRC/include" "-I$AND/.ext/include/aarch64-linux-android")
else TEST_FLAGS=(-DAGVN_RUBY_18 "-I$SRC" "-I$AND"); fi
"$TC/bin/aarch64-linux-android$API-clang" -static -O2 -Wno-compound-token-split-by-macro "${TEST_FLAGS[@]}" \
    -o "$AND/gc-registers-test" "$HERE/gc-registers-test.c" "$AND/libruby-static.a" -lz -ldl -lm \
    || fail "không dựng được gc-registers-test"
qemu-aarch64-static "$AND/gc-registers-test" > "$AND/gc-registers-test.log" 2>&1 \
    || fail "bộ dọn rác bỏ sót vật chỉ còn trong thanh ghi (xem $AND/gc-registers-test.log)"
log "$(tail -n 1 "$AND/gc-registers-test.log")"

# --- 5. headers, library and a pkg-config file where mkxp-z's build finds them ---------------------------------------
mkdir -p "$OUT/lib/pkgconfig" "$OUT/include"
cp "$AND/libruby-static.a" "$OUT/lib/"
if [ "$V" = 1.9 ]; then
    cp -r "$SRC/include/ruby.h" "$SRC/include/ruby" "$OUT/include/"
    mkdir -p "$OUT/include/arch" && cp -r "$AND/.ext/include/aarch64-linux-android/ruby" "$OUT/include/arch/"
    CFLAGS_PC="-I\${prefix}/include/arch -I\${prefix}/include"; FULL=1.9.3
else
    cp "$SRC"/*.h "$AND/config.h" "$OUT/include/"
    CFLAGS_PC="-I\${prefix}/include"; FULL=1.8.7
fi
cat > "$OUT/lib/pkgconfig/ruby-$V.pc" << PC
prefix=$OUT
Name: Ruby
Description: Ruby $FULL, static, for Android arm64 (AGVN Player)
Version: $FULL
Cflags: $CFLAGS_PC
Libs: -L\${prefix}/lib -lruby-static -ldl -lm
PC
# no -lz above: the zlib that Ruby's Zlib calls is the one mkxp-z builds for itself and links in whole
log "xong: $OUT"
