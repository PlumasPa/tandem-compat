# Tandem Compat - Entangled (Forge 1.21.1)

Server-side adapter for **Entangled 1.3.21a** (Forge 1.21.1). Target range `[1.3,1.4)`.

## Build

Put these Forge jars in `libs/` (git-ignored), then:

```
entangled-1.3.21a-forge-mc1.21.jar
supermartijn642corelib-1.1.27-forge-mc1.21.jar
supermartijn642configlib-1.1.8-forge-mc1.21.jar
```

```bash
./gradlew :modules:entangled:forge:1.21.1:reobfJar
```

Output: `build/libs/tandem-compat-entangled-forge-1.21.1-0.1.0.jar`.

## Controls

| Control id | Kind | Meaning |
| --- | --- | --- |
| `entangled.bound` | indicator | binding present |
| `entangled.valid` | indicator | bound target currently valid/loaded |
| `entangled.target` | indicator | bound position, dimension and block id |
| `entangled.bind` | text field | bind to `x,y,z,dimension` (destructive: replaces target) |
| `entangled.unbind` | button | clear the binding (destructive) |

## Safety

- Binding goes through `EntangledBlockEntity.bind/unbind`; the public `EntangledBlock.canBindTo`
  rule is checked first. No binder-item GUI and no raw NBT write.
- Two-stage loading: `CompatMod`/`CompatGate` never import target classes; `CompatBootstrap`
  runs only after the Tandem API and target-version gates pass.
- `ServerGuard` requires the server thread, a live non-spectator actor in the same dimension,
  loaded chunks and interaction reach.
- Provider exceptions are isolated into namespaced failure codes.
- The target jars are `compileOnly`; no target mod or Tandem API classes are bundled.
- Production packaging goes through `reobfJar` with the 1.21.1 official-name identity map; see
  `docs/VERSION-MATRIX.md`.
