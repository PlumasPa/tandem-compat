# Version matrix

One row per adapter module. Filled from the research subagent; leave rows out until the
corresponding module exists. See `docs/ADDING-A-COMPAT.md` for naming rules.

| Mod | Loader | MC version | Adapter version | Tandem core range | tandem-api | Target mod range | Status | Notes |
| --- | --- | --- | --- | --- | --- | --- | --- | --- |
| mekanism | neoforge | 1.21.1 | 0.1.0 | [0.1.0,1.0.0) | 1.0.0 | [10.7,11) | testing | Built 2026-12-07. Compiles against Mekanism 10.7.17.83 (ATM10 5.4). Controls: `mekanism.side.<side>`, `mekanism.side.<transmission>.<side>`, `mekanism.eject[.<side>]`, `mekanism.strict_input` via `ISideConfiguration`/`TileComponentConfig`. Build-verified only; no in-game run yet. |
| ae2 | neoforge | 1.21.1 | 0.1.0 | [0.1.0,1.0.0) | 1.0.0 | [19.2,20) | testing | Built 2026-12-07. Compiles against AE2 19.2.17 (ATM10 5.4). Controls: `ae2.filter.<n>`, `ae2.setting.<name>` (and `ae2.setting.<side>.<name>` on duplicate names) via `IPartHost`/`IConfigInvHost`/`IConfigurableObject`. Covers import/export/storage bus filters and part settings. Build-verified only; no in-game run yet. |
| recipe-jei | neoforge | 1.21.1 | 0.1.0 | [0.1.0,1.0.0) | 1.0.0 | [19,20) | testing | Built 2026-12-07 against JEI 19.25.1.332. `RecipeProvider` via `IModPlugin.onRuntimeAvailable`; public JEI API only, no `mezz.jei.common.Internal`. Client-only. |
| recipe-emi | neoforge | 1.21.1 | 0.1.0 | [0.1.0,1.0.0) | 1.0.0 | [1.1,2) | testing | Built 2026-12-07 against EMI 1.1.22. `RecipeProvider` via public EMI API. Client-only. |
| recipe-mekanism | neoforge | 1.21.1 | 0.1.0 | [0.1.0,1.0.0) | 1.0.0 | [10.7,11) | testing | Built 2026-12-07 against Mekanism 10.7.17.83. `RecipeProvider` via `ItemStackIngredient`/`getOutputDefinition`; server-side. |
| sophisticatedstorage | neoforge | 1.21.1 | 0.1.0 | [0.1.0,1.0.0) | 1.0.0 | [1.5,1.6) | testing | Built 2026-12-08 against Sophisticated Storage 1.21.1-1.5.16.1369 and Core 1.21.1-1.3.89.1239 (ATM10 5.4). Controls: `sophisticatedstorage.lock` (storage and controller); `controller.storages`/`.linked`/`.slots`/`.storage.<n>` (read-only); `upgrade.<slot>.enabled`; `upgrade.<slot>.filter.<n>`; `hopper.<slot>.pull.<side>` / `.push.<side>`; `hopper.<slot>.input_filter.<n>` / `.output_filter.<n>` via public `ILockable`/`IStorageWrapper`/`HopperUpgradeWrapper`/`ControllerBlockEntity`. No `ControllerContainer`/`Screen` exists, so the controller is reached through the core menu-less path `gui_snapshot {pos}` / `gui_act {pos}` (public BE only, server thread + distance/permission guard); `container_open` still returns `MENU_NOT_OPEN`. 1.5.16 has no public storage/controller priority API, so no priority control is exposed. Build-verified only; no in-game run yet. |
| sophisticatedbackpacks | neoforge | 1.21.1 | 0.1.0 | [0.1.0,1.0.0) | 1.0.0 | [3.25,3.26) | testing | Built 2026-12-08 against Sophisticated Backpacks 1.21.1-3.25.14.1410 and Core 1.21.1-1.3.89.1239 (ATM10 5.4). Controls: `upgrades.state` (always present; capacity/installed/menu slot count), `upgrade.<slot>.item` (read-only, includes empty slots), `upgrade.<slot>.enabled` (includes pickup), `upgrade.<slot>.filter.<n>` (pickup/deposit/etc.), `battery.<slot>.energy` (read-only FE) via public `IBackpackWrapper`/`UpgradeHandler`; works on placed `BackpackBlockEntity`, open `BackpackContainer` item menus, and the core menu-less `gui_snapshot {pos}` path. A `/setblock`-placed backpack has no contents UUID: `UpgradeHandler` reports 0 slots, the server menu contains only player slots, and the adapter reports `GUI_UNSUPPORTED` instead of fabricating slots/NBT. Moving upgrade items is menu-only (pre-install or use the backpack item menu). Battery charging is performed by the upgrade tick; the adapter does not invent FE. Build-verified only; no in-game run yet. |
| refinedstorage | neoforge | 1.21.1 | 0.1.0 | [0.1.0,1.0.0) | 1.0.0 | [2.0,2.1) | testing | Built 2026-12-08 against Refined Storage v2 2.0.0 (ATM10 5.4). Controls: `refinedstorage.grid.active`/`.resources`/`.autocraftable` (read-only), `grid.craft` (`item`,`amount`), `grid.sort_type`/`.sort_direction`/`.view_type`/`.synchronize`/`.resource_type` with the grid menu; `storage.insert_priority`/`.extract_priority`/`.access_mode`/`.filter_mode`/`.void_excess` and `storage.stored`/`.capacity` via public `StorageConfiguration`; `storage|importer|exporter|interface.filter.<n>` via menu `ResourceSlot`. Filters require the matching menu (no public BE filter reader); autocrafter priority is package-private and not exposed. Build-verified only; no in-game run yet. |

<!--
Status values: research | planned | wip | blocked | testing | released | template
Columns:
  Mod                  target mod key (for example mekanism)
  Loader               neoforge | forge | fabric
  MC version           target Minecraft version (for example 1.21.1)
  Adapter version      compat_adapter_version
  Tandem core range    tandem version range from neoforge.mods.toml
  tandem-api           compiled API version (major must match and minor must not exceed core)
  Target mod range     compat_target_mod_range
  Status               see above
  Notes                pack, machine coverage, blockers
-->
