# tandem-compat-powah (Forge 1.20.1)

Target: Powah 5.0.x. Gate: `powah` `[5.0,5.1)`.

## Compile inputs (`libs/`, compile-only, not committed)

- `Powah-5.0.11.jar`
- `architectury-9.2.14-forge.jar` (compile-only API dependency)

Runtime dependencies: Architectury API 9.x, Cloth Config 11.x.

## Control surface

- `powah.energy.stored` — stored/capacity/percent/transfer/tier.
- `powah.side.<side>` — `none/input/output/both` energy transfer.
- `powah.redstone` — `ignore/on/off`.
- `powah.generator.status` — generation/tier/burn state.
- `powah.reactor.gen_mode`, `.running`, `.built`, `.fuel`, `.coolant`, `.temperature`,
  `.production` — reactor state.
- `powah.ender.channel` — ender cell/gate channel.

## GUI_UNSUPPORTED

- **Inserting fuel/coolant or energizing items.** These are inventory operations with no
  public block-entity setter.
- **Reactor internal redstone/automation slots.** No public server-side mutator.
