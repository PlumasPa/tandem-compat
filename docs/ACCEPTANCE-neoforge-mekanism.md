# Acceptance: NeoForge 1.20.1 Mekanism adapter

Date: 2026-12-09

Loader: `net.neoforged:forge:1.20.1-47.1.106` (NeoForge 1.20.1, legacy
`net.minecraftforge.*` packages). Server reports `Loader: neoforge 47.1.106`.

## Build

```
gradlew :modules:mekanism:neoforge:1.20.1:jar
BUILD SUCCESSFUL
Artifact: modules/mekanism/neoforge/1.20.1/build/libs/
          tandem-compat-mekanism-neoforge-1.20.1-0.1.0.jar
reobfJar ran as the finalizer.
```

## Runtime

Pack: `testpacks-1201/neoforge/mods`
- `tandem-0.1.0+mc1.20.1.jar`
- `Mekanism-1.20.1-10.4.16.80.jar`
- `mixinextras-forge-0.2.0.jar`
- `tandem-compat-mekanism-neoforge-1.20.1-0.1.0.jar`

Driver: `tools/accept-neoforge-mekanism.ps1`.

```
[neoforge] BOOT OK: Done (3.492s)!
=== tandem compat list ===
  === Tandem compat providers ===
    id=tandem-compat:mekanism mod=mekanism version=0.1.0 api=1.0.0 priority=0

=== describe ===
  controls=24
    mekanism.status kind=INDICATOR value=mekanism:enrichment_chamber
    mekanism.active kind=TOGGLE value=false
    mekanism.energy kind=INDICATOR value=0 / 20000
    mekanism.side.InventoryNetwork.LEFT kind=DROPDOWN value=INPUT
    ...
    mekanism.redstone.mode kind=DROPDOWN value=DISABLED

=== invoke ===
  set HIGH -> {"ok":true, ..., "provider":"tandem-compat:mekanism",
               "control":"mekanism.redstone.mode", ...}
  readback mekanism.redstone.mode=HIGH
```

Raw report: `testpacks-1201/_logs/neoforge-compat-mekanism.log`.
