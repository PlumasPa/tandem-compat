# Version matrix

One row per adapter module. Filled from the research subagent; leave rows out until the
corresponding module exists. See `docs/ADDING-A-COMPAT.md` for naming rules.

| Mod | Loader | MC version | Adapter version | Tandem core range | tandem-api | Target mod range | Status | Notes |
| --- | --- | --- | --- | --- | --- | --- | --- | --- |
| mekanism | neoforge | 1.21.1 | 0.1.0 | [0.1.0,1.0.0) | 1.0.0 | [10.7,11) | testing | Built 2026-12-07. Compiles against Mekanism 10.7.17.83 (ATM10 5.4). Controls: `mekanism.side.<side>`, `mekanism.side.<transmission>.<side>`, `mekanism.eject[.<side>]`, `mekanism.strict_input` via `ISideConfiguration`/`TileComponentConfig`. Build-verified only; no in-game run yet. |
| ae2 | neoforge | 1.21.1 | 0.1.0 | [0.1.0,1.0.0) | 1.0.0 | [19.2,20) | testing | Built 2026-12-07. Compiles against AE2 19.2.17 (ATM10 5.4). Controls: `ae2.filter.<n>`, `ae2.setting.<name>` (and `ae2.setting.<side>.<name>` on duplicate names) via `IPartHost`/`IConfigInvHost`/`IConfigurableObject`. Covers import/export/storage bus filters and part settings. Build-verified only; no in-game run yet. |
| recipe-jei | neoforge | 1.21.1 | 0.1.0 | [0.1.0,1.0.0) | 1.0.0 | [19,20) | testing | Built 2026-12-07 against JEI 19.25.1.332. `RecipeProvider` via `IModPlugin.onRuntimeAvailable`; public JEI API only, no `mezz.jei.common.Internal`. Client-only. |
| recipe-emi | neoforge | 1.21.1 | 0.1.0 | [0.1.0,1.0.0) | 1.0.0 | [1.1,2) | testing | Built 2026-12-07 against EMI 1.1.22. `RecipeProvider` via public EMI API. Client-only. |
| recipe-mekanism | neoforge | 1.21.1 | 0.1.0 | [0.1.0,1.0.0) | 1.0.0 | [10.7,11) | testing | Built 2026-12-07 against Mekanism 10.7.17.83. `RecipeProvider` via `ItemStackIngredient`/`getOutputDefinition`; server-side. |

<!--
Status values: research | planned | wip | blocked | testing | released | template
Columns:
  Mod                  target mod key (for example mekanism)
  Loader               neoforge | forge | fabric
  MC version           target Minecraft version (for example 1.21.1)
  Adapter version      compat_adapter_version
  Tandem core range    tandem version range from neoforge.mods.toml
  tandem-api           compiled API version (major must match and minor must not exceed core)
  Target mod range     compat_target_mod_range
  Status               see above
  Notes                pack, machine coverage, blockers
-->
