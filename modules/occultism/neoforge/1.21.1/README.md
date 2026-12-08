# Occultism adapter

Target: `occultism` 1.197.x, NeoForge 1.21.1. Built against 1.197.0 (ATM10 5.4).

## Controls

| Control | Kind | Notes |
| --- | --- | --- |
| `occultism.ritual.item` | indicator | item currently in the sacrificial bowl |
| `occultism.ritual.status` | indicator | active, recipe, tier, progress/duration, ingredients, sacrifice/item-use, caster |
| `occultism.ritual.activate` | button (destructive) | public `activate()` with the held activation item |
| `occultism.ritual.start` | button (destructive) | public `startRitual()` for a stored recipe |
| `occultism.ritual.stop` | button (destructive) | public `stopRitual(false)` |
| `occultism.storage.status` | indicator | item types, linked machines, sort settings |
| `occultism.storage.sort_type` | dropdown | `amount` / `name` / `mod` via public setter |
| `occultism.storage.sort_direction` | dropdown | `down` / `up` via public setter |
| `occultism.mineshaft.status` | indicator | mining time, rolls, redstone, input/output |
| `occultism.mineshaft.input` / `.output` | indicator | read-only slot snapshots |
| `occultism.crop.status` | indicator | crop, age/max, mature, soil, seed/produce |
| `occultism.crop.harvest` | button (destructive) | public `IReplantableCrops.onHarvest()` (replants) |

## Deliberately unsupported

- `ritual.activate` needs the correct activation item in the AI's main hand. The initial ritual
  setup (pentacle building, ingredient placement) is not synthesized.
- Spirit fire has no block entity/public server API; it is not claimed.
- Storage item insertion/extraction and deposit-order editing are GUI/network operations. Only
  the public sort settings and read-only status are exposed.
- Familiar settings, book-of-calling management and storage remote screens are not covered.
- GUI-only requests return `GUI_UNSUPPORTED`.
