# Copyright (c) 2026 agvn.io — MIT License (see LICENSE).
"""Đọc thư viện Linux / Android 64-bit (ELF), và nói bản bỏ phần gỡ lỗi có mất gì cần dùng không (lam-goi-nen.py)."""
import struct
import subprocess

DYNAMIC = 2  # a kind of segment
SYMBOLS, STRINGS, DYNAMIC_SECTION, DYNAMIC_SYMBOLS = 2, 3, 6, 11  # kinds of section
OF_A_SECTION, OF_A_FILE = 3, 4  # kinds of name
LOADED = ".debug_gdb_scripts"  # called debug data, but Rust's compiler puts it (34 bytes) among what a program maps
SEGMENT = struct.Struct("<IIQQQQQQ")  # kind, flags, place in the file, in memory, the same, bytes, bytes in memory, step


def segments(b):
    start, count = struct.unpack_from("<Q", b, 32)[0], struct.unpack_from("<H", b, 56)[0]
    return [SEGMENT.unpack_from(b, start + i * SEGMENT.size) for i in range(count)]


def sections(b):
    """(name, kind, offset, size, link) of each section of a 64-bit ELF file; none for any other file."""
    if b[:5] != b"\x7fELF\x02":
        return []
    start, (size, count, names) = struct.unpack_from("<Q", b, 40)[0], struct.unpack_from("<HHH", b, 58)
    rows = [struct.unpack_from("<IIQQQQII", b, start + i * size) for i in range(count)]
    return [(text(b, rows[names][4] + r[0]), r[1], r[4], r[5], r[6]) for r in rows]


def text(b, at):
    return b[at:b.index(b"\0", at)].decode("latin-1")


def is_debug(section):
    return section.startswith((".debug", ".zdebug", ".gdb_index")) and section != LOADED


def debug_bytes(b):
    return sum(size for name, _, _, size, _ in sections(b) if is_debug(name))


def image(b):
    """What Android maps of a library, where in memory, byte for byte. Only places in the file are left out: the section
    table and the parts patchelf added at the end move up when the debug data before them goes, by whole pages."""
    plain, start = bytearray(b), struct.unpack_from("<Q", b, 32)[0]
    plain[40:48], plain[60:64] = bytes(8), bytes(4)
    parts = segments(b)
    for i in range(len(parts)):
        plain[start + i * SEGMENT.size + 8:start + i * SEGMENT.size + 16] = bytes(8)
    return [(s[:2], s[2] % max(1, s[7]), s[3:], bytes(plain[s[2]:s[2] + s[5]])) for s in parts]


def loader_accepts(b):
    """What Android's loader asks of the section table since Android 8 (bionic, ElfReader::ReadDynamicSection)."""
    rows, wanted = sections(b), [(s[2], s[5]) for s in segments(b) if s[0] == DYNAMIC]
    found = [r for r in rows if r[1] == DYNAMIC_SECTION][:1]
    return bool(found) and [found[0][2:4]] == wanted and rows[found[0][4]][1] == STRINGS


def names(b):
    """Every function and variable the file names, with its place. Marks inside the debug data are no such names."""
    rows, found = sections(b), []
    for _, kind, offset, size, link in rows:
        if kind in (SYMBOLS, DYNAMIC_SYMBOLS):
            for name, info, _, place, value, length in struct.iter_unpack("<IBBHQQ", b[offset:offset + size]):
                if info & 15 not in (OF_A_SECTION, OF_A_FILE) and not (place < len(rows) and is_debug(rows[place][0])):
                    found.append((kind, text(b, rows[link][2] + name), info, value, length))
    return sorted(found)


def difference(old, new):
    """What a library lost with its debug data that it should have kept; empty when nothing."""
    if image(old) != image(new):
        return "phần nạp vào bộ nhớ đã khác"
    if loader_accepts(old) and not loader_accepts(new):
        return "Android sẽ không mở"
    return "" if names(old) == names(new) else "mất tên hàm"


def stripped(strip, data, library):
    """`data` without its debug data, made by llvm-strip in the file `library`. Every name stays."""
    with open(library, "wb") as f:
        f.write(data)
    subprocess.run([strip, "--strip-debug", "--keep-section=" + LOADED, library], check=True)
    with open(library, "rb") as f:
        return f.read()
