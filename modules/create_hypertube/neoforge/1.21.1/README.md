# Tandem Compat - Create Hypertube

Target: `create_hypertube [0.3,0.4)` (ATM10 5.4 ships 0.3.0), NeoForge 1.21.1, Tandem API 1.0.0.

## Controls

| Control id | Kind | Intent |
| --- | --- | --- |
| `create_hypertube.block`, `.kinetic.speed` | indicator | Block/speed telemetry (tubes are kinetic block entities) |
| `create_hypertube.connected`, `.connection_available` | indicator | Public `TubeBlockEntity` connection state |
| `create_hypertube.connections` | indicator | Connection count on hypertube/accelerator/entrance blocks |
| `create_hypertube.clear_connections` | button | Clear every connection via public `clearConnection` |

The clear action is destructive (it removes travel links) and carries `destructive=true`.

## Not supported (`GUI_UNSUPPORTED`)

- Creating a tube connection: the public `setConnection` API needs an `IConnection` travel graph
  built by the wrench/client flow. The adapter does not fabricate links or bypass that flow.
- Tube/accelerator speed: kinetic network value, read-only.
- Smart tube attachments: public attachment objects exist but are placed by item interaction, not
  a machine setting.

## Build

Copy `create_hypertube-0.3.0-NEOFORGE.jar` and Create 6.0.8 into `libs/`. Build-verified with
direct `javac`; not run in-game yet.
