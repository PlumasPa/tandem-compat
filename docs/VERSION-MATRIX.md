# Version matrix

One row per adapter module. See `docs/ADDING-A-COMPAT.md` for naming rules. Fabric version ranges
use Fabric Loader predicates (`>=1.2 <2.0`), not Maven brackets.

| Mod | Loader | MC version | Adapter version | Tandem core range | tandem-api | Target mod range | Status | Notes |
| --- | --- | --- | --- | --- | --- | --- | --- | --- |
| _template | fabric | 1.21.1 | 0.1.0 | >=0.1.0 <1.0.0 | 1.0.0 | >=1.0.0 | template | Built 2026-12-08 with Loom 1.10.5, Fabric Loader 0.16.14, Fabric API 0.116.19+1.21.1, JDK 21. Two-stage entrypoint, Fabric metadata gates, inert provider, Transfer API scaffold. Build-verified only. |
| mekanism | fabric | 1.21.1 | 0.1.0 | >=0.1.0 <1.0.0 | 1.0.0 | >=10.7 <11 | blocked | Built 2026-12-08 as an inert compile skeleton. **No official Fabric 1.21.1 Mekanism build exists**; official 10.7.x is NeoForge-only, and third-party ports have not been accepted. No target class is imported; no machine is claimed. `FabricTransferSupport` is ready for item/fluid storages once a trusted Fabric jar and license terms exist. Build-verified only; no in-game run. |
| ae2 | fabric | 1.21.1 | 0.1.0 | >=0.1.0 <1.0.0 | 1.0.0 | >=19.2 <20 | blocked | Built 2026-12-08 as an inert compile skeleton. **AE2 Fabric builds stop at Minecraft 1.20.1 (15.4.x)**; 1.21.1 AE2 (19.2.x) is NeoForge-only. No target class is imported; no machine is claimed. `FabricTransferSupport` is ready for item/fluid storages once a trusted Fabric jar and license terms exist. Build-verified only; no in-game run. |

<!--
Status values: research | planned | wip | blocked | testing | released | template
Columns:
  Mod                  target mod key (for example mekanism)
  Loader               fabric for this repository
  MC version           target Minecraft version (for example 1.21.1)
  Adapter version      compat_adapter_version
  Tandem core range    tandem version predicate from fabric.mod.json
  tandem-api           compiled API version (major must match and minor must not exceed core)
  Target mod range     compat_target_mod_range (Fabric predicate)
  Status               see above
  Notes                pack, machine coverage, blockers
-->
