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
Apotheosis, Apothic Enchanting and Silent Gear.

## Rule used for this batch

- Public server-side API first: block-entity getters, `IItemHandler`, `IEnergyStorage`, managed
  data fields, `clickMenuButton`, or a documented public interface.
- If a setting is only available through a client `Screen`, a client packet, item NBT, or an
  internal/package-private field, it is **not** exposed and is recorded here as `GUI_UNSUPPORTED`.
- No third-party jar is bundled; every target is `compileOnly`.
