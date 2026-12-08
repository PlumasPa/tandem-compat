# Tandem Compat - Pipez (NeoForge 1.21.1)

Adapter module for **Pipez 1.21.1-1.2.19** (ATM10 5.4). Target range `[1.2,1.3)`.

## Build

Put the compile-only target jar in `libs/` (git-ignored), then:

```bash
./gradlew :modules:pipez:neoforge:1.21.1:build
```

Output: `build/libs/tandem-compat-pipez-neoforge-1.21.1-0.1.0.jar`.

## Controls

| Control id | Kind | Meaning |
| --- | --- | --- |
| `pipez.types` | indicator | item/fluid/energy channels present |
| `pipez.side.<side>.extract` | toggle | extract (output) from this side |
| `pipez.side.<side>.disconnect` | toggle | isolate this side |
| `pipez.side.<side>.connections` | indicator | connection count on the side |
| `pipez.type.<type>.<side>.filter_mode` | dropdown | `WHITELIST` / `BLACKLIST` (item, fluid) |
| `pipez.type.<type>.<side>.distribution` | dropdown | `NEAREST` / `FURTHEST` / `ROUND_ROBIN` / `RANDOM` |
| `pipez.type.<type>.<side>.redstone` | dropdown | `IGNORED` / `OFF_WHEN_POWERED` / `ON_WHEN_POWERED` / `ALWAYS_OFF` |
| `pipez.type.<type>.<side>.filters` | indicator | filter entry count |
| `pipez.type.<type>.<side>.upgrade` | indicator | installed upgrade name |
| `pipez.type.<type>.<side>.enabled` | indicator | side enabled for that channel |

## Limits

Filter entry contents are count-only: Pipez 1.2.19 has no stable public filter-entry setter, so the adapter does not forge filter tags. All settings are per side and channel; no GUI or packet is used.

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