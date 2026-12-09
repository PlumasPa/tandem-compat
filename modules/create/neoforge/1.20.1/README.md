# Tandem Compat - Create (NeoForge 1.20.1)

Target: `create [0.5.1,0.5.2)`, NeoForge 1.20.1, Tandem API 1.0.0. Built against
`create-1.20.1-0.5.1.j.jar`. Create 6.x is the 1.21 line and is not supported here.

Server-side intent adapter for Create 0.5.1j. It discovers public
`FilteringBehaviour`, `ScrollValueBehaviour` and `ScrollOptionBehaviour` instances from the
block entity and adds specific controls for the machines with real configuration APIs.

## Compile inputs (`libs/`, compile-only, not committed)

- `create-1.20.1-0.5.1.j.jar`
- `flywheel-forge-1.20.1-0.6.11-13.jar` (Create jar-in-jar)
- `Registrate-MC1.20-1.3.3.jar` (Create jar-in-jar)
- `mixinextras-forge-0.2.0.jar` (Create jar-in-jar)

## Controls

| Control id | Kind | Intent |
| --- | --- | --- |
| `create.block`, `create.kinetic.speed`, `create.stress_gauge.stress` | indicator | Block/speed/stress telemetry |
| `create.value.<behaviour>`, `create.speed_controller.speed`, `create.valve.angle` | slider/dropdown | Scroll value settings |
| `create.filter.<behaviour>` / `.amount` / `.mode` | text/slider/dropdown | Item filters; brass tunnels expose `create.filter.<side>` |
| `create.sequencer.count`, `.add`, `.remove_last`, `.reset`, `.run` | indicator/buttons | Sequenced gearshift instruction list |
| `create.schematicannon.*` | dropdown/toggles/buttons/indicator | Blueprint cannon options, state and playback |
| `create.schematic_table.*` | indicator | Schematic table upload status |
| `create.belt.speed`, `.items`, `.casing`, `.direction` | indicator | Belt telemetry (speed comes from the kinetic network) |
| `create.chute.item` | indicator | Chute item telemetry |
| `create.ejector.activate`, `.target` | button/indicator | Ejector activation and target telemetry |
| `create.press.mode` | indicator | Mechanical press mode |
| `create.deployer.toggle_mode` | button | Toggle deployer use/punch mode (`changeMode()`) |

All mutating controls are server-thread only, require a live non-spectator actor within eight
blocks, and never write NBT, click a GUI or forge a client packet.

## Not supported (`GUI_UNSUPPORTED`)

- **Factory panels / package logistics / stock ticker.** These are Create 6 features;
  0.5.1 has no `FactoryPanelBehaviour`, `PackagePortBlockEntity`,
  `StockTickerBlockEntity` or `RedstoneRequesterBlockEntity`.
- **Arm interaction-point linking.** `ArmBlockEntity` keeps
  `inputs`/`outputs`/`selectionMode` package-private; no public link/unlink.
- **Chain conveyor link creation.** Requires consuming chain items and a
  client packet; only telemetry is exposed.
- **Schematic upload and placement.** `SchematicTableBlockEntity.startUpload`
  and cannon printing need the client-supplied schematic payload; the adapter
  can only play/pause/stop an already-loaded blueprint.
- **Editing deployer mode by value.** `DeployerBlockEntity.mode` is protected;
  only `changeMode()` is public, so the adapter offers a toggle, not a dropdown.
- **Belt speed.** Supplied by the kinetic network. Change the source speed
  (motor/controller) instead.

## Build

```powershell
.\gradlew.bat -g E:\001MyWorkSpace\MC\gradle-home --no-daemon --max-workers=1 `
  :modules:create:neoforge:1.20.1:jar
```

Output (reobfuscated): `build/libs/tandem-compat-create-neoforge-1.20.1-0.1.0.jar`.
