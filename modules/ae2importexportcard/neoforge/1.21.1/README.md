# Tandem Compat - AE2 Import Export Card

NeoForge 1.21.1 adapter for **AE2 Import Export Card** (`ae2importexportcard`). The adapted mod is optional at runtime;
the Tandem core is required. The target jar is compile-only and is never bundled.

- Adapter version: `0.1.0`
- Provider id: `tandem-compat:ae2importexportcard`
- Target range: `[1.21,1.22)`
- Compiled against: ae2importexportcard-1.21.1-1.4.1.jar

## Controls

`ae2importexportcard.status` (read-only; `GUI_UNSUPPORTED`).

Unsupported / deliberately not fabricated: `GUI_UNSUPPORTED`: mixin-only card; no public API for its filter.

## Implementation notes

Reports the unsupported state on AE2 storage menus where the card applies.

The two-stage loader and version gate live in `CompatMod`/`CompatGate`; all target imports are
confined to `CompatBootstrap` and the provider classes. `ServerGuard` checks the server thread,
actor, dimension, chunk and reach before any mutation. `Audit` logs mutations at debug and failures
at warn. No GUI is clicked and no client packet is forged.
