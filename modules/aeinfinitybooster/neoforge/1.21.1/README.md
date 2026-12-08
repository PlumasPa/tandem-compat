# Tandem Compat - AEInfinityBooster

NeoForge 1.21.1 adapter for **AEInfinityBooster** (`aeinfinitybooster`). The adapted mod is optional at runtime;
the Tandem core is required. The target jar is compile-only and is never bundled.

- Adapter version: `0.1.0`
- Provider id: `tandem-compat:aeinfinitybooster`
- Target range: `[1.21,1.22)`
- Compiled against: aeinfinitybooster-neoforge-1.21.1-1.0.0.52.jar

## Controls

`aeinfinitybooster.status` (read-only; `GUI_UNSUPPORTED`).

Unsupported / deliberately not fabricated: `GUI_UNSUPPORTED`: mixin-only wireless range modifier.

## Implementation notes

Reports on AE2 storage menus.

The two-stage loader and version gate live in `CompatMod`/`CompatGate`; all target imports are
confined to `CompatBootstrap` and the provider classes. `ServerGuard` checks the server thread,
actor, dimension, chunk and reach before any mutation. `Audit` logs mutations at debug and failures
at warn. No GUI is clicked and no client packet is forged.
