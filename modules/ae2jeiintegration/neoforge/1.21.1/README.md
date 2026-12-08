# Tandem Compat - AE2 JEI Integration

NeoForge 1.21.1 adapter for **AE2 JEI Integration** (`ae2jeiintegration`). The adapted mod is optional at runtime;
the Tandem core is required. The target jar is compile-only and is never bundled.

- Adapter version: `0.1.0`
- Provider id: `tandem-compat:ae2jeiintegration`
- Target range: `[1.2,2)`
- Compiled against: ae2jeiintegration-1.2.0.jar, jei-1.21.1-neoforge-19.25.1.332.jar

## Controls

None (`GUI_UNSUPPORTED`).

Unsupported / deliberately not fabricated: `GUI_UNSUPPORTED`: client-side JEI bridge only.

## Implementation notes

Provider stays inert.

The two-stage loader and version gate live in `CompatMod`/`CompatGate`; all target imports are
confined to `CompatBootstrap` and the provider classes. `ServerGuard` checks the server thread,
actor, dimension, chunk and reach before any mutation. `Audit` logs mutations at debug and failures
at warn. No GUI is clicked and no client packet is forged.
