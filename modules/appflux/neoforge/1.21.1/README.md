# Tandem Compat - AppliedFlux

NeoForge 1.21.1 adapter for **AppliedFlux** (`appflux`). The adapted mod is optional at runtime;
the Tandem core is required. The target jar is compile-only and is never bundled.

- Adapter version: `0.1.0`
- Provider id: `tandem-compat:appflux`
- Target range: `[2.1,3)`
- Compiled against: AppliedFlux-1.21-2.1.3-neoforge.jar, Glodium-1.21-2.2-neoforge.jar

## Controls

`appflux.accessor.fast_mode` (toggle), `appflux.accessor.active` (read-only), `appflux.accessor.buffer` (read-only FE).

Unsupported / deliberately not fabricated: AppliedFlux storage cells are AE2 cells; their status is reported by the AE2 drive/cell dock context, not invented here.

## Implementation notes

Public `IEnergyDistributor`, `PartFluxAccessor`/`TileFluxAccessor` and `IEnergyStorage` only.

The two-stage loader and version gate live in `CompatMod`/`CompatGate`; all target imports are
confined to `CompatBootstrap` and the provider classes. `ServerGuard` checks the server thread,
actor, dimension, chunk and reach before any mutation. `Audit` logs mutations at debug and failures
at warn. No GUI is clicked and no client packet is forged.
