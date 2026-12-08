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

The energy batch adds:

```
tandem-compat-powah-neoforge-1.21.1-0.1.0.jar
tandem-compat-mekanismgenerators-neoforge-1.21.1-0.1.0.jar
tandem-compat-bigreactors-neoforge-1.21.1-0.1.0.jar
tandem-compat-draconicevolution-neoforge-1.21.1-0.1.0.jar
tandem-compat-fluxnetworks-neoforge-1.21.1-0.1.0.jar
tandem-compat-generatorgalore-neoforge-1.21.1-0.1.0.jar
```

## Current build (2026-12-08, all 14 modules; not committed)

| Jar | Target build | Status |
| --- | --- | --- |
| `tandem-compat-mekanism-neoforge-1.21.1-0.1.0.jar` | Mekanism 10.7.17.83 | build-verified only |
| `tandem-compat-ae2-neoforge-1.21.1-0.1.0.jar` | AE2 19.2.17 | build-verified only |
| `tandem-compat-sophisticatedstorage-neoforge-1.21.1-0.1.0.jar` | Sophisticated Storage 1.21.1-1.5.16.1369 | build-verified only |
| `tandem-compat-sophisticatedbackpacks-neoforge-1.21.1-0.1.0.jar` | Sophisticated Backpacks 1.21.1-3.25.14.1410 | build-verified only |
| `tandem-compat-refinedstorage-neoforge-1.21.1-0.1.0.jar` | Refined Storage 2.0.0 (v2) | build-verified only |
| `tandem-compat-recipe-jei-neoforge-1.21.1-0.1.0.jar` | JEI 19.25.1.332 (client) | build-verified only |
| `tandem-compat-recipe-emi-neoforge-1.21.1-0.1.0.jar` | EMI 1.1.22 (client) | build-verified only |
| `tandem-compat-recipe-mekanism-neoforge-1.21.1-0.1.0.jar` | Mekanism 10.7.17.83 (server) | build-verified only |
| `tandem-compat-powah-neoforge-1.21.1-0.1.0.jar` | Powah 6.2.7 | build-verified only |
| `tandem-compat-mekanismgenerators-neoforge-1.21.1-0.1.0.jar` | Mekanism Generators 10.7.17.83 | build-verified only |
| `tandem-compat-bigreactors-neoforge-1.21.1-0.1.0.jar` | Extreme Reactors 2 1.21.1-2.4.26 | build-verified only |
| `tandem-compat-draconicevolution-neoforge-1.21.1-0.1.0.jar` | Draconic Evolution 3.1.4.630 | build-verified only |
| `tandem-compat-fluxnetworks-neoforge-1.21.1-0.1.0.jar` | Flux Networks 8.0.0 | build-verified only |
| `tandem-compat-generatorgalore-neoforge-1.21.1-0.1.0.jar` | Generator Galore 1.21.1-1.6.3 | build-verified only |

Built jars are copied here for local inspection; `.gitignore` keeps them out of git. `SHA256SUMS`
is regenerated whenever the jars are refreshed. Rebuild from source and re-check
`docs/VERSION-MATRIX.md` before shipping.

## Adapter limits

| Adapter | Implemented | Requires menu | Deliberately not exposed |
| --- | --- | --- | --- |
| Sophisticated Storage | lock, controller counts, upgrade toggles, contents filters, hopper per-side pull/push + input/output filters | no | storage/controller priority (no public API in 1.5.16) |
| Sophisticated Backpacks | upgrade/pickup toggles, contents filters, battery charge indicator (placed block + item menu) | only for item backpack filters | invented FE charging; charge is done by the battery upgrade tick |
| Refined Storage v2 | grid status/resources/crafting + sorting/view settings, storage priorities/access/filter modes/void excess, storage/external/importer/exporter/interface filters | yes for grid display settings and all filters | autocrafter priority (package-private) |
| Powah | energy status, per-side `none/input/output/both`, redstone policy, generator status, reactor auto-throttle/status, ender channel | no | reactor start/stop (auto while fueled); cable face routing |
| Mekanism Generators | fusion burning/injection/logic, fission active/rate-limit/logic, turbine dump mode, simple generator status | no | fission control-rod insertion, turbine vent/intake setters, reactor port mode cycle (`GUI_UNSUPPORTED`) |
| Extreme Reactors | reactor on/off/SCRAM/global+per-rod control rods/waste mode/eject, turbine on/off/intake/vent/inductor/SCRAM, energizer on/off, power-port IO, status | no | inventing forms of control with no public API |
| Draconic Evolution | energy core active, reactor charge/activate/shutdown/failsafe, component RS mode, pylon IO/direction, transfuser balanced + per-side IO, generator mode, crystal IO, status | no | core tier/colour branding, reactor fuel injection, crystal link creation (`GUI_UNSUPPORTED`) |
| Flux Networks | device priority/limit/surge/chunk-loading, network name/security (permission-gated), status | no | wireless membership, per-side connector routing (`GUI_UNSUPPORTED`) |
| Generator Galore | read-only energy/fuel/burn status | no | generator toggle, fuel insertion, charge slot (`GUI_UNSUPPORTED`) |

All adapters are server-side only: no NBT writes, no client `Screen` clicks, no target mod or
Tandem API classes bundled into the adapter jar. Every mutation runs through the shared
`ServerGuard` and is audited (`tandem-compat/audit`).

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
