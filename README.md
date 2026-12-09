# tandem-compat-1201

## Acceptance summary (Forge 1.20.1, 2026-12-09)

Full state: **34 source modules** → **PASS 26 / READ_ONLY 8 / BLOCKED 0**,
plus 12 modules with no Forge 1.20.1 adapter (N/A).

- PASS: registered, `describe` returned controls, write accepted (`ok:true`).
- READ_ONLY: registered and `describe` OK, but the exercised block exposed only
  read-only indicators (or a write path needing in-world prerequisites).
- BLOCKED: none. `extendedae_plus` was unblocked by installing its mandatory
  `expatternprovider` dependency (ExtendedAE 1.20-1.4.22-forge, CurseForge) plus
  `glodium`; it boots and describes controls, and is READ_ONLY because the target
  inventory is not `IItemHandlerModifiable`.
- `create` passes only in an EnderIO/SophisticatedCore/Ad Astra-free pack; all
  three carry Create 0.6 integration. See `docs/ACCEPTANCE-1201-forge.md` for the
  full table, evidence files and the exact conflict tracebacks.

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

## Modules (fourth batch)

| Module | Target | Version line |
| --- | --- | --- |
| `tinkers` | Tinkers' Construct | 3.12.x |
| `megacells` | MEGA Cells | 2.4.x |
| `extendedae_plus` | ExtendedAE Plus | 1.6.x |
| `hostilenetworks` | Hostile Neural Networks | 5.3.x |
| `farmersdelight` | Farmer's Delight | 1.3.x |
| `productivebees` | Productive Bees | 12.6.x |
| `silentgear` | Silent Gear | 3.6.x |
| `ad_astra` | Ad Astra | 1.15.x |
| `pneumaticcraft` | PneumaticCraft: Repressurized | 6.0.x |
| `immersivepetroleum` | Immersive Petroleum | 4.3.x |
| `extreme_reactors` | Extreme Reactors | 2.0.x |

The rest are capability-driven: they attach to block entities in the target's registry
namespace and expose energy / fluid telemetry plus writable item slots through public
Forge capabilities. Ad Astra additionally toggles the public
`MachineBlockEntity#setLit` flag. See each module README for details.

**UNSUPPORTED (Modrinth evidence, no module):**

- `apothic_enchanting`, `apothic_spawners` — Modrinth publishes only NeoForge builds;
  zero 1.20.1 releases.
- `projecte`, `croptopia`, `flux_networks` — the main mod is not on Modrinth (HTTP 404);
  CurseForge-only, outside the requested check.
- `extendedae` — original slug is 404; the maintained fork is `extendedae_plus`.
  `extendedae_plus` also needs `expatternprovider` (ExtendedAE), which is
  CurseForge-only — file evidence in
  `modules/extendedae_plus/forge/1.20.1/libs/README.md`.

**Artifact exists but no block-entity control surface:**

- `appflux` — only mixins into AE2 block entities; registers no own block entity type.
- `ae2wtlib` — item-only (wireless terminals/upgrades); registers no block entities.
- `thermal_innovation` — items only; its WirelessChargerBlockEntity is never registered.
- `thermal_cultivation` — crops plus a plain PotionCakeBlockEntity, no machine API.
- `thermal_locomotion` — minecart entities only; no block entities.

**UNSUPPORTED:** `modernindustrialization` has no Forge 1.20.1 release (all
1.20.1 builds are Fabric-only). See
`modules/modernindustrialization/forge/1.20.1/README.md` for the API evidence.

**Pack conflict:** EnderIO 6.x and Create 0.5.1.j cannot share a 1.20.1 instance:
EnderIO's optional Create range expects 0.6 and its mixin references a Create-0.6
class. Sophisticated Core 1.5.44 (mixin on `MountedItemStorage`) and Ad Astra
1.15.21 (`CreateRegistries`) also ship Create-0.6 integrations and abort Create
0.5.1.j at load. The acceptance pack therefore omits Create while EnderIO is
installed; Create was verified in a separate pack with those three mods moved to
`_disabled/`.

See each module's `README.md` for its control surface and the explicit
`GUI_UNSUPPORTED` list.

## Fourth-batch acceptance (2026-12-09)

Booted `testpacks-1201/forge` (Forge 47.4.29) and ran `tandem compat list` plus
`gui_snapshot`/`gui_act` against one block per module. All ten verified providers
registered and answered `describe`:

- Writable control confirmed: `tconstruct` (seared table slot), `hostilenetworks`
  (sim chamber slot), `productivebees` (centrifuge slot), `silentgear` (metal press
  slot), `ad_astra` (`ad_astra.lit` toggle), `pneumaticcraft` (air compressor slot),
  `bigreactors` (solid access port slot).
- Read-only telemetry confirmed: `megacells` (energy cell status), `farmersdelight`
  (stove status), `immersivepetroleum` (gas generator energy/fluid view).
- `extendedae_plus` boot-verified on 2026-12-09 (compat6) with ExtendedAE
  1.20-1.4.22-forge + Glodium 1.20-1.5-forge: provider registered,
  `mirror_pattern_provider` described 19 controls (status + 9 fluid tanks +
  9 pattern slots). READ_ONLY — the target's item handler is not modifiable and
  every other target machine exposes no Forge capability.