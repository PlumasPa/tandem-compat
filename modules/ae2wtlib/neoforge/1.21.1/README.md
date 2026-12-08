# Tandem Compat - AE2WTLib

NeoForge 1.21.1 adapter for **AE2WTLib** (`ae2wtlib`). The adapted mod is optional at runtime;
the Tandem core is required. The target jar is compile-only and is never bundled.

- Adapter version: `0.1.0`
- Provider id: `tandem-compat:ae2wtlib`
- Target range: `[19.3,20)`
- Compiled against: ae2wtlib-19.3.0.jar, ae2wtlib-api-19.3.0.jar

## Controls

`ae2wtlib.terminal.link`, `.quantum_bridge`, `.definition`, `.close_hotkey`, `.view_cells`, `.singularity` (read-only), `.refresh_binding` (button), `ae2wtlib.setting.<name>` (terminal config manager).

Unsupported / deliberately not fabricated: Quantum bridge frequency is set on the bridge block; the terminal only exposes it read-only. No packet forging.

## Implementation notes

Uses the public `ae2wtlib_api` (`WTMenuHost`, `WTDefinition`, `LongResult`) and public AE2 `MEStorageMenu`.

The two-stage loader and version gate live in `CompatMod`/`CompatGate`; all target imports are
confined to `CompatBootstrap` and the provider classes. `ServerGuard` checks the server thread,
actor, dimension, chunk and reach before any mutation. `Audit` logs mutations at debug and failures
at warn. No GUI is clicked and no client packet is forged.
