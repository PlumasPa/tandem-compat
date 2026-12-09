# tandem-compat-extreme_reactors (Forge 1.20.1)

Target: Tandem Compat - Extreme Reactors 2.0.84. Gate: `bigreactors` `[2.0,2.1)`.

This adapter is capability-driven. It attaches to block entities registered in the
`bigreactors` namespace and uses only public Forge capabilities.

## Control surface

- `bigreactors.status` - block id / block entity type / custom name (read-only).
- `bigreactors.energy` - stored / capacity (read-only).
- `bigreactors.tank.<i>` - fluid tank contents (read-only).
- `bigreactors.slot.<i>` - item slots; `SET_VALUE`/`SUBMIT` writes an item id (+ optional
  `count`) through `IItemHandlerModifiable`, `CLICK` clears the slot.

## GUI_UNSUPPORTED

- Recipe/logic selectors and upgrade slots exist only in the menu and have no public
  server-side setter, so they are not exposed.