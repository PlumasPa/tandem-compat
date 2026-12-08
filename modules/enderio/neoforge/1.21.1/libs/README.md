# `libs/` — compile-only target jars

Place these files here before building (never committed; `.gitignore` covers `modules/*/*/*/libs/*.jar`).

| File | Source | SHA-256 |
|---|---|---|
| `enderio-8.2.14-beta.jar` | Modrinth `enderio` 8.2.14-beta | `1f6131db148b9bff5faa2c8678bcea0f5e8a097557d65119df7ced8db090856d` |
| `endercore-8.2.14-beta.jar` | extracted from `META-INF/jarjar/com.enderio.endercore-8.2.14-beta.jar` inside the Ender IO jar | `e2cd5e7472baca65e81d8d869e12cfd09eef78b18744af8ae0fcf1f56d46f76e` |
| `GraphLib3-3.0.5.jar` | extracted from `META-INF/jarjar/GraphLib3-3.0.5.jar` inside the Ender IO jar | `35547a93aa2c864ac30c2b59991543e373fc708ee0555de9fc8f3b0a3d9f3f08` |

`MachineBlockEntity` extends EnderCore's `EnderBlockEntity`, so EnderCore must be on the compile
classpath. Extract it with:

```powershell
cd modules/enderio/neoforge/1.21.1/libs
jar xf enderio-8.2.14-beta.jar META-INF/jarjar/com.enderio.endercore-8.2.14-beta.jar META-INF/jarjar/GraphLib3-3.0.5.jar
Move-Item META-INF/jarjar/com.enderio.endercore-8.2.14-beta.jar endercore-8.2.14-beta.jar
Move-Item META-INF/jarjar/GraphLib3-3.0.5.jar GraphLib3-3.0.5.jar
Remove-Item -Recurse META-INF
```

None of these jars are shaded into the adapter jar.
