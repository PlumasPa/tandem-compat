# flux-networks (Forge 1.20.1) - UNSUPPORTED

No adapter is produced. Flux Networks is not published on Modrinth under its own slug.

## Evidence (checked 2026-12-09)

```
GET https://api.modrinth.com/v2/project/fluxnetworks/version
    ?game_versions=%5B%221.20.1%22%5D&loaders=%5B%22forge%22%5D
-> HTTP 404
GET https://api.modrinth.com/v2/project/flux-networks/version
    ?game_versions=%5B%221.20.1%22%5D&loaders=%5B%22forge%22%5D
-> HTTP 404
```

Only `flux-network-fabric` (Fabric) exists on Modrinth. The Forge build is distributed
through CurseForge (https://www.curseforge.com/minecraft/mc-mods/flux-networks), outside
the requested Modrinth evidence check.

`modules/flux_networks/forge/1.20.1/` intentionally has no `build.gradle`.