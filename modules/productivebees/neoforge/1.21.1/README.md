# Tandem Compat - Productive Bees (NeoForge 1.21.1)

Adapter for **Productive Bees 13.11.x** (ATM10 5.4 ships `productivebees-1.21.1-13.11.1`).
Target range `[13.11,14)`.

## Build

Put the compile-only jars in `libs/` (git-ignored):

```
libs/productivebees-1.21.1-13.11.1.jar
libs/productivelib-1.21.0-0.1.28.jar   # nested META-INF/jarjar jar from Productive Bees
```

Then:

```bash
./gradlew :modules:productivebees:neoforge:1.21.1:build
```

## Controls

| Control id | Kind | Meaning |
| --- | --- | --- |
| `productivebees.centrifuge.progress|max_progress|recipe` | indicator | centrifuge state |
| `productivebees.centrifuge.energy.stored|capacity` | indicator | powered centrifuge FE |
| `productivebees.centrifuge.upgrade.<n>` | indicator | installed upgrade |
| `productivebees.centrifuge.fluid|fluid_amount|fluid_capacity` | indicator | centrifuge tank |
| `productivebees.incubator.progress|max_progress|running|energy.*` | indicator | incubator state |
| `productivebees.incubator.upgrade.<n>` | indicator | installed upgrade |
| `productivebees.bottler.fluid|fluid_amount|fluid_capacity` | indicator | bottler tank |
| `productivebees.slot.<n>` | indicator | machine item slots |
| `productivebees.beehive.full|honey_level|max_honey` | indicator | advanced beehive state |

## Limits

- Machine inventories are read-only: moving items directly would bypass Productive Bees' own
  input/output rules.
- Only the public `getRecipeProgress`, `getCurrentRecipe`, `getUpgradeHandler`, `getItemHandler`,
  `getFluidHandler` and `getEnergyHandler` getters are used.
- No NBT writes, no `Screen` clicks, no target classes bundled.
