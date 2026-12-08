# `libs/` for this module

Put the matching target-mod jar here for compile-only access:

```
modules/<mod>/<loader>/<mc>/libs/<target-mod>.jar
```

Rules:

- Never commit third-party jars; this directory is git-ignored.
- The jar is `compileOnly`; it is never shaded into the adapter jar.
- Use the exact loader/Minecraft build the module targets.
- If the adapter needs no target classes (metadata-only integration), this directory
  may stay empty.
