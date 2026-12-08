# Logistics / storage batch (NeoForge 1.21.1)

Branch: `feat/all-logistics`. Target pack: ATM10 5.4 (`neoForge 21.1.215`, MC 1.21.1).
All adapters use two-stage loading, a target-version gate, `ServerGuard`, and isolated
provider calls. Target jars are `compileOnly`; no target mod or Tandem API classes are bundled.

## Shipped modules

| Module | Target (ATM10 jar) | Control families |
| --- | --- | --- |
| `modules/functionalstorage` | 1.21.1-1.5.5 | drawer lock/options, contents + limits, upgrade slots, controller links |
| `modules/pipez` | 1.21.1-1.2.19 | per-side extract/disconnect, filter mode, distribution, redstone, upgrade status |
| `modules/laserio` | 1.9.11 | node card transfer mode, channel, priority, sneaky side, amounts, regulate/exact/strong |
| `modules/entangled` | 1.3.20a | binding state, bind, unbind |
| `modules/appflux` | 2.1.3 (mod id `appflux`) | accessor fast mode, active state, FE buffer status |
| `modules/ae2wtlib` | 19.3.0 | wireless terminal bind/unbind, current terminal, AE power |
| `modules/megacells` | 4.10.1 | Cell Dock priority, cell count/state |
| `modules/extendedae` | 2.2.25 | wireless connector link/disconnect, interface page, drive priority/cells, pattern-provider priority |

## Unsupported

| Target | Status | Reason |
| --- | --- | --- |
| `storagedrawers` | `UNSUPPORTED` | no `storagedrawers*.jar` in the ATM10 5.4 `mods/` folder (484 jars scanned) |
| `create` (logistics) | `GUI_UNSUPPORTED` | Create 6.0.8 has no public logistics/contraption API; relevant classes are internal |
| `ae2wtlib` (current core) | `GUI_UNSUPPORTED` reachability | the public API exists, but Tandem core 0.x opens block menus only; the adapter activates if an item-menu `MachineContext` is supplied |

No GUI clicking, synthetic NBT, item creation/voiding, or third-party jar redistribution is used
anywhere in this batch.
