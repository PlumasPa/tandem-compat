# Tandem Compat - Create Ore Excavation (NeoForge 1.21.1)

Upstream artifact used for this adapter:

- mod id: `createoreexcavation`
- version: `1.21.1-1.6.8`
- source: https://modrinth.com/mod/create-ore-excavation/version/tivxiPTo (Modrinth, verified 2026-12-08)

## Build

Place the target jar and a Create 6.0.x jar into `libs/` (both compile-only and never
committed), then run only this module:

    gradlew --max-workers=1 :modules:create_ore_excavation:neoforge/1.21.1:compileJava

## Control surface

refresh excavation recipe (public updateRecipe), installed drill item, extractor tank contents, generic kinetic telemetry and Create scroll values.

Target classes are never imported at compile time; the provider resolves public members
reflectively, so optional transitive libraries cannot break class loading.

## GUI_UNSUPPORTED

Vein selection and drill-head replacement are GUI_UNSUPPORTED: vein choice is a server recipe lookup performed during updateRecipe and there is no public setter for a specific vein.
