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

## Current build (2026-12-08, all 8 modules; not committed)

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

All three adapters are server-side only: no NBT writes, no client `Screen` clicks, no target mod or
Tandem API classes bundled into the adapter jar.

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
