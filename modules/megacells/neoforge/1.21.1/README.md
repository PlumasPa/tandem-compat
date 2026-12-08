# Tandem Compat - MEGA Cells (NeoForge 1.21.1)

Adapter module for **MEGA Cells 4.10.1** (ATM10 5.4). Target range `[4.10,5)`.

## Build

Put the compile-only target jar in `libs/` (git-ignored), then:

```bash
./gradlew :modules:megacells:neoforge:1.21.1:build
```

Output: `build/libs/tandem-compat-megacells-neoforge-1.21.1-0.1.0.jar`.

## Controls

| Control id | Kind | Meaning |
| --- | --- | --- |
| `megacells.celldock.<side>.priority` | slider | Cell Dock storage priority |
| `megacells.celldock.<side>.cells` | indicator | cell slot count |
| `megacells.celldock.<side>.status.<n>` | indicator | cell item id + public `CellState` |

## Limits

Only AE2 cable parts are targeted: the adapter walks `IPartHost` sides and requires a public `CellDockPart`. Cell contents are not touched; only the dock priority changes.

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