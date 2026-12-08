# Tandem Compat - Create: Central Kitchen (NeoForge 1.21.1)

Upstream artifact used for this adapter:

- mod id: `create_central_kitchen`
- version: `2.6.2b`
- source: https://modrinth.com/mod/create-central-kitchen/version/qZxkZR8W (Modrinth, verified 2026-12-08)

## Build

Place the target jar and a Create 6.0.x jar into `libs/` (both compile-only and never
committed), then run only this module:

    gradlew --max-workers=1 :modules:create_central_kitchen:neoforge/1.21.1:compileJava

## Control surface

none at block level: the mod contains only mixins that extend Farmer's Delight / Brewin' And Chewin / Extra Delight blocks; the affected block entities are owned by those mods and are already covered by their own adapters where present.

Target classes are never imported at compile time; the provider resolves public members
reflectively, so optional transitive libraries cannot break class loading.

## GUI_UNSUPPORTED

GUI_UNSUPPORTED: no block entity class, block class or public API is declared by this mod. All behaviour is injected through mixins into third-party block entities (DeployerBlockEntityAccessor, CookingPotBlockEntityMixin, KegBlockEntityMixin, ...), so there is no stable public surface to control.
