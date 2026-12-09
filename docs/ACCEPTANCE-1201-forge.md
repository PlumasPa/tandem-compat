# Acceptance — 1.20.1 Forge (tandem-compat-1201)

Status snapshot: 2026-12-09 (Asia/Shanghai)

Environment

- Forge `47.4.29`, Minecraft `1.20.1`, Java 17 (`jdk-17.0.21.1+2`)
- Tandem core `0.1.0+mc1.20.1`, compat API `1.0.0`
- Pack: `testpacks-1201/forge` (dedicated server, RCON `25587`, MCP HTTP `18767`)
- Method: boot server, `tandem compat list`, then per module
  `gui_snapshot` (`describe`) and `gui_act` (`invoke`), with a follow-up
  `gui_snapshot` readback where a writable control exists.

Legend

- **PASS** — provider registered, `describe` returned controls, and a write
  (`SET_VALUE` / `CUSTOM` / `CLICK`) returned `ok:true`; readback where possible.
- **READ_ONLY** — provider registered and `describe` worked, but the exercised
  block exposed only indicators / the write returned `READ_ONLY`.
- **BLOCKED** — cannot be boot-verified (missing prerequisite or upstream crash).
- **N/A** — no Forge 1.20.1 adapter module exists (unsupported / no control surface).

## Inventory (34 source modules)

| Module | provider id | Compile | Registered on server | describe | invoke (write) | Evidence |
| --- | --- | --- | --- | --- | --- | --- |
| ad_astra | `tandem-compat:ad_astra` | OK (jar) | yes | yes | yes — `ad_astra.lit`=`true` | `_logs/compat4-acceptance.log` |
| ae2 | `tandem-compat:ae2` | OK (jar) | yes | yes | yes — `ae2.interface.priority`=5 | `_logs/compat2-acceptance.log` |
| apotheosis | `tandem-compat:apotheosis` | OK (jar) | yes | yes | yes — spawner toggle | `_logs/compat3-acceptance.log` |
| ars_nouveau | `tandem-compat:ars_nouveau` | OK (jar) | yes | yes | yes — `item_detector.count` | `_logs/compat3-acceptance.log` |
| blood_magic | `tandem-compat:blood_magic` | OK (jar) | yes | yes | yes — `altar.fill` 0→1000 | `_logs/compat5-botania_blood-acceptance.log` |
| botania | `tandem-compat:botania` | OK (jar) | yes | yes | yes — `mana.receive` 0→1000 | `_logs/compat5-botania_blood-acceptance.log` |
| create | `tandem-compat:create` | OK (jar) | yes (isolated pack) | yes | yes — sequencer 2→3 (`CUSTOM DELAY 20`) | `_logs/compat5-create-acceptance.log`; `_logs/forge-acceptance.log` |
| enderio | `tandem-compat:enderio` | OK (jar) | yes | yes | yes — `side.north`=`push` | `_logs/compat2-acceptance.log` |
| entangled | `tandem-compat:entangled` | OK (jar) | yes | yes | yes — `target` set | `_logs/compat3-acceptance.log` |
| extendedae_plus | `tandem-compat:extendedae_plus` | OK (jar) | no | no | no | `build/libs/...jar`; `libs/extendedae_plus-1.6.4.jar` `mods.toml` (mandatory `expatternprovider`) |
| extreme_reactors | `tandem-compat:bigreactors` | OK (jar) | yes | yes | yes — access-port slot | `_logs/compat4-acceptance.log` |
| farmersdelight | `tandem-compat:farmersdelight` | OK (jar) | yes | yes | READ_ONLY (`status`) | `_logs/compat4-acceptance.log` |
| hostilenetworks | `tandem-compat:hostilenetworks` | OK (jar) | yes | yes | yes — sim chamber slot | `_logs/compat4-acceptance.log` |
| immersiveengineering | `tandem-compat:immersiveengineering` | OK (jar) | yes | yes | READ_ONLY (`multiblock`); write path needs screwdriver | `_logs/compat2-acceptance.log` |
| immersivepetroleum | `tandem-compat:immersivepetroleum` | OK (jar) | yes | yes | READ_ONLY (`status`) | `_logs/compat4-acceptance.log` |
| industrialforegoing | `tandem-compat:industrialforegoing` | OK (jar) | yes | yes | yes — `redstone` mode | `_logs/compat3-acceptance.log` |
| justdirethings | `tandem-compat:justdirethings` | OK (jar) | yes | yes | yes — `tick_speed` | `_logs/compat3-acceptance.log` |
| megacells | `tandem-compat:megacells` | OK (jar) | yes | yes | READ_ONLY (`status` on energy cell) | `_logs/compat4-acceptance.log` |
| mekanism | `tandem-compat:mekanism` | OK (jar) | yes | yes | yes — side `LEFT` INPUT→OUTPUT (readback) | `_logs/forge-acceptance.log` |
| mekanismgenerators | `tandem-compat:mekanismgenerators` | OK (jar) | yes | yes | READ_ONLY (`generator.status`) | `_logs/compat2-acceptance.log` |
| mysticalagriculture | `tandem-compat:mysticalagriculture` | OK (jar) | yes | yes | READ_ONLY (`machine.status` on reprocessor) | `_logs/compat2-acceptance.log` |
| occultism | `tandem-compat:occultism` | OK (jar) | yes | yes | yes — `storage.sort_type` | `_logs/compat3-acceptance.log` |
| pneumaticcraft | `tandem-compat:pneumaticcraft` | OK (jar) | yes | yes | yes — air compressor slot | `_logs/compat4-acceptance.log` |
| powah | `tandem-compat:powah` | OK (jar) | yes | yes | yes — `side.north`=`output` | `_logs/compat2-acceptance.log` |
| productivebees | `tandem-compat:productivebees` | OK (jar) | yes | yes | yes — centrifuge slot | `_logs/compat4-acceptance.log` |
| refinedstorage | `tandem-compat:refinedstorage` | OK (jar) | yes | yes | yes — `grid.sort_type` (same-value write) | `_logs/compat2-acceptance.log` |
| rftoolsstorage | `tandem-compat:rftoolsstorage` | OK (jar) | yes | yes | yes — `storage.locked` (same-value write) | `_logs/compat3-acceptance.log` |
| silentgear | `tandem-compat:silentgear` | OK (jar) | yes | yes | yes — metal press slot | `_logs/compat4-acceptance.log` |
| sophisticatedbackpacks | `tandem-compat:sophisticatedbackpacks` | OK (jar) | yes | yes | READ_ONLY (`upgrades.state`) | `_logs/compat2-acceptance.log` |
| sophisticatedstorage | `tandem-compat:sophisticatedstorage` | OK (jar) | yes | yes | yes — `lock` toggled true→false | `_logs/compat2-acceptance.log` |
| storagedrawers | `tandem-compat:storagedrawers` | OK (jar) | yes | yes | yes — `lock.empty` (`changed:true`) | `_logs/compat2-acceptance.log` |
| thermal | `tandem-compat:thermal` | OK (jar) | yes | yes | yes — `side.north`=`output` (readback) | `_logs/forge-acceptance.log` |
| tinkers | `tandem-compat:tconstruct` | OK (jar) | yes | yes | yes — seared table slot | `_logs/compat4-acceptance.log` |
| xnet | `tandem-compat:xnet` | OK (jar) | yes | yes | yes — `connector.name` | `_logs/compat3-acceptance.log` |

### Modules without a Forge 1.20.1 adapter (N/A)

`ae2wtlib`, `appflux`, `apothic_enchanting`, `apothic_spawners`, `croptopia`,
`extendedae`, `flux_networks`, `modernindustrialization`, `projecte`,
`thermal_cultivation`, `thermal_innovation`, `thermal_locomotion`.

Reasons are recorded in each `<module>/forge/1.20.1/README.md`: NeoForge-only
publishing, CurseForge-only/404 slug, Fabric-only 1.20.1 releases, or no
block-entity control surface.

## Re-verification round (compat5, 2026-12-09)

Gaps before this round: `botania` and `blood_magic` were registered in the first
batch but never `describe`/`invoke`d; `create` had never been booted in the
current pack because of the EnderIO conflict.

### Botania / Blood Magic — PASS

Log: `_logs/compat5-botania_blood-acceptance.log` (Forge 47.4.29, default pack
with EnderIO installed, Create in `_disabled/`).

```
botania:mana_pool        describe 5 controls
  botania.mana.receive SET_VALUE 1000 -> ok; readback botania.mana = 1000
bloodmagic:altar         describe 8 controls
  bloodmagic.altar.fill SET_VALUE 1000 -> ok; readback altar.blood = 1000 / 10000
```

### Create — PASS in an isolated pack

Log: `_logs/compat5-create-acceptance.log`.

```
create:sequenced_gearshift  describe 7 controls
  create.sequencer.count before = 2
  create.sequencer.add CUSTOM {type=DELAY,value=20,speed=FORWARD} -> ok
  create.sequencer.count after  = 3
```

`tandem compat list` in that run shows `id=tandem-compat:create mod=create`.

**Create 0.5.1.j pack conflicts (evidence, not adapter bugs):**

1. `EnderIO 6.2.18-beta` — documented conflict; its optional Create integration
   expects Create 0.6.
2. `sophisticatedcore 1.5.44` — mixin references
   `com.simibubi.create.api.contraption.storage.item.MountedItemStorage`
   (Create 0.6 class). With it installed, Create aborts with
   `MixinTransformerError` / `ClassMetadataNotFoundException`.
3. `ad_astra 1.15.21` — `CreateCompat` static initialiser references
   `com.simibubi.create.api.registry.CreateRegistries` (Create 0.6 class);
   common setup fails with `NoClassDefFoundError`.

The Create run therefore used a pack with EnderIO, Sophisticated
Storage/Backpacks/Core and Ad Astra moved to `_disabled/`. The create test also
needs a fresh world (`level-name=world-create`) because the old acceptance world
contains Ad Astra dimensions; the MCP server had to be enabled in that world's
`serverconfig/tandem-server.toml`. After the run the original pack and
`level-name=world` were restored and `world-create` was deleted.

## BLOCKED

| Module | Reason | Evidence |
| --- | --- | --- |
| `extendedae_plus` | Target jar 1.6.4 declares a **mandatory** dependency `expatternprovider >= 1.20-1.4.6-forge`. No 1.20.1 `expatternprovider` jar is available locally, and the Modrinth slug is 404. AE2 15.4.12 alone cannot boot the target. | `modules/extendedae_plus/forge/1.20.1/libs/extendedae_plus-1.6.4.jar` → `META-INF/mods.toml`; `build/libs/tandem-compat-extendedae_plus-forge-1.20.1-0.1.0.jar` compiles |

The adapter gate/provider are safe without the target, but no registration,
`describe` or `invoke` evidence exists. Do not report it as passing.

## Tally

- PASS: **26**
- READ_ONLY: **7** (`farmersdelight`, `immersiveengineering`,
  `immersivepetroleum`, `megacells`, `mekanismgenerators`,
  `mysticalagriculture`, `sophisticatedbackpacks`)
- BLOCKED: **1** (`extendedae_plus`)
- N/A (no adapter): **12**

Note on READ_ONLY: `megacells`, `farmersdelight`, `immersivepetroleum` (and the
blocked `extendedae_plus`) are capability-driven providers whose generic
`slot.<i>` write path exists; the specific block exercised in the pack had no
item handler, so only the read-only status indicator was verified.
`immersiveengineering` exposes `redstone.toggle`, but it requires a screwdriver
in the Tandem's main hand and a formed multiblock, which the acceptance run did
not set up. `mysticalagriculture` exposes `altar.activate` / `crop.harvest`,
not exercised on the reprocessor.

## Reproduction notes

- Module jars were copied from `<module>/forge/1.20.1/build/libs` before each
  run, so the pack was never stale.
- Runner script: `testpacks-1201/_scripts/run-compat5-acceptance.ps1`
  (`-Phase botania_blood|create`); archived copies of the two compat5 logs and
  the script are in `docs/evidence/`.
- RCON commands and MCP calls are logged verbatim in the evidence files above.
- After the runs: no Java process left, pack restored to the EnderIO-present /
  Create-disabled layout, `hostilenetworks` pack jar refreshed to the latest
  build.
