# tandem-compat-neoforge-1201

Tandem compatibility adapters for **Minecraft 1.20.1 / NeoForge**. Separate from the
1.21.1 `tandem-compat` repository and from the Forge 1.20.1 `tandem-compat-1201`
repository because the loader artifact and runtime metadata differ.

NeoForge 1.20.1 is published as `net.neoforged:forge:1.20.1-47.1.106`: it keeps the
legacy `net.minecraftforge.*` package names and the 1.20.1 `META-INF/mods.toml`
schema (not `neoforge.mods.toml`).

## Layout

```
modules/<mod>/neoforge/1.20.1/
```

## Adapter contract

Every module follows the same two-stage loading pattern as the Forge 1.20.1 adapter:

1. `CompatMod` + `CompatGate` — stage 1. No target-mod imports. Checks Tandem
   core, its public API version, target presence and target version range.
2. `CompatBootstrap` — `<Mod>ControlProvider` — stage 2, loaded only after all
   gates pass. The only place that imports target classes.

Plus `ServerGuard` (server thread / live actor / same dimension / reach / menu
match), `SimpleVersionRange` (Maven ranges with Minecraft-prefix stripping) and,
where the family needs it, an adapter-local `Audit` trail.

Target mod versions that carry a Minecraft prefix declare `versionRange = "*"`
in `mods.toml`; the real range lives in `CompatGate.SUPPORTED_RANGE` (or in the
`compat_target_mod_range` dependency when the target publishes a bare semver).
This keeps FML's whole-string comparison from rejecting an otherwise supported
build.

## Building

```powershell
.\gradlew.bat -g E:\001MyWorkSpace\MC\gradle-home --no-daemon --max-workers=1 `
  :modules:mekanism:neoforge:1.20.1:jar
```

NeoForge 1.20.1 runs on SRG member names, so `jar` is finalized by `reobfJar`
automatically; the production artifact is the reobfuscated jar in
`modules/<mod>/neoforge/1.20.1/build/libs/`.

Adapters are compiled with a JDK 21 toolchain but emit **Java 17 bytecode**
(`--release 17`), matching the 1.20.1 runtime.

Target jars are compile-only and live in each module's `libs/` (gitignored).
Jar-in-jar libraries bundled by a target mod (Create's Flywheel/Ponder/
Registrate, Ars Nouveau's GeckoLib) are extracted next to it before building.

## Modules

| Module | Target | Version line | Status |
| --- | --- | --- | --- |
| `ae2` | Applied Energistics 2 | 15.3.x | supported |
| `mekanism` | Mekanism | 10.4.16.x | supported |
| `refinedstorage` | Refined Storage | 1.12.x | supported |
| `sophisticatedstorage` | Sophisticated Storage | 1.5.x | supported |
| `sophisticatedbackpacks` | Sophisticated Backpacks | 3.26.x | supported |
| `create` | Create | 6.0.x | supported |
| `ars_nouveau` | Ars Nouveau | 4.12.x | supported |

**UNSUPPORTED:**

- `powah` — no NeoForge 1.20.1 artifact; all 1.20.1 builds are forge/fabric only.
- `apotheosis` — no NeoForge 1.20.1 artifact; 7.4.8 is Forge-only.

See each module's `README.md` for the Modrinth evidence, its control surface and
the explicit `GUI_UNSUPPORTED` list.

## Acceptance

Single-module build → copy the reobfuscated jar into
`testpacks-1201/neoforge/mods` → start the dedicated server →
`tandem compat list` registers the provider → `describe`/`invoke` through the
Tandem MCP GUI tools.
