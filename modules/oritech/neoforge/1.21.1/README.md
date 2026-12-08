# Tandem Compat - Oritech (NeoForge 1.21.1)

Adapter for **Oritech 0.19.x** (ATM10 5.4 ships `oritech-neoforge-1.21.1-0.19.6`).
Target range `[0.19,0.20)`.

## Build

Put the compile-only jars in `libs/` (git-ignored):

```
libs/oritech-neoforge-1.21.1-0.19.6.jar
libs/architectury-13.0.8-neoforge.jar
libs/athena-neoforge-1.21-4.0.2.jar
libs/owo-lib-neoforge-0.12.15.5-beta.1+1.21.jar
libs/geckolib-neoforge-1.21.1-4.8.2.jar
```

Then:

```bash
./gradlew :modules:oritech:neoforge:1.21.1:build
```

## Controls

| Control id | Kind | Meaning |
| --- | --- | --- |
| `oritech.energy.stored|capacity` | indicator | machine FE buffer |
| `oritech.progress` | indicator | 0.0-1.0 work progress |
| `oritech.active` | indicator | actively working |
| `oritech.input_mode` | dropdown | FILL_LEFT_TO_RIGHT / FILL_EVENLY / SIDED |
| `oritech.redstone_signal` / `.redstone_effect` | indicator | redstone telemetry |
| `oritech.slot.<n>` | indicator | displayed inventory |

## Limits

- The input mode is changed by calling the public `cycleInputMode()` until the requested value is
  reached; Oritech 0.19.6 exposes no direct setter. Energy-storage blocks expose the mode as
  read-only because they have no cycle method.
- Inventories are read-only; machine input/output routing is left to Oritech.
- No NBT writes, no `Screen` clicks, no target classes bundled.
