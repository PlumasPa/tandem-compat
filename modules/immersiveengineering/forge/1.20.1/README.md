# tandem-compat-immersiveengineering (Forge 1.20.1)

Target: Immersive Engineering 10.2.x. Gate: `immersiveengineering` `[10.2,10.3)`.

## Compile inputs (`libs/`, compile-only, not committed)

- `ImmersiveEngineering-1.20.1-10.2.0-183.jar`

## Control surface

- `immersiveengineering.multiblock` — formed/master/part role and structure id.
- `immersiveengineering.redstone.enabled` — effective redstone state.
- `immersiveengineering.redstone.toggle` — invokes the screwdriver component click on a
  formed master; requires a screwdriver in the AI's main hand.
- `immersiveengineering.process.<n>` — `IProcessBE` progress ticks.
- `immersiveengineering.port.<side>.<item|fluid|energy>` — Forge capability ports.
- `immersiveengineering.items`, `.fluids`, `.energy`, `.energy_capacity` — totals.

## GUI_UNSUPPORTED

- **Forming or dismantling a multiblock.** Requires the in-world hammer interaction and a
  correctly placed structure; the adapter never fabricates a master.
- **Redstone toggle on an unformed structure.** Only a formed master owns the redstone
  component.
- **Editing machine side configuration.** IE 10.2 has no public per-side IO map.
