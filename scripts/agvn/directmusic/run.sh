#!/usr/bin/env bash
# Copyright (c) 2026 agvn.io - MIT License (see LICENSE).
#
# Plays MIDI through the DirectMusic DLLs the app ships (Proton 9 or Proton 10, 32-bit) on a PC's Wine, with the
# DLS collection the app's own converter makes, and says which notes came out. No phone is needed: the DLLs are
# plain Windows code, and Wine's sound goes to a file instead of a sound card.
#
#   scripts/agvn/directmusic/run.sh [proton9|proton10] [scan|file] [sound font or .dls]
#
# Needs: wine (9.0, with wine32), i686-w64-mingw32-gcc, a JDK, zstd, python3 with numpy. Run from the repository's
# root after the first build has downloaded the Proton archives. See docs/agvn/nhac-midi.md.
set -euo pipefail

wine_set=${1:-proton9}
mode=${2:-scan}
bank=${3:-app/src/main/assets/soundfonts/wt_210k_G.sf2}
here=$(cd "$(dirname "$0")" && pwd)
repo=$(cd "$here/../../.." && pwd)
work=${AGVN_DM_WORK:-/tmp/agvn-directmusic}
mkdir -p "$work/classes" "$work/dll"
[ -d "/run/user/$(id -u)" ] || mkdir -p "/run/user/$(id -u)" # Debian's wine aborts without it

# the collection: the app's converter on a PC, unless a .dls was given
if [[ $bank == *.dls ]]; then
  dls=$(realpath "$bank")
else
  javac -d "$work/classes" "$repo"/app/src/main/java/com/winlator/cmod/agvn/Agvn{Sf2,Dls,DlsArt,RiffOut}.java \
    "$here/Sf2ToDls.java"
  dls=$work/gm.dls
  java -cp "$work/classes" com.winlator.cmod.agvn.Sf2ToDls "$bank" "$dls"
fi

# the app's DirectMusic DLLs. Wine loads its own copy of a DLL that carries its builtin mark, so the mark goes.
case $wine_set in
  proton9) archive=$repo/app/src/main/assets/proton-9.0-arm64ec.tar.zst ;;
  proton10) archive=$repo/app/src/main/assets/agvn/proton-10.0-4-arm64ec.wcp ;;
  *) echo "proton9 or proton10" >&2; exit 2 ;;
esac
rm -rf "$work/dll/$wine_set" && mkdir -p "$work/dll/$wine_set"
zstd -dc "$archive" | tar -x -C "$work/dll/$wine_set" --wildcards '*i386-windows/dm*.dll'

export WINEPREFIX=$work/prefix WINEDEBUG=-all
export ALSA_CONFIG_PATH=$work/asound.conf
cat > "$ALSA_CONFIG_PATH" <<ALSA
</usr/share/alsa/alsa.conf>
pcm.!default {
  type file
  slave.pcm "null"
  file "$work/out-%r-%c-%f.raw"
  format "raw"
}
ALSA
[ -f "$WINEPREFIX/system.reg" ] || wine wineboot -i >/dev/null 2>&1
python3 - "$work/dll/$wine_set" "$WINEPREFIX/drive_c/windows/syswow64" <<'PY'
import glob, os, sys
for path in glob.glob(sys.argv[1] + '/**/dm*.dll', recursive=True):
    data = bytearray(open(path, 'rb').read())
    assert data[0x40:0x50] == b'Wine builtin DLL', path
    data[0x40:0x50] = b'AGVN test copy  '
    open(os.path.join(sys.argv[2], os.path.basename(path)), 'wb').write(data)
PY
for dll in dmband dmcompos dmime dmloader dmscript dmstyle dmsynth dmusic dmusic32 dswave; do
  wine reg add 'HKCU\Software\Wine\DllOverrides' /v $dll /d native,builtin /f >/dev/null 2>&1
done
wine reg add 'HKCU\Software\Wine\Drivers' /v Audio /d alsa /f >/dev/null 2>&1
for key in 'HKLM\Software\Microsoft\DirectMusic' 'HKLM\Software\Wow6432Node\Microsoft\DirectMusic'; do
  wine reg add "$key" /v GMFilePath /d "Z:${dls//\//\\}" /f >/dev/null 2>&1
done

cd "$work"
rm -f out-*.raw
if [ "$mode" = scan ]; then
  i686-w64-mingw32-gcc -O1 -o dmscan.exe "$here/dmscan.c" -lole32 -ldsound
  wine dmscan.exe 2>&1 | tr -d '\r' | grep -v 'ALSA lib' || true
  python3 "$here/notes.py" out-48000-2-FLOAT_LE.raw 0
else
  i686-w64-mingw32-gcc -O1 -o dmfile.exe "$here/dmfile.c" -lole32
  wine dmfile.exe 2>&1 | tr -d '\r' | grep -v 'ALSA lib' || true
  python3 "$here/notes.py" out-48000-2-FLOAT_LE.raw
fi
