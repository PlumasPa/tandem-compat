# tandem-compat-tinkers (Forge 1.20.1)

Target: Tandem Compat - Tinkers' Construct 3.12.1. Gate: `tconstruct` `[3.12,3.13)`.

This adapter is capability-driven. It attaches to block entities registered in the
`tconstruct` namespace and uses only public Forge capabilities.

## Control surface

- `tconstruct.status` - block id / block entity type / custom name (read-only).
- `tconstruct.energy` - stored / capacity (read-only).
- `tconstruct.tank.<i>` - fluid tank contents (read-only).
- `tconstruct.slot.<i>` - item slots; `SET_VALUE`/`SUBMIT` writes an item id (+ optional
  `count`) through `IItemHandlerModifiable`, `CLICK` clears the slot.

## GUI_UNSUPPORTED

- Recipe/logic selectors and upgrade slots exist only in the menu and have no public
  server-side setter, so they are not exposed.