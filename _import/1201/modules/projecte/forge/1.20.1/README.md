# projecte (Forge 1.20.1) - UNSUPPORTED

No adapter is produced. The main ProjectE project is not published on Modrinth, so the
required upstream check cannot confirm a Forge 1.20.1 artifact there.

## Evidence (checked 2026-12-09)

```
GET https://api.modrinth.com/v2/project/projecte/version
    ?game_versions=%5B%221.20.1%22%5D&loaders=%5B%22forge%22%5D
-> HTTP 404

GET https://api.modrinth.com/v2/project/projecte
-> HTTP 404
```

Search results only return third-party add-ons (ProjectE Integration, ProjectE+,
KubeJS ProjectE Fork), not the mod itself. The mod is distributed through CurseForge
(https://www.curseforge.com/minecraft/mc-mods/projecte), which is outside the requested
Modrinth evidence check. Re-check with a CurseForge API key before adding a module.

`modules/projecte/forge/1.20.1/` intentionally has no `build.gradle`.