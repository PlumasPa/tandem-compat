# tandem-compat

Standalone compatibility adapters for [Tandem](../tandem). Tandem core is an AI player mod; this
repository holds the per-mod, per-loader, per-Minecraft-version code that teaches Tandem how to
operate machines from other mods.

**Status: machine adapters + recipe providers implemented.** The NeoForge 1.21.1 adapters
`mekanism`, `ae2`, `appflux`, `extendedae`, `ae2wtlib`, `megacells`, `expandedae`, `advanced_ae`,
`merequester`, `arseng`, `immeng`, `ae2importexportcard`, `ae2ct`, `aeinfinitybooster`, `appmek`,
`enderdrives`, `ae2netanalyser`, `ae2jeiintegration`, `soulplied_energistics`,
`sophisticatedstorage`, `sophisticatedbackpacks` and `refinedstorage` are verified against
the ATM10 5.4 versions recorded in `docs/VERSION-MATRIX.md`. AE2 addon coverage and the explicit
`GUI_UNSUPPORTED` set are documented in `docs/AE2-ADDONS.md`.
`modules/recipe-jei`, `modules/recipe-emi` and `modules/recipe-mekanism` implement the Tandem
`RecipeProvider` SPI with public APIs only. They have not been run in-game yet; see
`docs/VERSION-MATRIX.md`.

## Repository boundary

- This is an **independent repository**. It does not modify `AIPlayer` or Tandem core sources.
- **Tandem core does not bundle any third-party adapter.** Optional integrations live here and in
  the installed compat jar, never in the core jar.
- At runtime the Tandem core mod is **required** by every adapter. The adapted mod is **optional**:
  the adapter loads and stays inert when the target mod is absent.
- Third-party mod jars are **compile-only**. This repository never downloads, redistributes, or
  shades them; place the matching jar in the module's `libs/` directory to build.

## Layout

```
tandem-compat/
  modules/
    _template/                     # copyable NeoForge 1.21.1 sample (always built by CI)
    mekanism/neoforge/1.21.1/      # Mekanism side modes / eject / strict input
    ae2/neoforge/1.21.1/           # AE2 bus filters / part settings
    appflux/neoforge/1.21.1/       # AppliedFlux accessor fast mode / FE buffer
    extendedae/neoforge/1.21.1/    # ExtendedAE interfaces / threshold / machines
    ae2wtlib/neoforge/1.21.1/      # wireless terminal link / terminal settings
    megacells/neoforge/1.21.1/     # MEGA cell dock / interface / pattern provider
    expandedae/neoforge/1.21.1/    # Expanded AE pattern provider / drive
    advanced_ae/neoforge/1.21.1/   # Advanced AE buses / pattern provider / reaction chamber
    merequester/neoforge/1.21.1/   # ME Requester request slots / status
    arseng/neoforge/1.21.1/        # Ars Energistique converter / source jar status
    immeng/neoforge/1.21.1/        # Immersive Energistics connector (GUI_UNSUPPORTED)
    ae2importexportcard/neoforge/1.21.1/ # GUI_UNSUPPORTED (mixin-only)
    ae2ct/neoforge/1.21.1/         # GUI_UNSUPPORTED (client crafting tree)
    aeinfinitybooster/neoforge/1.21.1/   # GUI_UNSUPPORTED (mixin-only)
    appmek/neoforge/1.21.1/        # GUI_UNSUPPORTED (chemical cells)
    enderdrives/neoforge/1.21.1/   # GUI_UNSUPPORTED (mixin-only)
    ae2netanalyser/neoforge/1.21.1/ # GUI_UNSUPPORTED (client tool)
    ae2jeiintegration/neoforge/1.21.1/ # GUI_UNSUPPORTED (client JEI bridge)
    soulplied_energistics/neoforge/1.21.1/ # GUI_UNSUPPORTED (storage strategies)
    sophisticatedstorage/neoforge/1.21.1/  # locks / upgrades / hopper IO
    sophisticatedbackpacks/neoforge/1.21.1/ # backpack upgrades / filters / battery
    refinedstorage/neoforge/1.21.1/        # RS2 grid / storage config / filters
    recipe-jei/neoforge/1.21.1/    # JEI RecipeProvider (client-only)
    recipe-emi/neoforge/1.21.1/    # EMI RecipeProvider (client-only)
    recipe-mekanism/neoforge/1.21.1/ # Mekanism RecipeProvider (server-side)
    <mod>/<loader>/<mc-version>/    # one real adapter per combination
  dist/
    ATM10-5.4/                     # distribution slots for modpacks
    ATM9-1.20.1/
  docs/
    ADDING-A-COMPAT.md
    VERSION-MATRIX.md              # adapter status, target ranges and notes
    RELEASE.md
  libs/
    tandem-api-<version>.jar       # first-party compile-only API contract
  .github/workflows/build.yml
```

## Naming and versions

| Item | Rule |
| --- | --- |
| Module path | `modules/<mod>/<loader>/<target-mc-version>/` |
| Mod id | `tandem_compat_<mod>` (recipe modules: `tandem_compat_recipe_<provider>`) |
| Jar | `tandem-compat-<mod>-<loader>-<mcVersion>-<adapterVersion>.jar` |
| Provider id | `tandem-compat:<mod>` (recipe: `tandem-compat:recipe-<provider>`) |
| Adapter version | independent SemVer per module, starting at `0.1.0` |
| API version | explicit `apiVersion()` in every provider; must match `tandem_api_version` |
| Loader | the loader directory (`neoforge`, `forge`, `fabric`) |
| Target MC | the third path segment, for example `1.21.1` |

Each module is self-contained: its own `gradle.properties`, `build.gradle` and
`META-INF/neoforge.mods.toml`. Real modules are discovered automatically by `settings.gradle`.

## Adding an adapter

See [docs/ADDING-A-COMPAT.md](docs/ADDING-A-COMPAT.md). Short version:

```bash
cp -r modules/_template modules/<mod>/<loader>/<mc>
# edit identity, ranges and package; put the target jar in the module's libs/
./gradlew :modules:<mod>:<loader>:<mc>:build
```

`_template` demonstrates the required **two-stage loading** pattern: the entry point never imports
the target mod, runs API/loader/target/version gates, and only then calls a bootstrap class that may
import target classes. Bootstrap failures are caught and logged as "adapter disabled".

## Dependencies

- `tandem` core: **required**, range declared in `neoforge.mods.toml`.
- `tandem-api`: **compile-only** (`libs/tandem-api-*.jar`), provided at runtime by core.
- Target mod: **optional**, range declared in `neoforge.mods.toml`, compile-only jar in `libs/`.
- Loader/NeoForge/Minecraft: required, matching the module's target versions.

## Build

Requirements: JDK 21 and the Gradle wrapper (Gradle 8.12 is pinned).

```bash
./gradlew build
```

The Tandem API jar must exist at `libs/tandem-api-<version>.jar`. It is first-party and tracked; see
[libs/README.md](libs/README.md) for how to refresh it from the sibling `tandem` repository.

CI (`.github/workflows/build.yml`) builds the template and every discovered module that has its
compile-only target jar in `libs/` on Ubuntu and Windows. Modules without a target jar are skipped
because their sources cannot resolve the target API. It contains no secrets and does not publish.

## Distribution priority

When shipping an adapter for a modpack, use this order:

1. **Modpack** — the pack ships the matching `tandem-compat-*.jar` in its `mods/` directory
   (preferred: versions are pinned and tested together).
2. **Compat pack zip** — a versioned zip containing only the compat jar(s) plus checksums and a
   short README, for players adding Tandem to a pack.
3. **Single jar** — last resort, manual install; the user must pick the exact loader × Minecraft ×
   adapter version.

Rules:

- Never redistribute the target mod or the Tandem core jar inside a compat pack.
- Never download third-party jars automatically from the compat mod.
- Keep `dist/<pack>/` metadata (jar names, SHA-256, tested pack version) next to the released files;
  built jars themselves are not committed to git.

## License

`LICENSE` is a **placeholder**. The final license is not confirmed (MIT is under consideration).
Do not publish source or binaries until the owner replaces it.

## Related

- Tandem core: `../tandem` (not modified by this repository)
- AE2 addon coverage: [docs/AE2-ADDONS.md](docs/AE2-ADDONS.md)
- Version matrix: [docs/VERSION-MATRIX.md](docs/VERSION-MATRIX.md)
- Release process: [docs/RELEASE.md](docs/RELEASE.md)
