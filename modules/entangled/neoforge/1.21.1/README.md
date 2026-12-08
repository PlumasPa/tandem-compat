# Tandem Compat - Entangled (NeoForge 1.21.1)

Adapter module for **Entangled 1.3.20a** (ATM10 5.4). Target range `[1.3,1.4)`.

## Build

Put the compile-only target jar in `libs/` (git-ignored), then:

```bash
./gradlew :modules:entangled:neoforge:1.21.1:build
```

Output: `build/libs/tandem-compat-entangled-neoforge-1.21.1-0.1.0.jar`.

## Controls

| Control id | Kind | Meaning |
| --- | --- | --- |
| `entangled.bound` | indicator | binding present |
| `entangled.valid` | indicator | bound target currently valid/loaded |
| `entangled.target` | indicator | bound position, dimension and block id |
| `entangled.bind` | text field | bind to `x,y,z,dimension` (destructive: replaces target) |
| `entangled.unbind` | button | clear the binding (destructive) |

## Limits

Binding goes through `EntangledBlockEntity.bind/unbind`; the public `EntangledBlock.canBindTo` rule is checked first. No binder-item GUI and no raw NBT write.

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