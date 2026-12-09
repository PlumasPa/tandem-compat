# tandem-compat-immersivepetroleum (Forge 1.20.1)

Target: Immersive Petroleum 4.3.1. Gate: `immersivepetroleum` `[4.3,4.4)`.

## Control surface

Controls attach to any block entity registered in the `immersivepetroleum` namespace and use only
public Forge capabilities, never GUI packets or NBT writes.

- `immersivepetroleum.status` - block id / block entity type / custom name (read-only).
- `immersivepetroleum.energy` - stored / capacity from the Forge energy capability (read-only).
- `immersivepetroleum.tank.<i>` - fluid kind, amount and capacity (read-only).
- `immersivepetroleum.slot.<i>` - item slot contents. `SET_VALUE` / `SUBMIT` writes an item id
  (plus optional `count`) through `IItemHandlerModifiable`; `CLICK` clears the slot.

## GUI_UNSUPPORTED

- Any control that only exists as a menu widget (recipe selection, upgrade slots, side
  configuration) is not exposed: the target provides no public server-side setter for it.