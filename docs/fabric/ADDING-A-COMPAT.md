# Adding a Fabric compatibility adapter

This document is the checklist for a new `<mod> × fabric × <Minecraft version>` module. The
template module `modules/_template` is a working Fabric 1.21.1 example.

## 0. Prerequisites

- Tandem core API is published (`tandem-api` jar in `libs/`).
- The research subagent has delivered: target mod coordinates, **Fabric** build availability for
  the target MC version, target mod version, machine/control inventory, and the mod's
  licensing/redistribution constraints.
- A trusted Fabric build of the target mod exists. If it does not, stop here and record a blocker
  in `docs/VERSION-MATRIX.md`; do not invent an adapter, copy classes from another loader, or
  emulate NeoForge capabilities.
- You can build and run the Fabric loader version locally.

## 1. Create the module

```bash
cp -r modules/_template modules/<mod>/fabric/<mc-version>
```

The directory path is the module identity:

```
modules/mekanism/fabric/1.21.1/
```

`settings.gradle` discovers it automatically. Do not add a manual `include`.

## 2. Fill in `gradle.properties`

```properties
compat_mod=mekanism
compat_loader=fabric
compat_mc_version=1.21.1
compat_adapter_version=0.1.0
compat_mod_id=tandem_compat_mekanism
compat_mod_name=Tandem Compat - Mekanism
compat_authors=Tandem Project
compat_target_mod_id=mekanism
compat_target_mod_range=>=10.7 <11
compat_target_required=true
```

Rules:

- Module path, `compat_mod`, `compat_loader`, `compat_mc_version` must agree.
- `compat_mod_id` is exactly `tandem_compat_<compat_mod>` (lower case; `_` separators).
- `compat_target_mod_range` is a **Fabric version predicate**, for example `>=10.7 <11`,
  `>=19.2 <20` or `*`. It is not a Maven range.
- `compat_target_required=true` once `CompatBootstrap` imports target classes. CI then requires a
  target jar in the module's `libs/`. Leave it `false` only for an inert skeleton.

## 3. Rename package and class constants

The template package is:

```
com.tandem.compat.example.fabric.mc1_21_1
```

Rename directories and `package` declarations to:

```
com.tandem.compat.<mod>.fabric.mc<mc version with . replaced by _>
```

Update in `CompatMod.java`:

- `MOD_ID` = `compat_mod_id`
- `PROVIDER_ID` = `tandem-compat:<mod>` (add a suffix only if one mod needs several providers)
- `TARGET_MOD_ID` = `compat_target_mod_id`
- `COMPILED_API_VERSION` = the `tandem_api_version` you compiled against

Update the `entrypoints.main` class in `fabric.mod.json` when renaming the package.

## 4. Add the compile-only target jar

Put the matching Fabric target jar here:

```
modules/<mod>/fabric/<mc>/libs/<target-mod>-fabric-<mc>-<version>.jar
```

- Never commit it (`.gitignore` covers this path).
- It is `modCompileOnly`; Loom remaps it to the project mappings and it is not packaged into the
  adapter jar.
- Keep the target dependency optional in `fabric.mod.json` (under `recommends`). Do not move it to
  `depends`; the adapter must stay loadable when the target mod is absent.
- Use the exact Fabric loader/Minecraft build the module targets.

## 5. Implement the adapter — two-stage loading is mandatory

The template already has the structure:

1. `CompatMod` (Fabric `ModInitializer`, stage 1) — no target-mod imports.
   - `CompatGate.coreReady(...)`: Tandem core present + `TandemApi` major compatible.
   - `CompatGate.targetReady(...)`: target mod present + the version predicate declared under
     `recommends` in `fabric.mod.json` matches. Fabric Loader's own `ModDependency.matches(...)`
     is used, so metadata and runtime policy cannot drift.
   - `try/catch Throwable` around bootstrap; on failure log "adapter disabled" and return.
2. `CompatBootstrap` (stage 2) — the only place allowed to import target-mod classes.
   - Build one `MachineControlProvider` per machine family.
   - Register with `CompatRegistry.register(provider)` during `onInitialize`.
   - Keep `apiVersion()` equal to `COMPILED_API_VERSION`.
   - `supports` must be cheap and defensive; `describe`/`invoke` run on the server thread.
   - Catch domain exceptions and return `ControlResult.fail(...)`; do not let them escape.

Classes from the target mod are resolved lazily. Referencing `CompatBootstrap` only after the gate
means an absent target mod never triggers `NoClassDefFoundError`.

### Fabric capability rule

Use the Fabric Transfer API for item and fluid capabilities:

- `ItemStorage.SIDED.find(level, pos, side)` for `Storage<ItemVariant>`.
- `FluidStorage.SIDED.find(level, pos, side)` for `Storage<FluidVariant>`.
- `FabricTransferSupport` in the template wraps these lookups for a Tandem `MachineContext`.

Do **not**:

- cast to or implement NeoForge `IItemHandler` / `IFluidHandler` / `IEnergyStorage`;
- wrap a Fabric `Storage` in a fake NeoForge handler;
- copy NeoForge adapter classes or target classes into this repository;
- assume one storage view per block; a storage may have many views and may change between ticks.

Energy is intentionally not abstracted by the template. Decide per target mod whether to use a
third-party Fabric energy API or a machine-specific interface, and record the decision in the
module README before implementing controls.

Checklist:

- [ ] Provider id unique (`tandem-compat:<mod>`).
- [ ] `modId()` returns the target mod id, not the compat mod id.
- [ ] No target imports in `CompatMod`, `CompatGate`.
- [ ] No core/internal Tandem imports outside `com.tandem.api`.
- [ ] No reflection into Tandem internals.
- [ ] No NeoForge/Forge imports or capability types (`checkNoNeoForgeImports` enforces imports).
- [ ] No hard-coded block positions, player names, or machine-specific secrets.
- [ ] Menu/block-entity access goes through `MachineContext` casts.
- [ ] Destructive controls marked `destructive = true`.
- [ ] No third-party jar bundled.

## 6. Test matrix

Build and run with the actual Fabric target pack:

1. Tandem present, target mod absent → adapter inert, no errors.
2. Tandem present, target mod present, supported version → provider registered.
3. Target version outside the `recommends` predicate → adapter disabled with a clear log.
4. Tandem absent → adapter does not load (core is required).
5. Deliberately bump `COMPILED_API_VERSION` major → adapter disabled with a clear log.
6. Trigger `invoke` on a control → result isolated; a thrown exception becomes `PROVIDER_ERROR`.

## 7. Build and record

```bash
./gradlew :modules:<mod>:fabric:<mc>:build
```

Expected output:

```
modules/<mod>/fabric/<mc>/build/libs/tandem-compat-<mod>-fabric-<mc>-<adapterVersion>.jar
```

Update `docs/VERSION-MATRIX.md` (status, versions, notes) and add distribution metadata under
`dist/<pack>/` if the adapter ships with a pack.
