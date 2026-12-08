# 编译验证结果 B（字母序第 45–87 个模块）

- 基线 commit：`b4f690a`
- 范围：`modules/` 下排除 `_template` 后按字母序第 45–87 个（共 43 个）
- 结论：**OK 43 / FAIL 0**
- 编译方式：Gradle 在 `neoFormListLibraries` 阶段环境失败（`Failed to execute stage: Initial[...collect...]`，非源码问题），按约定改用 javac 回退：
  - `javac --release 21 -proc:none -d build-javac/out/<m>`
  - classpath = `build-javac/template-cp.txt`（NeoForge 21.1.215 userdev + FML/slf4j/brigadier/mixin 等）+ `libs/tandem-api-1.0.0.jar` + 模块 `libs/*.jar`
  - 产物另打包为 `build-javac/jars/<m>.jar`
- 第一阶段（1–44）范围截止 `fluxnetworks`；本表从 `functionalstorage` 开始，无重叠。

## 清单与结果

| 模块 | 目标 jar | 结果(OK/FAIL) | 产物 | 修复/失败原因 |
|---|---|---|---|---|
| functionalstorage | functionalstorage-1.21.1-1.5.7.jar + titanium-1.21-4.0.57.jar | OK | build-javac/jars/functionalstorage.jar | 首次编译通过；补 Titanium |
| generatorgalore | generatorgalore-1.21.1-1.3.4.jar | OK | build-javac/jars/generatorgalore.jar | `GeneratorBlockEntity` 无 `getConsumptionRate()`，改取 `generator.generator.getConsumptionRate()` |
| goety | goety-3.2.3.jar | OK | build-javac/jars/goety.jar | 首次编译通过 |
| gtceu | gtceu-1.21.1-7.0.2.jar + ldlib-neoforge-1.21.1-1.0.35.a.jar + configuration-neoforge-1.21.1-3.1.1.jar | OK | build-javac/jars/gtceu.jar | 补 LDLib 1.0.35.a（7.0.2 依赖，1.0.41 已移除 `IEnhancedManaged`）与 Configuration |
| hostilenetworks | HostileNeuralNetworks-1.21.1-6.6.0.jar + Placebo-1.21.1-9.9.4.jar | OK | build-javac/jars/hostilenetworks.jar | `RedstoneState` 移至 `util.RedstoneState`；`getSelections()` 改为 `Map<DynamicHolder<DataModel>, FabSelection>` |
| immeng | Immersive-Energistics-1.1.0-beta.jar + ae2-19.2.17.jar | OK | build-javac/jars/immeng.jar | 首次编译通过；补 AE2 |
| immersiveengineering | ImmersiveEngineering-1.21.1-12.4.2-194.jar | OK | build-javac/jars/immersiveengineering.jar | 首次编译通过 |
| industrialforegoing | industrialforegoing-1.21-3.6.27.jar + titanium-1.21-4.0.57.jar | OK | build-javac/jars/industrialforegoing.jar | 首次编译通过；补 Titanium |
| justdirethings | justdirethings-1.5.7.jar | OK | build-javac/jars/justdirethings.jar | 首次编译通过 |
| laserio | laserio-1.9.11.jar | OK | build-javac/jars/laserio.jar | 首次编译通过 |
| malum | malum-1.21.1-1.8.2.jar + lodestone-1.21.1-1.8.2.jar | OK | build-javac/jars/malum.jar | 首次编译通过；补 Lodestone |
| megacells | megacells-4.11.0.jar + ae2-19.2.17.jar | OK | build-javac/jars/megacells.jar | 首次编译通过；补 AE2 |
| mekanism | Mekanism-1.21.1-10.7.19.85.jar | OK | build-javac/jars/mekanism.jar | 首次编译通过；Mekanism 核心 jar 缺失，已补 |
| mekanismgenerators | MekanismGenerators-1.21.1-10.7.19.85.jar + Mekanism-1.21.1-10.7.19.85.jar | OK | build-javac/jars/mekanismgenerators.jar | 首次编译通过；补 Mekanism 核心 |
| mekmm | mekmm-1.21.1-1.2.3.jar + Mekanism-1.21.1-10.7.19.85.jar | OK | build-javac/jars/mekmm.jar | `INeedConfig` 已更名为 `INotNeedConfig`（`notNeedConfig()`，取反保持语义） |
| merequester | merequester-neoforge-1.21.1-1.5.1.jar + ae2-19.2.17.jar | OK | build-javac/jars/merequester.jar | 首次编译通过；补 AE2 |
| modernindustrialization | Modern-Industrialization-2.5.14.jar | OK | build-javac/jars/modernindustrialization.jar | 首次编译通过 |
| mysticalagradditions | MysticalAgradditions-1.21.1-8.0.16.jar + MysticalAgriculture-1.21.1-8.0.30.jar + Cucumber-1.21.1-8.0.16.jar | OK | build-javac/jars/mysticalagradditions.jar | 补 Cucumber（`IColored` 继承链） |
| mysticalagriculture | MysticalAgriculture-1.21.1-8.0.30.jar + Cucumber-1.21.1-8.0.16.jar | OK | build-javac/jars/mysticalagriculture.jar | 补 Cucumber（`DynamicEnergyStorage`/`BaseItemStackHandler`） |
| mysticalautomation | MysticalAutomation-1.21.1-1.0.9.jar + MysticalAgriculture-1.21.1-8.0.30.jar + Cucumber-1.21.1-8.0.16.jar | OK | build-javac/jars/mysticalautomation.jar | 补 Cucumber（`BaseInventoryTileEntity`） |
| naturesaura | NaturesAura-41.10.jar | OK | build-javac/jars/naturesaura.jar | 首次编译通过 |
| nuclearcraft | NuclearCraft-1.21.1-1.3.14.jar | OK | build-javac/jars/nuclearcraft.jar | 首次编译通过 |
| occultism | occultism-1.21.1-neoforge-1.228.0.jar + geckolib | OK | build-javac/jars/occultism.jar | 补 GeckoLib（`GeoBlockEntity`） |
| oritech | oritech-neoforge-1.21.1-0.19.7.jar + geckolib + architectury-13.0.12-neoforge.jar | OK | build-javac/jars/oritech.jar | 补 GeckoLib 与 Architectury API（`ExtendedMenuProvider`） |
| pipez | pipez-neoforge-1.21.1-1.2.31.jar | OK | build-javac/jars/pipez.jar | 首次编译通过 |
| pneumaticcraft | pneumaticcraft-repressurized-8.2.24+mc1.21.1.jar | OK | build-javac/jars/pneumaticcraft.jar | 首次编译通过 |
| powah | Powah-6.2.10.jar | OK | build-javac/jars/powah.jar | 首次编译通过 |
| productivebees | productivebees-1.21.1-13.13.0.jar + productivelib-1.21.1-0.2.0.jar | OK | build-javac/jars/productivebees.jar | 从 jarjar 提取 ProductiveLib（`FluidTankBlockEntity` 等） |
| projecte | ProjectE-1.21.1-PE1.1.0.jar | OK | build-javac/jars/projecte.jar | 首次编译通过 |
| recipe-emi | emi-1.1.24+1.21.1+neoforge.jar | OK | build-javac/jars/recipe-emi.jar | 首次编译通过；补 EMI |
| recipe-jei | jei-1.21.1-neoforge-19.76.1.484.jar | OK | build-javac/jars/recipe-jei.jar | 首次编译通过；补 JEI |
| recipe-mekanism | Mekanism-1.21.1-10.7.19.85.jar | OK | build-javac/jars/recipe-mekanism.jar | 首次编译因 JVM 内存不足失败，降堆后通过；补 Mekanism |
| refinedstorage | refinedstorage-neoforge-2.0.9.jar | OK | build-javac/jars/refinedstorage.jar | 首次编译通过；补 Refined Storage |
| rftoolsstorage | rftoolsstorage-1.21-6.0.6.jar + mcjtylib-1.21-9.0.23.jar + rftoolsbase-1.21-6.0.14.jar | OK | build-javac/jars/rftoolsstorage.jar | 补 McJtyLib 与 RFTools Base（`JEIRecipeAcceptor`/storage API） |
| silentgear | silent-gear-1.21.1-neoforge-4.0.30.jar | OK | build-javac/jars/silentgear.jar | 首次编译通过 |
| slice_and_dice | sliceanddice-4.3.4-neoforge.jar + create-1.21.1-6.0.10.jar + ponder-neoforge-1.0.82+mc1.21.1.jar + flywheel-neoforge-1.21.1-1.0.6.jar | OK | build-javac/jars/slice_and_dice.jar | 补 Create，并从 Create jarjar 提取 Ponder/Flywheel（`VirtualBlockEntity`） |
| sophisticatedbackpacks | sophisticatedbackpacks-1.21.1-3.26.25.2272.jar + sophisticatedcore-1.21.1-1.5.46.2518.jar | OK | build-javac/jars/sophisticatedbackpacks.jar | 首次编译通过；补 Sophisticated Core |
| sophisticatedstorage | sophisticatedstorage-1.21.1-1.6.27.2261.jar + sophisticatedcore-1.21.1-1.5.46.2518.jar | OK | build-javac/jars/sophisticatedstorage.jar | 首次编译通过；补 Sophisticated Core |
| soulplied_energistics | soulplied_energistics-1.0.3.jar + ae2-19.2.17.jar | OK | build-javac/jars/soulplied_energistics.jar | 首次编译通过；补 AE2 |
| storagedrawers | StorageDrawers-neoforge-1.21.1-13.11.4.jar | OK | build-javac/jars/storagedrawers.jar | 首次编译通过 |
| tinkers | ModernFoundry-1.21.1-4.1.6-NeoForge.jar + Hilt-1.21.1-1.13.jar | OK | build-javac/jars/tinkers.jar | 补 Hilt（`NameableBlockEntity`/`HiltBlockEntity`/`InventoryBlockEntity`） |
| xnet | xnet-1.21-7.0.10.jar + rftoolsbase-1.21-6.0.14.jar + mcjtylib-1.21-9.0.23.jar | OK | build-javac/jars/xnet.jar | 首次编译通过；补 RFTools Base/McJtyLib |
| xycraft | xycraft_machines-0.7.53.jar | OK | build-javac/jars/xycraft.jar | 首次编译通过 |

## 备注

- 所有模块均保持两段式加载、ServerGuard、版本门禁逻辑，未改架构；仅修正与目标 jar 版本不匹配的 API 调用。
- `vendor/`、模块 `libs/`、`build-javac/` 均为本地编译验证产物，未提交。
- 未执行 `clean`、全量 build，未动 `tandem` 仓库与 `tandem-compat-wt-*`。
