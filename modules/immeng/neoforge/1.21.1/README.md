# Tandem Compat - Immersive Energistics

NeoForge 1.21.1 adapter for **Immersive Energistics** (`immeng`). The adapted mod is optional at runtime;
the Tandem core is required. The target jar is compile-only and is never bundled.

- Adapter version: `0.1.0`
- Provider id: `tandem-compat:immeng`
- Target range: `[1.1,2)`
- Compiled against: Immersive-Energistics-1.1.0-beta.jar, ImmersiveEngineering-1.21.1-12.4.2-194.jar

## Controls

`immeng.connector.status` (read-only; `GUI_UNSUPPORTED`).

Unsupported / deliberately not fabricated: `GUI_UNSUPPORTED`: the connector only exposes IE wire/grid connectivity, no public settings or filters.

## Implementation notes

Public `MEConnectorBlockEntity` presence check only.

The two-stage loader and version gate live in `CompatMod`/`CompatGate`; all target imports are
confined to `CompatBootstrap` and the provider classes. `ServerGuard` checks the server thread,
actor, dimension, chunk and reach before any mutation. `Audit` logs mutations at debug and failures
at warn. No GUI is clicked and no client packet is forged.
