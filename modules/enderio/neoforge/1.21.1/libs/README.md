# `libs/` for this module

EnderIO 8.0.7 ships base/machines as nested `META-INF/jarjar` jars. Extract them here:

```
libs/com.enderio.enderio-base-8.0.7-alpha.jar
libs/com.enderio.enderio-machines-8.0.7-alpha.jar
```

EnderIO also requires the separate `endercore` mod. ATM10 5.4 does not contain an
`endercore-8.0.7-alpha` jar; this module compiles against EnderCore 8.2.14 for the
`EnderBlockEntity` superclass and needs the real EnderCore jar at runtime:

```
libs/com.enderio.endercore-8.2.14-beta.jar   # compile-only fallback
```

`libs/` is git-ignored; these jars are `compileOnly` and are never shaded into the adapter.