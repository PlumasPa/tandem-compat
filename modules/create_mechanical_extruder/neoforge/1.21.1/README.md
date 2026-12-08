# Tandem Compat - Create: Mechanical Extruder (NeoForge 1.21.1)

Upstream artifact used for this adapter:

- mod id: `create_mechanical_extruder`
- version: `1.21.1-2.2.2-6.0.10`
- source: https://modrinth.com/mod/create-mechanical-extruder/version/fFDOEXAA (Modrinth, verified 2026-12-08)

## Build

Place the target jar and a Create 6.0.x jar into `libs/` (both compile-only and never
committed), then run only this module:

    gradlew --max-workers=1 :modules:create_mechanical_extruder:neoforge/1.21.1:compileJava

## Control surface

extruder filter slot, cycles completed, active recipe indicator, one-shot tryProcess, output inventory item count, kinetic speed.

Target classes are never imported at compile time; the provider resolves public members
reflectively, so optional transitive libraries cannot break class loading.

## GUI_UNSUPPORTED

Catalyst / side-block pattern preview and the recipe-requirements list are GUI_UNSUPPORTED: recipe matching is internal and the requirement behaviour only exposes client tooltips.
