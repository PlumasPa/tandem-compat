# ae2wtlib (Forge 1.20.1) - NO BLOCK-ENTITY CONTROL SURFACE

AE2WTLib 15.3.3-forge **does have** a Forge 1.20.1 artifact on Modrinth
(`ae2wtlib-15.3.3-forge.jar`), but it is an item-only addon (wireless terminals and
upgrades). It registers no block entities:

```
jar tf ae2wtlib-15.3.3-forge.jar | grep -i BlockEntity
-> (no matches)
```

`MachineControlProvider` only sees block entities, so no adapter is produced. Item-level
control would require a different Tandem contract (held-item/inventory provider), which
does not exist yet.

Project page: https://modrinth.com/mod/applied-energistics-2-wireless-terminals