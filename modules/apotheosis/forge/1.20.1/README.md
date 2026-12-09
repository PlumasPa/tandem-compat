# tandem-compat-apotheosis (Forge 1.20.1)

Target: Apotheosis 7.4.8. Gate: `apotheosis` `[7.0,8.0)`.

## Compile inputs (`libs/`, compile-only, not committed)

- `Apotheosis-1.20.1-7.4.8.jar`

Runtime dependencies: Placebo 8.6.x, Apothic Attributes 1.3.x (declared by Apotheosis).

## Control surface

Apotheosis replaces the vanilla monster spawner with `ApothSpawnerTile`; its upgrade flags are
public fields.

- `apotheosis.spawner.ignore_players` — spawner ignores nearby players.
- `apotheosis.spawner.ignore_conditions` — ignore spawn conditions.
- `apotheosis.spawner.redstone_control` — require a redstone signal.
- `apotheosis.spawner.ignore_light` — ignore light level.
- `apotheosis.spawner.no_ai` — spawned mobs have no AI.
- `apotheosis.spawner.silent` — silent spawns.
- `apotheosis.spawner.baby` — spawn babies.
- `apotheosis.spawner.flags` — read-only summary (`n/7`).

## GUI_UNSUPPORTED

- **Spawn count, min/max delay, spawn range, entity type.** These live in the private
  `BaseSpawner` fields (`spawnCount`, `minSpawnDelay`, `maxSpawnDelay`, `spawnRange`,
  `nextSpawnData`) in 7.4.8 with no public setter.
- **Spawner stat modifiers (eterna/quanta/arcana etc.).** `SpawnerStats` entries are applied
  through the `SpawnerModifier` item-use code path (`SpawnerModule.handleUseItem`); the tile keeps
  no public modifier map or setter.
- **Boss spawner configuration.** `BossSpawnerBlock$BossSpawnerTile` derives its boss data from
  the block entity NBT written when the structure is placed; no public setter.
