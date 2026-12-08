# Tandem Compat - Advanced AE

NeoForge 1.21.1 adapter for **Advanced AE** (`advanced_ae`). The adapted mod is optional at runtime;
the Tandem core is required. The target jar is compile-only and is never bundled.

- Adapter version: `0.1.0`
- Provider id: `tandem-compat:advanced_ae`
- Target range: `[1.6,2)`
- Compiled against: AdvancedAE-1.6.7-1.21.1.jar, ae2addonlib-1.0.3-1.21.1.jar

## Controls

Shared AE2 controls for advanced/import-export/stock buses and advanced pattern provider, plus `advanced_ae.reaction.working|progress|tank.<n>` (read-only) and reaction-chamber settings.

Unsupported / deliberately not fabricated: Quantum armor, quantum computer CPU selection and pattern-encoder GUI actions are GUI-only.

## Implementation notes

Public `AdvPatternProviderLogicHost`, `ReactionChamberEntity`, `AAESettings` via the regular config manager.

The two-stage loader and version gate live in `CompatMod`/`CompatGate`; all target imports are
confined to `CompatBootstrap` and the provider classes. `ServerGuard` checks the server thread,
actor, dimension, chunk and reach before any mutation. `Audit` logs mutations at debug and failures
at warn. No GUI is clicked and no client packet is forged.
