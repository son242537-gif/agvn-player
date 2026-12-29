#!/usr/bin/env python3
# Copyright (c) 2026 agvn.io — MIT License (see LICENSE).
"""Thử một bản AGVN Player trên điện thoại cắm vào máy tính: mở mỗi cách chạy một game, chụp hình, in ĐẠT hoặc HỎNG.

  python tools/agvn/thu-tren-may.py --cai build/agvn-update/AGVN-Player.apk "windows=Tên thẻ" "html=Tên thẻ" ...
  python tools/agvn/thu-tren-may.py --cai build/agvn-update/AGVN-Player.apk "@C:/duong/dan/game.txt"

Tên thẻ là tên game trong thư viện của app trên điện thoại. Tệp sau dấu @ (UTF-8) giữ mỗi dòng một "cách=tên thẻ",
dòng bắt đầu bằng # là ghi chú. Các cách chạy: windows, html, renpy, renpy7, rgss (RPG Maker XP, VX, VX Ace), easyrpg
(RPG Maker 2000, 2003), krkr2 (KiriKiri), godot, godot48, onscripter (NScripter). Cách nào chưa có game thì cuối cùng script nhắc.

  --cai     cài đè tệp APK này trước (giữ game, save, cài đặt), rồi mở thư viện một lần như người chơi
  --phien   tên ghi vào khoá điện thoại dùng chung. Phiên đang tự giữ khoá thì đưa đúng tên đang ghi trong khoá

ĐẠT: game lên đúng cách chạy, không văng, không báo lỗi, và sau ít nhất nửa phút giữa màn hình có hình. Script không
chạm vào màn hình và không biết hình có đúng không: xem lại hình trong thư mục kết quả.
Mã thoát: 0 đạt hết, 1 có game hỏng hoặc điện thoại rớt kết nối, 2 điện thoại đang có người dùng.
"""
import argparse
import os
import re
import shlex
import sys
import time

from phone_adb import APP, Busy, Lock, Lost, Phone, unity_builds
from phone_screen import Shot, words

RESULTS = os.path.normpath(os.path.join(os.path.dirname(os.path.abspath(__file__)), "../../build/thu-tren-may"))
LIBRARY, ICON = "thu-vien", "com.winlator.cmod.agvn.SplashActivity"
RUNNERS = {  # how a game runs: the screen it runs in
    "windows": "XServerDisplayActivity", "html": "AgvnHtmlActivity", "renpy": "AgvnRenpyActivity",
    "renpy7": "AgvnRenpy7Activity", "rgss": "AgvnRgssActivity", "easyrpg": "AgvnEasyRpgActivity",
    "krkr2": "AgvnKrkr2Activity", "godot": "AgvnGodotActivity", "godot48": "AgvnGodot48Activity",
    "onscripter": "AgvnOnsActivity"}
DESKTOP = "/data/user/0/" + APP + "/files/imagefs/home/xuser-1/.wine/drive_c/users/xuser/Desktop/"
SESSIONS = "ls -1d /sdcard/AGVN-Player/logs/*/2*-* 2>/dev/null"
SESSION_FILES = ("su-kien.txt", "tom-tat.txt", "moi-truong.txt", "ram.txt", "wine-cuoi.txt")
STEP, LEAST, MOST = 8, 30, 150  # seconds: between two looks, before a game may pass, before one with no picture fails
UPDATING = 600  # the same for the library: its first start after an update may unpack a new system image
CRASH = re.compile(r"(?:FATAL EXCEPTION|Fatal signal).*(?:\n.*){0,2}")
STOPPED = re.compile(r"(?:Chạy nhẹ game stopped|stopped on an error|before its first frame): .*")
ENDED = re.compile(r"Game và mọi tiến trình của game đã tắt.*|Game văng.*|.*Unity tự bắt lỗi.*|Hộp lỗi của Unreal.*")


def a_game(text):
    runner, _, name = text.lstrip("\ufeff").partition("=")
    if runner not in RUNNERS or not name.strip():
        raise argparse.ArgumentTypeError("%r phải có dạng cách=tên thẻ, cách là: %s" % (text, ", ".join(RUNNERS)))
    return runner, name.strip()


def over(runner, top, log, events):
    """Why it is no use waiting any longer for this game, or None."""
    for what, found in (("app văng", CRASH.search(log)), ("game dừng vì lỗi", STOPPED.search(log)),
                        ("app ghi", ENDED.search(events))):
        if found:
            lines = [line.split("): ", 1)[-1].strip() for line in found[0].splitlines()]
            return "%s: %s" % (what, " | ".join(lines)[:300])
    if not top.startswith(APP + "/"):
        return "app không còn trên màn hình, trên cùng là: %s" % (top or "không có gì (màn hình tắt hoặc khoá)")
    if runner != LIBRARY and top.endswith(".MainActivity"):
        return "game đã tắt, app về thư viện"
    return None


def missing(phone, runner, top, shot, events):
    """What a game that plays has and this one has not yet, or None."""
    screen = RUNNERS.get(runner, "MainActivity")
    if not top.endswith("." + screen):
        return "đang ở màn %s chứ không phải %s" % (top.split(".")[-1], screen)
    if not shot.drawn():
        return "giữa màn hình chỉ có một màu"
    if runner == "windows" and "Các bước mở game" in events and "Game đã lên" not in events:
        return "app chưa thấy game vẽ liên tục (hộp báo lỗi của Windows?)"
    said = words(phone, shot, runner != LIBRARY)
    if said is None and runner == LIBRARY:  # a game may move all the time, but the library rests when it has no work
        return "thư viện chưa đứng yên"
    return "app để chữ trên màn hình: " + said if said else None


def attempt(phone, lock, runner, name, folder):
    """Starts one game and looks at it until it plays or cannot: None, or why it is broken."""
    def keep(file, data):
        with open(os.path.join(folder, file), "wb") as f:
            f.write(data)

    start = "-a android.intent.action.MAIN -c android.intent.category.LAUNCHER -n %s/%s" % (APP, ICON)
    if runner != LIBRARY:
        start = ("-n %s/com.winlator.cmod.XServerDisplayActivity --ei container_id 1 --es shortcut_path %s"
                 " --es shortcut_name %s" % (APP, shlex.quote(DESKTOP + name + ".desktop"), shlex.quote(name)))
    os.makedirs(folder)
    before = set(phone.shell(SESSIONS).splitlines())
    since = phone.shell("date '+%m-%d %H:%M:%S.000'").strip()
    session = None
    phone.shell("input keyevent KEYCODE_WAKEUP; wm dismiss-keyguard")
    try:
        for second in range(12):
            if second % 6 == 0:  # right after the app was closed, a start may get lost
                keep("am-start.txt", phone.shell("am start %s 2>&1" % start).encode("utf-8"))
            time.sleep(1)
            if phone.top().startswith(APP + "/"):
                break
        began = time.time()
        while True:
            time.sleep(STEP)
            lock.refresh()
            phone.shell("input keyevent KEYCODE_WAKEUP")  # the library lets the screen go dark
            spent = time.time() - began
            shot = Shot(phone.adb("exec-out", "screencap 2>/dev/null"))
            keep("hinh-%03d-giay.png" % spent, shot.png())
            log = phone.shell("logcat -d -T '%s' --uid %s -v time 2>/dev/null | tail -n 4000" % (since, phone.uid))
            keep("logcat.txt", log.encode("utf-8"))
            session = max(set(phone.shell(SESSIONS).splitlines()) - before, key=os.path.basename, default=None)
            events = phone.shell("cat %s/su-kien.txt 2>/dev/null" % shlex.quote(session)) if session else ""
            top = phone.top()
            why = over(runner, top, log, events)
            if why:
                return why
            if not log.strip():  # a started app always logs something
                raise Lost("điện thoại không cho đọc nhật ký của app (logcat --uid), không biết game có báo lỗi không")
            if spent >= LEAST:
                why = missing(phone, runner, top, shot, events)
                if not why or spent >= (UPDATING if runner == LIBRARY else MOST):
                    return why
    finally:
        if lock.ours():
            phone.close()
            for file in SESSION_FILES if session else ():
                text = phone.shell("cat %s/%s 2>/dev/null" % (shlex.quote(session), file))
                if text:
                    keep(file, text.encode("utf-8"))


def run(options, phone, lock):
    if options.cai:
        print("Trên máy: %s. Đang cài %s, điện thoại có hỏi thì bấm Cài đặt ..." % (phone.version(), options.cai),
              flush=True)
        phone.adb("install", "-r", options.cai, limit=900)
    version = phone.version()
    print("Thử AGVN Player %s" % version, flush=True)
    results = os.path.join(RESULTS, "%s-%s" % (version.split()[0], time.strftime("%Y%m%d-%H%M%S")))
    games = [(LIBRARY, "mở app sau khi cài")] * bool(options.cai) + options.game
    volume = re.search(r"volume is (\d+)", phone.shell("cmd media_session volume --stream 3 --get 2>&1"))
    broken = 0
    try:
        phone.shell("cmd media_session volume --stream 3 --set 0 2>&1")
        for i, (runner, name) in enumerate(games, 1):
            why = attempt(phone, lock, runner, name, os.path.join(results, "%02d-%s" % (i, runner)))
            broken += why is not None
            print("%s  %-8s  %s%s" % ("HỎNG" if why else "ĐẠT ", runner, name, ": " + why if why else ""), flush=True)
    finally:
        try:
            if lock.ours():
                phone.shell("am force-stop " + APP)
        finally:
            if volume:
                phone.shell("cmd media_session volume --stream 3 --set %s 2>&1" % volume[1])
    untried = [runner for runner in RUNNERS if runner not in dict(games)]
    if untried:
        print("Chưa thử cách chạy: %s (lệnh không có game nào)" % ", ".join(untried))
    print("%d đạt, %d hỏng. Hình và nhật ký: %s" % (len(games) - broken, broken, results))
    return 1 if broken else 0


def main(args):
    sys.stdout.reconfigure(encoding="utf-8", errors="replace")
    parser = argparse.ArgumentParser(description=__doc__, formatter_class=argparse.RawDescriptionHelpFormatter,
                                     fromfile_prefix_chars="@")
    parser.convert_arg_line_to_args = lambda line: [line] if line.strip() and not line.startswith("#") else []
    parser.add_argument("game", nargs="+", type=a_game, metavar="cách=tên")
    parser.add_argument("--cai", metavar="APK")
    parser.add_argument("--phien", default="thu-tren-may-%d" % os.getpid())
    options = parser.parse_args(args)
    lock = Lock(options.phien, "thử bản AGVN Player mới")
    try:
        if unity_builds():
            raise Busy("Unity đang build trên máy tính này, nó có thể tắt adb giữa chừng")
        phone = Phone()
        lock.take(phone)
        return run(options, phone, lock)
    except Busy as e:
        print("BẬN: %s" % e)
        return 2
    except Lost as e:
        print("HỎNG: %s" % e)
        return 1
    finally:
        lock.release()


if __name__ == "__main__":
    sys.exit(main(sys.argv[1:]))
