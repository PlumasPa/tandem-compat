# thermal_innovation (Forge 1.20.1) - NO BLOCK-ENTITY CONTROL SURFACE

Thermal Innovation **does have** a Forge 1.20.1 artifact on Modrinth
(`thermal_innovation-1.20.1-11.0.1.23.jar`, 11.0.1), but the 1.20.1 build registers no
blocks. Its content is items only (Flux Drill/Saw/Pump/Capacitor/Magnet/Grapple,
Fluid Reservoir, Potion Infuser/Quiver).

## Evidence (checked 2026-12-09)

```
jar tf thermal_innovation-1.20.1-11.0.1.23.jar | grep '/block/'
-> cofh/thermal/innovation/common/block/entity/WirelessChargerBlockEntity.class

javap -p cofh.thermal.innovation.init.registries.TInoBlocks
-> only register(); no block fields
strings over all classes -> no "wireless_charger" id
```

`WirelessChargerBlockEntity` extends `AugmentableBlockEntity` but is never registered to
a block, so it cannot appear in a world. `MachineControlProvider` only sees placed block
entities; no module is produced.

Project page: https://modrinth.com/mod/thermal-innovation