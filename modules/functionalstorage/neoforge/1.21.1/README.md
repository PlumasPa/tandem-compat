# Tandem Compat - Functional Storage (NeoForge 1.21.1)

Adapter module for **Functional Storage 1.21.1-1.5.5** (ATM10 5.4). Target range `[1.5,1.6)`.

## Build

Put the compile-only target jar in `libs/` (git-ignored), then:

```bash
./gradlew :modules:functionalstorage:neoforge:1.21.1:build
```

Output: `build/libs/tandem-compat-functionalstorage-neoforge-1.21.1-0.1.0.jar`.

## Controls

| Control id | Kind | Meaning |
| --- | --- | --- |
| `functionalstorage.lock` | toggle | drawer/controller contents lock |
| `functionalstorage.option.<name>` | toggle/slider | `toggle_numbers`, `toggle_render`, `toggle_upgrades`, `indicator` |
| `functionalstorage.multiplier` | indicator | storage multiplier |
| `functionalstorage.void` / `.creative` | indicator | void / creative upgrade present |
| `functionalstorage.storage.slots` | indicator | drawer storage slot count |
| `functionalstorage.storage.<n>` | indicator | item id, amount and slot limit |
| `functionalstorage.storage.items` / `.total` | indicator | stored type count / summed amount |
| `functionalstorage.upgrade.storage.<n>` | indicator | storage upgrade slot contents |
| `functionalstorage.upgrade.utility.<n>` | indicator | utility upgrade slot contents |
| `functionalstorage.controller.connected` / `.extensions` / `.handlers` / `.slots` | indicator | controller link summary |
| `functionalstorage.controller.storage.<n>` | indicator | connected storage position |

## Limits

Functional Storage 1.5.5 has no public storage priority setting, so no priority control is published. Contents and upgrade slots are read-only; moving items stays on the normal menu path. No NBT is written and no GUI is clicked.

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