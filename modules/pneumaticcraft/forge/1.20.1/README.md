# tandem-compat-pneumaticcraft (Forge 1.20.1)

Target: PneumaticCraft: Repressurized 6.0.23. Gate: `pneumaticcraft` `[6.0,6.1)`.

## Control surface

Controls attach to any block entity registered in the `pneumaticcraft` namespace and use only
public Forge capabilities, never GUI packets or NBT writes.

- `pneumaticcraft.status` - block id / block entity type / custom name (read-only).
- `pneumaticcraft.energy` - stored / capacity from the Forge energy capability (read-only).
- `pneumaticcraft.tank.<i>` - fluid kind, amount and capacity (read-only).
- `pneumaticcraft.slot.<i>` - item slot contents. `SET_VALUE` / `SUBMIT` writes an item id
  (plus optional `count`) through `IItemHandlerModifiable`; `CLICK` clears the slot.

## GUI_UNSUPPORTED

- Any control that only exists as a menu widget (recipe selection, upgrade slots, side
  configuration) is not exposed: the target provides no public server-side setter for it.