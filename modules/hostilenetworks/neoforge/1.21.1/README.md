# Tandem Compat - Hostile Neural Networks (NeoForge 1.21.1)

Adapter for **Hostile Neural Networks 6.3.x** (ATM10 5.4 ships `HostileNeuralNetworks-1.21.1-6.3.0`).
Target range `[6.3,7)`.

## Build

Put the compile-only jars in `libs/` (git-ignored):

```
libs/HostileNeuralNetworks-1.21.1-6.3.0.jar
libs/Placebo-1.21.1-9.9.1.jar
```

Then:

```bash
./gradlew :modules:hostilenetworks:neoforge:1.21.1:build
```

## Controls

| Control id | Kind | Meaning |
| --- | --- | --- |
| `hostilenetworks.sim.energy.stored|capacity` | indicator | simulation chamber FE |
| `hostilenetworks.sim.runtime` | indicator | simulation runtime |
| `hostilenetworks.sim.prediction` | indicator | last prediction succeeded |
| `hostilenetworks.sim.fail_state` | indicator | blocking failure state |
| `hostilenetworks.sim.can_start` | indicator | whether a simulation can start |
| `hostilenetworks.sim.redstone` | dropdown | IGNORED / OFF_WHEN_POWERED / ON_WHEN_POWERED |
| `hostilenetworks.sim.slot.<n>` | indicator | simulation inventory |
| `hostilenetworks.lootfab.energy.stored|capacity` | indicator | loot fabricator FE |
| `hostilenetworks.lootfab.runtime` | indicator | fabricator runtime |
| `hostilenetworks.lootfab.selections` | indicator | configured model count |
| `hostilenetworks.lootfab.selection.<model>` | indicator | selected drop index |
| `hostilenetworks.lootfab.slot.<n>` | indicator | fabricator inventory |

## Limits

- Inventories are read-only. The redstone mode is the only writable machine setting.
- The Deep Learner is an item/Curios UI with no block entity; it is reported as
  `GUI_UNSUPPORTED` rather than reached through item NBT.
- No NBT writes, no `Screen` clicks, no target classes bundled.
