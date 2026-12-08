# Tandem Compat - Create Aquatic Ambitions

Target: `create_aquatic_ambitions [2.0,3)` (ATM10 5.4 ships 2.0.2), NeoForge 1.21.1, Tandem API 1.0.0.

## Controls

| Control id | Kind | Intent |
| --- | --- | --- |
| `create_aquatic_ambitions.block`, `.kinetic.speed` | indicator | Block/speed telemetry |
| `create_aquatic_ambitions.filter.<behaviour>` / `.amount` / `.mode` | text/slider/dropdown | Any public filter on an addon block |
| `create_aquatic_ambitions.value.<behaviour>` | dropdown/text | Any public scroll value; the mechanical conduit entity selector is a `ScrollOptionBehaviour` and appears as a dropdown |
| `create_aquatic_ambitions.conduit.level` | indicator | Conduit power level from the block state |

## Not supported (`GUI_UNSUPPORTED`)

- Conduit fluid/potion insertion: fluid tank interaction, not a setting.
- Forcing the conduit power level: derived from fluid/awakening logic; only read back.
- Entity effect radius/target lists: no public configuration setter.

## Build

Copy `create_aquatic_ambitions-1.21.1-2.0.2.jar` and Create 6.0.8 into `libs/`. Build-verified
with direct `javac`; not run in-game yet.
