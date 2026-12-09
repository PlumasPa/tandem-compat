# Version matrix (Forge 1.21.1)

One row per adapter module. See `docs/ADDING-A-COMPAT.md` for naming rules. Only record builds
that actually happened; `unsupported` rows are deliberate and carry upstream evidence, not
placeholders for unimplemented work.

| Mod | Loader | MC version | Adapter version | Tandem core range | tandem-api | Target mod range | Status | Notes |
| --- | --- | --- | --- | --- | --- | --- | --- | --- |
| _template | forge | 1.21.1 | 0.1.0 | [0.1.0,1.0.0) | 1.0.0 | [1.0.0,) (example) | template | ForgeGradle 6.0.54 / Forge 1.21.1-52.1.21 / JDK 21. Two-stage loading, `CompatGate`, `VersionGuard`, inert provider. Build-verified 2026-12-08. |
| storagedrawers | forge | 1.21.1 | 0.1.0 | [0.1.0,1.0.0) | 1.0.0 | [13.11,14) | testing | Real adapter against Storage Drawers **13.11.4** Forge 1.21.1 (Modrinth `storagedrawers`, verified 2026-12-09). Controls: lock empty/populated, insertion priority, void, seal, conceal, show-quantity, upgrade add/remove, item extraction. Built with `reobfJar`. Runtime-verified: provider registered, 10 controls described, lock/priority/unlock invokes returned `OK`. |
| entangled | forge | 1.21.1 | 0.1.0 | [0.1.0,1.0.0) | 1.0.0 | [1.3,1.4) | testing | Real adapter against Entangled **1.3.21a** Forge 1.21.1 (Modrinth `entangled`, verified 2026-12-09). Requires `supermartijn642corelib` 1.1.27 and `supermartijn642configlib` 1.1.8 at runtime. Controls: bound/valid/target indicators, bind, unbind. Built with `reobfJar`. Runtime-verified: provider registered, 5 controls described, bind/unbind returned `OK` and the target indicator updated. |
| ae2 | forge | 1.21.1 | 0.1.0 | [0.1.0,1.0.0) | 1.0.0 | [19.2,20) | unsupported | No Forge 1.21.1 artifact. Modrinth `ae2` `forge` + `1.21.1` → **0** versions; `neoforge` + `1.21.1` → 33 (newest 19.2.20). Module remains an inert compile skeleton behind the target gate. |
| mekanism | forge | 1.21.1 | 0.1.0 | [0.1.0,1.0.0) | 1.0.0 | [10.7,11) | unsupported | No Forge 1.21.1 artifact. Modrinth `mekanism` `forge` + `1.21.1` → **0** versions; `neoforge` + `1.21.1` → 21 (newest 10.7.19.85). Module remains an inert compile skeleton behind the target gate. |
| create | forge | 1.21.1 | — | — | — | [6.0,7) | unsupported | No Forge 1.21.1 artifact. Modrinth `create` `forge` + `1.21.1` → **0** versions; `neoforge` + `1.21.1` → 11 (newest 6.0.10+mc1.21.1). No module is created until upstream publishes a Forge build. |

## Toolchain

| Item | Value |
| --- | --- |
| Gradle | 8.12 (wrapper) |
| ForgeGradle | 6.0.54 (`net.minecraftforge.gradle`) |
| Forge | 1.21.1-52.1.21 |
| Minecraft | 1.21.1 |
| Mappings | official |
| JDK | 21 (toolchain and Gradle runtime) |
| Production packaging | `reobfJar` (see note below) |

### Production packaging and `reobfJar`

Both real modules enable `minecraft.reobf = true`, so every shipped jar is produced by the
`reobfJar` task. On 1.21.1 Forge runs Mojang official names at runtime; ForgeGradle's default
reobf mapping targets legacy SRG (`m_xxxxx_`) and produces a jar that loads but fails at the first
Minecraft call. This was reproduced in-game on 2026-12-09:

```
java.lang.NoSuchMethodError: 'net.minecraft.server.MinecraftServer
net.minecraft.server.level.ServerLevel.m_7654_()'
  at ...ServerGuard.verify(ServerGuard.java:36)
```

Each module therefore points `reobfJar.mappings` at a generated identity TSRG2 map
(`build/reobf/identity.tsrg`, header only). The production jar still comes from `reobfJar` and the
manifest/path are unchanged, but names stay official. Runtime verification after that change:
`compat list` shows both providers and every `describe`/`invoke` returns `OK`.

## Evidence for `unsupported` rows

Checked 2026-12-09 against the Modrinth v2 API:

```
GET https://api.modrinth.com/v2/project/ae2/version?loaders=["forge"]&game_versions=["1.21.1"]
  -> []
GET https://api.modrinth.com/v2/project/ae2/version?loaders=["neoforge"]&game_versions=["1.21.1"]
  -> 33 versions (newest 19.2.20)
GET https://api.modrinth.com/v2/project/mekanism/version?loaders=["forge"]&game_versions=["1.21.1"]
  -> []
GET https://api.modrinth.com/v2/project/mekanism/version?loaders=["neoforge"]&game_versions=["1.21.1"]
  -> 21 versions (newest 10.7.19.85)
GET https://api.modrinth.com/v2/project/create/version?loaders=["forge"]&game_versions=["1.21.1"]
  -> []
GET https://api.modrinth.com/v2/project/create/version?loaders=["neoforge"]&game_versions=["1.21.1"]
  -> 11 versions (newest 6.0.10+mc1.21.1)
```

Supported Forge lines confirmed in the same pass:

```
storagedrawers forge 1.21.1 -> 34 versions, newest 1.21.1-13.11.4
entangled      forge 1.21.1 ->  6 versions, newest 1.3.21a-forge-mc1.21
```

Re-check these sources before changing a row. Upstream may add Forge builds later; do not copy a
NeoForge jar into `libs/` and call it Forge support.

<!--
Status values: research | planned | wip | testing | released | unsupported | template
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
