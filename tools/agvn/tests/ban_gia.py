"""A made-up world for the tests of the release scripts: a small source folder in git, an Android SDK, and a releases
page that is a folder. The scripts run for real in it, in Windows PowerShell, but nothing leaves the PC: they read the
folder instead of GitHub, and the GitHub CLI they find is the one of cong_cu_gia.py. The real one is not on their PATH.
"""
import hashlib
import json
import os
import re
import shutil
import subprocess
import sys
import tempfile
import zipfile

HERE = os.path.dirname(os.path.abspath(__file__))
SOURCE = os.path.dirname(os.path.dirname(os.path.dirname(HERE)))  # the app's own source, beside the made-up one
sys.path.insert(0, HERE)
import cong_cu_gia  # noqa: E402

POWERSHELL = os.path.join(os.environ.get("SystemRoot", "C:\\Windows"), "System32", "WindowsPowerShell", "v1.0",
                          "powershell.exe")
READY = os.path.exists(POWERSHELL) and shutil.which("git") is not None
JAVA = "app/src/main/java/com/winlator/cmod/agvn/%s.java"
RELEASES = "https://github.com/son242537-gif/agvn-player/releases"
KEY, OTHER_KEY = "ab" * 32, "cd" * 32
PARTS = ["proton-11.0-3-arm64ec.wcp", "proton-10.0-4-arm64ec.wcp", "wine-mono-9.3.1-x86.tar.xz", "default_music.mp3",
         "proton-9.0-x86_64_container_pattern.tzst"]


def write(path, text):
    os.makedirs(os.path.dirname(path), exist_ok=True)
    with open(path, "w", encoding="utf-8", newline="") as f:
        f.write(text)


def sha256(path):
    with open(path, "rb") as f:
        return hashlib.sha256(f.read()).hexdigest()


def make_apk(path, code, name, key=KEY, megabytes=0, holds="", engine=b""):
    """A zip whose comment holds what the made-up apksigner and aapt2 say of it."""
    with zipfile.ZipFile(path, "w") as z:
        z.writestr("assets/data.bin", os.urandom(1024) + bytes(megabytes << 20) + holds.encode())
        if engine:  # what two versions have in common
            z.writestr("assets/engine.bin", engine)
        z.comment = json.dumps({"code": code, "name": name, "key": key, "package": "com.agvn.player"}).encode()


def offers_nothing(name):
    """The app's own AgvnParts or AgvnNewParts, offering no package beside the PARTS, whatever it offers today."""
    with open(os.path.join(SOURCE, *(JAVA % name).split("/")), encoding="utf-8") as f:
        java = f.read()
    java = re.sub(r"(static final boolean \w+ = )true;", r"\1false;", java)
    return re.sub(r'(new Part\("[^"]+", "agvn/[^"]+", )[1-9][\d_]*L?,', r"\g<1>0,", java)


class World:
    def __init__(self, code=164, name="0.1.149"):
        self.folder = tempfile.TemporaryDirectory(prefix="agvn-ban-", ignore_cleanup_errors=True)
        root = self.root = self.folder.name
        self.source, self.page = os.path.join(root, "nguon"), os.path.join(root, "trang")
        self.apk = os.path.join(root, "moi.apk")  # what the made-up Gradle builds
        shutil.copytree(os.path.dirname(HERE), os.path.join(self.source, "tools", "agvn"),
                        ignore=lambda folder, names: [n for n in names if n[-4:] != ".ps1" and n not in ("chay-thu-nhe.py", "ban-va.py")])
        self.file("tools/agvn/check_translations.py", "print('ok')\n")
        self.file("tools/agvn/tests/test_ok.py", "print('ok')\n")
        self.version(code, name)
        self.file("scripts/agvn/pins.txt", "release_cert_sha256=%s\n" % KEY)
        self.file("app/App.java", "class App {}\n")
        for name in "AgvnParts", "AgvnNewParts":
            self.file(JAVA % name, offers_nothing(name))
        for part in ("agvn/proton-10.0-4-arm64ec.wcp", "wine-mono-9.3.1-x86.tar.xz",  # there after any build
                     "proton-9.0-x86_64_container_pattern.tzst"):  # one of the sources
            self.file("app/src/main/assets/" + part, "x")
        self.file(".gitignore", "/build/\n/app/build/\n/app/agvn-downloads/\n__pycache__/\n")
        self.program(self.source, "gradlew.bat")
        self.program(os.path.join(root, "bin"), "gh.cmd")
        for tool in ("apksigner.bat", "aapt2.bat"):
            self.program(os.path.join(root, "sdk", "build-tools", "35.0.0"), tool)
        self.program(os.path.join(root, "programs", "Windows Defender"), "MpCmdRun.cmd")
        os.makedirs(os.path.join(root, "public"))
        without_gh = [f for f in os.environ["PATH"].split(os.pathsep) if not shutil.which("gh", path=f)]
        path = [os.path.join(root, "bin"), os.path.dirname(sys.executable)] + without_gh
        self.env = dict(os.environ, PATH=os.pathsep.join(path), ANDROID_HOME=os.path.join(root, "sdk"),
                        AGVN_BAN_GIA=root, AGVN_KEYSTORE_PROPS=os.path.join(root, "none"),
                        # Windows gives a 64-bit program its ProgramFiles from this one
                        ProgramW6432=os.path.join(root, "programs"), PUBLIC=os.path.join(root, "public"),
                        GIT_CONFIG_GLOBAL=os.devnull, GIT_CONFIG_NOSYSTEM="1")
        # started from PowerShell 7, as on GitHub, Windows PowerShell would load that one's modules: no Get-FileHash
        self.env.pop("PSMODULEPATH", None)
        self.git("init", "-q", "-b", "main")
        self.commit()
        self.git("init", "-q", "--bare", os.path.join(root, "xa.git"))
        self.git("remote", "add", "origin", os.path.join(root, "xa.git"))
        self.git("push", "-q", "-u", "origin", "main")
        cong_cu_gia.save(root, {"latest": "", "releases": {}})
        self.attach("thanh-phan-1", PARTS)

    def program(self, folder, name):
        write(os.path.join(folder, name), '@"%s" "%s" %s %%*\r\n' % (
            sys.executable, os.path.join(HERE, "cong_cu_gia.py"), name.split(".")[0]))

    def file(self, path, text):
        write(os.path.join(self.source, *path.split("/")), text)

    def version(self, code, name):
        """The version the source folder is at, and an APK of it for the made-up Gradle."""
        self.file("gradle.properties", "AGVN_VERSION_CODE=%d\nAGVN_VERSION_NAME=%s\nAGVN_OPTIONAL_PARTS=download\n"
                  % (code, name))
        make_apk(self.apk, code, name)

    def git(self, *args):
        subprocess.run(["git", "-c", "user.name=thu", "-c", "user.email=thu@localhost", *args], cwd=self.source,
                       env=self.env, check=True, stdout=subprocess.DEVNULL, stderr=subprocess.PIPE)

    def commit(self):
        self.git("add", "-A")
        self.git("commit", "-q", "-m", "x")

    def attach(self, tag, files):
        """A release that is no version of the app: the parts, the game profiles."""
        for name in files:
            write(os.path.join(self.root, "tep", tag, name), "x")
        state = cong_cu_gia.load(self.root)
        state["releases"][tag] = {"draft": False, "pre": False, "title": tag, "files": files}
        cong_cu_gia.save(self.root, state)

    def publish(self, code, name, tag=None, engine=b""):
        """A version that is out already, as the release script leaves one."""
        tag = tag or "v" + name
        folder = os.path.join(self.root, "tep", tag)
        os.makedirs(folder)
        apk = os.path.join(folder, "AGVN-Player.apk")
        make_apk(apk, code, name, engine=engine)
        url = "%s/download/%s/AGVN-Player.apk" % (RELEASES, tag)
        write(os.path.join(folder, "agvn-update.txt"), "versionCode=%d\nversionName=%s\napk=%s\nsize=%d\nsha256=%s\n"
              "notes=x\n" % (code, name, url, os.path.getsize(apk), sha256(apk)))
        state = cong_cu_gia.load(self.root)
        test = tag == "ban-thu"
        state["releases"][tag] = {"draft": False, "pre": test, "title": name, "files": os.listdir(folder)}
        state["latest"] = state["latest"] if test else tag
        cong_cu_gia.save(self.root, state)

    def latest(self):
        """The release GitHub's "latest" names now."""
        return cong_cu_gia.load(self.root)["latest"]

    def run(self, script, *args):
        """Runs a release script; its exit code and what it said."""
        line = ("[Console]::OutputEncoding = [Text.Encoding]::UTF8; & .\\tools\\agvn\\%s -MayChu '%s' %s; "
                "exit $LASTEXITCODE" % (script, self.page.replace("'", "''"), " ".join(args)))
        done = subprocess.run([POWERSHELL, "-NoProfile", "-ExecutionPolicy", "Bypass", "-Command", line],
                              cwd=self.source, env=self.env, stdin=subprocess.DEVNULL, stdout=subprocess.PIPE,
                              stderr=subprocess.STDOUT)
        return done.returncode, done.stdout.decode("utf-8", "replace")

    def said(self, program):
        """The arguments a made-up program was called with, one line a call."""
        path = os.path.join(self.root, program + ".log")
        if not os.path.exists(path):
            return ""
        with open(path, encoding="utf-8") as f:
            return f.read()
