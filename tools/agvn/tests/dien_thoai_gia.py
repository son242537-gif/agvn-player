"""A made-up phone for test_thu_tren_may.py: it stands where phone_adb.py calls adb, answers in the words of the
maintainer's phone (HyperOS, 29/12/2026) and keeps every command it was given. One it does not know fails the test.
"""
import contextlib
import importlib.util
import io
import os
import re
import shlex
import struct
import subprocess
import sys
import tempfile
import time
import unittest
from unittest import mock

TOOLS = os.path.dirname(os.path.dirname(os.path.abspath(__file__)))
ROOT = os.path.dirname(os.path.dirname(TOOLS))
sys.path.insert(0, TOOLS)
import phone_adb  # noqa: E402

spec = importlib.util.spec_from_file_location("thu_tren_may", os.path.join(TOOLS, "thu-tren-may.py"))
tool = importlib.util.module_from_spec(spec)
spec.loader.exec_module(tool)

APP, HOME, WINDOWS = "com.agvn.player", "com.miui.home/.launcher.Launcher", "XServerDisplayActivity"
ICON = APP + "/com.winlator.cmod.agvn.SplashActivity"
DESKTOP = "/data/user/0/com.agvn.player/files/imagefs/home/xuser-1/.wine/drive_c/users/xuser/Desktop/"
WIDTH, HEIGHT = 251, 116


class Clock:
    """Stands for the module time: a sleep takes no time, but the hour moves on."""

    def __init__(self):
        self.now = time.time()

    def strftime(self, form):
        return time.strftime(form, time.localtime(self.now))

    def time(self):
        return self.now

    def sleep(self, seconds):
        self.now += seconds


def picture(drawn):
    """What screencap sends: the app's keys and HUD, white, around a middle that is a picture or black."""
    pixels = []
    for y in range(HEIGHT):
        for x in range(WIDTH):
            keys = x < 60 and y < 24 or x > 215 and y % 20 < 8
            pixels.append(b"\xe0\xe0\xe0\xff" if keys else bytes((x, y * 2, 90, 255)) if drawn else b"\0\0\0\xff")
    return struct.pack("<IIII", WIDTH, HEIGHT, 1, 0) + b"".join(pixels)


def window(*nodes, inside="android.widget.FrameLayout"):
    """uiautomator's answer; a node is (text, id, how far across, how far down)."""
    told = ["<node class='android.widget.TextView' text='%s' resource-id='%s' bounds='[%d,%d][%d,%d]'/>" % (
        text, ident, x * WIDTH - 10, y * HEIGHT - 5, x * WIDTH + 10, y * HEIGHT + 5) for text, ident, x, y in nodes]
    return ("<?xml version='1.0' encoding='UTF-8'?><hierarchy rotation='1'><node class='%s' text='' resource-id=''"
            " bounds='[0,0][%d,%d]'>%s</node></hierarchy>" % (inside, WIDTH, HEIGHT, "".join(told)))


class Game:
    """How one game goes: the screen it runs in, when its picture comes, what the app writes and shows, how long nothing
    on the screen rests (uiautomator cannot read it then), when it ends and what is on top after it."""

    def __init__(self, screen, slow=0, log="I/AGVN( 1): on", events=(), shows=window(), moves=0, lasts=1e9, after=HOME):
        self.screen, self.slow, self.log, self.events = screen, slow, log, events
        self.shows, self.moves, self.lasts, self.after = shows, moves, lasts, after


class FakePhone:
    def __init__(self, clock):
        self.clock, self.games = clock, {ICON: Game("MainActivity", shows=window(("Thẻ game", "", 0.5, 0.5)))}
        self.commands, self.sessions = [], []
        self.top, self.game, self.playing, self.since = HOME, None, False, 0
        self.volume, self.version, self.wine, self.services = 70, ("0.1.147", 148), "", "  (nothing)\n"
        self.refuses, self.drops = "", None  # what adb install says instead of Success; where the cable slips
        self.loses = 0  # so many starts come to nothing

    def run(self, argv, **_):
        """Stands for subprocess.run."""
        args = argv[1:]
        self.commands.append(" ".join(args).replace("\necho AGVN_HET", ""))
        spent = self.clock.now - self.since
        if self.playing and spent >= self.game.lasts:
            self.playing, self.top = False, self.game.after
        if args == ["get-state"]:
            return subprocess.CompletedProcess(argv, 0, b"device\n", b"")
        if args[:2] == ["install", "-r"]:
            if self.refuses:
                return subprocess.CompletedProcess(argv, 1, b"Performing Streamed Install\n", self.refuses.encode())
            self.version = ("0.1.148", 149)
            return subprocess.CompletedProcess(argv, 0, b"Success\n", b"")
        if args == ["exec-out", "screencap 2>/dev/null"]:
            return subprocess.CompletedProcess(argv, 0, picture(not self.playing or spent >= self.game.slow), b"")
        assert args[:2] == ["shell", "-T"] and args[2].endswith("\necho AGVN_HET"), args
        command = args[2][:-len("\necho AGVN_HET")]
        said = self.answer(command)
        end = "" if self.drops and self.drops in command else "AGVN_HET\n"
        return subprocess.CompletedProcess(argv, 0, (said + end).encode("utf-8"), b"")

    def answer(self, command):
        if command == "dumpsys activity activities | grep topResumedActivity":
            return "  topResumedActivity=ActivityRecord{6c3a5a u0 %s t123}\n" % self.top
        if command == "dumpsys activity activities | grep -E 'Task[{].*com.agvn.player'":
            return "  * Task{4b0e3b1 #1234 type=standard A=10327:%s U=0}\n" % APP if APP in self.top else ""
        if command.startswith("ps -A -o NAME,ARGS | grep"):
            return self.wine
        if command == "dumpsys activity services " + APP:
            return "ACTIVITY MANAGER SERVICES (dumpsys activity services)\n" + self.services
        if command == "dumpsys package " + APP:
            return "    userId=10327\n    versionCode=%d minSdk=26\n    versionName=%s\n" % self.version[::-1]
        if command.startswith("am start "):
            return self.start(shlex.split(command.replace(" 2>&1", ""))[2:])
        if command in ("am stack remove 1234 2>&1", "am force-stop " + APP):
            self.top, self.playing = HOME, False
            return ""
        if command.startswith("ls -1d /sdcard/AGVN-Player/logs/*/2*-*"):
            return "".join(s + "\n" for s in ["/sdcard/AGVN-Player/logs/Cũ/20261228-235959"] + self.sessions)
        if command.startswith("cat '/sdcard/AGVN-Player/logs/"):
            session, file = os.path.split(shlex.split(command)[1])
            assert session in self.sessions, command
            return "".join(line + "\n" for line in self.game.events) if file == "su-kien.txt" else ""
        if command.startswith("logcat -d -T '12-29 00:16:46.000' --uid 10327 -v time"):
            return self.game.log + "\n" if self.game else ""
        if command.startswith("cd /data/local/tmp && rm -f agvn.xml; timeout 20 uiautomator dump"):
            return self.game.shows if self.playing and self.clock.now - self.since >= self.game.moves else ""
        if command.startswith("cmd media_session volume --stream 3 --"):
            asked = re.search(r"--set (\d+)", command)
            self.volume = int(asked[1]) if asked else self.volume
            return "" if asked else "volume is %d in range [0..150]\n" % self.volume
        if command == "date '+%m-%d %H:%M:%S.000'":
            return "12-29 00:16:46.000\n"
        assert command.startswith("input keyevent KEYCODE_WAKEUP"), "lệnh lạ: " + command
        return ""

    def start(self, args):
        name = args[-1]
        library = ["-a", "android.intent.action.MAIN", "-c", "android.intent.category.LAUNCHER", "-n", ICON]
        game = ["-n", APP + "/com.winlator.cmod.XServerDisplayActivity", "--ei", "container_id", "1",
                "--es", "shortcut_path", DESKTOP + name + ".desktop", "--es", "shortcut_name", name]
        assert args == (library if name == ICON else game), args
        if self.loses:
            self.loses -= 1
            return ""
        self.game, self.playing, self.since = self.games[name], True, self.clock.now
        light = "" if self.game.screen in (WINDOWS, "MainActivity") else "agvn."
        self.top = "%s/com.winlator.cmod.%s%s" % (APP, light, self.game.screen)
        if self.game.events:
            self.sessions.append("/sdcard/AGVN-Player/logs/%s/20261229-0000%02d" % (name, len(self.sessions)))
        return "Starting: Intent { cmp=%s }\n" % self.top


class OnAPhone(unittest.TestCase):
    """A test with the made-up phone plugged in, a lock file and a results folder of its own."""

    def setUp(self):
        folder = tempfile.TemporaryDirectory(prefix="agvn-may-", ignore_cleanup_errors=True)
        self.addCleanup(folder.cleanup)
        self.folder, self.lock, self.clock = folder.name, os.path.join(folder.name, "KHOA.txt"), Clock()
        self.results = os.path.join(folder.name, "ket-qua")
        self.phone = FakePhone(self.clock)
        for where, name, value in ((phone_adb, "time", self.clock), (tool, "time", self.clock),
                                   (phone_adb, "LOCK", self.lock), (tool, "RESULTS", self.results),
                                   (subprocess, "run", self.phone.run), (tool, "unity_builds", lambda: False)):
            patch = mock.patch.object(where, name, value)
            patch.start()
            self.addCleanup(patch.stop)

    def tried(self, *args):
        """Runs the script: its exit code, what it printed."""
        said = io.StringIO()
        said.reconfigure = lambda **_: None
        with contextlib.redirect_stdout(said):
            code = tool.main(list(args))
        return code, said.getvalue()

    def touched(self):
        """The commands that change something on the phone."""
        return [c for c in self.phone.commands if re.search(r"install|am start|am stack|force-stop|--set|input ", c)]

    def held(self, line, minutes=0):
        """Another session's lock, last written so many minutes ago."""
        with open(self.lock, "w", encoding="utf-8") as f:
            f.write(line + "\n")
        os.utime(self.lock, (self.clock.now - minutes * 60,) * 2)

    def lock_line(self):
        with open(self.lock, encoding="utf-8") as f:
            return f.read().strip()
