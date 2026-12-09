# Compile-only target jars (Entangled, Forge 1.21.1)

Place the matching **Forge** jars here before building:

```
entangled-1.3.21a-forge-mc1.21.jar
supermartijn642corelib-1.1.27-forge-mc1.21.jar
supermartijn642configlib-1.1.8-forge-mc1.21.jar
```

Sources (Modrinth, verified 2026-12-09):

- `entangled` 1.3.21a-forge-mc1.21
- `supermartijn642s-core-lib` 1.1.27-forge-mc1.21 (required by Entangled)
- `supermartijn642s-config-lib` 1.1.8-forge-mc1.21 (required by Entangled)

All three are required at runtime for Entangled itself to load. They are compile-only here,
git-ignored and never bundled into the adapter jar.
