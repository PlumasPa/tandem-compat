# tandem-compat-productivebees (Forge 1.20.1)

Target: Productive Bees 12.6.0. Gate: `productivebees` `[12.6,12.7)`.

## Control surface

Controls attach to any block entity registered in the `productivebees` namespace and use only
public Forge capabilities, never GUI packets or NBT writes.

- `productivebees.status` - block id / block entity type / custom name (read-only).
- `productivebees.energy` - stored / capacity from the Forge energy capability (read-only).
- `productivebees.tank.<i>` - fluid kind, amount and capacity (read-only).
- `productivebees.slot.<i>` - item slot contents. `SET_VALUE` / `SUBMIT` writes an item id
  (plus optional `count`) through `IItemHandlerModifiable`; `CLICK` clears the slot.

## GUI_UNSUPPORTED

- Any control that only exists as a menu widget (recipe selection, upgrade slots, side
  configuration) is not exposed: the target provides no public server-side setter for it.