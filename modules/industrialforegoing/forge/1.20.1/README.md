# tandem-compat-industrialforegoing (Forge 1.20.1)

Target: Industrial Foregoing 3.5.28. Gate: `industrialforegoing` `[3.5,3.6)`.

## Compile inputs (`libs/`, compile-only, not committed)

- `industrial-foregoing-1.20.1-3.5.28.jar`
- `titanium-1.20.1-3.8.37.jar`

## Control surface

Every IF machine extends `IndustrialMachineTile`, which exposes a Titanium `RedstoneManager`.

- `industrialforegoing.redstone` — `IGNORE`, `NO_REDSTONE`, `WITH_REDSTONE`, `ONCE`.
- `industrialforegoing.redstone_state` — read-only input state (`lastRedstoneState`,
  `shouldWork`).

## GUI_UNSUPPORTED

- **Per-side input/output configuration.** The side buttons are handled by the machine container;
  `IndustrialMachineTile` keeps no public per-side setter (the `IMachineSettings` contract only has
  `loadSettings` / `saveSettings`).
- **Range addon values.** Range is read from the installed addon stack by the GUI
  (`IRangeSettingPlugin`); the tile has no range field/setter in 3.5.28.
- **Pause / progress.** `ProgressBarComponent` is a GUI-facing Titanium component; machine work is
  derived from `shouldWork()` and cannot be paused through a public tile method.
- **Conveyor / transporter filters.** They are item components read while the transporter block
  entity ticks; no server-side setter is exposed.
