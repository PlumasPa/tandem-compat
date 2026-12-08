# Tandem Compat - AE2 Things

NeoForge 1.21.1 adapter for **AE2 Things** (`ae2things`). The adapted mod is optional at runtime;
the Tandem core is required. The target jar is compile-only and is never bundled.

- Adapter version: `0.1.0`
- Provider id: `tandem-compat:ae2things`
- Target range: `[1.4,2)`
- Compiled against: `ae2things-1.4.2-beta.jar`, AE2 `19.2.17`
- Upstream: <https://github.com/Technici4n/AE2Things-Forge/releases/tag/1.4.2-beta> (asset
  `ae2things-1.4.2-beta.jar`, published 2024-08-17), CurseForge project
  <https://www.curseforge.com/minecraft/mc-mods/ae2-things-forge> (file id 5637783)

## Controls

None. The provider is intentionally inert.

`GUI_UNSUPPORTED` reason: AE2 Things 1.4.2-beta registers only DISK storage items
(`io.github.projectet.ae2things.item.DISKDrive` and `IDISKCellItem` implementations) and no
`BlockEntity` or `AbstractContainerMenu`. Tandem controls are attached to a block/menu context, so
there is no server control surface to expose. Missing concrete classes: a block entity class and a
menu class in `io.github.projectet.ae2things`. Cell configuration through item components is not
rewritten from the adapter.

## Verification

`javac --release 21` against `ae2things-1.4.2-beta.jar`, `appliedenergistics2-19.2.17.jar`,
NeoForge 21.1.215 and `libs/tandem-api-1.0.0.jar` succeeded on 2026-12-08. A full Gradle run was
not possible in this worktree because the Gradle daemon could not allocate its heap
(windows page-file/OOM); no compile errors were reported by javac.
