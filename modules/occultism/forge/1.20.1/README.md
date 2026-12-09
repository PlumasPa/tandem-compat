# tandem-compat-occultism (Forge 1.20.1)

Target: Occultism 1.158.0. Gate: `occultism` `[1.0,2.0)`.

## Compile inputs (`libs/`, compile-only, not committed)

- `occultism-1.20.1-1.158.0.jar`
- `geckolib-forge-1.20.1-4.8.6.jar` (required supertype)

Runtime dependencies: GeckoLib, Modonomicon, Curios, SmartBrainLib (declared by Occultism).

## Control surface

- `occultism.storage.sort_type` — `SortType` (`AMOUNT`, `NAME`, `MOD`).
- `occultism.storage.sort_direction` — `SortDirection` (`DOWN`, `UP`).
- `occultism.storage.max_slots` — controller slot capacity (`setMaxSlots`).
- `occultism.storage.used_slots` — read-only used slots.
- `occultism.storage.order_stack` — read-only insertion order stack.

## GUI_UNSUPPORTED

- **Search text and scroll position.** They are client-only fields on the storage controller
  screen/container in 1.158.0; the tile itself keeps no search string.
- **Stabilizer range.** `findValidStabilizers()` scans placed `storage_stabilizer_*` blocks; there
  is no settable range value on the controller.
- **Item insertion/extraction.** All item movement goes through the storage menu
  (`StorageControllerContainer`); there is no server-side public transfer method that validates a
  remote actor's cursor.
