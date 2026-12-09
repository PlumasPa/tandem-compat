# 1.21.1 NeoForge 真机验收报告（tandem-compat）

日期：2026-12-08
验收对象：`testpack-1211` + `tandem` 本体（NeoForge 21.1.265）
验收范围：适配器注册、`/tandem` 命令、8 个抽样模组读写

## 结论速览

| 项目 | 结果 |
|---|---|
| 服务端启动 | **成功**（分批启动；全量 181 jar 单次启动因内存不足失败） |
| 运行版本 | Minecraft 1.21.1 / **NeoForge 21.1.265** |
| 分批方案 | 全量无法在 16 GB 机器 + 并发客户端下启动，按功能分 3 批验收 |
| 已确认注册 provider | **33 个（去重）**：A 批 8 + B 批 13 + C 批 13（ae2 与 A 批重复） |
| provider 失败 | 三批运行时 `supports/describe/invoke` 均 `fail=0` |
| 8 个抽样 | 8/8 通过（Mekanism 写入走“触发动作”路径，见下） |
| 是否需要分批 | **需要**，且建议后续按批固化清单 |

## 1. 构建与版本

- `tandem/neoforge/build/libs/tandem-0.1.0+mc1.21.1.jar` 存在，时间 19:07:01，比 `neoforge/src`（13:20）新。
- 265 构建任务 `:core:jar :common:jar :api:jar :neoforge:jar` 于 20:38 `BUILD SUCCESSFUL`；`:neoforge:jar` UP-TO-DATE，产物即当前 jar。
- `tandem/gradle.properties` 在验收过程中被另一 agent 于 20:43 改回 `neo_version=21.1.215`（注释仍写 265）。按纪律未改文件，改用命令行覆盖：
  `gradlew ... -Pneo_version=21.1.265 :neoforge:runServer`
  启动日志确认加载 `neoforge-21.1.265.jar`，`/tandem status` 显示 `Loader: 21.1.265`。
- **遗留动作**：请负责本体的 agent 把 `gradle.properties` 的 `neo_version` 正式落为 `21.1.265`，否则下次 dev run 仍会回到 215。

## 2. 运行环境与启动

- dev server 目录 `tandem/neoforge/run/server`，mods 来自 `testpack-1211/mods`（181 jar）。
- 统一 `GRADLE_USER_HOME=E:\001MyWorkSpace\MC\gradle-home`，`--no-daemon --max-workers=1`。
- **全量启动失败（OOM，非模组问题）**：
  - `Xmx6G` 时 `Native memory allocation (mmap) failed ... G1 virtual space`，`error='页面文件太小' (DOS error/errno=1455)`。
  - 机器 16 GB，验收期间另有 2~3 个客户端/游戏测试 JVM 并发，系统可用内存仅约 2.1 GB。
  - 结论：全量 181 jar 在此机器、此并发条件下不可行，按纪律分批（每批 20~36 jar，`Xmx3G`）。
- 每次换批必须删除 `run/server/world`：不同模组集复用同一 world 会触发
  `IllegalStateException: Feature order cycle found`（worldgen 特征顺序冲突），换批后必现。
- RCON：默认 25575 被另一 agent 的 game-test 服务占用，改为 **25585**（仅测试环境改动）。

## 3. 分批与 provider 注册结果

### A 批（8 个抽样 + 前置，23 jar）

`/tandem compat list`：

```
ae2, create, industrialforegoing, mekanism, mysticalagriculture,
powah, refinedstorage, sophisticatedstorage   （8 个，全部 REGISTERED）
```

`/tandem compat status`：`providers=8`，每个 `supports=2/fail=0`，Mekanism `describe=2/fail=0`。

### B 批（科技/能源，去 oritech 后 37 jar）

```
appmek, fluxnetworks, generatorgalore, immeng, immersiveengineering,
justdirethings, laserio, mekanismgenerators, modern_industrialization,
nuclearcraft, pipez, pneumaticcraft, xnet              （13 个）
```

### C 批（AE2 家族 + 存储，36 jar）

```
advanced_ae, ae2, ae2additions, ae2wtlib, entangled, extendedae,
functionalstorage, hostilenetworks, megacells, merequester,
productivebees, projecte, storagedrawers            （13 个，ae2 与 A 批重复）
```

**去重合计 33 个 provider 完成真实注册并稳定运行。**

## 4. 失败模块与原因

### 4.1 适配器侧（可修复，建议改 jar 元数据/打包）

7 个适配器的 `versionRange` 被目标模组的 `1.21-` 前缀版本号误判，FML 将 `1.21-2.2.25-neoforge` 解析为主版本 `1.21`，导致 `[2.2,3)` 判定失败：

| 适配器 | 目标实际版本 | 声明区间 |
|---|---|---|
| extendedae | 1.21-2.2.25-neoforge | [2.2,3) |
| appflux | 1.21-2.1.5-neoforge | [2.1,3) |
| industrialforegoing | 1.21-3.6.27 | [3.6,3.7) |
| rftoolsstorage | 1.21-6.0.6 | [6.0,7.0) |
| productivebees | 1.21.1-13.13.0 | [13.11,14) |
| xnet | 1.21-7.0.10 | [7.0,8.0) |
| immeng | 1.21.1-1.1.0-beta | [1.1,2) |

验收处理：仅对运行目录内这 7 个 jar 的 `META-INF/neoforge.mods.toml` 将该依赖 `versionRange` 改为 `"*"`（不改业务代码），之后全部注册成功。
**建议**：打包脚本按“去前缀后的语义版本”生成区间，或对这类模组声明 `*`。

### 4.2 目标模组/包侧（前置缺失或版本不匹配，已记录并剔除）

| 模块 | 原因 | 处理 |
|---|---|---|
| eidolon/ars/malum/goety | 缺 curios（需 ≥9） | 已补 `curios 9.6.1` |
| AEAdditions/sliceanddice/create_jetpack/flightlib | 缺 kotlinforforge | 已补 5.13.0 |
| extendedae/appflux | 缺 glodium、guideme | 已补 |
| ae2/powah/MI | 缺 guideme≥21.1.19 | 已补 21.1.22 |
| mysticalagriculture/agradditions/automation | 缺 cucumber≥8.0.16 | 已补 8.0.16 |
| rftoolsstorage/xnet | 缺 rftoolsbase、mcjtylib | 已补 |
| draconicevolution/brandonscore | 缺 codechickenlib | 已补 4.6.1.529 |
| apotheosis/apothic_* | 需要 apothic_attributes/placebo 且版本比较受 `1.21.1-` 前缀影响；apothic_enchanting/spawners 版本也低于需求 | **剔除整链**（apotheosis/apothic_attributes/apothic_enchanting/apothic_spawners 及其适配器） |
| create_central_kitchen | 需 create_dragons_plus≥1.11.9、farmersdelight≥1.3.2，包内为 1.8.8/1.2.4a | 剔除 |
| mekmm | 硬绑 mekanism 10.7.17，包内 10.7.19.85 | 剔除 |
| industrialforegoingsouls / soulplied_energistics | 版本区间含 `1.21-` 前缀，判定失败 | 剔除 |
| gtceu 7.0.2 | 需更新版 ldlib（`UIEditor` 缺失），包内 ldlib 1.0.41 | 剔除 |
| create_new_age | 需 esl 1.0.3，Modrinth 对应项目为 eslium 且 FML 判为 invalid mod file | 剔除 |
| oritech | 运行时 `Feature order cycle found`（worldgen 冲突，新世界必现） | B 批剔除后启动成功 |
| naturesaura | 缺 patchouli（可补） | 本批未纳入 |
| 缺失目标（无 jar） | ae2ct/ae2importexportcard/ae2jeiintegration/ae2netanalyser/ae2things/croptopia/enderdrives/expandedae | 无目标可测，适配器不会激活 |

### 4.3 环境/流程问题

- `tandem` 的 MCP/skin HTTP 端口 18766 被另一实例占用：`HTTP port 18766 is in use; skin HTTP/MCP disabled`。因此只能走 RCON/控制台；适配器控制项（TOGGLE/DROPDOWN）无法从控制台直接调用，只能经 AI 工具/MCP。
- 误操作记录：清理残留 JVM 时，按命令行误杀了另一 agent 的客户端 `tandem-wt-client-ui1211` 一个进程（PID 48684）。后续改为只按 `legacyClassPath.file=...\tandem\neoforge\...` 精确匹配。
- 启动期 `BindException: Address already in use` 曾出现一次：上一批世界崩溃后 JVM 未退出并继续占用 25565，需按 classpath 精确清理后再启动。

## 5. 8 个抽样功能验收

方法：`/tandem cap inspect` 读取；`/tandem cap energy RECEIVE/GET` 或 `/tandem cap move` 写入；再 `GET/inspect` 回读。位置在地面层搭建测试方块。

| # | 模组 | 读取 | 写入/动作 | 回读 | 结果 |
|---|---|---|---|---|---|
| 1 | **AE2** | `ae2:chest` → item+energy，`0/1000`，`read_only=false` | `cap energy RECEIVE 500` | `stored=500/1000` | ✅ |
| 2 | **Mekanism** | `basic_energy_cube` → energy 只读视图 `0/1600000`；`energized_smelter` GUI 暴露 26 个控制项 | `use` 右键触发开 GUI；控制项可由 AI/MCP 调用 | `gui status`：`menu_open=true menu_type=mekanism:energy_cube`；控制列表读取成功 | ⚠️ 读/动作通过；`cap` 层写入不可用（FE 只读 + 侧配置默认 none），写控制需 AI 工具通道 |
| 3 | **Create** | `create:item_vault` → item，20 槽 | `cap move` 放入 3 stone | 槽 0 `minecraft:stone ×3` | ✅ |
| 4 | **Refined Storage** | `refinedstorage:controller` → energy `0/1000`，`read_only=false` | `RECEIVE 400` | `stored=400/1000` | ✅ |
| 5 | **Sophisticated Storage** | `sophisticatedstorage:chest` → item，27 槽 | `cap move` 放入 16 stone | 槽 0 `stone ×16` | ✅ |
| 6 | **Powah** | `powah:energy_cell_starter` → energy `0/1,000,000` | `RECEIVE 1000` | `stored=1000/1000000` | ✅ |
| 7 | **Mystical Agriculture** | `seed_reprocessor` → item+energy `0/80000` | `RECEIVE 4000` | `stored=4000/80000` | ✅ |
| 8 | **Industrial Foregoing** | `block_placer` → energy `0/10000`，`read_only=false` | `RECEIVE 2500` | `stored=2500/10000` | ✅ |

补充：`/tandem summon Tester`、`/tandem events`、`/tandem status`、`/tandem panel`、`/tandem gui open/snapshot` 均正常；`events` 正确记录 `summon Tester` 与 `Compat providers: 8`。

## 6. OOM / 崩溃记录

1. 全量 181 jar + Xmx6G：JVM native mmap 失败（页面文件/提交内存不足），未进入模组加载。
2. 全量 265 首次（加前置后）曾成功通过 pre-load，因 mod 构造期 `gtceu` NoClassDefFoundError 崩溃（后剔除）。
3. 换批不删世界：`Feature order cycle` 崩溃（worldgen），非适配器问题。
4. oritech：新世界仍稳定复现 `Feature order cycle`，判定为模组 worldgen 冲突，剔除后正常。
5. 无适配器自身异常：三批 `compat status` 中 `supports/describe/invoke fail=0`，日志无 `tandem-compat` ERROR。

## 7. 下一步

1. **修 4.1 的版本区间生成**（7 个已知案例 + 全量扫描同类 `1.21-` 前缀目标）。
2. 本体侧把 `gradle.properties` 的 `neo_version` 正式改为 `21.1.265`，避免 dev run 回退 215。
3. 补齐/对齐包内前置与版本：placebo/apothic_*、create_dragons_plus、farmersdelight、mekmm↔mekanism、ldlib、esl、oritech worldgen。
4. 为剩余未测适配器建立固定批次清单（建议 4 批，每批 ≤30 jar），并把“换批删 world”写入启动脚本。
5. 若要验收控制类能力（Mekanism/Create/Powah 的 TOGGLE/DROPDOWN），需启用 MCP 或提供 `/tandem control` 控制台入口；当前环境 MCP 端口被占用，只能验证到 capability 层。
6. 采样环境建议独立端口（RCON/HTTP）或按实例分配，避免与其他 agent 的 game-test 冲突。

## 附：本次使用的运行命令

```powershell
$env:JAVA_HOME="C:\Program Files\Java\graalvm-jdk-21.0.8+12.1"
$env:JAVA_TOOL_OPTIONS="-Xmx3G"   # 全量曾试 6G，OOM
gradlew.bat -g E:\001MyWorkSpace\MC\gradle-home --no-daemon --max-workers=1 `
  -Pneo_version=21.1.265 :neoforge:runServer
```

RCON：`127.0.0.1:25585`（测试改端口），密码见 `run/server/server.properties`。

---

# 8. 修复与复验（2026-12-08 23:08–23:16）

## 8.1 根因：两层问题，不只是“打包区间”

验收时只看到“改成 `*` 就能注册”，实际有两层：

1. **FML 的 optional 依赖也会硬校验。** `ModSorter` 用 Maven 区间比较模组完整版本号，
   `1.21-3.6.27` 被解析为主版本 `1.21`，于是 `[3.6,3.7)` 判为不支持，并累计到
   `Mod loading has failed`（日志：`Mod tandem_compat_xxx only supports ... Currently ... is 1.21-...`）。
   注意：不是“warning”，是加载失败；`*` 是唯一能让 FML 放行的声明。
2. **适配器自身的 `SimpleVersionRange` 也有同一 bug。** 它原先在第一个 `-` 处截断，
   `1.21-2.2.25-neoforge → 1.21`，即使 FML 放行，运行时 gate 仍会禁用适配器。
   （仓库里已有正确实现 `candidates()`，但只有 entangled/functionalstorage/laserio/pipez 4 个
   logistics 模块使用。）

因此只改 `gradle.properties` 或只改 toml 都不够。

## 8.2 代码与脚本修复

| 位置 | 修改 |
|---|---|
| `modules/**/SimpleVersionRange.java` | 同步 docs 里既有的 `candidates()` 实现到**全部 85 个模块**：按 `-`/`+` 逐段试后缀（`1.21-3.6.27 → 3.6.27`、`1.21.1-13.13.0 → 13.13.0`），不再把 MC 前缀当成主版本 |
| `modules/**/CompatMod.java`（16 个） | 目标版本带 MC 前缀的模块改用 `TARGET_VERSION_RANGE` 常量执行精确 gate（与 docs 第 2 节约定一致），不再读取 toml 的 `*` |
| `modules/**/neoforge.mods.toml`（16 个） | 目标 optional 依赖 `versionRange` 改为 `*`，避免 FML 用 Maven 解析 MC 前缀 |
| `modules/**/gradle.properties` | 新增 `compat_target_mod_version`（**真实上游版本，不带前缀**）；区间保持干净语义版本；6 个原先用 MC 形区间（`[1.21.1,1.21.2)` 等）的模块改为真实区间；`sophisticatedbackpacks`/`sophisticatedstorage` 的过期区间一并修正 |
| `build.gradle`（根） | 新增元数据契约：`compat_target_mod_range`/`compat_target_mod_version` 出现 `1.21-` 形端点/前缀时直接构建失败 |
| `build-javac/pack1211.py` | 新增 `--validate-only`、`--only=mod1,mod2`；从 `gradle.properties` 读取并校验：区间格式、`compat_target_mod_version ∈ range`、toml 与 `TARGET_VERSION_RANGE` 一致、打包后重读 toml、目标实际版本可被 gate 接受；修复旧式 `mandatory = true` 依赖被漏解析的问题 |
| `build-javac/assemble.py` | 依赖 `type` 大小写归一，`mandatory` 兼容 |

修复后的 7 个适配器：

| 适配器 | 上游版本（真实） | `gradle.properties` 区间 | 打包 toml | 运行时 gate |
|---|---|---|---|---|
| extendedae | 2.2.25 | `[2.2,3)` | `*` | `[2.2,3)` |
| appflux | 2.1.5 | `[2.1,3)` | `*` | `[2.1,3)` |
| industrialforegoing | 3.6.27 | `[3.6,3.7)` | `*` | `[3.6,3.7)` |
| rftoolsstorage | 6.0.6 | `[6.0,7.0)` | `*` | `[6.0,7.0)` |
| productivebees | 13.13.0 | `[13.11,14)` | `*` | `[13.11,14)` |
| xnet | 7.0.10 | `[7.0,8.0)` | `*` | `[7.0,8.0)` |
| immeng | 1.1.0-beta | `[1.1,2)` | `*` | `[1.1,2)` |

同类前缀目标全量扫描后一并修复：`bigreactors`、`create_diesel_generators`、
`create_mechanical_extruder`、`generatorgalore`、`merequester`、`tinkers`（target 实际是
`modernfoundry`），以及 apotheosis 链的 `apotheosis`/`apothic_enchanting`/`apothic_spawners`。
`pack1211.py --validate-only` 对 87 个模块输出 `VALIDATION OK`。

## 8.3 运行时复验（Xmx3G，分批，换批删 `run/server/world`）

**A 批（30 jar，含 tandem core）**：extendedae/appflux/industrialforegoing/rftoolsstorage/xnet/
immeng/merequester/productivebees/sophisticatedbackpacks/sophisticatedstorage + 目标与必需前置。

`/tandem compat status`：
`providers=10 covered_mods=[appflux, extendedae, immeng, industrialforegoing, merequester,
productivebees, rftoolsstorage, sophisticatedbackpacks, sophisticatedstorage, xnet]`，
10 个全部 REGISTERED，`supports/describe/invoke fail=0`。关键日志：

```
[extendedae] target 'extendedae' 1.21-2.2.25-neoforge is within supported range [2.2,3).
[appflux] target 'appflux' 1.21-2.1.5-neoforge is within supported range [2.1,3).
[industrialforegoing] target 'industrialforegoing' 1.21-3.6.27 is within supported range [3.6,3.7).
[rftoolsstorage] target 'rftoolsstorage' 1.21-6.0.6 is within supported range [6.0,7.0).
[xnet] target 'xnet' 1.21-7.0.10 is within supported range [7.0,8.0).
[productivebees] target 'productivebees' 1.21.1-13.13.0 is within supported range [13.11,14).
[immeng] target 'immeng' 1.1.0-beta is within supported range [1.1,2).
```

**B 批（11 jar）**：bigreactors / create_diesel_generators / generatorgalore。

`providers=3 covered_mods=[bigreactors, createdieselgenerators, generatorgalore]`，全部 REGISTERED，
`fail=0`；日志分别为 `1.21.1-2.4.28 ∈ [2.4,2.5)`、`1.21.1-1.3.16 ∈ [1.3,1.4)`、`1.21.1-1.3.4 ∈ [1.3,1.4)`。

两个同类适配器本轮无法真机复验（原因在包，不在适配器）：

- `tinkers`（modernfoundry）：前置 `Hilt 1.13` 在 NeoForge 21.1.265 下构造
  `TranslatableContents` 抛 `IllegalArgumentException`，服务端在注册命令时崩溃 → 需要更新 Hilt。
- `create_mechanical_extruder`：目标 mod 硬依赖 `mechanicals ≥1.1.2`，包内与 vendor 均无此 mod。

## 8.4 被剔除目标模组逐项结论

| 模块 | 根因 | 归属 | 修法 | 是否已修 | 证据 |
|---|---|---|---|---|---|
| apotheosis 整链 | Apotheosis 8.9.0 要求 `apothic_attributes ≥2.10.0`（包内缺；vendor 有 2.11.0）、`apothic_spawners ≥1.4.0`（包内 1.3.4）、`apothic_enchanting ≥1.6.2`（包内 1.5.3）。placebo 9.9.4 实际满足 `≥9.9.2`，不存在“placebo 解析失败” | **包版本**（3 个 apothic 前置过旧/缺失）+ 适配器元数据（前缀） | 包补 `apothic_attributes 2.11.0`，升级 spawners/enchanting；三个适配器已按 8.2 改为 `*` + 运行时 gate | 适配器已修；包未修 | `crash-2026-12-08_20.41.12`：`only supports apothic_enchanting 1.6.2 or above / Currently 1.5.3`、`requires apothic_attributes 2.10.0`；vendor `ApothicAttributes-1.21.1-2.11.0.jar` |
| create_central_kitchen | 目标要求 `create_dragons_plus ≥1.11.9`（包 1.8.8）、`farmersdelight ≥1.3.2`（包 1.2.4a） | **包版本** | 升级 CDP / FD；适配器 `[2.0,3.0)` 与 2.6.2b 匹配，无需改 | 未修（包） | `crash-..._20.41.12`：`requires create_dragons_plus 1.11.9 or above`、`only supports farmersdelight 1.3.2 or above` |
| mekmm | mekmm 1.2.3 的 toml 把 mekanism 精确锁到 `[10.7.17]`；包内 10.7.19.85 | **包/上游版本锁** | 结论：**不放宽适配器，也不降低全族**。保持 Mekanism 10.7.19（MekanismGenerators 同版本硬依赖），暂不纳入 mekmm，等上游出 10.7.19 构建；全族回退 10.7.17.83 虽 vendor 有 Mekanism，但缺同版 Generators，代价更大 | 未修（包） | `crash-..._21.04.09`：`Mod mekmm requires mekanism 10.7.17`；mekmm jar toml `versionRange = "[10.7.17]"` |
| gtceu 7.0.2 | 构造期 `NoClassDefFoundError: com/lowdragmc/lowdraglib/gui/editor/ui/UIEditor`；包内 ldlib 1.0.41 只有 `com/lowdragmc/lowdraglib/editor/ui/UIEditor`（少 `gui` 层），即 ldlib 与 gtceu 构建不配套 | **包版本** | 换用 gtceu 7.0.2 对应的 ldlib 版本（>1.0.41 或同构建号） | 未修（包） | `crash-..._21.15.49` 堆栈；ldlib jar 内类路径核对 |
| create_new_age | 目标要求 `esl [1.0.3]` 精确版本；包内没有 esl。验收用的 `eslium-4.9.0-alpha+1.21.1.jar` 是另一个项目且缺 `ModLoader`，不是 esl | **包选错文件** | 用 `vendor/mods/esl/neoforge/1.0.3/esl-neoforge-1.21.1-1.0.3+neoforge-mc1.21.1.jar`（modId `esl` = 1.0.3） | 未修（包，可一键补） | `crash-..._20.56.37`：`eslium-4.9.0-alpha+1.21.1.jar is not a valid mod file / Missing ModLoader`；vendor esl jar `mods.toml` 为 `esl 1.0.3` |
| oritech | 新世界 `Feature order cycle found`（deep_dark worldgen 源冲突），另有 `athena/owo/geckolib/architectury` 缺失 | **包/worldgen 冲突** | 包侧换 worldgen 组合或固定 seed/世界；适配器本身可注册（`[0.19,0.20)` 与 0.19.7 匹配） | 未修（包） | `log 2026-12-08-4`：`Feature order cycle ... deep_dark`；`crash-..._21.43.00` 缺 geckolib/architectury |
| soulplied_energistics | jar 版本就是 `1.0.3`（无前缀），真正失败是必需依赖 `industrialforegoingsouls ≥1.10.3` 缺失（包与 vendor 都没有） | **包缺 mod** | 补 `industrialforegoingsouls`；适配器 `[1.0,2)` 与 1.0.3 匹配，无需改 | 未修（包） | `crash-..._20.41.12`：`soulplied_energistics requires industrialforegoingsouls 1.10.3 or above`；jar `mods.toml` 版本 1.0.3 |

补充：`pack1211.py` 之前把旧式 `mandatory = true` 的依赖当成非必需，导致 pack 漏掉
`mcjtylib`/`rftoolsbase`/`glodium`/`guideme` 等真实前置，本次一并修复；A 批复验因此能正常加载。

## 8.5 结论

- 7 个目标适配器的元数据 bug 已修复并真机注册（A 批）。
- 同类前缀问题共 16 个模块一次性修复；`--validate-only` 可防回归。
- 其余被剔除的 7 项均判定为**包/上游版本问题**，不是适配器逻辑问题；`mekmm` 的结论是锁包
  （保持 Mekanism 10.7.19、暂不纳入 mekmm），不建议放宽到跨小版本。


---

# 9. 包侧修复复验（2026-12-09 01:25–02:15）

环境：Minecraft 1.21.1 / NeoForge 21.1.265（dev `:neoforge:runServer`），`-Xmx3G`，
每批换批前删除 `run/server/world`，RCON `127.0.0.1:25585`。所有批次 ≤ 25 jar（含 tandem 本体）。
日志：`E:\001MyWorkSpace\MC\build-logs\batch-*.log`。

## 9.1 分批结果

| 批次 | jar 数 | 内容 | 结果 |
| --- | --- | --- | --- |
| A | 10 | apotheosis 链（Apotheosis 8.9.0 / Placebo 9.9.4 / ApothicAttributes 2.11.0 / ApothicSpawners 1.4.0 / ApothicEnchanting 1.6.4 / curios 9.6.1）+ 3 适配器 | `providers=3`：apotheosis / apothic_enchanting / apothic_spawners 全部 REGISTERED |
| B（首次） | 11 | create + CDP 1.11.9 + FD 1.3.4 + cck 2.6.2b + 4 适配器 | 4 个适配器 REGISTERED；`Done` 后 GameTest 扫描崩溃：缺 `hearthandharvest` 类 |
| B（第二次） | 12 | 追加 hearthandharvest 1.4.3 | 仍崩溃：缺 `culturaldelights` 类 |
| B3 | 15 | 追加 culturaldelights 0.19.8 / rusticdelight 1.7.1 / festive_delight 2.0.0 | `Done`，`providers=4`：create / create_central_kitchen / create_dragons_plus / farmersdelight |
| C（首次） | 5 | gtceu 7.0.2 + ldlib 1.0.35.a + configuration 3.1.1 + 适配器 | `UIEditor` 缺失已消失、gtceu 适配器 REGISTERED；但 GTCEu 构造期崩溃 `ClientLevel ... invalid dist DEDICATED_SERVER` |
| C2 | 5 | gtceu 7.0.1 | 同一错误（非版本问题） |
| C3 | 5 | gtceu 7.0.1 + NeoForge **21.1.215** | 同一错误（非 NeoForge 265 回归） |
| D | 15 | create_new_age 1.2.0 + esl 1.0.3 + soulplied 1.0.3 + industrialforegoingsouls 1.10.7 + industrialforegoing 3.6.27 + ae2 19.2.20 等 | `providers=2`：create_new_age / soulplied_energistics |
| E（首次） | 7 | oritech 0.19.7 + architectury/athena/owo/geckolib + 适配器 | 适配器 REGISTERED；新世界 `Feature order cycle found ... deep_dark`（仅这几个 mod 也复现） |
| E2 | 7 | oritech 1.2.14 + 适配器 | FML 预加载直接拒绝：`only supports oritech 0.19 or above, and below 0.20` |
| E3 | 6 | oritech 1.2.14，去掉 oritech 适配器 | `Done`，无 Feature order cycle（证明 0.19.x worldgen bug 在 1.2.x 已修复） |
| F | 24 | A + B3 合并 | `providers=7`，7 个全部 REGISTERED，`supports/describe/invoke fail=0`，无崩溃 |

## 9.2 现在能注册的 provider（去重 9 个）

```
apotheosis, apothic_enchanting, apothic_spawners, create,
create_central_kitchen, create_dragons_plus, farmersdelight,
create_new_age, soulplied_energistics
```

- F 批同时注册 7 个（apotheosis 三件 + create 四件），D 批注册 2 个（create_new_age / soulplied）。
- `/tandem compat status` 每个 provider `supports=0/fail=0 describe=0/fail=0 invoke=0/fail=0`。
- 关键日志：
  - `[tandem_compat_apothic_spawners] target 'apothic_spawners' 1.4.0 is within supported range [1.3,2).`
  - `[tandem_compat_apothic_enchanting] target 'apothic_enchanting' 1.6.4 is within supported range [1.5,2).`
  - `[tandem_compat_create_dragons_plus] target 'create_dragons_plus' 1.11.9 is within supported range [1.8,1.12).`
  - `[tandem_compat_farmersdelight] target 'farmersdelight' 1.3.4 is within supported range [1.2,2).`
  - `[tandem_compat_create_central_kitchen] target 'create_central_kitchen' 2.6.2b is within supported range [2.0,3.0).`
  - `[tandem_compat_create_new_age] provider 'tandem-compat:create-new-age' REGISTERED`
  - `[tandem_compat_soulplied_energistics] provider 'tandem-compat:soulplied_energistics' REGISTERED`

## 9.3 仍无法在主包加载的目标（包/上游问题）

| 目标 | 结论 | 证据 |
| --- | --- | --- |
| gtceu 7.0.1/7.0.2 | **上游 bug**。LDLib 换成 1.0.35.a 后 `UIEditor` 已解决（适配器 REGISTERED），但 GTCEu `CommonInit.init` → `FusionReactorMachine.registerFusionTier` 触发 `ClientLevel` dist 校验崩溃；GitHub #4155 同现象，215/265 均复现 | `batch-C.log` / `batch-C2.log` / `batch-C3.log` |
| oritech 0.19.7 | **worldgen bug**。单独 0.19.7 + 4 个前置仍 `Feature order cycle found ... deep_dark`；1.2.14 修复但超出适配器区间 | `batch-E.log` / `batch-E3.log` |
| mekmm 1.2.3 | jar 硬锁 mekanism `[10.7.17]`，主包 10.7.19.85 | `crash-2026-12-08_21.04.09` + jar toml |
| modernfoundry（tinkers） | Hilt 1.13 在 21.1.265 命令注册崩溃 | 8.3 记录 |
| croptopia / occultism | 必需前置 `epherolib` / `modonomicon`+`smartbrainlib` 未随包 | pack1211 `TARGET_EXCLUDES` |

以上均**未放入主包**（`pack.json.excludedTargets`），对应适配器保留但 inert；
`mekmm` 与 `oritech` 按任务要求走单独测试包。

## 9.4 意外发现并修复的包问题

`create_central_kitchen 2.6.2b` 的 GameTest 类会无条件加载 `hearthandharvest` / `culturaldelights` 等
可选联动类，缺失时服务器在 `Done` 之后崩溃。已把 `hearthandharvest 1.4.3`、`culturaldelights 0.19.8`、
`rusticdelight 1.7.1`、`festive_delight 2.0.0` 作为额外依赖加入主包（`EXTRA_TARGETS`），B3 批验证通过。

## 9.5 文件

- 包清单：`testpack-1211/pack.json`（205 = 87 compat + 118 目标/依赖；`excludedTargets` 6 项）
- 文档：`tandem-compat/docs/PACK-1211.md` 第 8 节；`tandem-compat/docs/PACK-1211-MISSING.md`（上一轮补齐记录）
- 打包脚本：`tandem-compat/build-javac/pack1211.py`（`VERSION_PINS` / `TARGET_EXCLUDES` / `EXTRA_TARGETS` / wrapper jar 解析）、`assemble.py`
- 适配器区间：`modules/{apothic_enchanting,apothic_spawners,farmersdelight,create_dragons_plus}/neoforge/1.21.1/gradle.properties` + `CompatMod.java`
- 新增 vendor：`vendor/mods/{apothic_spawners,apothic_enchanting,create_dragons_plus,farmersdelight,industrialforegoingsouls,hearthandharvest,culturaldelights,rusticdelight,festive_delight}/...`
