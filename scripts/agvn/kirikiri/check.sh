# AGVN Player - sourced by build-krkr2.sh: is libkrkr2yuri.so what AGVN Player may ship? Uses SO, TC, log, fail.
# Copyright (c) 2026 agvn.io - MIT License.

# only Android's own libraries beside it: everything else is inside
NEEDED=$("$TC/bin/llvm-readelf" -d "$SO" | sed -n 's/.*(NEEDED).*\[\(.*\)\]/\1/p' | sort | tr '\n' ' ')
WANTED="libEGL.so libGLESv1_CM.so libGLESv2.so libOpenSLES.so libandroid.so libc.so libdl.so liblog.so libm.so "
[ "$NEEDED" = "$WANTED" ] || fail "thư viện cần thư viện lạ: $NEEDED"

# pages of 16 KB, which phones on Android 15 and later may use
ALIGN=$("$TC/bin/llvm-readelf" -lW "$SO" | awk '$1 == "LOAD" { print $NF }' | sort -u | tr '\n' ' ')
[ "$ALIGN" = "0x4000 " ] || fail "các đoạn LOAD không căn 16 KB: $ALIGN"

# what the Java side calls by name
SYMBOLS=$("$TC/bin/llvm-nm" -D --defined-only "$SO" | awk '{ print $3 }')
KR2=Java_org_tvp_kirikiri2_KR2Activity
for f in JNI_OnLoad Java_org_cocos2dx_lib_Cocos2dxRenderer_nativeInit "${KR2}_onMessageBoxOK" \
    "${KR2}_nativeTouchesBegin" "${KR2}_nativeKeyAction"; do
    grep -qx "$f" <<< "$SYMBOLS" || fail "thư viện thiếu $f"
done

# what patches/0001 took out must be out: the crash-dump upload to a third party's server, the link to a web page,
# the crash reporter, and unRAR
TEXT=$(strings -n 6 "$SO")
for s in avgfun upload_dump Kirikiroid2_patch google_breakpad RAROpenArchive 'RAR registered'; do
    if grep -q "$s" <<< "$TEXT"; then fail "thư viện còn chứa \"$s\""; fi
done
# and what they put in is in: the game AGVN Player opened starts at once, from the engine's files in the APK
for s in getStartupPath agvn/krkr2; do
    grep -q "$s" <<< "$TEXT" || fail "thư viện thiếu \"$s\" của bản vá AGVN"
done
grep -q 'FFmpeg version\|Lavc57' <<< "$TEXT" || fail "thư viện không có FFmpeg"
log "thư viện đạt các kiểm tra"
