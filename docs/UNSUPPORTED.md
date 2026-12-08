# Unsupported and intentionally limited targets

This file records what the endgame/equipment/machine batch does **not** cover, and why. It is
updated together with `docs/VERSION-MATRIX.md`.

## Requested targets that are not installed in ATM10 5.4

The batch was filtered against the actual jars in `mc/versions/Atm10/mods`. The following requested
mods have **no jar** in that pack and therefore have no adapter module:

| Requested mod | Status | Reason |
| --- | --- | --- |
| `avaritia` / `avaritia neo` | not present | No Avaritia jar in ATM10 5.4. |
| `projecte` | not present | No ProjectE jar in ATM10 5.4. |
| `tinkers` / `tconstruct` | not present | No Tinkers' Construct jar in ATM10 5.4. |
| `silentgear` | implemented | Present as `silent-gear-1.21.1-neoforge-4.0.30`; see the `silentgear` module. |

If any of these are added to the pack later, create a new module with the standard template and
re-run the API inventory; do not guess control ids from other Minecraft versions.

## Upstream-absence verdicts (artifact-only, checked 2026-12-08)

These are **not** pack-based judgements. Each was checked against the upstream project's own
published artifacts only; a "not in ATM10" reason is never used here.

| Requested mod | Status | Evidence (checked 2026-12-08) |
| --- | --- | --- |
| Botania | `UNSUPPORTED` on NeoForge 1.21.1 | Modrinth project `botania` declares loaders `fabric/forge/quilt` and game versions through 1.20.1; the query `https://api.modrinth.com/v2/project/botania/version?loaders=["neoforge"]&game_versions=["1.21.1"]` returns `[]`. Latest release is `1.20.1-456` (2026-09-17) per `https://api.github.com/repos/VazkiiMods/Botania/releases`. A `1.21.1-porting` branch exists but publishes no jar. |
| Blood Magic | `UNSUPPORTED` on NeoForge 1.21.1 | Modrinth project `blood-magic` declares only loader `forge` and game versions through 1.20.1; the query `https://api.modrinth.com/v2/project/blood-magic/version?loaders=["neoforge"]&game_versions=["1.21.1"]` returns `[]`. `https://api.github.com/repos/WayofTime/BloodMagic/releases` returns no releases; a `1.21.1` branch exists but publishes no jar. |
| Hex Casting | `UNSUPPORTED` on NeoForge 1.21.1 | `https://api.modrinth.com/v2/project/hex-casting/version?loaders=["neoforge"]&game_versions=["1.21.1"]` returns `[]` (Fabric-only distribution for this line). |
| Roots | `UNSUPPORTED` on NeoForge 1.21.1 | Modrinth has no current `roots` project for 1.21.1; the only 1.21.1-adjacent slug is `roots-1.20.1`. No upstream NeoForge 1.21.1 jar. |

Eidolon: Repraised, Malum, Goety and Nature's Aura **do** publish NeoForge 1.21.1 artifacts in the
same check, so they are implemented as modules rather than listed here. Iron's Spells 'n Spellbooks
and the remaining listed mods publish NeoForge 1.21.1 jars but have no altar/machine server-control
surface worth a separate adapter in this batch.

## Implemented targets with `GUI_UNSUPPORTED` surfaces

| Mod | Surface | Why it is not exposed |
| --- | --- | --- |
| draconicevolution | Disenchanter settings | 3.1.4 has no public server-side settings API; only a client packet path. |
| draconicevolution | Energy transfuser per-side item I/O | The `ioModes` array has no public direction mapping and no public side setter; only the balanced toggle is exposed. |
| draconicevolution | Energy injection/extraction | The adapter reports OP stored/capacity but does not move energy. |
| apotheosis | Reforging execution | Reforging is result-slot driven, not a menu button; taking a slot is left to the normal menu path. |
| apotheosis | Gem-cutting inventory rows | The menu holds the inventory privately; only readiness and the public cut button are exposed. |
| apothic_enchanting | Library deposit/extract | 1.5.0 exposes item-in-hand methods without a menu-independent validation path. |
| apothic_enchanting | Visual-only shelves | Typed/treasure/geode shelves have no meaningful server-side controls. |
| silentgear | Machine progress bars | Several 4.0.30 progress counters are package-private. |
| industrialforegoing | Fluid filter slots | Tandem's filter control schema is item-only; fluid slots are skipped rather than misreported. |
| industrialforegoing | Entity filters | `IBlockContainer#getEntityFilter` has no public item/entity filter editor shared by all machines. |
| productivebees | Moving items/upgrades | Direct writes would bypass Productive Bees input/output rules; all machine slots are read-only. |
| productivebees | Gene indexer / cryo stasis / breeding chamber controls | Not part of this batch; APIs exist but need a dedicated control design. |
| hostilenetworks | Deep Learner | Item/Curios UI with no block entity; marked `GUI_UNSUPPORTED` instead of reading item NBT. |
| mysticalagriculture | Soulium spawner / awakening pedestal editing | Altar activation is supported; per-pedestal editing is left to the normal block interaction. |
| oritech | Direct input-mode setter | 0.19.6 only exposes `cycleInputMode()`, so the adapter cycles and verifies. |
| powah | Internal FE transfer | The adapter reports the internal buffer; it does not move FE between blocks. |
| eidolon_repraised | Brazier/censer burning and ritual id | `burning`/`ritual` are package-private in 0.5.0.9; only `canStartBurning()` and the public `startBurning`/`extinguish` paths are exposed. |
| eidolon_repraised | Soul enchanter controls | `SoulEnchanterTileEntity` has no server-side state or public action methods; only a status indicator is claimed. |
| malum | Direct spirit-infusion start/stop | 1.8.2 has no public start/stop-by-recipe method; infusion starts from the public `onUse` item interaction and public inventories. |
| malum | Catalyzer augment insertion | `augmentInventory` is public but the GUI accepts only catalyzer-specific augments; the adapter keeps it read-only rather than guessing the predicate. |
| goety | Dark altar recipe validation on direct start | `startRitual` is public but does not revalidate the multiblock/candles; the checked path is `altar.activate`, and direct id start is marked destructive. |
| naturesaura | Tree-ritual start by id | Wood stand exposes `setRitual` but recipe lookup/validation is private; only public item handling and status are exposed. |

## Other ATM10 machine/menu mods seen in the mods directory

The following were enumerated from `mc/versions/Atm10/mods` but are **not** part of this batch. They
are candidates for later batches, not blanket `GUI_UNSUPPORTED` claims:

`modern-industrialization`, `modern-dynamics`, `extended-industrialization`, `enderio`,
`immersiveengineering`, `pneumaticcraft-repressurized`, `rftoolsbase` / `rftoolsbuilder` /
`rftoolspower` / `rftoolsstorage` / `rftoolsutility`, `xnet`, `fluxnetworks`, `extreme-reactors`,
`integrateddynamics` / `integratedtunnels` / `integratedcrafting`, `justdirethings`, `mifa`,
`mekmm`, `bigger-...`, `actuallyadditions`, `evilcraft`, `occultism`, `ars_nouveau`,
`create-*`, `mysticalagradditions`, `botanypots`, `productivemetalworks`, `railcraft`, `stevescarts`.

Each needs its own public-API pass before any control is exposed. Existing modules already cover
Mekanism, AE2, Refined Storage v2, Sophisticated Storage/Backpacks, Powah, Oritech, Mystical
Agriculture, Industrial Foregoing, Productive Bees, Hostile Neural Networks, Draconic Evolution,
Apotheosis, Apothic Enchanting, Silent Gear, Eidolon: Repraised, Malum, Goety and Nature's Aura.

## Rule used for this batch

- Public server-side API first: block-entity getters, `IItemHandler`, `IEnergyStorage`, managed
  data fields, `clickMenuButton`, or a documented public interface.
- If a setting is only available through a client `Screen`, a client packet, item NBT, or an
  internal/package-private field, it is **not** exposed and is recorded here as `GUI_UNSUPPORTED`.
- No third-party jar is bundled; every target is `compileOnly`.
