# Tandem Compat - Storage Drawers (Forge 1.21.1)

Server-side adapter for **Storage Drawers 13.11.4** (Forge 1.21.1). Target range `[13.11,14)`.

## Build

Put `StorageDrawers-forge-1.21.1-13.11.4.jar` in `libs/` (git-ignored), then:

```bash
./gradlew :modules:storagedrawers:forge:1.21.1:reobfJar
```

Output: `build/libs/tandem-compat-storagedrawers-forge-1.21.1-0.1.0.jar`.

## Controls

| Control id | Kind | Meaning |
| --- | --- | --- |
| `storagedrawers.lock.empty` | toggle | lock empty drawer slots |
| `storagedrawers.lock.populated` | toggle | lock populated drawer slots |
| `storagedrawers.priority` | slider | insertion priority (-8..8) |
| `storagedrawers.void` | toggle | void excess items |
| `storagedrawers.seal` | toggle | seal the drawer |
| `storagedrawers.conceal` | toggle | conceal contents |
| `storagedrawers.show_quantity` | toggle | show item count |
| `storagedrawers.upgrade.add` | text field | insert an upgrade item by id |
| `storagedrawers.upgrade.remove` | slider | clear an upgrade slot (destructive) |
| `storagedrawers.extract` | text field | extract a stored item (destructive) |

## Safety

- Two-stage loading: `CompatMod`/`CompatGate` never import target classes; `CompatBootstrap`
  runs only after the Tandem API and target-version gates pass.
- `ServerGuard` requires the server thread, a live non-spectator actor in the same dimension,
  loaded chunks and interaction reach.
- Provider exceptions are isolated into namespaced failure codes.
- The target jar is `compileOnly`; no target mod or Tandem API classes are bundled.
- Production packaging goes through `reobfJar` with the 1.21.1 official-name identity map; see
  `docs/VERSION-MATRIX.md`.
