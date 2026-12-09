# tandem-compat-silentgear (Forge 1.20.1)

Target: Silent Gear 3.6.8. Gate: `silentgear` `[3.6,3.7)`.

## Control surface

Controls attach to any block entity registered in the `silentgear` namespace and use only
public Forge capabilities, never GUI packets or NBT writes.

- `silentgear.status` - block id / block entity type / custom name (read-only).
- `silentgear.energy` - stored / capacity from the Forge energy capability (read-only).
- `silentgear.tank.<i>` - fluid kind, amount and capacity (read-only).
- `silentgear.slot.<i>` - item slot contents. `SET_VALUE` / `SUBMIT` writes an item id
  (plus optional `count`) through `IItemHandlerModifiable`; `CLICK` clears the slot.

## GUI_UNSUPPORTED

- Any control that only exists as a menu widget (recipe selection, upgrade slots, side
  configuration) is not exposed: the target provides no public server-side setter for it.