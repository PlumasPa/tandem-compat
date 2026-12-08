# Tandem Compat - ExtendedAE

NeoForge 1.21.1 adapter for **ExtendedAE** (`extendedae`). The adapted mod is optional at runtime;
the Tandem core is required. The target jar is compile-only and is never bundled.

- Adapter version: `0.1.0`
- Provider id: `tandem-compat:extendedae`
- Target range: `[2.2,3)`
- Compiled against: ExtendedAE-1.21-2.2.25-neoforge.jar, Glodium-1.21-2.2-neoforge.jar

## Controls

Shared AE2 controls (`filter.<n>`, `setting.<name>`, `priority`, `pattern_priority`, `pattern_count`, `pattern_slots`, `cell.count`, `cell.<n>.status|item`) plus `threshold_export.mode`, `threshold_emitter.upper|lower`, `tag_storage.white|black`, `mod_storage.filter`, `interface.page`, `caner.mode`, `charger.working`, `machine.working|progress`, `inscriber.smash|progress`, `molecular_assembler.powered|active`, `io_port.active`, `wireless.frequency|connected|power_use`, `wireless_hub.port.<n>.frequency|connected|other`, `buffer.<n>` (read-only).

Unsupported / deliberately not fabricated: Inscriber/assembler animation and pattern-editor GUI actions are not exposed; only public progress/status is read.

## Implementation notes

Spans Ex interface, Ex pattern provider, threshold/tag/mod/precise buses, caner, circuit cutter, crystal assembler, inscriber, molecular assembler, IO port, wireless connector/hub and ingredient buffer.

The two-stage loader and version gate live in `CompatMod`/`CompatGate`; all target imports are
confined to `CompatBootstrap` and the provider classes. `ServerGuard` checks the server thread,
actor, dimension, chunk and reach before any mutation. `Audit` logs mutations at debug and failures
at warn. No GUI is clicked and no client packet is forged.
