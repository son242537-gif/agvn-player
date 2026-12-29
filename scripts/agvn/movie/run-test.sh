#!/bin/bash
# AGVN Player (agvn.io) - MIT License (see LICENSE).
# Checks libagvnmovie.so (app/src/main/cpp/agvn/movie) on a Windows PC, in Git Bash: every plane still comes out right
# with the layer in, which cuts the copies of the brightness into rows.
#   CXX="zig c++" CXXFLAGS=-I<folder of the Vulkan headers> bash scripts/agvn/movie/run-test.sh
# The plane-copy.exe it leaves in the folder given as the first argument also runs on a phone, as a game of the app.
set -euo pipefail
here=$(cd "$(dirname "$0")" && pwd)
src=$here/../../../app/src/main/cpp/agvn/movie
work=$(mktemp -d)
trap 'rm -rf "$work"' EXIT
cxx="${CXX:-g++} -std=c++17 -O2 -Wall -Wextra ${CXXFLAGS:-}"
echo "EXPORTS vkNegotiateLoaderLayerInterfaceVersion" > "$work/layer.def"
$cxx -shared -o "$work/agvnmovie.dll" "$src"/*.cpp "$work/layer.def"
$cxx -Wno-missing-field-initializers -o "$work/plane-copy.exe" "$here/plane-copy-test.cpp"
if [ -n "${1:-}" ]; then cp "$work/plane-copy.exe" "$1/"; fi
cat > "$work/layer.json" <<END
{"file_format_version": "1.1.2", "layer": {"name": "VK_LAYER_AGVN_movie", "type": "GLOBAL",
 "library_path": "./agvnmovie.dll", "api_version": "1.3.0", "implementation_version": "1", "description": "test"}}
END
cd "$work"
said=$(VK_LAYER_PATH=. VK_INSTANCE_LAYERS=VK_LAYER_AGVN_movie ./plane-copy.exe 2>&1) || { cat plane-copy.txt; echo "$said"; exit 1; }
cat plane-copy.txt
grep -q "row by row" <<< "$said" || { echo "the layer was not in"; exit 1; }
