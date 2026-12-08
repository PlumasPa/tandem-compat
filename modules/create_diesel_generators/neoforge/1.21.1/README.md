# Tandem Compat - Create: Diesel Generators (NeoForge 1.21.1)

Upstream artifact used for this adapter:

- mod id: `createdieselgenerators`
- version: `1.21.1-1.3.16`
- source: https://modrinth.com/mod/create-diesel-generators/version/yzsE99E2 (Modrinth, verified 2026-12-08)

## Build

Place the target jar and a Create 6.0.x jar into `libs/` (both compile-only and never
committed), then run only this module:

    gradlew --max-workers=1 :modules:create_diesel_generators:neoforge/1.21.1:compileJava

## Control surface

generated speed, burner heat, engine analog signal 0-15, engine upgrade dropdown (EMPTY/SILENCER/TURBOCHARGER), engine and tank fuel contents, pumpjack oil amount / pipe length / started state, kinetic telemetry.

Target classes are never imported at compile time; the provider resolves public members
reflectively, so optional transitive libraries cannot break class loading.

## GUI_UNSUPPORTED

Fuel-type registration and the modular-engine cylinder layout are GUI_UNSUPPORTED: fuel types are data-driven recipes and the engine block layout has no public per-cylinder setter.
