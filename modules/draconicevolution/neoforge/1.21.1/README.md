# Tandem Compat - Draconic Evolution (NeoForge 1.21.1)

Adapter for **Draconic Evolution 3.1.x** (ATM10 5.4 ships `Draconic-Evolution-1.21.1-3.1.4.630`).
Target range `[3.1,4)`.

## Build

Put the compile-only jars in `libs/` (git-ignored):

```
libs/Draconic-Evolution-1.21.1-3.1.4.630.jar
libs/BrandonsCore-1.21.1-3.2.1.309.jar
libs/CodeChickenLib-1.21.1-4.6.1.526.jar
```

Then:

```bash
./gradlew :modules:draconicevolution:neoforge:1.21.1:build
```

## Controls

| Control id | Kind | Meaning |
| --- | --- | --- |
| `draconicevolution.generator.mode` | dropdown | ECO_PLUS / ECO / NORMAL / PERFORMANCE / PERFORMANCE_PLUS |
| `draconicevolution.generator.active|fuel|production` | indicator | generator state |
| `draconicevolution.grinder.aoe` | text | grinder area of effect (0..max) |
| `draconicevolution.grinder.collect_items|collect_xp|show_aoe` | toggle | grinder options |
| `draconicevolution.energycore.active` | toggle | activate/deactivate the core |
| `draconicevolution.energycore.tier|fill|structure` | indicator | core state |
| `draconicevolution.fusion.state|crafting|progress` | indicator | fusion state |
| `draconicevolution.fusion.craft` / `.cancel` | button | start/cancel a fusion craft (destructive) |
| `draconicevolution.reactor.state|temperature|shield|saturation` | indicator | reactor telemetry |
| `draconicevolution.reactor.charge|activate|shutdown` | button | reactor control (destructive) |
| `draconicevolution.reactor.failsafe` | toggle | reactor fail-safe |
| `draconicevolution.pylon.mode` | dropdown | INPUT / OUTPUT |
| `draconicevolution.pylon.structure` | indicator | pylon structure |
| `draconicevolution.flowgate.min|max|override|override_value|flow` | text/toggle/indicator | flow gate rates |
| `draconicevolution.chest.feed_mode|smelt_progress` | dropdown/indicator | draconium chest smelting |
| `draconicevolution.transfuser.balanced` | toggle | balanced item I/O |
| `<family>.energy.stored|capacity` | indicator | OP storage (generator, grinder, core, pylon, chest, transfuser) |

## Limits

- Energy is **read-only**: the adapter reports OP stored/capacity but does not inject or extract
  energy directly.
- Reactor/fusion actions are destructive and execute the same public methods as the GUI remote.
- The disenchanter has no public server-side settings API in 3.1.4; it is reported as
  `GUI_UNSUPPORTED` rather than driven through NBT or client packets.
- No NBT writes, no `Screen` clicks, no target classes bundled.
