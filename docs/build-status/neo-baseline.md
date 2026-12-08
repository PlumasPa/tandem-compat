# 编译基准与运行时声明解耦 — 结果

- 日期：2026-12-08
- 基线 commit：`b4f690a`（工作区改动未 push）
- 规则：`compat_neo_baseline = max(目标模组 mods.toml 声明的 NeoForge 下限, 21.1.215)`；
  实际可用 SDK 只有 215 与 265，因此高于 215 的模块统一用 **21.1.265** 编译。
- 运行时声明：**所有适配器**的 `neoforge.mods.toml` 固定 `neoforge` 依赖为 `[21.1.215,21.2)`，
  与编译基线无关。依据见 `docs/NEOFORGE-API-AUDIT.md`（直接引用的 15 个 API 类 215↔265 无差异）。

## 各模块基线

| 模块 | 目标模组 | 目标声明下限 | compat_neo_baseline | 编译 SDK | 重编结果 |
|---|---|---|---|---|---|
| `actuallyadditions` | `actuallyadditions` | 21.1 | 21.1.215 | 21.1.215 | 沿用既有 215 编译 |
| `advanced_ae` | `advanced_ae` | 21.1.203 | 21.1.215 | 21.1.215 | 沿用既有 215 编译 |
| `ae2` | `ae2` | 21.1.169 | 21.1.215 | 21.1.215 | 沿用既有 215 编译 |
| `ae2additions` | `ae2additions` | 21.1.169 | 21.1.215 | 21.1.215 | 沿用既有 215 编译 |
| `ae2ct` | `ae2ct` | 21.1.169 | 21.1.215 | 21.1.215 | 沿用既有 215 编译 |
| `ae2importexportcard` | `ae2importexportcard` | 21.1.169 | 21.1.215 | 21.1.215 | 沿用既有 215 编译 |
| `ae2jeiintegration` | `ae2jeiintegration` | 21.1.238 | 21.1.265 | 21.1.265 | OK (7 classes) |
| `ae2netanalyser` | `ae2netanalyser` | 21.1.169 | 21.1.215 | 21.1.215 | 沿用既有 215 编译 |
| `ae2things` | `ae2things` | 21.1.169 | 21.1.215 | 21.1.215 | 沿用既有 215 编译 |
| `ae2wtlib` | `ae2wtlib` | 21.1.169 | 21.1.215 | 21.1.215 | 沿用既有 215 编译 |
| `aeinfinitybooster` | `aeinfinitybooster` | 21.1.169 | 21.1.215 | 21.1.215 | 沿用既有 215 编译 |
| `apotheosis` | `apotheosis` | 21.1.235 | 21.1.265 | 21.1.265 | OK (6 classes) |
| `apothic_enchanting` | `apothic_enchanting` | 21.1.235 | 21.1.265 | 21.1.265 | OK (6 classes) |
| `apothic_spawners` | `apothic_spawners` | 21.1.187 | 21.1.215 | 21.1.215 | 沿用既有 215 编译 |
| `appflux` | `appflux` | 21.1.169 | 21.1.215 | 21.1.215 | 沿用既有 215 编译 |
| `appmek` | `appmek` | 21.1.194 | 21.1.215 | 21.1.215 | 沿用既有 215 编译 |
| `ars_nouveau` | `ars_nouveau` | 21.1.150 | 21.1.215 | 21.1.215 | 沿用既有 215 编译 |
| `arseng` | `arseng` | 21.1.169 | 21.1.215 | 21.1.215 | 沿用既有 215 编译 |
| `avaritia` | `avaritia` | 21 | 21.1.215 | 21.1.215 | 沿用既有 215 编译 |
| `bigreactors` | `bigreactors` | 21.1.152 | 21.1.215 | 21.1.215 | 沿用既有 215 编译 |
| `create` | `create` | 21.1.219 | 21.1.265 | 21.1.265 | OK (8 classes) |
| `create_aquatic_ambitions` | `create_aquatic_ambitions` | 21.1.219 | 21.1.265 | 21.1.265 | OK (8 classes) |
| `create_central_kitchen` | `create_central_kitchen` | 21.1.219 | 21.1.265 | 21.1.265 | OK (8 classes) |
| `create_connected` | `create_connected` | 21.1.219 | 21.1.265 | 21.1.265 | OK (8 classes) |
| `create_diesel_generators` | `createdieselgenerators` | 21.1.219 | 21.1.265 | 21.1.265 | OK (8 classes) |
| `create_dragons_plus` | `create_dragons_plus` | 21.1.219 | 21.1.265 | 21.1.265 | OK (8 classes) |
| `create_enchantment_industry` | `create_enchantment_industry` | 21.1.219 | 21.1.265 | 21.1.265 | OK (8 classes) |
| `create_hypertube` | `create_hypertube` | 21.1.219 | 21.1.265 | 21.1.265 | OK (8 classes) |
| `create_jetpack` | `create_jetpack` | 21.1.219 | 21.1.265 | 21.1.265 | OK (8 classes) |
| `create_mechanical_extruder` | `create_mechanical_extruder` | 21.1.219 | 21.1.265 | 21.1.265 | OK (8 classes) |
| `create_misc_and_things` | `create_things_and_misc` | 21.1.219 | 21.1.265 | 21.1.265 | OK (8 classes) |
| `create_new_age` | `create_new_age` | 21.1.219 | 21.1.265 | 21.1.265 | OK (8 classes) |
| `create_ore_excavation` | `createoreexcavation` | 21.1.219 | 21.1.265 | 21.1.265 | OK (8 classes) |
| `createaddition` | `createaddition` | 21.1.219 | 21.1.265 | 21.1.265 | OK (8 classes) |
| `croptopia` | `croptopia` | （无声明） | 21.1.215 | 21.1.215 | 沿用既有 215 编译 |
| `draconicevolution` | `draconicevolution` | 21.1.72 | 21.1.215 | 21.1.215 | 沿用既有 215 编译 |
| `eidolon_repraised` | `eidolon_repraised` | （无声明） | 21.1.215 | 21.1.215 | 沿用既有 215 编译 |
| `enderdrives` | `enderdrives` | 21.1.169 | 21.1.215 | 21.1.215 | 沿用既有 215 编译 |
| `enderio` | `enderio` | （无声明） | 21.1.215 | 21.1.215 | 沿用既有 215 编译 |
| `entangled` | `entangled` | （无声明） | 21.1.215 | 21.1.215 | 沿用既有 215 编译 |
| `expandedae` | `expandedae` | 21.1.169 | 21.1.215 | 21.1.215 | 沿用既有 215 编译 |
| `extendedae` | `extendedae` | 21.1.169 | 21.1.215 | 21.1.215 | 沿用既有 215 编译 |
| `farmersdelight` | `farmersdelight` | （无声明） | 21.1.215 | 21.1.215 | 沿用既有 215 编译 |
| `fluxnetworks` | `fluxnetworks` | 21.1.0 | 21.1.215 | 21.1.215 | 沿用既有 215 编译 |
| `functionalstorage` | `functionalstorage` | 21.0 | 21.1.215 | 21.1.215 | 沿用既有 215 编译 |
| `generatorgalore` | `generatorgalore` | （无声明） | 21.1.215 | 21.1.215 | 沿用既有 215 编译 |
| `goety` | `goety` | （无声明） | 21.1.215 | 21.1.215 | 沿用既有 215 编译 |
| `gtceu` | `gtceu` | 21.1.1 | 21.1.215 | 21.1.215 | 沿用既有 215 编译 |
| `hostilenetworks` | `hostilenetworks` | 21.1.187 | 21.1.215 | 21.1.215 | 沿用既有 215 编译 |
| `immeng` | `immeng` | 21.1.169 | 21.1.215 | 21.1.215 | 沿用既有 215 编译 |
| `immersiveengineering` | `immersiveengineering` | 21.1.164 | 21.1.215 | 21.1.215 | 沿用既有 215 编译 |
| `industrialforegoing` | `industrialforegoing` | 21.0 | 21.1.215 | 21.1.215 | 沿用既有 215 编译 |
| `justdirethings` | `justdirethings` | 21.0.138 | 21.1.215 | 21.1.215 | 沿用既有 215 编译 |
| `laserio` | `laserio` | 21.0 | 21.1.215 | 21.1.215 | 沿用既有 215 编译 |
| `malum` | `malum` | （无声明） | 21.1.215 | 21.1.215 | 沿用既有 215 编译 |
| `megacells` | `megacells` | 21.1.169 | 21.1.215 | 21.1.215 | 沿用既有 215 编译 |
| `mekanism` | `mekanism` | 21.1.194 | 21.1.215 | 21.1.215 | 沿用既有 215 编译 |
| `mekanismgenerators` | `mekanismgenerators` | 21.1.194 | 21.1.215 | 21.1.215 | 沿用既有 215 编译 |
| `mekmm` | `mekmm` | 21.1.194 | 21.1.215 | 21.1.215 | 沿用既有 215 编译 |
| `merequester` | `merequester` | 21.1.169 | 21.1.215 | 21.1.215 | 沿用既有 215 编译 |
| `modernindustrialization` | `modern_industrialization` | 21.1.238 | 21.1.265 | 21.1.265 | OK (6 classes) |
| `mysticalagradditions` | `mysticalagradditions` | （无声明） | 21.1.215 | 21.1.215 | 沿用既有 215 编译 |
| `mysticalagriculture` | `mysticalagriculture` | （无声明） | 21.1.215 | 21.1.215 | 沿用既有 215 编译 |
| `mysticalautomation` | `mysticalautomation` | （无声明） | 21.1.215 | 21.1.215 | 沿用既有 215 编译 |
| `naturesaura` | `naturesaura` | 21.1.0 | 21.1.215 | 21.1.215 | 沿用既有 215 编译 |
| `nuclearcraft` | `nuclearcraft` | 21.1.264 | 21.1.265 | 21.1.265 | OK (6 classes) |
| `occultism` | `occultism` | 21.1.150 | 21.1.215 | 21.1.215 | 沿用既有 215 编译 |
| `oritech` | `oritech` | 21.1.200 | 21.1.215 | 21.1.215 | 沿用既有 215 编译 |
| `pipez` | `pipez` | （无声明） | 21.1.215 | 21.1.215 | 沿用既有 215 编译 |
| `pneumaticcraft` | `pneumaticcraft` | 21.1.181 | 21.1.215 | 21.1.215 | 沿用既有 215 编译 |
| `powah` | `powah` | 21.1.1 | 21.1.215 | 21.1.215 | 沿用既有 215 编译 |
| `productivebees` | `productivebees` | 21.1.214 | 21.1.215 | 21.1.215 | 沿用既有 215 编译 |
| `projecte` | `projecte` | 21.1.119 | 21.1.215 | 21.1.215 | 沿用既有 215 编译 |
| `recipe-emi` | `emi` | （无声明） | 21.1.215 | 21.1.215 | 沿用既有 215 编译 |
| `recipe-jei` | `jei` | 21.1.238 | 21.1.265 | 21.1.265 | OK (5 classes) |
| `recipe-mekanism` | `mekanism` | 21.1.194 | 21.1.215 | 21.1.215 | 沿用既有 215 编译 |
| `refinedstorage` | `refinedstorage` | 21.1.181 | 21.1.215 | 21.1.215 | 沿用既有 215 编译 |
| `rftoolsstorage` | `rftoolsstorage` | 21.0 | 21.1.215 | 21.1.215 | 沿用既有 215 编译 |
| `silentgear` | `silentgear` | 21 | 21.1.215 | 21.1.215 | 沿用既有 215 编译 |
| `slice_and_dice` | `sliceanddice` | 21.1.219 | 21.1.265 | 21.1.265 | OK (8 classes) |
| `sophisticatedbackpacks` | `sophisticatedbackpacks` | 21.1.229 | 21.1.265 | 21.1.265 | OK (7 classes) |
| `sophisticatedstorage` | `sophisticatedstorage` | 21.1.229 | 21.1.265 | 21.1.265 | OK (7 classes) |
| `soulplied_energistics` | `soulplied_energistics` | 21.1.169 | 21.1.215 | 21.1.215 | 沿用既有 215 编译 |
| `storagedrawers` | `storagedrawers` | 21.0.0 | 21.1.215 | 21.1.215 | 沿用既有 215 编译 |
| `tinkers` | `modernfoundry` | 21.1.228 | 21.1.265 | 21.1.265 | OK (6 classes) |
| `xnet` | `xnet` | 21.0 | 21.1.215 | 21.1.215 | 沿用既有 215 编译 |
| `xycraft` | `xycraft_machines` | 21.0.160 | 21.1.215 | 21.1.215 | 沿用既有 215 编译 |

汇总：**63 个模块保持 215，24 个模块抬到 265；重编 OK 24 / FAIL 0。**

## 抬基线的 24 个模块及原因

| 模块 | 目标声明 | 原因 |
|---|---|---|
| `ae2jeiintegration` | 21.1.238 | 目标模组声明 >=21.1.238 |
| `apotheosis` | 21.1.235 | 目标模组声明 >=21.1.235 |
| `apothic_enchanting` | 21.1.235 | 目标模组声明 >=21.1.235 |
| `create` | 21.1.219 | Create 系/目标模组声明 >=21.1.219 |
| `create_aquatic_ambitions` | 21.1.219 | Create 系/目标模组声明 >=21.1.219 |
| `create_central_kitchen` | 21.1.219 | Create 系/目标模组声明 >=21.1.219 |
| `create_connected` | 21.1.219 | Create 系/目标模组声明 >=21.1.219 |
| `create_diesel_generators` | 21.1.219 | Create 系/目标模组声明 >=21.1.219 |
| `create_dragons_plus` | 21.1.219 | Create 系/目标模组声明 >=21.1.219 |
| `create_enchantment_industry` | 21.1.219 | Create 系/目标模组声明 >=21.1.219 |
| `create_hypertube` | 21.1.219 | Create 系/目标模组声明 >=21.1.219 |
| `create_jetpack` | 21.1.219 | Create 系/目标模组声明 >=21.1.219 |
| `create_mechanical_extruder` | 21.1.219 | Create 系/目标模组声明 >=21.1.219 |
| `create_misc_and_things` | 21.1.219 | Create 系/目标模组声明 >=21.1.219 |
| `create_new_age` | 21.1.219 | Create 系/目标模组声明 >=21.1.219 |
| `create_ore_excavation` | 21.1.219 | Create 系/目标模组声明 >=21.1.219 |
| `createaddition` | 21.1.219 | Create 系/目标模组声明 >=21.1.219 |
| `modernindustrialization` | 21.1.238 | 目标模组声明 >=21.1.238 |
| `nuclearcraft` | 21.1.264 | nuclearcraft 声明 >=21.1.264 |
| `recipe-jei` | 21.1.238 | 目标模组声明 >=21.1.238 |
| `slice_and_dice` | 21.1.219 | Create 系/目标模组声明 >=21.1.219 |
| `sophisticatedbackpacks` | 21.1.229 | 目标模组声明 >=21.1.229 |
| `sophisticatedstorage` | 21.1.229 | 目标模组声明 >=21.1.229 |
| `tinkers` | 21.1.228 | tinkers 声明 >=21.1.228 |

## 目标模组版本范围修正（6 处）

| 模块 | 旧范围 | 新范围 | 依据 |
|---|---|---|---|
| `ae2ct` | `[1.21,1.22)` | `[1.0,1.1)` | 目标模组 1.0.1；旧值误用 MC 版本 |
| `aeinfinitybooster` | `[1.21,1.22)` | `[2.1,2.2)` | 目标模组 2.1.2；旧值误用 MC 版本 |
| `create_ore_excavation` | `[1.21.1,1.21.2)` | `[1.6,1.7)` | 目标模组 1.6.8；旧值误用 MC 版本 |
| `ae2importexportcard` | `[1.21,1.22)` | `[1.9,1.10)` | 目标模组 1.9.1；旧值误用 MC 版本 |
| `ae2netanalyser` | `[1.21,1.22)` | `[2.1,2.2)` | 目标模组 2.1.6；旧值误用 MC 版本 |
| `occultism` | `[1.197,1.198)` | `[1.228,1.229)` | 目标 jar 1.228.0；javap 显示 1.197→1.228 有字段描述符破坏，不能合并 |

## 声明验证

- 检查 `build-javac/jars/tandem-compat-*.jar` 共 87 个：**bad 0**。
- 每个 jar 的 `META-INF/neoforge.mods.toml` 均无未展开占位符；
  `neoforge` = `[21.1.215,21.2)`，`tandem` = `[0.1.0,1.0.0)`；目标模组依赖仍为 `optional`（范围按上表）。
- `create_misc_and_things` 等含额外 required 依赖（如 `mekanism`）的模块保持原样。

## 备注

- 未执行 `clean`、未跑全量 Gradle build、未开多个 Gradle。重编使用 `javac --release 21`。
- 高基线编译 classpath = `merged-265.jar`（MC 类沿用同一 NeoForm，`net.neoforged.*` 来自 265 universal）
  + `loader-4.0.45` + `libs/tandem-api-1.0.0.jar` + 模块 `libs/*.jar`。
- `build-javac/`、`vendor/`、模块 `libs/` 均为本地验证产物，不提交。

