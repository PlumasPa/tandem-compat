# Energy & reactor adapters (NeoForge 1.21.1)

This batch covers the energy, battery and reactor families present in ATM10 5.4. Each adapter is
an independent module under `modules/<mod>/neoforge/1.21.1/` and produces its own
`tandem-compat-<mod>-neoforge-1.21.1-<version>.jar`.

All adapters follow the same contract:

- **Two-stage loading** — `CompatMod`/`CompatGate` have no target-mod imports; the target-aware
  code is only loaded from `CompatBootstrap` after the Tandem API and target version gates pass.
- **Version gate** — the optional dependency range in `neoforge.mods.toml` is read back at runtime
  and checked again by `SimpleVersionRange`.
- **ServerGuard** — every mutating control re-checks server thread, live non-spectator actor,
  same dimension, loaded chunk, 8-block reach and (when present) the AI's live menu.
- **Exception isolation + audit** — provider calls catch `RuntimeException`, return a prefixed
  failure result and log the dimension/position/control id (never the player-supplied text).
- **Public API only** — no NBT writes, no forged GUI packets, no client `Screen` clicks. Where a
  GUI action has no public server setter it is reported as `GUI_UNSUPPORTED` instead of being
  emulated through reflection.

## Modules

| Module | Target build in ATM10 5.4 | Jar |
| --- | --- | --- |
| `powah` | Powah 6.2.7 | `tandem-compat-powah-neoforge-1.21.1-0.1.0.jar` |
| `mekanismgenerators` | Mekanism Generators 10.7.17.83 (Mekanism 10.7.17.83) | `tandem-compat-mekanismgenerators-neoforge-1.21.1-0.1.0.jar` |
| `bigreactors` | Extreme Reactors 2 1.21.1-2.4.26 (ZeroCore 2 1.21.1-2.4.20) | `tandem-compat-bigreactors-neoforge-1.21.1-0.1.0.jar` |
| `draconicevolution` | Draconic Evolution 3.1.4.630 | `tandem-compat-draconicevolution-neoforge-1.21.1-0.1.0.jar` |
| `fluxnetworks` | Flux Networks 8.0.0 | `tandem-compat-fluxnetworks-neoforge-1.21.1-0.1.0.jar` |
| `generatorgalore` | Generator Galore 1.21.1-1.6.3 | `tandem-compat-generatorgalore-neoforge-1.21.1-0.1.0.jar` |

Nuclearcraft has no 1.21.1 build in ATM10 5.4, so no module is created. AppliedFlux, Immersive
Engineering and EnderIO energy blocks were not in this batch; their GUIs are outside the current
public-API scope.

## Controls

### Powah (`tandem-compat:powah`)

| Control | Kind | Meaning |
| --- | --- | --- |
| `powah.energy.stored` | indicator | stored/capacity/percent/transfer/tier |
| `powah.side.<side>` | dropdown | per-face `none/input/output/both` using `SideConfig` (this is how cells charge and discharge) |
| `powah.redstone` | dropdown | `ignore/on/off` redstone policy |
| `powah.generator.status` | indicator | generation rate and burn state |
| `powah.reactor.gen_mode` | toggle | reactor auto-throttle generation mode |
| `powah.reactor.built` / `.running` | indicator | multiblock built/running |
| `powah.reactor.fuel` | indicator | fuel/carbon/redstone ticker state |
| `powah.reactor.coolant` | indicator | coolant tank fluid, capacity and solid-coolant temperature |
| `powah.reactor.temperature` | indicator | temperature ticker |
| `powah.reactor.production` | indicator | production, consumption and net FE/t |
| `powah.ender.channel` | slider | ender cell/gate channel (`RangedInt`) |

Powah has no public reactor start/stop setter: the reactor runs while fueled, so only the
auto-throttle toggle is exposed. Cable face routing is derived from neighbours and intentionally
excluded (`GUI_UNSUPPORTED`).

### Mekanism Generators (`tandem-compat:mekanismgenerators`)

| Control | Kind | Meaning |
| --- | --- | --- |
| `mekanismgenerators.fusion.status` | indicator | formed/burning, plasma/case temperatures, injection, fuel/deuterium/tritium, steam/water, energy |
| `mekanismgenerators.fusion.burning` | toggle | fusion `setBurning` |
| `mekanismgenerators.fusion.injection_rate` | slider | fusion injection rate (0..`MAX_INJECTION`) |
| `mekanismgenerators.fusion.logic_mode` | dropdown | fusion logic-adapter mode |
| `mekanismgenerators.fission.status` | indicator | active/burning/force-disabled, damage, boil efficiency, burn rate/limit, fuel/waste, heat, coolant |
| `mekanismgenerators.fission.active` | toggle | fission `setReactorActive` |
| `mekanismgenerators.fission.rate_limit` | slider | fission burn-rate limit (0..max burn rate) |
| `mekanismgenerators.fission.logic_mode` | dropdown | fission logic-adapter mode |
| `mekanismgenerators.turbine.status` | indicator | production/max, steam/vent, blades/vents/coils/condensers, energy |
| `mekanismgenerators.turbine.dump_mode` | dropdown | `idle/dumping_excess/dumping` |
| `mekanismgenerators.generator.status` | indicator | gas/bio/heat/solar/wind generator energy and rates |

`GUI_UNSUPPORTED` in 10.7.17: fission control-rod insertion has no public server setter, and
turbine vent/intake-rate setters are not exposed on `TurbineMultiblockData`. The fission/fusion
port mode (input/output/excess) is also a GUI sneak-click cycle with no public setter. The adapter
does not reach them through NBT or reflection.

### Extreme Reactors (`tandem-compat:bigreactors`)

| Control | Kind | Meaning |
| --- | --- | --- |
| `extremereactors.reactor.status` | indicator | formed/active, mode, fuel/waste, heat, coolant/vapor, control rods, energy % |
| `extremereactors.reactor.active` | toggle | reactor on/off |
| `extremereactors.reactor.control_rods` | slider | all control rods, 0..100% |
| `extremereactors.reactor.control_rod.<n>` | slider | individual control rod, 0..100% |
| `extremereactors.reactor.waste_ejection` | dropdown | `automatic/manual` |
| `extremereactors.reactor.eject_fuel` | button (destructive) | eject fuel |
| `extremereactors.reactor.eject_waste` | button (destructive) | eject waste |
| `extremereactors.reactor.scram` | button | deactivate + insert all rods |
| `extremereactors.turbine.status` | indicator | rotor speed/mass/blades, efficiency, steam, cooling, energy |
| `extremereactors.turbine.active` | toggle | turbine on/off |
| `extremereactors.turbine.intake_rate` | slider | intake 0..hard limit |
| `extremereactors.turbine.vent` | dropdown | `VentOverflow/VentAll/DoNotVent` |
| `extremereactors.turbine.inductor` | toggle | engage inductor |
| `extremereactors.turbine.scram` | button | deactivate turbine |
| `extremereactors.energizer.status` | indicator | active, stored/capacity, energy %, IO rates |
| `extremereactors.energizer.active` | toggle | energizer on/off |
| `extremereactors.port.status` | indicator | power-port direction and transfer rate |
| `extremereactors.port.io_direction` | dropdown | `input/output` |

The target version uses the `1.21.1-2.4.26` version scheme, so the metadata gate is the
`[1.21.1,1.21.2)` Minecraft line; the exact build is recorded above and in the version matrix.

### Draconic Evolution (`tandem-compat:draconicevolution`)

| Control | Kind | Meaning |
| --- | --- | --- |
| `draconicevolution.energy_core.status` | indicator | tier, active, structure/stabilizer validity, fill %, stored/capacity, target |
| `draconicevolution.energy_core.active` | toggle | activate/deactivate energy core |
| `draconicevolution.reactor.status` | indicator | state, structure, fuel, temperature, shield, saturation, generation, fail-safe |
| `draconicevolution.reactor.charge` | button | begin charge-up |
| `draconicevolution.reactor.activate` | button | ignite reactor |
| `draconicevolution.reactor.shutdown` | button | shut reactor down |
| `draconicevolution.reactor.failsafe` | toggle | fail-safe mode |
| `draconicevolution.reactor.component.status` | indicator | bound, core presence, redstone power, failure |
| `draconicevolution.reactor.component.rs_mode` | dropdown | component redstone mode |
| `draconicevolution.energy_pylon.status` | indicator | structure, core, IO mode, direction |
| `draconicevolution.energy_pylon.io_mode` | dropdown | `INPUT/OUTPUT` |
| `draconicevolution.energy_pylon.direction` | dropdown | six directions |
| `draconicevolution.energy_transfuser.status` | indicator | stored/capacity, balanced mode |
| `draconicevolution.energy_transfuser.balanced` | toggle | balanced item transfer |
| `draconicevolution.energy_transfuser.io.<side>` | dropdown | `charge/discharge/buffer/disabled` (N/E/S/W) |
| `draconicevolution.generator.status` | indicator | fuel, burn, production, energy |
| `draconicevolution.generator.mode` | dropdown | `ECO_PLUS..PERFORMANCE_PLUS` |
| `draconicevolution.crystal.status` | indicator | type, tier, energy, links |
| `draconicevolution.crystal.io_mode` | toggle | direct output / wireless input |

`GUI_UNSUPPORTED`: energy-core tier and colour branding, reactor fuel injection and crystal link
creation have no public server-side setter in 3.1.4.

### Flux Networks (`tandem-compat:fluxnetworks`)

| Control | Kind | Meaning |
| --- | --- | --- |
| `fluxnetworks.device.status` | indicator | network id, device type, owner, priority/limit, surge, chunk loading, buffer/change |
| `fluxnetworks.priority` | slider | transfer priority (`PRI_USER_MIN..PRI_USER_MAX`) |
| `fluxnetworks.limit` | slider | transfer limit |
| `fluxnetworks.limit_disabled` | toggle | disable transfer limit |
| `fluxnetworks.surge` | toggle | surge mode |
| `fluxnetworks.chunk_loading` | toggle | forced chunk loading |
| `fluxnetworks.network.status` | indicator | name, owner, security, members, plug/point/storage/controller counts, energy totals |
| `fluxnetworks.network.name` | text field | rename network (requires `canPlayerAccess`) |
| `fluxnetworks.network.security` | dropdown | `PUBLIC/ENCRYPTED/PRIVATE` (requires `canPlayerAccess`) |

`GUI_UNSUPPORTED`: wireless membership and per-side connector routing have no public server setter
in 8.0.0.

### Generator Galore (`tandem-compat:generatorgalore`)

| Control | Kind | Meaning |
| --- | --- | --- |
| `generatorgalore.status` | indicator | generator id, fuel type, energy/capacity, generation/consumption, transfer, buffer |
| `generatorgalore.burning` | indicator | lit state and burn progress |
| `generatorgalore.fuel` | indicator | fluid fuel id, amount and capacity |

Generator Galore 1.6.3 exposes no public generator toggle or fuel-slot setter. Fuel insertion and
the charge slot are therefore `GUI_UNSUPPORTED`; the adapter is status-only.

## Verification

Every module was compiled with the actual ATM10 5.4 target jars on the NeoForge 21.1.215
classpath, and each `jar` task was run separately. The adapters were not launched in a game in this
batch; runtime behaviour is build-verified only. The target jars live in
`modules/<mod>/neoforge/1.21.1/libs/` and are `compileOnly` (git-ignored, never bundled).
