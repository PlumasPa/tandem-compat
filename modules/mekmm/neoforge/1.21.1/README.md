# Tandem Compat - Mekanism MoreMachine (NeoForge 1.21.1)

Adapter for **Mekanism: MoreMachine 1.2.x** (ATM10 5.4 ships `mekmm-1.21.1-1.2.0`).
Target range `[1.2,1.3)`. Requires **Mekanism 10.7.x**; MekanismGenerators is intentionally out of
scope.

## Build

Put both compile-only jars in `libs/` (git-ignored):

```
libs/mekmm-1.21.1-1.2.0.jar
libs/Mekanism-1.21.1-10.7.17.83.jar
```

Then:

```bash
./gradlew :modules:mekmm:neoforge:1.21.1:build
```

Output: `build/libs/tandem-compat-mekmm-neoforge-1.21.1-0.1.0.jar`.

## Controls

| Control id | Kind | Meaning |
| --- | --- | --- |
| `mekmm.active` | indicator | machine active |
| `mekmm.facing` | indicator | machine facing |
| `mekmm.redstone` | dropdown | Mekanism redstone mode (`disabled`, `high`, `low`, `pulse`) |
| `mekmm.powered` | indicator | redstone powered |
| `mekmm.energy` / `.energy_capacity` | indicator | stored/capacity FE |
| `mekmm.fluid` / `.fluid_capacity` | indicator | stored/capacity mB |
| `mekmm.chemical` / `.chemical_capacity` | indicator | stored/capacity chemical |
| `mekmm.items` | indicator | filled inventory slots / total slots |
| `mekmm.config_needed` | indicator | large machine needs configuration |
| `mekmm.progress.<n>` | indicator | advanced factory per-process progress / ticks required |
| `mekmm.sorting` | toggle | advanced factory auto-sort |
| `mekmm.ticks_required` | indicator | ticks required per operation |
| `mekmm.operations_per_tick` | indicator | operations per tick |
| `mekmm.last_usage` | indicator | last FE/t usage |
| `mekmm.recipe_energy` | indicator | recipe energy requirement |
| `mekmm.factory_type` | indicator | advanced factory type |

## Limits

- Side IO, ejector and strict-input controls are **not duplicated** here. MoreMachine machines
  implement Mekanism's `ISideConfiguration`, so the standalone `mekanism` adapter (or another
  provider that understands that interface) covers them. This module adds the MoreMachine-specific
  controls only.
- MekanismGenerators is not part of this module. `MekanismTools`, `mekanismcovers`,
  `mekanisticrouters` and `Applied-Mekanistics` expose no machine side/IO GUI and are not adapted.
- Chemical/fluid/energy/inventory values are read-only; the adapter does not insert or extract.
- Build-verified only; in-game smoke testing is pending.
