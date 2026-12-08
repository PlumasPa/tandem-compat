# Tandem Compat - AppliedFlux (NeoForge 1.21.1)

Adapter module for **AppliedFlux 2.1.3** (ATM10 5.4). Target range `[2.1,2.2)`.

## Build

Put the compile-only target jar in `libs/` (git-ignored), then:

```bash
./gradlew :modules:appflux:neoforge:1.21.1:build
```

Output: `build/libs/tandem-compat-appflux-neoforge-1.21.1-0.1.0.jar`.

## Controls

| Control id | Kind | Meaning |
| --- | --- | --- |
| `appflux.accessor.fast_mode` | toggle | flux accessor fast-transfer policy |
| `appflux.accessor.active` | indicator | grid connection state |
| `appflux.accessor.energy` | indicator | FE stored / max / percent |
| `appflux.accessor.energy_view` | indicator | whether the FE buffer is visible |

## Limits

The FE buffer is read-only. The adapter never calls `receiveEnergy`/`extractEnergy`, so it cannot create or void energy; the accessor distributes network energy itself.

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