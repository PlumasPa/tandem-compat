# Tandem Compat — Modern Industrialization (NeoForge 1.21.1)

Server-side control adapter for **Modern Industrialization 2.5.x** on **NeoForge 1.21.1**.

| | |
|---|---|
| Module | `modules/modernindustrialization/neoforge/1.21.1` |
| Compat mod id | `tandem_compat_modernindustrialization` |
| Provider id | `tandem-compat:modern_industrialization` |
| Target mod | `modern_industrialization` `[2.5,3)` |
| Compiled against | `Modern-Industrialization-2.5.14.jar` |
| Status | build-verified, no in-game run yet |

## Two-stage loading

`CompatMod` / `CompatGate` / `SimpleVersionRange` contain no MI imports. Stage 1 checks Tandem
core, the Tandem API major version and the `modern_industrialization` range from
`neoforge.mods.toml`; only then is `CompatBootstrap` (and the provider) loaded.

## Controls

MI's GUI is driven by explicit client→server packets; the adapter performs the same server-side
mutation and `sync()` the packet handlers perform, without opening a menu.

| Control id | Kind | Action |
|---|---|---|
| `mi.status` | indicator | block id + auto-extract flags |
| `mi.energy` | indicator | EU stored/capacity (`EnergyComponentHolder` or summed `EnergyListComponentHolder`) |
| `mi.progress` | indicator | `CrafterAccess` progress, active/multiple recipe, efficiency ticks, EU/t |
| `mi.cable_tier` | indicator | `CableTierHolder` tier + max transfer |
| `mi.item.<slot>` | indicator | `MIInventory` item stack/amount/capacity/lock + player insert/extract role |
| `mi.fluid.<tank>` | indicator | `MIInventory` fluid id/amount/capacity |
| `mi.auto_extract.item` | toggle | `OrientationComponent.extractItems` + `setChanged()`/`sync()` |
| `mi.auto_extract.fluid` | toggle | `OrientationComponent.extractFluids` + `setChanged()`/`sync()` |
| `mi.output_side` | dropdown | `OrientationComponent.outputDirection` + capability invalidation + sync |
| `mi.facing` | dropdown | `OrientationComponent.facingDirection` + sync |
| `mi.multiblock.formed` | indicator | `MultiblockMachineBlockEntity.isShapeValid()` + active shape id |
| `mi.multiblock.shape` | dropdown | `ActiveShapeComponent.setShape` (same call as MI's `ChangeShapePacket`) |

`<side>` values are absolute (`north/south/east/west/up/down`); facing rejects vertical sides when
`OrientationComponent.Params.canBeVertical` is false.

## API evidence

| API | Used for |
|---|---|
| `MachineBlockEntity.getInventory()` / `MIInventory` | item and fluid slot snapshots |
| `EnergyComponentHolder` / `EnergyListComponentHolder` / `EnergyAccess` | EU state (single and multiblock) |
| `CrafterComponentHolder` / `CrafterAccess` | progress, efficiency, recipe EU/t |
| `CableTierHolder` / `CableTier` | cable tier |
| `OrientationComponent` (public field, public mutable fields) | facing, output side, auto-extract |
| `MultiblockMachineBlockEntity` | shape validity + `getActiveShapeId()` |
| `ActiveShapeComponent` | shape list and `setShape(machine, index)` |
| `MachineBlockEntity.components` / `ComponentStorage#getNullable` | access the registered shape component |

`SetAutoExtractPacket` (`orientation.extractItems/fluids = ...; setChanged(); sync()`) and
`ChangeShapePacket` (`activeShape.setShape(...)`) were used as the semantic reference; the adapter
does not send those packets itself.

## Addon coverage

These 1.21.1 MI addons were checked against the 2.5.x API and are covered automatically because
their machines extend `aztech.modern_industrialization.machines.MachineBlockEntity` and use the same
`MIInventory` / `OrientationComponent` / `CrafterComponent` components:

| Addon | Mod id | Checked build | Evidence |
|---|---|---|---|
| Extended Industrialization | `extended_industrialization` | 1.15.22-1.21.1 | `SolarBoilerMachineBlockEntity extends MachineBlockEntity` |
| Industrialization Overdrive | `industrialization_overdrive` | 1.10.7+1.21.1 | multiblock BEs extend MI-derived multiblock BEs |
| Modern Dynamics | `moderndynamics` | 0.9.6 | pipe/network addon, not a `MachineBlockEntity`; machines are not claimed |

Addon-specific components that are not part of MI's public machine API are not assumed. When a
known addon is installed, `CompatBootstrap` logs a one-line coverage notice at startup.

## Not supported (documented, not faked)

- No MI `MachineMenu`/`MachineScreen` clicking; the adapter uses the server-side component API.
- Overclock catalysts and redstone-control modes are item-driven in MI 2.5.14 and have no public
  setter, so no overclock/redstone control is exposed (returns `UNSUPPORTED_CONTROL` if requested).
- Slot capacity/locking changes (`AdjustSlotCapacityPacket`, `SetLockingModePacket`) and ghost-slot
  recipe locking are menu-only and are not exposed.
- Direct item/fluid transfer is not part of the Tandem provider contract in API 1.0.0; slots are
  read-only snapshots.

## Test plan (not yet executed)

Minimum instance: Tandem + Modern Industrialization 2.5.14, one
`modern_industrialization:lv_macerator` and one `modern_industrialization:electric_blast_furnace`.

1. **open/snapshot** — `gui_snapshot {pos}`: expect `mi.status`, `mi.energy`, `mi.progress`,
   item/fluid slot indicators and `mi.auto_extract.*`.
2. **click** — toggle `mi.auto_extract.item`, change `mi.output_side`, and change
   `mi.multiblock.shape`; verify `isShapeValid` and the shape id update.
3. **transfer** — not part of API 1.0.0; verify `mi.item.<n>`/`mi.fluid.<n>` snapshots follow pipe
   traffic and that the adapter never mutates `MIInventory` directly.
4. **addon** — install Extended Industrialization 1.15.22: its machines must answer `supports()` and
   expose the same controls (inheritance from `MachineBlockEntity`).
5. **fallback** — remove MI: expect `target mod 'modern_industrialization' is not installed` and no
   `NoClassDefFoundError`; MI 2.4.x must be rejected by `[2.5,3)`.
6. **unsupported control** — shape index >= template count: expect `OUT_OF_RANGE`.

