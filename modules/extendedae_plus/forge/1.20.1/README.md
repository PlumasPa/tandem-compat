# tandem-compat-extendedae_plus (Forge 1.20.1)

Target: ExtendedAE Plus 1.6.4. Gate: `extendedae_plus` `[1.6,1.7)`.

## Control surface

Controls attach to any block entity registered in the `extendedae_plus` namespace and use only
public Forge capabilities, never GUI packets or NBT writes.

- `extendedae_plus.status` - block id / block entity type / custom name (read-only).
- `extendedae_plus.energy` - stored / capacity from the Forge energy capability (read-only).
- `extendedae_plus.tank.<i>` - fluid kind, amount and capacity (read-only).
- `extendedae_plus.slot.<i>` - item slot contents. `SET_VALUE` / `SUBMIT` writes an item id
  (plus optional `count`) through `IItemHandlerModifiable`; `CLICK` clears the slot.

## GUI_UNSUPPORTED

- Any control that only exists as a menu widget (recipe selection, upgrade slots, side
  configuration) is not exposed: the target provides no public server-side setter for it.
## Runtime verification status

Compiles against `extendedae_plus-1.6.4.jar` + AE2 15.4.12. It was **not** boot-tested:
`extendedae_plus` declares a required dependency on mod id `expatternprovider`, whose
Modrinth slug is unavailable (HTTP 404), so a complete runtime set could not be assembled.
Gate and provider still load safely and stay inert when `extendedae_plus` is absent.