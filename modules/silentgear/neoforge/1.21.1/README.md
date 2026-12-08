# Tandem Compat - Silent Gear (NeoForge 1.21.1)

Adapter for **Silent Gear 4.0.x** (ATM10 5.4 ships `silent-gear-1.21.1-neoforge-4.0.30`).
Target range `[4.0,5)`.

## Build

Put the compile-only jars in `libs/` (git-ignored):

```
libs/silent-gear-1.21.1-neoforge-4.0.30.jar
libs/silent-lib-1.21.1-neoforge-10.5.1.jar
```

Then:

```bash
./gradlew :modules:silentgear:neoforge:1.21.1:build
```

## Controls

| Control id | Kind | Meaning |
| --- | --- | --- |
| `silentgear.machine` / `.size` | indicator | machine family and slot count |
| `silentgear.slot.<n>` | text | item slot, `item=<id>` or `action=clear` |
| `silentgear.alloymaker.inputs|output|hint` | indicator | alloy maker layout |
| `silentgear.charger.chargeable` | indicator | input can be charged |
| `silentgear.grader.gradeable|catalyst_tier` | indicator | grader input status |
| `silentgear.salvager.input` | indicator | salvage input |
| `silentgear.anvil.item` | indicator | stone anvil held item (read-only) |

## Limits

- Slot writes use the public `Container#setItem`/`canPlaceItem` API. Output slots reject insertion
  through the machine's own `canPlaceItem` check.
- Several 4.0.30 progress counters are package-private; they are not fabricated. The adapter
  reports machine class and slot contents instead.
- The stone anvil has no public item setter, so it is read-only.
- No NBT writes, no `Screen` clicks, no target classes bundled.
