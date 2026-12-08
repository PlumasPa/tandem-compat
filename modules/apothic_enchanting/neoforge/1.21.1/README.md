# Tandem Compat - Apothic Enchanting (NeoForge 1.21.1)

Adapter for **Apothic Enchanting 1.5.x** (ATM10 5.4 ships `ApothicEnchanting-1.21.1-1.5.0`).
Target range `[1.5,1.6)`.

## Build

Put the compile-only jars in `libs/` (git-ignored):

```
libs/ApothicEnchanting-1.21.1-1.5.0.jar
libs/Placebo-1.21.1-9.9.1.jar
libs/ApothicAttributes-1.21.1-2.9.0.jar
```

Then:

```bash
./gradlew :modules:apothic_enchanting:neoforge:1.21.1:build
```

## Controls

| Control id | Kind | Meaning |
| --- | --- | --- |
| `apothic_enchanting.table.eterna` | indicator | Eterna at the table |
| `apothic_enchanting.table.quanta` | indicator | Quanta at the table |
| `apothic_enchanting.table.arcana` | indicator | Arcana at the table |
| `apothic_enchanting.table.clues` | indicator | bonus clue count |
| `apothic_enchanting.table.stable` | indicator | stable enchantment set |
| `apothic_enchanting.table.treasure` | indicator | treasure access |
| `apothic_enchanting.table.enchant.<0..2>` | button | apply an enchantment offer (menu open) |
| `apothic_enchanting.library.enchants` | indicator | stored enchantment types |
| `apothic_enchanting.library.points.<enchantment>` | indicator | stored points per enchantment |
| `apothic_enchanting.shelf.book.<n>` | indicator | filtering shelf contents |

## Limits

- Statistics are recomputed with the public `EnchantmentTableStats#gatherStats` API at the table
  position. The vanilla enchanting-table block has no block entity, so no NBT is read.
- Applying an offer requires the enchanting menu and consumes lapis/levels; it is destructive.
- Library extraction and deposit are not exposed because 1.5.0 only offers item-in-hand methods
  with no public menu-independent validation. They are reported as `GUI_UNSUPPORTED`.
- No NBT writes, no `Screen` clicks, no target classes bundled.
