# Tandem Compat - Industrial Foregoing (NeoForge 1.21.1)

Adapter for **Industrial Foregoing 3.6.x** (ATM10 5.4 ships `industrialforegoing-1.21-3.6.36`).
Target range `[3.6,4)`.

## Build

Put the compile-only jars in `libs/` (git-ignored):

```
libs/industrialforegoing-1.21-3.6.36.jar
libs/titanium-1.21-4.0.40.jar
```

Then:

```bash
./gradlew :modules:industrialforegoing:neoforge:1.21.1:build
```

## Controls

| Control id | Kind | Meaning |
| --- | --- | --- |
| `industrialforegoing.energy.stored|capacity` | indicator | FE buffer |
| `industrialforegoing.active|paused` | indicator | machine state |
| `industrialforegoing.redstone` | dropdown | IGNORE / NO_REDSTONE / WITH_REDSTONE / ONCE |
| `industrialforegoing.progress` | indicator | processing progress / max |
| `industrialforegoing.augments` / `.augment.<n>` | indicator | installed augments |
| `industrialforegoing.tank.<n>.fluid|amount|capacity` | indicator | machine tanks |
| `industrialforegoing.filter.<f>.mode` | toggle | whitelist/blacklist |
| `industrialforegoing.filter.<f>.slot.<s>` | text | item filter slot (`item=<id>` / `action=clear`) |

## Limits

- Energy, progress, augments and tanks are read-only. The adapter does not push items or fluids
  around machine inventories; it only edits the machine's explicit filter slots.
- Fluid filter slots (where a filter stores a `FluidStack` rather than an `ItemStack`) are skipped
  because Tandem's item-filter control schema has no fluid representation.
- No NBT writes, no `Screen` clicks, no target classes bundled.
