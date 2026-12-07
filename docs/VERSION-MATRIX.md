# Version matrix

One row per adapter module. Filled from the research subagent; leave rows out until the
corresponding module exists. See `docs/ADDING-A-COMPAT.md` for naming rules.

| Mod | Loader | MC version | Adapter version | Tandem core range | tandem-api | Target mod range | Status | Notes |
| --- | --- | --- | --- | --- | --- | --- | --- | --- |

<!--
Status values: research | planned | wip | blocked | testing | released | template
Columns:
  Mod                  target mod key (for example mekanism)
  Loader               neoforge | forge | fabric
  MC version           target Minecraft version (for example 1.21.1)
  Adapter version      compat_adapter_version
  Tandem core range    tandem version range from neoforge.mods.toml
  tandem-api           compiled API version (major is the hard gate)
  Target mod range     compat_target_mod_range
  Status               see above
  Notes                pack, machine coverage, blockers
-->
