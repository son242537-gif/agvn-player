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


def options(args):
    """The plain arguments and the --options of a gh command."""
    plain, given, args = [], {}, list(args)
    while args:
        arg = args.pop(0)
        if arg in ("--repo", "--target", "--title", "--notes-file", "--json", "--jq", "--limit"):
            given[arg] = args.pop(0)
        elif arg.startswith("--"):
            given[arg.split("=")[0]] = not arg.endswith("=false")
        else:
            plain.append(arg)
    return plain, given


def gh(root, args):
    """The commands the release scripts give, carried out on a folder. It refuses any repository but the rehearsal's."""
    if args == ["auth", "status"]:
        return 0
    plain, given = options(args[1:])
    if args[0] != "release" or given.get("--repo") != REHEARSAL:
        print("NOT A REHEARSAL: gh " + " ".join(args))
        return 99
    state, action = load(root), plain.pop(0)
    releases = state["releases"]
    if action == "list":  # the newest first
        only_pre = "isPrerelease" in given["--jq"]
        for tag in reversed(releases):
            if releases[tag]["pre"] if only_pre else not (releases[tag]["pre"] and given.get("--exclude-pre-releases")):
                print(tag)
        return 0
    tag = plain.pop(0)
    folder = os.path.join(root, "tep", tag)
    if action != "create" and tag not in releases:
        print("release not found")
        return 1
    if action == "view":
        names = [{"name": name} for name in releases[tag]["files"]]
        print(str(releases[tag]["draft"]).lower() if "--jq" in given else json.dumps({"assets": names}))
        return 0
    if action == "delete":
        del releases[tag]
        shutil.rmtree(folder)
    else:
        release = releases.setdefault(tag, {"draft": False, "pre": False, "title": "", "files": []})
        for option, key in (("--draft", "draft"), ("--prerelease", "pre"), ("--title", "title")):
            release[key] = given.get(option, release[key])
        os.makedirs(folder, exist_ok=True)
        for path in plain:
            shutil.copy(path, folder)
            if path.endswith(".apk") and os.environ.get("AGVN_GIA_HONG"):  # an upload that lost its end
                os.truncate(os.path.join(folder, os.path.basename(path)), 100)
        release["files"] = sorted(os.listdir(folder))
        if given.get("--latest"):
            state["latest"] = tag
    # GitHub never calls a draft or a pre-release the latest: then the newest of the others is, whatever it holds
    normal = [t for t in releases if not releases[t]["draft"] and not releases[t]["pre"]]
    if state["latest"] not in normal:
        state["latest"] = normal[-1] if normal else ""
    save(root, state)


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
