# Tandem Compat - Mystical Agriculture (NeoForge 1.21.1)

Adapter for **Mystical Agriculture 8.0.x** (ATM10 5.4 ships `MysticalAgriculture-1.21.1-8.0.20`).
Target range `[8.0,9)`.

## Build

Put the compile-only jars in `libs/` (git-ignored):

```
libs/MysticalAgriculture-1.21.1-8.0.20.jar
libs/Cucumber-1.21.1-8.0.15.jar
```

Then:

```bash
./gradlew :modules:mysticalagriculture:neoforge:1.21.1:build
```

## Controls

| Control id | Kind | Meaning |
| --- | --- | --- |
| `mysticalagriculture.reprocessor.*` | indicator | progress, operation time, fuel, energy |
| `mysticalagriculture.essencefurnace.*` | indicator | progress, operation time, fuel, energy |
| `mysticalagriculture.harvester.*` | indicator | progress, operation time, fuel, energy |
| `mysticalagriculture.soulextractor.*` | indicator | progress, operation time, fuel, energy |
| `mysticalagriculture.*.slot.<n>` | indicator | machine inventory |
| `mysticalagriculture.*.upgrade.<n>` | indicator | installed machine upgrades |
| `mysticalagriculture.infusion.active|pedestals` | indicator | infusion altar state |
| `mysticalagriculture.infusion.activate` | button | start an idle infusion (destructive) |
| `mysticalagriculture.awakening.active|pedestals|essence.<n>` | indicator | awakening altar state |
| `mysticalagriculture.awakening.activate` | button | start an idle awakening (destructive) |
| `mysticalagriculture.enchanter.slot.<n>` | indicator | enchanter inventory |
| `mysticalagriculture.tinkeringtable.slot.<n>` | indicator | tinkering table inventory |

## Limits

- Processing inventories are read-only; the adapter does not bypass Cucumber's input/output slots.
- Altar activation calls the public `activate()` method and is marked destructive because it
  consumes altar/pedestal inputs.
- No NBT writes, no `Screen` clicks, no target classes bundled.
