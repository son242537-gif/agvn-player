#!/bin/bash
# AGVN Player (agvn.io) - MIT License (see LICENSE).
# Checks libagvnbcn.so (app/src/main/cpp/agvn/bcn) on a PC whose graphics card reads BCn textures, without a phone:
#   bash scripts/agvn/bcn/run-test.sh [number of the GPU, 0 for the first]
# Needs glslangValidator, the Vulkan headers and loader, and a C++17 compiler (CXX="zig c++" in Git Bash on Windows).
set -euo pipefail
here=$(cd "$(dirname "$0")" && pwd)
src=$here/../../../app/src/main/cpp/agvn/bcn
work=$(mktemp -d)
trap 'rm -rf "$work"' EXIT
for name in bc123 bc45 bc6 bc7; do
  glslangValidator -V --vn bcn_$name -o "$work/bcn_$name.h" "$src/$name.comp" > /dev/null
done
glslangValidator -V --vn read_comp -o "$work/read_comp.h" "$here/read.comp" > /dev/null
cxx="${CXX:-g++} -std=c++17 -O2 -Wall -Wextra ${CXXFLAGS:-}"
if [ "${OS:-}" = Windows_NT ]; then # a DLL has to name what it gives, and finds dlopen elsewhere
  echo "EXPORTS vkNegotiateLoaderLayerInterfaceVersion" > "$work/layer.def"
  $cxx -shared -I"$work" -o "$work/libagvnbcn.so" "$src"/*.cpp "$work/layer.def"
  $cxx -I"$work" -o "$work/compare" "$here/compare.cpp"
else
  $cxx -fPIC -shared -I"$work" -o "$work/libagvnbcn.so" "$src"/*.cpp -lpthread
  $cxx -I"$work" -o "$work/compare" "$here/compare.cpp" -ldl
fi
cat > "$work/layer.json" <<END
{"file_format_version": "1.1.2", "layer": {"name": "VK_LAYER_AGVN_bcn", "type": "GLOBAL",
 "library_path": "./libagvnbcn.so", "api_version": "1.3.0", "implementation_version": "1", "description": "test"}}
END
cd "$work"
VK_LAYER_PATH=. AGVN_BCN_ALL=1 ./compare "${1:-0}"
