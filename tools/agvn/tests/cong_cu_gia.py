"""The programs the release scripts call, made up for their tests (ban_gia.py): the GitHub CLI, the Gradle wrapper, the
Android SDK's apksigner and aapt2, Windows Defender. python cong_cu_gia.py <program> <arguments>, in the world
AGVN_BAN_GIA names.
"""
import json
import os
import shutil
import sys
import zipfile

REHEARSAL = "dien-tap/khong-co-that"  # the repository every command to GitHub must name in a rehearsal
SUSPECT = "tep nay coi nhu co virus"  # what the made-up scanner takes for a virus, beside the sample of real ones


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
    if action == os.environ.get("AGVN_GIA_HONG"):  # the network is gone just then
        print("error connecting to api.github.com")
        return 1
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
    if action == "upload" and os.environ.get("AGVN_GIA_HONG") == "giua chung":  # the old file is gone, no new one yet
        os.remove(os.path.join(folder, os.path.basename(plain[0])))
        releases[tag]["files"] = sorted(os.listdir(folder))
        save(root, state)
        print("error connecting to uploads.github.com")
        return 1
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
            if path.endswith(".apk") and os.environ.get("AGVN_GIA_HONG") == "apk":  # an upload that lost its end
                os.truncate(os.path.join(folder, os.path.basename(path)), 100)
        release["files"] = sorted(os.listdir(folder))
        if given.get("--latest"):
            state["latest"] = tag
    # GitHub never calls a draft or a pre-release the latest: then the newest of the others is, whatever it holds
    normal = [t for t in releases if not releases[t]["draft"] and not releases[t]["pre"]]
    if state["latest"] not in normal:
        state["latest"] = normal[-1] if normal else ""
    save(root, state)


def MpCmdRun(root, args):
    """Windows Defender scanning a folder. AGVN_GIA_QUET: "mu" calls everything clean, "hong" cannot scan."""
    folder, how = args[args.index("-File") + 1], os.environ.get("AGVN_GIA_QUET")
    if how == "hong":
        print("CmdTool: Failed with hr = 0x80508023. Check C:\\MpCmdRun.log for more information")
        return 2
    found = []
    for name in [] if how == "mu" else sorted(os.listdir(folder)):
        path = os.path.join(folder, name)
        with open(path, "rb") as f:
            inside = {"": f.read()}
        if zipfile.is_zipfile(path):
            with zipfile.ZipFile(path) as z:
                inside = {"->" + part: z.read(part) for part in z.namelist()}
        for part, data in inside.items():
            for word, threat in ("EICAR-STANDARD", "Virus:DOS/EICAR_Test_File"), (SUSPECT, "Trojan:Thu/Nghiem!x"):
                if word.encode() in data:
                    found.append("Threat                  : %s\nResources               : 1 total\n"
                                 "    file                : %s%s" % (threat, path, part))
    print("Scanning %s found %s threats." % (folder, len(found) or "no"))
    print("\n".join(found))
    return 2 if found else 0


def gradlew(root, args):
    app = os.path.join(root, "nguon", "app")
    if "downloadWine11" in args:
        os.makedirs(os.path.join(app, "agvn-downloads"), exist_ok=True)
        shutil.copy(os.path.join(root, "tep", "thanh-phan-1", "proton-11.0-3-arm64ec.wcp"),
                    os.path.join(app, "agvn-downloads"))
    target = os.path.join(app, "build", "outputs", "apk", "release")
    os.makedirs(target, exist_ok=True)
    shutil.copy(os.path.join(root, "moi.apk"), os.path.join(target, "app-release.apk"))


def facts(apk):
    with zipfile.ZipFile(apk) as z:
        return json.loads(z.comment)


def apksigner(root, args):
    print("Signer #1 certificate SHA-256 digest: " + facts(args[-1])["key"])


def aapt2(root, args):
    print("package: name='%(package)s' versionCode='%(code)s' versionName='%(name)s' x='35'" % facts(args[-1]))


if __name__ == "__main__" and len(sys.argv) > 1:  # started without a program, as if it were a test, it does nothing
    ROOT = os.environ["AGVN_BAN_GIA"]
    with open(os.path.join(ROOT, sys.argv[1] + ".log"), "a", encoding="utf-8") as log:
        log.write(" ".join(sys.argv[2:]) + "\n")
    sys.exit(globals()[sys.argv[1]](ROOT, sys.argv[2:]))
