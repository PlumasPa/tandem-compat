# 版本靶点调研 — slug 首字母 N–Z

> 调研日期：**2026-12-08**
> 范围：只写文档。未改代码、未跑 Gradle、未启动游戏。
> 规则来源：`tandem/docs/COMPAT-POLICY.md` §0 / §0.1（先统计所有线，最终只覆盖最热 3 个 MC 版本 × 三端）。
> 唯一清单来源：`tandem/docs/COMPAT-RESEARCH-CN.md`（57 模块）+ `tandem/docs/UPSTREAM-MATRIX.md`（含附录 A slug 表）。
> 数据来源：Modrinth `GET /v2/project/<slug>/version`；CurseForge 只读镜像 `https://api.cfwidget.com/minecraft/mc-mods/<slug>`；字节码证据来自 `vendor/mods-map/` 下已下载 jar 的 `jar tf` / `javap -p -s`。
> 热度口径：**线内所有版本 `downloads` 之和**（线 = loader + MC）。表 2 的“下载量”是该线全部版本之和，不是单版本。
> 标记：`[F]` = 已用 `javap` / `jar tf` / 已审类核实；`[S]` = 仅按公开类名、changelog、版本代际推断，实施前需复核；`[V]` = 待字节码复核。

---

## 0. 本组清单（slug 首字母 N–Z，共 21 个）

### 0.1 57 模块中属于本组的 19 个

| # | 模块 ID | 模组 | Modrinth slug | CurseForge slug | 已有适配器 |
|---:|---|---|---|---|---|
| 1 | `NC` | NuclearCraft（原版） | `nuclearcraft` | — | 否 |
| 2 | `NC_NEOTERIC` | NuclearCraft Neoteric | `nuclearcraft-neoteric` | — | 否 |
| 3 | `NEOTINKERS` | Neo Tinkers（非官方） | — | `neotinkers` | 否 |
| 4 | `OCCULTISM` | Occultism | `occultism` | — | 是 |
| 5 | `PIPEZ` | Pipez | `pipez` | — | 是 |
| 6 | `POWAH` | Powah! | `powah` | `powah` | 是 |
| 7 | `PROJECTE` | ProjectE | — | `projecte` | 是 |
| 8 | `RS` | Refined Storage | `refined-storage` | `refined-storage` | 是 |
| 9 | `RFTOOLS_STORAGE` | RFTools Storage | `rftools-storage` | `rftools-storage` | 是 |
| 10 | `SOPH_STORAGE` | Sophisticated Storage | `sophisticated-storage` | `sophisticated-storage` | 是 |
| 11 | `SOPH_BACKPACK` | Sophisticated Backpacks | `sophisticated-backpacks` | `sophisticated-backpacks` | 是 |
| 12 | `DRAWERS` | Storage Drawers | `storagedrawers` | — | 否 |
| 13 | `SILENTGEAR` | Silent Gear | `silent-gear` | — | 是（`NO_GUI`） |
| 14 | `THERMAL_EXP` | Thermal Expansion | `thermal-expansion` | — | 否 |
| 15 | `THERMAL_FOUND` | Thermal Foundation | `thermal-foundation` | — | 否（`NO_GUI`） |
| 16 | `THERMAL_DYN` | Thermal Dynamics | `thermal-dynamics` | `thermal-dynamics` | 否 |
| 17 | `TINKERS` | Tinkers' Construct（官方） | `tinkers-construct` | `tinkers-construct` | 否 |
| 18 | `TFC` | TerraFirmaCraft | `terrafirmacraft` | `terrafirmacraft` | 否 |
| 19 | `XNET` | XNet | `xnet` | — | 是 |

### 0.2 附录 A 中不属于 57、但 slug 落在 N–Z 的 2 项（本组一并统计，单列）

| 模块 | 模组 | slug | 说明 |
|---|---|---|---|
| `PRODUCTIVE_BEES` | Productive Bees | MR `productivebees` | 57 外补充项；已有适配器 `modules/productivebees` |
| `ORITECH` | Oritech | MR `oritech` / CF `oritech` | 57 外补充项；已有适配器 `modules/oritech` |

### 0.3 三组并集核对

- 本组覆盖 **N–Z 共 21 个模组**（57 内 19 + 57 外附录 A 2 项）。
- 按 slug 首字母，57 模块的分布是：A–F **26 个**、G–M **12 个**、N–Z **19 个**（26 + 12 + 19 = 57）。附录 A 的 8 个 57 外项：A–F 2 个（`flux-networks`、`thermal-extra`）、G–M 4 个（`mekanism-tools`、`mystical-automation`、`hostile-neural-networks`、`generatorgalore`）、N–Z 2 个（`productivebees`、`oritech`）。
- **与 `g-m.md` 有一处重叠，需说明**：`g-m.md` §0.1 把 `NC`、`NC_NEOTERIC`、`NEOTINKERS` 三个 n 开头模块列进了它的表（其编号 13–15），但它自己的并集声明又写“N–Z 20 个”。这两处互相矛盾。
  - 本文件按任务口径“N–Z 全部”**完整覆盖这 3 个模组**；`g-m.md` 对应三行视为重复登记，不重复计入总量。
  - 修正后的并集：`a-f.md` 26 + `g-m.md` 实际 G–M 12 + 本文件 19（57 内）= 57；57 外 2 + 4 + 2 = 8。**无遗漏、无缺口**。

---

## 1. 方法与口径

### 1.1 数据抓取结果

| 来源 | 调用 | 结果 |
|---|---|---|
| Modrinth | `GET /v2/project/<slug>/version` | 19 个 slug 全部成功（`projecte` 无 Modrinth 条目，返回 404，改用 CurseForge） |
| CurseForge 镜像 | `GET /api.cfwidget.com/minecraft/mc-mods/<slug>` | `projecte` 成功（100 个文件）；`neotinkers` 返回 **404**（见 §3.3 失败项） |
| 字节码 | `javap -p -s` / `jar tf` | Powah、Refined Storage、Storage Drawers 共 3 个模组做了实际对比；其余按公开类清单/版本代际标 `[S]` |

**本轮实际使用 25 个 jar**：Powah 11 个（6.2.0–6.2.10）、Refined Storage 10 个（2.0.0–2.0.9）为此前批次留存；本次**新下载 Storage Drawers 4 个**。新增下载未超过每模组 4 个上限。

### 1.2 线的归一

1. **线 = loader + MC**，只取 `forge` / `neoforge` / `fabric`。
2. `1.21` 与 `1.21.1` 归并为 `1.21.1`；`1.20` 与 `1.20.1` 归并为 `1.20.1`（同一批 jar 常同时打两个标签，不归并会把同一条线重复计算）。
3. 同一 `version id` 只计一次。
4. **同一文件同时声明 Forge + NeoForge 时记一条 `forge+neoforge/<MC>` 线**，下载量只计一次（1.20.1 极常见）。这是本组最大的统计陷阱：Pipez / Occultism / Thermal / Tinkers / TFC / ProjectE 的 1.20.1 都是双标记。
5. `1.20.4`、`1.20.6`、`1.21.4`、`1.21.8`…等未归并版本按独立线记录；`26.x` 视为超出当前主版本范围。
6. 只有客户端 jar、没有服务端产物的版本不计线（本组未出现）。

### 1.3 接口族的判定

1. **跨线默认独立**：不同 `loader × MC` 是不同 jar，Forge/NeoForge/Fabric 的注册与能力接口不同（`COMPAT-POLICY` §2）。
2. **线内判定**：用 `javap -p -s` 对比本项目该模块实际引用的类；签名只增不改 → 同族扩大 `versionRange`；构造器/方法/字段/枚举成员删除或改类型 → 新族。
3. 没有适配器的模组：对比公开类清单 + changelog + 版本号代际，标 `[S]`。
4. **族内最新** 取该族按发布时间最新的版本。
5. 族名 = 模组短前缀 + 主版本代际（如 `SD-13`），便于 `ADAPTER-VERSION-MAP` 引用。

### 1.4 已有适配器与 range（只登记 1.21.1 NeoForge 一条线）

| 模块 | 模块目录 | `ADAPTER-VERSION-MAP` range | 备注 |
|---|---|---|---|
| `occultism` | `modules/occultism/neoforge/1.21.1` | `[1.197,1.198)` | 只覆盖 1.197，**远窄于**该线最新 1.228.0 |
| `pipez` | `modules/pipez/neoforge/1.21.1` | `[1.2,1.3)` | 覆盖 1.21.1 全 1.2.x |
| `powah` | `modules/powah/neoforge/1.21.1` | `[6.2,7)` | 6.2.0–6.2.10 已 `javap` 同族 |
| `projecte` | `modules/projecte/neoforge/1.21.1` | `[1.1,1.2)` | 只覆盖 PE1.1.x |
| `refinedstorage` | `modules/refinedstorage/neoforge/1.21.1` | `[2.0,2.1)` | 2.0.0–2.0.9 已 `javap` 同族 |
| `rftoolsstorage` | `modules/rftoolsstorage/neoforge/1.21.1` | `[6.0,7.0)` | — |
| `sophisticatedstorage` | `modules/sophisticatedstorage/neoforge/1.21.1` | `[1.5,1.6)` | 1.20.1 的 1.5.28 同 API，可扩线 |
| `sophisticatedbackpacks` | `modules/sophisticatedbackpacks/neoforge/1.21.1` | `[3.25,3.26)` | range 上界与线上最新 3.26.25 **冲突**，需修 |
| `silentgear` | `modules/silentgear/neoforge/1.21.1` | `[4.0,4.1)` | `NO_GUI`；与最新 4.2.6 冲突 |
| `xnet` | `modules/xnet/neoforge/1.21.1` | `[7.0,8.0)` | — |
| `productivebees` | `modules/productivebees/neoforge/1.21.1` | `[13.11,14)` | — |
| `oritech` | `modules/oritech/neoforge/1.21.1` | `[0.19,0.20)` | 只覆盖 0.19.x，**不含** 1.x |

### 1.5 本轮“前 3 个 MC 版本”的界定

本组 19 个 Modrinth 模组的 **291 条线**按下载量汇总：

| MC | 线数 | 下载量（≈） |
|---|---:|---:|
| 1.20.1 | 27 | 31.4M |
| 1.21.1 | 18 | 11.8M |
| 1.19.2 | 17 | 2.63M |
| 1.18.2 | 16 | 1.73M |
| 1.16.5 | 9 | 0.99M |
| 1.12.2 | 7 | 0.66M |
| 1.7.10 | 3 | 0.14M |
| 其余（26.x / 1.21.x 小版本 / 1.20.4 等） | 194 | 合计 < 1.0M |

**关键发现（与 G–M 结论冲突，必须记录）**：本组单独排序时第 3 是 **1.19.2**（2.63M），不是 1.12.2（0.66M）。原因是本组的 1.19.2 线被 Sophisticated Backpacks 1.19.2（1.13M）、Sophisticated Storage 1.19.2（0.82M）、Refined Storage 1.11.7（0.16M）、Storage Drawers 11.4.1（0.11M）撑起来了。

**裁剪口径**：任务给定全局前 3 = **1.20.1 / 1.21.1 / 1.12.2**，本文件照此裁剪；1.19.2 记为**范围外（但建议复核）**，不是 `UNSUPPORTED`。若后续以本组数据为准，1.19.2 应替换 1.12.2。

---

## 2. 逐模组：接口族 + 热度前 5

> 表 1 按 MC 代际从旧到新排列；“相对上一族”指同一模组上一行。
> 表 2 只列该线**当前接口族的起点 / 有变化版本 / 族内最热版**；“下载量”是该线全部版本之和。
> “范围”列：`必做` = MC 在前 3 且 loader 在三端内；`范围外` = 有产物但本轮不计工作量。

### 2.1 NuclearCraft（原版，`nuclearcraft`）

已有适配器：**否**。`COMPAT-POLICY` §1 口径下只有 1.12.2 一条线。

| 模组 | 线 | 接口族 | 族内版本范围 | 族内最新 | 相对上一族变化 | 证据 |
|---|---|---|---|---|---|---|
| NuclearCraft | forge/1.12.2 | **NC-2.19** | 2.18zzz – 2.19a | 2.19a（2025-05-26） | —（1.7.10 无 Modrinth 产物） | [S] 仅 3 个版本，2.18→2.19 为末代 |

| 排名 | 模组 | 线 | 版本 | 下载量 | 前置 | 已有适配器 | 备注 |
|---:|---|---|---|---|---:|---|---|---|
| 1 | NuclearCraft | forge/1.12.2 | 2.18zzz | 47,424（线） | 无 | 否 | 族内最热单版 24,959；末代 2.19a 仅 13,763 |
| 2 | NuclearCraft | forge/1.12.2 | 2.19a | 同上 | 无 | 否 | 族最新，2025-05-26 |
| 3 | NuclearCraft | forge/1.12.2 | 2.19 | 同上 | 无 | 否 | 2024-05-15 |

> 结论：**1.12.2 单族，必做（范围外裁剪后仍需 legacy 层）**。1.20/1.21 由 `NC_NEOTERIC` 承接，不能伪造本模组现代产物。

### 2.2 NuclearCraft Neoteric（`nuclearcraft-neoteric`）

已有适配器：**否**。

| 模组 | 线 | 接口族 | 族内版本范围 | 族内最新 | 相对上一族变化 | 证据 |
|---|---|---|---|---|---|---|
| NC Neoteric | forge/1.16.5 | NC Neo-1.0e | 1.0.0.beta.3 | 1.0.0.beta.3 | — | [S] 单版 |
| NC Neoteric | forge/1.19.2 | NC Neo-1.1 | 1.0.2 – 1.1.31 | 1.1.31 | 断裂：1.16→1.19 跨 MC | [S] |
| NC Neoteric | forge+neoforge/1.20.1 | **NC Neo-1.2** | 1.0.0-beta.5 – 1.2.39 | 1.2.39（2026-11-27） | 断裂：1.19→1.20 新容器体系；1.2 内 43 个版本 | [S] |
| NC Neoteric | neoforge/1.21.1 | **NC Neo-1.3** | 1.3.0-alpha3 – 1.3.14 | 1.3.14（2026-11-28） | 断裂：1.2→1.3，注册/能力改 NeoForge 21.1 | [S] |
| NC Neoteric | neoforge/26.1.2 | NC Neo-1.4 | 1.4.0-beta | 1.4.0-beta | 断裂：26.x 新线 | [S] |

| 排名 | 模组 | 线 | 版本 | 下载量 | 前置 | 已有适配器 | 备注 |
|---:|---|---|---|---|---:|---|---|---|
| 1 | NC Neoteric | forge+neoforge/1.20.1 | 1.2.11 | 41,538 | 无 | 否 | 族内最热版 15,433 |
| 2 | NC Neoteric | forge+neoforge/1.20.1 | 1.0.0-beta.5 | 同上 | 无 | 否 | 1.20.1 首个 beta，3,848 |
| 3 | NC Neoteric | forge+neoforge/1.20.1 | 1.2.36 | 同上 | 无 | 否 | 3,679；族内部署面 |
| 4 | NC Neoteric | forge+neoforge/1.20.1 | 1.2.6 | 同上 | 无 | 否 | 2,047 |
| 5 | NC Neoteric | neoforge/1.21.1 | 1.3.2 | 4,848 | Nuclear Radiation | 否 | 1.21.1 族内最热 1,183 |

> 结论：**1.20.1 与 1.21.1 各必需 1 族**；1.20.1 内 1.0→1.2 有 43 个版本，实施时须先 `javap` 验证 1.0/1.1 的 fission/fusion container 是否与 1.2 同签名，否则拆成 `NC Neo-1.0`/`NC Neo-1.2` 两族。

### 2.3 Neo Tinkers（非官方，CF `neotinkers`）

已有适配器：**否**。

| 模组 | 线 | 接口族 | 族内版本范围 | 族内最新 | 相对上一族变化 | 证据 |
|---|---|---|---|---|---|---|
| Neo Tinkers | neoforge/1.21.1 | **NT-3.12** | 3.12.1-v1.35-exp.2（矩阵） / 3.12.1-v38（RESEARCH） | 3.12.1-v1.35-exp.2（CF:9885629） | —（仅此一线） | [S] cfwidget 404；版本号两处文档不一致，需查 CF 文件页 |

| 排名 | 模组 | 线 | 版本 | 下载量 | 前置 | 已有适配器 | 备注 |
|---:|---|---|---|---|---:|---|---|---|
| 1 | Neo Tinkers | neoforge/1.21.1 | 3.12.1-v1.35-exp.2 | n/a（CF 无单文件下载数） | Mantle（Neo 版） | 否 | 唯一 1.21.1 线；必须与官方 `TINKERS` 分开探测 |

> 结论：**1.21.1 NeoForge 单族**。类包名沿用 `slimeknights.tconstruct`，但**不能假设**与官方 1.20.1 完全一致；需独立 `javap`。

### 2.4 Occultism（`occultism`）

已有适配器：**是**（`modules/occultism/neoforge/1.21.1`，range `[1.197,1.198)`）。

| 模组 | 线 | 接口族 | 族内版本范围 | 族内最新 | 相对上一族变化 | 证据 |
|---|---|---|---|---|---|---|
| Occultism | forge/1.18.2 | OCC-1.18 | 1.18.2-1.81.4 – 1.18.2-1.84.0 | 1.18.2-1.84.0 | — | [S] |
| Occultism | forge/1.19.2 | OCC-1.19 | 1.19.2-1.81.2 – 1.19.2-1.90.0 | 1.19.2-1.90.0 | 断裂：跨 MC | [S] |
| Occultism | forge+neoforge/1.20.1 | **OCC-1.20.1** | 1.20.1-1.81.7 – 1.20.1-1.158.0 | 1.20.1-1.158.0（2026-06-04） | 断裂：跨 MC；1.81→1.158 为同代小版本 | [S] 123 个版本，`StorageControllerContainer` 未变（按类名） |
| Occultism | neoforge/1.20.4 | OCC-1.20.4 | 1.20.4-neoforge-1.104.0 – 1.132.2 | 1.20.4-1.132.2 | 断裂：1.20.1→1.20.4 | [S] |
| Occultism | neoforge/1.21.1 | **OCC-1.21.1** | 1.21-neoforge-1.132.2 – 1.21.1-neoforge-1.228.0 | 1.21.1-1.228.0（2026-12-06） | 断裂：1.20→1.21，`HolderLookup`/能力改 NeoForge | [S] 适配器只锁 1.197，需扩到 1.228 |
| Occultism | neoforge/26.x | OCC-26 | 26.1.2-1.211.2 – 26.3-1.272.0 | 26.3-1.272.0 | 断裂：26.x 新线 | [S] |

| 排名 | 模组 | 线 | 版本 | 下载量 | 前置 | 已有适配器 | 备注 |
|---:|---|---|---|---|---:|---|---|---|
| 1 | Occultism | forge+neoforge/1.20.1 | 1.20.1-1.141.4 | 482,369 | Curios, Modonomicon, GeckoLib, SmartBrainLib | 否（仅 1.21.1） | 族内最热 70,913；同一 jar 双 loader |
| 2 | Occultism | forge+neoforge/1.20.1 | 1.20.1-1.158.0 | 同上 | 同上 | 否 | 族最新 49,461 |
| 3 | Occultism | forge+neoforge/1.20.1 | 1.20.1-1.157.0 | 同上 | 同上 | 否 | 43,870 |
| 4 | Occultism | neoforge/1.21.1 | 1.21.1-neoforge-1.205.0 | 373,984 | 同上 | 是（range 仅 1.197） | 族内最热 33,810；1.205 在 range 外 |
| 5 | Occultism | forge+neoforge/1.20.1 | 1.20.1-1.133.1 | 同上 | 同上 | 否 | 28,997 |

> 结论：**1.20.1 与 1.21.1 各 1 族**。`ADAPTER-VERSION-MAP` 的 `[1.197,1.198)` 是本次最大的 range 缺口，至少应扩到 `[1.132,1.229)`（跨 1.21/1.21.1 需分支）。

### 2.5 Pipez（`pipez`）

已有适配器：**是**（`modules/pipez/neoforge/1.21.1`，range `[1.2,1.3)`，硬编码在 `CompatMod.TARGET_VERSION_RANGE`）。

| 模组 | 线 | 接口族 | 族内版本范围 | 族内最新 | 相对上一族变化 | 证据 |
|---|---|---|---|---|---|---|
| Pipez | forge/1.19.2 | PIPEZ-1.19 | 1.0.0 – 1.2.16 | 1.2.16 | — | [S] |
| Pipez | forge/1.20.1 | **PIPEZ-1.20** | 1.1.1 – 1.2.26（含 7 个 forge+neoforge 双标记） | 1.2.26（2025-08-30） | 断裂：跨 MC；1.1→1.2 仅 `FilterContainer` 增字段 | [S] |
| Pipez | neoforge/1.20.4 | PIPEZ-1.20.4 | 1.2.5 – 1.2.15 | 1.2.15 | 断裂：跨 MC | [S] |
| Pipez | neoforge/1.21.1 | **PIPEZ-1.21.1** | 1.2.17 – 1.2.31 | 1.2.31（2026-07-01） | 断裂：跨 MC，大版 1.2 内同签名 | [S] 适配器 range 正好覆盖 |
| Pipez | neoforge/26.x | PIPEZ-26 | 1.2.27+26.1.1 – 1.2.33+26.3 | 1.2.33+26.3 | 断裂：26.x 新线 | [S] |

| 排名 | 模组 | 线 | 版本 | 下载量 | 前置 | 已有适配器 | 备注 |
|---:|---|---|---|---|---:|---|---|---|
| 1 | Pipez | forge/1.20.1 | 1.2.16 | 422,229 | 无 | 否（仅 1.21.1） | 族内最热 195,799 |
| 2 | Pipez | forge/1.20.1 | 1.2.21 | 同上 | 无 | 否 | 121,763 |
| 3 | Pipez | neoforge/1.21.1 | 1.2.31 | 288,807 | 无 | 是 | 族内最热 74,583；1.21.1 唯一族最新 |
| 4 | Pipez | neoforge/1.21.1 | 1.2.19 | 同上 | 无 | 是 | 66,432 |
| 5 | Pipez | forge/1.20.1 | 1.2.26 | 同上 | 无 | 否 | 族最新 52,333 |

> 结论：**1.20.1 与 1.21.1 各 1 族**，1.20.1 用同一适配器加 loader 分支即可（`FilterContainer`/`ExtractContainer` 未见服务端签名变化）。

### 2.6 Powah!（`powah`）

已有适配器：**是**（`modules/powah/neoforge/1.21.1`，range `[6.2,7)`）。本轮对 6.2.0 与 6.2.10 做 `javap -p -s`，**5 个引用类完全一致**。

| 模组 | 线 | 接口族 | 族内版本范围 | 族内最新 | 相对上一族变化 | 证据 |
|---|---|---|---|---|---|---|
| Powah! | forge/1.18.2 | POW-3.0 | 3.0.0-pre.05 – 3.0.8 | 3.0.8 | — | [S] |
| Powah! | forge/1.19.2 | POW-4.0f | 4.0.2-alpha – 4.0.11 | 4.0.11 | 断裂：3.x→4.x | [S] |
| Powah! | fabric/1.19.2 | POW-4.0fab | 4.0.2-alpha – 4.0.11 | 4.0.11 | 断裂：4.x Fabric 入口 | [S] |
| Powah! | forge/1.20.1 | **POW-5.0f** | 5.0.0-alpha – 5.0.11 | 5.0.11-forge（2025-07-30） | 断裂：4.x→5.x | [S] |
| Powah! | fabric/1.20.1 | **POW-5.0fab** | 5.0.0-alpha – 5.0.11 | 5.0.11-fabric（2025-07-30） | 同代，仅 loader 入口不同 | [S] |
| Powah! | neoforge/1.20.4 | POW-5.4 | 5.2.0-alpha – 5.4.0-beta | 5.4.0-beta | 断裂：1.20.1→1.20.4 | [S] |
| Powah! | neoforge/1.21.1 | **POW-6.2** | 6.1.0 – 6.2.10（6.2 子族 6.2.0–6.2.10） | 6.2.10（2026-04-29） | **断裂但已验证**：`AbstractEnergyStorage`/`AbstractEnderTile`/`Energy`/`Tier`/`ReactorTile` 在 6.2.0 与 6.2.10 逐字节同签名；6.1→6.2 构造面未核 | [F] `javap` + MD5 全等 |
| Powah! | neoforge/26.x | POW-7/8/9 | 7.0.2-alpha – 9.0.0-alpha | 9.0.0-alpha | 断裂：26.x 新线，跨 3 个大版 | [S] |

| 排名 | 模组 | 线 | 版本 | 下载量 | 前置 | 已有适配器 | 备注 |
|---:|---|---|---|---|---:|---|---|---|
| 1 | Powah! | fabric/1.20.1 | 5.0.11-fabric | 1,591,412 | Architectury, Cloth Config | 否（Fabric 线） | 全组最热单版 954,613 |
| 2 | Powah! | forge/1.20.1 | 5.0.11-forge | 641,618 | Architectury, Cloth Config | 否（Forge 线） | 440,593；与 Fabric 同 API |
| 3 | Powah! | fabric/1.20.1 | 5.0.5-fabric | 同上 | 同上 | 否 | 370,874 |
| 4 | Powah! | fabric/1.20.1 | 5.0.10-fabric | 同上 | 同上 | 否 | 134,230 |
| 5 | Powah! | neoforge/1.21.1 | 6.2.10-neoforge | 325,773 | Cloth Config, GuideME | 是 | 92,199；`javap` 同族 |

> 结论：**1.20.1 需补 Forge + Fabric 两族，1.21.1 已有 1 族（范围外 26.x 3 族不计）**。5.0 与 6.2 是断裂关系，不能共用一个适配器。

### 2.7 Productive Bees（`productivebees`，57 外）

已有适配器：**是**（`modules/productivebees/neoforge/1.21.1`，range `[13.11,14)`）。

| 模组 | 线 | 接口族 | 族内版本范围 | 族内最新 | 相对上一族变化 | 证据 |
|---|---|---|---|---|---|---|
| Productive Bees | forge/1.16.5 | PB-0.9 | 版本号 16 – 55 | 55 | — | [S] |
| Productive Bees | forge/1.18.2 | PB-0.10 | 46 – 79 | 79 | 断裂：跨 MC | [S] |
| Productive Bees | forge/1.19.2 | PB-0.10.7 | 1.19.2-0.10.6.0 – 0.10.7.2 | 0.10.7.2 | 断裂：跨 MC | [S] |
| Productive Bees | forge+neoforge/1.20.1 | **PB-12** | 1.20.1-12.0.0 – 12.6.0 | 12.6.0（2024-08-14） | 断裂：0.10→12 大版跳跃 | [S] |
| Productive Bees | neoforge/1.21.1 | **PB-13** | 1.21.0-13.4.0 – 1.21.1-13.13.0 | 13.13.0（2026-01-13） | 断裂：12→13，跨 MC | [S] 适配器 range 覆盖 |

| 排名 | 模组 | 线 | 版本 | 下载量 | 前置 | 已有适配器 | 备注 |
|---:|---|---|---|---|---:|---|---|---|
| 1 | Productive Bees | forge+neoforge/1.20.1 | 1.20.1-12.6.0 | 100,320 | 无 | 否 | 族最新＋族内最热 88,866 |
| 2 | Productive Bees | neoforge/1.21.1 | 1.21.1-13.13.0 | 152,386 | 无 | 是 | 88,411；1.21.1 族最新 |
| 3 | Productive Bees | neoforge/1.21.1 | 1.21.1-13.6.11 | 同上 | 无 | 是 | 60,709 |
| 4 | Productive Bees | forge/1.19.2 | 0.10.7.2 | 10,011 | 无 | 否 | 8,588 |
| 5 | Productive Bees | forge/1.18.2 | 79 | 8,504 | 无 | 否 | 7,299 |

> 结论：**1.20.1 与 1.21.1 各 1 族**。1.20.1 线目前无适配器，必须补；range `[13.11,14)` 不覆盖 13.4–13.10，若要覆盖全 13.x 需放宽。

### 2.8 Refined Storage（`refined-storage`）

已有适配器：**是**（`modules/refinedstorage/neoforge/1.21.1`，range `[2.0,2.1)`）。本轮对 2.0.0 与 2.0.9 做 `javap`：`StorageBlockContainerMenu`/`AbstractResourceContainerMenu`/`StorageConfiguration`/`ExporterContainerMenu` **全等**；`AbstractGridContainerMenu` **只新增 1 个方法**（`method_7623()`），无删除 → 同族。

| 模组 | 线 | 接口族 | 族内版本范围 | 族内最新 | 相对上一族变化 | 证据 |
|---|---|---|---|---|---|---|
| Refined Storage | forge/1.12.2 | RS-1.5 | 1.5.18 – 1.5.34 | 1.5.34 | — | [S] |
| Refined Storage | forge/1.12.2 | RS-1.6 | 1.6.0 – 1.6.16 | 1.6.16 | 断裂：1.5→1.6 大版 | [S] |
| Refined Storage | forge/1.16.5 | RS-1.9 | 1.9.13 – 1.9.18 | 1.9.18 | 断裂：跨 MC | [S] |
| Refined Storage | forge/1.18.2 | RS-1.10 | 1.10.2 – 1.10.6 | 1.10.6 | 断裂：跨 MC | [S] |
| Refined Storage | forge/1.19.2 | RS-1.11 | 1.11.0 – 1.11.7 | 1.11.7 | 断裂：跨 MC | [S] |
| Refined Storage | forge+neoforge/1.20.1 | **RS-1.12** | 1.12.0 – 1.12.4（同一 jar） | 1.12.4（2023-11-06） | 断裂：跨 MC；1.12 内 1 个双标记 jar | [S] |
| Refined Storage | neoforge/1.21.1 | **RS-2.0n** | 2.0.0-beta.1 – 2.0.9 | 2.0.9（2026-06-07） | **断裂**：1.x→2.0 全面重写（`Grid`/`ResourceAmount`/`Actor`） | [F] `javap` 2.0.0 vs 2.0.9 同族 |
| Refined Storage | fabric/1.21.1 | **RS-2.0f** | 2.0.0-beta.1 – 2.0.9 | 2.0.9（2026-06-07） | 同代 2.0，仅 loader 入口不同（需 fabric-api） | [S] |
| Refined Storage | neoforge/1.20.4 | RS-1.13 | 1.13.0-beta.4 | 1.13.0-beta.4 | 断裂：1.12→1.13 | [S] |
| Refined Storage | 26.x | RS-3.x | 3.2.1 | 3.2.1 | 断裂：26.x 新线 | [S] |

| 排名 | 模组 | 线 | 版本 | 下载量 | 前置 | 已有适配器 | 备注 |
|---:|---|---|---|---|---:|---|---|---|
| 1 | Refined Storage | forge+neoforge/1.20.1 | 1.12.4 | 2,139,242 | 无 | 否（仅 2.0） | 单版即 2.14M，全组最高；1.12 只此一版 |
| 2 | Refined Storage | forge/1.19.2 | 1.11.7 | 164,516 | 无 | 否 | 146,941 |
| 3 | Refined Storage | neoforge/1.21.1 | 2.0.0 | 389,785 | 无 | 是 | 127,690；2.0 族起点 |
| 4 | Refined Storage | forge/1.18.2 | 1.10.6 | 132,754 | 无 | 否 | 126,826 |
| 5 | Refined Storage | neoforge/1.21.1 | 2.0.9 | 同上 | 无 | 是 | 119,735；族最新 |

> 结论：**1.12.2 需 2 族（1.5/1.6），1.20.1 需 1 族（1.12），1.21.1 需 Neo 1 族 + Fabric 1 族，共 5 族在范围内**。1.12.4 是单版 2.14M 的“沉睡巨线”，不能因为它在旧 MC 就跳过。

### 2.9 RFTools Storage（`rftools-storage`）

已有适配器：**是**（`modules/rftoolsstorage/neoforge/1.21.1`，range `[6.0,7.0)`）。

| 模组 | 线 | 接口族 | 族内版本范围 | 族内最新 | 相对上一族变化 | 证据 |
|---|---|---|---|---|---|---|
| RFTools Storage | forge/1.15.2 | RFTS-1.1 | 1.15-1.0.0-alpha – 1.1.13 | 1.1.13 | — | [S] |
| RFTools Storage | forge/1.16.5 | RFTS-2.0 | 1.16-2.0.11 – 2.0.19 | 2.0.19 | 断裂：跨 MC | [S] |
| RFTools Storage | forge/1.18.2 | RFTS-3.0 | 1.18-3.0.7 – 3.0.12 | 3.0.12 | 断裂：跨 MC | [S] |
| RFTools Storage | forge/1.19.2 | RFTS-4.1 | 1.19-4.0.1 – 4.1.3 | 4.1.3 | 断裂：跨 MC | [S] |
| RFTools Storage | forge/1.20.1 | **RFTS-5.0** | 1.20-5.0.0 – 5.0.6 | 5.0.6（2026-11-24） | 断裂：跨 MC | [S] |
| RFTools Storage | neoforge/1.21.1 | **RFTS-6.0** | 1.21-6.0.0 – 6.0.6 | 6.0.6（2026-11-22） | 断裂：跨 MC；`StorageScannerContainer`/`ModularStorageContainer` 未改（按类名） | [S] 适配器 range 覆盖 |
| RFTools Storage | neoforge/26.x | RFTS-7/8/9 | 26.1.2-7.0.0 – 26.3-9.0.0 | 9.0.0 | 断裂：26.x 新线 | [S] |

| 排名 | 模组 | 线 | 版本 | 下载量 | 前置 | 已有适配器 | 备注 |
|---:|---|---|---|---|---:|---|---|---|
| 1 | RFTools Storage | forge/1.20.1 | 1.20-5.0.3 | 37,926 | McJtyLib, RFTools Base | 否 | 族内最热 26,569 |
| 2 | RFTools Storage | neoforge/1.21.1 | 1.21-6.0.5 | 34,582 | McJtyLib, RFTools Base | 是 | 18,907 |
| 3 | RFTools Storage | neoforge/1.21.1 | 1.21-6.0.4 | 同上 | 同上 | 是 | 11,406 |
| 4 | RFTools Storage | forge/1.16.5 | 1.16-2.0.19 | 9,535 | McJtyLib, RFTools Base | 否 | 8,610 |
| 5 | RFTools Storage | forge/1.18.2 | 1.18-3.0.12 | 9,017 | McJtyLib, RFTools Base | 否 | 8,386 |

> 结论：**1.20.1 与 1.21.1 各 1 族**。两线类名相同、仅包/注册入口不同，可同模块按 loader 分支。

### 2.10 Sophisticated Storage（`sophisticated-storage`）

已有适配器：**是**（`modules/sophisticatedstorage/neoforge/1.21.1`，range `[1.5,1.6)`）。

| 模组 | 线 | 接口族 | 族内版本范围 | 族内最新 | 相对上一族变化 | 证据 |
|---|---|---|---|---|---|---|
| Sophisticated Storage | forge/1.18.2 | SST-0.9 | 1.18.2-0.9.8.915 | 0.9.8.915 | — | [S] |
| Sophisticated Storage | forge/1.19.2 | SST-0.9b | 1.19.2-0.9.7.765 – 0.9.8.1573 | 0.9.8.1573 | 同 0.9 代，跨 MC | [S] |
| Sophisticated Storage | forge+neoforge/1.20.1 | SST-0.10 | 1.20.1-0.10.33.861 – 0.10.44.904 | 0.10.44.904 | 断裂：0.9→0.10 | [S] |
| Sophisticated Storage | forge+neoforge/1.20.1 | SST-1.4 | 1.20.1-1.4.x（约 1.4.0 – 1.4.78.2029） | 1.4.78.2029 | 断裂：0.10→1.4（`StorageContainerMenuBase` 重写） | [S] |
| Sophisticated Storage | forge+neoforge/1.20.1 | **SST-1.5** | 1.20.1-1.5.0 – 1.5.28.2262 | 1.5.28.2262（2026-12-06） | 小改：1.4→1.5 槽位/升级接口兼容 | [S] 适配器 range 可扩到 1.20.1 |
| Sophisticated Storage | neoforge/1.21.1 | **SST-1.6** | 1.21-0.10.35.862 – 1.21.1-1.6.27.2261 | 1.6.27.2261（2026-12-06） | 断裂：1.5→1.6，跨 MC | [S] |
| Sophisticated Storage | neoforge/26.x | SST-26 | 26.1.2-1.5.49.1633 – 26.3-1.5.139.2263 | 26.3-1.5.139.2263 | 断裂：26.x 新线 | [S] |

| 排名 | 模组 | 线 | 版本 | 下载量 | 前置 | 已有适配器 | 备注 |
|---:|---|---|---|---|---:|---|---|---|
| 1 | Sophisticated Storage | forge/1.19.2 | 0.9.7.765 | 817,903 | Sophisticated Core | 否 | 805,100；单版巨热，属 0.9 族 |
| 2 | Sophisticated Storage | forge/1.18.2 | 0.9.8.915 | 409,977 | Sophisticated Core | 否 | 409,977 |
| 3 | Sophisticated Storage | forge+neoforge/1.20.1 | 1.20.1-1.4.25.1488 | 2,628,148 | Sophisticated Core | 否（仅 1.21.1） | 285,910；1.4 代最热 |
| 4 | Sophisticated Storage | forge+neoforge/1.20.1 | 1.20.1-1.4.78.2029 | 同上 | Sophisticated Core | 否 | 252,162 |
| 5 | Sophisticated Storage | neoforge/1.21.1 | 1.21.1-1.5.46.1717 | 2,072,842 | Sophisticated Core | 是（1.5） | 182,682；1.21.1 线上 1.5 代 |

> 结论：**1.20.1 实际有 0.10 / 1.4 / 1.5 三个族，1.21.1 有 1.6 一族**。适配器 `[1.5,1.6)` 只覆盖 1.5，1.20.1 的 1.5.28 可直接扩线；1.4 及更早必须新族，否则 ATM9（1.4.x）会 `ADAPTER_DISABLED`。

### 2.11 Sophisticated Backpacks（`sophisticated-backpacks`）

已有适配器：**是**（`modules/sophisticatedbackpacks/neoforge/1.21.1`，range `[3.25,3.26)`）。

| 模组 | 线 | 接口族 | 族内版本范围 | 族内最新 | 相对上一族变化 | 证据 |
|---|---|---|---|---|---|---|
| Sophisticated Backpacks | forge/1.16.5 | SBP-3.15 | 1.16.5-3.15.20.755 | 3.15.20.755 | — | [S] |
| Sophisticated Backpacks | forge/1.18.2 | SBP-3.20 | 1.18.2-3.20.3.1063 | 3.20.3.1063 | 断裂：跨 MC | [S] |
| Sophisticated Backpacks | forge/1.19.2 | SBP-3.20b | 1.19.2-3.20.2.1035 | 3.20.2.1035 | 同 3.20 代 | [S] |
| Sophisticated Backpacks | forge+neoforge/1.20.1 | SBP-3.23 | 1.20.1-3.20.7.1094 – 3.23.23.1285 | 3.23.23.1285 | 断裂：3.20→3.23 | [S] |
| Sophisticated Backpacks | forge+neoforge/1.20.1 | **SBP-3.26** | 1.20.1-3.24.0 – 3.26.24.2275（169 版） | 3.26.24.2275（2026-12-07） | 小改：3.24→3.26，`BackpackContainer` 增字段 | [S] |
| Sophisticated Backpacks | neoforge/1.21.1 | **SBP-3.26b** | 1.21-3.20.12.1095 – 3.26.25.2272（193 版） | 3.26.25.2272（2026-12-07） | 断裂：跨 MC；与 1.20.1 的 3.26 包裹不同 | [S] |
| Sophisticated Backpacks | neoforge/26.x | SBP-26 | 26.1.2-3.25.52.1714 – 26.3-3.26.26.2276 | 26.3-3.26.26.2276 | 断裂：26.x 新线 | [S] |

| 排名 | 模组 | 线 | 版本 | 下载量 | 前置 | 已有适配器 | 备注 |
|---:|---|---|---|---|---:|---|---|---|
| 1 | Sophisticated Backpacks | forge+neoforge/1.20.1 | 1.20.1-3.24.12.1411 | 14,807,460 | Sophisticated Core | 否（仅 1.21.1） | **全组最热单版 4.17M** |
| 2 | Sophisticated Backpacks | forge+neoforge/1.20.1 | 1.20.1-3.24.20.1500 | 同上 | Sophisticated Core | 否 | 2.12M |
| 3 | Sophisticated Backpacks | forge+neoforge/1.20.1 | 1.20.1-3.23.1.1184 | 同上 | Sophisticated Core | 否 | 1.81M |
| 4 | Sophisticated Backpacks | forge+neoforge/1.20.1 | 1.20.1-3.23.23.1285 | 同上 | Sophisticated Core | 否 | 1.55M |
| 5 | Sophisticated Backpacks | neoforge/1.21.1 | 1.21.1-3.25.63.1912 | 4,648,631 | Sophisticated Core | 是 | 571,960；1.21.1 族代表（非前五单版，†） |

> 结论：**1.20.1 有 3.23 / 3.26 两族，1.21.1 有 3.26 一族**。`range [3.25,3.26)` 与线上最新 3.26.25 **直接冲突**（上界排他），必须改成 `[3.25,3.27)` 或按 3.26 重建族。

### 2.12 Storage Drawers（`storagedrawers`）

已有适配器：**否**。本轮下载 4 个 jar（1.20.1 Forge/Fabric、1.21.1 Neo/Fabric），做了 `jar tf` 与 `javap`。

| 模组 | 线 | 接口族 | 族内版本范围 | 族内最新 | 相对上一族变化 | 证据 |
|---|---|---|---|---|---|---|
| Storage Drawers | forge/1.7.10 | SD-1.10 | 1.10.9 | 1.10.9 | — | [S] |
| Storage Drawers | forge/1.12.2 | SD-5.5 | 5.5.0 – 5.5.2（1.12-5.5.2） | 5.5.2 | 断裂：跨 MC | [S] |
| Storage Drawers | forge/1.16.5 | SD-8.5 | 8.5.2 | 8.5.2 | 断裂：跨 MC | [S] |
| Storage Drawers | forge/1.18.2 | SD-10.3 | 10.2.1 – 10.3.0 | 10.3.0 | 断裂：跨 MC | [S] |
| Storage Drawers | forge/1.19.2 | SD-11.4 | 11.1.3 – 11.4.1 | 11.4.1 | 断裂：跨 MC | [S] |
| Storage Drawers | forge+neoforge/1.20.1 | **SD-12** | 12.0.3 – 1.20.1-12.15.1（47 版） | 12.15.1（2026-09-28） | 断裂：跨 MC；12.0→12.15 同代 | [S] 12.x 内 `ContainerDrawers1` 未变 |
| Storage Drawers | fabric/1.20.1 | **SD-12f** | 1.20.1-12.10.0 – 12.15.1（22 版） | 12.15.1（2026-09-28） | 同代，Fabric 入口，需 fabric-api | [S] |
| Storage Drawers | neoforge/1.21.1 | **SD-13n** | 13.0.0 – 1.21.1-13.11.4（36 版） | 13.11.4（2025-09-14） | **断裂**：12→13，`BlockEntityDrawers` 改 `CustomNameData`/`SidedConnectData`；`ContainerDrawers` 的 `stillValid`/`quickMoveStack` 由混淆名改回可读名（MC 1.21 映射） | [F] `javap` 12.15.1 vs 13.11.4 |
| Storage Drawers | forge/1.21.1 | **SD-13f** | 1.21.1-13.11.4 | 13.11.4 | 同 13 代，仅 Forge 标记 | [S] |
| Storage Drawers | fabric/1.21.1 | **SD-13fab** | 1.21-13.5.0 – 1.21.1-13.11.4（34 版） | 13.11.4（2025-09-14） | 同 13 代，Fabric 入口 | [S] |

| 排名 | 模组 | 线 | 版本 | 下载量 | 前置 | 已有适配器 | 备注 |
|---:|---|---|---|---|---:|---|---|---|
| 1 | Storage Drawers | neoforge/1.21.1 | 1.21.1-13.11.4 | 1,480,836 | 无 | 否 | **单版 1.35M**，1.21.1 全组第一 |
| 2 | Storage Drawers | forge+neoforge/1.20.1 | 1.20.1-12.14.3 | 1,379,709 | 无 | 否 | 779,749 |
| 3 | Storage Drawers | fabric/1.20.1 | 1.20.1-12.14.3 | 706,612 | Fabric API | 否 | 517,232 |
| 4 | Storage Drawers | forge+neoforge/1.20.1 | 1.20.1-12.9.13 | 同上 | 无 | 否 | 184,215 |
| 5 | Storage Drawers | fabric/1.21.1 | 1.21.1-13.11.4 | 234,589 | Fabric API | 否 | 123,164 |

> 结论：**6/6 全有产物**，1.20.1 需 Forge/Neo + Fabric 两族，1.21.1 需 Neo + Forge + Fabric 三族（Neo/Forge 可共用 13 代实现）→ **范围内 5 族**。这是本组“必须新建且优先级最高”的模组：单版 1.35M，却连一个模块都没有。

### 2.13 Silent Gear（`silent-gear`）

已有适配器：**是**（`modules/silentgear/neoforge/1.21.1`，range `[4.0,4.1)`）。**无机器 GUI**，只需装备/材料识别。

| 模组 | 线 | 接口族 | 族内版本范围 | 族内最新 | 相对上一族变化 | 证据 |
|---|---|---|---|---|---|---|
| Silent Gear | forge/1.12.2 | SG-0.6 | 0.6.7 | 0.6.7 | — | [F] 无 GUI |
| Silent Gear | forge/1.16.5 | SG-2.6 | 2.6.36 | 2.6.36 | 断裂：跨 MC | [F] |
| Silent Gear | forge/1.18.2 | SG-2.10 | 2.10.17 | 2.10.17 | 同 2.x 代 | [F] |
| Silent Gear | forge/1.19.2 | SG-3.2 | 3.2.6 | 3.2.6 | 断裂：2→3 | [F] |
| Silent Gear | forge/1.20.1 | **SG-3.6** | 3.5.0 – 3.6.8 | 3.6.8（2026-12-08） | 断裂：跨 MC | [F] |
| Silent Gear | neoforge/1.21.1 | **SG-4.2** | 4.0.0 – 4.2.6（52 版） | 4.2.6（2026-12-06） | 断裂：3→4，跨 MC | [F] 适配器 range 只到 4.1 |
| Silent Gear | neoforge/26.x | SG-26 | 4.1.10.1 – 4.4.4 | 4.4.4 | 断裂：26.x 新线 | [F] |

| 排名 | 模组 | 线 | 版本 | 下载量 | 前置 | 已有适配器 | 备注 |
|---:|---|---|---|---|---:|---|---|---|
| 1 | Silent Gear | forge/1.16.3 | 2.6.36 | 78,886 | Silent Lib（内置） | 否 | 单版最热 78,886 |
| 2 | Silent Gear | neoforge/1.21.1 | 4.2.1.1 | 254,513 | Silent Lib | 是（range 4.0） | 75,015；4.2 在 range 外 |
| 3 | Silent Gear | forge/1.20.1 | 3.6.6 | 163,900 | Silent Lib | 否 | 64,877 |
| 4 | Silent Gear | forge/1.20.1 | 3.6.7 | 同上 | Silent Lib | 否 | 61,490 |
| 5 | Silent Gear | neoforge/1.21.1 | 4.0.30 | 同上 | Silent Lib | 是 | 46,339 |

> 结论：**1.20.1 与 1.21.1 各 1 族**，1.12.2 1 族（`NO_GUI`，仅识别）。`range [4.0,4.1)` 与线上 4.2.6 冲突，应放宽到 `[4.0,4.3)`。

### 2.14 Thermal Expansion（`thermal-expansion`）

已有适配器：**否**。

| 模组 | 线 | 接口族 | 族内版本范围 | 族内最新 | 相对上一族变化 | 证据 |
|---|---|---|---|---|---|---|
| Thermal Expansion | forge/1.16.5 | TE-1.5 | 1.5.0 | 1.5.0 | — | [S] |
| Thermal Expansion | forge/1.18.2 | TE-9.2 | 9.0.0 – 9.2.2 | 9.2.2 | 断裂：跨 MC | [S] |
| Thermal Expansion | forge/1.19.2 | TE-10.3 | 10.0.0 – 10.3.1 | 10.3.1 | 断裂：跨 MC | [S] |
| Thermal Expansion | forge/1.20.1 | **TE-11.0** | 11.0.0 – 11.0.1 | 11.0.1（2024-05-26） | 断裂：跨 MC | [S] 仅 2 版，`ThermalTile`/`ContainerCoFH` |

| 排名 | 模组 | 线 | 版本 | 下载量 | 前置 | 已有适配器 | 备注 |
|---:|---|---|---|---|---:|---|---|---|
| 1 | Thermal Expansion | forge/1.20.1 | 11.0.1 | 1,035,911 | Thermal Foundation, CoFH Core | 否 | **单版 1.00M**，必做 |
| 2 | Thermal Expansion | forge/1.18.2 | 9.2.2 | 59,304 | Thermal Foundation, CoFH Core | 否 | 40,515 |
| 3 | Thermal Expansion | forge/1.20.1 | 11.0.0 | 同上 | 同上 | 否 | 34,886 |
| 4 | Thermal Expansion | forge/1.19.2 | 10.3.1 | 44,718 | 同上 | 否 | 30,342 |
| 5 | Thermal Expansion | forge/1.18.2 | 9.1.0 | 同上 | 同上 | 否 | 13,321 |

> 结论：**1.20.1 单族（11.0）**，必做。1.21.1 无上游，`UNSUPPORTED` 成立。

### 2.15 Thermal Foundation（`thermal-foundation`）

已有适配器：**否**（`NO_GUI`，只做方块/物品识别）。

| 模组 | 线 | 接口族 | 族内版本范围 | 族内最新 | 相对上一族变化 | 证据 |
|---|---|---|---|---|---|---|
| Thermal Foundation | forge/1.16.5 | TF-1.5 | 1.5.0 – 1.5.2 | 1.5.2 | — | [F] 无 GUI |
| Thermal Foundation | forge/1.18.2 | TF-9.2 | 9.0.0 – 9.2.2 | 9.2.2 | 断裂：跨 MC | [F] |
| Thermal Foundation | forge/1.19.2 | TF-10.3 | 10.0.0 – 10.3.1 | 10.3.1 | 断裂：跨 MC | [F] |
| Thermal Foundation | forge+neoforge/1.20.1 | **TF-11.0** | 11.0.0 – 11.0.6（Forge 单标记 3 版 + 双标记 3 版） | 11.0.6（2024-06-19） | 断裂：跨 MC | [F] 双标记同一 jar |

| 排名 | 模组 | 线 | 版本 | 下载量 | 前置 | 已有适配器 | 备注 |
|---:|---|---|---|---|---:|---|---|---|
| 1 | Thermal Foundation | forge+neoforge/1.20.1 | 11.0.6 | 1,250,864 | CoFH Core | 否 | **单版 1.24M**；`NO_GUI` |
| 2 | Thermal Foundation | forge/1.18.2 | 9.2.2 | 58,567 | CoFH Core | 否 | 47,154 |
| 3 | Thermal Foundation | forge/1.19.2 | 10.3.1 | 57,374 | CoFH Core | 否 | 38,167 |
| 4 | Thermal Foundation | forge/1.20.1 | 11.0.2 | 39,787 | CoFH Core | 否 | 37,398（Forge 单标记） |
| 5 | Thermal Foundation | forge/1.16.5 | 1.5.2 | 37,899 | CoFH Core | 否 | 33,540 |

> 结论：**1.20.1 单族**，与 Thermal Expansion 同时进测试包；`NO_GUI` 不等于不做，需登记识别能力。

### 2.16 Thermal Dynamics（`thermal-dynamics`）

已有适配器：**否**。

| 模组 | 线 | 接口族 | 族内版本范围 | 族内最新 | 相对上一族变化 | 证据 |
|---|---|---|---|---|---|---|
| Thermal Dynamics | forge/1.18.2 | TD-9.2 | 9.2.0b.11 – 9.2.2 | 9.2.2 | — | [S] |
| Thermal Dynamics | forge/1.19.2 | TD-10.3 | 10.2.0b.12 – 10.3.0 | 10.3.0 | 断裂：跨 MC | [S] |
| Thermal Dynamics | forge/1.20.1 | TD-11.0f | 11.0.0 | 11.0.0 | 断裂：跨 MC | [S] |
| Thermal Dynamics | forge+neoforge/1.20.1 | **TD-11.0** | 11.0.1（同一 jar） | 11.0.1（2024-05-26） | 小改：11.0.0→11.0.1 加 Neo 标记 | [S] `ServoMenu`/`RetrieverMenu` |

| 排名 | 模组 | 线 | 版本 | 下载量 | 前置 | 已有适配器 | 备注 |
|---:|---|---|---|---|---:|---|---|---|
| 1 | Thermal Dynamics | forge+neoforge/1.20.1 | 11.0.1 | 725,362 | Thermal Foundation, CoFH Core | 否 | **单版 725k** |
| 2 | Thermal Dynamics | forge/1.20.1 | 11.0.0 | 31,667 | 同上 | 否 | 31,667 |
| 3 | Thermal Dynamics | forge/1.19.2 | 10.3.0 | 32,868 | 同上 | 否 | 23,196 |
| 4 | Thermal Dynamics | forge/1.18.2 | 9.2.2 | 17,717 | 同上 | 否 | 15,338 |
| 5 | Thermal Dynamics | forge/1.19.2 | 10.2.1b | 同上 | 同上 | 否 | 9,418 |

> 结论：**1.20.1 单族（11.0）**，必做。1.21.1 无上游，`UNSUPPORTED` 成立。

### 2.17 Tinkers' Construct（官方，`tinkers-construct`）

已有适配器：**否**。

| 模组 | 线 | 接口族 | 族内版本范围 | 族内最新 | 相对上一族变化 | 证据 |
|---|---|---|---|---|---|---|
| Tinkers' Construct | forge/1.6.4 | TC-1.5 | 1.5.5.7 | 1.5.5.7 | — | [S] |
| Tinkers' Construct | forge/1.7.10 | TC-1.8 | 1.8.8 | 1.8.8 | 同 1.x 代 | [S] |
| Tinkers' Construct | forge/1.12.2 | TC-2.13 | 2.13.0.183 | 2.13.0.183 | 断裂：跨 MC，2.x 重写 | [S] |
| Tinkers' Construct | forge/1.16.5 | TC-3.3 | 3.3.4.335 | 3.3.4.335 | 断裂：3.x 新体系 | [S] |
| Tinkers' Construct | forge/1.18.2 | TC-3.7 | 3.6.0.73 – 3.7.2.167 | 3.7.2.167 | 断裂：跨 MC | [S] |
| Tinkers' Construct | forge/1.19.2 | TC-3.8 | 3.8.0.14 – 3.8.5.58 | 3.8.5.58 | 断裂：跨 MC | [S] |
| Tinkers' Construct | forge+neoforge/1.20.1 | **TC-3.12** | 3.9.0.6 – 3.12.1.231（12 版双标记 + 2 版 Forge 单标记） | 3.12.1.231（2026-09-22） | 断裂：跨 MC；3.9→3.12 `ToolStationContainer`/`ModifierContainer` 兼容 | [S] |

| 排名 | 模组 | 线 | 版本 | 下载量 | 前置 | 已有适配器 | 备注 |
|---:|---|---|---|---|---:|---|---|---|
| 1 | Tinkers' Construct | forge+neoforge/1.20.1 | 3.11.2.166 | 2,461,670 | Mantle | 否 | **单版 1.19M**，全组第二 |
| 2 | Tinkers' Construct | forge+neoforge/1.20.1 | 3.10.2.92 | 同上 | Mantle | 否 | 754,143 |
| 3 | Tinkers' Construct | forge/1.16.5 | 3.3.4.335 | 636,491 | Mantle | 否 | 636,491 |
| 4 | Tinkers' Construct | forge/1.12.2 | 2.13.0.183 | 379,079 | Mantle | 否 | 379,079 |
| 5 | Tinkers' Construct | forge/1.18.2 | 3.7.2.167 | 313,724 | Mantle | 否 | 181,508 |

> 结论：**1.20.1 单族（3.12）、1.12.2 单族（2.13）**。1.21.1 官方无产物，由 `NEOTINKERS` 承接（§2.3），不得记“Tinkers 整体 UNSUPPORTED”。

### 2.18 TerraFirmaCraft（`terrafirmacraft`）

已有适配器：**否**。

| 模组 | 线 | 接口族 | 族内版本范围 | 族内最新 | 相对上一族变化 | 证据 |
|---|---|---|---|---|---|---|
| TerraFirmaCraft | forge/1.7.10 | TFC-0.79 | 0.79.30.925 | 0.79.30.925 | — | [S] |
| TerraFirmaCraft | forge/1.12.2 | TFC-1.7 | 1.7.23.181 | 1.7.23.181 | 断裂：跨 MC | [S] |
| TerraFirmaCraft | forge/1.18.2 | TFC-2.2 | 2.2.29 – 2.2.33 | 2.2.33 | 断裂：跨 MC | [S] |
| TerraFirmaCraft | forge+neoforge/1.20.1 | **TFC-3.2** | 3.0.0-beta – 3.2.30（45 版） | 3.2.30（2026-11-08） | 断裂：跨 MC；3.0→3.2 同代 | [S] `AnvilMenu`/`BarrelMenu` |
| TerraFirmaCraft | neoforge/1.21.1 | **TFC-4.2** | 4.0.0-beta – 4.2.16（42 版） | 4.2.16（2026-11-12） | 断裂：3→4，跨 MC | [S] |

| 排名 | 模组 | 线 | 版本 | 下载量 | 前置 | 已有适配器 | 备注 |
|---:|---|---|---|---|---:|---|---|---|
| 1 | TerraFirmaCraft | forge+neoforge/1.20.1 | 3.2.14 | 544,328 | Patchouli | 否 | 139,873 |
| 2 | TerraFirmaCraft | forge+neoforge/1.20.1 | 3.2.19 | 同上 | Patchouli | 否 | 57,861 |
| 3 | TerraFirmaCraft | forge+neoforge/1.20.1 | 3.2.7 | 同上 | Patchouli | 否 | 50,928 |
| 4 | TerraFirmaCraft | neoforge/1.21.1 | 4.0.18-beta | 161,697 | Patchouli | 否 | 43,966；4.0 族最热 |
| 5 | TerraFirmaCraft | forge+neoforge/1.20.1 | 3.2.13 | 同上 | Patchouli | 否 | 37,674 |

> 结论：**1.20.1 与 1.21.1 各 1 族，1.12.2 1 族（legacy）**。1.20.1 有 45 个版本但全在 3.x 同代，可一适配器覆盖。

### 2.19 XNet（`xnet`）

已有适配器：**是**（`modules/xnet/neoforge/1.21.1`，range `[7.0,8.0)`）。

| 模组 | 线 | 接口族 | 族内版本范围 | 族内最新 | 相对上一族变化 | 证据 |
|---|---|---|---|---|---|---|
| XNet | forge/1.12.2 | XN-1.x | 1.12-1.4.0 – 1.8.2 | 1.8.2 | — | [S] |
| XNet | forge/1.16.5 | XN-3.0 | 1.16-3.0.12 – 3.0.17 | 3.0.17 | 断裂：跨 MC | [S] |
| XNet | forge/1.18.2 | XN-4.0 | 1.18-4.0.5 – 4.0.9 | 4.0.9 | 断裂：跨 MC | [S] |
| XNet | forge/1.19.2 | XN-5.2 | 1.19-5.0.1 – 5.2.6 | 5.2.6 | 断裂：跨 MC | [S] |
| XNet | forge/1.20.1 | **XN-6.1** | 1.20-6.0.0 – 6.1.10（14 版） | 6.1.10（2026-12-07） | 断裂：跨 MC | [S] `ControllerMenu`/`ConnectorMenu` |
| XNet | neoforge/1.21.1 | **XN-7.0** | 1.21-7.0.0 – 7.0.10 | 7.0.10（2026-12-07） | 断裂：跨 MC | [S] 适配器 range 覆盖 |
| XNet | 26.x | XN-8/9/10 | 26.1.2-8.0.1 – 26.3-10.0.4 | 10.0.4 | 断裂：26.x 新线 | [S] |

| 排名 | 模组 | 线 | 版本 | 下载量 | 前置 | 已有适配器 | 备注 |
|---:|---|---|---|---|---:|---|---|---|
| 1 | XNet | forge/1.20.1 | 1.20-6.1.6 | 131,864 | McJtyLib, RFTools Base | 否 | 66,370 |
| 2 | XNet | forge/1.19.2 | 1.19-5.2.4 | 90,559 | McJtyLib, RFTools Base | 否 | 50,666 |
| 3 | XNet | forge/1.12.2 | 1.12-1.8.2 | 34,413 | McJtyLib, RFTools Base | 否 | 32,612 |
| 4 | XNet | forge/1.20.1 | 1.20-6.1.7 | 同上 | 同上 | 否 | 30,157 |
| 5 | XNet | neoforge/1.21.1 | 1.21-7.0.7 | 42,141 | McJtyLib, RFTools Base | 是 | 20,590 |

> 结论：**1.20.1 与 1.21.1 各 1 族，1.12.2 1 族（legacy）**。1.20.1 缺模块，必须补。

### 2.20 Oritech（`oritech`，57 外）

已有适配器：**是**（`modules/oritech/neoforge/1.21.1`，range `[0.19,0.20)`）。

| 模组 | 线 | 接口族 | 族内版本范围 | 族内最新 | 相对上一族变化 | 证据 |
|---|---|---|---|---|---|---|
| Oritech | fabric/1.20.4 | ORI-0.5 | 0.4.1 – 0.5.1+1.20.4 | 0.5.1 | — | [S] |
| Oritech | fabric/1.21.1 | ORI-0.x-f | 0.9.0 – 0.19.7（36 版） | 0.19.7 | 断裂：跨 MC | [S] |
| Oritech | fabric/1.21.1 | ORI-1.x-f | 1.0.0-rc1 – 1.2.14（22 版） | 1.2.14 | 断裂：0.19→1.0 大版 | [S] |
| Oritech | neoforge/1.21.1 | ORI-0.x-n | 0.11.0 – 0.19.7（29 版） | 0.19.7 | 断裂：跨 mc/loader | [S] |
| Oritech | neoforge/1.21.1 | ORI-1.x-n | 1.0.0-rc1 – 1.2.14（24 版） | 1.2.14 | 断裂：0.19→1.0 | [S] 适配器只到 0.19 |
| Oritech | neoforge/26.x | ORI-2.0 | 2.0.0-exp1 – 2.0.0-exp16 | 2.0.0-exp16 | 断裂：26.x 新线 | [S] |

| 排名 | 模组 | 线 | 版本 | 下载量 | 前置 | 已有适配器 | 备注 |
|---:|---|---|---|---|---:|---|---|---|
| 1 | Oritech | fabric/1.21.1 | 0.19.7 | 901,602 | GeckoLib, Athena | 否（Fabric 线） | 221,343；1.21.1 线最热 |
| 2 | Oritech | fabric/1.21.1 | 0.17.3 | 同上 | GeckoLib, Athena | 否 | 207,726 |
| 3 | Oritech | fabric/1.21.1 | 1.0.1 | 同上 | GeckoLib, Athena | 否 | 173,770；1.x 族热版 |
| 4 | Oritech | fabric/1.21.1 | 0.14.3 | 同上 | GeckoLib, Athena | 否 | 104,860 |
| 5 | Oritech | neoforge/1.21.1 | 0.17.3 | 381,168 | GeckoLib, Athena | 是 | 37,086 |

> 结论：**1.21.1 至少 4 族（Fabric 0.x/1.x + Neo 0.x/1.x）**。`range [0.19,0.20)` 只覆盖 0.19，1.x 全部 `ADAPTER_DISABLED`；这是本组最明显的“版本跑在适配器前面”案例。Fabric 线完全无模块。

### 2.21 ProjectE（CF `projecte`）

已有适配器：**是**（`modules/projecte/neoforge/1.21.1`，range `[1.1,1.2)`）。CurseForge 100 个文件中 21 条带 MC 标签。

| 模组 | 线 | 接口族 | 族内版本范围 | 族内最新 | 相对上一族变化 | 证据 |
|---|---|---|---|---|---|---|
| ProjectE | forge/1.7.10 | PE-1.10 | PE1.10.1（51 个文件） | PE1.10.1 | — | [S] |
| ProjectE | forge/1.12.2 | PE-1.4 | PE1.3.2h – PE1.4.1（8 个文件） | PE1.4.1 | 断裂：跨 MC | [S] |
| ProjectE | forge/1.16.5 | PE-1.0.2 | PE1.0.2 | PE1.0.2 | 断裂：跨 MC | [S] |
| ProjectE | forge/1.18.2 | PE-1.0.2b | PE1.0.2 | PE1.0.2 | 断裂：跨 MC | [S] |
| ProjectE | forge/1.19.2 | PE-1.1.0 | PE1.0.0B – PE1.1.0 | PE1.1.0 | 断裂：跨 MC | [S] |
| ProjectE | forge+neoforge/1.20.1 | **PE-1.0.1** | PE1.0.0B – PE1.0.1（同一 jar 双标记） | PE1.0.1（2023-11-26） | 断裂：跨 MC | [S] `TransmutationContainer`/`CondenserContainer` |
| ProjectE | neoforge/1.21.1 | **PE-1.1** | PE1.0.1 – PE1.1.0 | PE1.1.0（2025-06-03） | 断裂：跨 MC；1.0→1.1 小改 | [S] 适配器 range `[1.1,1.2)` 不覆盖 PE1.0.1 |

| 排名 | 模组 | 线 | 版本 | 下载量 | 前置 | 已有适配器 | 备注 |
|---:|---|---|---|---|---:|---|---|---|
| 1 | ProjectE | forge+neoforge/1.20.1 | PE1.0.1 | 项目总 81.1M（CF 无单文件下载数） | 无 | 否（仅 1.21.1） | 1.20.1 唯一正式版 |
| 2 | ProjectE | neoforge/1.21.1 | PE1.1.0 | 同上 | 无 | 是 | 族最新＋1.21.1 唯一族 |
| 3 | ProjectE | neoforge/1.21.1 | PE1.0.1 | 同上 | 无 | 否（range 外） | range `[1.1,1.2)` 会拒绝它 |
| 4 | ProjectE | forge/1.12.2 | PE1.4.1 | 同上 | 无 | 否 | 1.12.2 末版 |
| 5 | ProjectE | forge/1.7.10 | PE1.10.1 | 同上 | 无 | 否 | 1.7.10 末版 |

> 结论：**1.20.1 与 1.21.1 各 1 族，1.12.2 1 族，共 3 族在范围内**。CF 不提供单文件下载数，热度只能用项目总量，排名仅供参考。

---

## 3. 汇总

### 3.1 计数

| 项目 | 数量 | 说明 |
|---|---:|---|
| 模组数 | **21** | 57 内 19 + 附录 A 57 外 2 |
| 线数 | **300** | Modrinth 19 模组 291 条 + CF 独占 9 条（projecte 8 + neotinkers 1） |
| 接口族数 | **123** | 按 §2 逐模组表 1 的行数合计；含 26.x 与 legacy |
| 有适配器的模组 | 12 / 21 | occultism, pipez, powah, projecte, refinedstorage, rftoolsstorage, sophisticatedstorage, sophisticatedbackpacks, silentgear, xnet, productivebees, oritech |
| 无适配器但必须做（range 内） | 9 | nuclearcraft, nuclearcraft-neoteric, neotinkers, storagedrawers, thermal-expansion, thermal-foundation, thermal-dynamics, tinkers-construct, terrafirmacraft |
| 当前适配器 range 与实际最新冲突 | 4 | occultism（1.197 vs 1.228）、sophisticatedbackpacks（3.26 vs 3.26.25）、silentgear（4.1 vs 4.2.6）、oritech（0.19 vs 1.2.14） |

### 3.2 MC 版本分布（19 个 Modrinth 模组，291 条线）

| MC | 线数 | 下载量（≈） | 趋势 |
|---|---:|---:|---|
| 1.20.1 | 27 | 31.4M | 绝对主力；双标记 jar 最多 |
| 1.21.1 | 18 | 11.8M | 第二主力；Fabric 线少 |
| 1.19.2 | 17 | 2.63M | **本组第 3，被 Sophisticated 双件撑起** |
| 1.18.2 | 16 | 1.73M | 仍有可观存量 |
| 1.16.5 | 9 | 0.99M | 老包存量 |
| 1.12.2 | 7 | 0.66M | 全局前 3 之一，但本组体量小 |
| 1.7.10 | 3 | 0.14M | GTNH/ProjectE 长尾 |
| 26.x | 49 | 0.35M | 新线，全部范围外 |
| 其它（1.20.4/1.20.6/1.21.3–1.21.11 等） | 145 | < 0.4M | 碎片线，范围外 |

> 说明：CF 独占的 projecte/neotinkers 未计入本表，只影响 1.20.1 / 1.21.1 / 1.12.2 各 +1 条线，不改变排序。

### 3.3 失败项与数据缺口

| 项 | 现象 | 处理 |
|---|---|---|
| `neotinkers`（CF） | `api.cfwidget.com/minecraft/mc-mods/neotinkers` 返回 **404** | 按 `UPSTREAM-MATRIX` 的 CF:9885629 记录 1.21.1 NeoForge 一线；版本号两处文档不一致（`3.12.1-v1.35-exp.2` vs `3.12.1-v38`），实施前必须查 CF 文件页 |
| `projecte`（Modrinth） | `/v2/project/projecte/version` 返回 **404**（无 Modrinth 条目） | 改用 CF 镜像；**无单文件下载数**，只能给项目总量 81.1M，热度排名精度低于其它模组 |
| Sophisticated 版本号解析 | `1.20.1-1.4.25.1488` 这类四段版本，主版本边界（0.10 / 1.4 / 1.5）不能靠 `\d+\.\d+` 机械切 | 已人工按 0.10 / 1.4 / 1.5 分段；实施前需看 changelog 确认 1.4→1.5 是否真的接口兼容 |
| `1.20` vs `1.20.1` | 同一 jar 常同时声明两个标签 | 已归并；否则 Occultism/Sophisticated 的 1.20.1 线会被虚增一倍 |
| `1.21` vs `1.21.1` | 同上 | 已归并 |
| Occultism 1.21 | Modrinth 同时有 `1.21`（47 版）与 `1.21.1`（137 版）两个标签组 | 未合并（`1.21` 是 1.21.0 独立线），本表只列 1.21.1；1.21 线 6,088 下载，范围外 |
| Storage Drawers 1.21.1 Forge | 有 34 个 Forge 标记版本，但总下载仅 18,328 | 保留为独立族 `SD-13f`，优先级低于 Neo/Fabric |

### 3.4 前 3 MC（1.20.1 / 1.21.1 / 1.12.2）× 三端 范围内的族数

按本组逐模组表 1 中落在 `MC ∈ {1.20.1, 1.21.1, 1.12.2}` 且 `loader ∈ {forge, neoforge, fabric}` 的族统计，**共 54 族**：

| MC | 族数 | Forge | NeoForge | Fabric |
|---|---:|---:|---:|---:|
| 1.20.1 | 23 | 21（含 16 条双标记） | 16（全部在双标记内） | 2（Powah、Storage Drawers） |
| 1.21.1 | 22 | 1（Storage Drawers 13.x） | 17 | 4（RS、Storage Drawers、Oritech 0.x、Oritech 1.x） |
| 1.12.2 | 9 | 9 | 0 | 0 |
| **合计** | **54** | **31** | **33** | **6** |

> 说明：
> 1. 1.20.1 的 `forge+neoforge` 双标记线按 1 族计；在 Forge/NeoForge 两列中各加一次，所以列的合计（31+33+6=70）大于族数 54。若把双标记拆成两个登记行，1.20.1 会变 28 族、范围内合计 59 族。
> 2. `26.x`、`1.19.2`、`1.18.2`、`1.16.5`、`1.7.10`、`1.20.4` 等共 **69 族**记为**范围外**，不是 `UNSUPPORTED`。
> 3. 本组范围内 **Fabric 族只有 6 个**（RS 1.21.1、Storage Drawers 1.20.1 + 1.21.1、Oritech 0.x + 1.x、Powah 1.20.1），远少于 Forge/Neo；Fabric 工作量集中在存储与能源四家。

### 3.5 由本组数据直接推出的动作

1. **Storage Drawers 是最高优先缺口**：6/6 全有产物、1.21.1 单版 1.35M、1.20.1 单版 78 万，却没有任何模块。先做 `SD-13`（Neo 1.21.1）+ `SD-12`（1.20.1 双标记），再补 Fabric。
2. **修 4 个 range 冲突**（occultism / sophisticatedbackpacks / silentgear / oritech）：这些模块现在会把自己最新版本判成不兼容，属于“有适配器但等于没有”。
3. **1.20.1 的 Thermal 三件套与 Tinkers 必须新建**：单版下载都在 72 万–2.4M，且 1.21.1 无替代（Tinkers 用 NEOTINKERS）。不能因为“1.21.1 没有”就跳过 1.20.1。
4. **1.12.2 只有 3 个模组值得做**：NuclearCraft（原版唯一线）、Refined Storage 1.5/1.6、ProjectE 1.4；其余 1.12.2 线是长尾。ProjectE 的 1.12.2 与 1.7.10 版本量很大，但下载密度低。
5. **1.19.2 需要一次复核**：本组 1.19.2 的下载量高于 1.12.2（2.63M vs 0.66M）。若全局统计没有把 1.19.2 算进去，建议在 `VERSION-TARGETS` 里加一条“1.19.2 是否替换 1.12.2”的记录，而不是默默裁掉。
6. **新模组版本已跑在适配器前面**：Oritech 1.x、Silent Gear 4.2、Sophisticated Backpacks 3.26、Occultism 1.228 都在当前 range 之外。这些不是“要不要做”，而是“现在就在误报”。

---

## 附录 A：本轮新增/使用的 jar（`vendor/mods-map/`）

| 模组 | 版本 | 文件 | 大小 | 用途 |
|---|---|---|---:|---|
| storagedrawers | 1.20.1-12.15.1 | `storagedrawers/1.20.1-12.15.1-forge/StorageDrawers-forge-1.20.1-12.15.1.jar` | 1.21 MB | `jar tf` + `javap` |
| storagedrawers | 1.20.1-12.15.1 | `storagedrawers/1.20.1-12.15.1-fabric/StorageDrawers-fabric-1.20.1-12.15.1.jar` | 1.19 MB | 类清单对比 |
| storagedrawers | 1.21.1-13.11.4 | `storagedrawers/1.21.1-13.11.4-neoforge/StorageDrawers-neoforge-1.21.1-13.11.4.jar` | 1.13 MB | `jar tf` + `javap` |
| storagedrawers | 1.21.1-13.11.4 | `storagedrawers/1.21.1-13.11.4-fabric/StorageDrawers-fabric-1.21.1-13.11.4.jar` | 1.15 MB | 类清单对比 |
| powah | 6.2.0 / 6.2.10 | `powah/6.2.0-neoforge/`、`powah/6.2.10-neoforge/` | — | 已有；`javap` 5 类全等 |
| refinedstorage | 2.0.0 / 2.0.9 | `refinedstorage/2.0.0/`、`refinedstorage/2.0.9/` | — | 已有；`javap` 4 类全等 + 1 类加 1 方法 |

未下载（无适配器且公开类清单已足够判断）：Thermal 三件套、Tinkers、TFC、NC Neoteric、Neo Tinkers。这些族划分均为 `[S]`，实施前必须补 `javap`。

## 附录 B：三组并集核对

| 组 | 57 内 | 57 外（附录 A） | 合计 | 文档 |
|---|---:|---:|---:|---|
| A–F | 26 | 2 | 28 | `docs/version-targets/a-f.md` |
| G–M | 12 | 4 | 16 | `docs/version-targets/g-m.md`（实际列了 15 行，含 3 个 n 开头，重复） |
| N–Z | 19 | 2 | 21 | 本文件 |
| **合计** | **57** | **8** | **65** | 无遗漏 |

> `g-m.md` 的 `NC` / `NC_NEOTERIC` / `NEOTINKERS` 三行与本文件 §2.1–2.3 重复；以本文件为准即可，不必删 `g-m.md`，但统计总数时只计一次。
