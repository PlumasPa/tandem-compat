# tandem-compat-mysticalagriculture (Forge 1.20.1)

Target: Mystical Agriculture 7.0.x. Gate: `mysticalagriculture` `[7.0,7.1)`.

## Compile inputs (`libs/`, compile-only, not committed)

- `MysticalAgriculture-1.20.1-7.0.24.jar`
- `Cucumber-1.20.1-7.0.16.jar`

Runtime dependency: Cucumber 7.0.5+.

## Control surface

- `mysticalagriculture.machine.status`, `.machine.progress`, `.machine.fuel`,
  `.machine.energy`, `.machine.slot.<n>` — Reprocessor, Soul Extractor and Soulium
  Spawner telemetry.
- `mysticalagriculture.altar.status`, `.altar.pedestals`, `.altar.activate`,
  `.altar.slot.<n>` — infusion altar and the public `activate()` call.
- `mysticalagriculture.pedestal.*`, `.vessel.*` — read-only inventory snapshots.
- `mysticalagriculture.crop.status`, `.crop.harvest` — crop tier/soil/age and a normal
  loot harvest.

## GUI_UNSUPPORTED

- **Essence furnace cooking progress and burn ticks.** It extends vanilla
  `AbstractFurnaceBlockEntity`; 7.0.x exposes items and the active recipe but not the
  progress counters. Reported as `gui_unsupported=cooking_progress,fuel`.
- **Side configuration.** Mystical Agriculture machines have no public per-side API.
- **Automatic replanting after harvest.** The adapter breaks the mature crop only.
