# Copyright (c) 2026 agvn.io — MIT License (see LICENSE).
"""What a phone's screen shows, for thu-tren-may.py: whether a game has drawn, and what the app says over it."""
import re
import struct
import xml.etree.ElementTree as ElementTree
import zlib
from collections import Counter

from phone_adb import Lost

DRAWN = 0.01  # share of the middle that is not one colour: 0 to 0.4 % on blank screens, 1.3 % for a small logo
LOADING = ("/LaunchStatus", "/TVProgress")  # ids in preloader_dialog.xml and download_progress_dialog.xml


class Shot:
    """A screenshot as screencap sends it: width, height and format, then 4 bytes for each pixel."""

    def __init__(self, data):
        self.data = data
        self.width, self.height, form = struct.unpack_from("<III", data) if len(data) > 16 else (0, 0, 0)
        self.head = len(data) - self.width * self.height * 4
        if form not in (1, 2) or self.head not in (12, 16):
            size = (self.width, self.height, form)
            raise Lost("chưa đọc được ảnh chụp màn hình của máy này (%d x %d, kiểu %d)" % size)

    def drawn(self):
        """True when the middle of the screen is not one colour. The app's own keys and HUD are around the middle."""
        data, colours = self.data, Counter()
        for y in range(self.height * 25 // 100, self.height * 80 // 100, 6):
            row = self.head + y * self.width * 4
            for at in range(row + self.width * 30 // 100 * 4, row + self.width * 70 // 100 * 4, 24):
                colours[data[at] >> 4, data[at + 1] >> 4, data[at + 2] >> 4] += 1
        return 1 - max(colours.values()) / sum(colours.values()) >= DRAWN

    def png(self):
        """The screenshot at half its size, as a PNG."""
        pixels, wide = memoryview(self.data)[self.head:].cast("I"), self.width
        rows = b"".join(b"\0" + pixels[y * wide:(y + 1) * wide:2].tobytes() for y in range(0, self.height, 2))
        size = struct.pack(">IIBBBBB", (self.width + 1) // 2, (self.height + 1) // 2, 8, 6, 0, 0, 0)
        parts = [(b"IHDR", size), (b"IDAT", zlib.compress(rows)), (b"IEND", b"")]
        return b"\x89PNG\r\n\x1a\n" + b"".join(struct.pack(">I", len(data)) + kind + data
                                              + struct.pack(">I", zlib.crc32(kind + data)) for kind, data in parts)


def words(phone, shot, middle):
    """The text of the app's loading screens, and with middle all it writes in the middle of the screen: a message, or
    "Đang mở game…". A web game's own text does not count. None when the phone cannot tell: uiautomator waits for a
    screen that rests, and a game's may never."""
    said = phone.shell("cd /data/local/tmp && rm -f agvn.xml; timeout 20 uiautomator dump /data/local/tmp/agvn.xml"
                       " >/dev/null 2>&1; cat agvn.xml 2>/dev/null; rm -f agvn.xml")
    try:
        waiting = [ElementTree.fromstring(said.strip().encode("utf-8"))]
    except ElementTree.ParseError:
        return None
    found = []
    while waiting:
        node = waiting.pop(0)
        if node.get("class") == "android.webkit.WebView":
            continue
        waiting = list(node) + waiting
        text = " ".join(node.get("text", "").split())
        left, top, right, bottom = map(int, re.findall(r"-?\d+", node.get("bounds", "[0,0][0,0]")))
        across, down = (left + right) / 2 / shot.width, (top + bottom) / 2 / shot.height
        inside = middle and 0.25 < across < 0.75 and 0.2 < down < 0.85
        if text and (inside or node.get("resource-id", "").endswith(LOADING)):
            found.append(text)
    return " · ".join(found)[:300]
