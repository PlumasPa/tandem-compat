# Mystical Agriculture adapter

Target: `mysticalagriculture` 8.x, NeoForge 1.21.1. Built against 8.0.20 (ATM10 5.4).

## Controls

| Control family | Kind | Notes |
| --- | --- | --- |
| `mysticalagriculture.machine.status` | indicator | machine, progress, operation time, fuel, FE, recipe presence |
| `mysticalagriculture.machine.progress` | indicator | progress / operation time / percent |
| `mysticalagriculture.machine.fuel` | indicator | fuel left / capacity / burn usage |
| `mysticalagriculture.machine.energy` | indicator | FE stored / capacity |
| `mysticalagriculture.machine.slot.<n>` | indicator | read-only inventory snapshot, including output role |
| `mysticalagriculture.altar.status` | indicator | active, recipe presence, pedestal count/fill |
| `mysticalagriculture.altar.pedestals` | indicator | pedestal positions and filled count |
| `mysticalagriculture.altar.activate` | button (destructive) | public `InfusionAltarTileEntity.activate()` |
| `mysticalagriculture.altar.slot.<n>` | indicator | read-only altar inventory |
| `mysticalagriculture.pedestal.*` / `vessel.*` | indicator | read-only slot snapshots |
| `mysticalagriculture.crop.status` | indicator | crop id, tier, age, mature, soil, seed, essence, crux |
| `mysticalagriculture.crop.harvest` | button (destructive) | breaks a mature crop with normal drops |

## Deliberately unsupported

- Per-side item/energy configuration: Mystical Agriculture 8.0.x exposes no public side-mode API,
  so the adapter reports inventory/energy snapshots instead of inventing side modes.
- Item insertion/extraction through controls: the machine GUI is the only supported path.
- Auto-replant after harvest: the control performs a normal block break and does not fabricate a
  seed or consume one from the actor.
- Machines from add-ons are not claimed by this provider unless their crop id namespace is
  `mysticalagriculture`.

GUI-only requests return `GUI_UNSUPPORTED`.
