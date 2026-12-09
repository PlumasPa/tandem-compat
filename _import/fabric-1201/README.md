# tandem-compat-fabric-1201

Tandem compatibility adapters for **Minecraft 1.20.1 / Fabric**.

This repository is independent of `tandem-compat-fabric` (1.21.1) and
`tandem-compat-1201` (Forge 1.20.1). Each adapter is a separate Fabric mod that
registers a `MachineControlProvider` with Tandem. All providers use only the
Fabric API and the target mod's public server-side API. No client packet is
forged, no GUI is clicked and no NBT is written.

## Toolchain

| Item | Value |
| --- | --- |
| Minecraft | 1.20.1 |
| Fabric Loader | 0.16.14 (0.16.x line) |
| Fabric API | 0.92.13+1.20.1 |
| Java runtime | 17 |
| Compile toolchain | JDK 21 with `--release 17` (the first-party Tandem API jar is Java 21 bytecode) |
| Gradle | 9.4.0 (wrapper) |
| Fabric Loom | 1.16.3 |
| Mappings | `officialMojangMappings` |

Loom 1.16.3 and Gradle 9.4 are required because the 2025/2026 Fabric target
jars carry Loom metadata written by Loom 1.16.3. Adapter jars are still emitted
as Java 17 bytecode.

## Upstream products (Modrinth, queried 2026-12-09)

Query used for each candidate:

```
https://api.modrinth.com/v2/project/<slug>/version?loaders=["fabric"]&game_versions=["1.20.1"]
```

| Module | Target mod id | Product | Adapter |
| --- | --- | --- | --- |
| `ae2` | `ae2` | AE2 15.4.12 Fabric (`appliedenergistics2-fabric-15.4.12.jar`) | built + registered |
| `farmersdelight` | `farmersdelight` | Farmer's Delight Refabricated 1.20.1-2.0.8 | built + registered |
| `modernindustrialization` | `modern_industrialization` | Modern Industrialization 1.8.6 Fabric | built + registered |
| `powah` | `powah` | Powah 5.0.11 Fabric | built + registered |
| `storagedrawers` | `storagedrawers` | Storage Drawers 1.20.1-12.15.1 Fabric | built + registered |
| `adastra` | `ad_astra` | Ad Astra 1.15.21 Fabric | built + registered |

### UNSUPPORTED (no Fabric 1.20.1 product)

| Candidate | Evidence |
| --- | --- |
| Refined Storage | `https://api.modrinth.com/v2/project/refined-storage/version` — all 1.20.1 versions list only `forge` / `neoforge`; the `?loaders=["fabric"]&game_versions=["1.20.1"]` query returns an empty array. |
| Croptopia | `https://api.modrinth.com/v2/project/croptopia` returns **404** (project unavailable); Croptopia Refabricated (`https://api.modrinth.com/v2/project/croptopia-refabricated/version`) has **no 1.20.1** version (1.21.1+ only). |

No adapter is emitted for these two. Their absence is recorded here instead of
being replaced by a Forge/NeoForge jar.

## Module layout

```
modules/<mod>/fabric/1.20.1/
  build.gradle
  gradle.properties
  src/main/java/com/tandem/compat/<mod>/fabric/mc1_20_1/
    CompatMod.java          stage 1 entry point (no target classes)
    CompatGate.java         Tandem core + target version gates
    CompatBootstrap.java    stage 2 registration
    ServerGuard.java        server-thread / actor / reach / menu checks
    *ControlProvider.java   target-aware controls
  src/main/resources/fabric.mod.json
  libs/                     compile-only target jars (git-ignored)
```

`fabric.mod.json` declares `tandem` as a hard dependency and the target mod as
`recommends` with the exact version predicate used by the runtime gate. The
adapter stays inert when the target is absent or outside the declared range.

## Capability policy

Fabric has no standard energy or fluid capability. These adapters never
fabricate a Forge-style `IItemHandler`/`IFluidHandler` or a NeoForge
capability. Generic energy/fluid transfer controls are represented explicitly
and return:

```
CAPABILITY_MISSING
```

instead of silently pretending to move energy/fluid. Native, target-mod public
state (for example Powah side config, AE2 filters, Ad Astra side configuration)
is still exposed.

## Build

The Tandem API contract is at `libs/tandem-api-1.0.0.jar` and is compile-only.

```powershell
.\gradlew.bat -g E:\001MyWorkSpace\MC\gradle-home --no-daemon --max-workers=1 `
  :modules:<mod>:fabric:1.20.1:build
```

Target jars belong in each module's `libs/` directory (for example
`modules/ae2/fabric/1.20.1/libs/appliedenergistics2-fabric-15.4.12.jar`). The
directory is git-ignored; third-party jars are never committed.

## Acceptance

The six adapter jars were copied into `testpacks-1201/fabric/mods`, the Fabric
server booted, and each provider was checked with `tandem compat list` plus
`gui_snapshot`/`gui_act` over Tandem MCP. Results are in
[`docs/ACCEPTANCE.md`](docs/ACCEPTANCE.md).
