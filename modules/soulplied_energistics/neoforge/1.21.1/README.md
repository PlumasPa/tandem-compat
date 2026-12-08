# Tandem Compat - Soulplied Energistics

NeoForge 1.21.1 adapter for **Soulplied Energistics** (`soulplied_energistics`). The adapted mod is optional at runtime;
the Tandem core is required. The target jar is compile-only and is never bundled.

- Adapter version: `0.1.0`
- Provider id: `tandem-compat:soulplied_energistics`
- Target range: `[1.0,2)`
- Compiled against: soulplied_energistics-1.0.2.jar

## Controls

None (`GUI_UNSUPPORTED`).

Unsupported / deliberately not fabricated: `GUI_UNSUPPORTED`: storage strategy only.

## Implementation notes

Provider stays inert.

The two-stage loader and version gate live in `CompatMod`/`CompatGate`; all target imports are
confined to `CompatBootstrap` and the provider classes. `ServerGuard` checks the server thread,
actor, dimension, chunk and reach before any mutation. `Audit` logs mutations at debug and failures
at warn. No GUI is clicked and no client packet is forged.
