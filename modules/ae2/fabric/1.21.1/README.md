# AE2 × Fabric × 1.21.1 (blocked skeleton)

**Status: blocked, inert compile skeleton.** AE2's Fabric builds stop at Minecraft 1.20.1 (15.4.x).
AE2 19.2.x for Minecraft 1.21.1 is NeoForge-only.

What the module does today:

- Loads on Fabric only when `tandem` is present and the installed API is compatible.
- Checks the optional `ae2` dependency declared under `recommends` in `fabric.mod.json`.
- Registers an inert `MachineControlProvider`; it supports no machine and exposes no controls.
- Compiles `FabricTransferSupport`, the Fabric `ItemStorage.SIDED` / `FluidStorage.SIDED` seam that
  a real adapter will use.

What is missing before this can claim machines:

1. A trusted AE2 Fabric 1.21.1 jar with redistribution/compile-only terms.
2. The target jar in `libs/`, `compat_target_required=true`, and target-specific part/block-entity
   detection in `CompatBootstrap`.
3. Bus filters/part settings mapped to Tandem controls, plus an in-game test matrix.

Do not substitute the NeoForge AE2 jar or emulate NeoForge capabilities. The target jar is never
committed.
