# Tandem Compat - PneumaticCraft: Repressurized (NeoForge 1.21.1)

Adapter for **PneumaticCraft: Repressurized 8.2.x** (ATM10 5.4 ships
`pneumaticcraft-repressurized-8.2.13+mc1.21.1`). Target range `[8.2,8.3)`.

## Build

Put the compile-only jar in `libs/` (git-ignored):

```
libs/pneumaticcraft-repressurized-8.2.13+mc1.21.1.jar
```

Then:

```bash
./gradlew :modules:pneumaticcraft:neoforge:1.21.1:build
```

Output: `build/libs/tandem-compat-pneumaticcraft-neoforge-1.21.1-0.1.0.jar`.

## Controls

| Control id | Kind | Meaning |
| --- | --- | --- |
| `pneumaticcraft.side.<configurator>.<side>` | text | side handler id for that absolute side (for example `none`, `item`, `fluid`, `energy`) |
| `pneumaticcraft.redstone` | dropdown | redstone mode id |
| `pneumaticcraft.redstone.power` | indicator | current redstone signal |
| `pneumaticcraft.redstone.running` | indicator | `RedstoneController.shouldRun()` |
| `pneumaticcraft.air.pressure` / `.air` / `.volume` / `.max_pressure` | indicator | air handler readouts |
| `pneumaticcraft.energy` / `.energy_capacity` | indicator | FE readouts |
| `pneumaticcraft.upgrade.count` | indicator | installed upgrade count |
| `pneumaticcraft.upgrade.<n>` | indicator | upgrade slot contents |

Side controls are mapped from the machine's `byIndex()` facing to the same `RelativeFace` rotation
matrix the side-configuration GUI uses.

## Limits

- `SideConfigurator` exposes only the current handler, not the full handler list. The adapter
  therefore accepts a handler id as text and cycles the real handler map until the requested id is
  reached. If the id is not registered it restores the original handler and returns
  `UNKNOWN_HANDLER`.
- An empty side value is rejected; there is no portable "unconnected" handler id.
- Upgrade slots, air and energy values are read-only.
- Build-verified only; in-game smoke testing is pending.
