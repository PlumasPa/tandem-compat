# Tandem Compat - EnderDrives

NeoForge 1.21.1 adapter for **EnderDrives** (`enderdrives`). The adapted mod is optional at runtime;
the Tandem core is required. The target jar is compile-only and is never bundled.

- Adapter version: `0.1.0`
- Provider id: `tandem-compat:enderdrives`
- Target range: `[1.4,2)`
- Compiled against: enderdrives-neoforge-1.21.1-1.4.4.jar

## Controls

`enderdrives.status` (read-only; `GUI_UNSUPPORTED`).

Unsupported / deliberately not fabricated: `GUI_UNSUPPORTED`: no own public block/menu API; use the AE2 drive adapter for cell state.

## Implementation notes

Reports on AE2 `IChestOrDrive` contexts.

The two-stage loader and version gate live in `CompatMod`/`CompatGate`; all target imports are
confined to `CompatBootstrap` and the provider classes. `ServerGuard` checks the server thread,
actor, dimension, chunk and reach before any mutation. `Audit` logs mutations at debug and failures
at warn. No GUI is clicked and no client packet is forged.
