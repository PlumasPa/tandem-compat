# Template module

Copy this directory to its real module path:

```
modules/<mod>/fabric/<target-mc-version>/
```

Example: `modules/mekanism/fabric/1.21.1/`.

Do **not** keep the copy under this template directory.

## What to change

1. `gradle.properties`
   - `compat_mod` (lower-case mod key, for example `mekanism`)
   - `compat_loader` (`fabric`)
   - `compat_mc_version` (for example `1.21.1`)
   - `compat_adapter_version` (start at `0.1.0`; independent SemVer)
   - `compat_mod_id` = `tandem_compat_<compat_mod>`
   - `compat_mod_name`, `compat_authors`
   - `compat_target_mod_id`, `compat_target_mod_range` (Fabric predicate)
   - `compat_target_required=true` once target classes are imported
2. Java package and directory
   - Rename `com/tandem/compat/example/fabric/mc1_21_1/` to
     `com/tandem/compat/<mod>/fabric/mc<version with dots replaced by underscores>/`.
   - Update the `package` line in every Java file and the entrypoint in `fabric.mod.json`.
3. `CompatMod`
   - `MOD_ID` must equal `compat_mod_id`.
   - `TARGET_MOD_ID` must equal `compat_target_mod_id`.
   - `PROVIDER_ID` is the unique provider id, default `tandem-compat:<mod>`.
   - `COMPILED_API_VERSION` must equal the `tandem_api_version` you compiled against.
4. `src/main/resources/fabric.mod.json`
   - Identity, versions and ranges are expanded from `gradle.properties` during
     `processResources`.
   - `tandem` is required; the target mod stays under `recommends` (optional).
   - `fabric-api` is required for the Transfer API.

## Two-stage loading rule (required)

The entry point must stay loadable when the target mod is absent, so:

- `CompatMod` (Fabric `ModInitializer`) and `CompatGate` must **not** import any class from the
  target mod.
- The target-mod version gate runs before bootstrap. It uses the `recommends` predicate from
  `fabric.mod.json` through Fabric Loader's `ModDependency.matches(...)`.
- `CompatBootstrap` is the **only** class (plus provider classes it calls) allowed to import
  target-mod classes. It is referenced only after the gate succeeds; JVM class loading is lazy, so
  the target classes are never resolved when the mod is absent.
- Wrap the bootstrap call in `try/catch Throwable` and log a clear "disabled" message. A broken
  adapter must never take down Tandem core or the game.

## Fabric capabilities

Use `FabricTransferSupport` (or the same `ItemStorage.SIDED` / `FluidStorage.SIDED` lookups) for
machine item/fluid access. Do not use NeoForge capability types or wrap a Fabric `Storage` in a fake
NeoForge handler.

## Compile-only target jar

Put the matching Fabric target mod jar into this module's `libs/` directory:

```
modules/<mod>/fabric/<mc>/libs/<target-mod>-<mc>-<version>.jar
```

`libs/` is git-ignored. Do not commit third-party jars and do not shade them into the adapter jar.
Build with the same Fabric loader/MC version that the module targets.

If no trusted Fabric target build exists for the target MC version, keep this module inert and
record a blocker in `docs/VERSION-MATRIX.md`.

## Build

```bash
./gradlew :modules:<mod>:fabric:<mc>:build
```

Output: `modules/<mod>/fabric/<mc>/build/libs/tandem-compat-<mod>-fabric-<mc>-<adapterVersion>.jar`

Then update `docs/VERSION-MATRIX.md`.
