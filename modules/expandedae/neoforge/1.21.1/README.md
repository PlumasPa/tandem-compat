# Tandem Compat - Expanded AE

NeoForge 1.21.1 adapter for **Expanded AE** (`expandedae`). The adapted mod is optional at runtime;
the Tandem core is required. The target jar is compile-only and is never bundled.

- Adapter version: `0.1.0`
- Provider id: `tandem-compat:expandedae`
- Target range: `[2.1,3)`
- Compiled against: expandedae-2.1.1.jar

## Controls

Shared AE2 controls for `ExpPatternProviderPart`/block entity, colorable drive `priority`/`cell.count`/`cell.<n>.status|item`, and encoding terminal part settings.

Unsupported / deliberately not fabricated: Drive color and terminal GUI actions are not exposed; only public drive/part state.

## Implementation notes

ExpandedAE parts extend public AE2 part classes; no mixin access.

The two-stage loader and version gate live in `CompatMod`/`CompatGate`; all target imports are
confined to `CompatBootstrap` and the provider classes. `ServerGuard` checks the server thread,
actor, dimension, chunk and reach before any mutation. `Audit` logs mutations at debug and failures
at warn. No GUI is clicked and no client packet is forged.
