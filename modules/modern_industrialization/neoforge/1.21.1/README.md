# Tandem Compat - Modern Industrialization (NeoForge 1.21.1)

Adapter for **Modern Industrialization 2.4.x** (ATM10 5.4 ships `Modern-Industrialization-2.4.0`).
Target range `[2.4,3)`.

The same provider also covers **Extended Industrialization** and **Industrialization Overdrive**
machines because those addons register subclasses of `aztech.modern_industrialization.machines.MachineBlockEntity`.

## Build

Put the compile-only jar in `libs/` (git-ignored):

```
libs/Modern-Industrialization-2.4.0.jar
```

Then:

```bash
./gradlew :modules:modern_industrialization:neoforge:1.21.1:build
```

Output: `build/libs/tandem-compat-modern_industrialization-neoforge-1.21.1-0.1.0.jar`.

## Controls

| Control id | Kind | Meaning |
| --- | --- | --- |
| `modern_industrialization.facing` | indicator | machine facing |
| `modern_industrialization.output_side` | dropdown | output side (`north/east/south/west`, plus `up/down` when the machine allows vertical output) |
| `modern_industrialization.extract_items` | toggle | item auto-extract |
| `modern_industrialization.extract_fluids` | toggle | fluid auto-extract |
| `modern_industrialization.active` | indicator | active recipe state |
| `modern_industrialization.redstone_allows` | indicator | whether redstone currently allows operation |
| `modern_industrialization.redstone_high` | indicator | redstone signal high |
| `modern_industrialization.overdrive` | indicator | overdrive state (when the component exists) |
| `modern_industrialization.energy` / `.energy_capacity` | indicator | stored/capacity EU |
| `modern_industrialization.progress` | indicator | recipe progress (0..1), active-recipe flag |
| `modern_industrialization.recipe_eu` / `.base_recipe_eu` | indicator | current/base recipe EU/t |
| `modern_industrialization.inventory` | indicator | item/fluid input/output slot counts |
| `modern_industrialization.upgrade` | indicator | installed upgrade item and max EU/t bonus |

All writes go through the public `OrientationComponent` fields the MI GUI edits; the adapter never
reads or writes NBT.

## Limits

- MI has one output side plus item/fluid auto-extract switches, not a full per-side push/pull map.
  Only those switches are exposed.
- The redstone control module is item-based and has no public mode setter; only the current
  "redstone allows operation" state is reported.
- Upgrade installation is read-only (the adapter does not consume or fabricate upgrade items).
- Build-verified only; in-game smoke testing is pending.
