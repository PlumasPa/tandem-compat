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
| `sophisticatedstorage.lock` | toggle | storage contents lock (`ILockable`) |
| `sophisticatedstorage.controller.storages` | indicator | connected storage count |
| `sophisticatedstorage.controller.linked` | indicator | linked block count |
| `sophisticatedstorage.upgrade.<slot>.enabled` | toggle | enable/disable an upgrade |
| `sophisticatedstorage.upgrade.<slot>.filter.<n>` | text | contents filter slot (`add` / `clear`) |
| `sophisticatedstorage.hopper.<slot>.pull.<side>` | toggle | hopper pulls from that side |
| `sophisticatedstorage.hopper.<slot>.push.<side>` | toggle | hopper pushes to that side |
| `sophisticatedstorage.hopper.<slot>.input_filter.<n>` | text | hopper input filter |
| `sophisticatedstorage.hopper.<slot>.output_filter.<n>` | text | hopper output filter |

Filter values accept an item id (`minecraft:iron_ingot`) and an optional `amount`; `action=clear`
or an empty value clears the slot.

## Limits

- 1.5.16 exposes no public storage/controller priority setting, so no priority control is
  invented.
- Only server-side public API is used: `ILockable`, `IStorageWrapper`, `UpgradeHandler`,
  `IContentsFilteredUpgrade` and `HopperUpgradeWrapper`.
- No NBT write, no client packet, no `Screen` click, no target/API classes bundled.

Build-verified only; in-game smoke testing is pending.
