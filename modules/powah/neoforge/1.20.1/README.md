# UNSUPPORTED: Powah (NeoForge 1.20.1)

**Status: UNSUPPORTED — no NeoForge 1.20.1 artifact exists.**

Modrinth query used (2026-12-09):

```
https://api.modrinth.com/v2/project/powah/version?loaders=["neoforge"]&game_versions=["1.20.1"]
```

Result: **0 versions**. The complete 1.20.1 version list (24 entries) contains only
`forge` and `fabric` loaders, for example:

| Version | Loaders | File |
| --- | --- | --- |
| 5.0.11-forge | forge | `Powah-5.0.11.jar` |
| 5.0.11-fabric | fabric | `Powah-5.0.11.jar` |

Powah did not publish a NeoForge 1.20.1 build (NeoForge support starts on the 1.20.6/1.21
lines). The Forge 1.20.1 adapter in `tandem-compat-1201` targets the forge-tagged 5.0.x
jar; this NeoForge repository intentionally does not mislabel it as a NeoForge artifact.

Project page: https://modrinth.com/mod/powah/versions?g=1.20.1
