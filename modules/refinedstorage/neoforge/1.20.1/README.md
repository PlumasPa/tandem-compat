# tandem-compat-refinedstorage (NeoForge 1.20.1)

Target: Refined Storage 1.12.x. Gate: `refinedstorage` `[1.12,1.13)`.

## Compile inputs (`libs/`, compile-only, not committed)

- `refinedstorage-1.12.4.jar`

## Control surface

Uses the 1.x server-side `NetworkNode` API; no menu has to be open.

- `refinedstorage.node.active`, `.node.energy_usage` 鈥?network node state.
- `refinedstorage.redstone` 鈥?`IGNORE/HIGH/LOW`.
- `refinedstorage.grid.active`, `.sort_type`, `.sort_direction`, `.view_type`,
  `.search_box_mode`, `.size` 鈥?grid display settings.
- `refinedstorage.storage.priority`, `.access_type`, `.filter_mode`, `.stored`.
- `refinedstorage.compare`, `refinedstorage.filter_mode`, `refinedstorage.resource_type`
  鈥?shared node configuration.
- `refinedstorage.filter.<n>` 鈥?importer/exporter item filter.
- `refinedstorage.storage.filter.<n>` 鈥?storage block filter.
- `refinedstorage.interface.import.<n>` / `.export.<n>` 鈥?interface filters.

## GUI_UNSUPPORTED

- **Starting an autocrafting task for an arbitrary item.** `ICraftingManager` in 1.12.x
  only lists/tracks tasks; there is no public "craft X" entry point.
- **Crafting monitor job cancellation.** No public block-entity mutator.
- **Security card management.** Permission edits require the security manager menu.
