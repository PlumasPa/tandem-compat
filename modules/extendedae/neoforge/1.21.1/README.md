# Tandem Compat - ExtendedAE (NeoForge 1.21.1)

Adapter module for **ExtendedAE 2.2.25** (ATM10 5.4). Target range `[2.2,2.3)`.

## Build

Put the compile-only target jar in `libs/` (git-ignored), then:

```bash
./gradlew :modules:extendedae:neoforge:1.21.1:build
```

Output: `build/libs/tandem-compat-extendedae-neoforge-1.21.1-0.1.0.jar`.

## Controls

| Control id | Kind | Meaning |
| --- | --- | --- |
| `extendedae.wireless.frequency` | indicator | connector frequency |
| `extendedae.wireless.connected` / `.other` / `.power` | indicator | link state, peer, power draw |
| `extendedae.wireless.link` | text field | link at `frequency` (destructive: replaces link) |
| `extendedae.wireless.disconnect` | button | disconnect (destructive) |
| `extendedae.interface.page` | slider | extended interface config page |
| `extendedae.drive.priority` | slider | extended drive storage priority |
| `extendedae.drive.cells` / `.status.<n>` | indicator | cell count and public `CellState` |
| `extendedae.pattern_provider.priority` | slider | pattern-provider priority |
| `extendedae.pattern_provider.patterns` | indicator | pattern slot count |

## Limits

ExtendedAE pattern-search mode is a pattern access terminal menu setting, not a block setting, so it is not exposed. No GUI is opened and no packet is forged.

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