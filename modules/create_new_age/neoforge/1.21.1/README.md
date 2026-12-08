# Tandem Compat - Create: New Age (NeoForge 1.21.1)

Upstream artifact used for this adapter:

- mod id: `create_new_age`
- version: `1.2.0+mc1.21.1`
- source: https://modrinth.com/mod/create-new-age/version/IwtuwMZy (Modrinth, verified 2026-12-08)

## Build

Place the target jar and a Create 6.0.x jar into `libs/` (both compile-only and never
committed), then run only this module:

    gradlew --max-workers=1 :modules:create_new_age:neoforge/1.21.1:compileJava

## Control surface

kinetic speed, generated speed, motor speed scroll value, needs-power toggle, heat get/set for heaters/heat pumps/reactor rods, stored energy on the energiser.

Target classes are never imported at compile time; the provider resolves public members
reflectively, so optional transitive libraries cannot break class loading.

## GUI_UNSUPPORTED

Heat values that are only computed client-side (solar plate focus, reactor control rods) and the electric-wire colour GUI stay GUI_UNSUPPORTED. No public per-face energy limit setter exists.
