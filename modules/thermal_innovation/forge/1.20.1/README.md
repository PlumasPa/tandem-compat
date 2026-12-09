# tandem-compat-thermal_innovation (Forge 1.20.1)

Target: Thermal Innovation 11.0.1, together with Thermal Foundation 11.0.x and the
nested Thermal Core 11.0.x (mod id `thermal`). Gate: `thermal_innovation` `[11.0,11.1)`.

The adapter reuses the family provider from `tandem-compat-thermal`: every Thermal
addon block entity extends `AugmentableBlockEntity` (CoFH Thermal Library), so the
same public control modules apply.

## Control surface

- `thermal_innovation.status` / `.active` - block id and active flag.
- `thermal_innovation.energy` - stored / capacity (RF).
- `thermal_innovation.progress` / `.generation` - machine or dynamo rates.
- `thermal_innovation.side.<side>` - `IReconfigurable` face configuration
  (`none/input/output/both/accessible`).
- `thermal_innovation.auto_input` / `.auto_output` - `ITransferControllable`.
- `thermal_innovation.redstone.mode` / `.redstone.threshold` - `IRedstoneControllable`.
- `thermal_innovation.tank.<i>` / `.slot.<i>` - read-only inventory and tank view.

## GUI_UNSUPPORTED

- Editing filter contents: CoFH exposes only `IFilter.read/write(CompoundTag)`; writing
  NBT is out of contract.
- Augment slot insertion requires the menu; there is no public server-side mutator.