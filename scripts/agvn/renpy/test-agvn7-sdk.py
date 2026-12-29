# Copyright (c) 2026 agvn.io - MIT License (see LICENSE).
#
# Runs the app's start files for Ren'Py 6 and 7 games (app/src/main/renpy7) on Ren'Py 7.8.7's own PC build (Python
# 2.7, Windows or Linux), with small games: one without Live2D, one whose player turned the music off and muted a
# mixer, two that make a Live2D model at init. The phone's Ren'Py is the same version, built for Android. Ren'Py runs
# its "lint" command, which runs every game's init code without a window. Without agvn_live2d.py both Live2D games end
# with SIGSEGV (0xC0000005 on Windows). Ren'Py turns "Threaded optimization" of the NVIDIA driver off for the whole PC
# while it runs, and leaves it off when it crashes or is stopped by force: these games skip that step (NOTE).
#   tar -xjf app/agvn-downloads/renpy-7.8.7-sdk.tar.bz2 -C <dir>
#   python3 scripts/agvn/renpy/test-agvn7-sdk.py <dir>/renpy-7.8.7-sdk
# The SDK has no Live2D Cubism Core, as the app has none.

import os
import shutil
import subprocess
import sys
import tempfile

MAIN = os.path.join(os.path.dirname(os.path.abspath(__file__)), "..", "..", "..", "app", "src", "main")
START = [os.path.join(MAIN, "renpy7", n) for n in ("agvn7.py", "agvn_live2d.py")] + [
    os.path.join(MAIN, "renpy", n) for n in ("agvn_mobile.py", "agvn_reading.py", "agvn_language.py", "agvn_volume.py")]
MISSING = "This game needs Live2D: the app's own words"
NOTE = '''define config.save_directory = None
init python:
    renpy.display.core.Interface.setup_nvdrs = lambda self: None
    def note(text):
        with open(renpy.os.path.join(config.basedir, "agvn-marker.txt"), "a") as f:
            f.write(text + "\\n")
'''
MODELS = '''
    for i in range(2):
        try:
            Live2D("nv")
            note("model")
        except Exception as e:
            note("no model: %s" % e)
    backup = renpy.backup
    kept = renpy.compat.pickle.loads(backup.objects_pickle)[backup.variables[renpy.gl2.live2dmodel, "load"]]
    note("kept by a reload: %s" % (kept is renpy.gl2.live2dmodel.load))
'''
LEVELS = '''
    note("music %.1f, sfx muted %s" % (_preferences.volumes.get("music", 1.0), _preferences.mute.get("sfx", False)))
    _preferences.set_volume("music", 0.0)
    _preferences.set_mute("sfx", True)
    renpy.save_persistent()
'''
END = '\nlabel start:\n    "Hello."\n    return\n'
ASKED = '    note("has_live2d %s" % renpy.has_live2d())\n'

sdk = os.path.abspath(sys.argv[1]) if len(sys.argv) > 1 else ""
python = next((p for p in (os.path.join(sdk, "lib", "py2-windows-x86_64", "python.exe"),
                           os.path.join(sdk, "lib", "py2-linux-x86_64", "python")) if os.path.isfile(p)), None)
if python is None or not os.path.isfile(os.path.join(sdk, "renpy.py")):
    sys.exit("usage: test-agvn7-sdk.py <renpy-7.8.7-sdk folder> (see the top of this file)")

failures = 0


def check(name, ok, seen):
    global failures
    print(("ok   " if ok else "FAIL ") + name + ("" if ok else "\n" + seen))
    failures += 0 if ok else 1


def lint(game, script, **env):
    """What the game noted, then everything Ren'Py said, as its init code ran."""
    os.makedirs(os.path.join(game, "game", "images", "nv"), exist_ok=True)
    for name, text in (("script.rpy", script), ("images/nv/nv.moc3", "M" * 4096),
                       ("images/nv/nv.model3.json", '{"Version":3,"FileReferences":{"Moc":"nv.moc3","Textures":[]}}')):
        with open(os.path.join(game, "game", name), "w", encoding="utf-8") as f:
            f.write(text)
    marker = os.path.join(game, "agvn-marker.txt")
    if os.path.isfile(marker):
        os.unlink(marker)
    env = dict(os.environ, APPDATA=game, SDL_AUDIODRIVER="dummy", SDL_VIDEODRIVER="dummy",
               AGVN_RENPY_LIVE2D_MISSING=MISSING, **env)
    out = subprocess.run([python, os.path.join(sdk, "agvn-test-main.py"), game, "lint"], cwd=sdk, env=env,
                         stdout=subprocess.PIPE, stderr=subprocess.STDOUT, timeout=300)
    noted = open(marker, encoding="utf-8").read() if os.path.isfile(marker) else ""
    return noted, "exit %d\n%s\n%s" % (out.returncode, noted, out.stdout.decode("utf-8", "replace"))


copies = [shutil.copy(p, sdk) for p in START]  # beside renpy.py, where the phone has them
copies.append(shutil.copyfile(os.path.join(MAIN, "renpy7", "main.py"), os.path.join(sdk, "agvn-test-main.py")))
try:
    with tempfile.TemporaryDirectory() as tmp:
        noted, seen = lint(os.path.join(tmp, "plain"), NOTE + ASKED + END)
        check("a game without Live2D runs", noted == "has_live2d False\n" and "exit 0" in seen, seen)
        check("nothing Ren'Py's backup cannot pickle", "Cannot pickle" not in seen, seen)
        for name, asked in (("asks first", ASKED), ("does not ask", "")):
            noted, seen = lint(os.path.join(tmp, name), NOTE + asked + MODELS + END)
            check("a Live2D game that %s: refused each time, in the app's words" % name,
                  noted.endswith(("no model: %s\n" % MISSING) * 2 + "kept by a reload: True\n") and "exit 0" in seen, seen)
        sound = os.path.join(tmp, "sound")
        for _ in range(2):  # Ren'Py gives a game its first levels after this init code
            lint(sound, NOTE + LEVELS + END)
        noted, seen = lint(sound, NOTE + LEVELS + END)
        check("sound levels are the game's, and logged", noted == "music 0.0, sfx muted True\n" and "music=0.00" in seen
              and "(muted: sfx)" in seen, seen)
        noted, seen = lint(sound, NOTE + LEVELS + END, AGVN_RENPY_RESET_VOLUME="1")
        check("and back to full when the app asks", noted == "music 1.0, sfx muted False\n", seen)
finally:
    for path in copies:
        os.unlink(path)

if failures:
    sys.exit(1)
print("all checks passed")
