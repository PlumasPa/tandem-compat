# tandem-compat-xnet (Forge 1.20.1)

Target: XNet 6.1.10. Gate: `xnet` `[6.0,7.0)`.

## Compile inputs (`libs/`, compile-only, not committed)

- `xnet-1.20-6.1.10.jar`
- `rftoolsbase-1.20-5.0.9.jar`
- `mcjtylib-1.20-8.0.12.jar`

## Control surface

`ConnectorTileEntity` (and `AdvancedConnectorTileEntity` by inheritance) is the server-side
connector.

- `xnet.connector.name` — connector name (`setConnectorName`).
- `xnet.connector.enabled.<side>` — per-side enable state (`setEnabled`/`isEnabled`) for all six
  sides.
- `xnet.connector.energy`, `.max_energy` — connector energy buffer.
- `xnet.connector.pulse_counter` — read-only pulse counter.
- `xnet.connector.mimic` — read-only mimic block state.

## GUI_UNSUPPORTED

- **Channel/route configuration.** Channels, connectors-per-channel and routing rules live in the
  controller's `Network` object and are edited only through the controller GUI; 6.1.10 exposes no
  public per-connector channel setter.
- **Facade/mimic assignment.** `setMimicBlock` exists but bypasses the facade-item check and the
  client sync path; the adapter exposes it read-only.
- **Controller wireless settings.** Antenna/wireless-router state is derived from the block
  structure and the GUI, not from a plain tile setter.
