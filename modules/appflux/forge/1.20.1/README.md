# appflux (Forge 1.20.1) - NO BLOCK-ENTITY CONTROL SURFACE

AppliedFlux 1.20-1.3.7-forge **does have** a Forge 1.20.1 artifact on Modrinth
(`AppliedFlux-1.20-1.3.7-forge.jar`), but it adds no block entities of its own:

```
jar tf AppliedFlux-1.20-1.3.7-forge.jar | grep BlockEntity
-> com/glodblock/github/appflux/mixins/MixinChargerBlockEntity.class
   com/glodblock/github/appflux/mixins/MixinCreativeEnergyCellBlockEntity.class
```

These are mixins into AE2 block entities; they do not register `appflux:*` block entity
types. `MachineControlProvider` only sees block entities, so there is nothing to attach
to without hijacking AE2's own provider. No module is produced.

Project page: https://modrinth.com/mod/appflux