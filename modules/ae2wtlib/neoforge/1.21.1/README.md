# Tandem Compat - AE2WTLib (NeoForge 1.21.1)

Adapter module for **AE2WTLib 19.3.0** (ATM10 5.4). Target range `[19.3,20)`.

## Build

Put the compile-only target jar in `libs/` (git-ignored), then:

```bash
./gradlew :modules:ae2wtlib:neoforge:1.21.1:build
```

Output: `build/libs/tandem-compat-ae2wtlib-neoforge-1.21.1-0.1.0.jar`.

## Controls

| Control id | Kind | Meaning |
| --- | --- | --- |
| `ae2wtlib.wireless.linked` | indicator | current grid link |
| `ae2wtlib.wireless.binding` | indicator | bound position/dimension |
| `ae2wtlib.wireless.bind` | text field | bind to `x,y,z,dimension` (destructive: replaces link) |
| `ae2wtlib.wireless.unbind` | button | clear the link (destructive) |
| `ae2wtlib.wireless.terminal` | indicator | current WUT terminal |
| `ae2wtlib.wireless.power` | indicator | AE energy buffer |
| `ae2wtlib.wireless.universal` | indicator | universal-terminal flag |

## Limits

Controls exist only while the AE2WTLib item menu is open. Binding uses AE2's public
`WirelessTerminalItem.LINKABLE_HANDLER`, the same handler the item registers. No NBT write, no
forged packet, no screen click.

**Reachability note:** Tandem core 0.x opens block menus (`container_open`, `gui_snapshot` with a
block position) and does not yet register item-menu sessions. Until the core supplies an
AE2WTLib item-menu `MachineContext`, this module stays inert and its controls are effectively
`GUI_UNSUPPORTED` on the current core path. The adapter itself is complete and needs no change
when core adds item-menu sessions.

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