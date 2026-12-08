# `libs/` — compile-only target jars

Place these files here before building (never committed; `.gitignore` covers `modules/*/*/*/libs/*.jar`).

| File | Source | SHA-256 |
|---|---|---|
| `gtceu-1.21.1-7.0.2.jar` | Modrinth `gregtechceu-modern` 7.0.2 | `c09a550523e931342a575193cbaad2e4b643e5de2cefe280cd1de540022c6388` |
| `ldlib-neoforge-1.21.1-1.0.35.a.jar` | Modrinth `ldlib` 1.0.35.a | `6e95c29c650884b248038f45f086c6f6bd54fcc2a4ae9cf1034a4080ebaea052` |
| `configuration-neoforge-1.21.1-3.1.1.jar` | Modrinth `configuration` 3.1.1 | `b903cc326e10af63226c7a45571bda1e0cf88b978c9920275806e852bcd92bc1` |

**Do not use LDLib 1.0.41+**: it removed `com.lowdragmc.lowdraglib.syncdata.IEnhancedManaged`,
which GregTech 7.0.2 still implements, so 1.0.41 cannot compile (or run) against GT 7.0.2.

These jars are never shaded into the adapter jar; at runtime the pack supplies them.
