# Tandem Compat - Create: Enchantment Industry

Target: `create_enchantment_industry [2.2,2.3)` (ATM10 5.4 ships 2.2.5b), NeoForge 1.21.1,
Tandem API 1.0.0.

## Controls

| Control id | Kind | Intent |
| --- | --- | --- |
| `create_enchantment_industry.block`, `.kinetic.speed` | indicator | Block/speed telemetry |
| `create_enchantment_industry.filter.<behaviour>` / `.amount` / `.mode` | text/slider/dropdown | Printer template filter (`PrinterBehaviour`) and experience hatch filter (`ExperienceHatchBehaviour`) |
| `create_enchantment_industry.value.<behaviour>` | text/dropdown | Any public scroll value |
| `create_enchantment_industry.printer.processing` | indicator | Printer processing ticks |
| `create_enchantment_industry.blaze.heat` | indicator | Blaze enchanter/forger heat, active and creative flags |
| `create_enchantment_industry.blaze.experience` | indicator | Normal and special experience stored |

## Not supported (`GUI_UNSUPPORTED`)

- Printer/forger/enchanter item insertion and extraction: inventory interactions, not settings.
- Heat selection: derived from fuel/creative state; only read back.
- Experience lantern rate: no public setter.
- Grindstone drain: speed is kinetic (read-only) and recipes are datapack-driven.

## Build

Copy `create-enchantment-industry-2.2.5b.jar`, `create-dragons-plus-1.8.5.jar` and Create 6.0.8
into `libs/`. Build-verified with direct `javac`; not run in-game yet.
