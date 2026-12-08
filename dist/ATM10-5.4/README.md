# ATM10 5.4 distribution slot

Metadata only. Do not commit built jars here.

## Pack target

| Field | Value |
| --- | --- |
| Pack | All the Mods 10, version 5.4 |
| Minecraft | 1.21.1 |
| Loader | NeoForge |
| NeoForge | 21.1.215 (per `Atm10.json`) |
| Tandem core | 0.1.x (`tandem_version_range=[0.1.0,1.0.0)`) |

## Expected adapter jars

Only jars built for **NeoForge 1.21.1**, for example:

```
tandem-compat-<mod>-neoforge-1.21.1-<adapterVersion>.jar
```

Do not put Fabric/Forge or other Minecraft-version jars in this pack.

The P4 batch adds:

```
tandem-compat-sophisticatedstorage-neoforge-1.21.1-0.1.0.jar
tandem-compat-sophisticatedbackpacks-neoforge-1.21.1-0.1.0.jar
tandem-compat-refinedstorage-neoforge-1.21.1-0.1.0.jar
```

The misc/agriculture batch adds:

```
tandem-compat-farmersdelight-neoforge-1.21.1-0.1.0.jar
tandem-compat-croptopia-neoforge-1.21.1-0.1.0.jar
tandem-compat-mysticalagradditions-neoforge-1.21.1-0.1.0.jar
tandem-compat-mysticalagriculture-neoforge-1.21.1-0.1.0.jar
tandem-compat-silentgear-neoforge-1.21.1-0.1.0.jar
tandem-compat-apotheosis-neoforge-1.21.1-0.1.0.jar
tandem-compat-apothic_enchanting-neoforge-1.21.1-0.1.0.jar
tandem-compat-apothic_spawners-neoforge-1.21.1-0.1.0.jar
tandem-compat-projecte-neoforge-1.21.1-0.1.0.jar
```

The industry/logistics batch adds:

```
tandem-compat-industrialforegoing-neoforge-1.21.1-0.1.0.jar
tandem-compat-actuallyadditions-neoforge-1.21.1-0.1.0.jar
tandem-compat-justdirethings-neoforge-1.21.1-0.1.0.jar
tandem-compat-rftoolsstorage-neoforge-1.21.1-0.1.0.jar
tandem-compat-entangled-neoforge-1.21.1-0.1.0.jar
tandem-compat-xnet-neoforge-1.21.1-0.1.0.jar
```

The magic batch adds:

```
tandem-compat-ars_nouveau-neoforge-1.21.1-0.1.0.jar
tandem-compat-occultism-neoforge-1.21.1-0.1.0.jar
```

`mysticalagriculture`, `mysticalagradditions` and `farmersdelight` are listed once above; the
magic branch's copies of those modules were superseded by the winners recorded in the merge log.

The AE2 addon batch adds:

```
tandem-compat-appflux-neoforge-1.21.1-0.1.0.jar
tandem-compat-extendedae-neoforge-1.21.1-0.1.0.jar
tandem-compat-ae2wtlib-neoforge-1.21.1-0.1.0.jar
tandem-compat-megacells-neoforge-1.21.1-0.1.0.jar
tandem-compat-expandedae-neoforge-1.21.1-0.1.0.jar
tandem-compat-advanced_ae-neoforge-1.21.1-0.1.0.jar
tandem-compat-merequester-neoforge-1.21.1-0.1.0.jar
tandem-compat-arseng-neoforge-1.21.1-0.1.0.jar
tandem-compat-immeng-neoforge-1.21.1-0.1.0.jar
tandem-compat-ae2importexportcard-neoforge-1.21.1-0.1.0.jar
tandem-compat-ae2ct-neoforge-1.21.1-0.1.0.jar
tandem-compat-aeinfinitybooster-neoforge-1.21.1-0.1.0.jar
tandem-compat-appmek-neoforge-1.21.1-0.1.0.jar
tandem-compat-enderdrives-neoforge-1.21.1-0.1.0.jar
tandem-compat-ae2netanalyser-neoforge-1.21.1-0.1.0.jar
tandem-compat-ae2jeiintegration-neoforge-1.21.1-0.1.0.jar
tandem-compat-soulplied_energistics-neoforge-1.21.1-0.1.0.jar
```

See `docs/AE2-ADDONS.md` for which of these are full controls versus explicit `GUI_UNSUPPORTED`
metadata adapters.

The energy batch adds:

```
tandem-compat-powah-neoforge-1.21.1-0.1.0.jar
tandem-compat-mekanismgenerators-neoforge-1.21.1-0.1.0.jar
tandem-compat-bigreactors-neoforge-1.21.1-0.1.0.jar
tandem-compat-draconicevolution-neoforge-1.21.1-0.1.0.jar
tandem-compat-fluxnetworks-neoforge-1.21.1-0.1.0.jar
tandem-compat-generatorgalore-neoforge-1.21.1-0.1.0.jar
```

The P5 tech batch adds:

```
tandem-compat-immersiveengineering-neoforge-1.21.1-0.1.0.jar
tandem-compat-modernindustrialization-neoforge-1.21.1-0.1.0.jar
tandem-compat-enderio-neoforge-1.21.1-0.1.0.jar
tandem-compat-mekmm-neoforge-1.21.1-0.1.0.jar
tandem-compat-pneumaticcraft-neoforge-1.21.1-0.1.0.jar
```

`modern_industrialization` from the tech branch is replaced by `modernindustrialization` (the
feat/all-gt adapter), so only one Modern Industrialization jar is shipped.

Thermal / Thermal Extra are not present in the ATM10 5.4 `mods/` directory, so no thermal adapter is
part of this batch.

The logistics/storage batch adds:

```
tandem-compat-functionalstorage-neoforge-1.21.1-0.1.0.jar
tandem-compat-pipez-neoforge-1.21.1-0.1.0.jar
tandem-compat-laserio-neoforge-1.21.1-0.1.0.jar
```

`entangled`, `appflux`, `ae2wtlib`, `megacells` and `extendedae` are listed once above; the
all-logistics copies of the AE2 addons were superseded by the all-ae2addons winners, while
`entangled` keeps the all-logistics version recorded in the merge log.

## Current build (2026-12-08, build-verified modules; not committed)

| Jar | Target build | Status |
| --- | --- | --- |
| `tandem-compat-mekanism-neoforge-1.21.1-0.1.0.jar` | Mekanism 10.7.17.83 | build-verified only |
| `tandem-compat-ae2-neoforge-1.21.1-0.1.0.jar` | AE2 19.2.17 | build-verified only |
| `tandem-compat-sophisticatedstorage-neoforge-1.21.1-0.1.0.jar` | Sophisticated Storage 1.21.1-1.5.16.1369 | build-verified only |
| `tandem-compat-sophisticatedbackpacks-neoforge-1.21.1-0.1.0.jar` | Sophisticated Backpacks 1.21.1-3.25.14.1410 | build-verified only |
| `tandem-compat-refinedstorage-neoforge-1.21.1-0.1.0.jar` | Refined Storage 2.0.0 (v2) | build-verified only |
| `tandem-compat-immersiveengineering-neoforge-1.21.1-0.1.0.jar` | Immersive Engineering 12.4.2-194 | build-verified only |
| `tandem-compat-modernindustrialization-neoforge-1.21.1-0.1.0.jar` | Modern Industrialization 2.5.14 | build-verified only |
| `tandem-compat-enderio-neoforge-1.21.1-0.1.0.jar` | EnderIO 8.0.7-alpha (needs EnderCore) | build-verified only |
| `tandem-compat-mekmm-neoforge-1.21.1-0.1.0.jar` | Mekanism MoreMachine 1.2.0 + Mekanism 10.7.17.83 | build-verified only |
| `tandem-compat-pneumaticcraft-neoforge-1.21.1-0.1.0.jar` | PneumaticCraft 8.2.13 | build-verified only |
| `tandem-compat-functionalstorage-neoforge-1.21.1-0.1.0.jar` | Functional Storage 1.21.1-1.5.5 | build-verified only |
| `tandem-compat-pipez-neoforge-1.21.1-0.1.0.jar` | Pipez 1.21.1-1.2.19 | build-verified only |
| `tandem-compat-laserio-neoforge-1.21.1-0.1.0.jar` | LaserIO 1.9.11 | build-verified only |
| `tandem-compat-appflux-neoforge-1.21.1-0.1.0.jar` | AppliedFlux 2.1.3 | build-verified only |
| `tandem-compat-ae2wtlib-neoforge-1.21.1-0.1.0.jar` | AE2WTLib 19.3.0 | build-verified only |
| `tandem-compat-megacells-neoforge-1.21.1-0.1.0.jar` | MEGA Cells 4.10.1 | build-verified only |
| `tandem-compat-extendedae-neoforge-1.21.1-0.1.0.jar` | ExtendedAE 2.2.25 | build-verified only |
| `tandem-compat-recipe-jei-neoforge-1.21.1-0.1.0.jar` | JEI 19.25.1.332 (client) | build-verified only |
| `tandem-compat-recipe-emi-neoforge-1.21.1-0.1.0.jar` | EMI 1.1.22 (client) | build-verified only |
| `tandem-compat-recipe-mekanism-neoforge-1.21.1-0.1.0.jar` | Mekanism 10.7.17.83 (server) | build-verified only |
| `tandem-compat-farmersdelight-neoforge-1.21.1-0.1.0.jar` | Farmer's Delight 1.21.1-1.2.9 | build-verified only |
| `tandem-compat-croptopia-neoforge-1.21.1-0.1.0.jar` | Croptopia 4.x (NO_GUI, no class dependency) | build-verified only |
| `tandem-compat-mysticalagradditions-neoforge-1.21.1-0.1.0.jar` | Mystical Agradditions 1.21.1-8.0.10 (NO_GUI) | build-verified only |
| `tandem-compat-mysticalagriculture-neoforge-1.21.1-0.1.0.jar` | Mystical Agriculture 1.21.1-8.0.20 + Cucumber 8.0.15 | build-verified only |
| `tandem-compat-silentgear-neoforge-1.21.1-0.1.0.jar` | Silent Gear 1.21.1-4.0.30 + Silent Lib 10.5.1 | build-verified only |
| `tandem-compat-apotheosis-neoforge-1.21.1-0.1.0.jar` | Apotheosis 1.21.1-8.4.1 + Placebo 9.9.1 + Apothic Attributes 2.9.0 | build-verified only |
| `tandem-compat-apothic_enchanting-neoforge-1.21.1-0.1.0.jar` | Apothic Enchanting 1.21.1-1.5.0 | build-verified only |
| `tandem-compat-apothic_spawners-neoforge-1.21.1-0.1.0.jar` | Apothic Spawners 1.21.1-1.3.2 | build-verified only |
| `tandem-compat-projecte-neoforge-1.21.1-0.1.0.jar` | ProjectE 1.21.1-PE1.1.0 | build-verified only |
| `tandem-compat-industrialforegoing-neoforge-1.21.1-0.1.0.jar` | Industrial Foregoing 1.21-3.6.36 | build-verified only |
| `tandem-compat-actuallyadditions-neoforge-1.21.1-0.1.0.jar` | Actually Additions 1.3.22 | build-verified only |
| `tandem-compat-justdirethings-neoforge-1.21.1-0.1.0.jar` | Just Dire Things 1.5.5 | build-verified only |
| `tandem-compat-rftoolsstorage-neoforge-1.21.1-0.1.0.jar` | RFTools Storage 6.0.4 | build-verified only |
| `tandem-compat-entangled-neoforge-1.21.1-0.1.0.jar` | Entangled 1.3.20a | build-verified only |
| `tandem-compat-xnet-neoforge-1.21.1-0.1.0.jar` | XNet 7.0.6 | build-verified only |
| `tandem-compat-ars_nouveau-neoforge-1.21.1-0.1.0.jar` | Ars Nouveau 5.10.6 | build-verified only |
| `tandem-compat-occultism-neoforge-1.21.1-0.1.0.jar` | Occultism 1.197.0 | build-verified only |
| `tandem-compat-powah-neoforge-1.21.1-0.1.0.jar` | Powah 6.2.7 | build-verified only |
| `tandem-compat-mekanismgenerators-neoforge-1.21.1-0.1.0.jar` | Mekanism Generators 10.7.17.83 | build-verified only |
| `tandem-compat-bigreactors-neoforge-1.21.1-0.1.0.jar` | Extreme Reactors 2 1.21.1-2.4.26 | build-verified only |
| `tandem-compat-draconicevolution-neoforge-1.21.1-0.1.0.jar` | Draconic Evolution 3.1.4.630 | build-verified only |
| `tandem-compat-fluxnetworks-neoforge-1.21.1-0.1.0.jar` | Flux Networks 8.0.0 | build-verified only |
| `tandem-compat-generatorgalore-neoforge-1.21.1-0.1.0.jar` | Generator Galore 1.21.1-1.6.3 | build-verified only |

Not shipped: `storagedrawers` (absent from ATM10 5.4, `UNSUPPORTED`) and Create logistics
(`create` present, no public logistics API, `GUI_UNSUPPORTED`). See `docs/VERSION-MATRIX.md`.

Built jars are copied here for local inspection; `.gitignore` keeps them out of git. `SHA256SUMS`
is regenerated whenever the jars are refreshed. Rebuild from source and re-check
`docs/VERSION-MATRIX.md` before shipping.

## Endgame / equipment / machine batch (2026-12-08)

Adds ten NeoForge 1.21.1 adapters:

```
tandem-compat-draconicevolution-neoforge-1.21.1-0.1.0.jar
tandem-compat-apotheosis-neoforge-1.21.1-0.1.0.jar
tandem-compat-apothic_enchanting-neoforge-1.21.1-0.1.0.jar
tandem-compat-silentgear-neoforge-1.21.1-0.1.0.jar
tandem-compat-industrialforegoing-neoforge-1.21.1-0.1.0.jar
tandem-compat-productivebees-neoforge-1.21.1-0.1.0.jar
tandem-compat-hostilenetworks-neoforge-1.21.1-0.1.0.jar
tandem-compat-powah-neoforge-1.21.1-0.1.0.jar
tandem-compat-oritech-neoforge-1.21.1-0.1.0.jar
tandem-compat-mysticalagriculture-neoforge-1.21.1-0.1.0.jar
```

| Adapter | Target build | Status |
| --- | --- | --- |
| Draconic Evolution | 3.1.4.630 + BrandonsCore 3.2.1.309 | build-verified only |
| Apotheosis | 8.4.1 + Placebo 9.9.1 | build-verified only |
| Apothic Enchanting | 1.5.0 + Placebo 9.9.1 | build-verified only |
| Silent Gear | 4.0.30 + Silent Lib 10.5.1 | build-verified only |
| Industrial Foregoing | 3.6.36 + Titanium 4.0.40 | build-verified only |
| Productive Bees | 13.11.1 + ProductiveLib 1.21.0-0.1.28 | build-verified only |
| Hostile Neural Networks | 6.3.0 + Placebo 9.9.1 | build-verified only |
| Powah | 6.2.7 | build-verified only |
| Oritech | 0.19.6 | build-verified only |
| Mystical Agriculture | 8.0.20 + Cucumber 8.0.15 | build-verified only |

`avaritia`, `projecte` and Tinkers' Construct are **not installed** in ATM10 5.4 and therefore have
no adapter. Surfaces that only exist behind a client screen, client packet or item NBT are recorded
in `docs/UNSUPPORTED.md` as `GUI_UNSUPPORTED`.

## P4 adapter limits

| Adapter | Implemented | Requires menu | Deliberately not exposed |
| --- | --- | --- | --- |
| Sophisticated Storage | lock, controller counts, upgrade toggles, contents filters, hopper per-side pull/push + input/output filters | no | storage/controller priority (no public API in 1.5.16) |
| Sophisticated Backpacks | upgrade/pickup toggles, contents filters, battery charge indicator (placed block + item menu) | only for item backpack filters | invented FE charging; charge is done by the battery upgrade tick |
| Refined Storage v2 | grid status/resources/crafting + sorting/view settings, storage priorities/access/filter modes/void excess, storage/external/importer/exporter/interface filters | yes for grid display settings and all filters | autocrafter priority (package-private) |
| Farmer's Delight | cooking pot slots/progress/current recipe, cutting board put/take/cut through public BE methods | no | serving/cooking shortcuts (automatic or normal slot action) |
| Silent Gear | machine slots, gear type/durability/materials/grade/traits, machine-specific indicators | no | progress fields that are package-private in 4.0.30 |
| Apotheosis | augment/reforge/salvage/gem-cutting inventories, costs, menu-button actions | yes for table actions | reforging result (normal slot action) |
| Apothic Enchanting | table stats and offers, library points, shelf books | yes for applying an offer | library/shelf mutation |
| Apothic Spawners | every registered `SpawnerStat` read/write, modified flag | no (menu-less BE) | direct NBT or spawner entity injection |
| Mystical Agriculture | machine fuel/progress/energy, inventories/upgrades, altar activation | no | slot transfer shortcuts |
| Croptopia / Mystical Agradditions | NO_GUI status + registry counts only | no | fake slots/buttons; recipes stay in core `RecipeManager` |
| ProjectE | transmutation EMC/knowledge/filter/page, condenser/collector/relay/furnace/chest state | yes for transmutation filter/page; no for block EMC views | item/EMC-consuming shortcuts |
| Powah | energy status, per-side `none/input/output/both`, redstone policy, generator status, reactor auto-throttle/status, ender channel | no | reactor start/stop (auto while fueled); cable face routing |
| Mekanism Generators | fusion burning/injection/logic, fission active/rate-limit/logic, turbine dump mode, simple generator status | no | fission control-rod insertion, turbine vent/intake setters, reactor port mode cycle (`GUI_UNSUPPORTED`) |
| Extreme Reactors | reactor on/off/SCRAM/global+per-rod control rods/waste mode/eject, turbine on/off/intake/vent/inductor/SCRAM, energizer on/off, power-port IO, status | no | inventing forms of control with no public API |
| Draconic Evolution | energy core active, reactor charge/activate/shutdown/failsafe, component RS mode, pylon IO/direction, transfuser balanced + per-side IO, generator mode, crystal IO, status | no | core tier/colour branding, reactor fuel injection, crystal link creation (`GUI_UNSUPPORTED`) |
| Flux Networks | device priority/limit/surge/chunk-loading, network name/security (permission-gated), status | no | wireless membership, per-side connector routing (`GUI_UNSUPPORTED`) |
| Generator Galore | read-only energy/fuel/burn status | no | generator toggle, fuel insertion, charge slot (`GUI_UNSUPPORTED`) |

All adapters are server-side only: no NBT writes, no client `Screen` clicks, no target mod or
Tandem API classes bundled into the adapter jar. Every mutation runs through the shared
`ServerGuard` and is audited (`tandem-compat/audit`).

## Industry/logistics adapter limits

| Adapter | Implemented | Deliberately not exposed |
| --- | --- | --- |
| Industrial Foregoing | per-side modes for every sided inventory/tank, redstone action, filter list mode + ghost items, augment/energy status | machine progress/recipe internals and augment insertion (no public setters) |
| Actually Additions | redstone pulse mode, stop-dropping, crusher auto-split, energy/inventory/side read-out | per-side IO modes and filter editing (1.3.x exposes no public setter) |
| Just Dire Things | redstone mode, tick speed, area radius/offset/render, filter allowlist/compare-NBT/slots, breaker sneak mode | per-side item/fluid IO modes (not modelled by the mod) |
| RFTools Storage | scanner radius/wide view/export/sort/energy + per-inventory routing; modular lock/group/name filter/sort/view/size; shared redstone mode | per-inventory access flags (no public getter in 6.0.x) |
| Entangled | bind/unbind with target validation, bound-target status, per-side signal and analog output | item/fluid/energy transfer (the link is a capability proxy, not a machine) |
| XNet | channel name/enabled, channel/connected lists, connector name/enable per side, energy/power read-out | channel create/remove and connector JSON settings (private commands in 7.0.x) |
| Functional Storage | lock, drawer options, upgrade slots, contents and controller link status | storage priority (no public API in 1.5.5); moving items |
| Pipez | per-side extract/disconnect, filter mode, distribution, redstone, upgrade/connection status | filter entry contents (no public setter in 1.2.19) |
| LaserIO | card transfer mode, channel, priority, sneaky side, round robin, redstone, speed/amount, regulate/exact/strong | filter entry contents (menu-only) |
| storagedrawers | none | `UNSUPPORTED`: not in ATM10 5.4 |
| Create logistics | none | `UNSUPPORTED`: no public logistics API in 6.0.8 |

AppliedFlux, AE2WTLib, MEGA Cells and ExtendedAE come from the feat/all-ae2addons winners and are
documented in the AE2 addon batch limits below; `entangled` keeps the feat/all-logistics version.

All adapters are server-side only: no NBT writes, no client `Screen` clicks, no target mod or
Tandem API classes bundled into the adapter jar.

## P5 tech adapter limits

| Adapter | Implemented | Requires menu/tool | Deliberately not exposed |
| --- | --- | --- | --- |
| Immersive Engineering | multiblock state, redstone enabled/toggle, single-block process progress, capability port/energy/item/fluid readouts | screwdriver for redstone toggle; master block | arbitrary per-side IO (IE has none); multiblock process queues (no common public state API) |
| Modern Industrialization | output side, item/fluid auto-extract, active/redstone/overdrive, energy, recipe progress, inventory/upgrade readouts | no | full per-side push/pull map (MI has one output side); item-based redstone mode setter; upgrade installation |
| EnderIO | per-side IO mode, redstone mode, active/can-act, energy/capacitor/inventory/state readouts | no | filter/ghost slots, crafting inputs, capacitor insertion |
| Mekanism MoreMachine | active/facing/redstone/powered, energy/fluid/chemical/item readouts, advanced-factory progress/sorting/tick stats | no | side/eject/strict-input (handled by the separate Mekanism adapter); MekanismGenerators |
| PneumaticCraft | side handler ids, redstone mode/power/running, air pressure/amount/volume/max, energy, upgrade readouts | no | complete side handler list (API exposes current only); upgrade insertion |

All tech adapters are server-side only: no NBT writes, no client `Screen` clicks, no target mod or
Tandem API classes bundled into the adapter jar. EnderIO additionally requires the separate
EnderCore mod; the ATM10 5.4 snapshot under test does not contain an 8.0.7 EnderCore jar.

### Tech mods present in ATM10 5.4 but not adapted in this batch

- `thermal` / `thermal_extra`: not present in the pack `mods/` directory.
- `MekanismGenerators`: excluded by request (separate energy group).
- `MekanismTools`, `mekanismcovers`, `mekanisticrouters`, `Applied-Mekanistics`: no machine
  side/IO GUI to adapt (tools, covers, router or AE2 integration).
- Other tech mods with machine GUIs (for example `oritech`, `industrialforegoing`, `Powah`,
  `xycraft_machines`, `justdirethings`, `actuallyadditions`, `integrateddynamics`, `laserio`,
  `modularrouters`): outside the P5 scope; candidates for a later batch.

## Magic / agriculture limits

| Adapter | Implemented | Deliberately not exposed |
| --- | --- | --- |
| Mystical Agriculture | machine progress/fuel/FE + slot snapshots, infusion altar activate/pedestals, crop/soil status + harvest | per-side IO modes (no public API in 8.0.x), item movement, auto-replant |
| Mystical Agradditions | infused farmland status, crop status + harvest | no machines in 8.0.10 |
| Ars Nouveau | source status, imbuement/apparatus status + craft, ritual pause/resume/start, crop status + harvest | ritual creation, source set/transfer, item movement |
| Occultism | ritual item/status/activate/start/stop, storage sort settings, mineshaft status, crop harvest (replants) | spirit fire (no BE API), storage item movement/familiar screens |
| Farmer's Delight | read-only cooking pot/skillet/stove/cutting board/basket status + slots | cooking start (automatic), item movement/serving/tool use |

These adapters are server-side only: public APIs, `ServerGuard`, `ControlRunner` audit logging,
no NBT writes, no GUI clicks, and no target mod or Tandem API classes bundled.

## AE2 addon batch limits

| Adapter | Implemented | Requires menu | Deliberately not exposed |
| --- | --- | --- | --- |
| AppliedFlux | accessor fast mode, active, local FE buffer | no | network FE accounting and cell contents |
| ExtendedAE | interfaces, threshold/tag/mod buses, machines, wireless connector/hub, buffer | no | GUI animations/pattern editor |
| AE2WTLib | terminal link/quantum/definition, refresh binding, terminal settings | yes (terminal menu) | quantum bridge frequency is block-owned |
| MEGA Cells | cell dock priority/cells, MEGA interface/pattern provider | no | bulk-cell cutoff and portable workbench |
| Expanded AE | pattern provider, colorable drive, encoding terminal settings | no | drive color/terminal GUI |
| Advanced AE | buses, advanced pattern provider, reaction chamber status | no | quantum armor/computer/pattern editor |
| ME Requester | request item/amount/batch/enabled/status, storage known/buffer | no | fabricated crafting jobs |
| Ars Energistique | converter AE charge/flow, source jar state | no | invented source/FE |
| GUI_UNSUPPORTED modules | read-only status with `status=GUI_UNSUPPORTED` | n/a | everything without a public API |

See `docs/AE2-ADDONS.md` for the per-addon matrix.

## Install

1. Confirm the pack and Tandem core versions above.
2. Drop the matching adapter jar into the instance `mods/` directory.
3. Confirm the target mod versions against `docs/VERSION-MATRIX.md`.
4. Keep the Tandem core jar and target mod jars from their normal sources; they are not shipped in
   a compat pack.

## Release files (generated, not committed)

- `SHA256SUMS`
- `release-notes.md`

## Priority

Modpack-shipped jar > compat pack zip > single manual jar. Never auto-download third-party jars.
