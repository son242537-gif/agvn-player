#!/usr/bin/env bash
# AGVN Player - freedreno's OpenGL from the same Mesa as the Turnip of build-turnip.sh, so both know the same GPUs.
# Output: build/agvn-turnip/opengl_freedreno.tzst = usr/lib/libGL.so.1.5.0 + usr/lib/libgallium-<ver>.so, which goes into
# that Turnip's package: build-turnip.sh build/agvn-turnip/opengl_freedreno.tzst (agvn/AgvnGlPair.java).
# Run first: build-turnip.sh (its Mesa, with its commits, is built again here) and ../zink/build-zink.sh (the imagefs'
# libraries, the X11 headers and the cross file). Linux x86_64 only.
# Mesa has no KGSL in this driver, so it is added from the commit in sources.lock. That commit was made for Mesa 25.3:
# where it does not go into this one, bring it over by hand and save it as opengl-kgsl.patch beside this file.
# Copyright (c) 2026 agvn.io - MIT License.
set -euo pipefail

ROOT=$(git -C "$(dirname "$0")" rev-parse --show-toplevel)
HERE="$ROOT/scripts/agvn/turnip"
WORK="${AGVN_TURNIP_WORK:-$ROOT/build/agvn-turnip}"
ZINK="${AGVN_ZINK_WORK:-$ROOT/build/agvn-zink}"
OUT="$WORK/opengl_freedreno.tzst"
log() { echo "[AGVN OpenGL] $*"; }
fail() { echo "[AGVN OpenGL] LỖI: $*" >&2; exit 1; }
[ -d "$WORK/mesa/.git" ] || fail "chưa có $WORK/mesa (chạy scripts/agvn/turnip/build-turnip.sh trước)"
[ -f "$ZINK/android-aarch64.ini" ] || fail "chưa có $ZINK (chạy scripts/agvn/zink/build-zink.sh trước)"

# --- 1. the same Mesa, KGSL for its OpenGL, and the two patches that keep Mesa off Android's own graphics ------------
SRC="$WORK/mesa-gl"
rm -rf "$SRC" && cp -a "$WORK/mesa" "$SRC"
PATCH="$HERE/opengl-kgsl.patch"
if [ ! -f "$PATCH" ]; then
    read -r _ commit url <<< "$(grep '^kgsl ' "$HERE/sources.lock")"
    git -C "$SRC" fetch -q --depth 2 "$url" "$commit" || fail "không lấy được commit $commit"
    PATCH="$WORK/opengl-kgsl.patch"
    git -C "$SRC" diff --binary "$commit^" "$commit" -- src include meson.build meson.options > "$PATCH"
fi
git -C "$SRC" apply --reject "$PATCH" \
    || fail "phần KGSL không vào được Mesa này. Sửa tay các tệp .rej trong $SRC, rồi lưu thành $HERE/opengl-kgsl.patch"
[ -f "$SRC/src/freedreno/drm/kgsl/kgsl_device.c" ] || fail "thiếu phần KGSL cho OpenGL"
for p in "$ROOT"/scripts/agvn/zink/patches/000[12]-*.patch; do
    patch -d "$SRC" -p1 --forward --no-backup-if-mismatch -s < "$p" || fail "không áp được $(basename "$p")"
done

# --- 2. configure and build, as build-zink.sh does ------------------------------------------------------------------
export PKG_CONFIG_LIBDIR="$ZINK/pkgconfig" PKG_CONFIG_PATH=""
BUILD="$WORK/build-gl"
DEST="$WORK/dest-gl"
rm -rf "$BUILD" "$DEST"
meson setup "$BUILD" "$SRC" --cross-file "$ZINK/android-aarch64.ini" --prefix=/usr --libdir=lib \
    -Dbuildtype=release -Db_ndebug=true -Dstrip=true \
    -Dplatforms=x11 -Dglx=dri -Dgallium-drivers=freedreno -Dvulkan-drivers= -Dfreedreno-kmds=kgsl \
    -Dglvnd=disabled -Degl=disabled -Dgbm=disabled -Dllvm=disabled \
    -Dxmlconfig=disabled -Dexpat=disabled -Dzstd=enabled -Dzlib=disabled \
    -Dlibunwind=disabled -Dvalgrind=disabled -Dlmsensors=disabled -Dandroid-libbacktrace=disabled \
    -Dgallium-va=disabled -Dvideo-codecs= -Dxlib-lease=disabled
ninja -C "$BUILD"
DESTDIR="$DEST" meson install -C "$BUILD" --no-rebuild --quiet

# --- 3. check it, then pack it --------------------------------------------------------------------------------------
GL=$(find "$DEST/usr/lib" -name 'libGL.so*' -type f)
GALLIUM=$(find "$DEST/usr/lib" -name 'libgallium-*.so' -type f)
[ "$(echo "$GL" | wc -l)" = 1 ] && [ -f "$GL" ] && [ -f "$GALLIUM" ] || fail "không thấy libGL và libgallium trong $DEST/usr/lib"
for lib in "$GL" "$GALLIUM"; do
    readelf -d "$lib" | grep -qE 'RUNPATH|RPATH' && fail "$(basename "$lib") còn RUNPATH"
    for need in $(readelf -d "$lib" | sed -n 's/.*Shared library: \[\(.*\)\]/\1/p'); do
        case "$need" in libc.so|libm.so|libdl.so|"$(basename "$GALLIUM")") ;;
            *) [ -e "$ZINK/imagefs/usr/lib/$need" ] || fail "$(basename "$lib") cần $need nhưng imagefs không có";; esac
    done
done
for chip in FD710 'Adreno (TM) 722' FD740 'Adreno (TM) 812' 'Adreno (TM) 825' 'Adreno (TM) 830' 'Adreno (TM) 831' 'Adreno (TM) 840'; do
    grep -qaF "$chip" "$GALLIUM" || fail "driver OpenGL không biết $chip"
done
STAGE="$WORK/stage-gl"
rm -rf "$STAGE" && mkdir -p "$STAGE/usr/lib"
cp "$GL" "$STAGE/usr/lib/libGL.so.1.5.0"
cp "$GALLIUM" "$STAGE/usr/lib/"
chmod 0644 "$STAGE"/usr/lib/*
tar --sort=name --owner=0 --group=0 --numeric-owner --mtime='2026-01-01 00:00Z' --format=gnu \
    -C "$STAGE" -cf - usr | zstd -19 -q -f -o "$OUT"
log "xong: $OUT. Đóng vào gói của Turnip: scripts/agvn/turnip/build-turnip.sh $OUT"
