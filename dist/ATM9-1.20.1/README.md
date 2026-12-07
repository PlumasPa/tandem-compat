# ATM9 1.20.1 distribution slot — blocked

Metadata only. Do not commit built jars here.

## Pack target

| Field | Value |
| --- | --- |
| Pack | All the Mods 9 |
| Minecraft | 1.20.1 |
| Loader | Forge (ATM9 line) |
| Tandem core | not yet available for 1.20.1 |

## Status: blocked

The current Tandem core targets Minecraft 1.21.1 / NeoForge 21.1.x. There is no 1.20.1 core or
`tandem-api` artifact to compile against, and ATM9 uses the legacy Forge loader, which needs its own
module toolchain. No adapter can be built for this slot yet.

Unblock criteria:

- [ ] Tandem core published for 1.20.1 + Forge (or a supported 1.20.1 NeoForge baseline).
- [ ] `tandem-api` major compatible with the 1.20.1 core.
- [ ] A `_template` port for the Forge 1.20.1 toolchain.
- [ ] Research results for the target mod version shipped by ATM9.

## Expected adapter jars (future)

```
tandem-compat-<mod>-forge-1.20.1-<adapterVersion>.jar
```

Do not place 1.21.1/NeoForge jars in this slot.

## Priority

Modpack-shipped jar > compat pack zip > single manual jar. Never auto-download third-party jars.
