# Tandem Compat - ME Requester

NeoForge 1.21.1 adapter for **ME Requester** (`merequester`). The adapted mod is optional at runtime;
the Tandem core is required. The target jar is compile-only and is never bundled.

- Adapter version: `0.1.0`
- Provider id: `tandem-compat:merequester`
- Target range: `[1.21,1.22)`
- Compiled against: merequester-neoforge-1.21.1-1.4.1.jar

## Controls

`merequester.request.<n>.item|amount|batch|enabled`, `.status` (read-only), `merequester.storage.<n>.known|buffer` (read-only), `merequester.requests` (read-only).

Unsupported / deliberately not fabricated: Batch/crafting state is driven by the requester tick; no crafting job is fabricated.

## Implementation notes

Public `RequestManager`, `Request`, `StorageManager.Storage` and `RequesterBlockEntity.requestChanged`.

The two-stage loader and version gate live in `CompatMod`/`CompatGate`; all target imports are
confined to `CompatBootstrap` and the provider classes. `ServerGuard` checks the server thread,
actor, dimension, chunk and reach before any mutation. `Audit` logs mutations at debug and failures
at warn. No GUI is clicked and no client packet is forged.
