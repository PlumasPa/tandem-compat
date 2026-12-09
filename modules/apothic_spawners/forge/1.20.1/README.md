# apothic-spawners (Forge 1.20.1) - UNSUPPORTED

No Forge 1.20.1 adapter is produced. Apothic Spawners has no Forge 1.20.1 file on
Modrinth.

## Evidence (checked 2026-12-09)

```
GET https://api.modrinth.com/v2/project/apothic-spawners/version
    ?game_versions=%5B%221.20.1%22%5D&loaders=%5B%22forge%22%5D
-> []
```

All published releases on Modrinth declare loader `neoforge`; 1.20.1 releases = 0.
Project page: https://modrinth.com/mod/apothic-spawners

`modules/apothic_spawners/forge/1.20.1/` intentionally has no `build.gradle`.