# Release process

This repository is currently **local-only**: no git remote, no publishing credentials, no automatic
uploads. Releases are prepared and hashed locally until the owner configures a remote.

## Versioning

- Each adapter module has its own SemVer (`compat_adapter_version`), starting at `0.1.0`.
- Tandem core version and target mod version are **predicates**, not fixed versions.
- `tandem-api` major is the hard compatibility gate (`TandemApi.isCompatible`). A major bump
  requires rebuilding every adapter.
- Jar name:

```
tandem-compat-<mod>-fabric-<mcVersion>-<adapterVersion>.jar
```

Example: `tandem-compat-ae2-fabric-1.21.1-0.1.0.jar`.

## Build

```bash
./gradlew build
```

Requirements:

- JDK 21.
- `libs/tandem-api-<version>.jar` matching `tandem_api_version`.
- For each real module, the matching Fabric target-mod jar in
  `modules/<mod>/fabric/<mc>/libs/` (compile-only, never committed).

Every jar is produced at:

```
modules/<mod>/fabric/<mc>/build/libs/tandem-compat-*.jar
```

## Release checklist

- [ ] `docs/VERSION-MATRIX.md` row is complete and status is `testing` or `released`.
- [ ] Adapter compiled against the intended `tandem-api`; `COMPILED_API_VERSION` matches it.
- [ ] `fabric.mod.json` declares `tandem` required, Fabric API required, and the target mod under
  `recommends`.
- [ ] No target-mod or Tandem classes are bundled in the jar (`jar tf` spot check).
- [ ] No NeoForge capability types; item/fluid access uses the Fabric Transfer API.
- [ ] Tested with target present and target absent.
- [ ] Tested version-mismatch path logs "adapter disabled" instead of crashing.
- [ ] Jar name follows the convention exactly.
- [ ] SHA-256 checksums generated and recorded under `dist/<pack>/`.
- [ ] License placeholder resolved by the owner before any public distribution.
- [ ] No third-party jars are included in the release or downloaded by the mod.

Generate checksums:

```bash
sha256sum modules/*/*/*/build/libs/*.jar
```

On Windows PowerShell:

```powershell
Get-FileHash -Algorithm SHA256 modules\*\*\*\build\libs\*.jar
```

## Distribution priority

1. **Modpack** (preferred) — ship the pinned adapter jar in the pack `mods/` directory.
2. **Compat pack zip** — versioned zip with the adapter jar(s), `SHA256SUMS`, and a short README.
3. **Single jar** — manual install, exact loader × MC × adapter version.

A compat pack must **not** contain the Tandem core jar, the target mod jar, or third-party
libraries. Users obtain those from their normal sources.

## Publishing (future)

When a remote is configured:

1. Verify `LICENSE` is final.
2. Tag with the adapter version(s).
3. Attach jars + `SHA256SUMS` to the release.
4. Keep `dist/<pack>/README.md` in sync.

Until then, do not push and do not configure credentials from this repository.
