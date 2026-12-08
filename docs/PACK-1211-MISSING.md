# PACK-1211 缺口补齐记录（1.21.1 NeoForge）

> 生成时间：2026-12-08。只做下载与静态校验；未改动 `testpack-1211/mods`、适配器代码或 Gradle。
> 缓存目录：`vendor/mods/<modId>/neoforge/<version>/<jar>`（`esl` 例外，见备注）。
> 校验方式：读取 jar 内 `META-INF/neoforge.mods.toml`（`mezz_config` 为 jar-in-jar 包装，读取内层 jar 的 toml），
> 核对 modId、版本、`minecraft` / `neoforge` 依赖区间；SHA-256 由本地文件计算。

## 1. 结果总览

- 目标模组：7 / 7 已补齐
- 前置依赖：12 / 12 已补齐
- 额外发现：`glodium` 1 个（`ae2netanalyser` 2.1.6 与 `enderdrives` 1.4.4 均声明 required，原整合包内缺失；已一并补齐）
- 仍缺失：0

## 2. 明细

| 名称 | modId | 版本 | 来源 URL | MC/loader | SHA-256 | 状态 |
| --- | --- | --- | --- | --- | --- | --- |
| AE2 Import Export Card | ae2importexportcard | 1.21.1-1.9.1 | https://cdn.modrinth.com/data/qelfSMnn/versions/CuP91rXX/ae2importexportcard-1.21.1-1.9.1.jar | 1.21.1 / neoforge（mc `[1.21,)`，nf `[21.1.200,)`） | d9fadd2008358e3cc12295648e39424968110a2d70fd429d2c4541064ad4f6f0 | OK |
| AE2 JEI Integration | ae2jeiintegration | 1.2.1 | https://mediafilez.forgecdn.net/files/7727/898/ae2jeiintegration-1.2.1.jar （CF 文件页 7727898） | 1.21.1 / neoforge（toml 未声明 mc/neoforge 依赖） | 2989c5d762d3f14a58b4db6519daaff81e719dff3445a2b39328948ac23e548b | OK |
| AE2 Network Analyser | ae2netanalyser | 2.1.6 | https://mediafilez.forgecdn.net/files/9845/453/AE2NetworkAnalyzer-1.21-2.1.6-neoforge.jar （CF 文件页 9845453） | 1.21.1 / neoforge（mc `1.21.1`，nf `[21.1.1,)`） | cc62127df99680645e2ce9c5b7ed49c98a9a30038dc226fb4c4a8fce5edaa924 | OK |
| AE2 Things | ae2things | 1.4.2-beta | https://github.com/Technici4n/AE2Things-Forge/releases/download/1.4.2-beta/ae2things-1.4.2-beta.jar | 1.21.1 / neoforge（mc `[1.21.1,)`，nf `[21.1.0,)`；toml 版本为 `${file.jarVersion}`，Manifest=1.4.2-beta） | 9725dd363cc874601737b417ddfe675e4a5ae4a6428bdeb67ac408f775eb4241 | OK |
| Croptopia | croptopia | 4.2.4 | https://mediafilez.forgecdn.net/files/7958/876/croptopia-neoforge-1.21.1-4.2.4.jar （CF 文件页 7958876） | 1.21.1 / neoforge（mc `[1.21.1, 1.22)`，nf `[21.1.80,)`） | 6bbca7da92548a727abd29bc04fbd659dff87718ae24a1558d8ae83f654c6574 | OK |
| EnderDrives | enderdrives | 1.4.4 | https://mediafilez.forgecdn.net/files/7033/446/enderdrives-neoforge-1.21.1-1.4.4.jar （CF 文件页 7033446） | 1.21.1 / neoforge（mc `[1.21.1, 1.22)`，nf `[21.1.169,)`） | 03334f29dadc1e863029d05f66321c70fc2738ce5126ea52056d71b1a68586cc | OK |
| Expanded AE | expandedae | 2.1.1 | https://cdn.modrinth.com/data/ayN3DZKb/versions/Iw2gl7Lb/expandedae-2.1.1.jar | 1.21.1 / neoforge（mc `[1.21.1]`，nf `[21,)`） | f39c0eb9c6271f54a44ffee092a29520f53000d1005849e6afada3ad9dffba14 | OK |
| Apothic Attributes | apothic_attributes | 2.11.0 | https://cdn.modrinth.com/data/DGaH8Rh0/versions/64fZbLnj/ApothicAttributes-1.21.1-2.11.0.jar | 1.21.1 / neoforge（mc `[1.21.1,)`，nf `[21.1.235,)`） | 17c42bb6dd5c0d820fe090e1bb5959578cd5ab7b70caf98a2a59b319fcc7e1ba | OK |
| Athena | athena | 4.0.6 | https://cdn.modrinth.com/data/b1ZV3DIJ/versions/dJgL278E/athena-neoforge-1.21.1-4.0.6.jar | 1.21.1 / neoforge（mc `[1.21,)`，nf `[21.0.0-beta,)`） | 43699885bbce3343916d4c5c4940cf0e3f9f6f02fdeb46e8655e121b42282ec5 | OK |
| CodeChicken Lib | codechickenlib | 4.6.1.529 | https://cdn.modrinth.com/data/2gq0ALnz/versions/vLDGhjNJ/CodeChickenLib-1.21.1-4.6.1.529.jar | 1.21.1 / neoforge（mc `[1.21.1]`，nf `[21.1.72,)`） | 8c453d5c49092860e9d7a692eb858ea54c15d0f9598daae524f9590f8edf276f | OK |
| Curios API | curios | 9.6.1+1.21.1 | https://cdn.modrinth.com/data/vvuO3ImH/versions/8lywiRts/curios-neoforge-9.6.1%2B1.21.1.jar | 1.21.1 / neoforge（mc `[1.21, 1.22)`，nf `[21.1.265,)`） | 84188457b9ef22e74113f1856fca7ffeb1195445627bfdf976f2e3006f0f3f5b | OK |
| ESL | esl | 1.0.3 | 从 `vendor/mods/create-new-age/neoforge/1.2.0+mc1.21.1/create-new-age-1.2.0+neoforge-mc1.21.1.jar` 的 `META-INF/jars/esl-neoforge-1.21.1-1.0.3+neoforge-mc1.21.1.jar` 提取（JiJ） | 1.21.1 / neoforge（mc `[1.21.1]`，nf `[21.1.125,)`） | 3b1022ae7cbb81e170f9268a72dbd24c5b1ecddd4ec45177a73906644c2cedcc | OK |
| GuideME | guideme | 21.1.22 | https://cdn.modrinth.com/data/Ck4E7v7R/versions/QeYKsstN/guideme-21.1.22.jar | 1.21.1 / neoforge（mc `[1.21.1]`，nf `[21.1.1,)`） | 108337ff98c706b18ed2fbec077b3337ba72c08f8b46a273534886280e89ef0d | OK |
| MezzConfig | mezz_config | 0.7.1 | https://cdn.modrinth.com/data/7tEfOcA7/versions/V6oWFnxW/mezz_config-1.21.1-neoforge-0.7.1-standalone.jar | 1.21.1 / neoforge（内层 toml：mc `[1.21.1]`，nf `[21.0.118-beta,)`） | c42510938584eda0aae134003e367d745fd32ceac1836221cecac4cbc7bfa3a1 | OK |
| Nuclear Radiation | nuclear_radiation | 1.0.24 | https://cdn.modrinth.com/data/mSYf8LRC/versions/mD7a5eLW/NuclearRadiation-1.21.1-1.0.24.jar | 1.21.1 / neoforge（mc `[1.21.1]`，nf `[21.1.243,)`） | 0781dc701236d1db4a3e49ba6138703791840d9b38b6e8bb631fb3df7e9b2400 | OK |
| owo-lib | owo | 0.12.15.6-beta.1+1.21 | https://cdn.modrinth.com/data/ccKDOlHs/versions/wbdHEItB/owo-lib-neoforge-0.12.15.6-beta.1%2B1.21.jar | 1.21.1 / neoforge（mc `[1.21,)`，nf `[21,)`） | 5fc306ad3d42e1dc26812f2df856e7c232376405caab6af4f5aaffe89cd2b256 | OK |
| Patchouli | patchouli | 1.21.1-93-NEOFORGE | https://cdn.modrinth.com/data/nU0bVIaL/versions/BIogJv2D/Patchouli-1.21.1-93-NEOFORGE.jar | 1.21.1 / neoforge（mc `[1.21.1,1.21.2)`，nf `[21.0.31-beta,)`；toml 版本 `${file.jarVersion}`，Manifest=1.21.1-93-NEOFORGE） | 959af52ed6640c316c3a8469203420be4aeea11ad6603890ba83bf48f5d9f993 | OK |
| Silent Lib | silentlib | 10.6.0 | https://cdn.modrinth.com/data/BQhuHQo4/versions/xavD8Lt3/silent-lib-1.21.1-neoforge-10.6.0.jar | 1.21.1 / neoforge（mc `[1.21,1.21.2)`，nf `[21,)`） | e5676f940802af3b7f2c393dc6c74d6c68d657efca4135478c5b54ced06950d1 | OK |
| SuperMartijn642's Config Lib | supermartijn642configlib | 1.1.8-neoforge-mc1.21 | https://cdn.modrinth.com/data/LN9BxssP/versions/qKL9jM75/supermartijn642configlib-1.1.8-neoforge-mc1.21.jar | 1.21.1 / neoforge（mc `[1.21,1.22)`，nf `[21.0.78-beta,)`） | d2ba7b839a2268e4e223457e813d11aa2476c3bf708a7bba691d8fc851778a4b | OK |
| Glodium（额外发现） | glodium | 1.21-2.2-neoforge | https://cdn.modrinth.com/data/UhW5uCKw/versions/pfbmdJ3b/Glodium-1.21-2.2-neoforge.jar | 1.21.1 / neoforge（mc `[1.21.1,)`，nf `[21.1.1,)`） | 369e99753df0bdc90a38a8c52df4abb37baf6b18c6ca130af4c7bc75fb160a85 | OK |

## 3. 来源与版本说明

1. **`esl` 无独立发布页**：它由 Create: New Age 以 jar-in-jar 方式内置（`META-INF/jars/esl-neoforge-1.21.1-1.0.3+neoforge-mc1.21.1.jar`），
   运行时由父 jar 自动提供。此处单独提取到 `vendor/mods/esl/neoforge/1.0.3/` 以便静态解析与门禁核对，内容与父 jar 内完全一致。
2. **`mezz_config` 为 standalone 包装 jar**：根层只有 `META-INF/jarjar/metadata.json` 与内层
   `mezz_config-1.21.1-neoforge-0.7.1.jar`，modId / 版本 / MC / loader 以**内层** `neoforge.mods.toml` 为准（已核对）。
3. **`ae2things` 只在 GitHub 发布 NeoForge 1.21.1 版**：Modrinth 项目 `ae2things` 仅有 1.20.1 及更早的 Fabric 文件，
   CurseForge 项目 563800 最新也只到 1.20.1；NeoForge 版由 `Technici4n/AE2Things-Forge` 发布，取 1.4.2-beta（符合适配器区间 `[1.4,2)`）。
4. **`croptopia` 无 Modrinth 官方项目**：走 CurseForge（项目 415438），取 1.21.1 最新 release 4.2.4（符合 `[4.0,5.0)`）。
5. **`ae2jeiintegration` / `ae2netanalyser` 为 CurseForge 独占**：分别取 1.2.1 与 2.1.6，与 `docs/build-status/a.md` 的编译基线一致。
6. **`expandedae`** 取 Modrinth 2.1.1（与 `modules/expandedae` 编译基线一致）；CurseForge 已有 2.1.4，未采用以保持基线一致。
7. **`enderdrives`** 取 1.4.4（`docs/AE2-ADDONS.md` / VERSION-MATRIX 的编译基线）；Modrinth 当前最新为 1.4.2，CF 最新 1.5.23。
8. **追加 `glodium`**：新补的 `ae2netanalyser` 2.1.6 与 `enderdrives` 1.4.4 在 `neoforge.mods.toml` 中均声明 `glodium` 为 required，
   而原 181 jar 整合包（`testpack-1211/mods`、`pack.json`）中没有该 mod，故按传递前置补入。若启动侧决定不启用这两个目标模组，可忽略此项。
9. 版本选择均落在适配器声明区间内；`ae2importexportcard`、`ae2netanalyser` 模块区间写成了 MC 风格 `[1.21,1.22)`，
   与 mod 版本号（`1.21.1-1.9.1` / `1.21-2.1.6-neoforge`）不构成标准语义版本匹配 —— 这是适配器元数据问题，本次未改代码，仅记录。

## 4. 门禁风险（未处理，供启动侧参考）

以下新补 jar 要求高于当时的开发服 NeoForge 21.1.215（现目标版本已统一到 21.1.265，均已满足）：

| modId | 要求 NeoForge |
| --- | --- |
| curios | 21.1.265 |
| nuclear_radiation | 21.1.243 |
| apothic_attributes | 21.1.235 |

其余 17 个 jar 的 `neoforge` 下限均 ≤ 21.1.200。

## 5. 校验结论

- 20 个 jar（19 个指定项 + glodium）的 modId 与目标 modId 全部一致。
- 20 个 jar 均声明 1.21.1（或包含 1.21.1 的区间）且 loader 为 NeoForge。
- 全部 jar 可正常解压读取 `neoforge.mods.toml`，无损坏；SHA-256 见上表。
- `testpack-1211/mods` 与适配器代码未做任何修改。
