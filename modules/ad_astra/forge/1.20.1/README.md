# tandem-compat-ad_astra (Forge 1.20.1)

Target: Ad Astra 1.15.21. Gate: `ad_astra` `[1.15,1.16)`.

## Control surface

All controls are capability-driven and attach to any block entity registered in the
`ad_astra` namespace.

- `ad_astra.status` - block id / block entity type (read-only).
- `ad_astra.energy` - stored / capacity from the Forge energy capability (read-only).
- `ad_astra.tank.<i>` - fluid tank contents (read-only).
- `ad_astra.slot.<i>` - item slot contents. `SET_VALUE` / `SUBMIT` writes an item id
  (+ optional `count`) through `IItemHandlerModifiable`; `CLICK` clears the slot.
- `ad_astra.lit` - machine lit / running flag, written with the public
  `MachineBlockEntity#setLit(boolean)`.

## GUI_UNSUPPORTED

- Recipe selection, side-configuration dropdowns and upgrade slots: Ad Astra exposes the
  machine's menu and NBT but no public server-side setters for those fields.