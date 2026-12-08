# Mystical Agradditions adapter

Target: `mysticalagradditions` 8.x, NeoForge 1.21.1. Built against 8.0.10 (ATM10 5.4).

Mystical Agradditions adds crops, tiers and infused farmland but no machines in 8.0.x.

## Controls

| Control | Kind | Notes |
| --- | --- | --- |
| `mysticalagradditions.farmland.status` | indicator | tier, moisture, fertility, block id |
| `mysticalagradditions.crop.status` | indicator | crop id, tier, age, mature, soil, seed, essence, crux |
| `mysticalagradditions.crop.harvest` | button (destructive) | breaks a mature crop with normal drops |

Crops are claimed only when the crop registry namespace is `mysticalagradditions`; Mystical
Agriculture crops belong to the `mysticalagriculture` adapter.

## Deliberately unsupported

- No machines exist in this mod version, so no machine input/output controls are exposed.
- Item movement and auto-replant are GUI/player actions; the harvest control only performs a
  normal block break.
- Requests for unknown GUI-only controls return `GUI_UNSUPPORTED`.
