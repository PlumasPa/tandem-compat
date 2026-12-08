# Tandem Compat - Create Jetpack (NeoForge 1.21.1)

Upstream artifact used for this adapter:

- mod id: `create_jetpack`
- version: `5.2.1`
- source: https://modrinth.com/mod/create-jetpack/version/sCwiqLqq (Modrinth, verified 2026-12-08)

## Build

Place the target jar and a Create 6.0.x jar into `libs/` (both compile-only and never
committed), then run only this module:

    gradlew --max-workers=1 :modules:create_jetpack:neoforge/1.21.1:compileJava

## Control surface

none at block level: this is an equipment mod (jetpack item + client flight handling); it declares no block entity.

Target classes are never imported at compile time; the provider resolves public members
reflectively, so optional transitive libraries cannot break class loading.

## GUI_UNSUPPORTED

GUI_UNSUPPORTED: the jetpack is worn equipment, not a machine. Thrust, hover and air-fuel state live on the player/item and are only exposed to the client. The module registers no controls and stays inert beyond the block gate.
