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

The logistics batch adds:

```
tandem-compat-functionalstorage-neoforge-1.21.1-0.1.0.jar
tandem-compat-pipez-neoforge-1.21.1-0.1.0.jar
tandem-compat-laserio-neoforge-1.21.1-0.1.0.jar
tandem-compat-entangled-neoforge-1.21.1-0.1.0.jar
tandem-compat-appflux-neoforge-1.21.1-0.1.0.jar
tandem-compat-ae2wtlib-neoforge-1.21.1-0.1.0.jar
tandem-compat-megacells-neoforge-1.21.1-0.1.0.jar
tandem-compat-extendedae-neoforge-1.21.1-0.1.0.jar
```

## Current build (2026-12-08)

| Jar | Target build | Status |
| --- | --- | --- |
| `tandem-compat-mekanism-neoforge-1.21.1-0.1.0.jar` | Mekanism 10.7.17.83 | build-verified only |
| `tandem-compat-ae2-neoforge-1.21.1-0.1.0.jar` | AE2 19.2.17 | build-verified only |
| `tandem-compat-sophisticatedstorage-neoforge-1.21.1-0.1.0.jar` | Sophisticated Storage 1.21.1-1.5.16.1369 | build-verified only |
| `tandem-compat-sophisticatedbackpacks-neoforge-1.21.1-0.1.0.jar` | Sophisticated Backpacks 1.21.1-3.25.14.1410 | build-verified only |
| `tandem-compat-refinedstorage-neoforge-1.21.1-0.1.0.jar` | Refined Storage 2.0.0 (v2) | build-verified only |
| `tandem-compat-functionalstorage-neoforge-1.21.1-0.1.0.jar` | Functional Storage 1.21.1-1.5.5 | build-verified only |
| `tandem-compat-pipez-neoforge-1.21.1-0.1.0.jar` | Pipez 1.21.1-1.2.19 | build-verified only |
| `tandem-compat-laserio-neoforge-1.21.1-0.1.0.jar` | LaserIO 1.9.11 | build-verified only |
| `tandem-compat-entangled-neoforge-1.21.1-0.1.0.jar` | Entangled 1.3.20a | build-verified only |
| `tandem-compat-appflux-neoforge-1.21.1-0.1.0.jar` | AppliedFlux 2.1.3 | build-verified only |
| `tandem-compat-ae2wtlib-neoforge-1.21.1-0.1.0.jar` | AE2WTLib 19.3.0 | build-verified only |
| `tandem-compat-megacells-neoforge-1.21.1-0.1.0.jar` | MEGA Cells 4.10.1 | build-verified only |
| `tandem-compat-extendedae-neoforge-1.21.1-0.1.0.jar` | ExtendedAE 2.2.25 | build-verified only |
| `tandem-compat-recipe-jei-neoforge-1.21.1-0.1.0.jar` | JEI 19.25.1.332 (client) | build-verified only |
| `tandem-compat-recipe-emi-neoforge-1.21.1-0.1.0.jar` | EMI 1.1.22 (client) | build-verified only |
| `tandem-compat-recipe-mekanism-neoforge-1.21.1-0.1.0.jar` | Mekanism 10.7.17.83 (server) | build-verified only |

Not shipped: `storagedrawers` (absent from ATM10 5.4, `UNSUPPORTED`) and Create logistics
(`create` present, no public logistics API, `GUI_UNSUPPORTED`). See `docs/VERSION-MATRIX.md`.

Built jars are copied here for local inspection; `.gitignore` keeps them out of git. `SHA256SUMS`
is regenerated whenever the jars are refreshed. Rebuild from source and re-check
`docs/VERSION-MATRIX.md` before shipping.

## Adapter limits

| Adapter | Implemented | Requires menu | Deliberately not exposed |
| --- | --- | --- | --- |
| Sophisticated Storage | lock, controller counts, upgrade toggles, contents filters, hopper per-side pull/push + input/output filters | no | storage/controller priority (no public API in 1.5.16) |
| Sophisticated Backpacks | upgrade/pickup toggles, contents filters, battery charge indicator (placed block + item menu) | only for item backpack filters | invented FE charging; charge is done by the battery upgrade tick |
| Refined Storage v2 | grid status/resources/crafting + sorting/view settings, storage priorities/access/filter modes/void excess, storage/external/importer/exporter/interface filters | yes for grid display settings and all filters | autocrafter priority (package-private) |
| Functional Storage | lock, drawer options, upgrade slots, contents and controller link status | no | storage priority (no public API in 1.5.5); moving items |
| Pipez | per-side extract/disconnect, filter mode, distribution, redstone, upgrade/connection status | no | filter entry contents (no public setter in 1.2.19) |
| LaserIO | card transfer mode, channel, priority, sneaky side, round robin, redstone, speed/amount, regulate/exact/strong | no | filter entry contents (menu-only) |
| Entangled | binding status, bind and unbind | no | binder-item GUI |
| AppliedFlux | accessor fast mode, active state, FE buffer status | no | FE injection/extraction (would fabricate energy) |
| AE2WTLib | wireless terminal bind/unbind, current terminal, AE power | yes (item menu) | slot manipulation; no packet/NBT forging; current core does not open item menus, so inert |
| MEGA Cells | Cell Dock priority, cell count and public `CellState` | no | cell contents; bulk-cell compression config (no public setter) |
| ExtendedAE | wireless connector link/disconnect, interface page, drive priority/cells, pattern-provider priority | no | pattern-search mode (terminal menu only) |
| storagedrawers | none | - | `UNSUPPORTED`: not in ATM10 5.4 |
| Create logistics | none | - | `UNSUPPORTED`: no public logistics API in 6.0.8 |

All adapters are server-side only: no NBT writes, no client `Screen` clicks, no target mod or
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
