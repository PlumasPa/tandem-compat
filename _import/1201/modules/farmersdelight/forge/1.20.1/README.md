# tandem-compat-farmersdelight (Forge 1.20.1)

Target: Farmer's Delight 1.3.4. Gate: `farmersdelight` `[1.3,1.4)`.

## Control surface

Controls attach to any block entity registered in the `farmersdelight` namespace and use only
public Forge capabilities, never GUI packets or NBT writes.

- `farmersdelight.status` - block id / block entity type / custom name (read-only).
- `farmersdelight.energy` - stored / capacity from the Forge energy capability (read-only).
- `farmersdelight.tank.<i>` - fluid kind, amount and capacity (read-only).
- `farmersdelight.slot.<i>` - item slot contents. `SET_VALUE` / `SUBMIT` writes an item id
  (plus optional `count`) through `IItemHandlerModifiable`; `CLICK` clears the slot.

## GUI_UNSUPPORTED

- Any control that only exists as a menu widget (recipe selection, upgrade slots, side
  configuration) is not exposed: the target provides no public server-side setter for it.