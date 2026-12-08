# Tandem Compat — Sophisticated Backpacks (NeoForge 1.21.1)

Adapter module for **Sophisticated Backpacks 1.21.1-3.25.14.x** (ATM10 5.4 ships
`1.21.1-3.25.14.1410`). Target range `[3.25,3.26)`.

## Build

Put the compile-only jars in `libs/` (git-ignored):

```
libs/sophisticatedbackpacks-1.21.1-3.25.14.1410.jar
libs/sophisticatedcore-1.21.1-1.3.89.1239.jar
```

Then:

```bash
./gradlew :modules:sophisticatedbackpacks:neoforge:1.21.1:build
```

Output: `build/libs/tandem-compat-sophisticatedbackpacks-neoforge-1.21.1-0.1.0.jar`.

## Controls

| Control id | Kind | Meaning |
| --- | --- | --- |
| `sophisticatedbackpacks.upgrades.state` | indicator | upgrade capacity/installed/state (always present) |
| `sophisticatedbackpacks.upgrade.<slot>.item` | indicator | item in every upgrade slot, including empty |
| `sophisticatedbackpacks.upgrade.<slot>.enabled` | toggle | upgrade toggle (pickup, magnet, ...) |
| `sophisticatedbackpacks.upgrade.<slot>.filter.<n>` | text | contents filter (`add` / `clear`) |
| `sophisticatedbackpacks.battery.<slot>.energy` | indicator | battery charge in FE |

Both placed `BackpackBlockEntity` blocks and an open `BackpackContainer` item menu are supported;
the adapter reads the same public `IBackpackWrapper` in either case. An empty backpack therefore
still exposes `upgrades.state` plus one `upgrade.<slot>.item` indicator per upgrade slot.

## Upgrade slots and menu-less access

`UpgradeHandler` (public `getSlots`, `getStackInSlot`, `getSlotWrappers`) is readable on the
server, so no menu is required for the read-only list or for toggling an installed upgrade:

```json
{"name":"gui_snapshot","arguments":{"pos":{"x":217,"y":150,"z":210}}}
{"name":"gui_act","arguments":{"control":"sophisticatedbackpacks.upgrade.0.enabled","value":"false"}}
```

`StorageContainerMenuBase.addUpgradeSlots()` adds server-side upgrade slots only when
`UpgradeHandler.getSlots() > 0`. A backpack block placed with `/setblock` has no contents data;
`IBackpackWrapper.getUpgradeHandler()` then returns the Noop handler with 0 slots, so the menu has
only player slots and no upgrade slots. The adapter reports this honestly as
`sophisticatedbackpacks.upgrades.state` with `status=GUI_UNSUPPORTED` and
`reason="...0 slots..."`; it does not write NBT or invent slots. To test an upgrade, place a real
backpack item (which carries contents UUID) and pre-install the upgrade, or use that item's menu.

## Limits

- Charging is done by the battery upgrade's own tick. The adapter exposes the toggle and the live
  charge; it does not create FE.
- Filters on an item backpack require the backpack menu to be open; a placed backpack can be
  controlled from its block entity.
- Moving an upgrade item into an empty slot is intentionally not exposed: the adapter only lists
  and toggles. Use the backpack menu (`gui_click_slot` / `QUICK_MOVE`) when the upgrade slot is
  part of the server menu; otherwise pre-install the upgrade before placing the backpack.
- No NBT write, no client packet, no `Screen` click, no target/API classes bundled.

Build-verified only; in-game smoke testing is pending.
