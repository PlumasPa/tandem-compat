# Tandem Compat - Create Crafts & Additions

Target: `createaddition [1.5,1.6)` (ATM10 5.4 ships 1.5.9), NeoForge 1.21.1, Tandem API 1.0.0.

Generic Create-behaviour controls plus public Create Crafts & Additions APIs.

## Controls

| Control id | Kind | Intent |
| --- | --- | --- |
| `createaddition.block`, `createaddition.kinetic.speed` | indicator | Block and kinetic telemetry |
| `createaddition.filter.<behaviour>` / `.amount` / `.mode` | text/slider/dropdown | Any public filter behaviour on an addon block |
| `createaddition.value.<behaviour>` | text/dropdown | Any public scroll value on an addon block |
| `createaddition.electric_motor.rpm` | slider -256..256 | Electric motor target RPM via public `setRPM` |
| `createaddition.electric_motor.energy` | indicator | Energy demand and stress capacity |
| `createaddition.liquid_blaze_burner.heat` | indicator | Heat level, active fuel and burn time |
| `createaddition.digital_adapter.line` | indicator | Current display line |
| `createaddition.digital_adapter.text.<n>` | text | Server-side display text line |
| `createaddition.digital_adapter.clear` | button | Clear all display lines |
| `createaddition.digital_adapter.target_speed.<side>` | slider -256..256 | Public `setTargetSpeed` bridge |

`setRPM` is asynchronous (Create Crafts & Additions applies it on the next tick); the result
reports the requested value and the last observed RPM.

## Not supported (`GUI_UNSUPPORTED`)

- Rolling mill, alternator and Tesla coil have no server-side configuration knobs; their speed
  comes from the kinetic network and is exposed read-only.
- Liquid blaze burner fuel insertion and heat selection are item/fluid interactions, not settings.
- Digital adapter text is cosmetic; it is exposed because it has a public server-side API.

## Build

Copy `createaddition-1.5.9.jar` and Create 6.0.8 into `libs/`, then build
`:modules:createaddition:neoforge:1.21.1:build`. Build-verified with direct `javac`; not run
in-game yet.
