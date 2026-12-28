"""The programs the release scripts call, made up for their tests (ban_gia.py): the GitHub CLI, the Gradle wrapper and
the Android SDK's apksigner and aapt2. python cong_cu_gia.py <program> <arguments>, in the world AGVN_BAN_GIA names.
"""
import json
import os
import shutil
import sys
import zipfile

REHEARSAL = "dien-tap/khong-co-that"  # the repository every command to GitHub must name in a rehearsal


def load(root):
    with open(os.path.join(root, "gh.json"), encoding="utf-8") as f:
        return json.load(f)


def save(root, state):
    """Keeps what "GitHub" holds, and lays the public page out anew from it: a draft is not on it."""
    with open(os.path.join(root, "gh.json"), "w", encoding="utf-8") as f:
        json.dump(state, f)
    page = os.path.join(root, "trang")
    shutil.rmtree(page, ignore_errors=True)
    os.makedirs(page)
    for tag, release in state["releases"].items():
        if not release["draft"] and release["files"]:
            shutil.copytree(os.path.join(root, "tep", tag), os.path.join(page, "download", tag))
            if tag == state["latest"]:
                shutil.copytree(os.path.join(root, "tep", tag), os.path.join(page, "latest", "download"))


def gradlew(root, args):
    target = os.path.join(root, "nguon", "app", "build", "outputs", "apk", "release")
    os.makedirs(target, exist_ok=True)
    shutil.copy(os.path.join(root, "moi.apk"), os.path.join(target, "app-release.apk"))


def facts(apk):
    with zipfile.ZipFile(apk) as z:
        return json.loads(z.comment)


def apksigner(root, args):
    print("Signer #1 certificate SHA-256 digest: " + facts(args[-1])["key"])


def aapt2(root, args):
    print("package: name='%(package)s' versionCode='%(code)s' versionName='%(name)s' x='35'" % facts(args[-1]))


if __name__ == "__main__":
    ROOT = os.environ["AGVN_BAN_GIA"]
    with open(os.path.join(ROOT, sys.argv[1] + ".log"), "a", encoding="utf-8") as log:
        log.write(" ".join(sys.argv[2:]) + "\n")
    sys.exit(globals()[sys.argv[1]](ROOT, sys.argv[2:]))
