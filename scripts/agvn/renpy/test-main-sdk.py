# Copyright (c) 2026 agvn.io - MIT License (see LICENSE).
#
# Runs the app's Ren'Py start files (app/src/main/renpy) on Ren'Py's own PC build (Windows or Linux), with small games:
# one without Live2D (also with "Toàn màn hình cho mọi game" on), one that makes a Live2D model at init as the reported
# games do, one read aloud. The phone's Ren'Py is the same version, built for Android. Ren'Py runs its "lint" command,
# which runs every game's init code without a window. Ren'Py turns "Threaded optimization" of the NVIDIA driver off for
# the whole PC while it runs, and leaves it off when it crashes or is stopped by force: these games skip that (NOTE).
#   tar -xjf app/agvn-downloads/renpy-8.5.3-sdk.tar.bz2 -C <dir>
#   python3 scripts/agvn/renpy/test-main-sdk.py <dir>/renpy-8.5.3-sdk
# With an older Ren'Py's folder after it, also a game that one compiled and saved in, played on the first:
#   python3 scripts/agvn/renpy/test-main-sdk.py <dir>/renpy-8.6.2-sdk <dir>/renpy-8.5.3-sdk
# The SDK has no Live2D Cubism Core, as the app has none.

import os
import shutil
import subprocess
import sys
import tempfile

START = os.path.join(os.path.dirname(os.path.abspath(__file__)), "..", "..", "..", "app", "src", "main", "renpy")
MISSING = "Game này cần Live2D: lời của app"
NOTE = '''define config.save_directory = None
init python:
    renpy.display.core.Interface.setup_nvdrs = lambda self: None
    def note(text):
        with open(renpy.os.path.join(config.basedir, "agvn-marker.txt"), "a", encoding="utf-8") as f:
            f.write(text + "\\n")
'''
MARK = '''    note("init ran, has_live2d=%r, view=%s" % (renpy.has_live2d(), getattr(config.adjust_view_size, "__name__", None)))
'''
PLACED = '''init 900 python:
    import sys, time
    time.sleep(0.6)  # agvn_reading.py puts its own in place from a thread, within a moment
    engine = sys.modules["renpy"]
    tts = engine.display.tts
    note("placed by " + " ".join(i.__module__ for i in (engine.display.core.Interface.check_android_start,
        engine.main.log_clock, engine.script.Script.load_appropriate_file, tts.AndroidTTS, engine.translation.detect_user_locale)))
'''
ALOUD = PLACED + '''
    class App(object):  # AgvnRenpyVoice, which only the phone has
        said = []
        speak = staticmethod(lambda *said: App.said.append(said))
        stop = speaking = staticmethod(lambda: False)
    tts.platform_tts = tts.AndroidTTS.__new__(tts.AndroidTTS)
    tts.platform_tts.app = App
    engine.windows = engine.linux = engine.macintosh = False  # as on the phone: this PC's own voice says nothing
    tts.default_tts_function("Self-voicing enabled. Xin chào.")
    note("said %r, reading %r" % (App.said, tts.is_active()))
'''
END = '\nlabel start:\n    "Xin chào."\n    return\n'
LIVE2D = '\nimage nv = Live2D("live2d/nv", base=.6)\n\nlabel start:\n    show nv\n    "Xong."\n    return\n'
# "save" and "load" are commands of this game's own: it saves without a window, and reads that save back
SAVED = NOTE.replace("config.save_directory = None", 'config.save_directory = "agvn-test"') + '''
default points = 0
default bag = ["chìa khoá", {"vàng": 3}]
init python:
    import sys
    engine = sys.modules["renpy"]
    def save():
        engine.display.core.Interface()
        engine.game.log = engine.python.RollbackLog()
        engine.game.contexts = [engine.execution.Context(True)]
        engine.game.context().goto_label("saving")
        engine.execution.run_context(True)
        return False
    def load():
        data, signature = engine.loadsave.location.load("1-1")
        note("trusted %s" % engine.savetoken.verify_data(data, signature))
        kept = engine.loadsave.get_save_data("1-1")
        note("%r %r %r %r" % (kept["points"], kept["bag"], renpy.slot_json("1-1")["_save_name"], persistent.kept))
        return False
    renpy.arguments.register_command("save", save)
    renpy.arguments.register_command("load", load)
label saving:
    $ renpy.context()._menu = renpy.context()._main_menu = False
    $ renpy.execute_default_statement(True)
    $ points += 5
    $ bag.append("bản đồ")
    $ persistent.kept = {"het": [1, 2]}
    $ renpy.checkpoint()
    $ renpy.save("1-1", "Chương 1")
    $ renpy.save_persistent()
    return
''' + END


def python(sdk):
    found = [os.path.join(sdk, "lib", i) for i in ("py3-windows-x86_64/python.exe", "py3-linux-x86_64/python")]
    return next((i for i in found if os.path.isfile(i) and os.path.isfile(os.path.join(sdk, "renpy.py"))), None)


sdks = [os.path.abspath(i) for i in sys.argv[1:3]]
if not sdks or not all(python(i) for i in sdks):
    sys.exit("usage: test-main-sdk.py <renpy-8.x-sdk folder> [an older one's] (see the top of this file)")

failures = 0


def check(name, ok, seen=""):
    global failures
    print(("ok   " if ok else "FAIL ") + name + ("" if ok else "\n" + seen))
    failures += 0 if ok else 1


def run(game, script=None, command="lint", sdk=sdks[0], start="agvn-test-main.py", **env):
    """What the game noted, then everything Ren'Py said."""
    os.makedirs(os.path.join(game, "game", "live2d", "nv"), exist_ok=True)
    if script is not None:
        with open(os.path.join(game, "game", "script.rpy"), "w", encoding="utf-8") as f:
            f.write(script)
    marker = os.path.join(game, "agvn-marker.txt")
    if os.path.isfile(marker):
        os.unlink(marker)
    env = dict(os.environ, APPDATA=game, HOME=game, ANDROID_PUBLIC=os.path.dirname(game), SDL_AUDIODRIVER="dummy",
               SDL_VIDEODRIVER="dummy", RENPY_PATH_TO_SAVES=game, AGVN_RENPY_LIVE2D_MISSING=MISSING, **env)
    out = subprocess.run([python(sdk), "-X", "utf8", os.path.join(sdk, start), game, command], cwd=sdk, env=env,
                         stdout=subprocess.PIPE, stderr=subprocess.STDOUT, timeout=300)
    noted = open(marker, encoding="utf-8").read() if os.path.isfile(marker) else ""
    return noted, "exit %d\n%s\n%s" % (out.returncode, noted, out.stdout.decode("utf-8", "replace")[-3000:])


def end_of(game):
    with open(os.path.join(game, "game", "script.rpyc"), "rb") as f:
        return f.read()[-16:]


copies = [shutil.copy(os.path.join(START, n), sdks[0]) for n in sorted(os.listdir(START)) if n.startswith("agvn_")]
copies.append(shutil.copyfile(os.path.join(START, "main.py"), os.path.join(sdks[0], "agvn-test-main.py")))
try:
    with tempfile.TemporaryDirectory() as tmp:
        noted, seen = run(os.path.join(tmp, "plain"), NOTE + MARK + ALOUD + END)
        lines = noted.splitlines()
        check("a game without Live2D: its init code runs, lint passes",
              lines[:1] == ["init ran, has_live2d=False, view=None"] and "exit 0" in seen, seen)
        check("the app's hooks are in their places",
              lines[1:2] == ["placed by agvn_mobile __main__ agvn_rpyc agvn_reading agvn_language"], seen)
        check("it is read aloud by the app, which Ren'Py may ask whether it is",
              lines[2:] == ["said [('Xin chào.', '', 1.0)], reading False"], seen)
        check("nothing Ren'Py's backup cannot pickle", "Cannot pickle" not in seen, seen)
        noted, seen = run(os.path.join(tmp, "stretched"), NOTE + MARK + END, AGVN_RENPY_STRETCH="1")
        check("with \"Toàn màn hình cho mọi game\" on, the same, and the game is stretched",
              noted == "init ran, has_live2d=False, view=whole_screen\n" and "Cannot pickle" not in seen, seen)
        noted, seen = run(os.path.join(tmp, "live2d"), NOTE + MARK + LIVE2D)
        check("a Live2D game: has_live2d() says False", noted == "init ran, has_live2d=False, view=None\n", seen)
        check("its Live2D model is refused with the app's reason", "Exception: " + MISSING in seen, seen)
        check("faulthandler.txt beside the logs, empty", os.path.getsize(os.path.join(tmp, "faulthandler.txt")) == 0)
        for sources in (True, False) if len(sdks) > 1 else ():
            game = os.path.join(tmp, "older-%s" % sources)
            run(game, NOTE + MARK + END, "compile", sdks[1], "renpy.py")
            compiled = end_of(game)
            if not sources:
                os.unlink(os.path.join(game, "game", "script.rpy"))
            noted, seen = run(game)
            check("what the older Ren'Py compiled %s its .rpy runs as it is" % ("with" if sources else "without"),
                  noted == "init ran, has_live2d=False, view=None\n" and end_of(game) == compiled, seen)
        if len(sdks) > 1:
            game = os.path.join(tmp, "saved")
            wrote = run(game, SAVED, "save", sdks[1], "renpy.py")[1]
            noted, seen = run(game, command="load")
            check("what was saved on it is there, and trusted without a question", noted == "trusted True\n5 ['chìa khoá', "
                  "{'vàng': 3}, 'bản đồ'] 'Chương 1' {'het': [1, 2]}\n", wrote + seen)
finally:
    for path in copies:
        os.unlink(path)

if failures:
    sys.exit(1)
print("all checks passed")
