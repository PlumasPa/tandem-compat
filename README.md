License: MIT

# tandem-compat

Standalone compatibility adapters for [Tandem](../tandem). Tandem core is an AI player mod; this
repository holds the per-mod, per-loader, per-Minecraft-version code that teaches Tandem how to
operate machines from other mods.

## Building one loader group

Every adapter lives at `modules/<mod>/<loader>/<target-mc-version>/`. Because NeoGradle,
ForgeGradle and Fabric Loom cannot coexist in one Gradle build, the repository builds one
`(loader, mc)` group at a time, selected with `-PcompatGroup=<key>`:

| Group key | Loader / MC | Plugin | Gradle |
| --- | --- | --- | --- |
| `neoforge-1211` (default) | NeoForge 1.21.1 | NeoGradle userdev | 8.12 (`./gradlew`) |
| `neoforge-1201` | NeoForge 1.20.1 | ForgeGradle 6 | 8.12 (`./gradlew`) |
| `forge-1201` | Forge 1.20.1 | ForgeGradle 6 | 8.12 (`./gradlew`) |
| `forge-1211` | Forge 1.21.1 | ForgeGradle 6 | 8.12 (`./gradlew`) |
| `fabric-1211` | Fabric 1.21.1 | Loom 1.10.5 | 8.12 (`./gradlew`) |
| `fabric-1201` | Fabric 1.20.1 | Loom 1.16.3 | **9.4** (`gradlew-fabric-1201.bat`) |

```shell
# NeoForge 1.21.1 (default)
./gradlew :modules:ae2:neoforge:1.21.1:build

# Forge 1.20.1
./gradlew :modules:ae2:forge:1.20.1:build -PcompatGroup=forge-1201

# Fabric 1.20.1 needs Gradle 9.4 for Loom 1.16.3
gradlew-fabric-1201.bat :modules:ae2:fabric:1.20.1:build
```

Per-group toolchain versions live in `gradle-loaders/<group>.properties`; the module scripts never
read a sibling group's versions.

**Status: machine, energy/reactor, tech, magic/agriculture, endgame, logistics and AE2-addon
adapters +
recipe providers implemented.** The NeoForge 1.21.1 adapters `mekanism`, `ae2`, `sophisticatedstorage`,
`sophisticatedbackpacks`, `refinedstorage`, `farmersdelight`, `silentgear`, `apotheosis`,
`apothic_enchanting`, `apothic_spawners`, `mysticalagriculture`, `croptopia`,
`mysticalagradditions`, `projecte`, `ars_nouveau`, `occultism`, `draconicevolution`,
`industrialforegoing`, `productivebees`, `hostilenetworks`, `powah`, `oritech`,
`eidolon_repraised`, `malum`, `goety` and `naturesaura` are
build-verified against the ATM10 5.4 versions recorded in `docs/VERSION-MATRIX.md`. The AE2 addon
set `appflux`, `extendedae`, `ae2wtlib`, `megacells`, `expandedae`, `advanced_ae`, `merequester`,
`arseng`, `immeng`, `ae2importexportcard`, `ae2ct`, `aeinfinitybooster`, `appmek`,
`enderdrives`, `ae2netanalyser`, `ae2jeiintegration` and `soulplied_energistics` is documented in
`docs/AE2-ADDONS.md`. The `ae2additions` adapter controls the AE Additions ME Wireless Transceiver
and reports crafting-storage status; `ae2things` is a metadata-only `GUI_UNSUPPORTED` adapter
because AE2 Things 1.4.2-beta adds only storage items. Thermal and Thermal Extra have no 1.21.1
NeoForge artifact upstream, so they stay `UNSUPPORTED` (see `docs/UNSUPPORTED.md`). The Create family is covered by `create` plus the actual ATM10 Create addons
`createaddition`, `create_aquatic_ambitions`, `create_hypertube`, `create_dragons_plus` and
`create_enchantment_industry`. This batch also introduces explicit **NO_GUI** adapters:
`croptopia` and the misc status-only views expose only a read-only status/registry view because
those mods have no block entity or container menu.
The energy/reactor batch adds `mekanismgenerators`, `bigreactors`, `fluxnetworks` and
`generatorgalore`, documented in `docs/ENERGY-ADAPTERS.md`. The tech batch adds
`immersiveengineering`, `mekmm`, `pneumaticcraft` plus the `gtceu`, `modernindustrialization` and
`enderio` adapters; the `modern_industrialization` duplicate is replaced by
`modernindustrialization` and is not shipped. The logistics batch adds `functionalstorage`,
`pipez`, `laserio` and the `entangled` winner, documented in `docs/LOGISTICS-BATCH.md`;
`storagedrawers` is absent from ATM10 5.4 and Create's logistics API is internal, so both stay
`UNSUPPORTED`.
`modules/recipe-jei`, `modules/recipe-emi` and `modules/recipe-mekanism` implement the Tandem
`RecipeProvider` SPI with public APIs only. They have not been run in-game yet; see
`docs/VERSION-MATRIX.md`, `docs/ENERGY-ADAPTERS.md`, `docs/MAGIC-AGRICULTURE.md` and
`docs/UNSUPPORTED.md`.

### Create-family coverage note

Create addons are selected from **upstream artifacts**, not from any pack's `mods/` folder. Every
addon below publishes a NeoForge 1.21.1 release, so every one has a real module:

| Addon | Upstream release | Module |
| --- | --- | --- |
| Create: New Age | `1.2.0+mc1.21.1` | `modules/create_new_age` |
| Create: Connected | `1.3.4-mc1.21.1` | `modules/create_connected` |
| Create: Diesel Generators | `1.21.1-1.3.16` | `modules/create_diesel_generators` |
| Create: Mechanical Extruder | `1.21.1-2.2.2-6.0.10` | `modules/create_mechanical_extruder` |
| Create: Central Kitchen | `2.6.2b` | `modules/create_central_kitchen` |
| Create Jetpack | `5.2.1` | `modules/create_jetpack` |
| Create Ore Excavation | `1.21.1-1.6.8` | `modules/create_ore_excavation` |
| Create: Misc and Things (`create_things_and_misc`) | `4.1.1` | `modules/create_misc_and_things` |
| Create Slice & Dice | `4.3.4` | `modules/slice_and_dice` |

`create-steam-n-rails` is the single `UNSUPPORTED` entry: its Modrinth project lists only
1.18.2/1.19.2/1.20.1 and publishes no 1.21.1 NeoForge artifact (checked 2026-12-08,
<https://modrinth.com/mod/create-steam-n-rails>). `rechiseledcreate` and the
Sophisticated storage/backpack bridges remain out of scope: the former is cosmetic and the latter
two are already covered by the `sophisticatedstorage` / `sophisticatedbackpacks` adapters.

Central Kitchen and Jetpack are built because they do publish 1.21.1 NeoForge jars, but neither
declares a block entity of its own (Central Kitchen is mixin-only; Jetpack is worn equipment), so
their providers stay inert and carry an explicit `GUI_UNSUPPORTED` note in the module README.

### Magic batch upstream note

The magic batch (`eidolon_repraised`, `malum`, `goety`, `naturesaura`) is based on the upstream
Modrinth artifacts for NeoForge 1.21.1, not on a modpack's contents. Botania and Blood Magic were
re-checked directly against their upstream publishes on 2026-12-08: neither has a NeoForge 1.21.1
jar (Botania's latest release is `1.20.1-456`; Blood Magic declares only `forge` and publishes no
release), so they remain `UNSUPPORTED` at the artifact level. Exact API URLs are recorded in
`docs/UNSUPPORTED.md`. A porting branch is not treated as a released artifact.

## Repository boundary

- This is an **independent repository**. It does not modify `AIPlayer` or Tandem core sources.
- **Tandem core does not bundle any third-party adapter.** Optional integrations live here and in
  the installed compat jar, never in the core jar.
- At runtime the Tandem core mod is **required** by every adapter. The adapted mod is **optional**:
  the adapter loads and stays inert when the target mod is absent.
- Third-party mod jars are **compile-only**. This repository never downloads, redistributes, or
  shades them; place the matching jar in the module's `libs/` directory to build.

## Layout

```
tandem-compat/
  modules/
    _template/                     # copyable NeoForge 1.21.1 sample (always built by CI)
    mekanism/neoforge/1.21.1/      # Mekanism side modes / eject / strict input
    ae2/neoforge/1.21.1/           # AE2 bus filters / part settings
    appflux/neoforge/1.21.1/       # AppliedFlux accessor fast mode / FE buffer
    extendedae/neoforge/1.21.1/    # ExtendedAE interfaces / threshold / machines
    ae2wtlib/neoforge/1.21.1/      # wireless terminal link / terminal settings
    megacells/neoforge/1.21.1/     # MEGA cell dock / interface / pattern provider
    expandedae/neoforge/1.21.1/    # Expanded AE pattern provider / drive
    advanced_ae/neoforge/1.21.1/   # Advanced AE buses / pattern provider / reaction chamber
    merequester/neoforge/1.21.1/   # ME Requester request slots / status
    arseng/neoforge/1.21.1/        # Ars Energistique converter / source jar status
    immeng/neoforge/1.21.1/        # Immersive Energistics connector (GUI_UNSUPPORTED)
    ae2importexportcard/neoforge/1.21.1/ # GUI_UNSUPPORTED (mixin-only)
    ae2ct/neoforge/1.21.1/         # GUI_UNSUPPORTED (client crafting tree)
    aeinfinitybooster/neoforge/1.21.1/   # GUI_UNSUPPORTED (mixin-only)
    appmek/neoforge/1.21.1/        # GUI_UNSUPPORTED (chemical cells)
    enderdrives/neoforge/1.21.1/   # GUI_UNSUPPORTED (mixin-only)
    ae2netanalyser/neoforge/1.21.1/ # GUI_UNSUPPORTED (client tool)
    ae2jeiintegration/neoforge/1.21.1/ # GUI_UNSUPPORTED (client JEI bridge)
    soulplied_energistics/neoforge/1.21.1/ # GUI_UNSUPPORTED (storage strategies)
    ae2additions/neoforge/1.21.1/         # wireless transceiver channels / crafting status
    ae2things/neoforge/1.21.1/            # GUI_UNSUPPORTED (storage items only)
    sophisticatedstorage/neoforge/1.21.1/  # locks / upgrades / hopper IO
    sophisticatedbackpacks/neoforge/1.21.1/ # backpack upgrades / filters / battery
    refinedstorage/neoforge/1.21.1/        # RS2 grid / storage config / filters
    create/neoforge/1.21.1/                # Create 6.0 filters / speeds / sequencer / logistics
    createaddition/neoforge/1.21.1/        # electric motor RPM / filters / digital adapter
    create_aquatic_ambitions/neoforge/1.21.1/ # conduit entity selector / filters
    create_hypertube/neoforge/1.21.1/      # tube connection telemetry / clear links
    create_dragons_plus/neoforge/1.21.1/   # fluid hatch filters / blaze heat
    create_enchantment_industry/neoforge/1.21.1/ # printer/hatch filters / blaze XP
    farmersdelight/neoforge/1.21.1/        # cooking pot / cutting board
    silentgear/neoforge/1.21.1/            # alloy maker / charger / grader / press / salvager
    apotheosis/neoforge/1.21.1/            # augmenting / reforging / salvaging / gem cutting
    apothic_enchanting/neoforge/1.21.1/    # enchanting stats / library / shelf
    apothic_spawners/neoforge/1.21.1/      # spawner stats (menu-less)
    mysticalagriculture/neoforge/1.21.1/   # reprocessor / furnaces / altars / harvester
    croptopia/neoforge/1.21.1/             # NO_GUI status only
    mysticalagradditions/neoforge/1.21.1/  # infused farmland / crops
    projecte/neoforge/1.21.1/              # transmutation / condenser / EMC blocks
    ars_nouveau/neoforge/1.21.1/           # source / rituals / imbuement / apparatus / crops
    occultism/neoforge/1.21.1/             # ritual bowl / storage / mineshaft / crops
    eidolon_repraised/neoforge/1.21.1/     # crucible / brazier / censer / effigy / focus
    malum/neoforge/1.21.1/                 # spirit altar / crucible / catalyzer / jar / diode
    goety/neoforge/1.21.1/                 # dark altar / necro brazier / pedestal / soul blocks
    naturesaura/neoforge/1.21.1/           # nature altar / offering table / wood stand / generators
    draconicevolution/neoforge/1.21.1/     # generators / grinder / fusion / reactor / gates / energy core / pylon / transfuser
    industrialforegoing/neoforge/1.21.1/   # energy / redstone / progress / augments / filters
    productivebees/neoforge/1.21.1/        # centrifuge / incubator / bottler / beehive
    hostilenetworks/neoforge/1.21.1/       # simulation chamber / loot fabricator
    powah/neoforge/1.21.1/                 # energy cells / generators / reactor / ender channels / sides
    oritech/neoforge/1.21.1/               # machines / energy / progress / input mode
    mekanismgenerators/neoforge/1.21.1/    # fission / fusion / turbine / generators
    bigreactors/neoforge/1.21.1/           # Extreme Reactors reactor / turbine / energizer
    fluxnetworks/neoforge/1.21.1/          # Flux device limits / network settings
    generatorgalore/neoforge/1.21.1/       # read-only generator status
    gtceu/neoforge/1.21.1/                 # GTCEu machines / recipe logic / covers
    modernindustrialization/neoforge/1.21.1/ # MI output side / extract / energy / progress
    enderio/neoforge/1.21.1/               # EnderIO side IO / redstone / capacitor / state
    immersiveengineering/neoforge/1.21.1/  # IE multiblock / redstone / capability ports
    mekmm/neoforge/1.21.1/                 # MoreMachine factories / tanks / progress
    pneumaticcraft/neoforge/1.21.1/        # PNC side config / redstone / air / energy
    functionalstorage/neoforge/1.21.1/     # drawer/controller lock, options, upgrades, status
    pipez/neoforge/1.21.1/                 # per-side extract/filter/distribution/redstone
    laserio/neoforge/1.21.1/               # laser node card transfer/priority/side settings
    entangled/neoforge/1.21.1/             # block binding state / bind / unbind
    recipe-jei/neoforge/1.21.1/    # JEI RecipeProvider (client-only)
    recipe-emi/neoforge/1.21.1/    # EMI RecipeProvider (client-only)
    recipe-mekanism/neoforge/1.21.1/ # Mekanism RecipeProvider (server-side)
    <mod>/<loader>/<mc-version>/    # one real adapter per combination
  dist/
    ATM10-5.4/                     # distribution slots for modpacks
    ATM9-1.20.1/
  docs/
    ADDING-A-COMPAT.md
    ENERGY-ADAPTERS.md             # energy/reactor batch controls and GUI_UNSUPPORTED list
    LOGISTICS-BATCH.md             # logistics/storage batch coverage and UNSUPPORTED list
    MAGIC-AGRICULTURE.md           # magic/agriculture coverage and unsupported list
    VERSION-MATRIX.md              # adapter status, target ranges and notes
    UNSUPPORTED.md                 # intentionally unexposed surfaces and absent targets
    RELEASE.md
  libs/
    tandem-api-<version>.jar       # first-party compile-only API contract
  .github/workflows/build.yml
```

## Naming and versions

| Item | Rule |
| --- | --- |
| Module path | `modules/<mod>/<loader>/<target-mc-version>/` |
| Mod id | `tandem_compat_<mod>` (recipe modules: `tandem_compat_recipe_<provider>`) |
| Jar | `tandem-compat-<mod>-<loader>-<mcVersion>-<adapterVersion>.jar` |
| Provider id | `tandem-compat:<mod>` (recipe: `tandem-compat:recipe-<provider>`) |
| Adapter version | independent SemVer per module, starting at `0.1.0` |
| API version | explicit `apiVersion()` in every provider; must match `tandem_api_version` |
| Loader | the loader directory (`neoforge`, `forge`, `fabric`) |
| Target MC | the third path segment, for example `1.21.1` |

Each module is self-contained: its own `gradle.properties`, `build.gradle` and
`META-INF/neoforge.mods.toml`. Real modules are discovered automatically by `settings.gradle`.

## Adding an adapter

See [docs/ADDING-A-COMPAT.md](docs/ADDING-A-COMPAT.md). Short version:

```bash
cp -r modules/_template modules/<mod>/<loader>/<mc>
# edit identity, ranges and package; put the target jar in the module's libs/
./gradlew :modules:<mod>:<loader>:<mc>:build
```

`_template` demonstrates the required **two-stage loading** pattern: the entry point never imports
the target mod, runs API/loader/target/version gates, and only then calls a bootstrap class that may
import target classes. Bootstrap failures are caught and logged as "adapter disabled".

## Dependencies

- `tandem` core: **required**, range declared in `neoforge.mods.toml`.
- `tandem-api`: **compile-only** (`libs/tandem-api-*.jar`), provided at runtime by core.
- Target mod: **optional**, range declared in `neoforge.mods.toml`, compile-only jar in `libs/`.
- Loader/NeoForge/Minecraft: required, matching the module's target versions.

## Build

Requirements: JDK 21 and the Gradle wrapper (Gradle 8.12 is pinned).

```bash
./gradlew build
```

The Tandem API jar must exist at `libs/tandem-api-<version>.jar`. It is first-party and tracked; see
[libs/README.md](libs/README.md) for how to refresh it from the sibling `tandem` repository.

CI (`.github/workflows/build.yml`) builds the template and every discovered module that has its
compile-only target jar in `libs/` on Ubuntu and Windows. Modules without a target jar are skipped
because their sources cannot resolve the target API. It contains no secrets and does not publish.

## Distribution priority

When shipping an adapter for a modpack, use this order:

1. **Modpack** — the pack ships the matching `tandem-compat-*.jar` in its `mods/` directory
   (preferred: versions are pinned and tested together).
2. **Compat pack zip** — a versioned zip containing only the compat jar(s) plus checksums and a
   short README, for players adding Tandem to a pack.
3. **Single jar** — last resort, manual install; the user must pick the exact loader × Minecraft ×
   adapter version.

Rules:

- Never redistribute the target mod or the Tandem core jar inside a compat pack.
- Never download third-party jars automatically from the compat mod.
- Keep `dist/<pack>/` metadata (jar names, SHA-256, tested pack version) next to the released files;
  built jars themselves are not committed to git.

## License

`LICENSE` is a **placeholder**. The final license is not confirmed (MIT is under consideration).
Do not publish source or binaries until the owner replaces it.

## Related

- Tandem core: `../tandem` (not modified by this repository)
- AE2 addon coverage: [docs/AE2-ADDONS.md](docs/AE2-ADDONS.md)
- Version matrix: [docs/VERSION-MATRIX.md](docs/VERSION-MATRIX.md)
- Release process: [docs/RELEASE.md](docs/RELEASE.md)
