# Compile-only Mekanism jar (Forge 1.21.1)

This module is behind the target gate (`compat_target_required=true`). Its Gradle
`compileJava`/`processResources`/`classes`/`jar` tasks report `SKIPPED` while this directory has
no jar; the rest of the build still succeeds. No class from Mekanism is imported yet.

## Why the directory is empty

Mekanism 1.21.1 (10.7.x) is published for **NeoForge only**. Checked 2026-12-08 against the
Mekanism GitHub releases and Modrinth: every 1.21.1 artifact is a NeoForge jar. The last Forge
line is 1.20.1 (10.4.x), which is a different Minecraft/loader target.

Do not copy the NeoForge 10.7 jar here and expect it to link against the Forge 1.21.1
classpath. It will compile against NeoForge classes and fail (or produce a jar that cannot load)
on Forge.

## When a Forge-compatible artifact exists

1. Place the jar here:
   `modules/mekanism/forge/1.21.1/libs/Mekanism-1.21.1-<version>.jar`
2. Use the same version line as the module range (`[10.7,11)`).
3. `build.gradle` already adds `compileOnly fileTree(dir: 'libs', include: '*.jar')`.
4. Implement the provider in `MekanismControlProvider` (and only there / in classes it calls).
5. Record the exact version and provenance in `docs/VERSION-MATRIX.md`.

Reference (NeoForge, for API research only):
`https://github.com/mekanism/Mekanism/releases` → `Mekanism-1.21.1-10.7.19.85-api.jar` /
`-sources.jar`.

Never commit the third-party jar; `libs/*.jar` is git-ignored.
