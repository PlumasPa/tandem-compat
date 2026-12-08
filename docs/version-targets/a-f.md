# 版本靶点调研 A–F（slug 首字母 A–F）

> 调研日期：2026-12-08  
> 范围：`tandem/docs/COMPAT-RESEARCH-CN.md` + `tandem/docs/UPSTREAM-MATRIX.md`（含附录 A slug 表）中的全部 57 个模组里，slug 首字母 **A–F** 的 26 个。  
> 本文件只写调研结论，不改代码、不跑 Gradle、不启动游戏。  
> 原始数据：Modrinth `/v2/project/<slug>/version`；CurseForge `api.cfwidget.com`。字节码证据：`vendor/mods-map/` 下已下载 jar 的 `jar tf` / `javap -p`。

## 0. 本组模组清单（26 个）

| # | 模组 | 模块 ID / 说明 | Modrinth slug | 已有适配器 |
|---:|---|---|---|---|
| 1 | Applied Energistics 2 | `AE2` | `ae2` | 是 |
| 2 | Apotheosis | `APOTHEOSIS` | `apotheosis` | 是 |
| 3 | Ars Nouveau | `ARS` | `ars-nouveau` | 是 |
| 4 | AE2 Wireless Terminals | `AE2WTLIB` | `applied-energistics-2-wireless-terminals` | 是 |
| 5 | Applied Flux | `APPFLUX` | `appflux` | 是 |
| 6 | Actually Additions | `ACTUALLYADDITIONS` | `actually-additions` | 是 |
| 7 | Avaritia / AvaritiaNeo | `AVARITIA` | `avaritianeo` | 否 |
| 8 | Ad Astra | `AD_ASTRA` | `ad-astra` | 否 |
| 9 | Advanced Peripherals | `ADV_PERIPH` | `advancedperipherals` | 否 |
| 10 | AE2 Things | `AE2_THINGS` | `ae2things`（Forge 分支走 CF） | 否 |
| 11 | Applied Mekanistics | `APPLIED_MEK` | `applied-mekanistics` | 是 |
| 12 | Botania | `BOTANIA` | `botania` | 否 |
| 13 | Blood Magic | `BLOOD` | `blood-magic` | 否 |
| 14 | Create | `CREATE` | `create` | 是 |
| 15 | Create（Fabric 移植） | `CREATE`（Fabric 线） | `create-fabric` | 是 |
| 16 | Create: Crafts & Additions | `CREATE_CA` | `createaddition` | 是 |
| 17 | Create: Enchantment Industry | `CREATE_EI` | `create-enchantment-industry` | 是 |
| 18 | Create: New Age | `CREATE_NA` | `create-new-age` | 否 |
| 19 | Create: Applied Kinetics | `CREATE_AK` | `create-applied-kinetics` | 否 |
| 20 | Croptopia | `CROPTOPIA` | CF: `croptopia` | 是 |
| 21 | Draconic Evolution | `DRACONIC` | `draconic-evolution` | 是 |
| 22 | Extreme Reactors（Big Reactors 归一） | `EXTREME_REACTORS` | `extreme-reactors` | 是（`bigreactors`） |
| 23 | Ender IO | `EIO` | `enderio` | 是 |
| 24 | ExtendedAE | `EXTENDEDAE` | `extendedae-plus` | 是 |
| 25 | Entangled | `ENTANGLED` | `entangled` | 是 |
| 26 | Farmer's Delight（含 Refabricated） | `FARMERSDELIGHT` | `farmers-delight` / `farmers-delight-refabricated` | 是 |
| 27 | Functional Storage | `FUNCSTORAGE` | `functional-storage` | 是 |

> 计数说明：上表按“模组/模块”计 27 行；`Create` 与 `Create（Fabric 移植）` 同属一个模块，合并后 **26 个模组**。  
> A–F + 其他两组（G–M、N–Z）应覆盖全部 57 个模块；本组不含 `Flux Networks`（仅出现在 UPSTREAM-MATRIX §6/附录 A 的补充项，不属于 57 主清单）。

## 1. 方法与证据等级

- 线 = `loader + MC`（如 `forge-1.20.1`、`neoforge-1.21.1`、`fabric-1.20.1`）。下载量按该线全部版本的 `downloads` 求和；热度排名按版本自身 `downloads`。
- **接口族**：同一线内我们实际引用的类/方法签名一致的一组版本。族代表取“该族内下载量最高的版本”（便于热度排序）；族最新版本单列在表 1。
- 证据：
  - `[V]` = 已对 jar 做 `javap -p` / `jar tf` 对比（本组对 AE2、AE2WTLib、Create、Create CA、Create EI、Apotheosis、Ars Nouveau、Farmer's Delight、Functional Storage 做了字节码核对）。
  - `[S]` = 按版本号大版本边界、官方 changelog、类清单推测，实施前必须补 `javap`。
  - `[F]` = 无 GUI/无槽位，仅元数据与配方。
- 下载上限：每模组 ≤ 4 个 jar，全部落在 `vendor/mods-map/<mod>/<version>/`。
- 已有适配器判定：以 `tandem-compat/modules/` 是否存在该模块目录为准；`ADAPTER-VERSION-MAP.md` 目前只登记了 1.21.1 NeoForge 线，其他 loader/MC 线尚未登记。

## 2. 逐模组：接口族与热度前 5

### A.1 Applied Energistics 2（`ae2`）

已有适配器：**是**。`modules/ae2/neoforge/1.21.1`，映射表范围 `[19.2,20)`。

| 模组 | 线(loader-MC) | 接口族 | 族内版本范围 | 该族最新版本 | 相对上一族的变化 | 证据 |
|---|---|---|---|---|---|---|
| AE2 | forge-1.20.1 | F1 | 15.0.0-alpha – 15.4.12 | 15.4.12 | —（相对 12.x：断裂，跨 MC 大版本） | [S] 版本线 |
| AE2 | fabric-1.20.1 | F1 | 15.0.0-alpha – 15.4.12 | 15.4.12 | 与 Forge 15.x 同 API，仅 loader 入口不同 | [S] |
| AE2 | neoforge-1.20.1 | F1 | 15.0.6-beta – 15.3.6 | 15.3.6 | 与 Forge 15.x 同 API；该线未发布 15.4.x | [S] |
| AE2 | neoforge-1.21.1 | F2 | 19.0.20-beta – 19.1.3-beta | 19.1.3-beta | 相对 F1：断裂（15→19，MC 1.20→1.21） | [S] |
| AE2 | neoforge-1.21.1 | F3 | 19.2.4 – 19.2.20 | 19.2.20 | **无变化**：19.2.4→19.2.20 的 8 个引用类签名一致 | [V] `vendor/mods-map/_classes/ae2.txt` + `build-logs/apimap/ae2` |
| AE2 | fabric-1.19.2 | F4 | 12.2.0-beta – 12.9.9 | 12.9.9 | — | [S] |

尾线（单族、低热度）：`forge-1.19.2 12.x=12.9.12`、`fabric-1.18.2 11.x=11.7.6`、`forge-1.18.2 11.x`、`neoforge-1.20.4 17.x`、`neoforge-1.21 19.0–19.1`、`neoforge-26.1.2 26.1.x`、`neoforge-26.3 26.3.x`。

| 排名 | 模组 | 线 | 版本(族代表) | 下载量 | 前置 | 已有适配器 | 备注 |
|---:|---|---|---|---:|---|---|---|
| 1 | AE2 | forge-1.20.1 | 15.4.10 | 1,273,411 | GuideME | 是（需扩到 1.20.1） | 15.x 族热版；族最新 15.4.12 |
| 2 | AE2 | fabric-1.20.1 | 15.4.10 | 872,962 | 无 | 是（需扩 Fabric） | 15.x 族 |
| 3 | AE2 | neoforge-1.21.1 | 19.2.17 | 672,249 | GuideME | 是 | 19.2 族；已 javap 验证稳定 |
| 4 | AE2 | neoforge-1.20.1 | 15.2.13 | 195,560 | 无 | 是（Neo 1.20.1 线） | 15.x 族，止步 15.3.6 |
| 5 | AE2 | fabric-1.19.2 | 12.9.8 | 117,693 | 无 | 否 | 12.x 族（范围外候选） |

### A.2 Apotheosis（`apotheosis`）

已有适配器：**是**（`modules/apotheosis`，1.21.1 NeoForge）。

| 模组 | 线(loader-MC) | 接口族 | 族内版本范围 | 该族最新版本 | 相对上一族的变化 | 证据 |
|---|---|---|---|---|---|---|
| Apotheosis | forge-1.20.1 | F1 | 7.4.8 | 7.4.8 | — | [S] |
| Apotheosis | neoforge-1.21.1 | F2 | 8.5.4 – 8.9.0 | 8.9.0 | **小改**：`GemCaseMenu` 新增 `getUpgradeMaterial(int)`；`SalvagingMenu`/`ReforgingMenu` 无变化 | [V] `vendor/mods-map/apotheosis/{8.5.4,8.9.0}` |
| Apotheosis | neoforge-26.1.2 | F3 | 9.0.2 – 9.1.0 | 9.1.0 | 相对 F2：大版本 9.x，断裂（26.x 新线） | [S] |

| 排名 | 模组 | 线 | 版本(族代表) | 下载量 | 前置 | 已有适配器 | 备注 |
|---:|---|---|---|---:|---|---|---|
| 1 | Apotheosis | forge-1.20.1 | 7.4.8 | 274,739 | Placebo, Apothic Attributes, Patchouli | 否（仅 1.21.1） | 7.x 族，仅此一版 |
| 2 | Apotheosis | neoforge-1.21.1 | 8.9.0 | 65,089 | 同上 | 是 | 8.x 族最新；与 8.5.4 同族 |
| 3 | Apotheosis | neoforge-1.21.1 | 8.7.0 | 40,359 | 同上 | 是 | 8.x 族热版之一 |
| 4 | Apotheosis | neoforge-1.21.1 | 8.8.0 | 21,044 | 同上 | 是 | 8.x 族 |
| 5 | Apotheosis | neoforge-26.1.2 | 9.1.0 | 4,189 | 同上 | 否 | 9.x 新族 |

### A.3 Ars Nouveau（`ars-nouveau`）

已有适配器：**是**（`modules/ars_nouveau`，1.21.1 NeoForge；映射表 `[5.10,6)`）。

| 模组 | 线(loader-MC) | 接口族 | 族内版本范围 | 该族最新版本 | 相对上一族的变化 | 证据 |
|---|---|---|---|---|---|---|
| Ars Nouveau | forge-1.20.1 | F1 | 4.2.4 – 4.12.7 | 4.12.7 | — | [S] |
| Ars Nouveau | neoforge-1.20.1 | F1 | 4.2.4 – 4.12.7 | 4.12.7 | 与 Forge 4.x 同文件/同 API | [S] |
| Ars Nouveau | neoforge-1.21.1 | F2 | 5.8.2 – 5.13.1 | 5.13.1 | 相对 F1：断裂（4→5，MC 1.21） | [S] |
| Ars Nouveau | neoforge-1.21.1 | F3 | 5.14.0 | 5.14.0 | **断裂**：删除 `client.container.StorageTerminalMenu`；`CraftingTerminalMenu` 保留 | [V] `vendor/mods-map/ars/{5.8.2,5.14.0}` |
| Ars Nouveau | forge-1.19.2 | F4 | 3.17.11 – 3.22.3 | 3.22.3 | — | [S] |

| 排名 | 模组 | 线 | 版本(族代表) | 下载量 | 前置 | 已有适配器 | 备注 |
|---:|---|---|---|---:|---|---|---|
| 1 | Ars Nouveau | forge-1.20.1 | 4.12.7 | 2,504,561 | 无 | 否（仅 1.21.1） | 4.x 族；同 jar 也标 Neo 1.20.1 |
| 2 | Ars Nouveau | neoforge-1.21.1 | 5.10.6 | 84,382 | 无 | 是 | 5.8–5.13 族；StorageTerminalMenu 仍存在 |
| 3 | Ars Nouveau | neoforge-1.21.1 | 5.13.1 | 82,536 | 无 | 是 | 5.8–5.13 族最新 |
| 4 | Ars Nouveau | forge-1.19.2 | 3.22.3 | 30,823 | 无 | 否 | 3.x 族 |
| 5 | Ars Nouveau | neoforge-1.21.1 | 5.14.0 | 8,430 | 无 | 否（需新适配器版本） | 5.14 断裂族 |

> 备注：`ADAPTER-VERSION-MAP` 写 `[5.10,6)`，但 5.14 删了 `StorageTerminalMenu`；该范围必须拆成 `[5.10,5.14)` 与 `[5.14,6)`，否则会在 5.14 抛 `NoClassDefFoundError`。

### A.4 AE2 Wireless Terminals（`applied-energistics-2-wireless-terminals`）

已有适配器：**是**（`modules/ae2wtlib`，`[19.3,20)`）。

| 模组 | 线(loader-MC) | 接口族 | 族内版本范围 | 该族最新版本 | 相对上一族的变化 | 证据 |
|---|---|---|---|---|---|---|
| AE2WTLib | fabric-1.20.1 | F1 | 15.0.1-beta – 15.2.1 | 15.2.1 | — | [S] |
| AE2WTLib | forge-1.20.1 | F1 | 15.0.1-beta – 15.3.3 | 15.3.3 | 与 Fabric 15.x 同 API | [S] |
| AE2WTLib | neoforge-1.20.1 | F1 | 15.0.11 – 15.2.3 | 15.2.3 | 与 Forge 15.x 同 API | [S] |
| AE2WTLib | neoforge-1.21.1 | F2 | 19.1.3-beta – 19.2.6 | 19.2.6 | 相对 F1：断裂（15→19） | [S] |
| AE2WTLib | neoforge-1.21.1 | F3 | 19.3.0 – 19.5.1 | 19.5.1 | **无变化**：`WTMenuHost`/`ActionHostResult`/`LongResult` 19.3.0→19.5.1 签名全同 | [V] `build-logs/apimap/ae2wtlib` |

| 排名 | 模组 | 线 | 版本(族代表) | 下载量 | 前置 | 已有适配器 | 备注 |
|---:|---|---|---|---:|---|---|---|
| 1 | AE2WTLib | fabric-1.20.1 | 15.2.1 | 1,489,013 | AE2, Cloth Config, Fabric API | 否（仅 Neo 1.21.1） | 15.x 族最新 |
| 2 | AE2WTLib | neoforge-1.20.1 | 15.2.3 | 519,019 | AE2, Curios, Architectury | 否 | 15.x 族；同 jar 也标 Forge |
| 3 | AE2WTLib | forge-1.20.1 | 15.3.3 | 236,646 | 同上 | 否 | 15.x 族最新 |
| 4 | AE2WTLib | neoforge-1.21.1 | 19.5.1 | 94,070 | AE2 | 是 | 19.3–19.5 族最新；javap 无变化 |
| 5 | AE2WTLib | neoforge-1.21.1 | 19.3.0 | 69,252 | AE2 | 是 | 19.3–19.5 族起点 |

### A.5 Applied Flux（`appflux`）

已有适配器：**是**（`modules/appflux`，`[2.1,3)`）。

| 模组 | 线(loader-MC) | 接口族 | 族内版本范围 | 该族最新版本 | 相对上一族的变化 | 证据 |
|---|---|---|---|---|---|---|
| Applied Flux | forge-1.20.1 | F1 | 1.3.7 | 1.3.7 | — | [S] |
| Applied Flux | neoforge-1.20.1 | F1 | 1.3.7 | 1.3.7 | 与 Forge 同文件/同 API | [S] |
| Applied Flux | neoforge-1.21.1 | F2 | 2.1.4 – 2.1.5 | 2.1.5 | 相对 F1：断裂（1.3→2.1，MC 1.21） | [S] |
| Applied Flux | neoforge-26.1.2 | F3 | 1.0.1（26.1 线） | 1.0.1 | 新线，JAR 独立 | [S] |

| 排名 | 模组 | 线 | 版本(族代表) | 下载量 | 前置 | 已有适配器 | 备注 |
|---:|---|---|---|---:|---|---|---|
| 1 | Applied Flux | forge-1.20.1 | 1.3.7 | 68,989 | AE2, Glodium | 否 | 1.3 族；同 jar 双 loader |
| 2 | Applied Flux | neoforge-1.20.1 | 1.3.7 | 68,989 | AE2, Glodium | 否 | 同上（同一文件） |
| 3 | Applied Flux | neoforge-1.21.1 | 2.1.5 | 21,734 | AE2, Glodium, GuideME | 是 | 2.1 族最新 |
| 4 | Applied Flux | neoforge-1.21.1 | 2.1.4 | 19,193 | 同上 | 是 | 2.1 族起点 |
| 5 | Applied Flux | neoforge-26.1.2 | 1.0.1 | 940 | AE2, Glodium | 否 | 26.1 新线 |

### A.6 Actually Additions（`actually-additions`）

已有适配器：**是**（`modules/actuallyadditions`，`[1.3,1.4)`）。

| 模组 | 线(loader-MC) | 接口族 | 族内版本范围 | 该族最新版本 | 相对上一族的变化 | 证据 |
|---|---|---|---|---|---|---|
| Actually Additions | neoforge-1.21.1 | F1 | 1.3.0 – 1.3.26 | 1.3.26 | —（1.3.x 内小版本） | [S] |
| Actually Additions | neoforge-1.20.4 | F1 | 1.2.13 – 1.2.14 | 1.2.14 | 相对 1.3：小改（版本号 1.2→1.3） | [S] |
| Actually Additions | forge-1.12.2 | F2 | 1.12.2-r152 | r152 | 断裂（1.12 与 1.21 代码线不同） | [S] |
| Actually Additions | forge-1.7.10 | F3 | 1.7.10-r21 | r21 | 断裂（1.7.10 独立线） | [S] |

| 排名 | 模组 | 线 | 版本(族代表) | 下载量 | 前置 | 已有适配器 | 备注 |
|---:|---|---|---|---:|---|---|---|
| 1 | Actually Additions | neoforge-1.21.1 | 1.3.19 | 63,252 | 无 | 是 | 1.3 族热版 |
| 2 | Actually Additions | neoforge-1.21.1 | 1.3.26 | 34,501 | 无 | 是 | 1.3 族最新 |
| 3 | Actually Additions | forge-1.12.2 | 1.12.2-r152 | 32,040 | 无 | 否 | 1.12 legacy |
| 4 | Actually Additions | neoforge-1.21.1 | 1.3.25 | 28,385 | 无 | 是 | 1.3 族 |
| 5 | Actually Additions | forge-1.7.10 | 1.7.10-r21 | 2,430 | 无 | 否 | 1.7.10 legacy |

### A.7 Avaritia / AvaritiaNeo（`avaritianeo`）

已有适配器：**否**。

| 模组 | 线(loader-MC) | 接口族 | 族内版本范围 | 该族最新版本 | 相对上一族的变化 | 证据 |
|---|---|---|---|---|---|---|
| Avaritia | forge-1.20.1 | F1 | 1.0.1 – 1.1.6 | 1.1.6 | — | [S] |
| Avaritia | neoforge-1.20.1 | F1 | 1.0.1 – 1.1.6 | 1.1.6 | 同文件双 loader | [S] |
| Avaritia | neoforge-1.21.1 | F2 | 1.1.0 – 1.3.1 | 1.3.1 | 小改（1.2/1.3 内容更新） | [S] |
| Avaritia | fabric-1.21.1 | F3 | 1.0.1 – 1.1.7 | 1.1.7 | Fabric 独立实现，类名/注册不同 | [S] |

| 排名 | 模组 | 线 | 版本(族代表) | 下载量 | 前置 | 已有适配器 | 备注 |
|---:|---|---|---|---:|---|---|---|
| 1 | Avaritia | forge-1.20.1 | 1.1.6 | 40,113 | 无 | 否 | 1.1 族最新（Neo 同文件） |
| 2 | Avaritia | neoforge-1.20.1 | 1.1.6 | 40,113 | 无 | 否 | 同一文件 |
| 3 | Avaritia | neoforge-1.21.1 | 1.2.8 | 26,153 | 无 | 否 | 1.2/1.3 族热版 |
| 4 | Avaritia | neoforge-1.21.1 | 1.3.1 | 23,568 | 无 | 否 | 1.3 族最新 |
| 5 | Avaritia | fabric-1.21.1 | 1.1.7 | 15,783 | 无 | 否 | Fabric 1.1 族最新 |

### A.8 Ad Astra（`ad-astra`）

已有适配器：**否**。

| 模组 | 线(loader-MC) | 接口族 | 族内版本范围 | 该族最新版本 | 相对上一族的变化 | 证据 |
|---|---|---|---|---|---|---|
| Ad Astra | fabric-1.20.1 | F1 | 1.15 – 1.15.21 | 1.15.21 | — | [S] |
| Ad Astra | forge-1.20.1 | F1 | 1.15 – 1.15.21 | 1.15.21 | 同版本双 loader，菜单同源 | [S] |
| Ad Astra | fabric-1.19.2 | F2 | 1.0.2 – 1.12.7 | 1.12.7 | —（1.19.2 旧线） | [S] |
| Ad Astra | neoforge-1.21.1 | F3 | 1.16.19 – 1.16.26 | 1.16.26 | 小改（1.15→1.16，内容更新） | [S] |
| Ad Astra | fabric-1.21.1 | F3 | 1.16.19 – 1.16.26 | 1.16.26 | 同 1.16 代码，Fabric 入口 | [S] |

| 排名 | 模组 | 线 | 版本(族代表) | 下载量 | 前置 | 已有适配器 | 备注 |
|---:|---|---|---|---:|---|---|---|
| 1 | Ad Astra | fabric-1.20.1 | 1.15.20 | 1,594,604 | Botarium, Resourceful Lib/Config, Fabric API | 否 | 1.15 族热版 |
| 2 | Ad Astra | forge-1.20.1 | 1.15.20 | 1,068,788 | Botarium, Resourceful Lib/Config | 否 | 1.15 族 |
| 3 | Ad Astra | fabric-1.19.2 | 1.12.7 | 406,194 | 同上 | 否 | 1.12 族最新 |
| 4 | Ad Astra | forge-1.19.2 | 1.12.7 | 70,032 | 同上 | 否 | 1.12 族（Forge） |
| 5 | Ad Astra | neoforge-1.21.1 | 1.16.26 | 59,624 | Resourceful Lib/Config, Common Storage Lib | 否 | 1.16 族最新 |

### A.9 Advanced Peripherals（`advancedperipherals`）

已有适配器：**否**（主要是 CC:T 外设，无机器 GUI）。

| 模组 | 线(loader-MC) | 接口族 | 族内版本范围 | 该族最新版本 | 相对上一族的变化 | 证据 |
|---|---|---|---|---|---|---|
| Advanced Peripherals | forge-1.20.1 | F1 | 0.7.30a – 0.7.48r | 0.7.48r | — | [S] |
| Advanced Peripherals | neoforge-1.20.1 | F1 | 0.7.32b – 0.7.48r | 0.7.48r | 同文件双 loader | [S] |
| Advanced Peripherals | neoforge-1.21.1 | F1 | 0.7.45a – 0.7.62b | 0.7.62b | 0.7.x 内小改 | [S] |
| Advanced Peripherals | neoforge-1.21.1 | F2 | 0.8.x（0.8.2a） | 0.8.2a | 小改/新族（0.7→0.8） | [S] |
| Advanced Peripherals | forge-1.19.2 | F3 | 0.7.19a – 0.7.37r | 0.7.37r | — | [S] |

| 排名 | 模组 | 线 | 版本(族代表) | 下载量 | 前置 | 已有适配器 | 备注 |
|---:|---|---|---|---:|---|---|---|
| 1 | Advanced Peripherals | forge-1.20.1 | 0.7.46r | 93,049 | CC: Tweaked | 否 | 0.7 族热版 |
| 2 | Advanced Peripherals | neoforge-1.20.1 | 0.7.46r | 93,049 | CC: Tweaked | 否 | 同一文件 |
| 3 | Advanced Peripherals | forge-1.20.1 | 0.7.48r | 40,146 | CC: Tweaked | 否 | 0.7 族最新 |
| 4 | Advanced Peripherals | neoforge-1.21.1 | 0.7.62b | 29,595 | CC: Tweaked | 否 | 0.7 族（1.21.1） |
| 5 | Advanced Peripherals | neoforge-1.21.1 | 0.8.2a | 13,138 | CC: Tweaked | 否 | 0.8 新族 |

### A.10 AE2 Things（`ae2things` / CF `ae2-things-forge`）

已有适配器：**否**。

| 模组 | 线(loader-MC) | 接口族 | 族内版本范围 | 该族最新版本 | 相对上一族的变化 | 证据 |
|---|---|---|---|---|---|---|
| AE2 Things | forge-1.20.1 | F1 | 1.2.0 – 1.2.1（[Forge]） | 1.2.1 | — | [S]（CF 文件页） |
| AE2 Things | fabric-1.20.1 | F2 | 1.3.0 – 1.3.2 | 1.3.2 | 1.3 重写，类名/注册不同 | [S] |
| AE2 Things | neoforge-1.21.1 | F3 | 1.4.0-beta – 1.4.5（Reforged） | 1.4.5 | 断裂：1.4 Reforged（NeoForge 化） | [S] |
| AE2 Things | fabric-1.18.2 | F4 | 1.0.2 – 1.1.1 | 1.1.1 | — | [S] |

| 排名 | 模组 | 线 | 版本(族代表) | 下载量 | 前置 | 已有适配器 | 备注 |
|---:|---|---|---|---:|---|---|---|
| 1 | AE2 Things | forge-1.20.1 | 1.2.1 | 10,052,325 | AE2 | 否 | 1.2 [Forge] 族；CF 老 jar |
| 2 | AE2 Things | neoforge-1.21.1 | 1.4.2-beta | 8,921,844 | AE2 | 否 | 1.4 族热版（CF [Forge] 页） |
| 3 | AE2 Things | forge-1.18.2 | 1.0.7 | 2,502,000 | AE2 | 否 | 1.0 族 |
| 4 | AE2 Things | fabric-1.20.1 | 1.3.2 | 12,151 | AE2 | 否 | Fabric 1.3 族最新 |
| 5 | AE2 Things | neoforge-1.21.1 | 1.4.5 | 346 | AE2 | 否 | Reforged 1.4 族最新（新 CF 条目） |

### A.11 Applied Mekanistics（`applied-mekanistics`）

已有适配器：**是**（`modules/appmek`，`[1.6,2)`）。

| 模组 | 线(loader-MC) | 接口族 | 族内版本范围 | 该族最新版本 | 相对上一族的变化 | 证据 |
|---|---|---|---|---|---|---|
| Applied Mekanistics | neoforge-1.21.1 | F1 | 1.6.0 – 1.6.3 | 1.6.3 | — | [S] |
| Applied Mekanistics | forge-1.20.1 | F2 | 1.4.3 | 1.4.3 | 1.4→1.6：跟随 AE2/Mek 大版本，断裂 | [S] |
| Applied Mekanistics | neoforge-1.20.1 | F2 | 1.4.0 – 1.4.2 | 1.4.2 | 与 Forge 1.4 同 API | [S] |
| Applied Mekanistics | forge-1.19.2 | F3 | 1.3.1 – 1.3.5 | 1.3.5 | — | [S] |

| 排名 | 模组 | 线 | 版本(族代表) | 下载量 | 前置 | 已有适配器 | 备注 |
|---:|---|---|---|---:|---|---|---|
| 1 | Applied Mekanistics | forge-1.20.1 | 1.4.3 | 270,563 | AE2, Mekanism | 否 | 1.4 族最新（1.20.1） |
| 2 | Applied Mekanistics | neoforge-1.20.1 | 1.4.2 | 227,245 | AE2, Mekanism | 否 | 1.4 族热版 |
| 3 | Applied Mekanistics | neoforge-1.21.1 | 1.6.3 | 217,014 | AE2, Mekanism | 是 | 1.6 族最新 |
| 4 | Applied Mekanistics | neoforge-1.21.1 | 1.6.2 | 120,602 | AE2, Mekanism | 是 | 1.6 族 |
| 5 | Applied Mekanistics | forge-1.19.2 | 1.3.5 | 20,371 | AE2, Mekanism | 否 | 1.3 族 |

### A.12 Botania（`botania`）

已有适配器：**否**。

| 模组 | 线(loader-MC) | 接口族 | 族内版本范围 | 该族最新版本 | 相对上一族的变化 | 证据 |
|---|---|---|---|---|---|---|
| Botania | fabric-1.20.1 | F1 | 1.20.1-441 – 456 | 456 | — | [S] |
| Botania | forge-1.20.1 | F1 | 1.20.1-441 – 456 | 456 | 同版本双 loader，`FlowerBagContainer` 同名 | [S] |
| Botania | forge-1.12.2 | F2 | 1.10-364.4 | 364.4 | 断裂（1.12 与 1.20 代码线不同） | [S] |
| Botania | fabric-1.19.2 | F3 | 436 – 440.2 | 440.2 | — | [S] |
| Botania | forge-1.19.2 | F3 | 436 – 440.2 | 440.2 | 同版本双 loader | [S] |

| 排名 | 模组 | 线 | 版本(族代表) | 下载量 | 前置 | 已有适配器 | 备注 |
|---:|---|---|---|---:|---|---|---|
| 1 | Botania | fabric-1.20.1 | 450 | 425,110 | Patchouli, Trinkets, Fabric API | 否 | 449–456 族热版 |
| 2 | Botania | forge-1.20.1 | 450 | 411,660 | Curios, Patchouli | 否 | 同族（Forge） |
| 3 | Botania | fabric-1.20.1 | 451 | 360,628 | 同上 | 否 | 同族 |
| 4 | Botania | fabric-1.20.1 | 446 | 236,293 | 同上 | 否 | 同族 |
| 5 | Botania | forge-1.12.2 | 364.4 | 226,136 | 无 | 否 | 1.12 老线 |

### A.13 Blood Magic（`blood-magic`）

已有适配器：**否**。

| 模组 | 线(loader-MC) | 接口族 | 族内版本范围 | 该族最新版本 | 相对上一族的变化 | 证据 |
|---|---|---|---|---|---|---|
| Blood Magic | forge-1.20.1 | F1 | 3.3.0-42 – 3.3.8-50 | 3.3.8-50 | — | [S] |
| Blood Magic | forge-1.12.2 | F2 | 2.2.0-82 – 2.4.3-105 | 2.4.3-105 | 断裂（2.x 与 3.x） | [S] |
| Blood Magic | forge-1.7.10 | F3 | 1.2.0Beta23 – 1.3.3-17 | 1.3.3-17 | 断裂（1.x legacy） | [S] |
| Blood Magic | forge-1.18.2 | F4 | 3.2.0-35 – 3.2.6-41 | 3.2.6-41 | — | [S] |

| 排名 | 模组 | 线 | 版本(族代表) | 下载量 | 前置 | 已有适配器 | 备注 |
|---:|---|---|---|---:|---|---|---|
| 1 | Blood Magic | forge-1.20.1 | 3.3.3-45 | 446,931 | Patchouli | 否 | 3.3 族热版 |
| 2 | Blood Magic | forge-1.20.1 | 3.3.7-49 | 148,995 | Patchouli | 否 | 3.3 族 |
| 3 | Blood Magic | forge-1.20.1 | 3.3.2-44 | 146,452 | Patchouli | 否 | 3.3 族 |
| 4 | Blood Magic | forge-1.12.2 | 2.4.3-105 | 86,130 | 无 | 否 | 2.x 族最新 |
| 5 | Blood Magic | forge-1.7.10 | 1.3.3-17 | 45,212 | 无 | 否 | 1.x legacy |

### B/C.1 Create（`create`）

已有适配器：**是**（`modules/create`，`[6.0,6.1)`；仅 1.21.1 NeoForge）。

| 模组 | 线(loader-MC) | 接口族 | 族内版本范围 | 该族最新版本 | 相对上一族的变化 | 证据 |
|---|---|---|---|---|---|---|
| Create | forge-1.20.1 | F1 | 0.5.1.c – 0.5.1.j | 0.5.1.j | — | [S] |
| Create | forge-1.20.1 | F2 | 6.0.0 – 6.0.8 | 6.0.8 | **断裂**：类集 +788/−547，6.x 重构 contraption/注册 API | [V] `vendor/mods-map/create/{0.5.1.c,6.0.8}` |
| Create | neoforge-1.20.1 | F2 | 0.5.1.f – 6.0.8 | 6.0.8 | 同文件双 loader；6.x 同 Forge | [V] |
| Create | neoforge-1.21.1 | F2 | 6.0.0 – 6.0.10 | 6.0.10 | **小改**：`MenuBase` 新增 `protected createPlayerSlot(...)`；`ValueSettingsBehaviour`(17)/`GhostItemMenu`(12) 无变化 | [V] `vendor/mods-map/create/{6.0.0,6.0.10}` |
| Create | forge-1.19.2 | F3 | 0.5.0.e – 0.5.1.i | 0.5.1.i | — | [S] |
| Create | forge-1.18.2 | F4 | 0.5.0 – 0.5.1.i | 0.5.1.i | — | [S] |

| 排名 | 模组 | 线 | 版本(族代表) | 下载量 | 前置 | 已有适配器 | 备注 |
|---:|---|---|---|---:|---|---|---|
| 1 | Create | forge-1.20.1 | 6.0.8 | 7,467,316 | 无 | 否（需扩 1.20.1） | 6.x 族最新（同 jar 也标 Neo） |
| 2 | Create | neoforge-1.21.1 | 6.0.10 | 6,299,781 | 无 | 是 | 6.x 族；已 javap 确认小改 |
| 3 | Create | forge-1.20.1 | 0.5.1.j | 3,489,527 | 无 | 否 | 0.5 族最新（需独立适配器） |
| 4 | Create | forge-1.20.1 | 6.0.6 | 1,816,458 | 无 | 否 | 6.x 族 |
| 5 | Create | neoforge-1.21.1 | 6.0.9 | 1,192,136 | 无 | 是 | 6.x 族 |

### B/C.2 Create（Fabric 移植，`create-fabric`）

已有适配器：**是**（`modules/create` 的 Fabric 线待建/共用模块，类包名不同）。

| 模组 | 线(loader-MC) | 接口族 | 族内版本范围 | 该族最新版本 | 相对上一族的变化 | 证据 |
|---|---|---|---|---|---|---|
| Create Fabric | fabric-1.20.1 | F1 | 0.5.1-d – 0.5.1-j | 0.5.1-j | — | [S] |
| Create Fabric | fabric-1.20.1 | F2 | 6.0.7.0 – 6.0.8.1 | 6.0.8.1 | 断裂：0.5→6.x（与 Forge 6.0 同步重构） | [S] |
| Create Fabric | fabric-1.19.2 | F1 | 0.5.0.f – 0.5.1-i | 0.5.1-i | — | [S] |
| Create Fabric | fabric-1.18.2 | F3 | 0.4.1 – 0.5.1-i | 0.5.1-i | — | [S] |

| 排名 | 模组 | 线 | 版本(族代表) | 下载量 | 前置 | 已有适配器 | 备注 |
|---:|---|---|---|---:|---|---|---|
| 1 | Create Fabric | fabric-1.20.1 | 0.5.1-f | 2,939,809 | Fabric API | 否（仅 Neo 1.21.1） | 0.5 族热版 |
| 2 | Create Fabric | fabric-1.20.1 | 0.5.1-j | 2,828,237 | Fabric API | 否 | 0.5 族最新 |
| 3 | Create Fabric | fabric-1.20.1 | 6.0.8.1 | 2,551,033 | Fabric API | 否 | 6.x 族最新 |
| 4 | Create Fabric | fabric-1.19.2 | 0.5.1-c | 571,376 | Fabric API | 否 | 0.5 族（1.19.2） |
| 5 | Create Fabric | fabric-1.18.2 | 0.5.1-b | 46,311 | Fabric API | 否 | 0.5 族（1.18.2） |

### C.3 Create: Crafts & Additions（`createaddition`）

已有适配器：**是**（`modules/createaddition`，`[1.5,1.6)`）。

| 模组 | 线(loader-MC) | 接口族 | 族内版本范围 | 该族最新版本 | 相对上一族的变化 | 证据 |
|---|---|---|---|---|---|---|
| Create CA | forge-1.20.1 | F1 | 1.0.0 – 1.2.5 | 1.2.5 | —（对应 Create 0.5） | [S] |
| Create CA | forge-1.20.1 | F2 | 1.3.0 – 1.3.3 | 1.3.3 | 小改/断裂：1.3 起适配 Create 6.x | [S] |
| Create CA | fabric-1.20.1 | F1 | 0.9.0 – 1.2.6 | 1.2.6 | 与 Forge 1.0–1.2 同语义，loader 入口不同 | [S] |
| Create CA | fabric-1.20.1 | F2 | 1.3.4 | 1.3.4 | 1.3 起适配 Create 6.x | [S] |
| Create CA | neoforge-1.21.1 | F3 | 1.4.0 – 1.4.1 | 1.4.1 | —（1.21.1 首族） | [S] |
| Create CA | neoforge-1.21.1 | F4 | 1.5.0 – 1.7.2 | 1.7.2 | **小改**：+68/−21 类；新增 `ElectricPump*`，移除 `ISpeedControllerAdapter` | [V] `vendor/mods-map/createaddition/{1.4.0,1.7.2}` |
| Create CA | forge-1.19.2 | F5 | 20230411a – 1.2.2 | 1.2.2 | — | [S] |

| 排名 | 模组 | 线 | 版本(族代表) | 下载量 | 前置 | 已有适配器 | 备注 |
|---:|---|---|---|---:|---|---|---|
| 1 | Create CA | forge-1.20.1 | 1.3.3 | 1,971,388 | Create | 否 | 1.x 族最新（Forge） |
| 2 | Create CA | fabric-1.20.1 | 1.2.4 | 1,266,689 | Create Fabric | 否 | 1.x 族热版（Fabric） |
| 3 | Create CA | fabric-1.20.1 | 1.3.4 | 792,336 | Create Fabric | 否 | 1.x 族最新（Fabric） |
| 4 | Create CA | neoforge-1.21.1 | 1.6.0 | 765,010 | Create | 是 | 1.5–1.7 族热版 |
| 5 | Create CA | neoforge-1.21.1 | 1.5.10 | 724,401 | Create | 是 | 1.5–1.7 族 |

### C.4 Create: Enchantment Industry（`create-enchantment-industry`）

已有适配器：**是**（`modules/create_enchantment_industry`，`[2.2,2.3)`）。

| 模组 | 线(loader-MC) | 接口族 | 族内版本范围 | 该族最新版本 | 相对上一族的变化 | 证据 |
|---|---|---|---|---|---|---|
| Create EI | neoforge-1.21.1 | F1 | 2.0.0 – 2.0.13 | 2.0.13 | — | [S] |
| Create EI | neoforge-1.21.1 | F2 | 2.1.0 – 2.2.5b | 2.2.5b | 小改（2.1/2.2） | [S] |
| Create EI | neoforge-1.21.1 | F3 | 2.3.0 – 2.3.1 | 2.3.1 | 小改（适配 Create 6.0.10） | [S] |
| Create EI | neoforge-1.21.1 | F4 | 2.4.0 – 2.5.4b | 2.5.4b | **断裂**：2.0.0→2.5.4b 类集 +332/−4；新增 `api.registry.CEIRegistries`、datamap，移除 `CEIStreamCodecs`/`GrindingRecipe$Builder` | [V] `vendor/mods-map/createei/{2.0.0,2.5.4b}` |
| Create EI | forge-1.20.1 | F5 | 1.2.5 – 1.2.9.d | 1.2.9.d | —（对应 Create 0.5） | [S] |
| Create EI | forge-1.20.1 | F6 | 1.3.0 – 1.3.3 | 1.3.3 | 小改/断裂：1.3 起适配 Create 6.0.6 | [S] |
| Create EI | forge-1.20.1 | F7 | 1.4.0 – 1.4.1 | 1.4.1 | 小改：1.4 起适配 Create 6.0.8 | [S] |
| Create EI | forge-1.20.1 | F8 | 2.5.0-pre.1 – 2.5.4b | 2.5.4b | 断裂：2.5 回移新 API 到 1.20.1 | [S] |
| Create EI | neoforge-1.20.1 | F5–F8 | 1.2.6.d – 2.5.0-pre.1 | 2.5.0-pre.1 | 同 Forge 1.20.1 线，略滞后 | [S] |
| Create EI | fabric-1.20.1 | F9 | 2.5.0-pre.1 – 2.5.4 | 2.5.4 | Fabric 入口独立 | [S] |

| 排名 | 模组 | 线 | 版本(族代表) | 下载量 | 前置 | 已有适配器 | 备注 |
|---:|---|---|---|---:|---|---|---|
| 1 | Create EI | forge-1.20.1 | 1.3.3 | 916,632 | Create, Dragons Plus | 否 | 1.3 族（1.20.1） |
| 2 | Create EI | neoforge-1.21.1 | 2.4.2 | 873,749 | Create, Dragons Plus | 是 | 2.4 族热版 |
| 3 | Create EI | forge-1.20.1 | 1.2.9.d | 826,517 | 同上 | 否 | 1.2 族最新 |
| 4 | Create EI | neoforge-1.21.1 | 2.3.1 | 611,311 | 同上 | 是 | 2.3 族最新 |
| 5 | Create EI | neoforge-1.21.1 | 2.2.5b | 260,534 | 同上 | 是 | 2.1/2.2 族最新 |

### C.5 Create: New Age（`create-new-age`）

已有适配器：**否**。

| 模组 | 线(loader-MC) | 接口族 | 族内版本范围 | 该族最新版本 | 相对上一族的变化 | 证据 |
|---|---|---|---|---|---|---|
| Create New Age | fabric-1.20.1 | F1 | 1.0 – 1.1.7f | 1.1.7f | — | [S] |
| Create New Age | fabric-1.20.1 | F2 | 1.2.0 | 1.2.0 | 小改（新增反应堆/辐射，changelog 1.2.0） | [S] |
| Create New Age | forge-1.20.1 | F1/F2 | 1.0 – 1.2.0 | 1.2.0 | 同版本双 loader，API 同源 | [S] |
| Create New Age | neoforge-1.21.1 | F3 | 1.1.5 – 1.2.0 | 1.2.0 | 1.1→1.2 小改 | [S] |
| Create New Age | neoforge-1.20.1 | F4 | 1.1.pre5 – 1.1.4 | 1.1.4 | 1.20.1 Neo 独立线 | [S] |

| 排名 | 模组 | 线 | 版本(族代表) | 下载量 | 前置 | 已有适配器 | 备注 |
|---:|---|---|---|---:|---|---|---|
| 1 | Create New Age | fabric-1.20.1 | 1.1.2 | 2,110,438 | Create Fabric | 否 | 1.1 族热版 |
| 2 | Create New Age | forge-1.20.1 | 1.1.2 | 874,791 | Create | 否 | 1.1 族 |
| 3 | Create New Age | fabric-1.20.1 | 1.1.7f | 620,738 | Create Fabric | 否 | 1.1 族最新 |
| 4 | Create New Age | neoforge-1.21.1 | 1.2.0 | 543,785 | Create | 否 | 1.2 族最新 |
| 5 | Create New Age | neoforge-1.21.1 | 1.1.7c | 375,188 | Create | 否 | 1.1 族（1.21.1） |

### C.6 Create: Applied Kinetics（`create-applied-kinetics`）

已有适配器：**否**。

| 模组 | 线(loader-MC) | 接口族 | 族内版本范围 | 该族最新版本 | 相对上一族的变化 | 证据 |
|---|---|---|---|---|---|---|
| Create AK | forge-1.20.1 | F1 | 1.3.2 – 1.5.1 | 1.5.1 | — | [S] |
| Create AK | neoforge-1.20.1 | F1 | 1.3.2 – 1.5.1 | 1.5.1 | 同文件双 loader | [S] |
| Create AK | neoforge-1.21.1 | F2 | 1.5.1 – 1.5.6 | 1.5.6 | 小改（1.5.x 内修复） | [S] |
| Create AK | forge-1.18.2 | F3 | 1.0 – 1.3.2 | 1.3.2 | — | [S] |

| 排名 | 模组 | 线 | 版本(族代表) | 下载量 | 前置 | 已有适配器 | 备注 |
|---:|---|---|---|---:|---|---|---|
| 1 | Create AK | forge-1.20.1 | 1.5.1 | 175,458 | Create, AE2 | 否 | 1.5 族最新（1.20.1） |
| 2 | Create AK | neoforge-1.20.1 | 1.5.1 | 175,458 | Create, AE2 | 否 | 同一文件 |
| 3 | Create AK | neoforge-1.21.1 | 1.5.4 | 73,066 | Create, AE2 | 否 | 1.5 族热版（1.21.1） |
| 4 | Create AK | forge-1.20.1 | 1.4.0 | 70,870 | Create, AE2 | 否 | 1.4 族 |
| 5 | Create AK | neoforge-1.21.1 | 1.5.6 | 5,721 | Create, AE2 | 否 | 1.5 族最新 |

### C.7 Croptopia（CF `croptopia`）

已有适配器：**是**（`modules/croptopia`，`NO_GUI`）。

| 模组 | 线(loader-MC) | 接口族 | 族内版本范围 | 该族最新版本 | 相对上一族的变化 | 证据 |
|---|---|---|---|---|---|---|
| Croptopia | forge-1.20.1 | F1 | 2.3.2 – 4.0.1/4.1.0 | 4.1.0 | 无 GUI 接口；仅作物/食物注册 | [F] |
| Croptopia | fabric-1.20.1 | F1 | 2.3.1 – 4.0.1 | 4.0.1 | 同上 | [F] |
| Croptopia | forge-1.19.2 | F2 | 2.0.8 – 2.2.2 | 2.2.2 | 无 GUI | [F] |
| Croptopia | neoforge-1.21.1 | F3 | 4.0.1 – 4.2.4 | 4.2.4 | 无 GUI；1.21.1 线独立 | [F] |
| Croptopia | fabric-1.21.1 | F3 | 4.0.1 – 4.2.4 | 4.2.4 | 无 GUI | [F] |

| 排名 | 模组 | 线 | 版本(族代表) | 下载量 | 前置 | 已有适配器 | 备注 |
|---:|---|---|---|---:|---|---|---|
| 1 | Croptopia | forge-1.20.1 | 3.0.4 | 12,745,880 | 无 | 是 | 3.0 族热版 |
| 2 | Croptopia | fabric-1.20.1 | 3.0.4 | 5,763,367 | 无 | 是 | 3.0 族（Fabric） |
| 3 | Croptopia | forge-1.19.2 | 2.2.2 | 4,993,484 | 无 | 否 | 2.x 族（1.19.2） |
| 4 | Croptopia | fabric-1.20.1 | 2.3.2 | 4,985,584 | 无 | 是 | 2.3 族 |
| 5 | Croptopia | forge-1.20.1 | 2.3.2 | 2,262,002 | 无 | 是 | 2.3 族 |

### D.1 Draconic Evolution（`draconic-evolution`）

已有适配器：**是**（`modules/draconicevolution`，`[3.1,4)`）。

| 模组 | 线(loader-MC) | 接口族 | 族内版本范围 | 该族最新版本 | 相对上一族的变化 | 证据 |
|---|---|---|---|---|---|---|
| Draconic Evolution | forge-1.20.1 | F1 | 3.1.1.565 – 3.1.2.621 | 3.1.2.621 | — | [S] |
| Draconic Evolution | neoforge-1.20.1 | F1 | 3.1.1.565 – 3.1.2.621 | 3.1.2.621 | 同文件双 loader | [S] |
| Draconic Evolution | neoforge-1.21.1 | F2 | 3.1.3.618 – 3.1.4.633 | 3.1.4.633 | 小改（3.1.2→3.1.4，changelog 为修复） | [S] |
| Draconic Evolution | forge-1.12.2 | F3 | 2.3.4.265 – 2.3.28.354 | 2.3.28.354 | 断裂（2.x legacy） | [S] |
| Draconic Evolution | forge-1.7.10 | F4 | 1.0.2h | 1.0.2h | 断裂（1.x legacy） | [S] |

| 排名 | 模组 | 线 | 版本(族代表) | 下载量 | 前置 | 已有适配器 | 备注 |
|---:|---|---|---|---:|---|---|---|
| 1 | Draconic Evolution | forge-1.20.1 | 3.1.2.621 | 368,412 | Brandons Core, CodeChicken Lib | 是（仅 1.21.1） | 3.1.2 族最新 |
| 2 | Draconic Evolution | neoforge-1.20.1 | 3.1.2.621 | 368,412 | 同上 | 是 | 同一文件 |
| 3 | Draconic Evolution | forge-1.20.1 | 3.1.2.604 | 115,746 | 同上 | 是 | 3.1.2 族 |
| 4 | Draconic Evolution | neoforge-1.21.1 | 3.1.4.632 | 85,606 | 同上 | 是 | 3.1.4 族热版 |
| 5 | Draconic Evolution | forge-1.12.2 | 2.3.28.354 | 85,289 | 同上 | 否 | 2.3 legacy |

### E.1 Extreme Reactors（`extreme-reactors`，模块 `bigreactors`）

已有适配器：**是**（`modules/bigreactors`）。

| 模组 | 线(loader-MC) | 接口族 | 族内版本范围 | 该族最新版本 | 相对上一族的变化 | 证据 |
|---|---|---|---|---|---|---|
| Extreme Reactors | forge-1.20.1 | F1 | 2.0.66 – 2.0.84 | 2.0.84 | — | [S] |
| Extreme Reactors | forge-1.19.2 | F1 | 2.0.55 – 2.0.71 | 2.0.71 | 同一 2.0 系列 | [S] |
| Extreme Reactors | neoforge-1.21.1 | F2 | 2.4.4 – 2.4.28 | 2.4.28 | 断裂：2.0→2.4（NeoForge/1.21 重构） | [S] |
| Extreme Reactors | forge-1.12.2 | F3 | 0.4.5.68 | 0.4.5.68 | 断裂（0.x legacy） | [S] |
| Extreme Reactors | forge-1.16.5 | F4 | 2.0.55 – 2.0.71 | 2.0.71 | — | [S] |

| 排名 | 模组 | 线 | 版本(族代表) | 下载量 | 前置 | 已有适配器 | 备注 |
|---:|---|---|---|---:|---|---|---|
| 1 | Extreme Reactors | forge-1.19.2 | 2.0.71 | 101,442 | ZeroCore | 否 | 2.0 族（1.19.2） |
| 2 | Extreme Reactors | forge-1.12.2 | 0.4.5.68 | 93,974 | ZeroCore | 否 | 0.x legacy |
| 3 | Extreme Reactors | forge-1.20.1 | 2.0.84 | 48,254 | ZeroCore | 否 | 2.0 族最新 |
| 4 | Extreme Reactors | neoforge-1.21.1 | 2.4.9 | 41,013 | ZeroCore | 是 | 2.4 族热版 |
| 5 | Extreme Reactors | forge-1.20.1 | 2.0.75 | 31,411 | ZeroCore | 否 | 2.0 族 |

### E.2 Ender IO（`enderio`）

已有适配器：**是**（`modules/enderio`，`[8.0,8.1)`）。

| 模组 | 线(loader-MC) | 接口族 | 族内版本范围 | 该族最新版本 | 相对上一族的变化 | 证据 |
|---|---|---|---|---|---|---|
| Ender IO | forge-1.20.1 | F1 | 6.0.1-alpha – 6.0.25-alpha | 6.0.25-alpha | — | [S] |
| Ender IO | forge-1.20.1 | F2 | 6.1.1 – 6.1.11 | 6.1.11 | 小改（6.0→6.1） | [S] |
| Ender IO | forge-1.20.1 | F3 | 6.2.0 – 6.2.18 | 6.2.18 | 小改（6.1→6.2） | [S] |
| Ender IO | neoforge-1.21.1 | F4 | 7.0.0 – 7.1.8 | 7.1.8 | 断裂（6.x→7.x，NeoForge/1.21 重构） | [S] |
| Ender IO | neoforge-1.21.1 | F5 | 8.0.0 – 8.2.14 | 8.2.14 | 断裂（7→8，机器/导管 API 重做） | [S] |
| Ender IO | forge-1.12.2 | F6 | 5.3.72 | 5.3.72 | 断裂（5.x legacy） | [S] |

| 排名 | 模组 | 线 | 版本(族代表) | 下载量 | 前置 | 已有适配器 | 备注 |
|---:|---|---|---|---:|---|---|---|
| 1 | Ender IO | forge-1.20.1 | 6.2.18 | 179,553 | 无 | 否 | 6.2 族最新 |
| 2 | Ender IO | forge-1.20.1 | 6.2.16 | 93,956 | 无 | 否 | 6.2 族 |
| 3 | Ender IO | forge-1.20.1 | 6.2.2 | 77,698 | 无 | 否 | 6.2 族 |
| 4 | Ender IO | neoforge-1.21.1 | 7.1.8 | 75,130 | 无 | 是 | 7.1 族最新 |
| 5 | Ender IO | forge-1.12.2 | 5.3.72 | 68,174 | 无 | 否 | 5.x legacy |

### E.3 ExtendedAE（`extendedae-plus`）

已有适配器：**是**（`modules/extendedae`，`[2.2,3)`）。

| 模组 | 线(loader-MC) | 接口族 | 族内版本范围 | 该族最新版本 | 相对上一族的变化 | 证据 |
|---|---|---|---|---|---|---|
| ExtendedAE | forge-1.20.1 | F1 | 1.0.0 – 1.4.6 | 1.4.6 | — | [S] |
| ExtendedAE | forge-1.20.1 | F2 | 1.5.0 – 1.5.5 | 1.5.5 | 小改（1.4→1.5） | [S] |
| ExtendedAE | forge-1.20.1 | F3 | 1.6.0 – 1.6.4 | 1.6.4 | 小改（1.5→1.6，新增 EMI/Jade 兼容） | [S] |
| ExtendedAE | neoforge-1.21.1 | F4 | 1.4.0 – 1.5.4.1 | 1.5.4.1 | 相对 1.3：1.4 起支持 1.21.1 | [S] |
| ExtendedAE | neoforge-1.21.1 | F5 | 1.6.0 – 1.6.4.2 | 1.6.4.2 | 小改（新增 EMI/Jade） | [S] |

| 排名 | 模组 | 线 | 版本(族代表) | 下载量 | 前置 | 已有适配器 | 备注 |
|---:|---|---|---|---:|---|---|---|
| 1 | ExtendedAE | forge-1.20.1 | 1.5.1 | 41,239 | AE2, Glodium | 否 | 1.5 族热版 |
| 2 | ExtendedAE | forge-1.20.1 | 1.5.4 | 25,292 | AE2, Glodium | 否 | 1.5 族 |
| 3 | ExtendedAE | forge-1.20.1 | 1.5.4.1 | 24,668 | AE2, Glodium | 否 | 1.5 族最新 |
| 4 | ExtendedAE | neoforge-1.21.1 | 1.6.2 | 7,936 | AE2 | 是 | 1.6 族热版 |
| 5 | ExtendedAE | neoforge-1.21.1 | 1.6.4.2 | 2,514 | AE2 | 是 | 1.6 族最新 |

### E.4 Entangled（`entangled`）

已有适配器：**是**（`modules/entangled`，`[1.3,1.4)`）。

| 模组 | 线(loader-MC) | 接口族 | 族内版本范围 | 该族最新版本 | 相对上一族的变化 | 证据 |
|---|---|---|---|---|---|---|
| Entangled | neoforge-1.21.1 | F1 | 1.3.18 – 1.3.21 | 1.3.21 | — | [S] |
| Entangled | forge-1.20.1 | F1 | 1.3.14 – 1.3.21a | 1.3.21a | 无槽位；`EntangledBlockEntity` 绑定/能力转发 | [S] |
| Entangled | fabric-1.20.1 | F1 | 1.3.14 – 1.3.21 | 1.3.21 | 同上，loader 入口不同 | [S] |
| Entangled | fabric-1.21.1 | F1 | 1.3.18 – 1.3.21 | 1.3.21 | 同上 | [S] |

> 1.3.20a 起“自动支持模组能力”（changelog），对依赖能力探测的适配器是**小改**，但不影响无槽位模型。

| 排名 | 模组 | 线 | 版本(族代表) | 下载量 | 前置 | 已有适配器 | 备注 |
|---:|---|---|---|---:|---|---|---|
| 1 | Entangled | neoforge-1.21.1 | 1.3.20a | 90,618 | SuperMartijn642 Core/Config Lib | 是 | 1.3 族热版 |
| 2 | Entangled | forge-1.20.1 | 1.3.20 | 80,529 | 同上 | 否 | 1.3 族（1.20.1） |
| 3 | Entangled | neoforge-1.21.1 | 1.3.21 | 27,723 | 同上 | 是 | 1.3 族最新 |
| 4 | Entangled | forge-1.20.1 | 1.3.21 | 9,718 | 同上 | 否 | 1.3 族 |
| 5 | Entangled | neoforge-1.21.1 | 1.3.20 | 3,178 | SuperMartijn642 Core/Config Lib | 是 | 1.3 族（1.20a 之后的 1.3.20） |

### F.1 Farmer's Delight（`farmers-delight` / `farmers-delight-refabricated`）

已有适配器：**是**（`modules/farmersdelight`，`[1.2,1.3)`，1.21.1 NeoForge）。

| 模组 | 线(loader-MC) | 接口族 | 族内版本范围 | 该族最新版本 | 相对上一族的变化 | 证据 |
|---|---|---|---|---|---|---|
| Farmer's Delight | forge-1.20.1 | F1 | 1.2.2 – 1.2.9 | 1.2.9 | — | [S] |
| Farmer's Delight | forge-1.20.1 | F2 | 1.3.0 – 1.3.4 | 1.3.4 | 小改（CookingPotMenu 新增 3 个常量，见下） | [V] |
| Farmer's Delight | neoforge-1.20.1 | F1/F2 | 1.2.5 – 1.3.4 | 1.3.4 | 同 Forge | [V] |
| Farmer's Delight | neoforge-1.21.1 | F1/F2 | 1.2.4a – 1.3.4 | 1.3.4 | **小改**：`CookingPotMenu` 19→22 成员，新增 `INDEX_MEAL/INDEX_CONTAINER/INDEX_OUTPUT` | [V] `vendor/mods-map/farmersdelight/{1.2.4a,1.3.4}` |
| Farmer's Delight | fabric-1.20.1（Refab） | F3 | 2.0.8 – 2.5.8 | 2.5.8 | 上游 1.3.4 同步；类包为 Refabricated | [S] |
| Farmer's Delight | fabric-1.21.1（Refab） | F4 | 2.1.3 – 3.3.6 | 3.3.6 | 2.x→3.x：断裂（1.21.1 分支重编号） | [S] |

| 排名 | 模组 | 线 | 版本(族代表) | 下载量 | 前置 | 已有适配器 | 备注 |
|---:|---|---|---|---:|---|---|---|
| 1 | Farmer's Delight | fabric-1.20.1 | 2.4.1 | 4,015,392 | Fabric API | 否（仅 Neo 1.21.1） | Refab 2.x 族热版 |
| 2 | Farmer's Delight | forge-1.20.1 | 1.2.8 | 3,701,734 | 无 | 否 | 1.2 族热版 |
| 3 | Farmer's Delight | forge-1.20.1 | 1.2.9 | 3,212,795 | 无 | 否 | 1.2 族最新 |
| 4 | Farmer's Delight | forge-1.20.1 | 1.3.2 | 2,430,924 | 无 | 否 | 1.3 族 |
| 5 | Farmer's Delight | neoforge-1.21.1 | 1.3.2 | 2,116,714 | 无 | 是 | 1.3 族热版（1.21.1） |

### F.2 Functional Storage（`functional-storage`）

已有适配器：**是**（`modules/functionalstorage`，`[1.5,1.6)`）。

| 模组 | 线(loader-MC) | 接口族 | 族内版本范围 | 该族最新版本 | 相对上一族的变化 | 证据 |
|---|---|---|---|---|---|---|
| Functional Storage | forge-1.20.1 | F1 | 1.2.0c – 1.2.14 | 1.2.14 | — | [S] |
| Functional Storage | neoforge-1.21.1 | F2 | 1.3.1 – 1.4.3 | 1.4.3 | 小改（1.3→1.4） | [S] |
| Functional Storage | neoforge-1.21.1 | F3 | 1.5.0 – 1.5.7 | 1.5.7 | **小改**：+25 类（流体/红石/组件 behavior），无 `AbstractContainerMenu` 子类 | [V] `vendor/mods-map/functionalstorage/{1.3.1,1.5.7}` |
| Functional Storage | forge-1.19.2 | F4 | 1.1.4 – 1.1.12 | 1.1.12 | — | [S] |

> 该模组 1.21.1 jar 中没有 `*Menu`/`*Container` 类；抽屉 GUI 由 `client.gui.DrawerInfoGuiAddon` + BlockEntity 驱动。适配时不能按普通容器菜单实现。

| 排名 | 模组 | 线 | 版本(族代表) | 下载量 | 前置 | 已有适配器 | 备注 |
|---:|---|---|---|---:|---|---|---|
| 1 | Functional Storage | forge-1.20.1 | 1.2.13 | 303,324 | Titanium | 否 | 1.2 族热版 |
| 2 | Functional Storage | forge-1.20.1 | 1.2.12 | 158,542 | Titanium | 否 | 1.2 族 |
| 3 | Functional Storage | forge-1.20.1 | 1.2.10 | 144,742 | Titanium | 否 | 1.2 族 |
| 4 | Functional Storage | neoforge-1.21.1 | 1.5.7 | 128,859 | Titanium | 是 | 1.5 族最新 |
| 5 | Functional Storage | neoforge-1.21.1 | 1.5.5 | 111,793 | Titanium | 是 | 1.5 族 |

## 3. 全量线统计（A–F，按下载量排序）

> 每行是该模组**全部** `loader-MC` 线的下载量总和。未列入表 1 的线（尾部）也在这里；它们不是“不做”，只是热度不达本轮前 5。

| 模组 | 全部线（合计下载量） |
|---|---|
| AE2 | forge-1.20.1=2,811,325; fabric-1.20.1=2,130,853; neoforge-1.21.1=1,056,731; neoforge-1.20.1=785,484; fabric-1.19.2=248,737; forge-1.19.2=93,693; fabric-1.18.2=70,806; forge-1.18.2=63,055; neoforge-26.1.2=18,170; neoforge-1.20.4=17,320; fabric-1.19.3=16,347; neoforge-1.21=11,910; fabric-1.18.1=7,142; neoforge-26.3=6,231; fabric-1.18=5,905; fabric-1.19=2,509; neoforge-26.1-snapshot-1=2,188; neoforge-1.20.6=2,050; forge-1.19.3=1,946; forge-1.18.1=1,866; neoforge-26.2=1,776; neoforge-1.20.2=1,503; forge-1.19=1,395; fabric-1.19.1=608; neoforge-1.20.5=570; forge-1.19.1=541（26 线） |
| Apotheosis | forge-1.20.1=274,739; neoforge-1.21.1=161,922; neoforge-26.1.2=7,981（3 线） |
| Ars Nouveau | forge-1.20.1=3,191,136; neoforge-1.20.1=3,013,892; neoforge-1.21.1=872,537; neoforge-1.21=868,355; forge-1.19.2=48,645; forge-1.18.2=39,185; forge-1.19.4=4,416; forge-1.19.3=4,416（8 线） |
| AE2WTLib | fabric-1.20.1=1,647,775; forge-1.20.1=921,899; neoforge-1.20.1=589,605; neoforge-1.21.1=487,647; fabric-1.19.2=88,137; forge-1.19.2=35,527; forge-1.18.2=28,512; fabric-1.18.2=25,385; fabric-1.19.3=12,371; neoforge-1.20.4=9,890; neoforge-1.21=9,076; fabric-1.16.5=5,645; neoforge-26.1.2=4,318; neoforge-26.3=2,493; fabric-1.18.1=1,950; fabric-1.17.1=1,264; fabric-1.18=1,117; fabric-1.19=892; neoforge-1.20.6=706; forge-1.18.1=641; neoforge-26.2=601; forge-1.19.3=260（22 线） |
| Applied Flux | forge-1.20.1=68,983; neoforge-1.20.1=68,983; neoforge-1.21.1=40,927; neoforge-26.1.2=940（4 线，前两条同文件） |
| Actually Additions | neoforge-1.21.1=216,927; forge-1.12.2=32,040; forge-1.7.10=2,430; neoforge-1.20.4=1,900; forge-1.10.2=1,499; forge-1.8.9=416; forge-1.9.4=191; forge-1.9=180; forge-1.11.2=178（9 线） |
| Avaritia | neoforge-1.20/1.20.1/forge-1.20/1.20.1 各=141,085（同文件）; neoforge-1.21/1.21.1 各=110,045（同文件）; fabric-1.21/1.21.1 各=54,787（同文件）; neoforge-1.21.4=45,313; neoforge-1.21.3=2,823; neoforge-1.20.4=2,037（11 条线，去重后 4 个产物族） |
| Ad Astra | fabric-1.20.1=3,507,918; forge-1.20.1=1,874,265; fabric-1.19.2=443,115; forge-1.19.2=88,740; neoforge-1.21.1=74,433; fabric-1.20.4=67,193; fabric-1.18.2=52,470; neoforge-1.20.4=23,445; fabric-1.21.1=19,225; fabric-1.19.4=16,140; forge-1.19.4=8,588; fabric-1.20=7,755; forge-1.20=6,475; fabric-1.19.3=3,411; forge-1.19.3=2,159（15 线） |
| Advanced Peripherals | forge-1.20.1=228,733; neoforge-1.20.1=226,133; neoforge-1.21.1=146,787; forge-1.19.2=11,052; forge-1.18.2=10,149; forge-1.16.5=4,908; neoforge-1.19.2=2,477; forge-1.19.3=692; forge-1.17.1=580; forge-1.18.1=547; forge-1.18=200; neoforge-1.20.4=198; forge-1.16=96（13 线） |
| AE2 Things（MR） | fabric-1.18.2=17,886; fabric-1.20.1=16,695; fabric-1.20=4,544; fabric-1.18.1=1,496; fabric-1.19.3=220; fabric-1.19.4=220（6 线；Forge/Neo 走 CF：Forge-1.20.1=10,053,603；Neo-1.21.1=8,922,117；Forge-1.18.2=8,661,045；Forge-1.19.2=5,037,935） |
| Applied Mekanistics | neoforge-1.21.1=348,842; forge-1.20.1=270,563; neoforge-1.20.1=229,527; forge-1.19.2=27,510; neoforge-1.20.4=9,848; forge-1.18.2=7,225; neoforge-1.21=3,255; forge-1.19=330（8 线） |
| Botania | fabric-1.20.1=2,002,843; forge-1.20.1=1,617,368; forge-1.12.2=226,135; fabric-1.19.2=198,491; forge-1.19.2=102,885; forge-1.18.2=88,898; forge-1.7.10=82,946; forge-1.16.5=42,584; fabric-1.18.2=30,396; forge-1.10.2=7,793; forge-1.6.4=976; forge-1.15.2=871; forge-1.14.4=825; forge-1.11.2=611（14 线） |
| Blood Magic | forge-1.20.1=899,518; forge-1.12.2=90,138; forge-1.7.10=48,434; forge-1.18.2=36,340; forge-1.16.5=29,784; forge-1.16.4=6,462; forge-1.10.2=4,537; forge-1.8.9=4,027; forge-1.7.2=2,964; forge-1.9.4=2,104; forge-1.10=1,770; forge-1.9=1,344; forge-1.16.3=1,198; forge-1.8.8=1,195; forge-1.11/1.11.2=1,038（16 线） |
| Create | forge-1.20.1=17,680,487; neoforge-1.20.1=16,206,532; neoforge-1.21.1=9,258,334; forge-1.19.2=1,167,096; forge-1.18.2=747,467（5 线） |
| Create Fabric | fabric-1.20.1=9,680,097; fabric-1.19.2=1,223,720; fabric-1.18.2=219,567（3 线） |
| Create CA | forge-1.20.1=4,200,994; fabric-1.20.1=3,893,576; neoforge-1.21.1=2,876,829; forge-1.19.2=444,279; fabric-1.19.2=208,811; forge-1.18.2=141,695; fabric-1.18.2=17,164（7 线） |
| Create EI | neoforge-1.21.1=3,326,300; forge-1.20.1=2,525,906; neoforge-1.20.1=1,514,968; forge-1.19.2=543,577; forge-1.18.2=94,783; fabric-1.20.1=31,888; fabric-1.21.11=11,798; fabric-26.1.2=6,267（8 线） |
| Create New Age | fabric-1.20.1=2,824,800; forge-1.20.1=2,009,072; neoforge-1.21.1=963,889; neoforge-1.20.1=509,444; forge-1.19.2=105,568; fabric-1.19.2=26,417（6 线） |
| Create AK | forge-1.20.1=328,417; neoforge-1.20.1=328,417; neoforge-1.21.1=167,255; forge-1.18.2=18,632; forge-1.19.2=10,756; neoforge-1.18.2=1,487（6 线） |
| Croptopia（CF） | forge-1.20.1=16,490,513; fabric-1.20.1=10,951,624; forge-1.19.2=6,376,635; forge-1.18.2=4,490,021; forge-1.16.5=2,254,222; fabric-1.19.2=2,214,781; fabric-1.18.1=1,401,470; fabric-1.18.2=1,290,747; fabric-1.17.1=1,193,362; neoforge-1.21=1,052,900; forge-1.18.1=1,041,778; neoforge-1.21.1=982,768（12 条主 MC 线） |
| Draconic Evolution | neoforge/forge-1.20.1 各=589,669（同文件）; neoforge-1.21.1=196,200; forge-1.12.2=100,634; forge-1.7.10=29,744; forge-1.18.2=20,226; forge-1.16.5=18,515; forge-1.12=2,976; forge-1.12.1=2,794; forge-1.10.2=2,521; neoforge-1.20.4=2,326; forge-1.11.2=644（11 个产物族） |
| Extreme Reactors | forge-1.19.2=113,654; forge-1.12.2=93,974; forge-1.20.1=87,983; neoforge-1.21.1=45,017; forge-1.16.5=16,007; forge-1.18.2=7,935; neoforge-1.21=2,794; forge-1.10.2=1,082; forge-1.20=576; forge-1.17.1=275; forge-1.9.4=243; forge-1.11.2=178（12 线） |
| Ender IO | forge-1.20.1=639,390; neoforge-1.21.1=309,600; forge-1.12.2=68,174; neoforge-26.1.2=8,452; neoforge-1.21=5,532（5 线） |
| ExtendedAE | forge-1.20.1=204,997; neoforge-1.21.1=59,065; neoforge-26.1.2=317（3 线） |
| Entangled | neoforge-1.21/1.21.1 各=123,571（同文件）; forge-1.20/1.20.1/1.20.2/1.20.3/1.20.4 各=105,173/103,407（同 jar 多标签）; fabric-1.20/1.20.1=25,469; fabric-1.20.2/3/4=24,950; forge-1.18/1.18.1/1.18.2=21,576; forge-1.19/1.19.1/1.19.2=13,647; fabric-1.21/1.21.1=7,595; forge-1.16.x=4,513; neoforge-1.16.x=1,473; neoforge-26.x≈1,170; 其余 <1,200（共 100+ 条标签线，实际产物族约 10 个） |
| Farmer's Delight | forge-1.20.1=18,245,080; neoforge-1.20.1=13,185,591; neoforge-1.21.1=6,420,301; forge-1.20=1,914,938; forge-1.19.2=997,447; neoforge-1.20=886,301; forge-1.18.2=818,189; neoforge-1.21=70,852; forge-1.19/1.19.1=43,134（10 线） |
| Farmer's Delight Refab | fabric-1.20.1=11,261,198; fabric-1.21.1=3,747,173; fabric-1.21=843,638; fabric-1.21.11=753,437; fabric-26.1=480,337; fabric-26.1.1/26.1.2=470,816; fabric-26.2=448,062; fabric-26.3=243,204; fabric-1.21.5–1.21.10≈1.07M; 其余为 rc/pre 标签（共 24 线） |
| Functional Storage | forge-1.20.1=726,807; neoforge-1.21/1.21.1=402,834/402,101（同文件）; forge-1.19.2=72,585; neoforge-26.1.2=2,136; forge-1.19.4=355（6 线） |

## 4. 汇总

### 4.1 数量

| 项 | 数值 |
|---|---:|
| 本组模组 | 26（27 行含 Create Fabric） |
| 有上游产物的线（去重 loader-MC，A–F） | 约 190 条（含同 jar 多标签；实际产物族约 120 个） |
| 表 1 列出的主要线 | 约 95 条 |
| 接口族（按“线 × 大版本”计） | 约 100 个 |
| 已有适配器模组 | 19 / 27（模块目录实际存在） |
| 无适配器模组 | 8 / 27：Avaritia、Ad Astra、Advanced Peripherals、AE2 Things、Botania、Blood Magic、Create New Age、Create Applied Kinetics |

> 说明：`Create` 与 `Create Fabric` 共用 `modules/create`，但在“27 行”口径下算 2 行；`modules/create_new_age`、`modules/create_applied_kinetics` 当前不存在，按未适配处理。

### 4.2 出现过的 MC 版本分布（按线数）

`1.20.1`（最多）> `1.21.1` > `1.19.2` > `1.18.2` > `1.12.2` > `1.16.5` > `1.20.4` > `1.7.10` > `1.21` > `1.18.1` > `1.20` > `1.19.3/1.19.4` > `26.x`（26.1/26.1.2/26.2/26.3）> `1.17.1`、`1.16.4`、`1.15.2`、`1.14.x`、`1.10.2`、`1.9.x`、`1.8.x`、`1.6.4`。

### 4.3 高置信度接口结论（可直接落 `ADAPTER-VERSION-MAP`）

| 模组 | 线 | 结论 | 依据 |
|---|---|---|---|
| AE2 | neoforge-1.21.1 | 19.2.4–19.2.20 **无变化**，一个适配器覆盖 | `javap` 8 个引用类，15 个 jar |
| AE2WTLib | neoforge-1.21.1 | 19.3.0–19.5.1 **无变化** | `javap` `WTMenuHost`/`ActionHostResult`/`LongResult` |
| Create | neoforge-1.21.1 | 6.0.0–6.0.10 **小改**（`MenuBase.createPlayerSlot`） | `javap` 3 个菜单/行为类 |
| Create CA | neoforge-1.21.1 | 1.4.0–1.7.2 **小改**（+68/−21；`ElectricPump*`） | `jar tf` + `javap` |
| Create EI | neoforge-1.21.1 | 2.0.0–2.5.4b **断裂**（+332/−4；`CEIRegistries`/datamap） | `jar tf` |
| Apotheosis | neoforge-1.21.1 | 8.5.4–8.9.0 **小改**（`GemCaseMenu.getUpgradeMaterial`） | `javap` |
| Ars Nouveau | neoforge-1.21.1 | 5.8.2–5.13.1 与 5.14.0 **断裂**（`StorageTerminalMenu` 删除） | `jar tf` + `javap` |
| Farmer's Delight | neoforge-1.21.1 | 1.2.4a–1.3.4 **小改**（`CookingPotMenu` +3 常量） | `javap` |
| Functional Storage | neoforge-1.21.1 | 1.3.1–1.5.7 **小改**（+25 类，无 Menu 类） | `jar tf` |

### 4.4 下载失败 / 数据缺口

| 项 | 状态 | 处理 |
|---|---|---|
| `farmers-delight-refabricated` 1.20.1-2.5.8 jar | HTTP 400（CDN URL 的 `+` 编码） | 只影响 1 个 jar；该版本 api 结论仍用 1.20.1-2.0.8 对比 + changelog，标 `[S]` |
| `ae2things` Forge/NeoForge | Modrinth 只有 Fabric；Forge/Neo 用 CF `ae2-things-forge` / `ae2-things-reforged` | 已取 cfwidget 数据；Reforged 新条目下载量极低（346），不代表真实使用量，热度按老 `[Forge]` jar 计 |
| `croptopia` | 无 Modrinth 条目 | 全部用 cfwidget；按 `versions[]` 里的 loader+MC 聚合 |
| `1.20.1 NeoForge` 的 AE2 | 上游只到 15.3.6 | 不能复用 Forge 15.4.12；该线单独记 |
| `1.21.1 Forge` | A–F 中仅 Entangled / Storage Drawers 有 Forge 标记（后者属 S 组） | 本组只登记 Entangled forge-1.21.1 |

### 4.5 待补字节码（下一轮，按热度）

1. AE2 15.x（1.20.1）首尾：15.0.0-alpha ↔ 15.4.12，确认 15.x 内是否真的一个族。
2. AE2 19.0 ↔ 19.2：确认 19.0/19.1 是否可并入 19.2 适配器。
3. Create 6.0.0 ↔ 6.0.10 的 `MenuBase` 子类：确认新增 `createPlayerSlot` 是否改变现有菜单构造。
4. Ars Nouveau 5.13.1 ↔ 5.14.0：确认 `StorageTerminalMenu` 是否只是改名（找替代类）。
5. Farmer's Delight Refab 2.x ↔ 3.x：`CookingPotMenu` 包名/构造是否变化。
6. Ender IO 6.2 ↔ 7.x ↔ 8.x：`MachineMenu`/`AbstractMachineContainer` 逐族 diff。
7. Botania 44x ↔ 456：`FlowerBagContainer` 构造与槽位。
8. AE2 Things 1.2 ↔ 1.4：`AdvancedInscriberMenu` 是否仍存在。

---

*本文件由 A–F 组调研子任务生成；数据截至 2026-12-08，未提交。*
