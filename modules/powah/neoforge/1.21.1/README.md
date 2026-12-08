# Tandem Compat - Powah (NeoForge 1.21.1)

Adapter for **Powah 6.2.x** (ATM10 5.4 ships `Powah-6.2.7`). Target range `[6.2,7)`.

## Build

Put the compile-only jars in `libs/` (git-ignored):

```
libs/Powah-6.2.7.jar
libs/cloth-config-15.0.140-neoforge.jar
libs/guideme-21.1.15.jar
```

Then:

```bash
./gradlew :modules:powah:neoforge:1.21.1:build
```

## Controls

| Control id | Kind | Meaning |
| --- | --- | --- |
| `powah.energy.stored|capacity` | indicator | internal FE buffer |
| `powah.side.<north|east|south|west|up|down>` | dropdown | ALL / EXTRACT / RECEIVE / NONE |
| `powah.generation` | indicator | generator output rate |
| `powah.burning` | indicator | furnator/magmator burn state |
| `powah.reactor.built|running|production|consumption` | indicator | reactor telemetry |
| `powah.reactor.gen_mode` | toggle | reactor generator mode |

## Limits

- Powah's internal energy buffer is reported as-is; the adapter does not move FE between blocks.
- Side transfer modes are written through the public `SideConfig#setType` API.
- Reactor generator mode uses the public `setGenModeOn` API.
- No NBT writes, no `Screen` clicks, no target classes bundled.
