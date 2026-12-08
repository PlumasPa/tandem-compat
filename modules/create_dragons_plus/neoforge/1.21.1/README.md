# Tandem Compat - Create: Dragons Plus

Target: `create_dragons_plus [1.8,1.9)` (ATM10 5.4 ships 1.8.5), NeoForge 1.21.1, Tandem API 1.0.0.

## Controls

| Control id | Kind | Intent |
| --- | --- | --- |
| `create_dragons_plus.block`, `.kinetic.speed` | indicator | Block/speed telemetry |
| `create_dragons_plus.filter.<behaviour>` / `.amount` / `.mode` | text/slider/dropdown | Fluid hatch filter (`FluidHatchBlockEntity.filtering`) and any other public filter |
| `create_dragons_plus.value.<behaviour>` | text/dropdown | Any public scroll value |
| `create_dragons_plus.blaze.heat` | indicator | Blaze heat level, active and creative flags |

## Not supported (`GUI_UNSUPPORTED`)

- Blaze heat selection: derived from fuel/creative state; only read back.
- Fluid hatch tank contents: fluid capability interaction, not a setting.

## Build

Copy `create-dragons-plus-1.8.5.jar` and Create 6.0.8 into `libs/`. Build-verified with direct
`javac`; not run in-game yet.
