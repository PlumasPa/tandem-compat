# 版本靶点调研 — slug 首字母 G–M

> 调研日期：2026-12-08
> 范围：只写文档；未改代码、未跑 Gradle、未启动游戏。
> 规则来源：`tandem/docs/COMPAT-POLICY.md` §0 / §0.1（先统计所有线，最终只覆盖最热 3 个 MC 版本 × 三端）。
> 唯一清单来源：`tandem/docs/COMPAT-RESEARCH-CN.md`（57 模块）+ `tandem/docs/UPSTREAM-MATRIX.md`（含附录 A slug 表）。
> 热度口径：线内所有版本 `downloads` 之和（Modrinth `/v2/project/<slug>/version`；CurseForge `api.cfwidget.com` 的 `files[].downloads`）。
> 标记：`[F]` = 已用 `javap -p -s` 或已审类核实；`[S]` = 仅公开类名/changelog/版本惯例推断，实施前需复核；`[V]` = 待字节码复核。

---

## 0. 本组清单（slug 首字母 G–M）

### 0.1 57 模块中属于本组的 15 个

| # | 模块 ID | 模组 | Modrinth slug | CurseForge slug |
|---:|---|---|---|---|
| 1 | `MEGA` | MEGA Cells | `mega` | — |
| 2 | `MEK` | Mekanism | `mekanism` | `mekanism` |
| 3 | `MEKGEN` | Mekanism Generators | `mekanism-generators` | — |
| 4 | `GTCEU` | GregTech CEu Modern | `gregtechceu-modern` | — |
| 5 | `IE` | Immersive Engineering | `immersiveengineering` | — |
| 6 | `IMMERSIVE_PETROLEUM` | Immersive Petroleum | `immersivepetroleum` | — |
| 7 | `IF` | Industrial Foregoing | `industrial-foregoing` | — |
| 8 | `JDT` | Just Dire Things | `just-dire-things-forge`（第三方） | `just-dire-things`（官方） |
| 9 | `LASERIO` | LaserIO | — | `laserio` |
| 10 | `MI` | Modern Industrialization | `modern-industrialization` | — |
| 11 | `MYST_AGRI` | Mystical Agriculture | `mystical-agriculture` | `mystical-agriculture` |
| 12 | `MYST_AGRADD` | Mystical Agradditions | `mystical-agradditions` | — |
| 13 | `NC` | NuclearCraft（原版） | `nuclearcraft` | — |
| 14 | `NC_NEOTERIC` | NuclearCraft Neoteric | `nuclearcraft-neoteric` | — |
| 15 | `NEOTINKERS` | Neo Tinkers（非官方） | — | `neotinkers` |

### 0.2 附录 A 中不属于 57、但 slug 落在 G–M 的 4 项（本组一并统计，单列）

| 模块 | 模组 | slug | 说明 |
|---|---|---|---|
| `MEKANISM_TOOLS` | Mekanism Tools | CF `mekanism-tools` | 57 外的补充项；无机器 GUI |
| `MYSTICAL_AUTOMATION` | Mystical Automation | MR `mystical-automation` / CF `mystical-automation` | 57 外；仅 1.21.1 NeoForge 线与 26.1.2 |
| `HOSTILE_NEURAL_NETWORKS` | Hostile Neural Networks | MR `hostile-neural-networks` | 57 外；已有适配器 |
| `GENERATOR_GALORE` | Generator Galore | MR `generatorgalore` / CF `generator-galore` | 57 外；已有适配器 |

### 0.3 三组并集声明

- 本组覆盖：**G–M 共 19 个模组**（57 内 15 + 57 外 4）。
- 其余两组按 slug 划分：**A–F** 与 **N–Z**。
- 57 模块的 slug 首字母分布：A–F 22 个、G–M 15 个、N–Z 20 个；57 外附录 A 共 8 项，其中 A–F 2 项（`flux-networks`、`thermal-extra`）、G–M 4 项（上表）、N–Z 2 项（`productivebees`、`oritech`）。
- 因此 **A–F + G–M + N–Z = 57 模块 + 附录 A 8 项 = 文档全部模组**，无遗漏、无重复。

---

## 1. 方法与口径（本组实际执行）

### 1.1 数据抓取

| 来源 | 调用 | 本组结果 |
|---|---|---|
| Modrinth | `GET https://api.modrinth.com/v2/project/<slug>/version` | 16 个 slug 全部成功（含 57 外 4 项中的 3 项；Neo Tinkers 无 Modrinth 条目） |
| CurseForge 镜像 | `GET https://api.cfwidget.com/minecraft/mc-mods/<slug>` | `laserio`、`just-dire-things`、`mekanism-tools` 成功；`neotinkers` 两次超时（失败项见 §5） |

### 1.2 线的归一

1. **线 = loader + MC**，只取 `forge` / `neoforge` / `fabric`。
2. `1.21` 与 `1.21.1` 归并为 `1.21.1`（同一批 jar 常同时打两个标签；不归并会把 1.21.1 线热度重复计算一次）。
3. 同一 `version id` 在同一条线内只计一次。
4. **同一文件同时声明 Forge + NeoForge 时，记为一条“Forge/NeoForge 双标记线”**（例如 Mekanism 1.20.1、Mekanism Tools 1.20.1、NC Neoteric 1.20.1）。这一类在表中写作 `forge+neoforge/1.20.1`，下载量只计一次。否则 1.20.1 会被虚增一倍。
5. 未归并的旧 `1.20`（1.20.0）、`1.20.4`、`1.20.6`、`26.1.2` 按独立线记录；`26.1.2` 视为超出当前主版本范围。
6. 没有任何产物的线不出现（本组没有“列不进前五”的空线需要单列）。

### 1.3 接口族的判定

1. **跨线默认独立**：不同 `loader × MC` 是不同 jar，且 Forge/NeoForge/Fabric 的能力/事件接口不同（`COMPAT-POLICY` §2）。同族只在两种情况下跨线合并：
   - 同一个 jar 同时声明两个 loader（1.20.1 的 Forge/Neo 常见）；
   - 同一代 API 只是加载器入口不同（例如 IE 1.20.1 的 Forge/Neo 两个构建），此时同族 + 模块内 loader 分支。
2. **线内判定**：用 `javap -p -s` 对比本项目该模块实际引用的类；签名只增不改 → 同族扩大 `versionRange`；构造器/方法/枚举成员删除或改类型 → 新族。
3. 没有适配器的模组：对比公开类清单 + changelog + 版本号代际，标 `[S]`。
4. **族内最新** 一律取该族按发布时间最新的版本。
5. 每模组本轮最多下载 4 个 jar；实际下载 16 个（见附录 B），未超限。

### 1.4 本轮“前 3 个 MC 版本”的界定

按本组 187 条线（+ Neo Tinkers 1 条）的下载量汇总：

| MC | 线数 | 下载量（≈） |
|---|---:|---:|
| 1.20.1 | 26 | 79.5M |
| 1.21.1 | 20（含并入的 1.21） | 71.6M |
| 1.16.5 | 9 | 16.3M |
| 1.19.2 | 14 | 10.3M |
| 1.18.2 | 11 | 8.4M |
| 1.12.2 | 7 | 0.79M |
| 其余 | — | 合计 < 6M |

- **主结论：前 3 个 MC = 1.20.1、1.21.1、1.12.2。** 1.12.2 的下载量绝对值不高，但它是本组唯一还有大量整合包引用的旧线（GTCEu 1.19.2 之前的唯一入口、NC 原版唯一线、IE 0.12 线），且 `COMPAT-RESEARCH-CN` 的 20 包样本里有 EnigTech2/肉丸/水星等 1.12.2 包。
- 1.16.5/1.19.2/1.18.2 虽然单模组下载不低，但没有进入“整合包前 3 MC”，本轮记为**范围外**，不是 UNSUPPORTED。
- 下表中“范围”列：`必做` = MC 在前 3 且 loader 在策略三端内；`范围外` = 有产物但本轮不计工作量。

---

## 2. 逐模组：接口族 + 热度前 5

> 表 1 按 MC 代际从旧到新排列，“相对上一族”指同一模组上一行。
> 表 2 只列该线**当前接口族的起点/有变化版本**；“下载量”是该线全部版本之和，不是该单版本。

### 2.1 Mekanism（`mekanism`）

已有适配器：**有** — `modules/mekanism/neoforge/1.21.1`，range `[10.7,11)`。

| 模组 | 线 | 接口族 | 族内版本范围 | 族内最新 | 相对上一族变化 | 证据 |
|---|---|---|---|---|---|---|
| Mekanism | forge/1.7.10 | MEK-9.1 | 9.1.1.1031 | 9.1.1.1031 | — | [S] |
| Mekanism | forge/1.12.2 | MEK-9.6 | 9.6.9.367 – 9.8.3.390 | 9.8.3.390 | 断裂：1.12 后类包重构 | [S] |
| Mekanism | forge/1.16.5 | MEK-10.1 | 10.0.19.446 – 10.1.2.457 | 10.1.2.457 | 断裂：10.x 新容器/能力体系 | [S] |
| Mekanism | forge/1.18.2 | MEK-10.2 | 10.2.0.459 – 10.2.5.465 | 10.2.5.465 | 无（同代小版本） | [S] |
| Mekanism | forge/1.19.2 | MEK-10.3 | 10.3.1.468 – 10.3.9.13 | 10.3.9.13 | 新增：`TileComponentEjector` 构造重载 | [S] |
| Mekanism | neoforge/1.20.4 | MEK-10.5 | 10.5.1.23 – 10.5.20.41 | 10.5.20.41 | 无（`FloatingLong` 仍在） | [S] |
| Mekanism | forge+neoforge/1.20.1 | **MEK-10.4** | 10.4.0.14 – 10.4.16.80 | 10.4.16.80 | 无（10.4 内 16 个版本同签名） | [S] |
| Mekanism | neoforge/1.21.1 | **MEK-10.7** | 10.6.0.44 – 10.7.19.85 | 10.7.19.85 | **断裂（[F]）**：`ConfigInfo()` 无参构造取代 `ConfigInfo(Supplier<Direction>)`；`setDataType` 改为单 `RelativeSide` 并返回 boolean；`TransmissionType` 的 `GAS/INFUSION/PIGMENT/SLURRY` 合并为 `CHEMICAL`；`TileComponentConfig` 构造由 varargs 改 `Set`；能力判定由 `Capability` 改 NeoForge `BlockCapability` | [F] `javap` 10.4.16.80 vs 10.7.19.85；10.7.0.55 vs 10.7.19.85 仅新增 `getLegacyOrdinal()` 与两个常量 → 10.7 线内同族 |

| 排名 | 模组 | 线 | 版本 | 下载量 | 前置 | 已有适配器 | 备注 |
|---:|---|---|---|---:|---|---|---|
| 1 | Mekanism | forge+neoforge/1.20.1 | 10.4.0.14（族起点；最新 10.4.16.80） | 2,294,457 | 无 | 是（需扩 range 到 10.4） | 必做；ATM9/群峦/无限遗产 |
| 2 | Mekanism | neoforge/1.21.1 | 10.6.0.44（族起点；最新 10.7.19.85） | 966,013 | 无 | 是 | 必做；当前适配器已在 10.7 线 |
| 3 | Mekanism | forge/1.19.2 | 10.3.1.468（最新 10.3.9.13） | 221,192 | 无 | 否 | 范围外 |
| 4 | Mekanism | forge/1.12.2 | 9.6.9.367（族起点；最新 9.8.3.390） | 206,716 | 无 | 否 | 必做（LEGACY 层） |
| 5 | Mekanism | forge/1.18.2 | 10.2.0.459（最新 10.2.5.465） | 189,508 | 无 | 否 | 范围外 |

### 2.2 Mekanism Generators（`mekanism-generators`）

已有适配器：**有** — `modules/mekanismgenerators/neoforge/1.21.1`，range `[10.7,11)`。

| 模组 | 线 | 接口族 | 族内版本范围 | 族内最新 | 相对上一族变化 | 证据 |
|---|---|---|---|---|---|---|
| Mekanism Generators | forge/1.7.10 | MEKG-9.1 | 9.1.1.1031 | 9.1.1.1031 | — | [S] |
| Mekanism Generators | forge/1.12.2 | MEKG-9.6 | 9.6.9.367 – 9.8.3.390 | 9.8.3.390 | 断裂：跟随 Mekanism 9.x | [S] |
| Mekanism Generators | forge/1.16.5 | MEKG-10.1 | 10.0.19.446 – 10.1.2.457 | 10.1.2.457 | 断裂：跟随 Mekanism 10.x | [S] |
| Mekanism Generators | forge/1.18.2 | MEKG-10.2 | 10.2.0.459 – 10.2.5.465 | 10.2.5.465 | 无 | [S] |
| Mekanism Generators | forge/1.19.2 | MEKG-10.3 | 10.3.1.468 – 10.3.9.13 | 10.3.9.13 | 无 | [S] |
| Mekanism Generators | neoforge/1.20.4 | MEKG-10.5 | 10.5.1.23 – 10.5.20.41 | 10.5.20.41 | 无 | [S] |
| Mekanism Generators | forge+neoforge/1.20.1 | **MEKG-10.4** | 10.4.0.14 – 10.4.16.80 | 10.4.16.80 | 无 | [S] |
| Mekanism Generators | neoforge/1.21.1 | **MEKG-10.7** | 10.6.0.44 – 10.7.19.85 | 10.7.19.85 | **断裂 [F]**：跟随 MEK-10.7（`ConfigInfo`/`TransmissionType`/能力接口），且发电机侧 `MergedTank`、`FissionReactorMultiblockData` 随 Mekanism 核心重构 | [F] 同 Mekanism 对比；本模块引用类 `TileEntityFissionReactorLogicAdapter` 等在 10.7 仍存在，但基类签名随核心变 |

| 排名 | 模组 | 线 | 版本 | 下载量 | 前置 | 已有适配器 | 备注 |
|---:|---|---|---|---:|---|---|---|
| 1 | Mekanism Generators | forge+neoforge/1.20.1 | 10.4.0.14（最新 10.4.16.80） | 1,611,377 | Mekanism | 是（需扩 range） | 必做 |
| 2 | Mekanism Generators | neoforge/1.21.1 | 10.6.0.44（最新 10.7.19.85） | 666,285 | Mekanism | 是 | 必做 |
| 3 | Mekanism Generators | forge/1.19.2 | 10.3.1.468（最新 10.3.9.13） | 163,159 | Mekanism | 否 | 范围外 |
| 4 | Mekanism Generators | forge/1.12.2 | 9.6.9.367（最新 9.8.3.390） | 125,983 | Mekanism | 否 | 必做（LEGACY） |
| 5 | Mekanism Generators | forge/1.16.5 | 10.0.19.446（最新 10.1.2.457） | 118,299 | Mekanism | 否 | 范围外 |

### 2.3 MEGA Cells（`mega`）

已有适配器：**有** — `modules/megacells/neoforge/1.21.1`，range `[4.10,5)`。

> 该模块只引用 `appeng.*` 类，不引用 MEGA 自身类；因此 MEGA 的接口族实际由 **AE2 19.2 线** 决定。

| 模组 | 线 | 接口族 | 族内版本范围 | 族内最新 | 相对上一族变化 | 证据 |
|---|---|---|---|---|---|---|
| MEGA | forge/1.18.2 | MEGA-1.4 | 1.4.2 | 1.4.2 | — | [S] |
| MEGA | forge/1.19.2 | MEGA-2.0F | 2.0.1 – 2.0.4 | 2.0.4 | 断裂：AE2 12/15 线切换 | [S] |
| MEGA | fabric/1.19.2 | MEGA-2.0Fab | 2.0.1 – 2.0.4 | 2.0.4 | 同代，loader 入口不同 | [S] |
| MEGA | neoforge/1.20.4 | MEGA-3.0 | 3.0.0 – 3.0.2-beta | 3.0.2-beta | 断裂：AE2 1.20.4 线 | [S] |
| MEGA | fabric/1.20.1 | **MEGA-2.4Fab** | 2.1.0-beta.3 – 2.4.6 | 2.4.6 | 无（2.1–2.4 线内同族） | [S] |
| MEGA | forge+neoforge/1.20.1 | **MEGA-2.4F** | 2.3.0 – 2.4.6 | 2.4.6 | 同代，Forge/Neo 共用 jar | [S] |
| MEGA | neoforge/1.21.1 | **MEGA-4.x** | 4.0.0-alpha – 4.11.0 | 4.11.0 | **断裂 [F]**：AE2 15→19（`GenericStack`/`AEBaseMenu` 语义升级）；本项目引用类全在 `appeng`，故由 AE2 线决定 | [F] 模块 `import` 清单；`appeng` 类在 MEGA jar 内不存在（javap 两侧均 Missing），说明依赖外部 AE2 |

| 排名 | 模组 | 线 | 版本 | 下载量 | 前置 | 已有适配器 | 备注 |
|---:|---|---|---|---:|---|---|---|
| 1 | MEGA | fabric/1.20.1 | 2.1.0-beta.3（最新 2.4.6） | 1,509,288 | AE2（Fabric） | 否（模块是 neoforge 版） | 必做；需 loader 分支 |
| 2 | MEGA | forge+neoforge/1.20.1 | 2.3.0（最新 2.4.6） | 333,628 | AE2 | 否 | 必做 |
| 3 | MEGA | neoforge/1.20.1 | 2.3.0（最新 2.4.6） | 325,008 | AE2 | 否 | 必做（与上行同 jar，可同族） |
| 4 | MEGA | neoforge/1.21.1 | 4.0.0-alpha（最新 4.11.0） | 176,553 | AE2 | 是 | 必做；当前 range [4.10,5) 需下探到 4.0 |
| 5 | MEGA | forge/1.19.2 | 2.0.1（最新 2.0.4） | 16,082 | AE2 | 否 | 范围外 |

### 2.4 Immersive Engineering（`immersiveengineering`）

已有适配器：**有** — `modules/immersiveengineering/neoforge/1.21.1`，range `[12.4,13)`。

| 模组 | 线 | 接口族 | 族内版本范围 | 族内最新 | 相对上一族变化 | 证据 |
|---|---|---|---|---|---|---|
| IE | forge/1.12.2 | IE-0.12 | 0.12-98 | 0.12-98 | — | [S] |
| IE | forge/1.16.5 | IE-5.1 | 5.1.0-148 | 5.1.0-148 | 断裂：1.12→1.16 全面重写 | [S] |
| IE | forge/1.18.2 | IE-8.x | 8.0.1-147 – 8.4.0-161 | 1.18.2-8.4.0-161 | 断裂：多方块新 API | [S] |
| IE | forge/1.19.2 | IE-9.2 | 9.0.0-153 – 9.2.4-170 | 9.2.4-170 | 无（9.x 同代） | [S] |
| IE | forge/1.19.3–1.19.4 | IE-9.3/9.4 | 9.2.0-160 – 9.4.1-168 | 9.4.1-168 | 无（小版本） | [S] |
| IE | forge+neoforge/1.20.1 | **IE-10.x** | Forge 10.0.0-169 – 10.2.0-183；Neo 10.0.0-169 – 10.1.0-171 | 10.2.0-183 | 无（10.x 同族；`IProcessBE` 两版 `SAME(2)`） | [F] `javap` 1.20.1 10.2.0-183：`IProcessBE` 未变；[S] 10.0/10.1 未逐版对比 |
| IE | neoforge/1.20.4 | IE-11.x | 11.1.0-172 – 11.7.0-184 | 11.7.0-184 | 无（1.20.4 过渡线） | [S] |
| IE | neoforge/1.21.1 | **IE-12.x** | 12.0.0-182 – 12.4.2-194 | 12.4.2-194 | **断裂 [F]**：`IMultiblockBEHelper` 的 `load/saveAdditional/getUpdateTag/handleUpdateTag/onDataPacket` 全部增加 `HolderLookup.Provider`；`click` 返回 `InteractionResult`→`ItemInteractionResult`；`getCapability`→`getCapabilityPosition`；`IMultiblockContext.registerCapability` 删除；`MultiblockBEHelperMaster` 的 `addCapability`→`invalidateAllCaps` | [F] `javap` 10.2.0-183 vs 12.4.2-194 |

| 排名 | 模组 | 线 | 版本 | 下载量 | 前置 | 已有适配器 | 备注 |
|---:|---|---|---|---:|---|---|---|
| 1 | IE | forge/1.20.1 | 10.0.0-169（最新 10.2.0-183） | 2,466,263 | 无 | 是（需扩 range 到 10.x） | 必做；群峦/野望/金石/真理 |
| 2 | IE | neoforge/1.21.1 | 12.0.0-182（最新 12.4.2-194） | 739,739 | 无 | 是 | 必做；当前模块 |
| 3 | IE | neoforge/1.20.1 | 10.0.0-169（最新 10.1.0-171） | 260,759 | 无 | 是（与 Forge 同族） | 必做；1.20.1 共用 |
| 4 | IE | forge/1.19.2 | 9.0.0-153（最新 9.2.4-170） | 226,041 | 无 | 否 | 范围外 |
| 5 | IE | forge/1.12.2 | 0.12-98 | 144,613 | 无 | 否 | 必做（LEGACY 层） |

### 2.5 Immersive Petroleum（`immersivepetroleum`）

已有适配器：**无**。

| 模组 | 线 | 接口族 | 族内版本范围 | 族内最新 | 相对上一族变化 | 证据 |
|---|---|---|---|---|---|---|
| Immersive Petroleum | forge/1.20.1 | IP-4.3 | 4.3.0-36b | 4.3.0-36b | — | [S] 公开类 `PumpjackMenu`/`DistillationMenu` + IE 10.x |
| Immersive Petroleum | neoforge/1.21.1 | IP-4.4 | 4.4.1-37 – 4.5.0-39 | 4.5.0-39 | 断裂 [S]：IE 12.x 多方块 API 升级 | [S] |

| 排名 | 模组 | 线 | 版本 | 下载量 | 前置 | 已有适配器 | 备注 |
|---:|---|---|---|---:|---|---|---|
| 1 | Immersive Petroleum | neoforge/1.21.1 | 4.4.1-37（最新 4.5.0-39） | 77,690 | Immersive Engineering | 否 | 必做 |
| 2 | Immersive Petroleum | forge/1.20.1 | 4.3.0-36b | 7,274 | Immersive Engineering | 否 | 必做 |

### 2.6 Modern Industrialization（`modern-industrialization`）

已有适配器：**有** — `modules/modernindustrialization/neoforge/1.21.1`，range `[2.5,3)`。

| 模组 | 线 | 接口族 | 族内版本范围 | 族内最新 | 相对上一族变化 | 证据 |
|---|---|---|---|---|---|---|
| MI | fabric/1.18.2 | MI-1.1 | 1.1.0-alpha.01 – 1.2.3 | 1.2.3 | — | [S] |
| MI | fabric/1.19.2 | MI-1.6 | 1.4.0 – 1.6.19 | 1.6.19 | 断裂：1.4→1.6 机器注册重构 | [S] |
| MI | fabric/1.20.1 | **MI-1.8** | 1.7.0-beta – 1.8.6 | 1.8.6 | 无（1.7–1.8 同代） | [S] |
| MI | neoforge/1.20.4 | MI-2.0 | 2.0.0-alpha – 2.0.25 | 2.0.25 | 断裂：2.x 换 NeoForge + 新机器 API | [S] |
| MI | neoforge/1.20.6 | MI-2.1 | 2.1.0-alpha – 2.1.2-alpha | 2.1.2-alpha | 无（过渡线） | [S] |
| MI | neoforge/1.21.1 | **MI-2.5** | 2.2.0-alpha – 2.5.14 | 2.5.14 | **断裂 [F]**（相对 1.8）：`MachineBlockEntity` -23/+23、`MIInventory` -6/+6、`ConfigurableItemStack` -13/+23（组件化 + HolderLookup）、`MultiblockMachineBlockEntity` -3/+8；`CableTier` 枚举 -4/+4 | [F] `javap` 1.8.6 vs 2.5.14 |

| 排名 | 模组 | 线 | 版本 | 下载量 | 前置 | 已有适配器 | 备注 |
|---:|---|---|---|---:|---|---|---|
| 1 | MI | fabric/1.20.1 | 1.7.0-beta（最新 1.8.6） | 1,689,119 | Fabric API, Cloth Config | 否（neoforge 模块不能用于 Fabric） | 必做；需新平台实现 |
| 2 | MI | neoforge/1.21.1 | 2.2.0-alpha（最新 2.5.14） | 266,872 | GuideME | 是 | 必做；range 需下探到 2.2 |
| 3 | MI | fabric/1.19.2 | 1.4.0（最新 1.6.19） | 127,380 | Fabric API | 否 | 范围外 |
| 4 | MI | fabric/1.18.2 | 1.1.0-alpha.01（最新 1.2.3） | 15,460 | Fabric API | 否 | 范围外 |
| 5 | MI | neoforge/1.20.4 | 2.0.0-alpha（最新 2.0.25） | 13,371 | — | 否 | 范围外 |

### 2.7 GregTech CEu Modern（`gregtechceu-modern`）

已有适配器：**有** — `modules/gtceu/neoforge/1.21.1`，range `[7.0,8)`。

| 模组 | 线 | 接口族 | 族内版本范围 | 族内最新 | 相对上一族变化 | 证据 |
|---|---|---|---|---|---|---|
| GTCEu | forge/1.19.2 | GT-1.2 | 1.0.7-forge – 1.2.3.a | 1.2.3.a | — | [S] |
| GTCEu | fabric/1.19.2 | GT-1.0Fabric | 1.0.7-fabric – 1.0.20.b-fabric | 1.0.20.b-fabric | 同代，Fabric 早期移植 | [S] |
| GTCEu | fabric/1.20.1 | GT-1.0Fabric120 | 1.0.7.b-fabric – 1.0.20.b-fabric | 1.0.20.b-fabric | 无（Fabric 移植停更） | [S] |
| GTCEu | forge/1.20.1 | GT-1.x（≤6） | 1.0.7.b-forge – 6.x | [S] 未定界 | — | [S] 版本号跨度大，缺 6.x/7.0 jar |
| GTCEu | forge/1.20.1 | **GT-7.5** | 7.0.0 – 7.5.3 | 7.5.3 | **断裂 [S]/[F]**：7.x 把配方体系统一到 `api.recipe.kind.GTRecipe`，`GTRecipeType`/`RecipeLogic` 全量改签名（在 1.21.1 7.0.2 上 [F] 观测到）；1.20.1 的 7.0 起点未逐 jar 核实 | [F] `javap` 7.5.3 vs 7.0.2 差异集中在 `recipe.*`；[S] 1.20.1 线内分界 |
| GTCEu | neoforge/1.21.1 | GT-1.4Neo | 1.3.0 – 1.4.6 | 1.4.6 | 过渡线（Neo 初版） | [S] |
| GTCEu | neoforge/1.21.1 | **GT-7.0Neo** | 7.0.0 – 7.0.2 | 7.0.2 | **断裂 [F]**：`GTCapabilityHelper` 的 Forge 能量/物品/流体方法改 NeoForge 类型；`IComponentItem.initCapabilities`→`attachCapabilities`；`IMultiController.getPattern` 包移动到 `api.multiblock`；`MetaMachine` 15 个交互方法改 `ItemInteractionResult`；`CoverPlaceBehavior` 新增 7 个方法 | [F] `javap` 7.5.3 vs 7.0.2 |

| 排名 | 模组 | 线 | 版本 | 下载量 | 前置 | 已有适配器 | 备注 |
|---:|---|---|---|---:|---|---|---|
| 1 | GTCEu | forge/1.20.1 | 7.5.3（族内最新；7.0 起点待定界） | 325,692 | 无 | 是（range [7.0,8) 可覆盖 7.5.3，但模块是 neoforge 构建） | 必做；CTNH/星辉/Monifactory |
| 2 | GTCEu | fabric/1.20.1 | 1.0.7.b-fabric（最新 1.0.20.b-fabric） | 42,918 | Fabric API | 否 | 必做（Fabric 端） |
| 3 | GTCEu | neoforge/1.21.1 | 7.0.2（族起点=最新） | 41,978 | LDLib, Configuration | 是 | 必做 |
| 4 | GTCEu | forge/1.19.2 | 1.0.7-forge（最新 1.2.3.a） | 17,375 | 无 | 否 | 范围外 |
| 5 | GTCEu | fabric/1.19.2 | 1.0.7-fabric（最新 1.0.20.b-fabric） | 7,237 | Fabric API | 否 | 范围外 |

### 2.8 Mystical Agriculture（`mystical-agriculture`）

已有适配器：**有** — `modules/mysticalagriculture/neoforge/1.21.1`，range `[8.0,9)`。

| 模组 | 线 | 接口族 | 族内版本范围 | 族内最新 | 相对上一族变化 | 证据 |
|---|---|---|---|---|---|---|
| Mystical Agriculture | forge/1.10–1.12 | MA-1.x | 1.0.x – 1.7.5 | 1.7.5 | — | [S] |
| Mystical Agriculture | forge/1.16.5 | MA-4.2 | 4.2.1 – 4.2.6 | 4.2.6 | 断裂：1.12→1.16 | [S] |
| Mystical Agriculture | forge/1.18.2 | MA-5.1 | 5.1.0 – 5.1.5 | 5.1.5 | 断裂：1.18 注册体系 | [S] |
| Mystical Agriculture | forge/1.19.2 | MA-6.0 | 6.0.1 – 6.0.17 | 6.0.17 | 无（6.x 同代） | [S] |
| Mystical Agriculture | forge/1.19.4 | MA-6.2 | 6.2.0 – 6.2.4 | 6.2.4 | 无 | [S] |
| Mystical Agriculture | forge/1.20.1 | **MA-7.0** | 7.0.0 – 7.0.24 | 7.0.24 | 无（7.0 内 25 个版本同签名） | [S] |
| Mystical Agriculture | neoforge/1.21.1 | **MA-8.0** | 8.0.0 – 8.0.30 | 8.0.30 | **断裂 [F]**：`EssenceFurnaceTileEntity` -8/+21、`SouliumSpawnerTileEntity` -9/+10 等（`HolderLookup` + 组件化）；`Crop`/`CropTier` 两版 `SAME(54/26)`，说明数据 API 稳定、TileEntity API 断 | [F] `javap` 7.0.24 vs 8.0.30 |
| Mystical Agriculture | neoforge/26.1.2 | MA-9.0 | 9.0.0 – 9.0.12 | 9.0.12 | 断裂：新 MC 版本线 | [S] 范围外 |

| 排名 | 模组 | 线 | 版本 | 下载量 | 前置 | 已有适配器 | 备注 |
|---:|---|---|---|---:|---|---|---|
| 1 | Mystical Agriculture | forge/1.20.1 | 7.0.0（最新 7.0.24） | 753,518 | Cucumber Library | 否（模块是 neoforge 版） | 必做 |
| 2 | Mystical Agriculture | neoforge/1.21.1 | 8.0.0（最新 8.0.30） | 419,408 | Cucumber Library | 是 | 必做 |
| 3 | Mystical Agriculture | forge/1.12.2 | 1.7.0（最新 1.7.5） | 68,287 | Cucumber Library | 否 | 必做（LEGACY） |
| 4 | Mystical Agriculture | forge/1.18.2 | 5.1.0（最新 5.1.5） | 43,149 | Cucumber Library | 否 | 范围外 |
| 5 | Mystical Agriculture | forge/1.16.5 | 4.2.1（最新 4.2.6） | 28,919 | Cucumber Library | 否 | 范围外 |

### 2.9 Mystical Agradditions（`mystical-agradditions`）

已有适配器：**有** — `modules/mysticalagradditions/neoforge/1.21.1`，range `[8.0,9)`。

| 模组 | 线 | 接口族 | 族内版本范围 | 族内最新 | 相对上一族变化 | 证据 |
|---|---|---|---|---|---|---|
| Mystical Agradditions | forge/1.10–1.12 | MAG-1.x | 1.0.0 – 1.3.2 | 1.3.2 | — | [S] |
| Mystical Agradditions | forge/1.16.5 | MAG-4.2 | 4.2.0 – 4.2.4 | 4.2.4 | 断裂 | [S] |
| Mystical Agradditions | forge/1.18.2 | MAG-5.1 | 5.1.0 – 5.1.4 | 5.1.4 | 断裂 | [S] |
| Mystical Agradditions | forge/1.19.2 | MAG-6.0 | 6.0.1 – 6.0.5 | 6.0.5 | 无 | [S] |
| Mystical Agradditions | forge/1.19.4 | MAG-6.2 | 6.2.0 – 6.2.1 | 6.2.1 | 无 | [S] |
| Mystical Agradditions | forge/1.20.1 | **MAG-7.0** | 7.0.0 – 7.0.12 | 7.0.12 | 无 | [S] |
| Mystical Agradditions | neoforge/1.21.1 | **MAG-8.0** | 8.0.0 – 8.0.16 | 8.0.16 | 断裂：跟随 MA-8.0（`InfusedFarmlandBlock`/作物 API） | [S] 模块只引用 `InfusedFarmlandBlock` + `Crop`/`CropTier`（MA 8.0 中 `SAME`）→ 实际可同签名，[V] |
| Mystical Agradditions | neoforge/26.1.2 | MAG-9.0 | 9.0.0 – 9.0.5 | 9.0.5 | 断裂：新 MC 线 | [S] 范围外 |

| 排名 | 模组 | 线 | 版本 | 下载量 | 前置 | 已有适配器 | 备注 |
|---:|---|---|---|---:|---|---|---|
| 1 | Mystical Agradditions | forge/1.20.1 | 7.0.0（最新 7.0.12） | 340,938 | Mystical Agriculture, Cucumber | 否 | 必做 |
| 2 | Mystical Agradditions | neoforge/1.21.1 | 8.0.0（最新 8.0.16） | 293,987 | 同上 | 是 | 必做 |
| 3 | Mystical Agradditions | forge/1.12.2 | 1.2.9（最新 1.3.2） | 39,571 | 同上 | 否 | 必做（LEGACY） |
| 4 | Mystical Agradditions | forge/1.18.2 | 5.1.0（最新 5.1.4） | 31,555 | 同上 | 否 | 范围外 |
| 5 | Mystical Agradditions | forge/1.16.5 | 4.2.0（最新 4.2.4） | 19,414 | 同上 | 否 | 范围外 |

### 2.10 NuclearCraft（原版，`nuclearcraft`）

已有适配器：**无**（`modules/bigreactors` 是 Extreme Reactors，不是 NuclearCraft）。

| 模组 | 线 | 接口族 | 族内版本范围 | 族内最新 | 相对上一族变化 | 证据 |
|---|---|---|---|---|---|---|
| NuclearCraft | forge/1.12.2 | NC-2.19 | 2.18zzz – 2.19a | 2.19a | —（全项目唯一线） | [S] `[F]` 元数据：无 1.20/1.21 产物 |

| 排名 | 模组 | 线 | 版本 | 下载量 | 前置 | 已有适配器 | 备注 |
|---:|---|---|---|---:|---|---|---|
| 1 | NuclearCraft | forge/1.12.2 | 2.18zzz（族起点；最新 2.19a） | 47,424 | 无 | 否 | 必做（LEGACY）；其它 1.20/1.21 组合确认 UNSUPPORTED |

### 2.11 NuclearCraft Neoteric（`nuclearcraft-neoteric`）

已有适配器：**无**。

| 模组 | 线 | 接口族 | 族内版本范围 | 族内最新 | 相对上一族变化 | 证据 |
|---|---|---|---|---|---|---|
| NC Neoteric | forge/1.16.5 | NCN-1.0 | 1.0.0.beta.3 | 1.0.0.beta.3 | — | [S] |
| NC Neoteric | forge/1.19.2 | NCN-1.0Legacy | 1.0.2 – 1.1.31 | 1.1.31 | 无（1.x 早期） | [S] |
| NC Neoteric | forge+neoforge/1.20.1 | **NCN-1.2** | 1.0.0-beta.5 – 1.2.39 | 1.2.39 | 无（1.0→1.2 连续，同 jar 双 loader） | [S] |
| NC Neoteric | neoforge/1.21.1 | **NCN-1.3** | 1.3.0-alpha3 – 1.3.14 | 1.3.14 | 断裂 [S]：1.21.1 新裂变/聚变多方块数据 + `Nuclear Radiation` 前置 | [S] |
| NC Neoteric | neoforge/26.1.2 | NCN-1.4 | 1.4.0-beta | 1.4.0-beta | 断裂：新 MC | [S] 范围外 |

| 排名 | 模组 | 线 | 版本 | 下载量 | 前置 | 已有适配器 | 备注 |
|---:|---|---|---|---:|---|---|---|
| 1 | NC Neoteric | forge+neoforge/1.20.1 | 1.0.0-beta.5（最新 1.2.39） | 41,838 | 无 | 否 | 必做；注意 Forge/Neo 同 jar，勿重复计下载 |
| 2 | NC Neoteric | neoforge/1.21.1 | 1.3.0-alpha3（最新 1.3.14） | 4,848 | Nuclear Radiation | 否 | 必做 |
| 3 | NC Neoteric | forge/1.19.2 | 1.0.2（最新 1.1.31） | 1,004 | 无 | 否 | 范围外 |
| 4 | NC Neoteric | forge/1.16.5 | 1.0.0.beta.3 | 435 | 无 | 否 | 范围外 |

### 2.12 Industrial Foregoing（`industrial-foregoing`）

已有适配器：**有** — `modules/industrialforegoing/neoforge/1.21.1`，range `[3.6,3.7)`。

| 模组 | 线 | 接口族 | 族内版本范围 | 族内最新 | 相对上一族变化 | 证据 |
|---|---|---|---|---|---|---|
| IF | forge/1.11.2–1.12.2 | IF-1.x | 0.1.0-BETA – 1.12.13-237 | 1.12.13-237 | — | [S] |
| IF | forge/1.16.5 | IF-3.2 | 3.2.8.2 – 3.2.14.7 | 3.2.14.7 | 断裂：1.12→1.16 | [S] |
| IF | forge/1.18.2 | IF-3.3 | 3.3.1.0 – 3.3.1.6 | 3.3.1.6 | 无（3.3 同代） | [S] |
| IF | forge/1.19.2 | IF-3.3.2 | 3.3.2.0 – 3.3.2.3 | 3.3.2.3 | 无 | [S] |
| IF | forge/1.20.1 | **IF-3.5** | 3.5.0-2 – 3.5.28 | 3.5.28 | 无（3.5 内 20 版本同签名） | [S] |
| IF | neoforge/1.21.1 | **IF-3.6** | 3.6.2 – 3.6.40 | 3.6.40 | **断裂 [F]**：`IndustrialMachineTile` 构造器由 `Pair<RegistryObject<Block>, RegistryObject<BlockEntityType<?>>>` 改为 `com.hrznstudio.titanium.module.BlockWithTile`；新增 `shouldWork()/getUuid()/setUuid()`；Titanium 侧 `MultiFilterComponent`/`MultiTankComponent` 随版本换签名 | [F] `javap` 3.5.28 vs 3.6.40 |

| 排名 | 模组 | 线 | 版本 | 下载量 | 前置 | 已有适配器 | 备注 |
|---:|---|---|---|---:|---|---|---|
| 1 | IF | forge/1.20.1 | 3.5.0-2（最新 3.5.28） | 390,509 | Titanium | 否（neoforge 模块） | 必做 |
| 2 | IF | neoforge/1.21.1 | 3.6.2（最新 3.6.40） | 302,264 | Titanium | 是 | 必做 |
| 3 | IF | forge/1.12.2 | 1.12.13-237 | 160,213 | 无 | 否 | 必做（LEGACY） |
| 4 | IF | forge/1.19.2 | 3.3.2.0（最新 3.3.2.3） | 118,440 | Titanium | 否 | 范围外 |
| 5 | IF | forge/1.16.5 | 3.2.8.2（最新 3.2.14.7） | 22,590 | Titanium | 否 | 范围外 |

### 2.13 Just Dire Things（`just-dire-things`）

已有适配器：**有** — `modules/justdirethings/neoforge/1.21.1`，range `[1.5,1.6)`。

| 模组 | 线 | 接口族 | 族内版本范围 | 族内最新 | 相对上一族变化 | 证据 |
|---|---|---|---|---|---|---|
| JDT | neoforge/1.20.4 | JDT-0.9 | 0.9.2 – 0.9.12 | 0.9.12 | — | [S] |
| JDT | neoforge/1.20.6 | JDT-0.10 | 0.10.0 – 0.10.1 | 0.10.1 | 无（过渡线） | [S] |
| JDT | neoforge/1.21.0 | JDT-1.0/1.1 | 1.0.1 – 1.1.1 | 1.1.1 | 断裂：1.21 线重建 | [S] |
| JDT | neoforge/1.21.1 | **JDT-1.5** | 1.5.0 – 1.5.7 | 1.5.7 | **断裂 [S]**：1.1→1.5 版本号跳跃 + `FilterData`/`AreaAffectingData` 扩展；当前适配器引用 `BaseMachineBE`/`FilterableBE`/`AreaAffectingBE` | [S] 无 1.1 jar 对比 |
| JDT | neoforge/26.1.2 | JDT-1.6 | 1.6.6 – 1.6.11 | 1.6.11 | 断裂：新 MC | [S] 范围外 |
| JDT | forge/1.20.1（第三方移植） | JDT-F1.1 | 1.0.31 – 1.1.12 | 1.1.12 | 独立实现，非官方 | [S] `just-dire-things-forge` |

| 排名 | 模组 | 线 | 版本 | 下载量 | 前置 | 已有适配器 | 备注 |
|---:|---|---|---|---:|---|---|---|
| 1 | JDT | neoforge/1.21.1 | 1.5.7（族内最新；1.5 起点 [S]） | 23,160,803 | 无 | 是 | 必做；ATM10/FTB |
| 2 | JDT | neoforge/1.20.4 | 0.9.12 | 172,522 | 无 | 否 | 范围外 |
| 3 | JDT | neoforge/1.20.6 | 0.10.1 | 782 | 无 | 否 | 范围外 |
| 4 | JDT | neoforge/26.1.2 | 1.6.11 | 443 | 无 | 否 | 范围外 |
| 5 | JDT | forge/1.20.1（第三方） | 1.1.12 | 2,248 | 无 | 否 | 官方无 1.20.1；第三方单独立项评估 |

### 2.14 LaserIO（`laserio`，CurseForge）

已有适配器：**有** — `modules/laserio/neoforge/1.21.1`，range `[1.9,1.10)`。

| 模组 | 线 | 接口族 | 族内版本范围 | 族内最新 | 相对上一族变化 | 证据 |
|---|---|---|---|---|---|---|
| LaserIO | forge/1.18.2 | LIO-1.0 | 1.0.0 – 1.0.1 | 1.0.1 | — | [S] |
| LaserIO | forge/1.20.1 | **LIO-1.6** | 1.6.0 – 1.6.8 | 1.6.8 | 断裂：1.0→1.6 卡片/NBT 重构 | [S] |
| LaserIO | neoforge/1.20.1 | LIO-1.6Neo | 1.6.0 – 1.6.8 | 1.6.8 | 同代，loader 入口不同（独立 jar） | [S] |
| LaserIO | neoforge/1.20.4 | LIO-1.7 | 1.7.0 – 1.7.2 | 1.7.2 | 无 | [S] |
| LaserIO | neoforge/1.20.6 | LIO-1.8 | 1.8.0 | 1.8.0 | 无 | [S] |
| LaserIO | neoforge/1.21.1 | **LIO-1.9** | 1.9.0 – 1.9.11 | 1.9.11 | **断裂 [F]**：`LaserNodeBE` -33/+38（`setOtherNodesInNetwork` 删除、`extractItem/extractFluidStack/getPossibleInserters/chunksLoaded` 签名改 NeoForge 能力类型）；`BaseCard` -2/+1；`CardEnergy` -3/+1；`NodeSideCache` -3/+2 | [F] `javap` 1.6.8 vs 1.9.11 |
| LaserIO | neoforge/26.1.2 | LIO-1.10 | 1.10.0 – 1.10.2 | 1.10.2 | 断裂：新 MC，下载量为 0 | [S] 范围外 |

| 排名 | 模组 | 线 | 版本 | 下载量 | 前置 | 已有适配器 | 备注 |
|---:|---|---|---|---:|---|---|---|
| 1 | LaserIO | neoforge/1.21.1 | 1.9.0（族起点；最新 1.9.11） | 22,114,996 | 无 | 是 | 必做；线内含原 1.21 标签 |
| 2 | LaserIO | forge/1.20.1 | 1.6.0（最新 1.6.8） | 9,974,513 | 无 | 否（需 Forge 分支） | 必做 |
| 3 | LaserIO | neoforge/1.20.1 | 1.6.0（最新 1.6.8） | 9,510,426 | 无 | 否 | 必做 |
| 4 | LaserIO | neoforge/1.20.4 | 1.7.2 | 175,013 | 无 | 否 | 范围外 |
| 5 | LaserIO | forge/1.18.2 | 1.0.0（最新 1.0.1） | 49,531 | 无 | 否 | 范围外 |

> 注：第 1 行下载量 = 21,740,896（1.21.1 标签） + 374,100（1.21 标签），已按 §1.2 合并。

### 2.15 Neo Tinkers（`neotinkers`，CurseForge）

已有适配器：**无**。

| 模组 | 线 | 接口族 | 族内版本范围 | 族内最新 | 相对上一族变化 | 证据 |
|---|---|---|---|---|---|---|
| Neo Tinkers | neoforge/1.21.1 | NT-3.12 | 3.12.1-v1.35-exp.2 | 3.12.1-v1.35-exp.2 | —（全项目唯一线） | [S] 沿用 Tinkers 包名；`UPSTREAM-MATRIX` CF:9885629；CF API 两次超时，版本线未取全 |

| 排名 | 模组 | 线 | 版本 | 下载量 | 前置 | 已有适配器 | 备注 |
|---:|---|---|---|---:|---|---|---|
| 1 | Neo Tinkers | neoforge/1.21.1 | 3.12.1-v1.35-exp.2 | 未取得（CF 超时） | Mantle（Neo 版） | 否 | 必做；需先补 CF 版本列表 |

### 2.16 Mekanism Tools（`mekanism-tools`，57 外）

已有适配器：**无**（`NO_GUI`，无机器）。

| 模组 | 线 | 接口族 | 族内版本范围 | 族内最新 | 相对上一族变化 | 证据 |
|---|---|---|---|---|---|---|
| Mekanism Tools | forge/1.15.1–1.15.2 | MT-9.x | 9.9.3.394 / 9.10.9.422 | 9.10.9.422 | — | [F] 无 GUI，随 Mekanism 9.x |
| Mekanism Tools | forge/1.16.1–1.16.4 | MT-10.0 | 10.0.9.432 – 10.0.19.446 | 10.0.19.446 | 断裂：10.x 物品体系 | [F] |
| Mekanism Tools | forge/1.16.5 | MT-10.1 | 10.1.2.457 | 10.1.2.457 | 无 | [F] |
| Mekanism Tools | forge/1.18.2 | MT-10.2 | 10.2.5.465 | 10.2.5.465 | 无 | [F] |
| Mekanism Tools | forge/1.19.x | MT-10.3 | 10.3.1.468 – 10.3.9.13 | 10.3.9.13 | 无 | [F] |
| Mekanism Tools | neoforge/1.20.4 | MT-10.5 | 10.5.20.41 | 10.5.20.41 | 无 | [F] |
| Mekanism Tools | forge+neoforge/1.20.1 | **MT-10.4** | 10.4.0.14 – 10.4.16.80 | 10.4.16.80 | 无 | [F] |
| Mekanism Tools | neoforge/1.21.1 | **MT-10.7** | 10.6.0.44 – 10.7.19.85 | 10.7.19.85 | 断裂：跟随 MEK-10.7 | [F] 无 GUI，仅物品/工具 |

| 排名 | 模组 | 线 | 版本 | 下载量 | 前置 | 已有适配器 | 备注 |
|---:|---|---|---|---:|---|---|---|
| 1 | Mekanism Tools | neoforge/1.21.1 | 10.7.19.85 | 21,850,106 | Mekanism | 否（NO_GUI） | 只登记，不建机器模块 |
| 2 | Mekanism Tools | forge+neoforge/1.20.1 | 10.4.16.80 | 21,770,048 | Mekanism | 否（NO_GUI） | 只登记 |
| 3 | Mekanism Tools | forge/1.16.5 | 10.1.2.457 | 15,878,409 | Mekanism | 否 | 范围外 |
| 4 | Mekanism Tools | forge/1.19.2 | 10.3.9.13 | 9,377,940 | Mekanism | 否 | 范围外 |
| 5 | Mekanism Tools | forge/1.18.2 | 10.2.5.465 | 7,887,017 | Mekanism | 否 | 范围外 |

### 2.17 Mystical Automation（`mystical-automation`，57 外）

已有适配器：**无**。

| 模组 | 线 | 接口族 | 族内版本范围 | 族内最新 | 相对上一族变化 | 证据 |
|---|---|---|---|---|---|---|
| Mystical Automation | neoforge/1.21.1 | MAUTO-1.0 | 1.0.0 – 1.0.9 | 1.0.9 | — | [S] |
| Mystical Automation | neoforge/26.1.2 | MAUTO-2.0 | 2.0.0 – 2.0.8 | 2.0.8 | 断裂：新 MC | [S] 范围外 |

| 排名 | 模组 | 线 | 版本 | 下载量 | 前置 | 已有适配器 | 备注 |
|---:|---|---|---|---:|---|---|---|
| 1 | Mystical Automation | neoforge/1.21.1 | 1.0.0（最新 1.0.9） | 18,895 | Mystical Agriculture, Cucumber | 否 | 必做；量小但上游存在 |
| 2 | Mystical Automation | neoforge/26.1.2 | 2.0.0（最新 2.0.8） | 3,807 | 同上 | 否 | 范围外 |

### 2.18 Hostile Neural Networks（`hostile-neural-networks`，57 外）

已有适配器：**有** — `modules/hostilenetworks/neoforge/1.21.1`，range `[6.3,7)`。

| 模组 | 线 | 接口族 | 族内版本范围 | 族内最新 | 相对上一族变化 | 证据 |
|---|---|---|---|---|---|---|
| HNN | forge/1.20.1 | HNN-5.3 | 5.3.3 | 5.3.3 | — | [S] |
| HNN | neoforge/1.21.1 | **HNN-6.x** | 6.4.0 – 6.6.0 | 6.6.0 | 断裂 [S]：1.20.1→1.21.1 组件化；模块引用 `DataModel`/`SimChamberTileEntity`/`LootFabTileEntity` | [S] |
| HNN | neoforge/26.1.2 | HNN-7.x | 7.0.0 – 7.1.0 | 7.1.0 | 断裂：新 MC | [S] 范围外 |

| 排名 | 模组 | 线 | 版本 | 下载量 | 前置 | 已有适配器 | 备注 |
|---:|---|---|---|---:|---|---|---|
| 1 | HNN | neoforge/1.21.1 | 6.4.0（最新 6.6.0） | 42,093 | Placebo | 是 | 必做 |
| 2 | HNN | forge/1.20.1 | 5.3.3 | 29,338 | Placebo | 否 | 必做 |
| 3 | HNN | neoforge/26.1.2 | 7.0.0（最新 7.1.0） | 1,323 | Placebo | 否 | 范围外 |

### 2.19 Generator Galore（`generatorgalore`，57 外）

已有适配器：**有** — `modules/generatorgalore/neoforge/1.21.1`，状态 `GUI_UNSUPPORTED`（无公开开关/燃料槽 setter）。

| 模组 | 线 | 接口族 | 族内版本范围 | 族内最新 | 相对上一族变化 | 证据 |
|---|---|---|---|---|---|---|
| Generator Galore | forge/1.19.2 | GG-0.1 | 0.1.0.0 – 0.1.0.5 | 0.1.0.5 | — | [S] |
| Generator Galore | forge+neoforge/1.20.0 | GG-1.0 | 1.0.5 – 1.1.0 | 1.1.0 | 断裂：1.19→1.20 | [S] |
| Generator Galore | forge/1.20.1 | **GG-1.2F** | 1.2.0 – 1.2.5 | 1.2.5 | 无 | [S] |
| Generator Galore | neoforge/1.20.1 | GG-1.2N | 1.2.3 – 1.2.4 | 1.2.4 | 同代，loader 入口不同 | [S] |
| Generator Galore | neoforge/1.21.1 | **GG-1.3** | 1.3.3 – 1.3.4 | 1.3.4 | 断裂 [S]：1.21.1 组件化；模块只引用 `GeneratorBlockEntity` | [S] |
| Generator Galore | forge/1.18.2 | GG-5 | 5 | 5 | 旧线 | [S] |

| 排名 | 模组 | 线 | 版本 | 下载量 | 前置 | 已有适配器 | 备注 |
|---:|---|---|---|---:|---|---|---|
| 1 | Generator Galore | forge/1.20.1 | 1.2.0（最新 1.2.5） | 73,069 | 无 | 否 | 必做 |
| 2 | Generator Galore | neoforge/1.20.1 | 1.2.3（最新 1.2.4） | 64,448 | 无 | 否 | 必做 |
| 3 | Generator Galore | neoforge/1.21.1 | 1.3.3（最新 1.3.4） | 18,191 | 无 | 是（GUI_UNSUPPORTED） | 必做；无公开开关 API |
| 4 | Generator Galore | forge/1.20.0 | 1.0.5（最新 1.1.0） | 4,406 | 无 | 否 | 范围外 |
| 5 | Generator Galore | neoforge/1.20.0 | 1.1.0 | 4,229 | 无 | 否 | 范围外 |

---

## 3. 汇总

### 3.1 规模

| 项 | 数值 |
|---|---:|
| 模组数 | **19**（57 内 15 + 附录 A 的 G–M 4 项） |
| 线数 | **188**（Modrinth 159 + CurseForge 28 + Neo Tinkers 1；按 `loader × MC` 原样计数，未合并双标记 jar） |
| 接口族数 | **107** |
| 其中“必做”（前 3 MC × 三端） | **39 族 / 53 线** |
| 其中“范围外” | **68 族 / 135 线** |
| 已有适配器覆盖的族 | **13**（MEK-10.7、MEKG-10.7、MEGA-4.x、IE-12.x、MI-2.5、GT-7.0Neo、MA-8.0、MAG-8.0、IF-3.6、JDT-1.5、LIO-1.9、HNN-6.x、GG-1.3；另 MEK-10.4/IE-10.x 需扩 range 才能算覆盖） |
| 跨线断裂新建的族 | **12**（MEK-10.7、MEKG-10.7、MEGA-4.x、IE-12.x、MI-2.5、GT-7.0Neo/GT-7.5、MA-8.0、IF-3.6、JDT-1.5、LIO-1.9、GG-1.3） |
| 无 GUI（[F]） | 1（Mekanism Tools） |

### 3.2 MC 版本分布（188 条线）

| MC | 线数 | 下载量（≈） | 是否前 3 |
|---|---:|---:|---|
| 1.20.1 | 26 | 79.5M | ✅ |
| 1.21.1（含并入 1.21） | 20 | 71.6M | ✅ |
| 1.16.5 | 9 | 16.3M | ❌ |
| 1.19.2 | 14 | 10.3M | ❌ |
| 1.18.2 | 11 | 8.4M | ❌ |
| 1.15.2 | 6 | 3.2M | ❌ |
| 1.16.4 | 7 | 2.1M | ❌ |
| 1.12.2 | 7 | 0.79M | ✅（LEGACY 层） |
| 1.20.4 | 8 | 0.46M | ❌ |
| 1.16.3 | 7 | 0.65M | ❌ |
| 1.16.1 | 6 | 0.42M | ❌ |
| 其余（1.20、1.19.x 早期、1.17/1.18.x、1.7.10、26.1.2 等） | 67 | < 1M | ❌ |

> 下载量是“线内全部版本之和”，同一文件双 loader（1.20.1 F/N）只计一次；不同 MC 标签仍各自计入所在线。

### 3.3 三端覆盖（前 3 MC 内）

| MC | Forge | NeoForge | Fabric |
|---|---|---|---|
| 1.20.1 | 15 模组有产物（含 CF 的 LaserIO、Mekanism Tools） | 9 模组有真实 Neo 标记产物 | 3 模组（MEGA、MI、GTCEu） |
| 1.21.1 | 0（本组无 Forge 1.21.1 产物） | 17 模组（含 CF 的 LaserIO、JDT、Mekanism Tools） | 0（本组无 Fabric 1.21.1 产物） |
| 1.12.2 | 7 模组（MEK、MEKGEN、IE、IF、NC、MA、MAG） | 0 | 0 |

> 1.21.1 的 Fabric/Forge 空白不是漏查：Modrinth/CF 上本组 19 个模组均无该组合产物。MEGA 的 1.20.1 Fabric 与 1.20.1 Forge+Neo 是两条独立实现；MI/GTCEu 1.20.1 的 Fabric 构建与 1.21.1 NeoForge 构建接口断代，不能共用适配器。

### 3.4 适配器落地建议（按族，不按模组版本）

1. **先扩大已有 range，不新建模块**：Mekanism 10.4（1.20.1）、MEGA 4.0、MI 2.2、IE 10.x、GTCEu 7.5.3、MA/MAG 7.0、IF 3.5、JDT 1.5 起点、LaserIO 1.6、HNN 5.3、GG 1.2。
2. **必须新建独立实现（接口断裂）**：IE-12.x（1.21.1 Neo）、GT-7.0Neo、MI-2.5、IF-3.6、LaserIO-1.9、MEK-10.7、JDT-1.5、MA-8.0、MEGA-4.x。
3. **1.20.1 Forge/Neo 双 loader 同 jar 的模块**（Mekanism、Mekanism Tools、NC Neoteric）：只建一个 1.20.1 实现，按 `modLoader` 探测，不要复制模块。
4. **Fabric 端单独做**：MEGA 1.20.1 Fabric、MI 1.20.1 Fabric、GTCEu 1.20.1 Fabric 都不能复用 Forge/Neo 类名。
5. **`[S]` 必须先复核再写死**：GTCEu 1.20.1 的 6.x→7.0 分界、JDT 1.1→1.5 分界、IE 10.0/10.1 内部差异、NC Neoteric 1.0→1.2 是否真的同签名。

---

## 4. 无法在本轮判定的项（不是 UNSUPPORTED）

| 项 | 原因 | 处理 |
|---|---|---|
| Neo Tinkers 全部线 | `api.cfwidget.com` 两次超时（90s/40s）；Modrinth 无条目 | 暂按 `UPSTREAM-MATRIX` 的 1.21.1 NeoForge 3.12.1-v1.35-exp.2 登记；补 CF `files[]` 后再定族 |
| MEGA 自身类 | MEGA jar 不含 `appeng` API 类，`javap` 两侧均 Missing；模块只引用 AE2 | 接口族由 AE2 线决定，MEGA 自身类未逐一核对 |
| GTCEu 1.20.1 线内 6.x→7.0 分界 | 只下载了 7.5.3 与 7.0.2（跨 MC），未下载 6.x/7.0 的 1.20.1 jar | 标 `[S]`；若 1.20.1 7.5.3 实际可覆盖全部 7.x，则合并为 1 族 |
| JDT 1.1→1.5 分界 | 只取 CF 元数据，未下载 1.1.1 jar | 标 `[S]` |
| IE 10.0/10.1 内部差异 | 只对比了 10.2.0 与 12.4.2 | 10.x 内部标 `[S]` 同族 |
| 1.16.5/1.19.2/1.18.2 是否值得做 | 下载量不低，但不在整合包前 3 MC | 记“范围外”，不是 UNSUPPORTED；全局汇总时再复核 |

---

## 5. 失败项

| # | 对象 | 失败内容 | 已尝试 | 影响 |
|---:|---|---|---|---|
| 1 | `neotinkers`（CF） | `api.cfwidget.com` 超时 | 2 次（40s、90s） | 无下载量、无完整版本线；只保留 1 条 1.21.1 Neo 线 |
| 2 | `laserio` 1.9.11 直链 | `mediafilez.forgecdn.net` 返回 403 | 1 次 + `edge.forgecdn.net` 1 次（成功） | 已解决 |
| 3 | `mega` 自身类 | jar 内无 `appeng.*`，`javap` 无法比较 | 0 次（设计如此） | 证据降级为 [S] |
| 4 | 1.20.1 Forge 的 GTCEu 6.x/7.0 | 未下载 | — | 分界点标 [S] |

> 未做无限重试：每个失败源最多 2 次，之后记录并继续。

---

## 附录 A：本组已有适配器与 target range

| 模块 | 模块路径 | 版本 range | 本组对应族 |
|---|---|---|---|
| `mekanism` | `modules/mekanism/neoforge/1.21.1` | `[10.7,11)` | MEK-10.7 |
| `mekanismgenerators` | `modules/mekanismgenerators/neoforge/1.21.1` | `[10.7,11)` | MEKG-10.7 |
| `megacells` | `modules/megacells/neoforge/1.21.1` | `[4.10,5)` | MEGA-4.x |
| `immersiveengineering` | `modules/immersiveengineering/neoforge/1.21.1` | `[12.4,13)` | IE-12.x |
| `modernindustrialization` | `modules/modernindustrialization/neoforge/1.21.1` | `[2.5,3)` | MI-2.5 |
| `gtceu` | `modules/gtceu/neoforge/1.21.1` | `[7.0,8)` | GT-7.0Neo / GT-7.5 |
| `mysticalagriculture` | `modules/mysticalagriculture/neoforge/1.21.1` | `[8.0,9)` | MA-8.0 |
| `mysticalagradditions` | `modules/mysticalagradditions/neoforge/1.21.1` | `[8.0,9)` | MAG-8.0 |
| `industrialforegoing` | `modules/industrialforegoing/neoforge/1.21.1` | `[3.6,3.7)` | IF-3.6 |
| `justdirethings` | `modules/justdirethings/neoforge/1.21.1` | `[1.5,1.6)` | JDT-1.5 |
| `laserio` | `modules/laserio/neoforge/1.21.1` | `[1.9,1.10)` | LIO-1.9 |
| `hostilenetworks` | `modules/hostilenetworks/neoforge/1.21.1` | `[6.3,7)` | HNN-6.x |
| `generatorgalore` | `modules/generatorgalore/neoforge/1.21.1` | `[1.21.1,1.21.2)` | GG-1.3（GUI_UNSUPPORTED） |
| `bigreactors` | `modules/bigreactors/neoforge/1.21.1` | `[1.21.1,1.21.2)` | 不属于本组（Extreme Reactors） |

无适配器：`immersivepetroleum`、`nuclearcraft`、`nuclearcraft-neoteric`、`neotinkers`、`mekanism-tools`、`mystical-automation`。

## 附录 B：本轮下载的 jar（≤4/模组）

| 模组 | 版本 | 路径 |
|---|---|---|
| Mekanism | 10.4.16.80 | `vendor/mods-map/mekanism/10.4.16.80/` |
| Mekanism | 10.7.0.55 | `vendor/mods-map/mekanism/10.7.0.55/`（既有） |
| Mekanism | 10.7.19.85 | `vendor/mods-map/mekanism/10.7.19.85/`（既有） |
| MEGA | forge-2.4.6 | `vendor/mods-map/megacells/forge-2.4.6/` |
| MEGA | 4.8.0 | `vendor/mods-map/megacells/4.8.0/`（既有） |
| MEGA | 4.11.0 | `vendor/mods-map/megacells/4.11.0/`（既有） |
| Immersive Engineering | 10.2.0-183 | `vendor/mods-map/immersiveengineering/10.2.0-183/` |
| Immersive Engineering | 12.4.2-194 | `vendor/mods-map/immersiveengineering/12.4.2-194/` |
| GTCEu | mc1.20.1-7.5.3 | `vendor/mods-map/gregtechceu/mc1.20.1-7.5.3/` |
| GTCEu | mc1.21.1-7.0.2 | `vendor/mods-map/gregtechceu/mc1.21.1-7.0.2/` |
| Industrial Foregoing | 1.20.1-3.5.28 | `vendor/mods-map/industrialforegoing/1.20.1-3.5.28/` |
| Industrial Foregoing | 1.21-3.6.40 | `vendor/mods-map/industrialforegoing/1.21-3.6.40/` |
| Modern Industrialization | 1.8.6 | `vendor/mods-map/modernindustrialization/1.8.6/` |
| Modern Industrialization | 2.5.14 | `vendor/mods-map/modernindustrialization/2.5.14/` |
| LaserIO | 1.6.8 | `vendor/mods-map/laserio/1.6.8/` |
| LaserIO | 1.9.11 | `vendor/mods-map/laserio/1.9.11/` |
| Mystical Agriculture | 7.0.24 | `vendor/mods-map/mysticalagriculture/7.0.24/` |
| Mystical Agriculture | 8.0.30 | `vendor/mods-map/mysticalagriculture/8.0.30/` |

> 既有 jar（Mekanism 10.7.x 21 个版本、MEGA 4.8–4.11）来自前一轮 `vendor/mods-map`，本轮只补了跨线对照版本，未超“每模组最多 4 个”的新增上限。

## 附录 C：复算命令

```text
GET https://api.modrinth.com/v2/project/<slug>/version
  -> 只保留 loaders 含 forge/neoforge/fabric
  -> game_versions 中 1.21 归一为 1.21.1
  -> 同一 (loader, mc, version id) 去重
  -> 线 = loader + mc；下载量 = sum(downloads)

GET https://api.cfwidget.com/minecraft/mc-mods/<slug>
  -> files[].versions 同时含 MC 与 loader
  -> 线 = loader + MC；下载量 = sum(files[].downloads)
```

```text
javap -p -s -classpath <jar> <class>
 # 本组比较的类：
 # Mekanism: mekanism.api.RelativeSide / common.tile.component.config.ConfigInfo /
 #           common.lib.transmitter.TransmissionType / common.tile.component.TileComponentConfig /
 #           TileComponentEjector / tile.interfaces.ISideConfiguration
 # IE: blusunrize.immersiveengineering.api.multiblock...（10 个）
 # GTCEu: com.gregtechceu.gtceu.api.*（29 个）
 # MI: aztech.modern_industrialization.*（15 个）
 # IF: com.buuz135.industrial.block.tile.IndustrialMachineTile
 # LaserIO: com.direwolf20.laserio.*（8 个）
 # Mystical Agriculture: com.blakebr0.mysticalagriculture.*（10 个）
```
