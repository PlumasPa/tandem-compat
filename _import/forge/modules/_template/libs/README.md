# Compile-only target jar (template)

Put the matching target mod jar here before building an adapter that imports target classes:

```
modules/<mod>/forge/<mc>/libs/<target-mod>.jar
```

- Never commit it; `libs/*.jar` is git-ignored.
- It is `compileOnly`: not packaged into the adapter jar.
- It must be built for **Forge 1.21.1**, not NeoForge or another Minecraft version.
- The target dependency stays `mandatory=false` in `mods.toml`.
- With `compat_target_required=true`, the module's code tasks are skipped until this directory
  contains a jar; the `build` task itself still succeeds.
