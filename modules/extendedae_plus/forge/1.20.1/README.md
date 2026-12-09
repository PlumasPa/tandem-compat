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

**READ_ONLY — boot-verified 2026-12-09 (compat6).** Compiles against
`extendedae_plus-1.6.4.jar` + AE2 15.4.12 and now boots with the complete mandatory
dependency set:

| mod | jar | source |
| --- | --- | --- |
| AE2 | `appliedenergistics2-forge-15.4.12.jar` | pack |
| ExtendedAE (`expatternprovider`) | `ExtendedAE-1.20-1.4.22-forge.jar` | CurseForge project 892005, file 9304849 |
| Glodium (`glodium`) | `Glodium-1.20-1.5-forge.jar` | CurseForge project 957920, file 5226922 |

`ExtendedAE-1.20-1.4.22-forge.jar` satisfies `[1.20-1.4.6-forge,)`; ExtendedAE in turn
requires `glodium >= 1.0` and `guideme [20.1.7,20.2.0)` (pack has `guideme-20.1.15`).

Observed in the pack (Forge 47.4.29, default pack):

```
tandem compat list -> id=tandem-compat:extendedae_plus mod=extendedae_plus
extendedae_plus:mirror_pattern_provider  describe 19 controls
  extendedae_plus.status    INDICATOR  extendedae_plus:mirror_pattern_provider
  extendedae_plus.tank.0..8 INDICATOR  empty (9 fluid tanks)
  extendedae_plus.slot.0..8 INDICATOR  empty (9 pattern slots)
  invoke status SET_VALUE  -> UNSUPPORTED_ACTION (indicator is read-only)
  invoke slot.0 SET_VALUE  -> UNSUPPORTED_ACTION (handler is not IItemHandlerModifiable)
```

The 19 controls prove the capability path resolves on real target block entities. The target
wraps its pattern inventory as a read-only `IItemHandler`, so no slot write can succeed; the
adapter is therefore classified READ_ONLY, not PASS. Other `extendedae_plus` machines
(`circuit_cutter_plus`, `assembler_matrix_*_plus`, `network_pattern_controller`,
`wireless_transceiver`, `labeled_wireless_transceiver`) expose no Forge energy/fluid/item
capability at all, so only `extendedae_plus.status` is described for them. Gate and provider
still load safely and stay inert when `extendedae_plus` is absent.