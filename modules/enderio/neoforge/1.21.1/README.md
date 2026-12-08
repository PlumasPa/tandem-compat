# Tandem Compat — Ender IO (NeoForge 1.21.1)

Server-side control adapter for **Ender IO 8.2.x** on **NeoForge 1.21.1**.

| | |
|---|---|
| Module | `modules/enderio/neoforge/1.21.1` |
| Compat mod id | `tandem_compat_enderio` |
| Provider id | `tandem-compat:enderio` |
| Target mod | `enderio` `[8.2,9)` |
| Compiled against | `enderio-8.2.14-beta.jar` (bundled `endercore-8.2.14-beta`, `GraphLib3-3.0.5`) |
| Status | build-verified, no in-game run yet |

## Compile-only jars

The Ender IO distribution jar contains `META-INF/jarjar/com.enderio.endercore-8.2.14-beta.jar` and
`GraphLib3-3.0.5.jar`. Both were extracted into `libs/` (never committed, never bundled) because the
machine classes are part of the EnderCore class hierarchy.

## Two-stage loading

`CompatMod` / `CompatGate` / `SimpleVersionRange` contain no Ender IO or EnderCore imports. Stage 1
checks Tandem core, the Tandem API major version and the `enderio` range from
`neoforge.mods.toml`; only then is `CompatBootstrap` (and the provider) loaded.

## Controls

| Control id | Kind | Action |
|---|---|---|
| `enderio.io.<side>` | dropdown | `IOConfigurable.getIOMode`/`setIOMode` with `none/push/pull/both/disable`, filtered by `supportsIOMode` |
| `enderio.redstone` | dropdown | `getRedstoneControl`/`setRedstoneControl` (`always_active/active_with_signal/active_without_signal/never_active`) |
| `enderio.status` | indicator | `getMachineStates()` (active/idle/error/disabled + message) |
| `enderio.energy` | indicator | FE stored/capacity, max use, `EnergyIOMode` |
| `enderio.capacitor` | indicator | capacitor item, installed/required, base modifier and per-modifier values |
| `enderio.slot.<n>` | indicator | slot role (`input/output/both/capacitor/internal`), item and limit from `MachineInventoryLayout` |
| `enderio.soul` | indicator | bound soul entity id when the machine is `SoulBindable` |

Ender IO translates absolute world sides to its local machine sides internally
(`MachineBlockEntity.getIOMode/setIOMode`), so `<side>` is the world side seen by the AI.

## API evidence

| API | Used for |
|---|---|
| `MachineBlockEntity` | machine detection; implements `IOConfigurable` |
| `IOConfigurable` / `IOMode` / `SideConfig` | per-side IO modes |
| `RedstoneControl` | redstone mode read/write |
| `MachineState` / `MachineStateType` | status indicator |
| `PoweredMachineBlockEntity` | FE storage, max use, capacitor data |
| `CapacitorData` / `CapacitorModifier` | capacitor indicator |
| `MachineInventory` / `MachineInventoryLayout` | slot snapshot and semantics |
| `SoulBindable` / `Soul` | soul binding read-only indicator |

No menu is opened, no `ServerboundCycleIOConfigPacket` is forged, and no NBT is written.

## Addon coverage

| Addon | Mod id | Checked build | Evidence |
|---|---|---|---|
| Ender IO: Evolution | `enderio_evolution` | 3.1.6-NeoForge-1.21.1 | `EvolutionPoweredMachineBlockEntity extends MachineBlockEntity`; its machines inherit the same IO/energy/capacitor API |

Ender IO's own `enderio-endergy`, `enderio-base`, `enderio-machines` and `enderio-conduits` projects
are the distribution split of the same 8.x jar; they expose the same classes. No separate adapter is
needed. Conduit blocks are not machines and are not claimed by this provider. When a known addon is
installed, `CompatBootstrap` logs a one-line coverage notice at startup.

## Not supported (documented, not faked)

- Item/fluid conduits and their filter screens are not `MachineBlockEntity`; not claimed.
- Machine menu widgets that only exist client-side (progress bars, filter ghosts) are not clicked.
- Direct item/fluid transfer is not part of the Tandem provider contract in API 1.0.0; slots are
  read-only snapshots.
- `MachineTaskHost` progress has no public block-entity getter in 8.2.14; the adapter reports
  `MachineState` (active/idle/error) instead of inventing a percentage.

## Test plan (not yet executed)

Minimum instance: Tandem + Ender IO 8.2.14-beta, one `enderio:alloy_smelter` (capacitor required)
and one `enderio:sag_mill`.

1. **open/snapshot** — `gui_snapshot {pos}`: expect `enderio.io.<side>`, `enderio.redstone`,
   `enderio.status`, `enderio.energy`, `enderio.capacitor` and slot indicators.
2. **click** — set `enderio.io.north` to `pull` and `enderio.redstone` to `active_with_signal`;
   verify the IO overlay/state changes and the machine reacts to redstone.
3. **transfer** — not part of API 1.0.0; verify slot indicators follow hopper/conduit traffic.
4. **capacitor** — insert/remove a capacitor item; `enderio.capacitor.installed` and capacity values
   must follow, and `NO_CAPACITOR` must appear in `enderio.status` when removed.
5. **fallback** — remove Ender IO: expect `target mod 'enderio' is not installed` and no
   `NoClassDefFoundError`; Ender IO 8.0.x must be rejected by `[8.2,9)`.
6. **addon** — install Ender IO: Evolution 3.1.6: its machines must answer `supports()` and expose
   `enderio.io.*`/`enderio.energy` because they extend `MachineBlockEntity`.

