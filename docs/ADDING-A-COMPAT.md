# Adding a compatibility adapter

This document is the checklist for a new `<mod> × <loader> × <Minecraft version>` module. The
template module `modules/_template` is a working NeoForge 1.21.1 example.

## 0. Prerequisites

- Tandem core API is published (`tandem-api` jar in `libs/`).
- The research subagent has delivered: target mod coordinates, loader, target MC version, target mod
  version, machine/control inventory, and the mod's licensing/redistribution constraints.
- You can build and run the target loader version locally.

## 1. Create the module

```bash
cp -r modules/_template modules/<mod>/<loader>/<mc-version>
```

The directory path is the module identity:

```
modules/mekanism/neoforge/1.21.1/
```

`settings.gradle` discovers it automatically. Do not add a manual `include`.

## 2. Fill in `gradle.properties`

```properties
compat_mod=mekanism
compat_loader=neoforge
compat_mc_version=1.21.1
compat_adapter_version=0.1.0
compat_mod_id=tandem_compat_mekanism
compat_mod_name=Tandem Compat - Mekanism
compat_authors=Tandem Project
compat_target_mod_id=mekanism
compat_target_mod_range=[10.7,11)
```

Rules:

- Module path, `compat_mod`, `compat_loader`, `compat_mc_version` must agree.
- `compat_mod_id` is exactly `tandem_compat_<compat_mod>` (lower case; `_` separators).
- `compat_adapter_version` is this adapter's own SemVer; it is independent of Tandem core and of
  the target mod.
- `compat_target_mod_range` is a Maven range (`[10.7,11)`, `[1.0.0,)`, `*`).
- `compat_target_mod_version` (optional but recommended) is the target's *own* version this module
  was built and verified against, without the Minecraft prefix (`3.6.27`, not `1.21-3.6.27`).
- If the target publishes an MC-prefixed version (`1.21.1-1.5.5`, `1.21-2.1.3-neoforge`), FML's
  Maven range check reads `1.21` as the mod version and treats the optional dependency as
  unsupported, which aborts mod loading. For those mods:
  1. keep `compat_target_mod_range` as the clean semver line (`[2.2,3)`),
  2. declare the optional dependency as `*` in `neoforge.mods.toml`,
  3. enforce the precise line with a runtime `TARGET_VERSION_RANGE` constant (see the logistics
     modules and `SimpleVersionRange`, which strips MC/loader prefixes before comparing).

  The root `build.gradle` rejects MC-prefixed ranges, and `build-javac/pack1211.py` validates the
  properties/toml/constant triple before packaging (`--validate-only`).

## 3. Rename package and class constants

The template package is:

```
com.tandem.compat.example.neoforge.mc1_21_1
```

Rename directories and `package` declarations to:

```
com.tandem.compat.<mod>.<loader>.mc<mc version with . replaced by _>
```

Update in `CompatMod.java`:

- `MOD_ID` = `compat_mod_id`
- `PROVIDER_ID` = `tandem-compat:<mod>` (add a suffix only if one mod needs several providers)
- `TARGET_MOD_ID` = `compat_target_mod_id`
- `COMPILED_API_VERSION` = the `tandem_api_version` you compiled against

## 4. Add the compile-only target jar

Put the matching target jar here:

```
modules/<mod>/<loader>/<mc>/libs/<target-mod>.jar
```

- Never commit it (`.gitignore` covers this path).
- It is `compileOnly`: it is not packaged into the adapter jar.
- Do not add a runtime dependency on it in `neoforge.mods.toml` (it must stay `optional`).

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
- [ ] No target imports in `CompatMod`, `CompatGate`, `SimpleVersionRange`.
- [ ] No core/internal Tandem imports outside `com.tandem.api`.
- [ ] No reflection into Tandem internals.
- [ ] No hard-coded block positions, player names, or machine-specific secrets.
- [ ] Menu/block-entity access goes through `MachineContext` casts.
- [ ] Destructive controls marked `destructive = true`.
- [ ] No third-party jar bundled.

## 6. Test matrix

Build and run with the actual target loader pack:

1. Tandem present, target mod absent → adapter inert, no errors.
2. Tandem present, target mod present, supported version → provider registered.
3. Tandem absent → adapter does not load (core is required).
4. Deliberately bump `COMPILED_API_VERSION` major → adapter disabled with a clear log.
5. Trigger `invoke` on a control → result isolated; a thrown exception becomes `PROVIDER_ERROR`.

## 7. Build and record

```bash
./gradlew :modules:<mod>:<loader>:<mc>:build
```

Expected output:

```
modules/<mod>/<loader>/<mc>/build/libs/tandem-compat-<mod>-<loader>-<mc>-<adapterVersion>.jar
```

Update `docs/VERSION-MATRIX.md` (status, versions, notes) and add distribution metadata under
`dist/<pack>/` if the adapter ships with a pack. Record any setting that is only reachable through a
client `Screen`, client packet, item NBT or an internal/package-private field in
`docs/UNSUPPORTED.md` as `GUI_UNSUPPORTED`; do not guess a control. 
