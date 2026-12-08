# Tandem Compat - LaserIO (NeoForge 1.21.1)

Adapter module for **LaserIO 1.9.11** (ATM10 5.4). Target range `[1.9,1.10)`.

## Build

Put the compile-only target jar in `libs/` (git-ignored), then:

```bash
./gradlew :modules:laserio:neoforge:1.21.1:build
```

Output: `build/libs/tandem-compat-laserio-neoforge-1.21.1-0.1.0.jar`.

## Controls

| Control id | Kind | Meaning |
| --- | --- | --- |
| `laserio.connections` | indicator | connected node count |
| `laserio.side.<side>.cards` | indicator | card slot count on a side |
| `laserio.card.<side>.<slot>.type` | indicator | `ITEM` / `FLUID` / `ENERGY` / `REDSTONE` |
| `laserio.card.<side>.<slot>.transfer_mode` | dropdown | `INSERT` / `EXTRACT` / `STOCK` / `SENSOR` |
| `laserio.card.<side>.<slot>.channel` | slider | channel 0..127 |
| `laserio.card.<side>.<slot>.priority` | slider | card priority |
| `laserio.card.<side>.<slot>.sneaky` | slider | sneak side 0..6 |
| `laserio.card.<side>.<slot>.round_robin` | slider | round-robin mode |
| `laserio.card.<side>.<slot>.redstone_mode` | slider | redstone mode |
| `laserio.card.<side>.<slot>.extract_speed` | slider | extract speed |
| `laserio.card.<side>.<slot>.extract_amount` | slider | item/fluid/energy amount |
| `laserio.card.<side>.<slot>.regulate` / `.exact` | toggle | regulate / exact matching |
| `laserio.card.<side>.<slot>.strong` | toggle | strong redstone (redstone cards) |
| `laserio.card.<side>.<slot>.filter` | indicator | filter item identity |

## Limits

Filter entry editing is menu-only in 1.9.11; only the filter item identity is reported. Card settings are written through the public static card accessors, then the node card inventory is marked changed. No GUI or packet is used.

## Safety

- Two-stage loading: `CompatMod`/`CompatGate` never import target classes; `CompatBootstrap`
  runs only after the Tandem API and target-version gates pass.
- `ServerGuard` requires the server thread, a live non-spectator actor in the same dimension,
  the same open menu, and (for blocks) loaded chunks plus interaction reach.
- Provider exceptions are isolated and returned as namespaced failure codes; they never escape
  into Tandem core.
- The toml declares the optional target as `*` and `CompatMod.TARGET_VERSION_RANGE` enforces the
  precise line at runtime, because FML Maven ranges reject MC-prefixed pack versions.
- The target jar is `compileOnly`; no target mod or Tandem API classes are bundled.