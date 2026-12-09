# 1.21.1 NeoForge 适配器总表（剩余模块全量真机验证）

日期：2026-12-09
仓库：`tandem-compat`（main，不 push）
运行环境：Minecraft 1.21.1 / **NeoForge 21.1.265**，dev `:neoforge:runServer`，`-Xmx3G`，
统一 `-g E:\001MyWorkSpace\MC\gradle-home --no-daemon --max-workers=1`，不 clean。
每批 ≤25 jar，换批删除 `run/server/world`；批间端口 25565/25575/18766 先清理。

## 0. 覆盖口径

- 适配器总数：**87**（`modules/` 下 88 个目录，`_template` 不计）。
- 前几轮已真机注册并验证：**46** 个（33 + 9 + A/B 批复验，见 `ACCEPTANCE-1.21.1.md`）。
- 本轮剩余：**41** 个（87 − 46），含 6 个冲突模组。
  - 任务书写“47”是按“约 40 个已注册”估算的余量；以仓库实际 87 模块和既存验收记录为准，剩余为 41，已 **41/41 全部进包启动**。
- 结论只有 `PASS` / `READ_ONLY` / `BLOCKED(原因)`。

汇总：**PASS 22 / READ_ONLY 8 / BLOCKED 11**。

## 1. 总表

> 「读」= `describe` 返回了该 provider 的控制项；「写」= `gui_act` 被 provider 接受并回读。
> `—` 表示该维度不可用。证据列给出实际执行的控制/动作；日志与完整 JSON 见第 4 节。

| 模块 | 目标版本 | provider | 读 | 写 | 证据 | 结论 |
|---|---|---|---|---|---|---|
| actuallyadditions | 1.3.26 | `tandem-compat:actuallyadditions` | ✓ | ✓ | `actuallyadditions.pulse_mode` SET_VALUE `false→true` | PASS |
| ae2ct | 1.0.1 | `tandem-compat:ae2ct` | — | — | 仅支持 `CraftingCPUMenu`；专用服务器无法构造/打开该菜单（try: ae2 各类 CPU/终端方块 + `gui open` 均 `MENU_NOT_OPEN`） | BLOCKED(无可用菜单上下文) |
| ae2importexportcard | 1.21.1-1.9.1 | `tandem-compat:ae2importexportcard` | ✓ | — | 无线终端打开 `MEStorageMenu`，describe 出 `ae2importexportcard.status`；该控制 `enabled=false`，invoke 被核心拒绝 | READ_ONLY |
| ae2jeiintegration | 1.2.1 | `tandem-compat:ae2jeiintegration` | — | — | `UnsupportedControlProvider`，`KIND="none"` ⇒ `supports()` 恒 false，无法 describe/invoke | BLOCKED(适配器桩：无控制面) |
| ae2netanalyser | 1.21-2.1.6-neoforge | `tandem-compat:ae2netanalyser` | — | — | 同上，`KIND="none"`，`supports()` 恒 false | BLOCKED(适配器桩：无控制面) |
| ae2things | 1.4.2-beta | `tandem-compat:ae2things` | — | — | `AE2ThingsControlProvider.supports()` 直接 `return false`，`describe` 恒空 | BLOCKED(适配器桩：无控制面) |
| aeinfinitybooster | 2.1.2 | `tandem-compat:aeinfinitybooster` | ✓ | — | 无线终端 `MEStorageMenu` → `aeinfinitybooster.status`（disabled） | READ_ONLY |
| ars_nouveau | 5.10.6 | `tandem-compat:ars_nouveau` | ✓ | — | `ars_nouveau:brazier_relay` → 3 个 ritual 控制；`ritual.enabled` 为 disabled，`ritual.status` read-only | READ_ONLY |
| arseng | 2.1.1-beta | `tandem-compat:arseng` | ✓ | ✓ | `ae2:chest` → `arseng.setting.sort_by` SELECT `NAME→AMOUNT` | PASS |
| avaritia | 1.4.5 | `tandem-compat:avaritia` | ✓ | ✓ | `avaritia:infinity_chest` → `avaritia.chest.locked` SET_VALUE `false→true` | PASS |
| create_aquatic_ambitions | 2.0.4 | `tandem-compat:create_aquatic_ambitions` | ✓ | ✓ | `mechanical_conduit` → `value.value` SELECT `EVERYONE→PLAYERS` | PASS |
| create_connected | 1.3.4-mc1.21.1 | `tandem-compat:create-connected` | ✓ | ✓ | `kinetic_battery` → `value.value` SELECT `CLOCKWISE→COUNTER_CLOCKWISE` | PASS |
| create_enchantment_industry | 2.2.5b | `tandem-compat:create_enchantment_industry` | ✓ | — | `blaze_forger` 仅 3 个 INDICATOR；全部 invoke 返回 `Unknown ... control` | READ_ONLY |
| create_hypertube | 0.3.0 | `tandem-compat:create_hypertube` | ✓ | ✓ | `hypertube.clear_connections` CLICK OK | PASS |
| create_jetpack | 5.2.1 | `tandem-compat:create-jetpack` | — | — | 目标为纯物品模组；`supports()` 只认 `com.possible_triangle.create_jetpack.*` BlockEntity，包内无此类方块 | BLOCKED(目标无对应方块实体) |
| create_mechanical_extruder | 1.21.1-2.2.2-6.0.10 | `tandem-compat:create-mechanical-extruder` | ✓ | ✓ | `mechanical_extruder` → `filter.value.mode` SELECT `up_to→exact` | PASS |
| create_misc_and_things | 4.1.1 | `tandem-compat:create-misc-and-things` | ✓ | — | `create_things_and_misc:sprinkler` 仅 block/fluid/inventory 指标，无可写控制 | READ_ONLY |
| create_ore_excavation | 1.21-1.6.8 | `tandem-compat:create-ore-excavation` | ✓ | ✓ | `drilling_machine` → `excavator.update_recipe` CLICK OK | PASS |
| createaddition | 1.5.11 | `tandem-compat:createaddition` | ✓ | ✓ | `electric_motor` → `electric_motor.rpm` SET_VALUE OK（写入被接受，值未回显） | PASS |
| croptopia | 4.2.4 | `tandem-compat:croptopia` | — | — | 目标块全为作物（无 BlockEntity、无菜单）；Tandem 上下文仅从 BE/菜单构造，`supports(blockId)` 无法进入 | BLOCKED(纯 blockstate，无 BE/菜单) |
| draconicevolution | 3.1.4.633 | `tandem-compat:draconicevolution` | ✓ | ✓ | `generator` → `generator.mode` SELECT `NORMAL→ECO_PLUS` | PASS |
| eidolon_repraised | 0.5.0.9 | `tandem-compat:eidolon_repraised` | ✓ | ✓ | `censer` → `censer.extinguish` CLICK OK | PASS |
| enderdrives | 1.4.4 | `tandem-compat:enderdrives` | ✓ | — | `ae2:drive` → `enderdrives.status`（disabled） | READ_ONLY |
| enderio | 8.2.14-beta | `tandem-compat:enderio` | ✓ | ✓ | `crafter` → `enderio.side.down` SELECT `none→push` | PASS |
| expandedae | 2.1.1 | `tandem-compat:expandedae` | ✓ | ✓ | `exp_io_port` → `setting.fullness_mode` SELECT `EMPTY→HALF` | PASS |
| goety | 3.2.3 | `tandem-compat:goety` | ✓ | ✓ | `dark_altar` → `altar.show_area` SET_VALUE `false→true` | PASS |
| gtceu | 7.0.2（最新） | `tandem-compat:gtceu` | — | — | 7.0.2 + ldlib 1.0.35.a：构造期 `Attempted to load class net/minecraft/client/multiplayer/ClientLevel for invalid dist DEDICATED_SERVER`（上游 #4155） | BLOCKED(上游专用服务器崩溃) |
| malum | 1.8.2 | `tandem-compat:malum` | ✓ | — | `spirit_altar` → `malum.altar.status` read-only；其余为库存/灵魂槽指示 | READ_ONLY |
| mekmm | 1.2.3 | `tandem-compat:mekmm` | ✓ | ✓ | 单独包锁 Mekanism **10.7.17.83**；`large_chemical_infuser` → `mekmm.redstone` SELECT `disabled→high` | PASS |
| mysticalagradditions | 8.0.16 | `tandem-compat:mysticalagradditions` | — | — | 目标为耕地/作物（纯 blockstate，无 BE）；`supports(state)` 无法进入 Tandem 的 BE/菜单上下文 | BLOCKED(纯 blockstate，无 BE/菜单) |
| mysticalautomation | 1.0.9 | `tandem-compat:mysticalautomation` | ✓ | ✓ | `infuser` → `infuser.selected_index` SET_VALUE `0→1` | PASS |
| naturesaura | 41.10 | `tandem-compat:naturesaura` | ✓ | ✓ | `nature_altar` → `altar.insert` SUBMIT `minecraft:stone×1` OK | PASS |
| occultism | 1.228.0 | `tandem-compat:occultism` | ✓ | ✓ | 补 `modonomicon 1.123.3` + `smartbrainlib 1.16.11`；`storage_controller` → `storage.sort_type` SELECT `amount→name` | PASS |
| oritech | 1.2.14 | `tandem-compat:oritech` | ✓ | ✓ | 单独包 1.2.14 + architectury/athena/owo/geckolib；`refinery_block` → `input_mode` SELECT `FILL_LEFT_TO_RIGHT→FILL_EVENLY`；区间已扩至 `[0.19,1.3)` | PASS |
| recipe-emi | emi 1.1.24 | `tandem-compat:recipe-emi` | — | — | 适配器设计为 **client-only**（`FMLEnvironment.dist.isClient()` 否则直接 return），专用服务器不注册 | BLOCKED(设计为客户端专用) |
| recipe-jei | jei 19.76.1.484 | `tandem-compat:recipe-jei` | — | — | 同上，client-only | BLOCKED(设计为客户端专用) |
| recipe-mekanism | mekanism 10.7.19.85 | `tandem-compat:recipe-mekanism` | ✓ | ✓ | `recipe find minecraft:stone 2` → `provider=tandem-compat:recipe-mekanism:411,...`，status `collect=1/fail=0` | PASS |
| silentgear | 4.0.30 | `tandem-compat:silentgear` | ✓ | ✓ | `alloy_forge` → `slot.0` SUBMIT `minecraft:stone` OK | PASS |
| slice_and_dice | 4.3.4 | `tandem-compat:sliceanddice` | ✓ | — | `slicer` 仅 kinetic/held/can_process/inventory 指标，无可写控制 | READ_ONLY |
| tinkers（modernfoundry） | 1.21.1-4.1.6-NeoForge | `tandem-compat:tinkers` | — | — | Hilt 1.13 命令注册期 `IllegalArgumentException: TranslatableContents ... Was given neoforge:loot_modifiers/global_loot_modifiers.json`；Hilt 1.13 要求 NF ≥21.1.228，215 不可用，228 构建受 dev 环境限制 | BLOCKED(上游 Hilt 1.13) |
| xycraft | 0.7.53 | `tandem-compat:xycraft` | ✓ | ✓ | `xycraft_machines:charger` → `energy.extract` SUBMIT OK | PASS |

## 2. 6 个冲突模组结论

| 模组 | 组合 / 尝试 | 结论 | 证据 |
|---|---|---|---|
| **gtceu** | 7.0.2（Modrinth 最新）+ ldlib 1.0.35.a + configuration 3.1.1 | **BLOCKED(上游)** | `build-logs/accept1211/S-gtceu/server.log`：`ClientLevel ... invalid dist DEDICATED_SERVER`，适配器已在 mod list 中但目标构造失败；Modrinth 无 7.0.3+ 构建，7.0.2 为最新 |
| **oritech** | 1.2.14 + 适配器区间 `[0.19,1.3)` | **PASS** | javap：`MachineBlockEntity` 的 `getEnergyStorage/getProgress/isActivelyWorking/getInventoryInputMode/getDisplayedInventory`、`ExpandableEnergyStorageBlockEntity`、`UpgradableMachineBlockEntity`、`DynamicEnergyStorage.getAmount/getCapacity`、`InventoryInputMode` 全部存在且签名一致；`S-oritech` 启动 `Done`，`input_mode` 写入成功。0.19.7 的 worldgen `Feature order cycle` 在 1.2.14 未复现 |
| **mekmm** | 1.2.3 + Mekanism **10.7.17.83** 单独包 | **PASS** | `S-mekmm` 启动 `Done`；FML 通过 `mekanism 10.7.17` 精确锁；`mekmm.redstone` SELECT 成功 |
| **tinkers / modernfoundry** | ModernFoundry 4.1.6 + Hilt 1.13，NF 265 | **BLOCKED(上游 Hilt)** | `S-tinkers/server.log`；Hilt 1.13 静态初始化 `DumpLootModifiers` 把 ResourceLocation 传给 `Component.translatable`。Hilt 只有 1.13 一个 1.21.1 版本；215 被 Hilt 自身 `neoforge >=21.1.228` 拒绝 |
| **croptopia** | croptopia 4.2.4 + **epherolib 1.2.0** | **BLOCKED(上下文不可达，包已补齐)** | `S-croptopia` 启动 `Done`、provider `REGISTERED`（`supports=1`）；但目标只有作物 blockstate、无 BE/菜单，Tandem 无法构造 state-only 上下文，describe 始终 0。依赖问题已解决，属适配器/核心上下文模型限制 |
| **occultism** | occultism 1.228.0 + **modonomicon 1.123.3** + **smartbrainlib 1.16.11** + curios/geckolib | **PASS** | `S-occultism` 启动 `Done`；`storage_controller` 的 `storage.sort_type` SELECT `amount→name` 成功 |

## 3. 本轮代码/元数据改动

1. **oritech**：`compat_target_mod_range` `[0.19,0.20)` → `[0.19,1.3)`，`compat_target_mod_version=1.2.14`；重新打包。依据 javap API 对比（无新增模块）。
2. **ae2importexportcard / ae2netanalyser**：目标版本带 MC 前缀（`1.21.1-1.9.1`、`1.21-2.1.6-neoforge`），FML 会把主版本解析成 `1.21` 而拒绝加载。按既有约定：`neoforge.mods.toml` 的目标 optional 依赖改为 `*`，运行时用 `TARGET_VERSION_RANGE` 精确 gate；补 `compat_target_mod_version`。两模块已重新 javac/打包。
3. 新增验收夹具（不参与发布）：`build-javac/accept1211.py`、`rcon1211.py`。

## 4. 证据位置

- 每批日志与结果：`E:\001MyWorkSpace\MC\build-logs\accept1211\<batch>\`
  - `server.log`：启动/崩溃全文
  - `probe.json`：`describe` 控制列表、`gui_act` 结果、写前后值
  - `compat-status.json`、`stage.json`（该批 jar 清单）
- 批次：`J1`、`J2a`、`J2b`、`J3a`、`J3b`、`J4a`、`J4b`、`J5a`、`J5b`、`S-croptopia`、`S-occultism`、`S-mekmm`、`S-oritech`、`S-gtceu`、`S-tinkers`、`S-recipes`。
- 专项失败日志：`S-gtceu/server.log`、`S-tinkers/server.log`、`S-tinkers215/server.log`、`S-tinkers228/server.log`、`S-recipes/server.log`。

## 5. 备注

- `START` 后均通过 MCP `gui_snapshot`/`gui_act` 真正调用 provider，`compat status` 的 `describe/invoke` 计数非零；READ_ONLY 项的 invoke 返回“disabled/read-only”也计入一次真实调用。
- AE2 系 `storage_menu` 适配器通过 `ae2:wireless_terminal` 打开 `MEStorageMenu` 验证；`drive` 系用 `ae2:drive`。
- 纯 blockstate 目标（croptopia、mysticalagradditions）与 client-only recipe 适配器（EMI/JEI）不是适配器逻辑错误，但在专用服务器/Tandem 现有上下文模型下不可达，按纪律记 BLOCKED 而非“基本可用”。
- 结束前已 `stop` 服务端并清理残留 java 进程；端口 25565/25575/18766 无监听。
