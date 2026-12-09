# tandem-compat-hostilenetworks (Forge 1.20.1)

Target: Hostile Neural Networks 5.3.3. Gate: `hostilenetworks` `[5.3,5.4)`.

## Control surface

Controls attach to any block entity registered in the `hostilenetworks` namespace and use only
public Forge capabilities, never GUI packets or NBT writes.

- `hostilenetworks.status` - block id / block entity type / custom name (read-only).
- `hostilenetworks.energy` - stored / capacity from the Forge energy capability (read-only).
- `hostilenetworks.tank.<i>` - fluid kind, amount and capacity (read-only).
- `hostilenetworks.slot.<i>` - item slot contents. `SET_VALUE` / `SUBMIT` writes an item id
  (plus optional `count`) through `IItemHandlerModifiable`; `CLICK` clears the slot.

## GUI_UNSUPPORTED

- Any control that only exists as a menu widget (recipe selection, upgrade slots, side
  configuration) is not exposed: the target provides no public server-side setter for it.