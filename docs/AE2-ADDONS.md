# AE2 addon adapters (NeoForge 1.21.1, ATM10 5.4)

This document records the AE2 addon inventory that the `feat/all-ae2addons` batch implements and
the later `feat/miss-thermal` batch extends. The filter is a **real 1.21.1 NeoForge artifact from
an upstream distribution** (Modrinth, CurseForge, GitHub Releases or maven), not whether the jar
happens to be installed in ATM10 5.4. Absence from the pack is never used as a reason to skip a
mod.

## Design rules

- **Two-stage loading**: `CompatMod`/`CompatGate` never import target classes. `CompatBootstrap`
  and the providers are loaded only after the Tandem API, target-mod and target-version gates pass.
- **Version gate**: every module declares an optional `neoforge.mods.toml` dependency and the
  runtime range is read back from that metadata (no drift between metadata and gate).
- **ServerGuard**: every `invoke` checks server thread, live non-spectator actor, dimension,
  chunk load and reach before mutation. Menu identity is checked when a menu is described.
- **Exception isolation / audit**: provider dispatch catches `RuntimeException`, returns a
  stable failure code, and `Audit` logs mutations at debug and failures at warn.
- **Public API first**: AE2 interfaces (`IPartHost`, `IConfigInvHost`,
  `IConfigurableObject`, `IPriorityHost`, `PatternProviderLogicHost`, `IChestOrDrive`) and the
  addon's public classes. No mixin access, no reflection into Tandem, no NBT writes, no GUI
  clicks, no forged client packets.
- **Explicit unsupported state**: addons that expose no server control API still get a module and
  register a read-only `<mod>.status` indicator with `status=GUI_UNSUPPORTED`. Inert modules
  document it but cannot attach a context.

## Coverage matrix

| Addon (folder) | Mod id | Target | Implemented | Unsupported / notes |
| --- | --- | --- | --- | --- |
| AppliedFlux (`appflux`) | `appflux` | 2.1.3 | accessor fast mode toggle, active indicator, local FE buffer | flux cell contents are AE2 cell state |
| ExtendedAE (`extendedae`) | `extendedae` | 2.2.25 | shared AE2 filters/settings/priority/pattern/cells; threshold export/emitter; tag/mod storage filters; interface page; caner mode; charger/circuit/crystal/inscriber/molecular/IO-port status; wireless connector/hub frequency; ingredient buffer | GUI animations/editors are not exposed |
| AE2WTLib (`ae2wtlib`) | `ae2wtlib` | 19.3.0 | terminal link/quantum/definition/hotkey/view-cells/singularity, refresh-binding button, terminal settings | quantum bridge frequency remains block-owned |
| MEGA Cells (`megacells`) | `megacells` | 4.10.1 | cell dock priority/cells; MEGA interface filters/settings/priority; MEGA pattern provider priority/count/slots | bulk-cell cutoff and portable workbench are GUI-only |
| Expanded AE (`expandedae`) | `expandedae` | 2.1.1 | pattern provider controls, colorable drive priority/cells, encoding terminal settings | drive color/terminal GUI actions not exposed |
| Advanced AE (`advanced_ae`) | `advanced_ae` | 1.6.7 | shared bus/pattern controls, advanced pattern priority/count/slots, reaction working/progress/tank, reaction settings | quantum armor/computer/pattern editor GUI-only |
| ME Requester (`merequester`) | `merequester` | 1.4.1 | request item/amount/batch/enabled + status, storage known/buffer | no fabricated crafting jobs |
| Ars Energistique (`arseng`) | `arseng` | 2.1.1-beta | converter AE charge/capacity/flow; source jar source/capacity/rates (read-only) | no invented source/FE |
| Immersive Energistics (`immeng`) | `immeng` | 1.1.0-beta | `immeng.connector.status` = `GUI_UNSUPPORTED` | connector has only IE wire/grid connectivity |
| AE2 Import Export Card (`ae2importexportcard`) | `ae2importexportcard` | 1.4.1 | `ae2importexportcard.status` = `GUI_UNSUPPORTED` | mixin-only card, no public filter API |
| AE2:Crafting Tree (`ae2ct`) | `ae2ct` | 1.1.1 | `ae2ct.status` = `GUI_UNSUPPORTED` | client-side screen |
| AEInfinityBooster (`aeinfinitybooster`) | `aeinfinitybooster` | 1.0.0.52 | `aeinfinitybooster.status` = `GUI_UNSUPPORTED` | mixin-only wireless range |
| Applied Mekanistics (`appmek`) | `appmek` | 1.6.3 | `appmek.status` = `GUI_UNSUPPORTED` | chemical cells/P2P have no public config API |
| EnderDrives (`enderdrives`) | `enderdrives` | 1.4.4 | `enderdrives.status` = `GUI_UNSUPPORTED` | mixin-only; use the AE2 drive adapter |
| AE2 Network Analyzer (`ae2netanalyser`) | `ae2netanalyser` | 2.1.3 | inert, `GUI_UNSUPPORTED` | client-side diagnostic item |
| AE2 JEI Integration (`ae2jeiintegration`) | `ae2jeiintegration` | 1.2.0 | inert, `GUI_UNSUPPORTED` | client-side JEI bridge |
| Soulplied Energistics (`soulplied_energistics`) | `soulplied_energistics` | 1.0.2 | inert, `GUI_UNSUPPORTED` | storage strategies only |
| AE Additions (`ae2additions`) | `ae2additions` | 6.0.2 | wireless transceiver role/channel/create/delete/status; crafting-storage read-only status | cells and DISK items are item-level content; no fluid/gas parts in 6.x |
| AE2 Things (`ae2things`) | `ae2things` | 1.4.2-beta | inert, `GUI_UNSUPPORTED` | 1.4.2-beta registers only DISK storage items, no block entity or menu |

## Shared AE2 control ids

Every adapter that subclasses `Ae2PartControlProvider` exposes the same intent-based ids with its
own prefix (`<mod>.`), optionally side-qualified for parts (`<mod>.<side>.`):

| Control | Meaning |
| --- | --- |
| `<prefix>[<side>.]filter.<n>` | config inventory slot; `action=add|clear`, value is an item id or `fluid:<id>` |
| `<prefix>[<side>.]setting.<name>` | enum `IConfigManager` setting |
| `<prefix>[<side>.]priority` | `IPriorityHost` priority |
| `<prefix>[<side>.]pattern_priority` | pattern-provider priority |
| `<prefix>[<side>.]pattern_count` / `pattern_slots` | read-only pattern count / capacity |
| `<prefix>[<side>.]cell.count` | read-only cell count |
| `<prefix>[<side>.]cell.<n>.status` / `.item` | read-only drive/cell-dock state |

Addon-specific ids are documented in each module `README.md` and in `docs/VERSION-MATRIX.md`.

## AE2 Things and AE Additions: upstream status

The earlier inventory wrongly equated "absent from ATM10 5.4" with "no adapter". Both mods do have
audited 1.21.1 NeoForge artifacts outside the pack and now have modules:

- **AE2 Things** is the **Forge/NeoForge port** by Technici4n, not the Fabric original:
  <https://github.com/Technici4n/AE2Things-Forge/releases/tag/1.4.2-beta> (asset
  `ae2things-1.4.2-beta.jar`, 2024-08-17) and CurseForge
  <https://www.curseforge.com/minecraft/mc-mods/ae2-things-forge> (file 5637783). It registers only
  DISK items in 1.4.2-beta, so the module is inert with `GUI_UNSUPPORTED`.
- **AE Additions** is the ExtraCells2 fork with mod id `ae2additions`:
  <https://modrinth.com/mod/ae-additions/version/6.0.2> (file `AEAdditions-1.21.1-6.0.2.jar`,
  2026-02-22) and GitHub <https://github.com/the9grounds/AE-Additions> (`mcVersion=1.21.1`,
  `modId=ae2additions`). Its ME Wireless Transceiver has a public server channel API, which the
  `ae2additions` module exposes.

`ae2insertexportcard` remains out of scope: the CurseForge card project that ships it is
`ae2importexportcard`, which already has a module. `appflux` is the mod id of AppliedFlux; the
folder is `appflux` for consistency with the mod id.

## Build verification note

The batch was compiled with `javac` against the real ATM10 5.4 target jars plus the NeoForge
21.1.215 / Minecraft 1.21.1 userdev classes. A full Gradle build was intentionally not run in this
worktree; run `./gradlew build` in CI or locally once the Gradle caches are complete. No game was
launched.
