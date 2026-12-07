# ATM10 5.4 distribution slot

Metadata only. Do not commit built jars here.

## Pack target

| Field | Value |
| --- | --- |
| Pack | All the Mods 10, version 5.4 |
| Minecraft | 1.21.1 |
| Loader | NeoForge |
| NeoForge | 21.1.215 (per `Atm10.json`) |
| Tandem core | 0.1.x (`tandem_version_range=[0.1.0,1.0.0)`) |

## Expected adapter jars

Only jars built for **NeoForge 1.21.1**, for example:

```
tandem-compat-<mod>-neoforge-1.21.1-<adapterVersion>.jar
```

Do not put Fabric/Forge or other Minecraft-version jars in this pack.

## Install

1. Confirm the pack and Tandem core versions above.
2. Drop the matching adapter jar into the instance `mods/` directory.
3. Confirm the target mod versions against `docs/VERSION-MATRIX.md`.
4. Keep the Tandem core jar and target mod jars from their normal sources; they are not shipped in
   a compat pack.

## Release files (generated, not committed)

- `SHA256SUMS`
- `release-notes.md`

## Priority

Modpack-shipped jar > compat pack zip > single manual jar. Never auto-download third-party jars.
