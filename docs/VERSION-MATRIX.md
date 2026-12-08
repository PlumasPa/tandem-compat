# Version matrix (Forge 1.21.1)

One row per adapter module. See `docs/ADDING-A-COMPAT.md` for naming rules. Only record builds
that actually happened; `blocked` rows are deliberate, not placeholders for unimplemented work.

| Mod | Loader | MC version | Adapter version | Tandem core range | tandem-api | Target mod range | Status | Notes |
| --- | --- | --- | --- | --- | --- | --- | --- | --- |
| _template | forge | 1.21.1 | 0.1.0 | [0.1.0,1.0.0) | 1.0.0 | [1.0.0,) (example) | template | ForgeGradle 6.0.54 / Forge 1.21.1-52.1.21 / JDK 21. Two-stage loading, `CompatGate`, `VersionGuard`, inert provider. Build-verified 2026-12-08: `:modules:_template:jar` -> `BUILD SUCCESSFUL`, 10,034-byte jar with interpolated `mods.toml`/`pack.mcmeta`. Not run in-game. |
| mekanism | forge | 1.21.1 | 0.1.0 | [0.1.0,1.0.0) | 1.0.0 | [10.7,11) | blocked | Compile skeleton behind the target gate. Mekanism 10.7.x for 1.21.1 is NeoForge-only (GitHub releases + Modrinth checked 2026-12-08); last Forge line is 10.4.x on 1.20.1. Gradle reports `SKIPPED` until a Forge jar is placed in `libs/`; provider returns `COMPAT_MEKANISM_UNIMPLEMENTED`. |
| ae2 | forge | 1.21.1 | 0.1.0 | [0.1.0,1.0.0) | 1.0.0 | [19.2,20) | blocked | Compile skeleton behind the target gate. AE2 19.2.x for 1.21.1 is NeoForge/Fabric-only; last Forge line is `forge/v15.4.12` on 1.20.1. Gradle reports `SKIPPED` until a Forge jar is placed in `libs/`; provider returns `COMPAT_AE2_UNIMPLEMENTED`. |

## Toolchain

| Item | Value |
| --- | --- |
| Gradle | 8.12 (wrapper) |
| ForgeGradle | 6.0.54 (`net.minecraftforge.gradle`) |
| Forge | 1.21.1-52.1.21 |
| Minecraft | 1.21.1 |
| Mappings | official |
| JDK | 21 (toolchain and Gradle runtime) |

## Evidence for the blockers

- Mekanism GitHub releases: 1.21.1 assets (`Mekanism-1.21.1-10.7.19.85.jar`) target NeoForge.
- Modrinth project `mekanism`, filter `game_versions=["1.21.1"]`, `loaders=["forge"]` → 0 versions.
- AE2 GitHub releases: `neoforge/v19.2.20` for 1.21.1, `forge/v15.4.12` for 1.20.1.
- Modrinth project `ae2`, filter `game_versions=["1.21.1"]`, `loaders=["forge"]` → 0 versions.

Re-check these sources before changing a `blocked` row. Upstream may add Forge builds later.

<!--
Status values: research | planned | wip | blocked | testing | released | template
Columns:
  Mod                  target mod key (for example mekanism)
  Loader               forge (only this repository)
  MC version           target Minecraft version (for example 1.21.1)
  Adapter version      compat_adapter_version
  Tandem core range    tandem version range from mods.toml
  tandem-api           compiled API version (major must match and minor must not exceed core)
  Target mod range     compat_target_mod_range
  Status               see above
  Notes                pack, machine coverage, blockers
-->
