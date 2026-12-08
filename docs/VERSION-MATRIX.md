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
| farmersdelight | neoforge | 1.21.1 | 0.1.0 | [0.1.0,1.0.0) | 1.0.0 | [1.2,1.3) | testing | Built 2026-12-08 against Farmer's Delight 1.21.1-1.2.9 (ATM10). Cooking pot menu: `cookingpot.slot.<n>` (roles input/meal/container/output), `.heated`, `.progress` (menu only), `.recipe` (`getRecipeUsed`), `.meal`, `.container`. Cutting board (menu-less BE): `.stored`/`.empty`/`.carving`, and `put` (`item=<id>`, moves one real item from the AI inventory), `take`, `cut` (held tool through public `processStoredItemUsingTool`). Cooking/serving itself is automatic or a normal slot action. Build-verified only; no in-game run yet. |
| croptopia | neoforge | 1.21.1 | 0.1.0 | [0.1.0,1.0.0) | 1.0.0 | [4.0,5.0) | testing | **NO_GUI.** Croptopia has no block entity or container menu; crops, food, placement and recipes are normal world/`RecipeManager` behaviour, so the adapter exposes only a read-only `croptopia.status` (`NO_GUI`) plus item/block registry counts and fabricates no slots or buttons. No target jar is referenced or required. Build-verified only; no in-game run yet. |
| mysticalagradditions | neoforge | 1.21.1 | 0.1.0 | [0.1.0,1.0.0) | 1.0.0 | [8.0,9.0) | testing | **NO_GUI.** Mystical Agradditions adds crops/essences/items and datapack recipes but no block entity or menu. The adapter exposes `mysticalagradditions.status` (`NO_GUI`) and registry counts only; no fabricated controls. Build-verified only; no in-game run yet. |
| mysticalagriculture | neoforge | 1.21.1 | 0.1.0 | [0.1.0,1.0.0) | 1.0.0 | [8.0,9.0) | testing | Built 2026-12-08 against Mystical Agriculture 1.21.1-8.0.20 + Cucumber 8.0.15. Reprocessor/essence furnace/harvester/soul extractor: progress, operation time, fuel, energy, inventory and upgrade slots (read-only). Infusion/awakening altars: active/pedestal count, inventory, essences, and a guarded `activate` button via public `IActivatable`. Enchanter/tinkering table inventories. No NBT writes. Build-verified only; no in-game run yet. |
| silentgear | neoforge | 1.21.1 | 0.1.0 | [0.1.0,1.0.0) | 1.0.0 | [4.0,4.1) | testing | Built 2026-12-08 against Silent Gear 1.21.1-4.0.30 + Silent Lib 10.5.1. Machine slots for `SgContainerBlockEntity` (alloy maker/charger/grader/metal press/salvager), settable through public `canPlaceItem`/`setItem`; read-only gear state from public components (`gear_type`, `durability`, `materials`, `grade`, `part_type`, `traits`) and stone-anvil item. Machine-specific indicators: alloy maker layout/hint, charger chargeable, grader gradeable/catalyst tier, salvager input. No NBT writes. Build-verified only; no in-game run yet. |
| apotheosis | neoforge | 1.21.1 | 0.1.0 | [0.1.0,1.0.0) | 1.0.0 | [8.4,8.5) | testing | Built 2026-12-08 against Apotheosis 1.21.1-8.4.1 + Placebo 9.9.1 + Apothic Attributes 2.9.0. Augmenting table inventory plus `upgrade.<i>`/`reroll.<i>` menu buttons (`index<<1 \| flag`); reforging inventory + rarity/materials/sigils (read-only; reforge is the result-slot action); salvaging inventory + `salvage_all`; gem cutting readiness + `cut`. All actions go through public `clickMenuButton`. Build-verified only; no in-game run yet. |
| apothic_enchanting | neoforge | 1.21.1 | 0.1.0 | [0.1.0,1.0.0) | 1.0.0 | [1.5,1.6) | testing | Built 2026-12-08 against Apothic Enchanting 1.21.1-1.5.0 + Placebo 9.9.1 + Apothic Attributes 2.9.0. Enchanting table stats (`eterna`/`quanta`/`arcana`/`clues`/`stable`/`treasure`) from public `EnchantmentTableStats`; `table.enchant.<0..2>` applies an offer via `ApothEnchantmentMenu.clickMenuButton`; enchantment libraries expose `library.enchants`/`points.<enchantment>`; filtering shelves expose `shelf.book.<n>`. Build-verified only; no in-game run yet. |
| apothic_spawners | neoforge | 1.21.1 | 0.1.0 | [0.1.0,1.0.0) | 1.0.0 | [1.3,1.4) | testing | Built 2026-12-08 against Apothic Spawners 1.21.1-1.3.2 + Placebo 9.9.1. Menu-less spawner block entity; every registered public `SpawnerStat` becomes `apothic_spawners.stat.<path>` (boolean toggles, numeric set) and `apothic_spawners.modified` reports deviation from vanilla. Values are written through `SpawnerStat.setValue`, never NBT. Build-verified only; no in-game run yet. |
| projecte | neoforge | 1.21.1 | 0.1.0 | [0.1.0,1.0.0) | 1.0.0 | [1.1,1.2) | testing | Built 2026-12-08 against ProjectE 1.21.1-PE1.1.0. Transmutation tablet (hand-held menu): `transmutation.emc`, `.knowledge`, `.full_knowledge`, `.filter` (public `updateFilter`) and `.page.next`/`.previous`; condenser: EMC/required/progress/lock + input/output slots; collector/relay: EMC/goal/charge/fuel/bonus + inputs; DM/RM furnace: EMC/lit/burn/cook + input/fuel/output; alchemical chest inventory. All values are read from public container/block-entity APIs; item/EMC-consuming actions stay normal slot actions. Menu-only guard avoids a bogus distance check for hand-held tablets. Build-verified only; no in-game run yet. |

### 1.21.1 NeoForge misc batch — scope and NO_GUI notes

This batch implements the group-E agriculture/equipment/enchanting items that have an audited
1.21.1 NeoForge artifact: `FARMERSDELIGHT`, `CROPTOPIA`, `MYST_AGRADD`, `MYST_AGRI`,
`SILENTGEAR`, `APOTHEOSIS`, `APOTHIC_ENCHANTING`, `APOTHIC_SPAWNERS` (the spawner companion split
out of Apotheosis 8.x) and `PROJECTE`.

- `CROPTOPIA` and `MYST_AGRADD` are explicitly **NO_GUI**. They have no block entity or container
  menu; the provider exposes a read-only `status=NO_GUI` indicator and registry counts. Their
  crafting/smelting/custom recipes remain authoritative in core's vanilla `RecipeManager`, and
  placement/harvesting remain ordinary world actions. No buttons or slots are fabricated.
- `SILENTGEAR` is not NO_GUI in practice: 4.0.x has real alloy-maker/charger/grader/press/salvager
  block entities and menus. The adapter exposes their slots plus public gear component state.
- `NEOTINKERS` is **not** included: official Tinkers is UNSUPPORTED on 1.21.1, and the public
  third-party artifact found during this batch declares `modId=modernfoundry` with a different
  class namespace (`modernmods.modernfoundry`), so it cannot be mounted as the documented
  `neotinkers` target without a separate audited adapter.
- `AVARITIA`, `THERMAL_*`, `BOTANIA`, `BLOOD`, `NUCLEARCRAFT` and official `TINKERS` stay
  UNSUPPORTED for 1.21.1 NeoForge per §3.6; no module is emitted for them in this batch.
- Hand-held ProjectE menus (transmutation tablet) use a menu-only guard: there is no block
  position to range-check, so the guard validates thread, live non-spectator actor, dimension and
  menu identity instead of inventing a distance.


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
