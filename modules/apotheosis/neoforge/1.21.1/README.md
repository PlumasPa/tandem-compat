# Tandem Compat - Apotheosis (NeoForge 1.21.1)

Adapter for **Apotheosis 8.4.x** (ATM10 5.4 ships `Apotheosis-1.21.1-8.4.1`). Target range `[8.4,9)`.

## Build

Put the compile-only jars in `libs/` (git-ignored):

```
libs/Apotheosis-1.21.1-8.4.1.jar
libs/Placebo-1.21.1-9.9.1.jar
libs/ApothicAttributes-1.21.1-2.9.0.jar
```

Then:

```bash
./gradlew :modules:apotheosis:neoforge:1.21.1:build
```

## Controls

| Control id | Kind | Meaning |
| --- | --- | --- |
| `apotheosis.augmenting.slot.<n>` | indicator | augmenting table inventory |
| `apotheosis.augmenting.main` | indicator | main item + affix count |
| `apotheosis.augmenting.upgrade.<i>` | button | upgrade affix `i` (menu open) |
| `apotheosis.augmenting.reroll.<i>` | button | reroll affix `i` (menu open) |
| `apotheosis.reforging.slot.<n>` | indicator | reforging table inventory |
| `apotheosis.reforging.rarity|materials|sigils` | indicator | live reforging state |
| `apotheosis.salvaging.slot.<n>` | indicator | salvaging table inventory |
| `apotheosis.salvaging.salvage_all` | button | salvage all inputs (menu open) |
| `apotheosis.gemcutting.ready` | indicator | all four gem-cutting inputs valid |
| `apotheosis.gemcutting.cut` | button | cut a gem (menu open) |

## Limits

- Augmenting, salvaging and gem-cutting actions use
  `AbstractContainerMenu#clickMenuButton`; the matching menu must be open, otherwise the adapter
  returns `MENU_NOT_OPEN`.
- Reforging is triggered by taking the result slot, which is a slot interaction rather than a menu
  button. The adapter exposes the live rarity/material/sigil state but does not fake a result-slot
  click.
- Inventory rows are read-only; the adapter does not bypass table validation by writing items.
- No NBT writes, no `Screen` clicks, no target classes bundled.
