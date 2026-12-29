"""Tests for scripts/agvn/goi-nen: a lighter base package must hold the same programs. The checks are tried on a small
library made here; the whole run, on two small packages, needs the zstandard module and llvm-strip of an Android NDK, and
is skipped without them.
"""
import hashlib
import importlib.util
import io
import os
import struct
import sys
import tarfile
import tempfile
import unittest
from contextlib import redirect_stdout

ROOT = os.path.dirname(os.path.dirname(os.path.dirname(os.path.dirname(os.path.abspath(__file__)))))
HERE = os.path.join(ROOT, "scripts", "agvn", "goi-nen")
sys.path.insert(0, HERE)
import thu_vien  # noqa: E402

spec = importlib.util.spec_from_file_location("lam_goi_nen", os.path.join(HERE, "lam-goi-nen.py"))
goi_nen = importlib.util.module_from_spec(spec)
spec.loader.exec_module(goi_nen)
READY = importlib.util.find_spec("zstandard") and goi_nen.find_strip()


def library(debug=b"where each line of the source went " * 200, code=b"\x1f\x20\x03\xd5" * 8, inner=b"agvn_inner",
            dynamic_section=6):
    """An arm64 library: a function other libraries call, one only its own names tell of, debug data, and after it a
    part as patchelf adds one, which moves up when the debug data goes."""
    out, rows, names = bytearray(64 + 3 * 56), [bytes(64)], bytearray(b"\0")

    def put(name, kind, data, flags=0, link=0, info=0, align=1, entry=0):
        out.extend(bytes(-len(out) % align))
        at, name_at = len(out), len(names)
        names.extend(name + b"\0")
        out.extend(data)
        rows.append(struct.pack("<IIQQQQIIQQ", name_at, kind, flags, at if flags else 0, at, len(data), link, info, align, entry))
        return at

    def symbol(name, info, section, value, size):
        return struct.pack("<IBBHQQ", name, info, 0, section, value, size)

    text = 64 + 3 * 56 + 16  # the first section, after the headers
    strings = put(b".dynstr", 3, b"\0agvn_open\0".ljust(16, b"\0"), 2)
    dynsym = put(b".dynsym", 11, bytes(24) + symbol(1, 0x12, 3, text + 48, 16), 2, 1, 1, 8, 24)
    put(b".text", 1, code, 6, align=16)
    tags = [(5, strings), (6, dynsym), (10, 16), (11, 24), (0, 0)]
    dynamic = put(b".dynamic", dynamic_section, b"".join(struct.pack("<QQ", *t) for t in tags), 3, 1, 0, 8, 16)
    put(b".debug_gdb_scripts", 1, b"\1agvn.py\0", 2)  # Rust's, in what is mapped
    loaded = len(out)
    if debug:
        put(b".debug_line", 1, debug)
    late = put(b".late", 1, b"by patchelf", 2, align=4096)
    link = len(rows) + 1
    put(b".symtab", 2, bytes(24) + symbol(1, 0x02, 3, text + 64, 16) + symbol(12, 0x12, 3, text + 48, 16), 0, link, 2, 8, 24)
    put(b".strtab", 3, b"\0" + inner + b"\0agvn_open\0")
    put(b".shstrtab", 3, bytes(names) + b".shstrtab\0")
    out.extend(bytes(-len(out) % 8))
    struct.pack_into("<16sHHIQQQIHHHHHH", out, 0, b"\x7fELF\x02\x01\x01", 3, 183, 1, 0, 64, len(out), 0, 64, 56, 3, 64,
                     len(rows), len(rows) - 1)
    struct.pack_into("<IIQQQQQQ", out, 64, 1, 7, 0, 0, 0, loaded, loaded, 0x4000)
    struct.pack_into("<IIQQQQQQ", out, 120, 2, 6, dynamic, dynamic, dynamic, 80, 80, 8)
    struct.pack_into("<IIQQQQQQ", out, 176, 1, 4, late, 0x10000, 0x10000, 11, 11, 4096)
    rows[-4] = rows[-4][:16] + struct.pack("<Q", 0x10000) + rows[-4][24:]
    return bytes(out) + b"".join(rows)


class ALibrary(unittest.TestCase):
    def test_without_its_debug_data_it_is_the_same(self):
        whole, light = library(), library(debug=b"")
        self.assertEqual((7000, 0), (thu_vien.debug_bytes(whole), thu_vien.debug_bytes(light)))
        self.assertTrue(thu_vien.loader_accepts(whole))
        self.assertEqual("", thu_vien.difference(whole, light))

    def test_what_it_must_not_lose(self):
        whole = library()
        self.assertIn("bộ nhớ", thu_vien.difference(whole, library(b"", code=b"\x1f\x20\x03\xd5" * 7 + b"\xc0\x03\x5f\xd6")))
        self.assertIn("tên hàm", thu_vien.difference(whole, library(b"", inner=b"agvn_other")))
        self.assertIn("Android", thu_vien.difference(whole, library(b"", dynamic_section=1)))

    def test_other_files_have_no_debug_data(self):
        for other in (b"", b"MZ" + bytes(200), b"\x7fELF\x01" + bytes(200), "chữ".encode()):
            self.assertEqual(0, thu_vien.debug_bytes(other))


class TheRun(unittest.TestCase):
    def test_a_file_the_app_knows_by_its_bytes_is_left_alone(self):
        self.assertIn("lib/wine/aarch64-unix/win32u.so", goi_nen.known_by_their_bytes())

    @unittest.skipUnless(READY, "needs python -m pip install zstandard, and llvm-strip of an Android NDK")
    def test_two_packages(self):
        import zstandard
        with tempfile.TemporaryDirectory() as folder:
            goi_nen.ASSETS = os.path.join(folder, "assets")
            os.mkdir(goi_nen.ASSETS)
            contents = ({"usr/lib/liba.so": library(), "usr/share/readme": b"text", "usr/lib/mangohud/libMangoHud.so": library(),
                         goi_nen.FONTS + "/simsun.ttc": b"font"},
                        {"lib/wine/aarch64-unix/win32u.so": library(), "lib/wine/aarch64-unix/ntdll.so": library()})
            for name, inside in zip(goi_nen.PACKAGES, contents):
                with open(os.path.join(goi_nen.ASSETS, name), "wb") as f, \
                        zstandard.ZstdCompressor(level=3).stream_writer(f) as packed, \
                        tarfile.open(fileobj=packed, mode="w|") as tar:
                    link = tarfile.TarInfo("lib")
                    link.type, link.linkname = tarfile.SYMTYPE, "usr/lib"
                    tar.addfile(link)
                    for path, data in inside.items():
                        entry = tarfile.TarInfo(path)
                        entry.size, entry.mode, entry.mtime = len(data), 0o750, 1_700_000_000
                        tar.addfile(entry, io.BytesIO(data))
                goi_nen.PACKAGES[name] = (goi_nen.sha256(f.name),) + goi_nen.PACKAGES[name][1:]
            out = os.path.join(folder, "ra")
            said = self.run_it("--ra", out)
            self.assertIn("để nguyên lib/wine/aarch64-unix/win32u.so: app nhận ra nó bằng SHA-256", said)
            system, proton = ({entry.name: data for entry, data in goi_nen.files(os.path.join(out, name))} for name in goi_nen.PACKAGES)
            self.assertEqual({"lib", "usr/lib/liba.so", "usr/share/readme", goi_nen.FONTS + "/simsun.ttc"}, set(system))
            self.assertEqual("", thu_vien.difference(library(), system["usr/lib/liba.so"]))
            for path, debug in (("lib/wine/aarch64-unix/win32u.so", 7000), ("lib/wine/aarch64-unix/ntdll.so", 0)):
                self.assertEqual(debug, thu_vien.debug_bytes(proton[path]))
            for name, (_, pin, java) in goi_nen.PACKAGES.items():
                with open(os.path.join(out, name), "rb") as f:
                    package = f.read()
                self.assertIn("  %s=%s" % (pin, hashlib.sha256(package).hexdigest()), said)
                self.assertIn("{}_PACKED = {:_}L".format(java, len(package)), said)
                self.assertTrue(zstandard.get_frame_parameters(package).has_checksum)
                os.remove(os.path.join(goi_nen.ASSETS, name))  # the build has the lighter ones: the kept copies serve
            self.run_it("--ra", out, "--bo-phong-microsoft")
            self.assertNotIn(goi_nen.FONTS + "/simsun.ttc", [e.name for e, _ in goi_nen.files(os.path.join(out, "imagefs.tar.zst"))])

    def run_it(self, *args):
        argv, sys.argv = sys.argv, ["lam-goi-nen.py", *args]
        try:
            with redirect_stdout(io.TextIOWrapper(io.BytesIO(), encoding="utf-8")) as said:
                goi_nen.main()
                said.seek(0)
                return said.read()
        finally:
            sys.argv = argv


if __name__ == "__main__":
    unittest.main()
