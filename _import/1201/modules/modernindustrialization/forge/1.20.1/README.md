# modernindustrialization (Forge 1.20.1) — UNSUPPORTED

No Forge 1.20.1 adapter is produced. Modern Industrialization has no Forge build for
Minecraft 1.20.1; every 1.20.1 release is Fabric-only.

## Evidence (checked 2026-12-09)

1. Modrinth project `modern-industrialization`, filtered by
   `game_versions=["1.20.1"]` and `loaders=["forge"]`, returns **0 versions**:

   ```
   GET https://api.modrinth.com/v2/project/modern-industrialization/version
       ?game_versions=%5B%221.20.1%22%5D&loaders=%5B%22forge%22%5D
   -> []
   ```

2. The same query without the loader filter lists only Fabric releases:
   `1.8.6`, `1.8.5`, `1.8.4`, `1.8.3`, `1.8.2`, `1.8.1`, `1.8.0`, `1.7.4`, ... —
   every entry has `"loaders": ["fabric"]`.

3. The 1.20.1 jar `Modern-Industrialization-1.8.6.jar` contains `fabric.mod.json`
   and bundled Fabric jars under `META-INF/jars/`, and has **no** `META-INF/mods.toml`.

Building a Forge adapter would require a nonexistent Forge jar and would not load on a
Forge 1.20.1 server. Do not substitute a Fabric or NeoForge jar.

## Implication

`modules/modernindustrialization/forge/1.20.1/` intentionally has no `build.gradle`, so
the aggregator does not include it and no jar is produced. The Fabric 1.20.1 line can be
covered by a Fabric adapter in a separate module tree.
