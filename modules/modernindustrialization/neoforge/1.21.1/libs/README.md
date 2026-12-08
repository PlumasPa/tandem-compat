# `libs/` — compile-only target jar

Place this file here before building (never committed; `.gitignore` covers `modules/*/*/*/libs/*.jar`).

| File | Source | SHA-256 |
|---|---|---|
| `Modern-Industrialization-2.5.14.jar` | Modrinth `modern-industrialization` 2.5.14 | `4325bb5f0ffad602f3d73f2849d94d0abb4344613fc2f21505f1dddf39e5e3b0` |

The adapter targets the 2.5.x public machine-component API; 2.4.x exposes the same classes but is
not claimed by the version gate. The jar is never shaded into the adapter jar.
