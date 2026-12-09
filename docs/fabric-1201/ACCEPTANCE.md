# Acceptance — Fabric 1.20.1

Date: 2026-12-09. Runtime: Fabric Loader 0.16.14, Fabric API 0.92.13+1.20.1,
Java 17, Tandem core `tandem-fabric-0.1.0+mc1.20.1.jar`.

## Build

Each module was built separately with the shared Gradle home and no daemon:

```powershell
.\gradlew.bat -g E:\001MyWorkSpace\MC\gradle-home --no-daemon --max-workers=1 `
  :modules:<mod>:fabric:1.20.1:build
```

All six modules finished `BUILD SUCCESSFUL` and produced
`build/libs/tandem-compat-<mod>-fabric-1.20.1-0.1.0.jar`:

- `tandem-compat-ae2-fabric-1.20.1-0.1.0.jar`
- `tandem-compat-farmersdelight-fabric-1.20.1-0.1.0.jar`
- `tandem-compat-modernindustrialization-fabric-1.20.1-0.1.0.jar`
- `tandem-compat-powah-fabric-1.20.1-0.1.0.jar`
- `tandem-compat-storagedrawers-fabric-1.20.1-0.1.0.jar`
- `tandem-compat-adastra-fabric-1.20.1-0.1.0.jar`

The jars plus upstream mods and required libraries were copied into
`testpacks-1201/fabric/mods`, then into `testpacks-1201/runtime/fabric/mods`.

## Registration

Server log at startup:

```
[tandem_compat_adastra] target 'ad_astra' 1.15.21 is within the declared range.
[tandem_compat_adastra] provider 'tandem-compat:adastra' REGISTERED (registered)
[tandem_compat_ae2] target 'ae2' 15.4.12 is within the declared range.
[tandem_compat_ae2] provider 'tandem-compat:ae2' REGISTERED (registered)
[tandem_compat_farmersdelight] target 'farmersdelight' 1.20.1-2.0.8 is within the declared range.
[tandem_compat_farmersdelight] provider 'tandem-compat:farmersdelight' REGISTERED (registered)
[tandem_compat_modernindustrialization] target 'modern_industrialization' 1.8.6 is within the declared range.
[tandem_compat_modernindustrialization] provider 'tandem-compat:modernindustrialization' REGISTERED (registered)
[tandem_compat_powah] target 'powah' 5.0.11 is within the declared range.
[tandem_compat_powah] provider 'tandem-compat:powah' REGISTERED (registered)
[tandem_compat_storagedrawers] target 'storagedrawers' 12.15.1 is within the declared range.
[tandem_compat_storagedrawers] provider 'tandem-compat:storagedrawers' REGISTERED (registered)
```

`tandem compat list` (RCON) returned all six:

```
id=tandem-compat:adastra                  mod=ad_astra                  version=0.1.0 api=1.0.0
id=tandem-compat:ae2                      mod=ae2                       version=0.1.0 api=1.0.0
id=tandem-compat:farmersdelight           mod=farmersdelight            version=0.1.0 api=1.0.0
id=tandem-compat:modernindustrialization  mod=modern_industrialization  version=0.1.0 api=1.0.0
id=tandem-compat:powah                    mod=powah                     version=0.1.0 api=1.0.0
id=tandem-compat:storagedrawers           mod=storagedrawers            version=0.1.0 api=1.0.0
```

## describe / invoke

Each block was placed at `y=-60, z=0`, the AI (`Tester`) was teleported within
reach, `gui_snapshot` described the controls and `gui_act` invoked one of them.

| Module | Block | Control | Action / value | Result |
| --- | --- | --- | --- | --- |
| adastra | `ad_astra:coal_generator` | `ad_astra.machine.lit` | `SET_VALUE true` | `OK`, readback `true` |
| ae2 | `ae2:interface` | `ae2.interface.priority` | `SET_VALUE 5` | `OK`, readback `5` |
| farmersdelight | `farmersdelight:cooking_pot` | `farmersdelight.cooking_pot.slot.0` | `SET_VALUE minecraft:apple` | `OK`, readback `minecraft:apple` |
| modernindustrialization | `modern_industrialization:bronze_macerator` | `modern_industrialization.slot.0` | `SET_VALUE minecraft:iron_ore` | `OK`, readback `minecraft:iron_ore` |
| powah | `powah:energy_cell_starter` | `powah.side.north` | `SET_VALUE output` | `OK`, readback `output` |
| storagedrawers | `storagedrawers:oak_full_drawers_1` | `storagedrawers.lock.empty` | `SET_VALUE true` | `OK`, readback `true` |

Representative control counts from `gui_snapshot`:

- Ad Astra coal generator: 19 controls (lit, redstone, SLOT/ENERGY side config,
  item slots, energy indicator, explicit unsupported transfer controls).
- AE2 interface: 11 controls (9 filter slots + priority + settings).
- Farmer's Delight cooking pot: 11 controls (heat/meal indicators + 6 slots +
  container slots).
- Modern Industrialization bronze macerator: 9 controls (active, progress,
  item slots, fluid tank, explicit unsupported transfer controls).
- Powah energy cell: 8 controls (stored energy, six sides, redstone policy).
- Storage Drawers full drawer: 10 controls (locks, priority, void, seal,
  conceal, quantity, upgrade and extraction).

## CAPABILITY_MISSING

Fabric has no standard energy/fluid capability, so generic transfer controls
were invoked explicitly:

```
ad_astra.energy.transfer -> CAPABILITY_MISSING
  Fabric exposes no standard energy/fluid capability; 'ad_astra.energy.transfer'
  is not emulated by this adapter

modern_industrialization.fluid.transfer -> CAPABILITY_MISSING
  Fabric exposes no standard energy/fluid capability;
  'modern_industrialization.fluid.transfer' is not emulated by this adapter
```

No Forge capability is wrapped or faked.

## Notes

- Farmer's Delight Refabricated 2.5.x requires Fabric Loader 0.18.2, outside the
  requested 0.16.x line. The 1.20.1-2.0.8 build (2.0.x line) was used instead;
  it needs the standalone `porting_lib_transfer` / `porting_lib_core` 2.3.0
  modules at runtime.
- Ad Astra and Storage Drawers publish their Fabric version without the
  Minecraft prefix (`1.15.21`, `12.15.1`), so their declared ranges use those
  actual version strings.
- AE2, Powah and Storage Drawers providers are direct Fabric ports of the
  proven 1.20.1 Forge provider logic; AE2 uses the same public part/drive API,
  Powah the same tile API and Storage Drawers the same drawer API.
