# Adding a compatibility adapter (Forge 1.21.1)

This document is the checklist for a new `<mod> × forge × <Minecraft version>` module. The template
module `modules/_template` is a working Forge 1.21.1 example.

## 0. Prerequisites and the availability gate

- Tandem core API is published (`tandem-api` jar in `libs/`).
- The research subagent has delivered: target mod coordinates, Forge support status, target MC
  version, target mod version, machine/control inventory, and licensing/redistribution constraints.
- **A Forge-compatible target artifact exists for the target MC version.** This is a hard gate for
  a real adapter. A NeoForge-only mod cannot be compiled or loaded as a Forge adapter; do not create
  a "working" adapter by copying the NeoForge jar into `libs/`.
- You can build and run the target Forge loader version locally.

Known status for this repository (checked 2026-12-09): Storage Drawers 13.11.4 and Entangled 1.3.21a
publish real Forge 1.21.1 artifacts and have working modules. Mekanism 10.7.x, AE2 19.2.x and Create
6.0.x are NeoForge-only on 1.21.1. Read `docs/VERSION-MATRIX.md` before starting.

## 1. Create the module

```bash
cp -r modules/_template modules/<mod>/forge/<mc-version>
```

The directory path is the module identity:

```
modules/mekanism/forge/1.21.1/
```

`settings.gradle` discovers it automatically. Do not add a manual `include`.

## 2. Fill in `gradle.properties`

```properties
compat_mod=mekanism
compat_loader=forge
compat_mc_version=1.21.1
compat_adapter_version=0.1.0
compat_mod_id=tandem_compat_mekanism
compat_mod_name=Tandem Compat - Mekanism (Forge)
compat_authors=Tandem Project
compat_target_mod_id=mekanism
compat_target_mod_range=[10.7,11)
# false while the module imports no target classes; true once it does.
compat_target_required=false
```

Rules:

- Module path, `compat_mod`, `compat_loader`, `compat_mc_version` must agree.
- `compat_mod_id` is exactly `tandem_compat_<compat_mod>` (lower case; `_` separators).
- `compat_adapter_version` is this adapter's own SemVer; independent of Tandem core and of the
  target mod.
- `compat_target_mod_range` is a Maven range (`[10.7,11)`, `[1.0.0,)`, `*`).
- `compat_target_required=false` keeps the module buildable without a target jar (only valid while
  no target class is imported). Set it to `true` as soon as `CompatBootstrap` or a provider imports
  the target API. The module's code tasks are then skipped (with a log line) until `libs/` contains
  a target jar, so `./gradlew build` stays green without faking a build.

## 3. Rename package and class constants

The template package is:

```
com.tandem.compat.example.forge.mc1_21_1
```

Rename directories and `package` declarations to:

```
com.tandem.compat.<mod>.forge.mc<mc version with . replaced by _>
```

Update in `CompatMod.java`:

- `MOD_ID` = `compat_mod_id`
- `PROVIDER_ID` = `tandem-compat:<mod>` (add a suffix only if one mod needs several providers)
- `TARGET_MOD_ID` = `compat_target_mod_id`
- `COMPILED_API_VERSION` = the `tandem_api_version` you compiled against

## 4. Add the compile-only target jar

Put the matching **Forge** target jar here:

```
modules/<mod>/forge/<mc>/libs/<target-mod>.jar
```

- Never commit it (`.gitignore` covers this path).
- It is `compileOnly`: it is not packaged into the adapter jar.
- Keep the target dependency `mandatory=false` in `mods.toml`; the adapter stays inert when absent.
- Set `compat_target_required=true` in `gradle.properties` once target imports exist. The module's
  `compileJava`/`processResources`/`classes`/`jar` tasks are then skipped with a log line when this
  directory has no `*.jar`, and run normally once the jar is present. This is the same gate the
  Mekanism and AE2 skeletons use today.

Check the gate without guessing:

```bash
./gradlew :modules:<mod>:forge:<mc>:tasks --quiet   # configuration is valid
./gradlew :modules:<mod>:forge:<mc>:build           # SKIPPED until libs/ has a jar
```

## 5. Implement the adapter — two-stage loading is mandatory

The template already has the structure:

1. `CompatMod` (stage 1) — no target-mod imports.
   - `CompatGate.coreReady(...)`: Tandem core present + `TandemApi` major compatible.
   - `CompatGate.targetReady(...)`: target mod present + target version inside the declared range.
   - `try/catch Throwable` around bootstrap; on failure log "adapter disabled" and return.
2. `CompatBootstrap` (stage 2) — the only place allowed to import target-mod classes.
   - Build one `MachineControlProvider` per machine family.
   - Register with `CompatRegistry.register(provider)` during mod construction.
   - Keep `apiVersion()` equal to `COMPILED_API_VERSION`.
   - `supports` must be cheap and defensive; `describe`/`invoke` run on the server thread.
   - Catch domain exceptions and return `ControlResult.fail(...)`; do not let them escape.

Classes from the target mod are resolved lazily. Referencing `CompatBootstrap` only after the gate
means an absent target mod never triggers `NoClassDefFoundError`.

Checklist:

- [ ] Provider id unique (`tandem-compat:<mod>`).
- [ ] `modId()` returns the target mod id, not the compat mod id.
- [ ] No target imports in `CompatMod`, `CompatGate`, `VersionGuard`.
- [ ] No core/internal Tandem imports outside `com.tandem.api`.
- [ ] No reflection into Tandem internals.
- [ ] No hard-coded block positions, player names, or machine-specific secrets.
- [ ] Menu/block-entity access goes through `MachineContext` casts.
- [ ] Destructive controls marked `destructive = true`.
- [ ] No third-party jar bundled.
- [ ] Public target API only; no `TileEntity` internals unless unavoidable and documented.

## 6. Test matrix

Build and run with the actual target Forge pack:

1. Tandem present, target mod absent → adapter inert, no errors.
2. Tandem present, target mod present, supported version → provider registered.
3. Tandem absent → adapter does not load (core is required).
4. Deliberately bump `COMPILED_API_VERSION` major → adapter disabled with a clear log.
5. Trigger `invoke` on a control → result isolated; a thrown exception becomes `PROVIDER_ERROR`.
6. Forge only: confirm `mods.toml` `mandatory=false` target does not block startup when absent.

## 7. Build and record

```bash
./gradlew :modules:<mod>:forge:<mc>:reobfJar
```

Expected output:

```
modules/<mod>/forge/<mc>/build/libs/tandem-compat-<mod>-forge-<mc>-<adapterVersion>.jar
```

Production jars go through `reobfJar`, not plain `jar`. Copy the packaging block from an existing
module (`modules/storagedrawers/forge/1.21.1/build.gradle`): on 1.21.1 the reobf task must use the
generated identity TSRG2 map, because Forge runs official names and ForgeGradle's default SRG
remap produces an unloadable jar (verified in-game).

Update `docs/VERSION-MATRIX.md` (status, versions, notes). If the target is unavailable for Forge,
record `blocked` and the upstream evidence instead of inventing a build result.
