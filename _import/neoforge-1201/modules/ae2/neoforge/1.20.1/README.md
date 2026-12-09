# tandem-compat-ae2 (NeoForge 1.20.1)

Target: Applied Energistics 2 15.3.x. Gate: `ae2` `[15.3,15.4)`.

## Compile inputs (`libs/`, compile-only, not committed)

- `appliedenergistics2-forge-15.3.6.jar`

Runtime dependency: GuideME 20.1.x.

## Control surface

Parts on a cable bus (`IPartHost`) plus the 1.20.1 interface and drive blocks:

- `ae2.filter.<n>` 鈥?part filter (`IConfigInvHost#getConfig`); value is an item id,
  `arguments.action=add|clear`.
- `ae2.setting.<name>` / `ae2.setting.<side>.<name>` 鈥?part enum settings from
  `IConfigManager` (redstone mode, fuzzy mode, access, ...).
- `ae2.interface.filter.<n>` 鈥?interface config slots.
- `ae2.interface.setting.<name>` 鈥?interface settings.
- `ae2.interface.priority` 鈥?interface priority.
- `ae2.drive.status`, `ae2.drive.cell.<n>` 鈥?drive power/cell state (read-only).

## GUI_UNSUPPORTED

- **Editing drive cell contents.** `IChestOrDrive` exposes status and cell inventories
  but no public server-side insert/extract mutator.
- **Crafting CPU / crafting job control.** No public API to submit or cancel a crafting
  request from a block entity.
- **Part add/remove.** Requires the in-world cable interaction or the part item context.
