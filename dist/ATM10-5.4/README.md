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

The P5 tech batch adds:

```
tandem-compat-immersiveengineering-neoforge-1.21.1-0.1.0.jar
tandem-compat-modern_industrialization-neoforge-1.21.1-0.1.0.jar
tandem-compat-enderio-neoforge-1.21.1-0.1.0.jar
tandem-compat-mekmm-neoforge-1.21.1-0.1.0.jar
tandem-compat-pneumaticcraft-neoforge-1.21.1-0.1.0.jar
```

Thermal / Thermal Extra are not present in the ATM10 5.4 `mods/` directory, so no thermal adapter is
part of this batch.

## Current build (2026-12-08, all 13 modules; not committed)

| Jar | Target build | Status |
| --- | --- | --- |
| `tandem-compat-mekanism-neoforge-1.21.1-0.1.0.jar` | Mekanism 10.7.17.83 | build-verified only |
| `tandem-compat-ae2-neoforge-1.21.1-0.1.0.jar` | AE2 19.2.17 | build-verified only |
| `tandem-compat-sophisticatedstorage-neoforge-1.21.1-0.1.0.jar` | Sophisticated Storage 1.21.1-1.5.16.1369 | build-verified only |
| `tandem-compat-sophisticatedbackpacks-neoforge-1.21.1-0.1.0.jar` | Sophisticated Backpacks 1.21.1-3.25.14.1410 | build-verified only |
| `tandem-compat-refinedstorage-neoforge-1.21.1-0.1.0.jar` | Refined Storage 2.0.0 (v2) | build-verified only |
| `tandem-compat-immersiveengineering-neoforge-1.21.1-0.1.0.jar` | Immersive Engineering 12.4.2-194 | build-verified only |
| `tandem-compat-modern_industrialization-neoforge-1.21.1-0.1.0.jar` | Modern Industrialization 2.4.0 | build-verified only |
| `tandem-compat-enderio-neoforge-1.21.1-0.1.0.jar` | EnderIO 8.0.7-alpha (needs EnderCore) | build-verified only |
| `tandem-compat-mekmm-neoforge-1.21.1-0.1.0.jar` | Mekanism MoreMachine 1.2.0 + Mekanism 10.7.17.83 | build-verified only |
| `tandem-compat-pneumaticcraft-neoforge-1.21.1-0.1.0.jar` | PneumaticCraft 8.2.13 | build-verified only |
| `tandem-compat-recipe-jei-neoforge-1.21.1-0.1.0.jar` | JEI 19.25.1.332 (client) | build-verified only |
| `tandem-compat-recipe-emi-neoforge-1.21.1-0.1.0.jar` | EMI 1.1.22 (client) | build-verified only |
| `tandem-compat-recipe-mekanism-neoforge-1.21.1-0.1.0.jar` | Mekanism 10.7.17.83 (server) | build-verified only |

Built jars are copied here for local inspection; `.gitignore` keeps them out of git. `SHA256SUMS`
is regenerated whenever the jars are refreshed. Rebuild from source and re-check
`docs/VERSION-MATRIX.md` before shipping.

## P4 adapter limits

| Adapter | Implemented | Requires menu | Deliberately not exposed |
| --- | --- | --- | --- |
| Sophisticated Storage | lock, controller counts, upgrade toggles, contents filters, hopper per-side pull/push + input/output filters | no | storage/controller priority (no public API in 1.5.16) |
| Sophisticated Backpacks | upgrade/pickup toggles, contents filters, battery charge indicator (placed block + item menu) | only for item backpack filters | invented FE charging; charge is done by the battery upgrade tick |
| Refined Storage v2 | grid status/resources/crafting + sorting/view settings, storage priorities/access/filter modes/void excess, storage/external/importer/exporter/interface filters | yes for grid display settings and all filters | autocrafter priority (package-private) |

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
