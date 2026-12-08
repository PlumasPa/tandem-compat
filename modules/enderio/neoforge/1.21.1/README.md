# Tandem Compat - EnderIO (NeoForge 1.21.1)

Adapter for **EnderIO 8.0.x** (ATM10 5.4 ships `enderio-8.0.7-alpha`). Target range `[8.0,8.1)`.

Both the current `MachineBlockEntity` hierarchy and the deprecated `LegacyMachineBlockEntity`
hierarchy are supported.

## Build

EnderIO 8.0.7 ships its modules as nested `META-INF/jarjar` jars. Extract the base and machines
modules into `libs/` (git-ignored):

```
libs/com.enderio.enderio-base-8.0.7-alpha.jar
libs/com.enderio.enderio-machines-8.0.7-alpha.jar
```

EnderIO also requires the separate `endercore` mod. The ATM10 5.4 snapshot does not contain an
`endercore-8.0.7-alpha` jar, so the adapter is compiled against the public EnderCore 8.2.14 class
file for the `EnderBlockEntity` superclass only. Add the matching EnderCore jar to `libs/` and the
instance `mods/` directory; EnderIO itself will not load without it.

```bash
./gradlew :modules:enderio:neoforge:1.21.1:build
```

Output: `build/libs/tandem-compat-enderio-neoforge-1.21.1-0.1.0.jar`.

## Controls

| Control id | Kind | Meaning |
| --- | --- | --- |
| `enderio.side.<side>` | dropdown | per-side `IOMode` (`none`, `push`, `pull`, `both`, `disabled` as supported) |
| `enderio.redstone` | dropdown | `ALWAYS_ACTIVE`, `ACTIVE_WITH_SIGNAL`, `ACTIVE_WITHOUT_SIGNAL`, `NEVER_ACTIVE` |
| `enderio.active` | indicator | active state (current machine hierarchy) |
| `enderio.can_act` | indicator | can-act state (legacy machine hierarchy) |
| `enderio.energy` / `.energy_capacity` / `.max_energy_use` | indicator | FE readouts |
| `enderio.capacitor.installed` | indicator | capacitor present |
| `enderio.capacitor.item` | indicator | installed capacitor item |
| `enderio.capacitor.required` | indicator | whether the machine requires a capacitor |
| `enderio.inventory` | indicator | filled inventory slots / total slots |
| `enderio.state` | indicator | current machine state set (`active`, `no_power`, ...) |

## Limits

- Side controls are limited to modes accepted by `IOConfigurable.supportsIOMode`; unsupported modes
  return `UNSUPPORTED_VALUE` instead of forcing a value.
- Filter/ghost slots, crafting inputs and capacitor insertion are not exposed. Capacitor and
  inventory controls are read-only.
- Legacy machine classes are deprecated in 8.0.7 but kept for existing machines.
- EnderCore 8.0.7 is required at runtime; the adapter is inert if EnderIO is absent and cannot
  compensate for a missing EnderCore dependency.
- Build-verified only; in-game smoke testing is pending.
