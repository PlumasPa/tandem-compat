# Tandem Compat - Applied Mekanistics

NeoForge 1.21.1 adapter for **Applied Mekanistics** (`appmek`). The adapted mod is optional at runtime;
the Tandem core is required. The target jar is compile-only and is never bundled.

- Adapter version: `0.1.0`
- Provider id: `tandem-compat:appmek`
- Target range: `[1.6,2)`
- Compiled against: Applied-Mekanistics-1.6.3.jar, Mekanism-1.21.1-10.7.17.83.jar

## Controls

`appmek.status` (read-only; `GUI_UNSUPPORTED`).

Unsupported / deliberately not fabricated: `GUI_UNSUPPORTED`: chemical cell contents live in AE2 storage; no public config API.

## Implementation notes

Reports on AE2 storage menus and part hosts (chemical P2P).

The two-stage loader and version gate live in `CompatMod`/`CompatGate`; all target imports are
confined to `CompatBootstrap` and the provider classes. `ServerGuard` checks the server thread,
actor, dimension, chunk and reach before any mutation. `Audit` logs mutations at debug and failures
at warn. No GUI is clicked and no client packet is forged.
