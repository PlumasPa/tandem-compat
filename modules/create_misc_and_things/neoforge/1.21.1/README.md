# Tandem Compat - Create: Misc and Things (NeoForge 1.21.1)

Upstream artifact used for this adapter:

- mod id: `create_things_and_misc`
- version: `4.1.1`
- source: https://modrinth.com/mod/create-misc-and-things/version/zfExofVB (Modrinth, verified 2026-12-08)

## Build

Place the target jar and a Create 6.0.x jar into `libs/` (both compile-only and never
committed), then run only this module:

    gradlew --max-workers=1 :modules:create_misc_and_things:neoforge/1.21.1:compileJava

## Control surface

sprinkler water tank contents and stored item count, brass speaker / card reader / card scripter block telemetry.

Target classes are never imported at compile time; the provider resolves public members
reflectively, so optional transitive libraries cannot break class loading.

## GUI_UNSUPPORTED

Card programming (card reader/scripter) is GUI_UNSUPPORTED: the item payload is written by menu code and no public API exposes the card contents. Sprinkler range upgrades are item-driven.
