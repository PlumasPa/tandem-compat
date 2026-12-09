# tandem-compat-1201

Tandem compatibility adapters for **Minecraft 1.20.1 / Forge**. Separate from the
1.21.1 NeoForge `tandem-compat` repository because the 1.20.1 mod APIs differ
substantially (SRG member names, ForgeGradle 6, Java 17).

## Layout

```
modules/<mod>/<loader>/<mcVersion>/
```

Only `forge` is supported today. NeoForge 1.20.1 can be added later as
`modules/<mod>/neoforge/1.20.1/` without touching the Forge modules.

## Adapter contract

Every module follows the same two-stage loading pattern:

1. `CompatMod` + `CompatGate` — stage 1. No target-mod imports. Checks Tandem
   core, its public API version, target presence and target version range.
2. `CompatBootstrap` → `<Mod>ControlProvider` — stage 2, loaded only after all
   gates pass. The only place that imports target classes.

Plus `ServerGuard` (server thread / live actor / same dimension / reach / menu
match) and `SimpleVersionRange` (Maven ranges with Minecraft-prefix stripping).

Target mod versions that carry a Minecraft prefix declare `versionRange = "*"`
in `mods.toml`; the real range lives in `CompatGate.SUPPORTED_RANGE`. This keeps
FML's whole-string comparison from rejecting an otherwise supported build.

## Building

```powershell
.\gradlew.bat -g E:\001MyWorkSpace\MC\gradle-home --no-daemon --max-workers=1 `
  :modules:thermal:forge:1.20.1:jar
```

Forge 1.20.1 runs on SRG member names, so `jar` is followed by `reobfJar`
automatically. Output: `modules/<mod>/forge/1.20.1/build/libs/tandem-compat-<mod>-forge-1.20.1-<version>.jar`.

Adapters are compiled with a JDK 21 toolchain but emit **Java 17 bytecode**
(`--release 17`), matching the 1.20.1 runtime. Use the 1.20.1 Tandem core build
that targets Java 17 for the runtime API.

Target jars are compile-only and live in each module's `libs/` (gitignored).
Jar-in-jar libraries bundled by a target mod (Thermal Core, Flywheel,
Registrate, MixinExtras) are extracted next to it before building.

## Modules (first batch)

| Module | Target | Version line |
| --- | --- | --- |
| `thermal` | Thermal Expansion (plus Thermal Foundation/Core) | 11.0.x |
| `botania` | Botania | 456 |
| `blood_magic` | Blood Magic | 3.3.8-50 |
| `create` | Create | 0.5.1j |
| `mekanism` | Mekanism | 10.4.16.x |

## Modules (second batch)

| Module | Target | Version line |
| --- | --- | --- |
| `ae2` | Applied Energistics 2 | 15.4.x |
| `refinedstorage` | Refined Storage | 1.12.x |
| `immersiveengineering` | Immersive Engineering | 10.2.x |
| `powah` | Powah | 5.0.x |
| `enderio` | Ender IO | 6.x |
| `sophisticatedstorage` | Sophisticated Storage | 1.5.x |
| `sophisticatedbackpacks` | Sophisticated Backpacks | 3.26.x |
| `mysticalagriculture` | Mystical Agriculture | 7.0.x |
| `storagedrawers` | Storage Drawers | 12.x |
| `mekanismgenerators` | Mekanism Generators | 10.4.x |

## Modules (third batch)

| Module | Target | Version line |
| --- | --- | --- |
| `apotheosis` | Apotheosis | 7.4.x |
| `ars_nouveau` | Ars Nouveau | 4.12.x |
| `occultism` | Occultism | 1.158.x |
| `industrialforegoing` | Industrial Foregoing | 3.5.x |
| `justdirethings` | Just Dire Things | 1.1.x |
| `rftoolsstorage` | RFTools Storage (plus RFTools Base) | 5.0.x |
| `xnet` | XNet | 6.1.x |
| `entangled` | Entangled | 1.3.x |

RFTools Storage and XNet publish jars whose FML version keeps a Minecraft prefix
(`1.20-5.0.6`, `1.20-6.1.10`). Their `mods.toml` declares `*` and the real range
lives in `CompatGate.SUPPORTED_RANGE` (`[5.0,6.0)`, `[6.0,7.0)`), matching the
existing prefix rule.

**UNSUPPORTED:** `modernindustrialization` has no Forge 1.20.1 release (all
1.20.1 builds are Fabric-only). See
`modules/modernindustrialization/forge/1.20.1/README.md` for the API evidence.

**Pack conflict:** EnderIO 6.x and Create 0.5.1.j cannot share a 1.20.1 instance:
EnderIO's optional Create range expects 0.6 and its mixin references a Create-0.6
class. The acceptance pack therefore omits Create while EnderIO is installed.

See each module's `README.md` for its control surface and the explicit
`GUI_UNSUPPORTED` list.
