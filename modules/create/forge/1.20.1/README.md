# tandem-compat-create (Forge 1.20.1)

Target: Create 1.20.1-0.5.1.j, range `[0.5.1,0.5.2)`.

## Compile inputs (`libs/`, compile-only, not committed)

- `create-1.20.1-0.5.1.j.jar`
- `flywheel-forge-1.20.1-0.6.11-13.jar` (jar-in-jar)
- `Registrate-MC1.20-1.3.3.jar` (jar-in-jar)
- `mixinextras-forge-0.2.0.jar` (jar-in-jar)

## Control surface

- `create.block`, `create.kinetic.speed`, `create.stress_gauge.stress`.
- `create.value.<behaviour>`, `create.speed_controller.speed`,
  `create.valve.angle` — `ScrollValueBehaviour` / `ScrollOptionBehaviour`.
- `create.filter.<behaviour>` plus `.amount` / `.mode` (brass tunnels expose
  `create.filter.<side>`) — `FilteringBehaviour.setFilter/setValueSettings`.
- `create.sequencer.count/add/remove_last/reset/run` — instruction list through
  `SequencedGearshiftBlockEntity.getInstructions()/risingFlank()`.
- `create.schematicannon.replace_mode/skip_missing/replace_block_entities/state/
  progress/fuel/play/pause/stop`, `create.schematic_table.*` — blueprint cannon
  and table public fields.
- `create.belt.speed/items/casing/direction`, `create.chute.item`,
  `create.ejector.activate`, `create.press.mode`, `create.deployer.toggle_mode`.

## GUI_UNSUPPORTED

- **Factory panels / package logistics / stock ticker.** These are Create 6
  features; 0.5.1 has no `FactoryPanelBehaviour`, `PackagePortBlockEntity`,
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
