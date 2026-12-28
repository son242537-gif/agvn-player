# AGVN Player — Roadmap & Phases

**Goal:** Transform Winlator-Ludashi into a weak-phone optimized emulation environment with Vietnamese UI and one-tap game import.

## Phase Overview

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

## Progress after the 10 phases (as of 2026-10-02)

`agvn/main` is at **0.1.5 (code 7)**, the same code as the published tag `v0.1.5`. #53 brought in the release branch
`agvn/p43-release-0.1.3`. Phones update themselves from GitHub Releases (see `cap-nhat-ung-dung.md`).

| Version | Code | Published | What changed (player notes in `docs/agvn/release/`) |
|---------|------|-----------|------------------------------------------------------|
| 0.1.0–0.1.2 | 2–4 | Not on GitHub Releases | Phases 2–10, game import, controls, HTML runner, profile catalog, Zink Mesa 25.1.9 (#34) |
| 0.1.4 | 6 | ✅ 2026-10-01 | In-app update, MF video, saves, `?` help, settings fixes, frame pacing, RAM/heat warnings, multi-game folders |
| 0.1.5 | 7 | ✅ 2026-10-02 | Partial-copy check for game files, sound in the RPG Maker MV HTML runner |

The stacked PRs for 0.1.4 (#37, #38, #40–#51) are in `agvn/main` through #53 and closed.

| Open work | PR / branch | Status |
|-----------|-------------|--------|
| DDraw wrapper: restore Wine's ddraw | #39 `agvn/fix-ddraw-restore` | ✅ Done after 0.1.148 in `AgvnDxvkSet`; #39 itself is not needed |
| CLAUDE.md rule: fix for every game, never for one game | #52 `agvn/p42-every-game-rule` | ⏳ Open, based on 0.1.2 |
| Game main thread on fast cores + perf hints | `agvn/p44-game-cpu` (no PR) | 🚧 In progress, on 0.1.5 |
| App under GPL-3.0-or-later (maintainer's decision 2026-10-02); plan for native Ren'Py / RPG Maker XP–VX Ace | `agvn/p49-gpl-license` (no PR) | 🚧 Waiting for the release with the first native engine |
| Ren'Py 8 games run natively (Ren'Py 8.5.3 Android) | `agvn/p50-renpy8` (on p49, no PR) | 🚧 In progress |
| Keep games alive; tell a crash from a normal exit | `agvn/p53-game-session` (on p50, no PR) | 🚧 In progress |
| RPG Maker XP/VX/VX Ace games run natively with mkxp-z (`libmkxp-z.so` built from pinned sources) | `claude/great-goodall-qjemo1` (on p53, no PR) | 🚧 Built and wired in; waiting for device test |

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
3. **Implement on a branch:** Create `agvn/pNN-<slug>` based on `agvn/main`; one phase per branch.
4. **Include device test checklist:** PR description lists all manual tests + expected results.
5. **Merge to `agvn/main`:** Maintainer reviews, runs device tests, merges.

## Key Measurements & Targets

From device testing on a Snapdragon 8 Elite / Adreno 830 with a UE5 DX11 game:
- **Baseline (1280×720):** 29.7 FPS, 1.5 GB RAM, 46°C GPU
- **Weak tier (960×544):** −16% GPU busy (not a 2× speedup; fixed costs dominate)
- **Thermal limit:** Sustained 45°C OK; >50°C requires user intervention
- **RAM available:** Start with >1.5 GB free for safe launch (device-dependent)

**Real lever for weak phones:** Correct .exe + working GPU driver (P3/P4) and texture/resolution reduction done on PC (P9), then applied via tier selection (P5) or user override (P5).

See [`device-findings.md`](./device-findings.md) for detailed numbers and test procedures.
