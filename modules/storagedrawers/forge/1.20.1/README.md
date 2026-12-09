# tandem-compat-storagedrawers (Forge 1.20.1)

Target: Storage Drawers 12.x. Gate: `storagedrawers` `[12.0,13.0)`.

## Compile inputs (`libs/`, compile-only, not committed)

- `StorageDrawers-forge-1.20.1-12.15.1.jar`

## Control surface

- `storagedrawers.lock.empty`, `.lock.populated`.
- `storagedrawers.priority` — insertion priority.
- `storagedrawers.void`, `.seal`, `.conceal`, `.show_quantity`.
- `storagedrawers.upgrade.add`, `.upgrade.remove` — public `UpgradeData`.
- `storagedrawers.extract` — pull an item through the controller repository or the
  attached drawer group.

## GUI_UNSUPPORTED

- **Inserting items into a drawer.** The public drawer API exposes extraction and stored
  prototypes but no item-insertion setter; insertion stays with the item handler/GUI.
- **Controller-wide attribute changes without a player context.** Group control is read
  through the AI player, as the API requires.
