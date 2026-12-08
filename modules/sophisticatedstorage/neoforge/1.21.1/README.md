# Tandem Compat — Sophisticated Storage (NeoForge 1.21.1)

Adapter module for **Sophisticated Storage 1.21.1-1.5.16.x** (ATM10 5.4 ships
`1.21.1-1.5.16.1369`). The target range is `[1.5,1.6)`; 1.6.x needs a fresh API review and a
separate module version bump.

## Build

Put the compile-only jars in `libs/` (git-ignored):

```
libs/sophisticatedstorage-1.21.1-1.5.16.1369.jar
libs/sophisticatedcore-1.21.1-1.3.89.1239.jar
```

Then:

```bash
./gradlew :modules:sophisticatedstorage:neoforge:1.21.1:build
```

Output: `build/libs/tandem-compat-sophisticatedstorage-neoforge-1.21.1-0.1.0.jar`.

## Controls

| Control id | Kind | Meaning |
| --- | --- | --- |
| `sophisticatedstorage.lock` | toggle | storage/controller contents lock (`ILockable`) |
| `sophisticatedstorage.controller.storages` | indicator | connected storage count (plus positions) |
| `sophisticatedstorage.controller.linked` | indicator | linked block count (plus positions) |
| `sophisticatedstorage.controller.slots` | indicator | controller storage slot total |
| `sophisticatedstorage.controller.storage.<n>` | indicator | per-storage position and slot count |
| `sophisticatedstorage.upgrade.<slot>.enabled` | toggle | enable/disable an upgrade |
| `sophisticatedstorage.upgrade.<slot>.filter.<n>` | text | contents filter slot (`add` / `clear`) |
| `sophisticatedstorage.hopper.<slot>.pull.<side>` | toggle | hopper pulls from that side |
| `sophisticatedstorage.hopper.<slot>.push.<side>` | toggle | hopper pushes to that side |
| `sophisticatedstorage.hopper.<slot>.input_filter.<n>` | text | hopper input filter |
| `sophisticatedstorage.hopper.<slot>.output_filter.<n>` | text | hopper output filter |

Filter values accept an item id (`minecraft:iron_ingot`) and an optional `amount`; `action=clear`
or an empty value clears the slot.

## Menu-less controller access

Sophisticated Storage 1.5.16 has no `ControllerContainer`/`ControllerScreen`: opening a
`sophisticatedstorage:controller` never produces a menu. Tandem core therefore supports a
menu-less block-entity session:

```json
{"name":"gui_snapshot","arguments":{"pos":{"x":219,"y":150,"z":210}}}
{"name":"gui_act","arguments":{"pos":{"x":219,"y":150,"z":210},
  "control":"sophisticatedstorage.lock","value":"true"}}
```

`gui_snapshot {pos}` registers the read/write session from the block entity; `gui_act` can omit
`pos` afterwards while that session is active. The provider reads only public APIs
(`getStoragePositions`, `getLinkedBlocks`, `getSlots`, `ILockable`). `container_open` still reports
`MENU_NOT_OPEN` for the controller because there is no menu; use `gui_snapshot {pos}` instead.
All invocations stay on the server thread and pass the adapter's distance/permission guard.

## Limits

- 1.5.16 exposes no public storage/controller priority setting, so no priority control is
  invented (`controller.getStoragePositions`/`getLinkedBlocks` have no priority field).
- Only server-side public API is used: `ILockable`, `IStorageWrapper`, `UpgradeHandler`,
  `IContentsFilteredUpgrade`, `HopperUpgradeWrapper` and
  `ControllerBlockEntity`/`ControllerBlockEntityBase` getters.
- No NBT write, no client packet, no `Screen` click, no target/API classes bundled.

Build-verified only; in-game smoke testing is pending.
