# 编译验证结果 — A 组（字母序第 1–44 个模块）

基线：`b4f690a`。验证范围：`modules/` 下排除 `_template` 后按名称排序的前 44 个；第 45 个起（`functionalstorage` … `xycraft`）由另一组负责，无重叠。

## 模块清单（1–44）

| # | 模块 |
|---:|---|
| 1 | `actuallyadditions` |
| 2 | `advanced_ae` |
| 3 | `ae2` |
| 4 | `ae2additions` |
| 5 | `ae2ct` |
| 6 | `ae2importexportcard` |
| 7 | `ae2jeiintegration` |
| 8 | `ae2netanalyser` |
| 9 | `ae2things` |
| 10 | `ae2wtlib` |
| 11 | `aeinfinitybooster` |
| 12 | `apotheosis` |
| 13 | `apothic_enchanting` |
| 14 | `apothic_spawners` |
| 15 | `appflux` |
| 16 | `appmek` |
| 17 | `ars_nouveau` |
| 18 | `arseng` |
| 19 | `avaritia` |
| 20 | `bigreactors` |
| 21 | `create` |
| 22 | `create_aquatic_ambitions` |
| 23 | `create_central_kitchen` |
| 24 | `create_connected` |
| 25 | `create_diesel_generators` |
| 26 | `create_dragons_plus` |
| 27 | `create_enchantment_industry` |
| 28 | `create_hypertube` |
| 29 | `create_jetpack` |
| 30 | `create_mechanical_extruder` |
| 31 | `create_misc_and_things` |
| 32 | `create_new_age` |
| 33 | `create_ore_excavation` |
| 34 | `createaddition` |
| 35 | `croptopia` |
| 36 | `draconicevolution` |
| 37 | `eidolon_repraised` |
| 38 | `enderdrives` |
| 39 | `enderio` |
| 40 | `entangled` |
| 41 | `expandedae` |
| 42 | `extendedae` |
| 43 | `farmersdelight` |
| 44 | `fluxnetworks` |

## 结果

| 模块 | 目标 jar | 结果(OK/FAIL) | 产物 | 修复/失败原因 |
|---|---|---|---|---|
| actuallyadditions | actuallyadditions-1.3.26+mc1.21.1.jar | OK | `build-javac/jars/tandem-compat-actuallyadditions-neoforge-1.21.1-0.1.0.jar` (15 KB) | Gradle 因 JDK21 toolchain 未探测/内存环境回退 javac；`--release 21` 编译通过。 |
| advanced_ae | AdvancedAE-1.6.12-1.21.1.jar | OK | `build-javac/jars/tandem-compat-advanced_ae-neoforge-1.21.1-0.1.0.jar` (27 KB) | 内嵌 ae2addonlib / ae2wtlib_api 需从 jarjar 提取后加入 libs。 |
| ae2 | appliedenergistics2-19.2.17.jar | OK | `build-javac/jars/tandem-compat-ae2-neoforge-1.21.1-0.1.0.jar` (118 KB) | Gradle 因 JDK21 toolchain 未探测/内存环境回退 javac；`--release 21` 编译通过。 |
| ae2additions | AEAdditions-1.21.1-6.0.2.jar | OK | `build-javac/jars/tandem-compat-ae2additions-neoforge-1.21.1-0.1.0.jar` (18 KB) | 目标 jar 取自 Modrinth（AE Additions 6.0.2）。 |
| ae2ct | ae2ct-1.0.1.jar | OK | `build-javac/jars/tandem-compat-ae2ct-neoforge-1.21.1-0.1.0.jar` (11 KB) | Gradle 因 JDK21 toolchain 未探测/内存环境回退 javac；`--release 21` 编译通过。 |
| ae2importexportcard | ae2importexportcard-1.21.1-1.9.1.jar | OK | `build-javac/jars/tandem-compat-ae2importexportcard-neoforge-1.21.1-0.1.0.jar` (11 KB) | Gradle 因 JDK21 toolchain 未探测/内存环境回退 javac；`--release 21` 编译通过。 |
| ae2jeiintegration | ae2jeiintegration-1.2.1.jar | OK | `build-javac/jars/tandem-compat-ae2jeiintegration-neoforge-1.21.1-0.1.0.jar` (11 KB) | Gradle 因 JDK21 toolchain 未探测/内存环境回退 javac；`--release 21` 编译通过。 |
| ae2netanalyser | AE2NetworkAnalyzer-1.21-2.1.6-neoforge.jar | OK | `build-javac/jars/tandem-compat-ae2netanalyser-neoforge-1.21.1-0.1.0.jar` (11 KB) | Gradle 因 JDK21 toolchain 未探测/内存环境回退 javac；`--release 21` 编译通过。 |
| ae2things | (未找到 1.21.1 NeoForge 构建) | OK | `build-javac/jars/tandem-compat-ae2things-neoforge-1.21.1-0.1.0.jar` (10 KB) | 无 1.21.1 NeoForge 发布版；源码不引用目标类，仅 AE2 API，编译通过。 |
| ae2wtlib | ae2wtlib-19.5.1.jar | OK | `build-javac/jars/tandem-compat-ae2wtlib-neoforge-1.21.1-0.1.0.jar` (28 KB) | API 在 META-INF/jarjar 内嵌 jar，提取后编译通过。 |
| aeinfinitybooster | aeinfinitybooster-neoforge-2.1.2+mc1.21.1.jar | OK | `build-javac/jars/tandem-compat-aeinfinitybooster-neoforge-1.21.1-0.1.0.jar` (11 KB) | Gradle 因 JDK21 toolchain 未探测/内存环境回退 javac；`--release 21` 编译通过。 |
| apotheosis | Apotheosis-1.21.1-8.9.0.jar | OK | `build-javac/jars/tandem-compat-apotheosis-neoforge-1.21.1-0.1.0.jar` (14 KB) | Gradle 因 JDK21 toolchain 未探测/内存环境回退 javac；`--release 21` 编译通过。 |
| apothic_enchanting | ApothicEnchanting-1.21.1-1.5.3.jar | OK | `build-javac/jars/tandem-compat-apothic_enchanting-neoforge-1.21.1-0.1.0.jar` (14 KB) | Gradle 因 JDK21 toolchain 未探测/内存环境回退 javac；`--release 21` 编译通过。 |
| apothic_spawners | ApothicSpawners-1.21.1-1.3.4.jar | OK | `build-javac/jars/tandem-compat-apothic_spawners-neoforge-1.21.1-0.1.0.jar` (13 KB) | Gradle 因 JDK21 toolchain 未探测/内存环境回退 javac；`--release 21` 编译通过。 |
| appflux | AppliedFlux-1.21-2.1.5-neoforge.jar | OK | `build-javac/jars/tandem-compat-appflux-neoforge-1.21.1-0.1.0.jar` (27 KB) | Gradle 因 JDK21 toolchain 未探测/内存环境回退 javac；`--release 21` 编译通过。 |
| appmek | Applied-Mekanistics-1.6.3.jar | OK | `build-javac/jars/tandem-compat-appmek-neoforge-1.21.1-0.1.0.jar` (11 KB) | Gradle 因 JDK21 toolchain 未探测/内存环境回退 javac；`--release 21` 编译通过。 |
| ars_nouveau | ars_nouveau-1.21.1-5.10.6.jar | OK | `build-javac/jars/tandem-compat-ars_nouveau-neoforge-1.21.1-0.1.0.jar` (20 KB) | Gradle 因 JDK21 toolchain 未探测/内存环境回退 javac；`--release 21` 编译通过。 |
| arseng | arseng-2.1.1-beta.jar | OK | `build-javac/jars/tandem-compat-arseng-neoforge-1.21.1-0.1.0.jar` (28 KB) | Gradle 因 JDK21 toolchain 未探测/内存环境回退 javac；`--release 21` 编译通过。 |
| avaritia | Re-Avaritia-neoforge-1.21.1-1.4.5.jar | OK | `build-javac/jars/tandem-compat-avaritia-neoforge-1.21.1-0.1.0.jar` (16 KB) | Gradle 因 JDK21 toolchain 未探测/内存环境回退 javac；`--release 21` 编译通过。 |
| bigreactors | ExtremeReactors2-1.21.1-2.4.28.jar | OK | `build-javac/jars/tandem-compat-bigreactors-neoforge-1.21.1-0.1.0.jar` (23 KB) | 前置 ZeroCore2-1.21.1-2.4.21 已补入 libs。 |
| create | create-1.21.1-6.0.10.jar | OK | `build-javac/jars/tandem-compat-create-neoforge-1.21.1-0.1.0.jar` (32 KB) | Ponder/Registrate/Flywheel 为 Create 内嵌 jarjar，提取后编译通过。 |
| create_aquatic_ambitions | create_aquatic_ambitions-1.21.1-2.0.4.jar | OK | `build-javac/jars/tandem-compat-create_aquatic_ambitions-neoforge-1.21.1-0.1.0.jar` (22 KB) | Gradle 因 JDK21 toolchain 未探测/内存环境回退 javac；`--release 21` 编译通过。 |
| create_central_kitchen | create-central-kitchen-2.6.2b.jar | OK | `build-javac/jars/tandem-compat-create_central_kitchen-neoforge-1.21.1-0.1.0.jar` (28 KB) | Gradle 因 JDK21 toolchain 未探测/内存环境回退 javac；`--release 21` 编译通过。 |
| create_connected | create_connected-1.3.4-mc1.21.1.jar | OK | `build-javac/jars/tandem-compat-create_connected-neoforge-1.21.1-0.1.0.jar` (27 KB) | Gradle 因 JDK21 toolchain 未探测/内存环境回退 javac；`--release 21` 编译通过。 |
| create_diesel_generators | createdieselgenerators-1.21.1-1.3.16.jar | OK | `build-javac/jars/tandem-compat-create_diesel_generators-neoforge-1.21.1-0.1.0.jar` (28 KB) | Gradle 因 JDK21 toolchain 未探测/内存环境回退 javac；`--release 21` 编译通过。 |
| create_dragons_plus | CreateDragonsPlus-1.8.8.jar | OK | `build-javac/jars/tandem-compat-create_dragons_plus-neoforge-1.21.1-0.1.0.jar` (21 KB) | Gradle 因 JDK21 toolchain 未探测/内存环境回退 javac；`--release 21` 编译通过。 |
| create_enchantment_industry | create-enchantment-industry-2.2.5b.jar | OK | `build-javac/jars/tandem-compat-create_enchantment_industry-neoforge-1.21.1-0.1.0.jar` (22 KB) | Gradle 因 JDK21 toolchain 未探测/内存环境回退 javac；`--release 21` 编译通过。 |
| create_hypertube | create_hypertube-0.3.0-NEOFORGE.jar | OK | `build-javac/jars/tandem-compat-create_hypertube-neoforge-1.21.1-0.1.0.jar` (22 KB) | Gradle 因 JDK21 toolchain 未探测/内存环境回退 javac；`--release 21` 编译通过。 |
| create_jetpack | create_jetpack-forge-5.2.1.jar | OK | `build-javac/jars/tandem-compat-create_jetpack-neoforge-1.21.1-0.1.0.jar` (27 KB) | Gradle 因 JDK21 toolchain 未探测/内存环境回退 javac；`--release 21` 编译通过。 |
| create_mechanical_extruder | create_mechanical_extruder-1.21.1-2.2.2-6.0.10.jar | OK | `build-javac/jars/tandem-compat-create_mechanical_extruder-neoforge-1.21.1-0.1.0.jar` (28 KB) | Gradle 因 JDK21 toolchain 未探测/内存环境回退 javac；`--release 21` 编译通过。 |
| create_misc_and_things | create_things_and_misc-4.1.1-neoforge-1.21.1.jar | OK | `build-javac/jars/tandem-compat-create_misc_and_things-neoforge-1.21.1-0.1.0.jar` (28 KB) | Gradle 因 JDK21 toolchain 未探测/内存环境回退 javac；`--release 21` 编译通过。 |
| create_new_age | create-new-age-1.2.0+neoforge-mc1.21.1.jar | OK | `build-javac/jars/tandem-compat-create_new_age-neoforge-1.21.1-0.1.0.jar` (27 KB) | Gradle 因 JDK21 toolchain 未探测/内存环境回退 javac；`--release 21` 编译通过。 |
| create_ore_excavation | createoreexcavation-1.21-1.6.8.jar | OK | `build-javac/jars/tandem-compat-create_ore_excavation-neoforge-1.21.1-0.1.0.jar` (28 KB) | Gradle 因 JDK21 toolchain 未探测/内存环境回退 javac；`--release 21` 编译通过。 |
| createaddition | createaddition-1.5.11.jar | OK | `build-javac/jars/tandem-compat-createaddition-neoforge-1.21.1-0.1.0.jar` (23 KB) | Gradle 因 JDK21 toolchain 未探测/内存环境回退 javac；`--release 21` 编译通过。 |
| croptopia | croptopia-neoforge-1.21.1-4.2.4.jar | OK | `build-javac/jars/tandem-compat-croptopia-neoforge-1.21.1-0.1.0.jar` (11 KB) | 目标 jar 取自 CurseForge（neoforge 1.21.1-4.2.4）。 |
| draconicevolution | Draconic-Evolution-1.21.1-3.1.4.633.jar | OK | `build-javac/jars/tandem-compat-draconicevolution-neoforge-1.21.1-0.1.0.jar` (23 KB) | Gradle 因 JDK21 toolchain 未探测/内存环境回退 javac；`--release 21` 编译通过。 |
| eidolon_repraised | eidolon_repraised-1.21.1-0.5.0.9.jar | OK | `build-javac/jars/tandem-compat-eidolon_repraised-neoforge-1.21.1-0.1.0.jar` (19 KB) | Gradle 因 JDK21 toolchain 未探测/内存环境回退 javac；`--release 21` 编译通过。 |
| enderdrives | appliedenergistics2-19.2.17.jar | OK | `build-javac/jars/tandem-compat-enderdrives-neoforge-1.21.1-0.1.0.jar` (11 KB) | Gradle 因 JDK21 toolchain 未探测/内存环境回退 javac；`--release 21` 编译通过。 |
| enderio | enderio-8.2.14-beta.jar | OK | `build-javac/jars/tandem-compat-enderio-neoforge-1.21.1-0.1.0.jar` (15 KB) | 目标包名从 com.enderio.base/machines 迁移到 com.enderio.enderio.*，已改 import 与全限定名；EnderCore 8.2.14 从 jarjar 提取。 |
| entangled | entangled-1.3.21-neoforge-mc1.21.jar | OK | `build-javac/jars/tandem-compat-entangled-neoforge-1.21.1-0.1.0.jar` (13 KB) | Gradle 因 JDK21 toolchain 未探测/内存环境回退 javac；`--release 21` 编译通过。 |
| expandedae | appliedenergistics2-19.2.17.jar | OK | `build-javac/jars/tandem-compat-expandedae-neoforge-1.21.1-0.1.0.jar` (24 KB) | Gradle 因 JDK21 toolchain 未探测/内存环境回退 javac；`--release 21` 编译通过。 |
| extendedae | 4020_ExtendedAE-1.21-2.2.25-neoforge.jar | OK | `build-javac/jars/tandem-compat-extendedae-neoforge-1.21.1-0.1.0.jar` (36 KB) | Gradle 因 JDK21 toolchain 未探测/内存环境回退 javac；`--release 21` 编译通过。 |
| farmersdelight | FarmersDelight-1.21.1-1.2.4a.jar | OK | `build-javac/jars/tandem-compat-farmersdelight-neoforge-1.21.1-0.1.0.jar` (15 KB) | Gradle 因 JDK21 toolchain 未探测/内存环境回退 javac；`--release 21` 编译通过。 |
| fluxnetworks | FluxNetworks-1.21.1-8.0.0.jar | OK | `build-javac/jars/tandem-compat-fluxnetworks-neoforge-1.21.1-0.1.0.jar` (19 KB) | 目标 jar 取自 CurseForge（1.21.1-8.0.0）。 |

**汇总：OK 44 / FAIL 0（共 44）。**

说明：

- Gradle 在本机无法自动发现 JDK 21 toolchain，且单模块 `compileJava` 约 4 分钟（另有其他仓库的 Gradle 进程占用），按任务约定回退 `javac --release 21`；classpath = NeoForge 21.1.215 userdev + `libs/tandem-api-1.0.0.jar` + 模块 `libs/*.jar`。
- 产物 jar 由编译出的 class + 展开占位符后的 `META-INF/neoforge.mods.toml` 打包，位于 `build-javac/jars/`；`build-javac/` 已在 `.gitignore` 中，不入库。
- 未执行 `clean`、全量 build，未 push，未启动游戏，未触碰 `tandem` 仓库或 `tandem-compat-wt-*`。
