# tandem-compat-mekanismgenerators (Forge 1.20.1)

Target: Mekanism Generators 10.4.x. Gate: `mekanismgenerators` `[10.4,10.5)`.

## Compile inputs (`libs/`, compile-only, not committed)

- `MekanismGenerators-1.20.1-10.4.16.80.jar`
- `Mekanism-1.20.1-10.4.16.80.jar`

Runtime dependency: Mekanism 10.4.16.

## Control surface

- `mekanismgenerators.fusion.burning`, `.injection_rate`, `.logic_mode`, `.status`.
- `mekanismgenerators.fission.active`, `.rate_limit`, `.logic_mode`, `.status`.
- `mekanismgenerators.turbine.dump_mode`, `.status`.
- `mekanismgenerators.generator.status` — heat/gas/bio/solar/wind generators.

## GUI_UNSUPPORTED

- **Fission control-rod insertion.** 10.4.x has no public server setter.
- **Turbine vent and intake-rate setters.** Only the dump mode is public.
- **Reactor fuel/coolant item movement.** Inventory operations; no public block mutator.
