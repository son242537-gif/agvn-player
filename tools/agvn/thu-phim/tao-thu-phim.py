#!/usr/bin/env python3
"""Tạo thư mục "game" để thử phim trên điện thoại: WebView của máy có nhảy tới giữa phim được không, theo cách nào.

  python tao-thu-phim.py <thu_muc_ra> [--ffmpeg C:\\duong\\dan\\ffmpeg.exe]

Thư mục ra có index.html và bốn phim do ffmpeg vẽ (khoảng 130 MB): chép vào điện thoại, thêm vào AGVN Player như một game
web rồi mở, đợi khoảng 3 phút, chụp bảng kết quả. Các bước và cách đọc bảng: docs/agvn/phieu-thu-may.md, lượt 7.
Không dùng mạng. Copyright (c) 2026 agvn.io - MIT License.
"""
import argparse
import os
import shutil
import subprocess

HERE = os.path.dirname(os.path.abspath(__file__))
# noise, so that a film of a minute is far larger than what a player reads ahead
SOURCE = "testsrc2=size=1280x720:rate=30,noise=alls=20:allf=t"
MP4 = ["-c:v", "libx264", "-preset", "veryfast", "-b:v", "6M", "-maxrate", "6M", "-bufsize", "6M", "-pix_fmt", "yuv420p", "-g", "60"]
WEBM = ["-c:v", "libvpx", "-deadline", "realtime", "-cpu-used", "8", "-b:v", "6M", "-g", "60"]
FILMS = [("dau.mp4", 60, MP4 + ["-movflags", "+faststart"]), ("cuoi.mp4", 60, MP4), ("phim.webm", 60, WEBM), ("lap.webm", 2, WEBM)]


def main():
    ap = argparse.ArgumentParser(description=__doc__, formatter_class=argparse.RawDescriptionHelpFormatter)
    ap.add_argument("ra")
    ap.add_argument("--ffmpeg", default=shutil.which("ffmpeg"))
    args = ap.parse_args()
    if not args.ffmpeg:
        ap.error("không thấy ffmpeg, chỉ đường dẫn bằng --ffmpeg")
    os.makedirs(args.ra, exist_ok=True)
    shutil.copyfile(os.path.join(HERE, "index.html"), os.path.join(args.ra, "index.html"))
    with open(os.path.join(args.ra, "byte.bin"), "wb") as f:
        f.write(bytes(range(256)))
    for name, seconds, how in FILMS:
        subprocess.run([args.ffmpeg, "-v", "error", "-y", "-f", "lavfi", "-i", SOURCE, "-t", str(seconds), "-threads", "4", *how,
                        os.path.join(args.ra, name)], check=True)
        print("%s: %.1f MB" % (name, os.path.getsize(os.path.join(args.ra, name)) / 1048576))


if __name__ == "__main__":
    main()
