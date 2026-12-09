# tandem-compat-megacells (Forge 1.20.1)

Target: MEGA Cells 2.4.6. Gate: `megacells` `[2.4,2.5)`.

## Control surface

Controls attach to any block entity registered in the `megacells` namespace and use only
public Forge capabilities, never GUI packets or NBT writes.

- `megacells.status` - block id / block entity type / custom name (read-only).
- `megacells.energy` - stored / capacity from the Forge energy capability (read-only).
- `megacells.tank.<i>` - fluid kind, amount and capacity (read-only).
- `megacells.slot.<i>` - item slot contents. `SET_VALUE` / `SUBMIT` writes an item id
  (plus optional `count`) through `IItemHandlerModifiable`; `CLICK` clears the slot.

## GUI_UNSUPPORTED

- Any control that only exists as a menu widget (recipe selection, upgrade slots, side
  configuration) is not exposed: the target provides no public server-side setter for it.