# Ars Nouveau adapter (NeoForge 1.20.1)

Target: `ars_nouveau` 4.12.x, NeoForge 1.20.1. Built against
`ars_nouveau-1.20.1-4.12.7-all.jar`.

## Compile inputs (`libs/`, compile-only, not committed)

- `ars_nouveau-1.20.1-4.12.7-all.jar`
- `geckolib-forge-1.20.1-4.4.4.jar` (Ars Nouveau jar-in-jar)
- `mixinextras-forge-0.2.0-beta.8.jar` (Ars Nouveau jar-in-jar)

## Controls

| Control | Kind | Notes |
| --- | --- | --- |
| `ars_nouveau.source.status` | indicator | source, max, percent, transfer rate, accept |
| `ars_nouveau.imbuement.status` | indicator | input, recipe, pedestal count, draining, source |
| `ars_nouveau.imbuement.pedestals` | indicator | pedestal count/filled |
| `ars_nouveau.apparatus.status` | indicator | input, crafting flag, pedestal count, craftable |
| `ars_nouveau.apparatus.craft` | button (destructive) | public `attemptCraft` |
| `ars_nouveau.ritual.status` | indicator | ritual id/name, running/done/progress, source cost, off, can-start |
| `ars_nouveau.ritual.enabled` | toggle | pauses/resumes the brazier tick via public `isOff` |
| `ars_nouveau.ritual.start` | button (destructive) | public `startRitual(player)` |
| `ars_nouveau.crop.status` | indicator | crop, age/max, mature, soil |
| `ars_nouveau.crop.harvest` | button (destructive) | breaks a mature crop |

Ars Nouveau 4.x differs from the 1.21.1 5.x line in two places the adapter handles
explicitly: `ImbuementTile#getRecipeNow()` returns an `IImbuementRecipe` (not a
`RecipeHolder`), and `ImbuementTile` exposes its input as the public `stack` field.
`AbstractSourceMachine` has no `canProvideSource()`, so only `canAcceptSource()` is
reported.

## Deliberately unsupported

- Ritual creation/tablet insertion: the ritual object is installed by the normal item interaction.
  The adapter can pause, resume and start an existing ritual, but does not fabricate one.
- Source transfer/set: only status is exposed; source movement is done by Ars machines.
- Item movement inside imbuement/apparatus inventories: no public insert/extract API is used;
  requests for such GUI controls return `GUI_UNSUPPORTED`.
- Sorcelink/relay-specific modes and spell crafting screens are not covered.

## Build

```powershell
.\gradlew.bat -g E:\001MyWorkSpace\MC\gradle-home --no-daemon --max-workers=1 `
  :modules:ars_nouveau:neoforge:1.20.1:jar
```

Output (reobfuscated): `build/libs/tandem-compat-ars_nouveau-neoforge-1.20.1-0.1.0.jar`.
