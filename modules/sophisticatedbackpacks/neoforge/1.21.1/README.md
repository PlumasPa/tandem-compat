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
| `sophisticatedbackpacks.upgrade.<slot>.enabled` | toggle | upgrade toggle (pickup, magnet, ...) |
| `sophisticatedbackpacks.upgrade.<slot>.filter.<n>` | text | contents filter (`add` / `clear`) |
| `sophisticatedbackpacks.battery.<slot>.energy` | indicator | battery charge in FE |

Both placed `BackpackBlockEntity` blocks and an open `BackpackContainer` item menu are supported;
the adapter reads the same public `IBackpackWrapper` in either case.

## Limits

- Charging is done by the battery upgrade's own tick. The adapter exposes the toggle and the live
  charge; it does not create FE.
- Filters on an item backpack require the backpack menu to be open; a placed backpack can be
  controlled from its block entity.
- No NBT write, no client packet, no `Screen` click, no target/API classes bundled.

Build-verified only; in-game smoke testing is pending.
