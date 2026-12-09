# croptopia (Forge 1.20.1) - UNSUPPORTED

No adapter is produced. The main Croptopia project is not published on Modrinth.

## Evidence (checked 2026-12-09)

```
GET https://api.modrinth.com/v2/project/croptopia/version
    ?game_versions=%5B%221.20.1%22%5D&loaders=%5B%22forge%22%5D
-> HTTP 404
```

Search results only return compat add-ons (Croptopia Delight, CTOV - Croptopia compat,
Farmer's (Delight) Croptopia, ...), not the mod itself. The mod lives on CurseForge
(https://www.curseforge.com/minecraft/mc-mods/croptopia), outside the Modrinth check.

`modules/croptopia/forge/1.20.1/` intentionally has no `build.gradle`.