# Farmer's Delight adapter

Target: `farmersdelight` 1.2.x, NeoForge 1.21.1. Built against 1.2.9 (ATM10 5.4).

## Controls

| Control | Kind | Notes |
| --- | --- | --- |
| `farmersdelight.cooking_pot.status` | indicator | heated, meal/container, slot count |
| `farmersdelight.cooking_pot.slot.<n>` | indicator | ingredient/container/output/meal-display slot snapshot |
| `farmersdelight.skillet.status` | indicator | cooking, heated, stored item |
| `farmersdelight.skillet.item` | indicator | stored item/count |
| `farmersdelight.stove.status` | indicator | blocked above, next empty slot, slot count |
| `farmersdelight.stove.slot.<n>` | indicator | read-only slot snapshot |
| `farmersdelight.cutting_board.status` | indicator | stored item, carving flag, empty |
| `farmersdelight.cutting_board.item` | indicator | stored item/count |
| `farmersdelight.basket.status` | indicator | slots, cooldown state |
| `farmersdelight.basket.slot.<n>` | indicator | read-only slot snapshot |

## Deliberately unsupported

- Cooking is automatic when the block is heated. There is no public "start cooking" API; the
  adapter does not click the GUI.
- Item insertion/extraction, serving, and cutting-board tool actions are menu-only. Requests for
  those controls return `GUI_UNSUPPORTED`.
- No NBT is read or written; all values come from public block-entity getters.
