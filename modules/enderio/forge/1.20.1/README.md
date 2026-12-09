# tandem-compat-enderio (Forge 1.20.1)

Target: Ender IO 6.2.x. Gate: `enderio` `[6.0,7.0)`.

## Compile inputs (`libs/`, compile-only, not committed)

- `EnderIO-1.20.1-6.2.18-beta-all.jar`

Pack note: EnderIO 6.x declares an optional Create `[1.20.1-0.6.0,)` dependency and
applies a Create-0.6 mixin. A 1.20.1 pack that also contains Create 0.5.1.j fails at
mod construction (`ClassMetadataNotFoundException: MountedItemStorage`). Run EnderIO
without Create, or use an EnderIO build that does not target Create 0.6.

## Control surface

- `enderio.side.<side>` — `none/push/pull/both/disabled` via `IIOConfig`.
- `enderio.redstone` — `ALWAYS_ACTIVE/ACTIVE_WITH_SIGNAL/ACTIVE_WITHOUT_SIGNAL/NEVER_ACTIVE`.
- `enderio.can_act` — machine may act (redstone/energy gating).
- `enderio.energy`, `.energy_capacity`, `.max_energy_use`.
- `enderio.capacitor.installed`, `.capacitor.item`.
- `enderio.inventory`, `.state`.
- `enderio.range` — machines with a configurable range.

## GUI_UNSUPPORTED

- **Inserting/removing a capacitor.** `tryItemInstall` needs an in-world item context; the
  adapter reports the installed capacitor but does not move items.
- **Soul binding and conduit facades.** GUI/menu-owned state with no public block mutator.
