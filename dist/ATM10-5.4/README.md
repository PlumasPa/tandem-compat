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

## Current build (2026-12-08, base 8 modules + AE2 addon batch; not committed)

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

## P4 adapter limits

| Adapter | Implemented | Requires menu | Deliberately not exposed |
| --- | --- | --- | --- |
| Sophisticated Storage | lock, controller counts, upgrade toggles, contents filters, hopper per-side pull/push + input/output filters | no | storage/controller priority (no public API in 1.5.16) |
| Sophisticated Backpacks | upgrade/pickup toggles, contents filters, battery charge indicator (placed block + item menu) | only for item backpack filters | invented FE charging; charge is done by the battery upgrade tick |
| Refined Storage v2 | grid status/resources/crafting + sorting/view settings, storage priorities/access/filter modes/void excess, storage/external/importer/exporter/interface filters | yes for grid display settings and all filters | autocrafter priority (package-private) |

All three adapters are server-side only: no NBT writes, no client `Screen` clicks, no target mod or
Tandem API classes bundled into the adapter jar.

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
