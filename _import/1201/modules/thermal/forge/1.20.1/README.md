# tandem-compat-thermal (Forge 1.20.1)

Target: Thermal Expansion 11.0.x, together with Thermal Foundation 11.0.x and the
nested Thermal Core 11.0.x (mod id `thermal`). Gate: `thermal_expansion` `[11.0,11.1)`.

## Compile inputs (`libs/`, compile-only, not committed)

- `thermal_expansion-1.20.1-11.0.1.29.jar`
- `thermal_foundation-1.20.1-11.0.6.70.jar`
- `cofh_core-1.20.1-11.0.2.56.jar`
- `thermal_core-1.20.1-11.0.6.24.jar` (extracted from
  `thermal_foundation/.../META-INF/jarjar/`)

## Control surface

Everything is driven through `AugmentableBlockEntity` and the CoFH control
modules; no GUI clicks and no NBT writes.

- `thermal.status`, `thermal.active` — block id / active flag.
- `thermal.energy` — stored / capacity (RF).
- `thermal.progress` — machine percent, current/max speed, efficiency.
- `thermal.generation` — dynamo speed/efficiency.
- `thermal.side.<north|south|east|west|up|down>` — `IReconfigurable` dropdown
  (`none/input/output/both/accessible`), applied with
  `ReconfigControlModule.setSideConfig`.
- `thermal.auto_input`, `thermal.auto_output` — `ITransferControllable`.
- `thermal.redstone.mode`, `thermal.redstone.threshold` — `IRedstoneControllable`
  (the server-side run gate; Thermal has no separate on/off flag).
- `thermal.tank.<i>` — fluid kind, amount, capacity.
- `thermal.slot.<i>` — item kind and count (read-only view).

Supports machines, dynamos, energy/fluid cells and devices because they all
extend `AugmentableBlockEntity`.

## GUI_UNSUPPORTED

- **Editing filter contents.** CoFH exposes `IFilter.read/write(CompoundTag)`
  but no public setter for the filter item/fluid; writing NBT directly is out of
  contract.
- **A hard disable switch.** `AugmentableBlockEntity` has a public `isActive`
  field but no public `setActive`; use `thermal.redstone.mode=DISABLED/HIGH/LOW`
  as the run gate instead.
- **Augment slot editing.** Augment insertion requires the menu; there is no
  public server-side mutator on the block entity.
