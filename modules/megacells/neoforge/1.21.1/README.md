# Tandem Compat - MEGA Cells

NeoForge 1.21.1 adapter for **MEGA Cells** (`megacells`). The adapted mod is optional at runtime;
the Tandem core is required. The target jar is compile-only and is never bundled.

- Adapter version: `0.1.0`
- Provider id: `tandem-compat:megacells`
- Target range: `[4.10,5)`
- Compiled against: megacells-4.10.1.jar

## Controls

Shared AE2 controls: cell dock `priority`, `cell.count`, `cell.<n>.status|item`; MEGA interface filters/settings/priority; MEGA pattern provider `pattern_priority|count|slots` and settings.

Unsupported / deliberately not fabricated: Bulk cell compression cutoff and portable cell workbench are GUI-only; no public server control API is used.

## Implementation notes

Public `CellDockPart`, `MEGAInterfacePart`, `MEGAPatternProviderPart` and inherited AE2 interfaces.

The two-stage loader and version gate live in `CompatMod`/`CompatGate`; all target imports are
confined to `CompatBootstrap` and the provider classes. `ServerGuard` checks the server thread,
actor, dimension, chunk and reach before any mutation. `Audit` logs mutations at debug and failures
at warn. No GUI is clicked and no client packet is forged.
