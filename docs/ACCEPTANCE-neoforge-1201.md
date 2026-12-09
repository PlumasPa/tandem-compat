# Acceptance: NeoForge 1.20.1 compat adapters (7 modules)

Date: 2026-12-09

Loader: `net.neoforged:forge:1.20.1-47.1.106` (NeoForge 1.20.1, legacy
`net.minecraftforge.*` packages), runtime FML 47.2.2. Server reports
`Loader: neoforge 47.1.106`.

Tandem core: `dist/1.20.1-neoforge/tandem-neoforge-0.1.0+mc1.20.1.jar`
(SHA-256 `AB2811141D436565E9407FA46F99E063D5E721C9568140A26904BA77F3A8A80D`).
This is the NeoForge build; the same-named jar under `dist/1.20.1-forge` is
Forge-only and fails on NeoForge with "Could not find mod constructor".

Harness: `tools/accept-neoforge-1201.ps1`. For each module it copies the module
jars into `testpacks-1201/neoforge/mods`, boots the dedicated server, runs
`tandem compat list`, describes the placed block through MCP `gui_snapshot`,
invokes one control through `gui_act`, and reads the value back. Ports
`25698/25687` and Tandem HTTP `26698/26697` avoid the shared pack ports.

## Results

| Module | Provider | Registered | describe controls | invoke result | Conclusion |
| --- | --- | --- | --- | --- | --- |
| ae2 | `tandem-compat:ae2` | yes | 11 | `ae2.interface.priority` 0 -> 5, readback 5 | PASS |
| mekanism | `tandem-compat:mekanism` | yes | 24 | `mekanism.redstone.mode` DISABLED -> HIGH, readback HIGH | PASS |
| refinedstorage | `tandem-compat:refinedstorage` | yes | 9 | `refinedstorage.redstone` IGNORE -> HIGH, readback HIGH | PASS |
| sophisticatedstorage | `tandem-compat:sophisticatedstorage` | yes | 1 | `sophisticatedstorage.lock` false -> true, readback true | PASS |
| sophisticatedbackpacks | `tandem-compat:sophisticatedbackpacks` | yes | 1 | `sophisticatedbackpacks.upgrades.state` = `GUI_UNSUPPORTED`, SET_VALUE -> `UNSUPPORTED_ACTION` | READ_ONLY |
| create | `tandem-compat:create` | yes | 3 | `create.speed_controller.speed` 16 -> 64, readback 64 | PASS |
| ars_nouveau | `tandem-compat:ars_nouveau` | yes | 3 | `ars_nouveau.imbuement.status` (indicator) SET_VALUE -> `UNSUPPORTED_ACTION` | READ_ONLY |

### Notes

- **sophisticatedbackpacks**: `/setblock` creates a backpack block entity with no
  contents data, so the wrapper exposes 0 upgrade slots. The only control is the
  read-only upgrade-state indicator; a real backpack item (placed from inventory)
  is needed for upgrade/filter controls. Adapter registration and describe work.
- **create**: fixed in this change. The module previously declared
  `compat_target_mod_version=6.0` and `[6.0,6.1)` (the Create 6 line for 1.21)
  while 1.20.1 ships Create `0.5.1.j`. It also carried the Create 6 adapter
  source (`PackagePortBlockEntity`, `FactoryPanelBehaviour`, logistics), which
  cannot link against 0.5.1. The module now targets `0.5.1.j` with range
  `[0.5.1,0.5.2)`, gates on the declared range in `mods.toml`, and uses the
  Create 0.5.1 block-entity adapter (kinetic speed, filters, scroll values,
  sequencer, schematicannon/table, belts, chutes, ejector, press, deployer).
- **ars_nouveau**: the crop controls (`ars_nouveau.crop.*`) are only reachable
  when the target has a block entity; Tandem's `gui_snapshot(pos)` requires a
  block entity (core returns `NO_BLOCK_ENTITY` for crops). The machine path
  (imbuement chamber) exposes three read-only controls: source/imbuement status
  and pedestal count. Writing needs a loaded ritual or apparatus recipe, which
  is not creatable from a bare `/setblock` in a headless server.

## Evidence

Raw per-module reports (`testpacks-1201/_logs/`):

- `neoforge-compat-ae2.log`
- `neoforge-compat-mekanism.log`
- `neoforge-compat-refinedstorage.log`
- `neoforge-compat-sophisticatedstorage.log`
- `neoforge-compat-sophisticatedbackpacks.log`
- `neoforge-compat-create.log`
- `neoforge-compat-ars_nouveau.log`

Each report contains the `compat list` block with
`id=tandem-compat:<mod> ... version=0.1.0 api=1.0.0`, the described control
list, the raw `gui_act` JSON and the readback line.

## Build

```
gradlew -g E:\001MyWorkSpace\MC\gradle-home --no-daemon --max-workers=1 \
  -Dnet.minecraftforge.gradle.check.certs=false \
  :modules:<mod>:neoforge:1.20.1:jar
```

All seven modules build and run `reobfJar` as the final task; the reobfuscated
artifact is `build/libs/tandem-compat-<mod>-neoforge-1.20.1-0.1.0.jar`.
