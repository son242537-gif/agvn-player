# AGVN Player — Engineering Guide for Cloud CI/CD Sessions

**Repository:** StevenMXZ/Winlator-Ludashi fork at `agvn/base` (upstream commit b8048ac).  
**Application ID:** `com.agvn.player` · **Branch:** `agvn/main` (new repo, forked after phase 1).  
**License:** the app (APK and repository as a whole) is GPL-3.0-or-later ([`COPYING`](./COPYING), maintainer's decision 2026-10-02); upstream Winlator and AGVN source files stay MIT ([`LICENSE`](./LICENSE)); bundled components keep their own licenses. See [`docs/agvn/LICENSES.md`](./docs/agvn/LICENSES.md).

## What is AGVN Player?

A Vietnamese-first emulation environment for PC games on weak Android phones (Adreno 6xx/7xx, Mali, 6–8 GB RAM). It is Winlator-Ludashi rebrand that adds:
- One-tap AGVN game import (profile-driven configuration)
- Device-tiered presets (weak-phone optimization: 24 FPS cap, scaled resolution, RAM guards)
- Thermal & memory safeguards (prevents thermal throttle & "Out of Memory" force-close)
- Vietnamese UI for non-technical players
- AGVN branding + credit (agvn.io only; no ads, telemetry, or third-party accounts)
  - The site is agvn.io since 2026-10-05 (maintainer's decision). It was agvn.io.vn, which the published release notes keep.

**Goal:** Every AGVN game runs smoothly at 24–30 FPS on Snapdragon 6xx (2.8 GHz, Adreno 650) or equiv. with 6 GB RAM, measured on real devices by the maintainer before release.

## Coding Standards

### Fix the App for Every Game (maintainer's rule)
> "Sửa **app** để tương thích mọi game, **không** sửa game cho vừa app." — "Các sửa đổi là cho toàn game, không hy sinh chỉ để phục vụ một game duy nhất."

- **Fix the app, never the game:** do not change a game's files to make it run.
- **Every game, every supported phone:** a change must help all games, or at least not hurt any. Never make other games worse so that one game works.
- **No per-game code:** no game name, exe name or Steam ID in code paths. Key a fix on something general:
  - the engine or API (Unity, Unreal, Media Foundation, DXVK);
  - the driver or GPU;
  - a measured behavior.

  What only one game needs goes into that game's own profile or settings, where it cannot affect other games.
- **General thresholds and defaults:** derive them from how the system works, not from one game's numbers. A device report on one game shows a class of bugs; it is not the tuning target. Scale limits to the phone where it matters (for example free RAM as a share of total RAM, not a fixed number of MB).
- **Test beyond the reported game:** a behavior change found on one game is tested on 2–3 other games, other engines too where they apply, before merging. List them in the PR's Device Test Checklist.
- **If a fix helps one game but breaks another,** find a different general fix. A per-game exception is the last resort and needs the maintainer's approval.

### File & Naming
- **Repository structure:** Minimize diffs against upstream (`agvn/base` at b8048ac). New AGVN code lives in `app/src/main/java/com/winlator/cmod/agvn/` (package `com.winlator.cmod.agvn`); keep `namespace 'com.winlator.cmod'` in `app/build.gradle` (unchanged from Ludashi).
- **File size:** Keep newly created files ≤ 200 lines; split if larger.
- **Naming:** Kebab-case files/directories (already enforced by upstream); class names in PascalCase; constants in SCREAMING_SNAKE_CASE.

### Fixes Apply to Every Phone (maintainer's rule, 2026-10-05; widened 2026-12-01)
- A fix is general: it works from what a game did on the phone (its log: an error box, a crash, a black screen, running out of RAM), on any phone.
- Since 2026-12-01 a fix may also be switched on before any game fails, so that a phone need not fail once first:
  - from what the app's own check on that phone found (does this driver open the GPU, does this decoder start);
  - from the phone's hardware (GPU, chip, RAM), when a report from such a phone showed the failure. The code names
    that report, and gives way to a check on the phone once one can tell.
- Never sacrifice games that already run well to fix one game on one phone: no lower quality, fewer frames or extra prompts for them. A fix with a cost is offered when its problem shows, not turned on for every phone of a kind.
- An offer that did not help is not made again, and a run that froze or failed never counts as one that ran well.

### Commits & Branches
- **Conventional format** (no AI/assistant references):
  ```
  feat(driver): add fallback safety for unusable graphics drivers
  fix(diag): fix export zip size calculation
  docs(readme): update device tier thresholds
  refactor(agvn): consolidate profile validation
  ```
- **Branch naming:** `agvn/pNN-<slug>` based on `agvn/main` (e.g., `agvn/p03-crash-safety`). One phase per branch.
- **PR into `agvn/main`:** Maintainer reviews & merges; each PR includes a **device test checklist** (see ROADMAP).

### Hard Rules (Never Commit)

1. **No keystores, passwords, or secrets:** Release signing is done locally by the maintainer.
   - Keystores, `keystore.properties`, signing passwords → `.gitignore`; they live only on the maintainer's machine, outside the repo.
   - Cloud builds are **unsigned** or **debug-signed only** (no release key in CI).
   - Environment variable `AGVN_KEYSTORE_PROPS` overrides the keystore path for future CI.

2. **No features requiring root or in-app ADB self-pairing** (security risk for non-technical users).

3. **No in-app telemetry, ads, or external links** (except agvn.io in About screen and diagnostic exports).
   - Nothing is sent or fetched by itself, and no third-party account is ever needed. What follows are the
     maintainer's exceptions; nothing about the device goes out but in a log the player sends.
   - Downloads the player asks for (maintainer's decision, 2026-12-01), checked by size and SHA-256 wherever the app
     knows them:
     - optional parts of the app and the game profile list, only from this repository's GitHub Releases
       (`agvn/AgvnParts`: Proton 10 and Wine Mono, when a build leaves them out of the APK, see
       [`docs/agvn/thanh-phan-tai-khi-can.md`](./docs/agvn/thanh-phan-tai-khi-can.md); and Proton 11, the third Wine,
       which no build bundles, see [`docs/agvn/proton-11.md`](./docs/agvn/proton-11.md); the profile list only on
       the player's tap of "Kiểm tra cập nhật", never by the daily check, see
       [`docs/agvn/ho-so-game-qua-releases.md`](./docs/agvn/ho-so-game-qua-releases.md));
     - a game's run-time package (RTP), only from its maker's official site, after the player has read and accepted
       the maker's license; the app holds no RTP (see
       [`docs/agvn/tai-rtp-rpg-maker.md`](./docs/agvn/tai-rtp-rpg-maker.md)).
   - The app downloads no game (maintainer's decision, 2026-12-02): agvn.io lists each game's files on file hosts,
     and the phone's browser downloads them. The app offers to unpack a game archive that has just arrived in
     Download; for that it reads the names, sizes and times of the files there, and uses no network. See
     [`docs/agvn/tep-nen-moi-trong-download.md`](./docs/agvn/tep-nen-moi-trong-download.md).
   - A log the player chooses to send (2026-12-01): only on their tap, and they can see what goes. It goes to
     `nhat-ky.agvn.io`, a relay to the maintainer's Discord channel (`tools/agvn/nhat-ky-worker`). No key or token
     for it is ever in the APK. See [`docs/agvn/gui-nhat-ky.md`](./docs/agvn/gui-nhat-ky.md).
   - Exception, approved by the maintainer: the in-app updater (`agvn/AgvnUpdater`).
     - It reads `agvn-update.txt` and the APK named there, only from this repository's GitHub Releases.
     - It sends nothing about the device.
     - Updates are never forced: the player chooses "Cập nhật" or "Để sau", can turn the checks off, and an older
       version keeps working. Nothing downloads or installs by itself (maintainer's rule, 2026-10-09).

4. **Do not break upstream structure needlessly:** Keep diffs small and focused; new code in new files where sensible.

## Build Instructions (Linux / Cloud Environment)

### Prerequisites
- **OS:** Ubuntu 24.04 LTS (x86_64, run as root or with sudo)
- **Environment:** `ANDROID_HOME=/opt/android-sdk`, JDK 17+ (cloud typically has 21)
- **Setup:** Run `scripts/agvn/cloud-setup.sh` (idempotent, ~5 min)

### One-Time Setup
```bash
bash scripts/agvn/cloud-setup.sh
source ~/.bashrc  # or re-login for ANDROID_HOME to take effect
```

### Build Release APK
```bash
export ANDROID_HOME=/opt/android-sdk
export AGVN_VERSION_CODE=2
./gradlew assembleRelease --no-daemon
# Output: app/build/outputs/apk/release/app-release.apk
```
The first build downloads large archives and checks each against `scripts/agvn/pins.txt`: imagefs, Proton 9, Proton
10.0-4 (the second Wine, for WMV movies Proton 9 cannot play; new games go to Proton 9; a `.wcp` in `assets/agvn/`, see
`app/agvn-wine.gradle`) and Wine Mono 9.3.1 (the .NET runtime, unpacked on the phone only for .NET games) from GitHub,
and Ren'Py 8.5.3 (RAPT and SDK, for the Ren'Py runner) from renpy.org into `app/agvn-downloads/` (see
`app/agvn-renpy.gradle`), Ren'Py 7.8.7 the same way (the runner for Ren'Py 6 and 7 games, Python 2.7; see
`app/agvn-renpy7.gradle`), and Godot's Android library 4.7.2 from Maven Central (for the Godot runner; its engine is
AGVN's own build, `app/agvn-godot/`, made by `scripts/agvn/godot/build-godot.sh`, see `app/agvn-godot.gradle`). In a
fresh cloud checkout, run `scripts/agvn/prepare-native-deps.sh` first.

Two engines are built from source and committed as libraries in `app/src/main/jniLibs/arm64-v8a/`, each checked
against its pin at every build: `libmkxp-z.so` (RPG Maker XP/VX/VX Ace, `scripts/agvn/mkxp-z/build-mkxp-z.sh`) and
`libeasyrpg.so` (RPG Maker 2000/2003, EasyRPG Player, `scripts/agvn/easyrpg/build-easyrpg.sh`). mkxp-z is there
twice more, with the Ruby the old RPG Makers had: `libmkxp-z-19.so` (Ruby 1.9.3) and `libmkxp-z-18.so` (Ruby 1.8.7),
offered to a game whose scripts stop on Ruby 3.1 (`scripts/agvn/mkxp-z/old-ruby/build-mkxp-z-old-ruby.sh`). A third
engine is there the same way: `libkrkr2yuri.so` (KiriKiri visual novels, Kirikiroid2Yuri on cocos2d-x,
`scripts/agvn/kirikiri/build-krkr2.sh`; maintainer's decision 2026-12-02), with the Java classes it calls by name in
`app/src/krkr2` and its own files in `assets/agvn/krkr2`; a game runs on it only by the player's choice in "Cách chạy",
and only when the app finds none of its archives locked (see [`docs/agvn/kirikiri.md`](./docs/agvn/kirikiri.md)).
Rebuild one only to change its version or its patches, and commit the library with `scripts/agvn/pins.txt`.

`AGVN_OPTIONAL_PARTS` in `gradle.properties` is `download` since 0.1.119 (maintainer's word, 2026-12-03, for every
phone): Proton 10 and Wine Mono are left out of the APK (151 MB), and the app downloads one, with the player's
yes, when a game needs it. `bundled` puts them back in the APK. Both files are on the `thanh-phan-1` release, and the
publish script stops when one is missing there. Switch it only on the maintainer's word. Proton 11.0-3 (the third Wine, for a
game Proton 10 does not cure; maintainer's decision 2026-12-02) is always such a download: `./gradlew
:app:downloadWine11` fetches and checks its package for him to put on that release, and no build needs it. The publish script stops
until that release holds the package, so no build offers players a download that is not there.

"Thêm từ tệp nén" unpacks game archives in the app: ZIP through zip4j, 7z through commons-compress, and RAR, tar and the
rarer methods through 7-Zip 25.01, a separate program committed as `app/src/main/jniLibs/arm64-v8a/libagvn7zz.so`
(LGPL with the unRAR restriction, maintainer's decision 2026-11-20). Rebuild it only to change its version:
`scripts/agvn/7zip/build-7zz.sh` (`--host` builds a PC copy the unit tests use when it is there).

### Publish an Update (maintainer's PC only)
Phones update themselves from GitHub Releases (Cài đặt → Cập nhật ứng dụng). There are two channels (maintainer's
decision, 2026-12-01): the release every phone gets, and a test build ("bản thử") that only a phone whose player
turned "Nhận bản thử" on reads. A large change, or one no device has run, goes to the test build first and to every
phone some days later, with a higher version code. The script builds with the release key, so it runs only on the
maintainer's PC, after `gh auth login`:
```powershell
# release v<AGVN_VERSION_NAME> from gradle.properties; Bypass because Windows blocks .ps1 files by default
powershell -ExecutionPolicy Bypass -File .\tools\agvn\dang-ban-cap-nhat.ps1
# the test build: one pre-release with the fixed tag "ban-thu", replaced each time
powershell -ExecutionPolicy Bypass -File .\tools\agvn\dang-ban-cap-nhat.ps1 -BanThu
```
- Going back: the last version that ran well on every phone is kept on a branch (`agvn/backup-<version>`, now
  `agvn/backup-0.1.115`). Android installs only a higher code, so going back means releasing that branch again with a
  higher code. See "Quay về bản cũ" in [`docs/agvn/cap-nhat-ung-dung.md`](./docs/agvn/cap-nhat-ung-dung.md).
- Before each release, a cloud session raises `AGVN_VERSION_CODE` and `AGVN_VERSION_NAME` in `gradle.properties`.
  Android only installs a higher code over the installed one.
- It also writes the player-facing notes to `docs/agvn/release/ghi-chu-phat-hanh-v<version>.txt`.
- The public download link is fixed (maintainer's decision, 2026-10-01):
  `https://github.com/son242537-gif/agvn-player/releases/latest/download/AGVN-Player.apk`.
  Every release attaches the APK as `AGVN-Player.apk` (the script does this); never rename that asset.

See [`docs/agvn/cap-nhat-ung-dung.md`](./docs/agvn/cap-nhat-ung-dung.md).

### Build & Run Unit Tests
```bash
./gradlew testReleaseUnitTest --no-daemon
# Tests profile schema, exe resolver, device tiers, FPS step-down, INI merge, driver-version parsing
```

### Compile Check (No Build Artifacts)
```bash
./gradlew compileReleaseSources --no-daemon
```

### Skip Vulkan Validation Layer Bundling
The local build includes vulkan-validation-layers (for debug). Cloud builds omit this step — the app runs without validation. Edit `app/build.gradle` `postBuild` task to skip if needed (debug builds do not require it).

## Testing Reality

- **Cloud environment:** No Android device is available. Verify by compiling and unit tests.
- **Device testing:** The maintainer tests on a POCO F8 Pro (Snapdragon 8 Elite / Adreno 830, Android 16 / HyperOS 3) using adb logcat, dumpsys, and field measurements before approving each PR for merge to `agvn/main`.
- **Every PR description must include a "Device Test Checklist"** section listing:
  - Build test (compilation successful, APK signature verified)
  - Install test (safe to install beside existing Ludashi)
  - Functional tests (phase-specific, e.g., driver fallback, crash export, game import)
  - Other games: for a behavior change, 2–3 games besides the one that showed the bug (see "Fix the App for Every Game")
  - Regression test (previous phase features still work)

## Roadmap & Phase Dependencies

See [`docs/agvn/ROADMAP.md`](./docs/agvn/ROADMAP.md) for the full 10-phase plan, status, and sequential/parallel dependencies.

**Summary:** Phases 1–7 are strictly sequential (shared `XServerDisplayActivity.java`, strings file). Phase 8 can start after phase 2 (branding is parallel). Phase 9 is a standalone PC-side toolkit. Phase 10 is the release candidate after all prior phases merge.

## Critical Files & References

- `app/src/main/java/com/winlator/cmod/agvn/` — all new AGVN code
- `app/src/main/res/values/agvn_strings.xml` — Vietnamese strings (shared by phases 3–7)
- `app/src/main/assets/agvn/` — config JSON, denylist, assets
- `tools/build-windows.ps1`, `tools/pins.txt`, `scripts/agvn/cloud-setup.sh` — reproducible build
- `docs/agvn/phases/` — detailed phase files for reference during implementation

## Attribution & Copyright

- **Original:** BrunoSX (Winlator), StevenMXZ (Ludashi fork)
- **AGVN additions:** Licensed MIT (same as upstream), distributed as part of the GPL-3.0-or-later app; source code must remain public, and every release tag is the source of that APK
- **Third-party notices:** Wine, proot, patchelf, Mesa, DXVK, FEX, Box64, Turnip — see bundled licenses in app
- **Copyright year:** Keep BrunoSX/StevenMXZ notices in all derivative files; add "Copyright (c) 2026 agvn.io" to new AGVN modules

## Further Reading

- [`docs/agvn/ban-giao-phien-cloud.md`](./docs/agvn/ban-giao-phien-cloud.md) — hand-over notes of the last cloud
  session (2026-12-02): branches, what waits on the maintainer, what comes next. Read it first when continuing.
- [`docs/agvn/ROADMAP.md`](./docs/agvn/ROADMAP.md) — phase overview, dependencies, effort estimates
- [`docs/agvn/phases/phase-02-*.md`](./docs/agvn/phases/) through phase-10 — detailed requirements, code references, success criteria, test checklists
- [`docs/agvn/device-findings.md`](./docs/agvn/device-findings.md) — measured performance characteristics (Adreno 830, 960×544 resolution, thermal limits)
- [`scripts/agvn/`](./scripts/agvn/) — cloud build environment setup and native dependency pinning
