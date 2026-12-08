# Tandem Compat - Immersive Engineering (NeoForge 1.21.1)

Adapter for **Immersive Engineering 12.4.x** (ATM10 5.4 ships `ImmersiveEngineering-1.21.1-12.4.2-194`).
Target range `[12.4,13)`.

## Build

Put the compile-only jar in `libs/` (git-ignored):

```
libs/ImmersiveEngineering-1.21.1-12.4.2-194.jar
```

Then:

```bash
./gradlew :modules:immersiveengineering:neoforge:1.21.1:build
```

Output: `build/libs/tandem-compat-immersiveengineering-neoforge-1.21.1-0.1.0.jar`.

## Controls

| Control id | Kind | Meaning |
| --- | --- | --- |
| `immersiveengineering.multiblock` | indicator | `master` / `dummy` / `part`, structure id and position in the multiblock |
| `immersiveengineering.redstone.enabled` | indicator | effective redstone-control state |
| `immersiveengineering.redstone.toggle` | button | invert the multiblock redstone control; requires an IE screwdriver in the actor's main hand and a multiblock master |
| `immersiveengineering.process.<n>` | indicator | single-block `IProcessBE` process step/max |
| `immersiveengineering.port.<side>.item` | indicator | item capability present on that absolute side |
| `immersiveengineering.port.<side>.fluid` | indicator | fluid capability present on that absolute side |
| `immersiveengineering.port.<side>.energy` | indicator | energy capability present on that absolute side |
| `immersiveengineering.items` | indicator | filled item slots / total slots |
| `immersiveengineering.fluids` | indicator | stored fluid amount / capacity |
| `immersiveengineering.energy` | indicator | stored FE |
| `immersiveengineering.energy_capacity` | indicator | maximum FE |

The redstone toggle calls the public `ComponentInstance.click(...)` path used by the in-world
screwdriver interaction. It never forges a GUI packet and never writes NBT.

## Limits

- IE machines do not have a Mekanism-style arbitrary per-side IO map. Only capability presence is
  reported per side; there is no `side -> push/pull` control to invent.
- The redstone toggle requires the context block to be the multiblock **master** and the AI player to
  hold an item in `IETags.screwdrivers`; otherwise it returns `REQUIRES_TOOL` / `IE_NOT_MASTER`.
- `IProcessBE` progress is exposed for single-block machines. Multiblock process queues are not part
  of a common public state interface, so they are not guessed.
- Capability readouts are read-only; the adapter does not move items/fluids/energy itself.
- Build-verified only; in-game smoke testing is pending.
