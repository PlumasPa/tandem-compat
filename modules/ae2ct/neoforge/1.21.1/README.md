# Tandem Compat - AE2 Crafting Tree

NeoForge 1.21.1 adapter for **AE2 Crafting Tree** (`ae2ct`). The adapted mod is optional at runtime;
the Tandem core is required. The target jar is compile-only and is never bundled.

- Adapter version: `0.1.0`
- Provider id: `tandem-compat:ae2ct`
- Target range: `[1.21,1.22)`
- Compiled against: ae2ct-1.21.1-1.1.1.jar

## Controls

`ae2ct.status` (read-only; `GUI_UNSUPPORTED`).

Unsupported / deliberately not fabricated: `GUI_UNSUPPORTED`: client-side screen only.

## Implementation notes

Reports on AE2 crafting CPU menus.

The two-stage loader and version gate live in `CompatMod`/`CompatGate`; all target imports are
confined to `CompatBootstrap` and the provider classes. `ServerGuard` checks the server thread,
actor, dimension, chunk and reach before any mutation. `Audit` logs mutations at debug and failures
at warn. No GUI is clicked and no client packet is forged.
