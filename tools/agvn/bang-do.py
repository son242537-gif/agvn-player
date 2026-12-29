#!/usr/bin/env python3
# Copyright (c) 2026 agvn.io — MIT License (see LICENSE).
"""Bảng đo mỗi tuần: bao nhiêu ca hỗ trợ trên 1.000 lượt tải app, theo bản và theo nhóm lỗi.

Dùng:  python tools/agvn/bang-do.py C:\\AGVN\\ca-ho-tro.csv
Tệp ca là bảng anh tự xuất (Google Trang tính, hoặc Excel lưu kiểu "CSV UTF-8"), mỗi ca một dòng, có ba cột tên "ngày"
(29/12/2026 hoặc 2026-12-29), "bản" (0.1.147; bỏ trống khi khách không nói) và "nhóm" (tên nhóm lỗi, viết ngắn); thêm cột
"xong" (ghi x) thì có tỉ lệ xong. Cột khác không đọc. Để tệp ngoài kho mã, vì đó là chuyện của khách.

Lượt tải lấy từ trang phát hành công khai của app trên GitHub: chỉ đọc, không đăng nhập, không gửi gì của tệp ca. GitHub
chỉ có tổng số tới lúc này, nên mỗi lần chạy script ghi tổng hôm nay vào <tệp ca>.luot-tai.csv; bảng theo tuần là phần
tăng giữa hai lần chạy. Chạy mỗi tuần một lần, cùng một ngày trong tuần.
"""
import argparse
import csv
import datetime
import json
import os
import re
import sys
import unicodedata
import urllib.request
from collections import Counter

RELEASES = "https://api.github.com/repos/son242537-gif/agvn-player/releases?per_page=100&page=%d"
TEST = "bản thử"
UNKNOWN = "không rõ bản"


def plain(text):
    """Lower case, no accents: "Nhóm " and "nhom" are one name of a column."""
    text = unicodedata.normalize("NFD", text.strip().lower().replace("đ", "d"))
    return "".join(c for c in text if not unicodedata.combining(c))


def day(text):
    for form in ("%d/%m/%Y", "%Y-%m-%d"):
        try:
            return datetime.datetime.strptime(text.strip()[:10], form).date()
        except ValueError:
            pass
    return None


def version(text):
    """Test builds of any version share one release (ban-thu), so they are counted as one."""
    found = re.search(r"\d+\.\d+\.\d+", text)
    return TEST if "thu" in plain(text) else found.group() if found else UNKNOWN


def read_cases(path):
    try:
        with open(path, encoding="utf-8-sig", newline="") as f:
            head = f.readline()
            f.seek(0)
            rows = list(csv.DictReader(f, delimiter=max(",;\t", key=head.count)))
    except UnicodeDecodeError:  # Excel's plain "CSV" and its "Unicode Text"
        sys.exit("Tệp ca không phải UTF-8 nên không đọc được. Trong Excel chọn Lưu dưới dạng (Save As), kiểu \"CSV UTF-8\".")
    cases = []
    for line, row in enumerate(rows, 2):
        row = {plain(k): v or "" for k, v in row.items() if k}
        if not {"ngay", "ban", "nhom"} <= set(row):
            sys.exit("Tệp ca phải có ba cột: ngày, bản, nhóm. Đang có: " + ", ".join(row))
        if not any(row.values()):
            continue
        when = day(row["ngay"])
        if not when:
            sys.exit("Dòng %d: không đọc được ngày \"%s\" (viết 29/12/2026)" % (line, row["ngay"]))
        cases.append((when, version(row["ban"]), row["nhom"].strip() or "chưa xếp nhóm", bool(row.get("xong", "").strip())))
    return cases


def fetch():
    releases, page = [], 1
    while True:
        ask = urllib.request.Request(RELEASES % page, headers={"User-Agent": "bang-do"})
        with urllib.request.urlopen(ask, timeout=60) as answer:
            part = json.load(answer)
        releases += part
        if len(part) < 100:
            return releases
        page += 1


def downloads(releases):
    """Times the APK of each version was taken: from the web, and by the app's own update."""
    found = Counter()
    for release in releases:
        name = TEST if release["tag_name"] == "ban-thu" else release["tag_name"].lstrip("v")
        if not release["draft"] and (name == TEST or re.fullmatch(r"[\d.]+", name)):
            found[name] += sum(a["download_count"] for a in release["assets"] if a["name"].endswith(".apk"))
    return found


def remember(path, today, now):
    """{day: {version: downloads so far}} of each run, this one included."""
    kept = {}
    if os.path.isfile(path):
        with open(path, encoding="utf-8", newline="") as f:
            for when, name, count in csv.reader(f):
                kept.setdefault(day(when), {})[name] = int(count)
    kept[today] = dict(now)
    with open(path, "w", encoding="utf-8", newline="") as f:
        csv.writer(f).writerows((when, name, count) for when in sorted(kept) for name, count in kept[when].items())
    return kept


def rate(cases, taken):
    return "%.1f" % (1000 * cases / taken) if taken else "-"


def table(title, head, rows):
    return ["", "**%s**" % title, "", "| " + " | ".join(head) + " |", "|" + "---|" * len(head)] \
        + ["| " + " | ".join(str(c) for c in row) + " |" for row in rows]


def report(cases, now, kept, columns=5):
    order = sorted((v for v in {c[1] for c in cases} if v in now), key=lambda v: [int(n) for n in re.findall(r"\d+", v)] or [9999], reverse=True)
    groups = [g for g, _ in Counter(c[2] for c in cases).most_common()]
    by, done = Counter((c[1], c[2]) for c in cases), Counter(c[1] for c in cases if c[3])
    total = Counter(c[1] for c in cases)
    out = table("Theo bản", ("Bản", "Lượt tải", "Ca", "Ca trên 1.000 lượt tải", "Đã xong"),
                [(v, now.get(v, "-"), total[v], rate(total[v], now.get(v)), "%d%%" % (100 * done[v] / total[v]))
                 for v in order + sorted(set(total) - set(order))])
    out += table("Theo nhóm lỗi, ca trên 1.000 lượt tải của từng bản", ["Nhóm", "Tổng số ca"] + order[:columns],
                 [[g, sum(by[v, g] for v in total)] + [rate(by[v, g], now[v]) for v in order[:columns]] for g in groups])
    days = sorted(kept)[-columns:]
    weeks = [(a, b, sum(max(0, n - kept[a].get(v, 0)) for v, n in kept[b].items()),
              Counter(c[2] for c in cases if a < c[0] <= b)) for a, b in zip(days, days[1:])]
    if weeks:
        head = ["%s-%s" % (a.strftime("%d/%m"), b.strftime("%d/%m")) for a, b, _, _ in weeks]
        out += table("Theo tuần, ca trên 1.000 lượt tải mới", ["Nhóm"] + head,
                     [["Lượt tải mới"] + [w[2] for w in weeks], ["Mọi nhóm"] + [rate(sum(w[3].values()), w[2]) for w in weeks]]
                     + [[g] + [rate(w[3][g], w[2]) for w in weeks] for g in groups])
    else:
        out += ["", "Bảng theo tuần có từ lần chạy sau: hôm nay mới ghi mốc đầu tiên."]
    return "\n".join(out[1:])


def main():
    sys.stdout.reconfigure(encoding="utf-8", errors="replace")
    ask = argparse.ArgumentParser(description="Ca hỗ trợ trên 1.000 lượt tải, theo bản và theo nhóm lỗi.")
    ask.add_argument("ca", help="tệp .csv có cột ngày, bản, nhóm (và xong)")
    ask.add_argument("--phat-hanh", help="đọc danh sách bản phát hành từ tệp JSON này, không hỏi GitHub")
    ask.add_argument("--hom-nay", default=datetime.date.today().isoformat(), help=argparse.SUPPRESS)
    args = ask.parse_args()
    cases = read_cases(args.ca)
    if args.phat_hanh:
        with open(args.phat_hanh, encoding="utf-8") as f:
            now = downloads(json.load(f))
    else:
        now = downloads(fetch())
    print(report(cases, now, remember(args.ca + ".luot-tai.csv", day(args.hom_nay), now)))


if __name__ == "__main__":
    main()
