# AGVN Player — Roadmap & Phases

**Goal:** Transform Winlator-Ludashi into a weak-phone optimized emulation environment with Vietnamese UI and one-tap game import.

## Phase Overview

This table is the state of 2026-09-28, kept as a record; what came after is in the next section.

| Phase | Name | Dependencies | Effort | Status |
|-------|------|--------------|--------|--------|
| 1 | Baseline build (unmodified Ludashi) | — | 4h | ⏸ Local-only setup |
| 2 | App identity & signing | P1 | 4h | ✅ Merged (#1), device test pending |
| 3 | Crash safety & diagnostics | P2 | 4h | ✅ Merged (#2), device test pending |
| 4 | AGVN game import profile | P3 | 8h | ✅ Merged (#3), device test pending |
| 5 | Device tiering & auto presets | P4 | 6h | ✅ Merged (#4), device test pending |
| 6 | In-game thermal & RAM guards | P5 | 4h | ✅ Merged (#5), device test pending |
| 7 | Pre-launch RAM check & UE texture pool | P6 | 5h | ✅ Merged (#6), device test pending |
| 8 | Vietnamese UI & AGVN branding | P2, P7 | 10h | ✅ Merged (#7), device test pending |
| 9 | PC weak-build toolkit | P4 | 6h | ✅ Merged (#9), needs real game files to calibrate |
| 10 | Release candidate & field test | All | 4h | 🔶 Tooling/docs merged; signing, device, AV and field tests pending (maintainer) |

**Total estimated effort:** 55 hours  
**Sequential path:** P1→P2→P3→P4→P5→P6→P7 (shared code files)  
**Parallel opportunity:** P8 after P2; P9 after P4 (touches no app code)

## Progress after the 10 phases (as of 2026-12-29)

Every phone is offered **0.1.147 (code 161)**; **0.1.148 (code 162)** is the test build. 125 versions came out for every
phone between 2026-10-01 and 2026-12-19. Phones get them from GitHub Releases, inside the app (`cap-nhat-ung-dung.md`).
The release branch, what waits on the maintainer and what comes next: [`ban-giao-phien-cloud.md`](./ban-giao-phien-cloud.md).

| Versions | Published | What changed (player notes of each version in `docs/agvn/release/`) |
|----------|-----------|---------------------------------------------------------------------|
| 0.1.0–0.1.2 | Not on GitHub Releases | Phases 2–10, game import, controls, HTML runner, profile catalog, Zink Mesa 25.1.9 (#34) |
| 0.1.4–0.1.5 | 1–2 Oct | In-app update, MF video, saves, `?` help, frame pacing, RAM/heat warnings, partial-copy check for game files |
| 0.1.6–0.1.32 | 2–8 Oct | App under GPL-3. Ren'Py 8, RPG Maker XP/VX/VX Ace and Godot 4 run natively; "Tự sửa lỗi"; .NET games; Proton 10 |
| 0.1.33–0.1.74 | 9–31 Oct | A new version of a game shares the old one's saves; a second way to install an update; NW.js and Electron games as web games |
| 0.1.75–0.1.117 | 3 Nov–2 Dec | Six languages (0.1.88); "Thêm từ tệp nén" and "Cách chạy" (0.1.101); SRPG Studio; MIDI |
| 0.1.118–0.1.120 | 3–5 Dec | EasyRPG (RPG Maker 2000/2003), Ren'Py 7, KiriKiri, old Ruby, Proton 11, RTP from its maker's site; Proton 10 and Wine Mono out of the APK |
| 0.1.121–0.1.135 | 9–13 Dec | Unreal movies; "Trái đi, phải xoay" in 3D games; a game that twice did not come up is started another way |
| 0.1.143–0.1.147 | 15–19 Dec | Video recording; the fast file lookup made again (OPPO, OnePlus); map lines on Mali; screen sharing |
| 0.1.148 | Test build, 22 Dec | The phone's own graphics driver where Turnip does not know the GPU yet |
| 0.1.149 | Being prepared | Safer saves, a library with play time and search, tools while playing, more of web and Ren'Py games in "Chạy nhẹ", repairs that know more faults, small updates |

| Open work | PR / branch | Status |
|-----------|-------------|--------|
| DDraw wrapper: restore Wine's ddraw | #39 `agvn/fix-ddraw-restore` | ✅ Done after 0.1.148 in `AgvnDxvkSet`; #39 itself is not needed |
| CLAUDE.md rule: fix for every game, never for one game | #52 `agvn/p42-every-game-rule` | ✅ In CLAUDE.md since 2026-10-05; #52 itself is not needed |
| Game main thread on fast cores + perf hints | `agvn/p44-game-cpu` (no PR) | ⏸ Not merged: measured well on the POCO, waits for a MediaTek phone (`hieu-nang-moi-may.md`) |
| GPL-3, Ren'Py 8, game session, RPG Maker XP/VX/VX Ace | `agvn/p49-gpl-license`, `agvn/p50-renpy8`, `agvn/p53-game-session`, `claude/great-goodall-qjemo1` | ✅ Released in 0.1.6 |

Still open from `handoff-pc.md`:
- OpenGL games flicker black once a second at low settings. The Zink abort is fixed by #34; the flicker cause is unknown.
- Dimensity/Mali checks on a real phone.
- The v0.1.0 RC report (`rc-test-report.md`) and the weak-phone field test are not filled in.

---

## Beyond the phases: what other players do better (01/12/2026)

A read of MTool, GVNVH18 Player and GameHub (their APK files only, nothing run) lists what AGVN Player can learn from
them: small fixes that need no rule change, larger open-source runtimes (Ren'Py 7, Ruby 1.9 for mkxp-z, EasyRPG
Player, a native KiriKiri), and ideas that wait on the maintainer's decision about the rules. See
[`hoc-tu-app-khac.md`](./hoc-tu-app-khac.md). No closed code is taken from them ([`LICENSES.md`](./LICENSES.md)).

## Beyond the phases: iOS (saved, not started)

An iOS app for the "Chạy nhẹ" engines (HTML first, then Ren'Py, Godot, mkxp-z, KiriKiri) was planned and set aside on
2026-11-25, to be started when the maintainer asks. Windows games need JIT, so not through TestFlight or the App Store;
sideloaded with JIT they run, as Madeira (FEX + Wine + DXMT, GPL-3) shows. Plan, build and TestFlight steps, decisions
still open, minimum iPhone: [`ios/ke-hoach-ios.md`](./ios/ke-hoach-ios.md).

## Implementation notes (deviations decided during the build)

- P2: a missing `keystore.properties` does not fail the default release build (cloud/test builds are debug-signed with a warning); `-PagvnRequireReleaseSigning=true` makes it fatal for real releases.
- P6: temperature comes from battery temperature + `PowerManager` thermal status/headroom (no `dumpsys`, which needs the DUMP permission); raw CPU/GPU 45 °C is the normal steady state on the Adreno 830 and is not used as a trigger.
- P7: no "Sạch RAM" button (Android 14+ lets an app kill only its own processes; AGVN never kills other apps); Unreal overrides go to the per-user `Saved/Config/Windows*/Engine.ini` in the Wine prefix with `r.Streaming.PoolSize`.
- Simulated Touchscreen is on by default for imported games and for games added from the file manager.

## Quick Phase Summaries

| Phase | Summary |
|-------|---------|
| 1 | Baseline build (unmodified Ludashi @ b8048ac, local-only setup) |
| 2 | App identity (`com.agvn.player`), signing, pinned build artifacts |
| 3 | Crash safety (driver fallback, unusual driver detection), one-tap diagnostic export |
| 4 | AGVN profile schema (exe/args/env/FPS/resolution/texture pool), game import via "Thêm game AGVN" |
| 5 | Device tier detection (SoC/GPU), auto-apply weak-phone presets (24 FPS, 854×480, 512 MB pool) |
| 6 | In-game thermal monitor (warn >45°C), RAM guard (warn <300 MB free) |
| 7 | Pre-launch RAM check, UE Engine.ini texture pool config |
| 8 | Vietnamese UI on 8 customer-facing screens, AGVN branding (icon, splash, About, licenses) |
| 9 | PC toolkit: measure textures, generate profiles, QC gates (PSNR, header validation) |
| 10 | RC build, test matrix, antivirus scan, Vietnamese install guide, beta field test on 2–3 weak phones |

---

## Dependency Graph

```
P1 (local)
  └─→ P2 (app identity)
      ├─→ P3 (crash safety)
      │   └─→ P4 (game import)
      │       ├─→ P5 (device tiers)
      │       │   └─→ P6 (thermal/RAM)
      │       │       └─→ P7 (pre-launch)
      │       └─→ P9 (PC toolkit)
      └─→ P8 (branding/i18n) ← waits for P7 to merge (Kotlin sweep)
            └─→ P10 (RC & test) ← depends on P2-P9 completion
```

## How to Contribute

1. **Claim a phase:** Pick the next unblocked phase from the roadmap.
2. **Read the phase file:** Open `docs/agvn/phases/phase-NN-<slug>.md` for detailed requirements, code files, and success criteria.
3. **Implement on a branch:** Create `agvn/pNN-<slug>` based on the release branch ([`ban-giao-phien-cloud.md`](./ban-giao-phien-cloud.md)); one phase per branch.
4. **Include device test checklist:** PR description lists all manual tests + expected results. What is still to be tried
   on a phone is on one sheet: [`phieu-thu-may.md`](./phieu-thu-may.md).
5. **Merge to the release branch:** Maintainer reviews, runs device tests, merges.

## Key Measurements & Targets

From device testing on a Snapdragon 8 Elite / Adreno 830 with a UE5 DX11 game:
- **Baseline (1280×720):** 29.7 FPS, 1.5 GB RAM, 46°C GPU
- **Weak tier (960×544):** −16% GPU busy (not a 2× speedup; fixed costs dominate)
- **Thermal limit:** Sustained 45°C OK; >50°C requires user intervention
- **RAM available:** Start with >1.5 GB free for safe launch (device-dependent)

**Real lever for weak phones:** Correct .exe + working GPU driver (P3/P4) and texture/resolution reduction done on PC (P9), then applied via tier selection (P5) or user override (P5).

See [`device-findings.md`](./device-findings.md) for detailed numbers and test procedures.
