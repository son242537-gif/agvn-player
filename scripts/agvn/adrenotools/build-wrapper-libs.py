# Copyright (c) 2026 agvn.io — MIT License (see LICENSE).
"""
Builds the games' own libadrenotools.so and libhook_impl.so (CMakeLists.txt) and puts them in place of the ones in
app/src/main/assets/graphics_driver/wrapper.tzst: python3 build-wrapper-libs.py. Windows or Linux; needs ANDROID_HOME
with NDK 29.0.14206865 and CMake 3.22.1, the module zstandard, and scripts/agvn/prepare-native-deps.sh run once.

Every other byte of the archive stays: the other files, their order, and all the two files' headers say but the size.
The same sources give the same package. A new package needs its new name in the marker that phones compare
(XServerDisplayActivity.extractGraphicsDriverFiles), or a phone in use keeps the old one: the last line printed is that
name, and AgvnWrapperPackageTest holds the two together. Run test-android17.py on the libraries it leaves in {work}.
"""
import hashlib, io, os, re, subprocess, sys

import zstandard

NAMES = ('libadrenotools.so', 'libhook_impl.so')
here = os.path.dirname(os.path.abspath(__file__))
repo = os.path.normpath(os.path.join(here, '..', '..', '..'))
package = os.path.join(repo, 'app', 'src', 'main', 'assets', 'graphics_driver', 'wrapper.tzst')
work = os.path.join(repo, 'build', 'agvn-adrenotools')
sdk = os.environ.get('ANDROID_HOME', '/opt/android-sdk').replace('\\', '/')
ndk = sdk + '/ndk/29.0.14206865'
exe = '.exe' if os.name == 'nt' else ''
tools = ndk + '/toolchains/llvm/prebuilt/' + ('windows' if exe else 'linux') + '-x86_64/bin/llvm-'


def run(*command):
    done = subprocess.run(command, capture_output=True, text=True, encoding='utf-8', errors='replace')
    if done.returncode: sys.exit(done.stdout + done.stderr)
    return done.stdout


def build():
    cmake = sdk + '/cmake/3.22.1/bin/'
    run(cmake + 'cmake' + exe, '-G', 'Ninja', '-S', here, '-B', work, '-DCMAKE_MAKE_PROGRAM=' + cmake + 'ninja' + exe,
        '-DCMAKE_TOOLCHAIN_FILE=' + ndk + '/build/cmake/android.toolchain.cmake', '-DANDROID_ABI=arm64-v8a',
        '-DANDROID_PLATFORM=android-28', '-DANDROID_STL=c++_shared', '-DCMAKE_BUILD_TYPE=Release')
    run(cmake + 'cmake' + exe, '--build', work, '--target', 'adrenotools', 'hook_impl')
    return {name: os.path.join(work, 'adrenotools', *(['src', 'hook'] if 'hook' in name else []), name) for name in NAMES}


def looks(path):
    """What the other libraries see of it: the functions it shows and the libraries it needs."""
    functions = re.findall(r' T (\w+)', run(tools + 'nm' + exe, '-D', '--defined-only', path))
    dynamic = run(tools + 'readelf' + exe, '-d', path)
    if os.path.dirname(path) != old and 'INIT_ARRAY' in dynamic: sys.exit(path + ' runs code while it is being loaded')
    return sorted(functions), sorted(re.findall(r'\[(\S+\.so)\]', dynamic))


def files(tar):
    """Each entry of the archive as (header, contents, padding); the empty blocks at its end are entries too."""
    at = 0
    while at < len(tar):
        head = tar[at:at + 512]
        size = int(head[124:136].strip(b'\0 ') or b'0', 8)
        yield head, tar[at + 512:at + 512 + size], -size % 512
        at += 512 + size + -size % 512


with open(package, 'rb') as f: packed = f.read()
tar = zstandard.ZstdDecompressor().stream_reader(io.BytesIO(packed), read_across_frames=True).read()
old = os.path.join(work, 'replaced')
os.makedirs(old, exist_ok=True)
new, out = build(), bytearray()
for head, body, padding in files(tar):
    name = os.path.basename(head[:100].rstrip(b'\0').decode())
    if name in new:
        with open(os.path.join(old, name), 'wb') as f: f.write(body)
        if looks(os.path.join(old, name)) != looks(new[name]): sys.exit(name + ' differs from the one it replaces')
        with open(new.pop(name), 'rb') as f: body = f.read()
        head = bytearray(head)
        head[124:136], head[148:156] = b'%011o\0' % len(body), b' ' * 8
        head[148:156] = b'%06o\0 ' % sum(head)
        padding = -len(body) % 512
    out += head + body + b'\0' * padding
if new: sys.exit('not in the package: ' + ', '.join(new))
if out != tar:
    packed = zstandard.ZstdCompressor(level=19, write_checksum=True).compress(bytes(out))
    with open(package, 'wb') as f: f.write(packed)
print(hashlib.sha1(b'blob %d\0' % len(packed) + packed).hexdigest()[:8], package)
