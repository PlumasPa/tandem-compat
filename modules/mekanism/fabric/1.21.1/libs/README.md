# `libs/` for this module

Put the matching Fabric target-mod jar here for compile-only access:

```
modules/<mod>/fabric/<mc>/libs/<target-mod>-<mc>-<version>.jar
```

Rules:

- Never commit third-party jars; this directory is git-ignored.
- The jar is `modCompileOnly`; Loom remaps it to the project mappings and it is never shaded into
  the adapter jar.
- Use the exact Fabric loader/Minecraft build the module targets.
- If the adapter needs no target classes (metadata-only integration), this directory may stay
  empty.
- If no trusted Fabric target build exists, do not substitute a NeoForge jar.
