# AGVN Player - sourced by build-easyrpg.sh: liblcf, then the Player as libeasyrpg.so, checked and put into the app.
# Copyright (c) 2026 agvn.io - MIT License.
export PKG_CONFIG_LIBDIR="$PREFIX/lib/pkgconfig" # the finders of liblcf and the Player ask pkg-config too
lib liblcf "$SRC/liblcf" -DLIBLCF_WITH_ICU=ON -DLIBLCF_WITH_XML=OFF -DLIBLCF_ENABLE_TOOLS=OFF -DLIBLCF_ENABLE_TESTS=OFF \
    -DLIBLCF_UPDATE_MIMEDB=OFF -DLIBLCF_ENABLE_INSTALL=ON

# MIDI by FluidLite with the app's sound font, and EasyRPG's own FM synthesizer when that fails; MP3 by mpg123, Ogg by
# libvorbis, WAV by the built-in reader; speexdsp brings every sound to the phone's rate. What is off has no library
# here: games in .lzh archives, JSON commands of the Maniac patch, Opus, tracker music, text shaping.
# No build id: it is counted over the debug notes too, which name this computer's folders and are stripped afterwards.
log "dựng EasyRPG Player"
rm -rf "$B/player"
cmake -S "$SRC/player" -B "$B/player" "${CM[@]}" -DBUILD_SHARED_LIBS=ON -DPLAYER_TARGET_PLATFORM=SDL2 \
    -DCMAKE_SHARED_LINKER_FLAGS=-Wl,--build-id=none \
    -DPLAYER_ENABLE_TESTS=OFF -DPLAYER_VERSION_APPEND="AGVN Player" \
    -DPLAYER_WITH_FREETYPE=ON -DPLAYER_WITH_HARFBUZZ=OFF -DPLAYER_WITH_LHASA=OFF -DPLAYER_WITH_NLOHMANN_JSON=OFF \
    -DPLAYER_WITH_MPG123=ON -DPLAYER_WITH_OGGVORBIS=ON -DPLAYER_WITH_FLUIDLITE=ON -DPLAYER_ENABLE_FMMIDI=ON \
    -DPLAYER_ENABLE_DRWAV=ON -DPLAYER_AUDIO_RESAMPLER=speexdsp \
    -DPLAYER_WITH_LIBSNDFILE=OFF -DPLAYER_WITH_OPUS=OFF -DPLAYER_WITH_WILDMIDI=OFF -DPLAYER_WITH_FLUIDSYNTH=OFF \
    -DPLAYER_WITH_XMP=OFF -DPLAYER_WITH_NATIVE_MIDI=OFF > "$B/player.log" 2>&1 || fail "cmake Player (xem $B/player.log)"
cmake --build "$B/player" -j "$JOBS" >> "$B/player.log" 2>&1 || fail "dựng Player (xem $B/player.log)"

# --- 4. check the library before it replaces anything --------------------------------------------------------------
LIB="$B/player/libeasyrpg.so"
[ -f "$LIB" ] || fail "không thấy $LIB"
# outputs go to variables first: with pipefail, "cmd | grep -q" fails when grep stops reading early
dynamic=$("$TC/bin/llvm-readelf" -d "$LIB")
exports=$("$TC/bin/llvm-nm" -D --defined-only "$LIB" | awk '{print $3}')
texts=$("$TC/bin/llvm-strings" -n 6 "$LIB")
for need in $(sed -n 's/.*Shared library: \[\(.*\)\]/\1/p' <<< "$dynamic"); do
    case "$need" in libc.so|libm.so|libdl.so|liblog.so|libandroid.so|libz.so|libGLESv1_CM.so|libGLESv2.so|libOpenSLES.so) ;;
        *) fail "libeasyrpg.so cần $need, không phải thư viện có sẵn trên Android";; esac
done
! grep -qE 'RUNPATH|RPATH' <<< "$dynamic" || fail "libeasyrpg.so còn RUNPATH"
for sym in SDL_main JNI_OnLoad Java_com_winlator_cmod_agvn_sdl_SDLActivity_nativeRunMain \
        Java_com_winlator_cmod_agvn_sdl_SDLControllerManager_onNativePadDown \
        Java_com_winlator_cmod_agvn_AgvnEasyRpgActivity_nativeFps; do
    grep -qx "$sym" <<< "$exports" || fail "libeasyrpg.so thiếu $sym"
done
! grep -q '^Java_org_' <<< "$exports" || fail "còn hàm JNI của gói Java khác (SDL: sdl2-java-package.patch)"
! grep -q 'org/libsdl/app/\|org/easyrpg/' <<< "$texts" || fail "còn tên lớp Java của SDL gốc hoặc của app EasyRPG"
for text in ibm-943_P15A-2003 getRtpPath AGVN_EASYRPG_ERROR_FILE AGVN_EASYRPG_ATB_ACTIVE; do
    grep -q "$text" <<< "$texts" || fail "libeasyrpg.so thiếu '$text'"
done
log "libeasyrpg.so: chỉ cần thư viện của Android, xuất SDL_main, JNI_OnLoad và các hàm JNI của com.winlator.cmod.agvn"

# --- 5. install into the app ---------------------------------------------------------------------------------------
mkdir -p "$(dirname "$OUT_SO")" "$ASSETS"
"$TC/bin/llvm-strip" --strip-unneeded -o "$OUT_SO" "$LIB"
"$HERE/licenses.sh" "$SRC" "$ASSETS/easyrpg-license.txt"
SO_SHA=$(sha256sum "$OUT_SO" | cut -c1-64)
if grep -q '^easyrpg_so_sha256=' "$ROOT/scripts/agvn/pins.txt"; then
    sed -i "s/^easyrpg_so_sha256=.*/easyrpg_so_sha256=$SO_SHA/" "$ROOT/scripts/agvn/pins.txt"
else
    echo "easyrpg_so_sha256=$SO_SHA" >> "$ROOT/scripts/agvn/pins.txt"
fi # app/agvn-easyrpg.gradle checks it
log "xong: $OUT_SO ($(du -h "$OUT_SO" | cut -f1), sha256 $SO_SHA, đã ghi vào scripts/agvn/pins.txt)"
