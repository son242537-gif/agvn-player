#!/usr/bin/env python3
# Copyright (c) 2026 agvn.io — MIT License (see LICENSE).
"""Đo khung hình của game đang chơi trong AGVN Player có lên màn đều không, bằng số của chính Android.

Dùng: python tools/agvn/do-nhip-khung.py [số giây, mặc định 60]
      python tools/agvn/do-nhip-khung.py --tep <tệp lưu từ dumpsys SurfaceFlinger --timestats -dump>
Cắm máy, vào cảnh cần đo rồi chạy. SurfaceFlinger đếm mỗi khung đứng trên màn bao lâu rồi khung sau mới lên; game đều thì gần
hết các khung nằm ở một mức (30 FPS: 33 ms). FPS trung bình không cho thấy điều đó. Script chỉ đọc số, không đổi gì của
game; bộ đếm timestats của máy được xoá lúc bắt đầu và tắt khi xong. Cách ghi kết quả: phieu-thu-may.md.
"""
import argparse
import re
import sys
import time

from phone_adb import APP, Lost, Phone

STATS = "dumpsys SurfaceFlinger --timestats "
NEAR = 4   # ms: SurfaceFlinger's own steps from 54 ms on; less is not a frame out of step
LONG = 100  # ms: a stutter anyone sees


def layers(dump):
    """The game's screen in a dump: {layer: {ms a frame stayed: how many}}. One layer may come once per refresh rate."""
    found = {}
    for part in re.split(r"(?m)^\s*layerName\s*=\s*", dump)[1:]:
        name, _, rest = part.partition("\n")
        held = re.search(r"present2present histogram is as below:\s*\n((?:\s*\d+ms=\d+)+)", rest)
        if not held or APP not in name or "SurfaceView" not in name:
            continue
        sums = found.setdefault(name.strip(), {})
        for ms, count in re.findall(r"(\d+)ms=(\d+)", held[1]):
            if int(count):
                sums[int(ms)] = sums.get(int(ms), 0) + int(count)
    return found


def evenness(held):
    """Frames, FPS, the usual time a frame stayed (ms), and the percent of frames near it, over it, and very long."""
    frames = sum(held.values())
    left, usual = frames / 2, 0
    for usual in sorted(held):
        left -= held[usual]
        if left <= 0:
            break

    def percent(fits):
        return 100 * sum(n for ms, n in held.items() if fits(ms)) / frames
    return (frames, 1000 * frames / max(1, sum(ms * n for ms, n in held.items())), usual,
            percent(lambda ms: abs(ms - usual) <= NEAR), percent(lambda ms: ms > usual + NEAR), percent(lambda ms: ms >= LONG))


def measure(seconds):
    phone = Phone()
    phone.shell(STATS + "-disable -clear -enable")
    try:
        time.sleep(seconds)
        return phone.shell(STATS + "-dump")
    finally:
        phone.shell(STATS + "-disable -clear")


def main():
    sys.stdout.reconfigure(encoding="utf-8", errors="replace")
    options = argparse.ArgumentParser(description=__doc__, formatter_class=argparse.RawDescriptionHelpFormatter)
    options.add_argument("giay", nargs="?", type=int, default=60)
    options.add_argument("--tep")
    asked = options.parse_args()
    try:
        if asked.tep:
            with open(asked.tep, encoding="utf-8", errors="replace") as f:
                dump = f.read()
        else:
            dump = measure(asked.giay)
    except (Lost, OSError) as e:
        print("Không đo được:", e)
        return 1
    held = max(layers(dump).values(), key=lambda h: sum(h.values()), default=None)
    if not held:
        print("Không thấy hình của game: game Windows phải đang chạy trên màn hình. Máy có thể không có timestats.")
        return 1
    frames, fps, usual, near, over, long = evenness(held)
    print("%d khung, %.1f FPS. Mỗi khung thường đứng %d ms: %.1f%% đúng nhịp, %.1f%% đứng lâu hơn, %.2f%% từ %d ms trở lên."
          % (frames, fps, usual, near, over, long, LONG))
    print("Các mức: " + ", ".join("%d ms × %d" % (ms, held[ms]) for ms in sorted(held)))
    return 0


if __name__ == "__main__":
    sys.exit(main())
