# tandem-compat-extreme_reactors (Forge 1.20.1)

Target: Tandem Compat - Extreme Reactors 2.0.84. Gate: `bigreactors` `[2.0,2.1)`.

This adapter is capability-driven. It attaches to block entities registered in the
`bigreactors` namespace and uses only public Forge capabilities.

## Control surface

- `extreme_reactors.status` - block id / block entity type / custom name (read-only).
- `extreme_reactors.energy` - stored / capacity (read-only).
- `extreme_reactors.tank.<i>` - fluid tank contents (read-only).
- `extreme_reactors.slot.<i>` - item slots; `SET_VALUE`/`SUBMIT` writes an item id (+ optional
  `count`) through `IItemHandlerModifiable`, `CLICK` clears the slot.

## GUI_UNSUPPORTED

- Recipe/logic selectors and upgrade slots exist only in the menu and have no public
  server-side setter, so they are not exposed.