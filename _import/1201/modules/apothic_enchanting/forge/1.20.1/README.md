# apothic-enchanting (Forge 1.20.1) - UNSUPPORTED

No Forge 1.20.1 adapter is produced. Apothic Enchanting has no Forge 1.20.1 file on
Modrinth.

## Evidence (checked 2026-12-09)

```
GET https://api.modrinth.com/v2/project/apothic-enchanting/version
-> all releases use loader "neoforge"; 1.20.1 releases = 0

GET https://api.modrinth.com/v2/project/apothic-enchanting/version
    ?game_versions=%5B%221.20.1%22%5D&loaders=%5B%22forge%22%5D
-> []
```

Project page: https://modrinth.com/mod/apothic-enchanting

`modules/apothic_enchanting/forge/1.20.1/` intentionally has no `build.gradle`, so the
aggregator does not include it and no jar is produced. Do not substitute a NeoForge jar.