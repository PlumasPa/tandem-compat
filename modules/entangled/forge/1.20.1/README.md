# tandem-compat-entangled (Forge 1.20.1)

Target: Entangled 1.3.21a. Gate: `entangled` `[1.3,1.4)`.

## Compile inputs (`libs/`, compile-only, not committed)

- `entangled-1.3.21a-forge-mc1.20.4.jar`
- `supermartijn642corelib-1.1.27-forge-mc1.20.1.jar`

Runtime dependencies: SuperMartijn642's Core Lib, SuperMartijn642's Config Lib.

## Control surface

`EntangledBlockEntity` stores the binding directly.

- `entangled.target` — bind to `x,y,z` (`bind`); clearing the value unbinds.
- `entangled.dimension` — dimension id used with the target (defaults to the caller's dimension).
- `entangled.unbind` — clear the binding.
- `entangled.bound` — read-only bound/valid state.
- `entangled.bound_state` — read-only bound block state.

## GUI_UNSUPPORTED

The entangled block has no GUI. Every player-facing operation (bind/unbind) is already reachable
through the public `bind` / `unbind` methods, so this adapter has no `GUI_UNSUPPORTED` entry.

- The block's mirrored render/entity is recreated by `update()`; the adapter does not expose a
  manual "refresh" control because `update()` is already called after every binding change.
