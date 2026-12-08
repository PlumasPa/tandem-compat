# Tandem Compat - Ars Energistique

NeoForge 1.21.1 adapter for **Ars Energistique** (`arseng`). The adapted mod is optional at runtime;
the Tandem core is required. The target jar is compile-only and is never bundled.

- Adapter version: `0.1.0`
- Provider id: `tandem-compat:arseng`
- Target range: `[2.1,3)`
- Compiled against: arseng-2.1.1-beta.jar, ars_nouveau-1.21.1-5.10.6.jar

## Controls

`arseng.converter.ae_stored|ae_max|power_flow` and `arseng.source_jar.source|capacity|max_receive|max_extract` (read-only).

Unsupported / deliberately not fabricated: Source converter charge direction and source cell contents are driven by Ars Nouveau/ME ticks; no invented source or FE.

## Implementation notes

Public `IExternalPowerSink` and `MESourceJarBlockEntity` getters.

The two-stage loader and version gate live in `CompatMod`/`CompatGate`; all target imports are
confined to `CompatBootstrap` and the provider classes. `ServerGuard` checks the server thread,
actor, dimension, chunk and reach before any mutation. `Audit` logs mutations at debug and failures
at warn. No GUI is clicked and no client packet is forged.
