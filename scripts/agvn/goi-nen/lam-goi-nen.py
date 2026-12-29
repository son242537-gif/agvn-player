#!/usr/bin/env python3
# Copyright (c) 2026 agvn.io — MIT License (see LICENSE).
"""Làm nhẹ hai gói nền: bộ hệ thống (imagefs) và Proton 9 bỏ phần gỡ lỗi mà chỉ người viết các thư viện đó cần.

Dùng:  python scripts/agvn/goi-nen/lam-goi-nen.py [--bo-phong-microsoft] [--ra THƯ_MỤC] [--strip TỆP]
Cần:   python -m pip install zstandard   (một lần), và llvm-strip trong Android NDK.

Không tải, không đăng, không đổi gì trong kho mã. Đọc hai gói gốc ở app/src/main/assets (bản dựng đã tải về), cất một bản
vào THƯ_MỤC/goc, làm hai gói mới cùng tên trong THƯ_MỤC, rồi đọc lại gói mới và so từng tệp với gói gốc:
- Thư viện: phần Android nạp vào bộ nhớ (mã, dữ liệu, bảng hàm cho nơi khác gọi) y nguyên từng byte, và còn đủ tên hàm:
  nhật ký văng của Wine ghi "mô-đun!tên hàm" (agvn/AgvnCrashScan).
- Tệp khác y nguyên. Tệp của Wine mà app sửa lúc chạy và nhận ra bằng SHA-256 (agvn/AgvnWinePointer) cũng vậy: bỏ phần
  gỡ lỗi của nó thì chỗ sửa lặng lẽ không còn tác dụng.
- Thứ không ai mở thì bỏ hẳn (UNUSED).
Cuối cùng in dung lượng và đúng những dòng phải đổi sau khi đưa hai gói lên kho: docs/agvn/cap-nhat-ung-dung.md, mục
"Gói nền".
"""
import argparse
import ctypes
import glob
import hashlib
import io
import os
import re
import shutil
import sys
import tarfile
import tempfile

HERE = os.path.dirname(os.path.abspath(__file__))
sys.path.insert(0, HERE)
from thu_vien import debug_bytes, difference, sections, stripped  # noqa: E402

ROOT = os.path.dirname(os.path.dirname(os.path.dirname(HERE)))
ASSETS = os.path.join(ROOT, "app", "src", "main", "assets")
JAVA = os.path.join(ROOT, "app", "src", "main", "java", "com", "winlator", "cmod", "agvn")
# Each package: the SHA-256 it was published with (pins.txt names what the app is built with, one day the lighter ones),
# its name in pins.txt, its name in AgvnSystemSetup.
PACKAGES = {
    "imagefs.tar.zst":
        ("7838756e6a05c91afff68f4bf12aa2780f815877753f8dd354e203e99b9caf8a", "imagefs_sha256", "SYSTEM"),
    "proton-9.0-arm64ec.tar.zst":
        ("5f9375640479a5b2c4c3998fda689bb5085febc8fcdb7b6998c79d925392991a", "proton_arm64ec_sha256", "PROTON"),
}
# MangoHud: the app takes its variable away before every game (GuestProgramLauncherComponent). api_dump: a layer that
# writes down every Vulkan call, with no .json that would let anything load it.
UNUSED = ("usr/lib/mangohud", "usr/share/doc/mangohud", "usr/share/vulkan/implicit_layer.d/MangoHud.aarch64.json",
          "usr/share/icons/hicolor/scalable/apps/io.github.flightlessmango.mangohud.svg",
          "usr/share/metainfo/io.github.flightlessmango.mangohud.metainfo.xml", "usr/lib/libVkLayer_api_dump.so")
FONTS = "usr/share/fonts/truetype/ms"
BLOCK = 4096  # what a phone's storage hands out


def known_by_their_bytes():
    """Wine's libraries that the app patches where their SHA-256 is the one it knows."""
    found = set()
    for path in glob.glob(os.path.join(JAVA, "*.java")):
        with open(path, encoding="utf-8") as f:
            source = f.read()
        if "SHA256" in source:
            found.update(re.findall(r'"(lib/wine/[^"]+\.so)"', source))
    return found


def files(path):
    """Each entry of a package, with its bytes when it is a file."""
    import zstandard
    with open(path, "rb") as f, zstandard.ZstdDecompressor(max_window_size=1 << 27).stream_reader(f) as tar:
        with tarfile.open(fileobj=tar, mode="r|") as entries:
            for entry in entries:
                yield entry, entries.extractfile(entry).read() if entry.isfile() else None


def is_in(name, places):
    return any(name == place or name.startswith(place + "/") for place in places)


def make(source, target, strip, left_out, known):
    """Writes the lighter package. Returns the libraries that stay as they are, with the reason."""
    import zstandard
    with open(source, "rb") as f:
        window = zstandard.get_frame_parameters(f.read(32)).window_size  # a phone unpacks it with the same memory
    params = zstandard.ZstdCompressionParameters.from_level(22, window_log=window.bit_length() - 1, write_checksum=1)
    kept = {}
    with tempfile.TemporaryDirectory(dir=os.path.dirname(target)) as work, open(target, "wb") as f:
        library = os.path.join(work, "lib.so")
        with zstandard.ZstdCompressor(compression_params=params).stream_writer(f, closefd=False) as packed:
            with tarfile.open(fileobj=packed, mode="w|", format=tarfile.GNU_FORMAT) as out:
                for entry, data in files(source):
                    if is_in(entry.name, left_out):
                        continue
                    if data and debug_bytes(data):
                        light = data if entry.name in known else stripped(strip, data, library)
                        why = "app nhận ra nó bằng SHA-256" if entry.name in known else difference(data, light)
                        if why:
                            kept[entry.name] = why
                        else:
                            data, entry.size = light, len(light)
                    out.addfile(entry, io.BytesIO(data) if data is not None else None)
    return kept


def compare(source, target, left_out):
    """Reads both packages again. Bytes, room on a phone and debug data of the old one, then of the new one."""
    sums, new = ([0, 0, 0], [0, 0, 0]), files(target)
    for entry, data in files(source):
        its = [(sums[0], data)]
        if not is_in(entry.name, left_out):
            other, light = next(new, (tarfile.TarInfo("hết gói"), None))
            for part in ("name", "type", "linkname", "mode", "mtime"):
                if getattr(entry, part) != getattr(other, part):
                    sys.exit("HỎNG: %s có %s khác gói gốc" % (entry.name, part))
            why = "" if data == light else difference(data, light) if sections(data) else "khác gói gốc"
            if why:
                sys.exit("HỎNG: %s: %s" % (entry.name, why))
            its.append((sums[1], light))
        for total, b in its:
            if b is not None:
                total[0] += len(b)
                total[1] += (len(b) + BLOCK - 1) // BLOCK * BLOCK
                total[2] += debug_bytes(b)
    if next(new, None):
        sys.exit("HỎNG: gói mới thừa tệp")
    return sums


def sha256(path):
    with open(path, "rb") as f:
        return hashlib.file_digest(f, "sha256").hexdigest()


def original(name, folder):
    """The package as it was published: the copy kept the last time, else what the build downloaded."""
    kept = os.path.join(folder, "goc", name)
    for path in (kept, os.path.join(ASSETS, name)):
        if os.path.isfile(path) and sha256(path) == PACKAGES[name][0]:
            if path != kept:
                os.makedirs(os.path.dirname(kept), exist_ok=True)
                shutil.copyfile(path, kept)
            return kept
    sys.exit("Không thấy %s gốc. Đặt nó vào %s (SHA-256 %s)." % (name, os.path.dirname(kept), PACKAGES[name][0]))


def find_strip():
    sdk, settings = os.environ.get("ANDROID_HOME", ""), os.path.join(ROOT, "local.properties")
    if not sdk and os.path.isfile(settings):
        with open(settings, encoding="utf-8") as f:
            sdk = "".join(re.findall(r"(?m)^sdk\.dir=(.+)", f.read())).replace("\\:", ":").replace("\\\\", "/")
    found = glob.glob(os.path.join(sdk, "ndk", "*", "toolchains", "llvm", "prebuilt", "*", "bin", "llvm-strip*"))
    return max(found) if found else shutil.which("llvm-strip")


def quietly():
    """The PC stays usable meanwhile: below normal priority, processors 0 to 7 left free."""
    if os.name == "nt":
        kernel = ctypes.windll.kernel32
        kernel.GetCurrentProcess.restype = ctypes.c_void_p
        me = ctypes.c_void_p(kernel.GetCurrentProcess())
        kernel.SetPriorityClass(me, 0x4000)
        kernel.SetProcessAffinityMask(me, ctypes.c_size_t(0x0FFFFF00))


def main():
    sys.stdout.reconfigure(encoding="utf-8", errors="replace")
    ask = argparse.ArgumentParser(description="Làm nhẹ hai gói nền (imagefs, Proton 9). Không tải, không đăng gì.")
    ask.add_argument("--ra", default=os.path.join(ROOT, "app", "agvn-downloads", "goi-nen"), help="nơi để hai gói mới")
    ask.add_argument("--strip", default=find_strip(), help="llvm-strip; không ghi thì lấy trong Android NDK")
    ask.add_argument("--bo-phong-microsoft", action="store_true", help="bỏ cả 18 phông của Microsoft trong imagefs")
    args = ask.parse_args()
    try:
        import zstandard  # noqa: F401
    except ImportError:
        sys.exit("Thiếu zstandard. Chạy một lần: python -m pip install zstandard")
    if not args.strip:
        sys.exit("Không thấy llvm-strip của Android NDK. Chỉ chỗ bằng --strip")
    quietly()
    left_out, known = UNUSED + ((FONTS,) if args.bo_phong_microsoft else ()), known_by_their_bytes()
    pins, sizes = ["scripts/agvn/pins.txt"], ["agvn/AgvnSystemSetup.java"]
    for name, (_, pin, java) in PACKAGES.items():
        source, target = original(name, args.ra), os.path.join(args.ra, name)
        kept = make(source, target, args.strip, left_out, known)
        old, new = compare(source, target, left_out)
        packed = os.path.getsize(target)
        print("%s: %.1f -> %.1f MB trong APK, %.0f -> %.0f MB trên máy, phần gỡ lỗi %.1f -> %.1f MB. Đã so từng tệp: ĐẠT."
              % tuple([name] + [x / 1e6 for x in (os.path.getsize(source), packed, old[1], new[1], old[2], new[2])]))
        for path, why in kept.items():
            print("  để nguyên %s: %s" % (path, why))
        pins.append("  %s=%s" % (pin, sha256(target)))
        sizes.append("  {0}_PACKED = {1:_}L, {0} = {2:.0f} * MB".format(java, packed, new[1] / 1e6))
    print("Hai gói mới ở %s, bản gốc ở %s." % (args.ra, os.path.join(args.ra, "goc")))
    print("\n".join(["Đưa hai gói lên kho xong mới đổi (docs/agvn/cap-nhat-ung-dung.md, mục Gói nền):"] + pins + sizes))


if __name__ == "__main__":
    main()
