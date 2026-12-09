# tandem-compat-rftoolsstorage (Forge 1.20.1)

Target: RFTools Storage 5.0.6. Gate: `rftoolsstorage` `[5.0,6.0)`.

## Compile inputs (`libs/`, compile-only, not committed)

- `rftoolsstorage-1.20-5.0.6.jar`
- `rftoolsbase-1.20-5.0.9.jar`
- `mcjtylib-1.20-8.0.12.jar`

## Control surface

`ModularStorageTileEntity` exposes its GUI state through public getters/setters.

- `rftoolsstorage.storage.filter` — name filter.
- `rftoolsstorage.storage.view_mode` — view preset string.
- `rftoolsstorage.storage.sort_mode` — sort preset string.
- `rftoolsstorage.storage.group_mode` — group mode toggle.
- `rftoolsstorage.storage.locked` — storage lock.
- `rftoolsstorage.storage.num_stacks`, `.max_size`, `.version` — read-only summary.

## GUI_UNSUPPORTED

- **Storage scanner radius.** `StorageScannerTileEntity.VALUE_RADIUS` is a McJtyLib `Value`
  binding consumed by the GUI; 5.0.6 has no plain `setRadius(int)` server method.
- **Storage scanner filter/sort.** The scanner only exposes scan/count/inject operations; search,
  view and sort state live in the container.
- **Crafting manager grid.** `CraftingManagerTileEntity` and `craft(Player, ...)` require a
  live player/menu cursor; there is no GUI-free crafting control.
