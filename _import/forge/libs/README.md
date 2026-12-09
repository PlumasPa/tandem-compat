# `libs/` — compile-time API contract

`tandem-api-<version>.jar` is the first-party public API contract from the sibling `tandem`
repository. It is tracked because every compat module compiles against it, and it is **not** a
third-party mod jar.

At runtime the installed `tandem` core mod supplies these classes (core embeds the API). Compat jars
must never bundle or shade them.

## Refresh

From the sibling repository:

```bash
cd ../tandem
./gradlew :api:jar
cp api/build/libs/tandem-api-1.0.0.jar ../tandem-compat-forge/libs/
```

Then update `tandem_api_version` in `gradle.properties` and re-check `COMPILED_API_VERSION` in each
adapter entry class.

## Rules

- Do not put target-mod jars here; they belong in `modules/<mod>/forge/<mc>/libs/`.
- Do not add arbitrary third-party jars. Only the first-party API contract is tracked.
- Keep the version in the file name aligned with `tandem_api_version`.
- The jar is loader-neutral; the Forge and NeoForge repositories can use the same file.
