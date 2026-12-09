# thermal_locomotion (Forge 1.20.1) - NO BLOCK-ENTITY CONTROL SURFACE

Thermal Locomotion **does have** a Forge 1.20.1 artifact on Modrinth
(`thermal_locomotion-1.20.1-11.0.1.19.jar`, 11.0.1), but it adds minecart **entities**
only (Energy/Fluid/Underwater Minecart) plus their items and menus. It registers no block
entities:

```
jar tf thermal_locomotion-1.20.1-11.0.1.19.jar | grep -i 'block/entity'
-> (no matches)
```

`MachineControlProvider` only sees block entities, so no module is produced. Minecart
control would need an entity control contract, which Tandem does not expose yet.

Project page: https://modrinth.com/mod/thermal-locomotion