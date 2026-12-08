# Tandem Compat - AE2 Network Analyzer

NeoForge 1.21.1 adapter for **AE2 Network Analyzer** (`ae2netanalyser`). The adapted mod is optional at runtime;
the Tandem core is required. The target jar is compile-only and is never bundled.

- Adapter version: `0.1.0`
- Provider id: `tandem-compat:ae2netanalyser`
- Target range: `[1.21,1.22)`
- Compiled against: AE2NetworkAnalyzer-1.21-2.1.3-neoforge.jar

## Controls

None (`GUI_UNSUPPORTED`).

Unsupported / deliberately not fabricated: `GUI_UNSUPPORTED`: client-side diagnostic item only.

## Implementation notes

Provider stays inert; the adapter jar still participates in the two-stage gate.

The two-stage loader and version gate live in `CompatMod`/`CompatGate`; all target imports are
confined to `CompatBootstrap` and the provider classes. `ServerGuard` checks the server thread,
actor, dimension, chunk and reach before any mutation. `Audit` logs mutations at debug and failures
at warn. No GUI is clicked and no client packet is forged.
