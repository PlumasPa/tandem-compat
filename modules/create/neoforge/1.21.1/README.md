# Tandem Compat - Create

Target: `create [6.0,6.1)` (ATM10 5.4 ships Create 6.0.8), NeoForge 1.21.1, Tandem API 1.0.0.

Server-side intent adapter for Create. It discovers public `FilteringBehaviour` and
`ScrollValueBehaviour` instances from the block entity and adds specific controls for the
machines with real configuration APIs.

## Controls

| Control id | Kind | Intent |
| --- | --- | --- |
| `create.block`, `create.kinetic.speed`, `create.stress_gauge.stress` | indicator | Block/speed/stress telemetry |
| `create.filter.<behaviour>` / `.amount` / `.mode` | text/slider/dropdown | Item filters on funnels, smart chutes, saws, deployers, item hatches, table cloth price tags and factory panels |
| `create.filter.<side>` (brass tunnel) | text/slider/dropdown | Per-side brass tunnel filters |
| `create.motor.speed` | slider 0..256 | Creative motor generated speed |
| `create.speed_controller.speed` | slider -256..256 | Rotation speed controller target speed |
| `create.valve.angle` | slider 0..360 | Valve handle angle input |
| `create.arm.selection_mode` | dropdown | Mechanical arm input/output selection mode |
| `create.brass_tunnel.mode` | dropdown | Brass tunnel distribution mode |
| `create.value.<behaviour>` | text/dropdown | Any other public Create scroll value |
| `create.sequencer.count`, `.add`, `.remove_last`, `.reset`, `.run` | indicator/buttons | Sequenced gearshift instruction list |
| `create.schematicannon.replace_mode`, `.skip_missing`, `.replace_block_entities`, `.play`, `.pause`, `.stop` | dropdown/toggles/buttons | Blueprint cannon options and state |
| `create.schematicannon.state`, `.progress`, `.fuel`, `.status` | indicator | Blueprint cannon telemetry |
| `create.schematic_table.uploading`, `.schematic`, `.progress` | indicator | Schematic table upload status |
| `create.package_port.accepts_packages`, `.address` | toggle/text | Frogport/postbox address filter and acceptance |
| `create.package_port.target` | indicator | Package port target type |
| `create.redstone_requester.allow_partial`, `.target_address`, `.add_item`, `.clear_request`, `.trigger` | toggle/text/custom/button | Redstone requester order and trigger |
| `create.redstone_requester.request` | indicator | Encoded request summary |
| `create.stock_ticker.stock`, `.links` | indicator | Stock ticker stock summary |
| `create.packager.address`, `.redstone`, `.trigger_stock_check` | indicator/button | Packager address telemetry and stock recheck |
| `create.factory_panel.<slot>.enabled`, `.address`, `.status` | toggle/indicator | Factory panel enable and status |
| `create.belt.speed`, `.items`, `.casing`, `.direction` | indicator | Belt telemetry (speed comes from the kinetic network) |
| `create.chute.item` | indicator | Chute item telemetry; smart chute filter is `create.filter.*` |
| `create.chain_conveyor.connections`, `.packages`, `.reversed`, `.disconnect` | indicator/custom | Chain conveyor telemetry and safe disconnect |
| `create.ejector.activate`, `.target` | button/indicator | Ejector activation and target telemetry |
| `create.press.mode` | indicator | Mechanical press mode |
| `create.deployer.toggle_mode` | button | Toggle deployer use/punch mode (`changeMode()`) |

All mutating controls are server-thread only, require a live non-spectator actor within eight
blocks, and never write NBT, click a GUI or forge a client packet.

## Not supported (`GUI_UNSUPPORTED`)

- Mechanical arm interaction-point linking: `inputs`/`outputs` are package-private and there is
  no public add/remove API. Only the arm selection mode is exposed.
- Mechanical crafter recipe grid and sequenced-assembly recipe editing: grid/phase are
  package-private and the recipe itself is a datapack recipe, not a machine setting.
- Chain conveyor link creation: it consumes chain items and uses the wrench/travel graph; creation
  is not exposed. Disconnecting an existing link is exposed.
- Schematic upload and placement: file selection and placement are client packets. The cannon's
  public options/state and the table's upload status are exposed instead.
- Stock ticker request UI, redstone requester menu and factory panel connection editing: menus and
  packet-bound panel positions are not touched. Simple requester orders, panel filters and
  enable/disable are exposed.
- Ejector target setting: `setTarget(int,int)` has GUI-context semantics; only `activate()` and
  target telemetry are exposed.
- Funnel insert/extract mode: derived from block state, not a configurable value.
- Belt speed: supplied by the kinetic network. Change the source speed (motor/controller) instead.

## Build

1. Copy `create-1.21.1-6.0.8.jar` into `libs/` (git-ignored). Compile-time Ponder/Flywheel/
   Registrate jars can be extracted from Create's `META-INF/jarjar/`.
2. `./gradlew :modules:create:neoforge:1.21.1:build`
3. Output: `build/libs/tandem-compat-create-neoforge-1.21.1-0.1.0.jar`

Build-verified with a direct `javac` pass against NeoForge 21.1.215 and Create 6.0.8; not run
in-game yet.
