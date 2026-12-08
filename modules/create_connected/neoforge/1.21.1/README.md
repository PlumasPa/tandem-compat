# Tandem Compat - Create: Connected (NeoForge 1.21.1)

Upstream artifact used for this adapter:

- mod id: `create_connected`
- version: `1.3.4-mc1.21.1`
- source: https://modrinth.com/mod/create-connected/version/nu0SRAzo (Modrinth, verified 2026-12-08)

## Build

Place the target jar and a Create 6.0.x jar into `libs/` (both compile-only and never
committed), then run only this module:

    gradlew --max-workers=1 :modules:create_connected:neoforge/1.21.1:compileJava

## Control surface

kinetic speed, kinetic-battery charge 0-100% (public getBatteryLevel/setBatteryLevel), item-silo / fluid-vessel width and height setters, tank contents, generic Create filter and scroll-value behaviours on clutches, brakes and gearboxes.

Target classes are never imported at compile time; the provider resolves public members
reflectively, so optional transitive libraries cannot break class loading.

## GUI_UNSUPPORTED

Dashboard tile layout, item-silo content filtering through the GUI, and fluid-vessel window styles are GUI_UNSUPPORTED: no public setter for the dashboard grid and no stable public window-type contract under the compatibility gate.
