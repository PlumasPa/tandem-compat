# Compile-only AE2 jar (Forge 1.21.1)

This module is behind the target gate (`compat_target_required=true`). Its Gradle
`compileJava`/`processResources`/`classes`/`jar` tasks report `SKIPPED` while this directory has
no jar; the rest of the build still succeeds. No class from AE2 is imported yet.

## Why the directory is empty

AE2 1.21.1 (19.2.x) is published for **NeoForge and Fabric only**. Checked 2026-12-08 against
the Applied Energistics 2 GitHub releases and Modrinth: the last Forge line is
`forge/v15.4.12` on Minecraft 1.20.1. The 1.21.1 artifacts are NeoForge jars.

Do not copy a NeoForge 19.2 jar here and expect it to link against the Forge 1.21.1 classpath.

## When a Forge-compatible artifact exists

1. Place the jar here:
   `modules/ae2/forge/1.21.1/libs/appliedenergistics2-19.2.<x>.jar`
2. Use the same version line as the module range (`[19.2,20)`).
3. `build.gradle` already adds `compileOnly fileTree(dir: 'libs', include: '*.jar')`.
4. Implement the provider in `Ae2ControlProvider` (and only there / in classes it calls).
5. Record the exact version and provenance in `docs/VERSION-MATRIX.md`.

Reference (NeoForge, for API research only):
`https://github.com/AppliedEnergistics/Applied-Energistics-2/releases` →
`appliedenergistics2-19.2.20-api.jar` / `-sources.jar`.

Never commit the third-party jar; `libs/*.jar` is git-ignored.
