# Mekanism × Fabric × 1.21.1 (blocked skeleton)

**Status: blocked, inert compile skeleton.** Official Mekanism 10.7.x for Minecraft 1.21.1 is
NeoForge-only. There is no official Fabric 1.21.1 artifact; third-party Fabric ports exist but have
not been accepted by the project owner.

What the module does today:

- Loads on Fabric only when `tandem` is present and the installed API is compatible.
- Checks the optional `mekanism` dependency declared under `recommends` in `fabric.mod.json`.
- Registers an inert `MachineControlProvider`; it supports no machine and exposes no controls.
- Compiles `FabricTransferSupport`, the Fabric `ItemStorage.SIDED` / `FluidStorage.SIDED` seam that
  a real adapter will use.

What is missing before this can claim machines:

1. A trusted Mekanism Fabric 1.21.1 jar with redistribution/compile-only terms.
2. The target jar in `libs/`, `compat_target_required=true`, and target-specific block-entity
   detection in `CompatBootstrap`.
3. Machine semantics mapped to Tandem controls, plus an in-game test matrix.

Do not substitute the NeoForge Mekanism jar or emulate NeoForge capabilities. The target jar is
never committed.
