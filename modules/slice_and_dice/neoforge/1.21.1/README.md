# Tandem Compat - Create Slice & Dice (NeoForge 1.21.1)

Upstream artifact used for this adapter:

- mod id: `sliceanddice`
- version: `4.3.4`
- source: https://modrinth.com/mod/slice-and-dice/version/D6mQaFRW (Modrinth, verified 2026-12-08)

## Build

Place the target jar and a Create 6.0.x jar into `libs/` (both compile-only and never
committed), then run only this module:

    gradlew --max-workers=1 :modules:slice_and_dice:neoforge/1.21.1:compileJava

## Control surface

slicer held blade, can-process and correct-direction indicators, kinetic speed, sprinkler tank contents, generic Create filter and scroll-value behaviours.

Target classes are never imported at compile time; the provider resolves public members
reflectively, so optional transitive libraries cannot break class loading.

## GUI_UNSUPPORTED

Slicer blade insertion and the sprinkler filter/range configuration are GUI_UNSUPPORTED: blade placement goes through the menu and the sprinkler behaviour exposes no public setter.
