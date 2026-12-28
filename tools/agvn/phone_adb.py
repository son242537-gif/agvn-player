# Copyright (c) 2026 agvn.io — MIT License (see LICENSE).
"""The test phone over adb, for tools that start games on it (thu-tren-may.py).

The maintainer's phone is shared: whoever uses it keeps one line in LOCK, "<session> | <HH:MM dd/mm/yyyy> | <work>", and
writes it again at least every 15 minutes; nobody touches the phone while a game is on it, lock or no lock. The same
rules as the maintainer's own tools. Which phone, when several are plugged in: adb's ANDROID_SERIAL.
"""
import os
import re
import subprocess
import time

APP = "com.agvn.player"
LOCK = r"C:\_gamesafe_work\_KHOA-DIEN-THOAI.txt"  # no such folder: a PC whose phone is not shared
ADBS = (r"C:\_gamesafe_work\tools\platform-tools\adb.exe", r"C:\AGVN\android-sdk\platform-tools\adb.exe")
ADB = next(filter(os.path.isfile, ADBS), "adb")
STALE = 15 * 60  # seconds after which a lock nobody wrote again may be taken, when the phone is free
END = "AGVN_HET"
UNITY = r"Software\Unity Technologies\Unity Editor 5.x"


class Busy(Exception):
    """Somebody else uses the phone."""


class Lost(Exception):
    """The phone does not answer, or not as it should."""


class Phone:
    def __init__(self):
        if self.adb("get-state").strip() != b"device":
            raise Lost("điện thoại chưa sẵn sàng")

    def adb(self, *args, limit=60):
        """What an adb command prints, as bytes."""
        hidden = getattr(subprocess, "CREATE_NO_WINDOW", 0)
        try:
            done = subprocess.run([ADB, *args], stdin=subprocess.DEVNULL, stdout=subprocess.PIPE,
                                  stderr=subprocess.PIPE, timeout=limit, creationflags=hidden)
        except FileNotFoundError:
            raise Lost("máy tính không có adb (Android platform-tools)") from None
        except subprocess.TimeoutExpired:
            raise Lost("điện thoại không trả lời sau %d giây: adb %s" % (limit, args[0])) from None
        if done.returncode:
            raise Lost((done.stderr + done.stdout).decode("utf-8", "replace").strip()[-400:])
        return done.stdout

    def shell(self, command):
        """What a command prints on the phone. Its end is asked for: a cable that slips is not "nothing there"."""
        said = self.adb("shell", "-T", command + "\necho " + END).decode("utf-8", "replace").replace("\r\n", "\n")
        if not said.endswith(END + "\n"):
            raise Lost("điện thoại rớt kết nối khi đang trả lời, kiểm lại cáp")
        return said[:-len(END) - 1]

    def version(self):
        """The app's version on the phone, "0.1.148 (149)"; also learns the app's user id, which its log is read by."""
        said = self.shell("dumpsys package " + APP)
        found = [re.search(name + r"=(\S+)", said) for name in ("versionName", "versionCode", "(?:userId|appId)")]
        if None in found:
            raise Lost("điện thoại chưa cài AGVN Player")
        self.uid = found[2][1]
        return "%s (%s)" % (found[0][1], found[1][1])

    def top(self):
        """The screen on top, "com.agvn.player/com.winlator.cmod.MainActivity"; "" when the phone sleeps."""
        said = self.shell("dumpsys activity activities | grep topResumedActivity")
        found = re.search(r"[\w.]+/[\w.$]+", said)
        return found[0] if found else said.strip()

    def used(self):
        """Why the phone is not free: a game's app on the screen, Wine still running, work of the app; "" when it is."""
        top = self.top()
        if re.search(r"com\.agvn\.player|winlator|egggame|joiplay", top, re.I):
            return "đang mở trên màn hình: " + top
        wine = self.shell("ps -A -o NAME,ARGS | grep -i -E 'wineserver|box64|[.]exe' | grep -v grep").strip()
        if wine:
            return "còn game đang chạy: " + wine.splitlines()[0][:120]
        # a "Chạy nhẹ" game in the background, a download, a game being unpacked: each holds a foreground service
        for service in self.shell("dumpsys activity services " + APP).split("ServiceRecord{")[1:]:
            if "isForeground=true" in service:
                return "app đang làm việc ngầm: " + service.split("/")[1].split()[0].rstrip("}")
        return ""

    def close(self):
        """Closes the app as a swipe in the recent apps does: a game's logs get written. By force when it stays."""
        for _ in range(3):
            tasks = self.shell("dumpsys activity activities | grep -E 'Task[{].*%s'" % APP)
            for task in dict.fromkeys(re.findall(r"Task\{\S+ #(\d+) ", tasks)):
                self.shell("am stack remove %s 2>&1" % task)
            for _ in range(8):
                time.sleep(1)
                if not self.used():
                    return
        self.shell("am force-stop " + APP)


class Lock:
    """The turn on the shared phone. A session that holds it already passes its own name, and keeps it afterwards."""

    def __init__(self, session, work):
        self.session, self.work = session, work
        self.held = self.shared = False
        self.written = 0

    def line(self, path=None):
        try:
            with open(path or LOCK, "rb") as f:
                return f.read().decode("utf-8-sig", "replace").strip()
        except FileNotFoundError:
            return None

    def mine(self):
        return (self.line() or "").split("|")[0].strip() == self.session

    def write(self, mode="wb"):
        with open(LOCK, mode) as f:
            f.write(("%s | %s | %s\n" % (self.session, time.strftime("%H:%M %d/%m/%Y"), self.work)).encode("utf-8"))
        self.written = time.time()

    def take(self, phone):
        """Takes the phone, or raises Busy with nothing touched."""
        self.shared = os.path.isdir(os.path.dirname(LOCK))
        line = self.line() if self.shared else None
        owned = line is not None and self.mine()
        if line is not None and not owned:
            age = time.time() - os.path.getmtime(LOCK)
            if age < STALE:
                raise Busy("phiên khác đang giữ khoá (%d phút): %s" % (age // 60, line))
        used = phone.used()
        if used:
            raise Busy(used)
        if not self.shared or owned:
            return self.refresh()
        try:
            if line is not None:
                old = "%s.cu-%d" % (LOCK, os.getpid())
                os.rename(LOCK, old)
                if self.line(old) != line:  # its owner has just come back
                    os.rename(old, LOCK)
                    raise Busy("khoá vừa được làm mới")
                os.remove(old)
            self.write("xb")
        except (FileExistsError, FileNotFoundError):
            raise Busy("phiên khác vừa lấy khoá") from None
        self.held = True

    def refresh(self):
        """Keeps the turn. When another session has taken it meanwhile, the phone is no longer ours to touch."""
        if not self.shared or time.time() - self.written < 60:
            return
        if not self.mine():
            raise Busy("mất khoá điện thoại giữa chừng: %s" % self.line())
        self.write()

    def ours(self):
        """False once another session holds the phone: then not even our own game on it is ours to close."""
        return not self.shared or self.mine()

    def release(self):
        if self.held and self.mine():
            os.remove(LOCK)


def unity_builds():
    """True while Unity builds: it may stop adb under us, unless its own settings (both 0) say that it must not."""
    if os.name != "nt":
        return False
    import winreg
    kills = {}
    try:
        with winreg.OpenKey(winreg.HKEY_CURRENT_USER, UNITY) as key:
            for i in range(winreg.QueryInfoKey(key)[1]):
                name, value, _ = winreg.EnumValue(key, i)
                kills[name.split("_h")[0]] = value
    except OSError:
        return False  # no Unity on this PC
    if kills.get("AndroidADBKillExternalInstance") == 0 and kills.get("AndroidADBKillServerOnExit") == 0:
        return False
    ask = "Get-CimInstance Win32_Process -Filter \"Name='Unity.exe'\" | ForEach-Object CommandLine"
    said = subprocess.run(["powershell", "-NoProfile", "-Command", ask], stdin=subprocess.DEVNULL,
                          stdout=subprocess.PIPE, stderr=subprocess.DEVNULL, creationflags=subprocess.CREATE_NO_WINDOW)
    return b"-batchmode" in said.stdout.lower()
