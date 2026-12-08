# 适配器 ↔ 模组版本映射

规则见 `tandem/docs/COMPAT-POLICY.md` §2：**只有接口变了才新增适配实现**；接口不变就扩大范围。

## 1. 维护方式

1. 对每个模组下载相邻版本 jar（优先源码 jar）。
2. 只检查我们实际调用的类/方法/字段/构造器签名：
   - `javap -p -s <class>` 对比，或直接 diff sources。
3. 结论写进下表 `接口分界` 和 `依据` 两列：
   - `无变化` → 单适配器，`覆盖的模组版本` 写合并后的区间
   - `小改：<具体>` → 同模块内按版本分支
   - `断裂：<具体>` → 新增适配器版本，范围互斥
4. 这张表是唯一裁决记录：没有这一行，不允许因为“模组发了新版”就新建模块。

## 2. 当前模块

| 模组 | loader | MC | 适配器版本 | 目标模组 ID | 覆盖的模组版本 | 接口分界 | 依据 |
|---|---|---|---|---|---|---|---|
| `actuallyadditions` | neoforge | 1.21.1 | 0.1.0 | `actuallyadditions` | [1.3,1.4) | 待调研 | |
| `advanced_ae` | neoforge | 1.21.1 | 0.1.0 | `advanced_ae` | [1.6,2) | 待调研 | |
| `ae2` | neoforge | 1.21.1 | 0.1.0 | `ae2` | [19.2,20) | 待调研 | |
| `ae2ct` | neoforge | 1.21.1 | 0.1.0 | `ae2ct` | [1.21,1.22) | 待调研 | |
| `ae2importexportcard` | neoforge | 1.21.1 | 0.1.0 | `ae2importexportcard` | [1.21,1.22) | 待调研 | |
| `ae2jeiintegration` | neoforge | 1.21.1 | 0.1.0 | `ae2jeiintegration` | [1.2,2) | 待调研 | |
| `ae2netanalyser` | neoforge | 1.21.1 | 0.1.0 | `ae2netanalyser` | [1.21,1.22) | 待调研 | |
| `ae2wtlib` | neoforge | 1.21.1 | 0.1.0 | `ae2wtlib` | [19.3,20) | 待调研 | |
| `aeinfinitybooster` | neoforge | 1.21.1 | 0.1.0 | `aeinfinitybooster` | [1.21,1.22) | 待调研 | |
| `apotheosis` | neoforge | 1.21.1 | 0.1.0 | `apotheosis` | [8.4,9) | 待调研 | |
| `apothic_enchanting` | neoforge | 1.21.1 | 0.1.0 | `apothic_enchanting` | [1.5,1.6) | 待调研 | |
| `apothic_spawners` | neoforge | 1.21.1 | 0.1.0 | `apothic_spawners` | [1.3,1.4) | 待调研 | |
| `appflux` | neoforge | 1.21.1 | 0.1.0 | `appflux` | [2.1,3) | 待调研 | |
| `appmek` | neoforge | 1.21.1 | 0.1.0 | `appmek` | [1.6,2) | 待调研 | |
| `ars_nouveau` | neoforge | 1.21.1 | 0.1.0 | `ars_nouveau` | [5.10,6) | 待调研 | |
| `arseng` | neoforge | 1.21.1 | 0.1.0 | `arseng` | [2.1,3) | 待调研 | |
| `bigreactors` | neoforge | 1.21.1 | 0.1.0 | `bigreactors` | [1.21.1,1.21.2) | 待调研 | |
| `create` | neoforge | 1.21.1 | 0.1.0 | `create` | [6.0,6.1) | 待调研 | |
| `create_aquatic_ambitions` | neoforge | 1.21.1 | 0.1.0 | `create_aquatic_ambitions` | [2.0,3) | 待调研 | |
| `create_dragons_plus` | neoforge | 1.21.1 | 0.1.0 | `create_dragons_plus` | [1.8,1.9) | 待调研 | |
| `create_enchantment_industry` | neoforge | 1.21.1 | 0.1.0 | `create_enchantment_industry` | [2.2,2.3) | 待调研 | |
| `create_hypertube` | neoforge | 1.21.1 | 0.1.0 | `create_hypertube` | [0.3,0.4) | 待调研 | |
| `createaddition` | neoforge | 1.21.1 | 0.1.0 | `createaddition` | [1.5,1.6) | 待调研 | |
| `croptopia` | neoforge | 1.21.1 | 0.1.0 | `croptopia` | [4.0,5.0) | 待调研 | |
| `draconicevolution` | neoforge | 1.21.1 | 0.1.0 | `draconicevolution` | [3.1,4) | 待调研 | |
| `enderdrives` | neoforge | 1.21.1 | 0.1.0 | `enderdrives` | [1.4,2) | 待调研 | |
| `enderio` | neoforge | 1.21.1 | 0.1.0 | `enderio` | [8.0,8.1) | 待调研 | |
| `entangled` | neoforge | 1.21.1 | 0.1.0 | `entangled` | [1.3,1.4) | 待调研 | |
| `expandedae` | neoforge | 1.21.1 | 0.1.0 | `expandedae` | [2.1,3) | 待调研 | |
| `extendedae` | neoforge | 1.21.1 | 0.1.0 | `extendedae` | [2.2,3) | 待调研 | |
| `farmersdelight` | neoforge | 1.21.1 | 0.1.0 | `farmersdelight` | [1.2,1.3) | 待调研 | |
| `fluxnetworks` | neoforge | 1.21.1 | 0.1.0 | `fluxnetworks` | [8,9) | 待调研 | |
| `functionalstorage` | neoforge | 1.21.1 | 0.1.0 | `functionalstorage` | [1.5,1.6) | 待调研 | |
| `generatorgalore` | neoforge | 1.21.1 | 0.1.0 | `generatorgalore` | [1.21.1,1.21.2) | 待调研 | |
| `gtceu` | neoforge | 1.21.1 | 0.1.0 | `gtceu` | [7.0,8) | 待调研 | |
| `hostilenetworks` | neoforge | 1.21.1 | 0.1.0 | `hostilenetworks` | [6.3,7) | 待调研 | |
| `immeng` | neoforge | 1.21.1 | 0.1.0 | `immeng` | [1.1,2) | 待调研 | |
| `immersiveengineering` | neoforge | 1.21.1 | 0.1.0 | `immersiveengineering` | [12.4,13) | 待调研 | |
| `industrialforegoing` | neoforge | 1.21.1 | 0.1.0 | `industrialforegoing` | [3.6,3.7) | 待调研 | |
| `justdirethings` | neoforge | 1.21.1 | 0.1.0 | `justdirethings` | [1.5,1.6) | 待调研 | |
| `laserio` | neoforge | 1.21.1 | 0.1.0 | `laserio` | [1.9,1.10) | 待调研 | |
| `megacells` | neoforge | 1.21.1 | 0.1.0 | `megacells` | [4.10,5) | 待调研 | |
| `mekanism` | neoforge | 1.21.1 | 0.1.0 | `mekanism` | [10.7,11) | 待调研 | |
| `mekanismgenerators` | neoforge | 1.21.1 | 0.1.0 | `mekanismgenerators` | [10.7,11) | 待调研 | |
| `mekmm` | neoforge | 1.21.1 | 0.1.0 | `mekmm` | [1.2,1.3) | 待调研 | |
| `merequester` | neoforge | 1.21.1 | 0.1.0 | `merequester` | [1.21,1.22) | 待调研 | |
| `modernindustrialization` | neoforge | 1.21.1 | 0.1.0 | `modern_industrialization` | [2.5,3) | 待调研 | |
| `mysticalagradditions` | neoforge | 1.21.1 | 0.1.0 | `mysticalagradditions` | [8.0,9) | 待调研 | |
| `mysticalagriculture` | neoforge | 1.21.1 | 0.1.0 | `mysticalagriculture` | [8.0,9) | 待调研 | |
| `occultism` | neoforge | 1.21.1 | 0.1.0 | `occultism` | [1.197,1.198) | 待调研 | |
| `oritech` | neoforge | 1.21.1 | 0.1.0 | `oritech` | [0.19,0.20) | 待调研 | |
| `pipez` | neoforge | 1.21.1 | 0.1.0 | `pipez` | [1.2,1.3) | 待调研 | |
| `pneumaticcraft` | neoforge | 1.21.1 | 0.1.0 | `pneumaticcraft` | [8.2,8.3) | 待调研 | |
| `powah` | neoforge | 1.21.1 | 0.1.0 | `powah` | [6.2,7) | 待调研 | |
| `productivebees` | neoforge | 1.21.1 | 0.1.0 | `productivebees` | [13.11,14) | 待调研 | |
| `projecte` | neoforge | 1.21.1 | 0.1.0 | `projecte` | [1.1,1.2) | 待调研 | |
| `recipe-emi` | neoforge | 1.21.1 | 0.1.0 | `emi` | [1.1,2) | 待调研 | |
| `recipe-jei` | neoforge | 1.21.1 | 0.1.0 | `jei` | [19,20) | 待调研 | |
| `recipe-mekanism` | neoforge | 1.21.1 | 0.1.0 | `mekanism` | [10.7,11) | 待调研 | |
| `refinedstorage` | neoforge | 1.21.1 | 0.1.0 | `refinedstorage` | [2.0,2.1) | 待调研 | |
| `rftoolsstorage` | neoforge | 1.21.1 | 0.1.0 | `rftoolsstorage` | [6.0,7.0) | 待调研 | |
| `silentgear` | neoforge | 1.21.1 | 0.1.0 | `silentgear` | [4.0,4.1) | 待调研 | |
| `sophisticatedbackpacks` | neoforge | 1.21.1 | 0.1.0 | `sophisticatedbackpacks` | [3.25,3.26) | 待调研 | |
| `sophisticatedstorage` | neoforge | 1.21.1 | 0.1.0 | `sophisticatedstorage` | [1.5,1.6) | 待调研 | |
| `soulplied_energistics` | neoforge | 1.21.1 | 0.1.0 | `soulplied_energistics` | [1.0,2) | 待调研 | |
| `xnet` | neoforge | 1.21.1 | 0.1.0 | `xnet` | [7.0,8.0) | 待调研 | |

## 3. 已按模组版本拆分的模块（待复核）

`feat/versions` 分支上有按模组版本拆出的模块：

- AE2：19.2.13 / 19.2.16 / 19.2.18 / 19.2.20
- Mekanism：10.7.14.79 / 10.7.16.82 / 10.7.18.84 / 10.7.19.85
- Refined Storage：2.0.1 / 2.0.6 / 2.0.8 / 2.0.9

按新规则必须先做接口 diff：

- 若同组内目标 API 完全一致 → 合并回 1 个模块（扩大 `versionRange`），删除其余。
- 若只有个别方法变化 → 1 个模块内分支。
- 只有真正断裂时才保留独立模块，并在上表写清分界点。

## 4. 待调研清单（优先）

1.21.1 NeoForge 有多个可用版本，必须先做接口 diff 再决定是否拆分：

AE2、Mekanism、Mekanism Generators、Refined Storage、Create、Powah、Mystical Agriculture、Sophisticated Storage、Sophisticated Backpacks、Ender IO、GTCEu、Modern Industrialization、Immersive Engineering、Industrial Foregoing、Apotheosis、Productive Bees、Oritech、Pipez、LaserIO、Functional Storage、Storage Drawers、Extreme Reactors。