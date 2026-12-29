#!/usr/bin/env python3
# Copyright (c) 2026 agvn.io — MIT License (see LICENSE).
"""Làm tệp vá: những gì một điện thoại đang ở bản AGVN Player cũ còn thiếu để có đúng tệp APK mới.

Dùng: python tools/agvn/ban-va.py <APK cũ> <APK mới> <tệp vá>
Làm xong, nó ghép lại từ APK cũ và tệp vá rồi so SHA-256 với APK mới; khác một byte là không có tệp vá, mã trả về 1.
dang-ban-cap-nhat.ps1 chạy nó cho vài bản gần nhất (ban-va.ps1), điện thoại ghép bằng AgvnUpdatePatch.java.

A patch is the line "AGVNVA1", then one xz stream: pieces until one of kind 0. Kind 1 is "take so many bytes of the old
APK from there" (two 8-byte numbers, offset and length, the high byte first), kind 2 "these bytes" (an 8-byte length and
the bytes). The pieces make up the new APK from its first byte to its last, its signature too. A file inside an APK that
did not change is there in the same packed bytes, so whole files are taken from the old one, wherever they lie in it.
"""
import hashlib
import lzma
import mmap
import os
import struct
import sys
import zipfile

MAGIC = b"AGVNVA1\n"
OLD, BYTES = 1, 2
CHUNK = 1 << 20
WORTH = 64  # a piece of the old APK this short costs as much as its bytes


def mapped(path):
    with open(path, "rb") as f:
        return mmap.mmap(f.fileno(), 0, access=mmap.ACCESS_READ)


def entries(apk):
    """Every file inside: where its header begins, where its packed bytes do and end, and what tells it from others."""
    with zipfile.ZipFile(apk) as z:
        for i in z.infolist():
            name, extra = struct.unpack_from("<HH", apk, i.header_offset + 26)
            data = i.header_offset + 30 + name + extra
            yield i.header_offset, data, data + i.compress_size, (i.CRC, i.compress_size, i.file_size, i.compress_type)


def same(old, at, new, begin, end):
    size = end - begin
    return at + size <= len(old) and all(old[at + n:at + min(n + CHUNK, size)] == new[begin + n:begin + min(n + CHUNK, size)]
                                         for n in range(0, size, CHUNK))


def pieces(old, new):
    """What the new APK is made of, in order: (begin, end, where in the old one, or None for its own bytes)."""
    there = {key: (head, data) for head, data, _, key in entries(old)}
    found = []
    for head, data, end, key in sorted(entries(new)):
        if key not in there:
            continue
        old_head, old_data = there[key]
        begin, at = data, old_data
        if data - head == old_data - old_head and old[old_head:old_data] == new[head:data]:
            begin, at = head, old_head
        if end - begin < WORTH or not same(old, at, new, begin, end):
            continue
        if found and found[-1][1] == begin and found[-1][2] + found[-1][1] - found[-1][0] == at:
            found[-1] = (found[-1][0], end, found[-1][2])
        else:
            found.append((begin, end, at))
    done = 0
    for begin, end, at in found:
        if begin > done:
            yield done, begin, None
        yield begin, end, at
        done = end
    if done < len(new):
        yield done, len(new), None


def make(old, new, out):
    out.write(MAGIC)
    with lzma.open(out, "wb", preset=6) as packed:
        for begin, end, at in pieces(old, new):
            if at is not None:
                packed.write(struct.pack(">BQQ", OLD, at, end - begin))
                continue
            packed.write(struct.pack(">BQ", BYTES, end - begin))
            for n in range(begin, end, CHUNK):
                packed.write(new[n:min(n + CHUNK, end)])
        packed.write(b"\0")


def rebuilt(old, patch):
    """The new APK, a chunk at a time, as the phone puts it together."""
    if patch.read(len(MAGIC)) != MAGIC:
        raise ValueError("not a patch")
    with lzma.open(patch) as packed:
        while True:
            kind = packed.read(1)
            if kind == b"\0":
                return
            at = struct.unpack(">Q", packed.read(8))[0] if kind[0] == OLD else None
            left = struct.unpack(">Q", packed.read(8))[0]
            while left:
                part = packed.read(min(left, CHUNK)) if at is None else old[at:at + min(left, CHUNK)]
                if not part:
                    raise ValueError("the patch ends early")
                yield part
                left -= len(part)
                at = at + len(part) if at is not None else None


def digest(chunks):
    sha = hashlib.sha256()
    for chunk in chunks:
        sha.update(chunk)
    return sha.hexdigest()


def main(old_path, new_path, patch_path):
    sys.stdout.reconfigure(encoding="utf-8", errors="replace")
    old, new = mapped(old_path), mapped(new_path)
    with open(patch_path, "wb") as f:
        make(old, new, f)
    with open(patch_path, "rb") as f:
        right = digest(rebuilt(old, f)) == digest(new[n:n + CHUNK] for n in range(0, len(new), CHUNK))
    if not right:
        os.remove(patch_path)
        print("Tệp vá ghép lại không ra đúng APK mới: đã bỏ.")
        return 1
    print("Tệp vá: %.1f MB, ghép lại đúng từng byte." % (os.path.getsize(patch_path) / 1e6))
    return 0


if __name__ == "__main__":
    if len(sys.argv) != 4:
        sys.exit(__doc__)
    sys.exit(main(*sys.argv[1:]))
