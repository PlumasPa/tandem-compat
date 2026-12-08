# NeoForge API 审计（编译 21.1.215 ↔ 高版本 21.1.265）

审计日期：2026-12-08。基线 commit：`b4f690a`。

## 方法

- 编译低版本 SDK：`neoforge-21.1.215`（joined/merged classes，取自 `_template` 的 userdev 缓存）。
- 编译高版本 SDK：`neoforge-21.1.265`。从 `neoforge-21.1.265-userdev.jar` 的 `config.json` 读取依赖，
  `net.neoforged.*` 类取 `neoforge-21.1.265-universal.jar`；Minecraft 部分两版共用同一 NeoForm
  （`1.21.1-20240808.144430`），因此 MC 类完全一致。
- FML 类：215 用 `loader-4.0.42`，265 用 `loader-4.0.45`（265 userdev 声明版本）；`bus` 两版均为 8.0.5。
- 对每个适配器源码中出现的 `import net.neoforged.*`，执行
  `javap -p -s -classpath <215|265> <class>`，逐行比较方法/字段签名与描述符。
- 说明：仅比较适配器**直接引用**的 NeoForge 类；目标模组自身的 API（如 occultism）单独审计。

## 直接引用的 NeoForge 类（全部 15 个）

| NeoForge 类 | 215 有 | 265 有 | 方法/字段签名差异 | 结论 |
|---|---|---|---|---|
| `net.neoforged.bus.api.IEventBus` | 是 | 是 | 无 | 下限 215 可用 |
| `net.neoforged.fml.common.Mod` | 是 | 是 | 无 | 下限 215 可用 |
| `net.neoforged.fml.loading.FMLEnvironment` | 是 | 是 | 无 | 下限 215 可用 |
| `net.neoforged.fml.ModContainer` | 是 | 是 | 无 | 下限 215 可用 |
| `net.neoforged.fml.ModList` | 是 | 是 | 无 | 下限 215 可用 |
| `net.neoforged.neoforge.capabilities.Capabilities` | 是 | 是 | 无 | 下限 215 可用 |
| `net.neoforged.neoforge.common.crafting.SizedIngredient` | 是 | 是 | 无 | 下限 215 可用 |
| `net.neoforged.neoforge.energy.EnergyStorage` | 是 | 是 | 无 | 下限 215 可用 |
| `net.neoforged.neoforge.energy.IEnergyStorage` | 是 | 是 | 无 | 下限 215 可用 |
| `net.neoforged.neoforge.fluids.capability.IFluidHandler` | 是 | 是 | 无 | 下限 215 可用 |
| `net.neoforged.neoforge.fluids.capability.templates.FluidTank` | 是 | 是 | 无 | 下限 215 可用 |
| `net.neoforged.neoforge.fluids.FluidStack` | 是 | 是 | 无 | 下限 215 可用 |
| `net.neoforged.neoforge.items.IItemHandler` | 是 | 是 | 无 | 下限 215 可用 |
| `net.neoforged.neoforge.items.ItemStackHandler` | 是 | 是 | 无 | 下限 215 可用 |
| `net.neoforged.neoforge.server.ServerLifecycleHooks` | 是 | 是 | 无 | 下限 215 可用 |

**结论：适配器直接使用的全部 15 个 NeoForge API 类在 215 与 265 之间签名完全一致。**
因此没有任何适配器因为 NeoForge API 变化而被迫抬高编译基线；运行时声明可以安全地固定为 `[21.1.215,21.2)`。

## 按模块的引用与结论

| 模块 | 引用的 NeoForge 类 | 215/265 | 结论 |
|---|---|---|---|
| `actuallyadditions` | `bus.api.IEventBus`, `fml.ModContainer`, `fml.ModList`, `fml.common.Mod`, `neoforge.energy.IEnergyStorage` | 全部存在且一致 | 下限 215 |
| `advanced_ae` | `bus.api.IEventBus`, `fml.ModContainer`, `fml.ModList`, `fml.common.Mod`, `neoforge.fluids.FluidStack` | 全部存在且一致 | 下限 215 |
| `ae2` | `bus.api.IEventBus`, `fml.ModContainer`, `fml.ModList`, `fml.common.Mod` | 全部存在且一致 | 下限 215 |
| `ae2additions` | `bus.api.IEventBus`, `fml.ModContainer`, `fml.ModList`, `fml.common.Mod` | 全部存在且一致 | 下限 215 |
| `ae2ct` | `bus.api.IEventBus`, `fml.ModContainer`, `fml.ModList`, `fml.common.Mod` | 全部存在且一致 | 下限 215 |
| `ae2importexportcard` | `bus.api.IEventBus`, `fml.ModContainer`, `fml.ModList`, `fml.common.Mod` | 全部存在且一致 | 下限 215 |
| `ae2jeiintegration` | `bus.api.IEventBus`, `fml.ModContainer`, `fml.ModList`, `fml.common.Mod` | 全部存在且一致 | 下限 215 |
| `ae2netanalyser` | `bus.api.IEventBus`, `fml.ModContainer`, `fml.ModList`, `fml.common.Mod` | 全部存在且一致 | 下限 215 |
| `ae2things` | `bus.api.IEventBus`, `fml.ModContainer`, `fml.ModList`, `fml.common.Mod` | 全部存在且一致 | 下限 215 |
| `ae2wtlib` | `bus.api.IEventBus`, `fml.ModContainer`, `fml.ModList`, `fml.common.Mod`, `neoforge.fluids.FluidStack` | 全部存在且一致 | 下限 215 |
| `aeinfinitybooster` | `bus.api.IEventBus`, `fml.ModContainer`, `fml.ModList`, `fml.common.Mod` | 全部存在且一致 | 下限 215 |
| `apotheosis` | `bus.api.IEventBus`, `fml.ModContainer`, `fml.ModList`, `fml.common.Mod`, `neoforge.items.IItemHandler` | 全部存在且一致 | 下限 215 |
| `apothic_enchanting` | `bus.api.IEventBus`, `fml.ModContainer`, `fml.ModList`, `fml.common.Mod` | 全部存在且一致 | 下限 215 |
| `apothic_spawners` | `bus.api.IEventBus`, `fml.ModContainer`, `fml.ModList`, `fml.common.Mod` | 全部存在且一致 | 下限 215 |
| `appflux` | `bus.api.IEventBus`, `fml.ModContainer`, `fml.ModList`, `fml.common.Mod`, `neoforge.energy.IEnergyStorage`, `neoforge.fluids.FluidStack` | 全部存在且一致 | 下限 215 |
| `appmek` | `bus.api.IEventBus`, `fml.ModContainer`, `fml.ModList`, `fml.common.Mod` | 全部存在且一致 | 下限 215 |
| `ars_nouveau` | `bus.api.IEventBus`, `fml.ModContainer`, `fml.ModList`, `fml.common.Mod` | 全部存在且一致 | 下限 215 |
| `arseng` | `bus.api.IEventBus`, `fml.ModContainer`, `fml.ModList`, `fml.common.Mod`, `neoforge.fluids.FluidStack` | 全部存在且一致 | 下限 215 |
| `avaritia` | `bus.api.IEventBus`, `fml.ModContainer`, `fml.ModList`, `fml.common.Mod` | 全部存在且一致 | 下限 215 |
| `bigreactors` | `bus.api.IEventBus`, `fml.ModContainer`, `fml.ModList`, `fml.common.Mod` | 全部存在且一致 | 下限 215 |
| `create` | `bus.api.IEventBus`, `fml.ModContainer`, `fml.ModList`, `fml.common.Mod` | 全部存在且一致 | 下限 215 |
| `create_aquatic_ambitions` | `bus.api.IEventBus`, `fml.ModContainer`, `fml.ModList`, `fml.common.Mod` | 全部存在且一致 | 下限 215 |
| `create_central_kitchen` | `bus.api.IEventBus`, `fml.ModContainer`, `fml.ModList`, `fml.common.Mod` | 全部存在且一致 | 下限 215 |
| `create_connected` | `bus.api.IEventBus`, `fml.ModContainer`, `fml.ModList`, `fml.common.Mod` | 全部存在且一致 | 下限 215 |
| `create_diesel_generators` | `bus.api.IEventBus`, `fml.ModContainer`, `fml.ModList`, `fml.common.Mod` | 全部存在且一致 | 下限 215 |
| `create_dragons_plus` | `bus.api.IEventBus`, `fml.ModContainer`, `fml.ModList`, `fml.common.Mod` | 全部存在且一致 | 下限 215 |
| `create_enchantment_industry` | `bus.api.IEventBus`, `fml.ModContainer`, `fml.ModList`, `fml.common.Mod` | 全部存在且一致 | 下限 215 |
| `create_hypertube` | `bus.api.IEventBus`, `fml.ModContainer`, `fml.ModList`, `fml.common.Mod` | 全部存在且一致 | 下限 215 |
| `create_jetpack` | `bus.api.IEventBus`, `fml.ModContainer`, `fml.ModList`, `fml.common.Mod` | 全部存在且一致 | 下限 215 |
| `create_mechanical_extruder` | `bus.api.IEventBus`, `fml.ModContainer`, `fml.ModList`, `fml.common.Mod` | 全部存在且一致 | 下限 215 |
| `create_misc_and_things` | `bus.api.IEventBus`, `fml.ModContainer`, `fml.ModList`, `fml.common.Mod` | 全部存在且一致 | 下限 215 |
| `create_new_age` | `bus.api.IEventBus`, `fml.ModContainer`, `fml.ModList`, `fml.common.Mod` | 全部存在且一致 | 下限 215 |
| `create_ore_excavation` | `bus.api.IEventBus`, `fml.ModContainer`, `fml.ModList`, `fml.common.Mod` | 全部存在且一致 | 下限 215 |
| `createaddition` | `bus.api.IEventBus`, `fml.ModContainer`, `fml.ModList`, `fml.common.Mod` | 全部存在且一致 | 下限 215 |
| `croptopia` | `bus.api.IEventBus`, `fml.ModContainer`, `fml.ModList`, `fml.common.Mod` | 全部存在且一致 | 下限 215 |
| `draconicevolution` | `bus.api.IEventBus`, `fml.ModContainer`, `fml.ModList`, `fml.common.Mod` | 全部存在且一致 | 下限 215 |
| `eidolon_repraised` | `bus.api.IEventBus`, `fml.ModContainer`, `fml.ModList`, `fml.common.Mod`, `neoforge.fluids.FluidStack` | 全部存在且一致 | 下限 215 |
| `enderdrives` | `bus.api.IEventBus`, `fml.ModContainer`, `fml.ModList`, `fml.common.Mod` | 全部存在且一致 | 下限 215 |
| `enderio` | `bus.api.IEventBus`, `fml.ModContainer`, `fml.ModList`, `fml.common.Mod` | 全部存在且一致 | 下限 215 |
| `entangled` | `bus.api.IEventBus`, `fml.ModContainer`, `fml.ModList`, `fml.common.Mod` | 全部存在且一致 | 下限 215 |
| `expandedae` | `bus.api.IEventBus`, `fml.ModContainer`, `fml.ModList`, `fml.common.Mod`, `neoforge.fluids.FluidStack` | 全部存在且一致 | 下限 215 |
| `extendedae` | `bus.api.IEventBus`, `fml.ModContainer`, `fml.ModList`, `fml.common.Mod`, `neoforge.fluids.FluidStack` | 全部存在且一致 | 下限 215 |
| `farmersdelight` | `bus.api.IEventBus`, `fml.ModContainer`, `fml.ModList`, `fml.common.Mod`, `neoforge.items.IItemHandler` | 全部存在且一致 | 下限 215 |
| `fluxnetworks` | `bus.api.IEventBus`, `fml.ModContainer`, `fml.ModList`, `fml.common.Mod` | 全部存在且一致 | 下限 215 |
| `functionalstorage` | `bus.api.IEventBus`, `fml.ModContainer`, `fml.ModList`, `fml.common.Mod`, `neoforge.items.IItemHandler` | 全部存在且一致 | 下限 215 |
| `generatorgalore` | `bus.api.IEventBus`, `fml.ModContainer`, `fml.ModList`, `fml.common.Mod`, `neoforge.fluids.FluidStack` | 全部存在且一致 | 下限 215 |
| `goety` | `bus.api.IEventBus`, `fml.ModContainer`, `fml.ModList`, `fml.common.Mod`, `neoforge.items.ItemStackHandler` | 全部存在且一致 | 下限 215 |
| `gtceu` | `bus.api.IEventBus`, `fml.ModContainer`, `fml.ModList`, `fml.common.Mod`, `neoforge.fluids.FluidStack` | 全部存在且一致 | 下限 215 |
| `hostilenetworks` | `bus.api.IEventBus`, `fml.ModContainer`, `fml.ModList`, `fml.common.Mod`, `neoforge.energy.IEnergyStorage`, `neoforge.items.IItemHandler` | 全部存在且一致 | 下限 215 |
| `immeng` | `bus.api.IEventBus`, `fml.ModContainer`, `fml.ModList`, `fml.common.Mod` | 全部存在且一致 | 下限 215 |
| `immersiveengineering` | `bus.api.IEventBus`, `fml.ModContainer`, `fml.ModList`, `fml.common.Mod`, `neoforge.capabilities.Capabilities`, `neoforge.energy.IEnergyStorage`, `neoforge.fluids.capability.IFluidHandler`, `neoforge.items.IItemHandler` | 全部存在且一致 | 下限 215 |
| `industrialforegoing` | `bus.api.IEventBus`, `fml.ModContainer`, `fml.ModList`, `fml.common.Mod` | 全部存在且一致 | 下限 215 |
| `justdirethings` | `bus.api.IEventBus`, `fml.ModContainer`, `fml.ModList`, `fml.common.Mod` | 全部存在且一致 | 下限 215 |
| `laserio` | `bus.api.IEventBus`, `fml.ModContainer`, `fml.ModList`, `fml.common.Mod` | 全部存在且一致 | 下限 215 |
| `malum` | `bus.api.IEventBus`, `fml.ModContainer`, `fml.ModList`, `fml.common.Mod`, `neoforge.items.ItemStackHandler` | 全部存在且一致 | 下限 215 |
| `megacells` | `bus.api.IEventBus`, `fml.ModContainer`, `fml.ModList`, `fml.common.Mod`, `neoforge.fluids.FluidStack` | 全部存在且一致 | 下限 215 |
| `mekanism` | `bus.api.IEventBus`, `fml.ModContainer`, `fml.ModList`, `fml.common.Mod` | 全部存在且一致 | 下限 215 |
| `mekanismgenerators` | `bus.api.IEventBus`, `fml.ModContainer`, `fml.ModList`, `fml.common.Mod`, `neoforge.fluids.FluidStack` | 全部存在且一致 | 下限 215 |
| `mekmm` | `bus.api.IEventBus`, `fml.ModContainer`, `fml.ModList`, `fml.common.Mod` | 全部存在且一致 | 下限 215 |
| `merequester` | `bus.api.IEventBus`, `fml.ModContainer`, `fml.ModList`, `fml.common.Mod`, `neoforge.fluids.FluidStack` | 全部存在且一致 | 下限 215 |
| `modernindustrialization` | `bus.api.IEventBus`, `fml.ModContainer`, `fml.ModList`, `fml.common.Mod` | 全部存在且一致 | 下限 215 |
| `mysticalagradditions` | `bus.api.IEventBus`, `fml.ModContainer`, `fml.ModList`, `fml.common.Mod` | 全部存在且一致 | 下限 215 |
| `mysticalagriculture` | `bus.api.IEventBus`, `fml.ModContainer`, `fml.ModList`, `fml.common.Mod` | 全部存在且一致 | 下限 215 |
| `mysticalautomation` | `bus.api.IEventBus`, `fml.ModContainer`, `fml.ModList`, `fml.common.Mod`, `neoforge.capabilities.Capabilities`, `neoforge.energy.IEnergyStorage` | 全部存在且一致 | 下限 215 |
| `naturesaura` | `bus.api.IEventBus`, `fml.ModContainer`, `fml.ModList`, `fml.common.Mod`, `neoforge.items.ItemStackHandler` | 全部存在且一致 | 下限 215 |
| `nuclearcraft` | `bus.api.IEventBus`, `fml.ModContainer`, `fml.ModList`, `fml.common.Mod` | 全部存在且一致 | 下限 215 |
| `occultism` | `bus.api.IEventBus`, `fml.ModContainer`, `fml.ModList`, `fml.common.Mod`, `neoforge.items.ItemStackHandler` | 全部存在且一致 | 下限 215 |
| `oritech` | `bus.api.IEventBus`, `fml.ModContainer`, `fml.ModList`, `fml.common.Mod` | 全部存在且一致 | 下限 215 |
| `pipez` | `bus.api.IEventBus`, `fml.ModContainer`, `fml.ModList`, `fml.common.Mod` | 全部存在且一致 | 下限 215 |
| `pneumaticcraft` | `bus.api.IEventBus`, `fml.ModContainer`, `fml.ModList`, `fml.common.Mod`, `neoforge.energy.IEnergyStorage`, `neoforge.fluids.capability.IFluidHandler`, `neoforge.items.IItemHandler` | 全部存在且一致 | 下限 215 |
| `powah` | `bus.api.IEventBus`, `fml.ModContainer`, `fml.ModList`, `fml.common.Mod`, `neoforge.fluids.FluidStack` | 全部存在且一致 | 下限 215 |
| `productivebees` | `bus.api.IEventBus`, `fml.ModContainer`, `fml.ModList`, `fml.common.Mod`, `neoforge.energy.EnergyStorage`, `neoforge.fluids.FluidStack`, `neoforge.fluids.capability.templates.FluidTank`, `neoforge.items.IItemHandler` | 全部存在且一致 | 下限 215 |
| `projecte` | `bus.api.IEventBus`, `fml.ModContainer`, `fml.ModList`, `fml.common.Mod`, `neoforge.items.IItemHandler` | 全部存在且一致 | 下限 215 |
| `recipe-emi` | `bus.api.IEventBus`, `fml.ModContainer`, `fml.ModList`, `fml.common.Mod`, `fml.loading.FMLEnvironment` | 全部存在且一致 | 下限 215 |
| `recipe-jei` | `bus.api.IEventBus`, `fml.ModContainer`, `fml.ModList`, `fml.common.Mod`, `fml.loading.FMLEnvironment` | 全部存在且一致 | 下限 215 |
| `recipe-mekanism` | `bus.api.IEventBus`, `fml.ModContainer`, `fml.ModList`, `fml.common.Mod`, `neoforge.common.crafting.SizedIngredient`, `neoforge.server.ServerLifecycleHooks` | 全部存在且一致 | 下限 215 |
| `refinedstorage` | `bus.api.IEventBus`, `fml.ModContainer`, `fml.ModList`, `fml.common.Mod` | 全部存在且一致 | 下限 215 |
| `rftoolsstorage` | `bus.api.IEventBus`, `fml.ModContainer`, `fml.ModList`, `fml.common.Mod` | 全部存在且一致 | 下限 215 |
| `silentgear` | `bus.api.IEventBus`, `fml.ModContainer`, `fml.ModList`, `fml.common.Mod` | 全部存在且一致 | 下限 215 |
| `slice_and_dice` | `bus.api.IEventBus`, `fml.ModContainer`, `fml.ModList`, `fml.common.Mod` | 全部存在且一致 | 下限 215 |
| `sophisticatedbackpacks` | `bus.api.IEventBus`, `fml.ModContainer`, `fml.ModList`, `fml.common.Mod` | 全部存在且一致 | 下限 215 |
| `sophisticatedstorage` | `bus.api.IEventBus`, `fml.ModContainer`, `fml.ModList`, `fml.common.Mod` | 全部存在且一致 | 下限 215 |
| `soulplied_energistics` | `bus.api.IEventBus`, `fml.ModContainer`, `fml.ModList`, `fml.common.Mod` | 全部存在且一致 | 下限 215 |
| `storagedrawers` | `bus.api.IEventBus`, `fml.ModContainer`, `fml.ModList`, `fml.common.Mod` | 全部存在且一致 | 下限 215 |
| `tinkers` | `bus.api.IEventBus`, `fml.ModContainer`, `fml.ModList`, `fml.common.Mod`, `neoforge.fluids.FluidStack`, `neoforge.fluids.capability.IFluidHandler` | 全部存在且一致 | 下限 215 |
| `xnet` | `bus.api.IEventBus`, `fml.ModContainer`, `fml.ModList`, `fml.common.Mod` | 全部存在且一致 | 下限 215 |
| `xycraft` | `bus.api.IEventBus`, `fml.ModContainer`, `fml.ModList`, `fml.common.Mod`, `neoforge.capabilities.Capabilities`, `neoforge.energy.IEnergyStorage` | 全部存在且一致 | 下限 215 |

## 附：occultism 目标模组 API 审计（1.197.0 ↔ 1.228.0）

用于决定 `compat_target_mod_range` 是扩到 `[1.197,1.229)` 还是分段收敛。

| 目标类 | 1.197 有 | 1.228 有 | 差异 | 结论 |
|---|---|---|---|---|
| `com.klikli_dev.occultism.api.common.data.GlobalBlockPos` | 是 | 是 | 无 | 兼容 |
| `com.klikli_dev.occultism.api.common.data.MachineReference` | 是 | 是 | 无 | 兼容 |
| `com.klikli_dev.occultism.api.common.data.SortDirection` | 是 | 是 | 无 | 兼容 |
| `com.klikli_dev.occultism.api.common.data.SortType` | 是 | 是 | 无 | 兼容 |
| `com.klikli_dev.occultism.common.block.crops.IReplantableCrops` | 是 | 是 | 无 | 兼容 |
| `com.klikli_dev.occultism.common.block.crops.ReplantableCropsBlock` | 是 | 是 | 无 | 兼容 |
| `com.klikli_dev.occultism.common.blockentity.DimensionalMineshaftBlockEntity` | 是 | 是 | 有 | 字段描述符破坏，不兼容 |
| `com.klikli_dev.occultism.common.blockentity.GoldenSacrificialBowlBlockEntity` | 是 | 是 | 有 | 有增删（仅新增/内部 lambda），源码调用兼容 |
| `com.klikli_dev.occultism.common.blockentity.SacrificialBowlBlockEntity` | 是 | 是 | 有 | 有增删（仅新增/内部 lambda），源码调用兼容 |
| `com.klikli_dev.occultism.common.blockentity.StorageControllerBlockEntity` | 是 | 是 | 无 | 兼容 |
| `com.klikli_dev.occultism.crafting.recipe.RitualRecipe` | 是 | 是 | 无 | 兼容 |

关键差异：`DimensionalMineshaftBlockEntity.inputHandler` / `outputHandler` 在 1.228.0 中由
`net.neoforged.neoforge.items.ItemStackHandler` 变为嵌套类 `DimensionalMineshaftBlockEntity$MineshaftInventory`。
字段访问的描述符随之变化，针对 1.228.0 编译的字节码在 1.197.0 上会抛 `NoSuchFieldError`。
因此**不能**把范围扩到 `[1.197,1.229)`；本模块收敛为 `[1.228,1.229)`，1.197 线如需支持应另立模块。

