# tandem-compat-sophisticatedstorage (Forge 1.20.1)

Target: Sophisticated Storage 1.5.x. Gate: `sophisticatedstorage` `[1.5,1.6)`.

## Compile inputs (`libs/`, compile-only, not committed)

- `sophisticatedstorage-1.20.1-1.5.28.2262.jar`
- `sophisticatedcore-1.20.1-1.5.44.2519.jar`

Runtime dependency: Sophisticated Core 1.5.43+.

## Control surface

- `sophisticatedstorage.lock` — contents lock.
- `sophisticatedstorage.upgrade.<slot>.enabled` — toggle upgrade.
- `sophisticatedstorage.upgrade.<slot>.filter.<n>` — contents filter.
- `sophisticatedstorage.hopper.<slot>.pull.<side>` / `.push.<side>`.
- `sophisticatedstorage.hopper.<slot>.input_filter.<n>` / `.output_filter.<n>`.
- `sophisticatedstorage.controller.storages`, `.linked`, `.slots`,
  `.storage.<n>` — controller summary (read-only).

## GUI_UNSUPPORTED

- **Storage priority.** 1.5.x exposes no public priority setter for storage blocks or the
  controller.
- **Inserting/removing upgrades.** Upgrade slots are moved through the storage menu; the
  adapter reads and toggles existing upgrades only.
