# Template module (Forge 1.21.1)

Copy this directory to its real module path:

```
modules/<mod>/forge/<target-mc-version>/
```

Example: `modules/example/forge/1.21.1/`.

Do **not** keep the copy under this template directory.

## What to change

1. `gradle.properties`
   - `compat_mod` (lower-case mod key, for example `mekanism`)
   - `compat_loader` (`forge` in this repository)
   - `compat_mc_version` (for example `1.21.1`)
   - `compat_adapter_version` (start at `0.1.0`; independent SemVer)
   - `compat_mod_id` = `tandem_compat_<compat_mod>`
   - `compat_mod_name`, `compat_authors`
   - `compat_target_mod_id`, `compat_target_mod_range`
   - `compat_target_required`: leave `false` only while no target class is imported; set `true` once
     `CompatBootstrap` or a provider imports the target API. With `true`, the module's code tasks
     are skipped (with a log line) until `libs/` contains a jar, and the rest of the build stays
     green.
2. Java package and directory
   - Rename `com/tandem/compat/example/forge/mc1_21_1/` to
     `com/tandem/compat/<mod>/forge/mc<version with dots replaced by underscores>/`.
   - Update the `package` line in every Java file.
3. `CompatMod`
   - `MOD_ID` must equal `compat_mod_id`.
   - `TARGET_MOD_ID` must equal `compat_target_mod_id`.
   - `PROVIDER_ID` is the unique provider id, default `tandem-compat:<mod>`.
   - `COMPILED_API_VERSION` must equal the `tandem_api_version` you compiled against.
4. `src/main/resources/META-INF/mods.toml`
   - Only `TODO`/license placeholders normally need editing; identity and dependency
     ranges are expanded from `gradle.properties` during `processResources`.

## Two-stage loading rule (required)

The entry point must stay loadable when the target mod is absent, so:

- `CompatMod` and `CompatGate` must **not** import any class from the target mod.
- The target-mod version gate runs before bootstrap.
- `CompatBootstrap` is the **only** class (plus provider classes it calls) allowed to
  import target-mod classes. It is referenced only after the gate succeeds; JVM class
  loading is lazy, so the target classes are never resolved when the mod is absent.
- Wrap the bootstrap call in `try/catch Throwable` and log a clear "disabled" message.
  A broken adapter must never take down Tandem core or the game.

## Forge specifics

- Plugin: ForgeGradle `6.0.54`; Java toolchain 21; `mappings channel: 'official'`.
- The Forge dependency is `minecraft "net.minecraftforge:forge:${forge_version}"` where
  `forge_version=1.21.1-52.1.21` from the root `gradle.properties`.
- `mods.toml` uses Forge's `mandatory=true/false` form, not NeoForge's `type="required"`.
- `tandem` is required with `ordering="AFTER"`; the target is optional with
  `ordering="NONE"`.
- `pack.mcmeta` uses `pack_format` 34 for 1.21.1.

## Compile-only target jar

Put the matching target mod jar into this module's `libs/` directory:

```
modules/<mod>/forge/<mc>/libs/<target-mod>.jar
```

`libs/` is git-ignored. Do not commit third-party jars and do not shade them into
the adapter jar. Build with the same loader/MC version that the module targets.

Forge 1.21.1 has no Mekanism or AE2 artifact; see the module `libs/README.md` and
`docs/VERSION-MATRIX.md` before assuming a target jar exists.

## Build

```bash
./gradlew :modules:<mod>:forge:<mc>:build
```

Output: `modules/<mod>/forge/<mc>/build/libs/tandem-compat-<mod>-forge-<mc>-<adapterVersion>.jar`

Then update `docs/VERSION-MATRIX.md`.
