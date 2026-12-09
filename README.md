License: MIT

# tandem-compat-forge

Standalone **Forge 1.21.1** compatibility adapters for [Tandem](../tandem). Tandem core is an AI
player mod; this repository holds the per-mod, per-loader, per-Minecraft-version code that teaches
Tandem how to operate machines from other mods.

This is the Forge counterpart of [tandem-compat](../tandem-compat) (NeoForge). The two repositories
are independent: same module layout, same two-stage loading contract, different loader APIs.

**Status: two real Forge 1.21.1 adapters (2026-12-09).** Storage Drawers **13.11.4** and
Entangled **1.3.21a** ship real Forge 1.21.1 builds upstream, and their adapters are implemented,
built with `reobfJar` and verified in a dedicated Forge 1.21.1 server. `_template` remains the CI
canary. Mekanism, AE2 and Create are **unsupported** on Forge 1.21.1: Modrinth returns zero Forge
artifacts for `1.21.1` and only NeoForge builds exist. The Mekanism/AE2 modules stay as inert
compile skeletons behind the build gate, and Create has no module. See
[blockers](#blockers) and [docs/VERSION-MATRIX.md](docs/VERSION-MATRIX.md).

## Repository boundary

- This is an **independent repository**. It does not modify `AIPlayer`, Tandem core, `tandem-compat`
  or the `tandem` main repository.
- **Tandem core does not bundle any third-party adapter.** Optional integrations live here and in
  the installed compat jar, never in the core jar.
- At runtime the Tandem core mod is **required** by every adapter. The adapted mod is **optional**:
  the adapter loads and stays inert when the target mod is absent.
- Third-party mod jars are **compile-only**. This repository never downloads, redistributes, or
  shades them; place the matching jar in the module's `libs/` directory to build.
- `libs/tandem-api-<version>.jar` is first-party and tracked. It is the only jar committed here.

## Layout

```
tandem-compat-forge/
  modules/
    _template/                     # copyable Forge 1.21.1 sample (always built by CI)
    storagedrawers/forge/1.21.1/   # real adapter (Storage Drawers 13.11.4 Forge)
    entangled/forge/1.21.1/        # real adapter (Entangled 1.3.21a Forge)
    mekanism/forge/1.21.1/         # inert compile skeleton (upstream Forge artifact absent)
    ae2/forge/1.21.1/              # inert compile skeleton (upstream Forge artifact absent)
    <mod>/forge/<mc-version>/      # one real adapter per combination
  libs/
    tandem-api-1.0.0.jar           # first-party compile-only API contract
  docs/
    ADDING-A-COMPAT.md
    VERSION-MATRIX.md              # adapter status, target ranges and blockers
  .github/workflows/build.yml      # JDK 21, Ubuntu + Windows, no publishing
```

## Naming and versions

| Item | Rule |
| --- | --- |
| Module path | `modules/<mod>/forge/<target-mc-version>/` |
| Mod id | `tandem_compat_<mod>` |
| Jar | `tandem-compat-<mod>-forge-<mcVersion>-<adapterVersion>.jar` |
| Provider id | `tandem-compat:<mod>` |
| Adapter version | independent SemVer per module, starting at `0.1.0` |
| API version | explicit `apiVersion()` in every provider; must match `tandem_api_version` |
| Loader | always `forge` in this repository |
| Target MC | the third path segment, for example `1.21.1` |

Each module is self-contained: its own `gradle.properties`, `build.gradle` and
`META-INF/mods.toml`. Real modules are discovered automatically by `settings.gradle`.

Each module also declares `compat_target_required`:

- `false` — the sources import no target-mod classes, so the module always builds without a target
  jar. The `_template` uses this value.
- `true` — the module needs the matching Forge jar in `modules/<mod>/forge/<mc>/libs/`. When that
  directory has no `*.jar`, the module's `compileJava`, `processResources`, `classes` and `jar`
  tasks are skipped with a log line; the rest of the build still succeeds and no adapter jar is
  produced. Never fake a target build or copy a NeoForge jar into `libs/`. The Mekanism and AE2
  skeletons use this value and are skipped today.

## Two-stage loading

Every adapter follows the same contract as tandem-compat:

1. `CompatMod` (stage 1) imports no target-mod class. It checks Tandem core, the Tandem API major
   version, target mod presence, and the target version range declared in `mods.toml`.
2. `CompatBootstrap` (stage 2) is the only place allowed to import target-mod classes. It is called
   only after the gates pass. JVM class loading is lazy, so an absent target mod never triggers
   `NoClassDefFoundError`.
3. Bootstrap is wrapped in `try/catch Throwable`; failure logs "adapter disabled" and never takes
   down Tandem or the game.

`VersionGuard` implements the local Maven-range check. It is local because the public Tandem API has
no Minecraft or Maven dependency.

## Dependencies

- `tandem` core: **required**, range declared in `mods.toml`, ordering `AFTER`.
- `tandem-api`: **compile-only** (`libs/tandem-api-*.jar`), provided at runtime by core.
- Target mod: **optional** (`mandatory=false`), range declared in `mods.toml`, compile-only jar in
  `libs/`.
- Forge/Minecraft: required, matching the module's target versions.

## Build

Requirements: **JDK 21** and the Gradle wrapper (Gradle 8.12 is pinned). ForgeGradle 6.0.54
downloads and decompiles Minecraft on the first build, so the first `build` needs network and
several minutes.

Local build hygiene: build only what changed, do not run `clean` unless the ForgeGradle cache is
corrupt, and keep the memory ceiling low (`GRADLE_OPTS=-Xmx2G`, `--max-workers=2`). The template is
the toolchain canary; the ForgeGradle 1.21.1 environment is cached after its first successful run.

Verified locally on 2026-12-08 with JDK 21, Gradle 8.12 and a repo-local Gradle user home
(`GRADLE_USER_HOME=./.gradle-home`, git-ignored):

```bash
./gradlew :modules:_template:jar --max-workers=1
# BUILD SUCCESSFUL in 3m 22s
# modules/_template/build/libs/tandem-compat-example-forge-1.21.1-0.1.0.jar (10,034 bytes)
```

Mekanism and AE2 reported `SKIPPED` in the same run. The game was not launched.

If the first template build appears to hang after `Running 'rename'`, ForgeGradle is provisioning
its patching tooling. In this environment the `net.minecraftforge:binarypatcher:1.2.0` download
from `maven.neoforged.net` stalled and left a zero-byte
`.../caches/forge_gradle/maven_downloader/net/minecraftforge/binarypatcher/1.2.0/binarypatcher-1.2.0-fatjar.jar`;
supplying a complete jar (MD5 `769bcd76ba0865dc8af2a6a9b2442603`) at that path unblocks the
decompile/patch step. Do not delete the cache to "fix" it; only replace the zero-byte file.

```bash
./gradlew build
```

Single module:

```bash
./gradlew :modules:_template:build
./gradlew :modules:storagedrawers:forge:1.21.1:reobfJar
./gradlew :modules:entangled:forge:1.21.1:reobfJar
./gradlew :modules:mekanism:forge:1.21.1:build   # SKIPPED until libs/ has a jar
./gradlew :modules:ae2:forge:1.21.1:build        # SKIPPED until libs/ has a jar
```

Production jars are always produced by `reobfJar` (`minecraft.reobf = true` in each real module),
never by `jar` alone. On 1.21.1 the task is configured with an identity TSRG2 map because Forge
runs official names: ForgeGradle's default SRG remap produces a jar that loads but throws
`NoSuchMethodError` at the first Minecraft call (reproduced in-game). The generated map lives under
`build/reobf/identity.tsrg`; the task name, output path and manifest are unchanged.

```
modules/<mod>/forge/1.21.1/build/libs/tandem-compat-<mod>-forge-1.21.1-0.1.0.jar
```

The Tandem API jar must exist at `libs/tandem-api-<version>.jar`; see [libs/README.md](libs/README.md).

CI (`.github/workflows/build.yml`) builds the template and every discovered module on Ubuntu and
Windows with JDK 21. It contains no secrets and does not publish. The task-level target gate skips
modules without a target jar (Mekanism/AE2 today), so CI reports them as skipped instead of failing
or faking a build.

## Blockers

1. **No Forge 1.21.1 Mekanism.** Modrinth `mekanism` + `forge` + `1.21.1` returns 0 versions;
   `neoforge` + `1.21.1` returns 21 (newest 10.7.19.85). The last Forge line is 10.4.x on 1.20.1.
2. **No Forge 1.21.1 AE2.** Modrinth `ae2` + `forge` + `1.21.1` returns 0 versions; `neoforge` +
   `1.21.1` returns 33 (newest 19.2.20). The last Forge line is `forge/v15.4.12` on 1.20.1.
3. **No Forge 1.21.1 Create.** Modrinth `create` + `forge` + `1.21.1` returns 0 versions;
   `neoforge` + `1.21.1` returns 11 (newest 6.0.10+mc1.21.1).

Consequences:

- The Mekanism/AE2 Forge 1.21.1 modules cannot compile against target classes. Their Gradle tasks
  stay `SKIPPED` (with a log line) until a jar is present; this is by design, not missing
  implementation effort. Create has no module for the same reason.
- The Tandem Forge port and this toolchain are real and buildable; the missing piece for these
  three mods is an upstream Forge-compatible target artifact, not ForgeGradle.
- Do not copy NeoForge target jars into `libs/` and call it Forge support. That produces jars that
  compile against the wrong loader and cannot load in a Forge instance.

## Next steps

1. Add adapters only when upstream publishes a real Forge 1.21.1 artifact (or target Sinytra
   Connector explicitly as a separate, tested pack).
2. For a 1.20.1 Forge target, add `modules/<mod>/forge/1.20.1/` with `forge_version` overridden to
   the 47.4.x line and JDK 17 — this repository layout supports it, but the current root properties
   are pinned to 1.21.1/JDK 21.

## License

`LICENSE` is a **placeholder**. The final license is not confirmed (MIT is under consideration).
Do not publish source or binaries until the owner replaces it.

## Related

- Tandem core: `../tandem` (not modified by this repository)
- NeoForge compat repository: `../tandem-compat` (not modified by this repository)
- Version matrix: [docs/VERSION-MATRIX.md](docs/VERSION-MATRIX.md)
