# tandem-compat-justdirethings (Forge 1.20.1)

Target: Just Dire Things 1.1.12. Gate: `justdirethings` `[1.0,2.0)`.

## Compile inputs (`libs/`, compile-only, not committed)

- `justdirethings-1.1.12.jar`

## Control surface

The machine hierarchy is interface based, so one provider covers every JDT machine.

- `justdirethings.tick_speed` — operation interval (1..1200).
- `justdirethings.direction` — machine facing (`Direction` ordinal).
- `justdirethings.area.radius_x` / `radius_y` / `radius_z` — area radius (0..5).
- `justdirethings.area.offset_x` / `offset_y` / `offset_z` — area offset (-9..9).
- `justdirethings.redstone` — `IGNORED`, `LOW`, `HIGH`, `PULSE`.
- `justdirethings.filter.allowlist` — filter allowlist/denylist.
- `justdirethings.filter.compare_nbt` — NBT-sensitive filtering.
- `justdirethings.filter.slot.<n>` — filter slot item id (9 slots).

Only machines that implement `AreaAffectingBE`, `RedstoneControlledBE` or `FilterableBE` expose
the matching controls; others show the base machine controls only.

## GUI_UNSUPPORTED

- **Show area / show particles.** `AreaAffectingData.renderArea` and
  `ItemCollectorBE.showParticles` are client render flags with no server gameplay effect.
- **Block-item filter.** `FilterData.blockItemFilter` is a container-side index used by the GUI
  to switch filter modes and is not applied by the tick loop on its own.
- **Clicker/sensor action scripting.** Those are configured through item components and
  container widgets, not through a public block-entity setter.
