License: MIT

# tandem-compat-fabric

Standalone Fabric compatibility adapters for [Tandem](../tandem). Tandem core is an AI player mod;
this repository holds the per-mod, per-loader, per-Minecraft-version code that teaches Tandem how
to operate machines from other mods on the Fabric side.

**Status: Fabric 1.21.1 compile skeleton.** The template and the Mekanism/AE2 modules are
build-verified with Loom 1.10.5, Fabric Loader 0.16.14, Fabric API 0.116.19+1.21.1 and JDK 21.
The Mekanism and AE2 modules are **intentionally inert**: no Fabric 1.21.1 target build exists yet,
so no target classes are imported and no machine is claimed. See
[docs/VERSION-MATRIX.md](docs/VERSION-MATRIX.md) for the blocker details.

## Repository boundary

- This is an **independent repository**. It does not modify `AIPlayer`, `tandem`, `tandem-compat`
  or `tandem-fabric` sources.
- **Tandem core does not bundle any third-party adapter.** Optional integrations live here and in
  the installed compat jar, never in the core jar.
- At runtime the Tandem core mod is **required** by every adapter. The adapted mod is **optional**:
  the adapter loads and stays inert when the target mod is absent.
- Third-party mod jars are **compile-only**. This repository never downloads, redistributes, or
  shades them; place the matching Fabric jar in the module's `libs/` directory to build.
- Fabric capabilities use the **Fabric Transfer API** (`ItemStorage.SIDED`,
  `FluidStorage.SIDED`). Adapters must not masquerade as NeoForge `IItemHandler`,
  `IFluidHandler` or `IEnergyStorage`: a Fabric machine may expose only Transfer API storages and
  wrapping them in NeoForge-specific types would be incorrect.

## Layout

```
tandem-compat-fabric/
  modules/
    _template/                     # copyable Fabric 1.21.1 sample (always built by CI)
    mekanism/fabric/1.21.1/        # inert compile skeleton; target blocker recorded
    ae2/fabric/1.21.1/             # inert compile skeleton; target blocker recorded
    <mod>/fabric/<mc-version>/     # one real adapter per combination
  docs/
    ADDING-A-COMPAT.md
    VERSION-MATRIX.md              # adapter status, target ranges and blockers
    RELEASE.md
  libs/
    tandem-api-<version>.jar       # first-party compile-only API contract
  .github/workflows/build.yml
```

## Naming and versions

| Item | Rule |
| --- | --- |
| Module path | `modules/<mod>/fabric/<target-mc-version>/` |
| Mod id | `tandem_compat_<mod>` |
| Jar | `tandem-compat-<mod>-fabric-<mcVersion>-<adapterVersion>.jar` |
| Provider id | `tandem-compat:<mod>` |
| Adapter version | independent SemVer per module, starting at `0.1.0` |
| API version | explicit `apiVersion()` in every provider; must match `tandem_api_version` |
| Target MC | the third path segment, for example `1.21.1` |

Each module is self-contained: its own `gradle.properties`, `build.gradle` and
`src/main/resources/fabric.mod.json`. Real modules are discovered automatically by
`settings.gradle`.

## Adding an adapter

See [docs/ADDING-A-COMPAT.md](docs/ADDING-A-COMPAT.md). Short version:

```bash
cp -r modules/_template modules/<mod>/fabric/<mc>
# edit identity, ranges and package; put the target Fabric jar in the module's libs/
./gradlew :modules:<mod>:fabric:<mc>:build
```

`_template` demonstrates the required **two-stage loading** pattern:

1. `CompatMod` (Fabric `ModInitializer`) and `CompatGate` never import target classes. The gate
   checks Tandem core + API major, then target presence + the version predicate declared in
   `fabric.mod.json` (`recommends`).
2. `CompatBootstrap` is the only class allowed to import target classes. It is called only after
   both gates succeed. Exceptions are caught and logged as "adapter disabled".

`FabricTransferSupport` is the capability seam for real adapters. It resolves item/fluid storages
from a Tandem `MachineContext` through the Fabric Transfer API. It does not claim machines by
itself; target-specific block detection and controls belong in the module bootstrap.

## Dependencies

- `tandem` core: **required**, range declared in `fabric.mod.json`.
- `tandem-api`: **compile-only** (`libs/tandem-api-*.jar`), provided at runtime by core.
- Target mod: **optional**, Fabric version predicate declared under `recommends`, compile-only jar
  in `libs/`.
- Fabric Loader / Fabric API / Minecraft: required, matching the module's target versions.

## Build

Requirements: JDK 21 and the Gradle wrapper (Gradle 8.12 is pinned).

```bash
./gradlew build
```

The Tandem API jar must exist at `libs/tandem-api-<version>.jar`. It is first-party and tracked; see
[libs/README.md](libs/README.md) for how to refresh it from the sibling `tandem` repository.

CI (`.github/workflows/build.yml`) builds the template and every module that either has no
target imports (`compat_target_required=false`) or has its compile-only target jar in `libs/`.
Modules with target imports and no jar are skipped, not faked.

## Known blockers (2026-12-08)

- **AE2 Fabric 1.21.1 does not exist.** AE2's Fabric builds stop at Minecraft 1.20.1
  (15.4.x); 1.21.1 is NeoForge-only (19.2.x). The `modules/ae2/fabric/1.21.1` module therefore
  compiles as an inert skeleton and cannot import AE2 classes.
- **Mekanism has no official Fabric 1.21.1 build.** Official Mekanism 10.7.x for 1.21.1 is
  NeoForge-only. Third-party Fabric ports exist but are not accepted without an owner decision on
  provenance, API stability and licensing.
- **No in-game run has been performed.** These are compile skeletons only.

Do not replace the blockers with reflection, copied classes, or hand-written NeoForge capability
emulation. A real adapter starts when a trusted Fabric target jar and its redistribution terms are
available.

## License

`LICENSE` is a **placeholder**. The final license is not confirmed (MIT is under consideration).
Do not publish source or binaries until the owner replaces it.

## Related

- Tandem core: `../tandem` (not modified by this repository)
- NeoForge adapters: `../tandem-compat` (not modified by this repository)
- Tandem Fabric port: `../tandem-fabric` (not modified by this repository)
- Version matrix: [docs/VERSION-MATRIX.md](docs/VERSION-MATRIX.md)
- Release process: [docs/RELEASE.md](docs/RELEASE.md)
