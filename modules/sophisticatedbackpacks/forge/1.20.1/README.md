# tandem-compat-sophisticatedbackpacks (Forge 1.20.1)

Target: Sophisticated Backpacks 3.26.x. Gate: `sophisticatedbackpacks` `[3.26,3.27)`.

## Compile inputs (`libs/`, compile-only, not committed)

- `sophisticatedbackpacks-1.20.1-3.26.24.2275.jar`
- `sophisticatedcore-1.20.1-1.5.44.2519.jar`

Runtime dependency: Sophisticated Core 1.5.44+.

## Control surface

Backpacks are addressed as a placed `BackpackBlockEntity` or an open
`BackpackContainer` menu.

- `sophisticatedbackpacks.upgrades.state` — capacity/installed/status.
- `sophisticatedbackpacks.upgrade.<slot>.item` — read-only slot contents.
- `sophisticatedbackpacks.upgrade.<slot>.enabled` — toggle an upgrade.
- `sophisticatedbackpacks.upgrade.<slot>.filter.<n>` — contents filter.
- `sophisticatedbackpacks.battery.<slot>.energy` — battery charge.

## GUI_UNSUPPORTED

- **A backpack block placed with `setblock`.** It has no contents UUID, so the upgrade
  handler legitimately reports zero slots. `upgrades.state` reports
  `GUI_UNSUPPORTED` with reason `no contents data`; place a real backpack item instead.
- **Moving upgrade items / battery charging.** These are menu/inventory operations; the
  adapter does not write NBT.
