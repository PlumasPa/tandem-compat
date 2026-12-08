# tandem-compat-botania (Forge 1.20.1)

Target: Botania 1.20.1-456-FORGE, range `[456,457)` (the jar version string is
`1.20.1-456-FORGE`, so the gate matches the `456` segment).

## Compile inputs (`libs/`, compile-only, not committed)

- `Botania-1.20.1-456-FORGE.jar`
- `Patchouli-1.20.1-85-FORGE.jar`
- `curios-forge-5.14.1+1.20.1.jar`

## Control surface

- `botania.status` — block id / block-entity type.
- `botania.mana` + `botania.mana.receive` — any `ManaReceiver`; direct
  `receiveMana(int)` injection (server-authoritative).
- `botania.mana_pool.capacity`, `botania.mana_pool.color` —
  `ManaPoolBlockEntity.getMaxMana()/getColor()/setColor()`.
- `botania.spreader.shoot`, `.yaw`, `.pitch` —
  `ManaSpreaderBlockEntity.setCanShoot/setRotationX/setRotationY`, plus binding
  telemetry.
- `botania.runic_altar.mana`, `.start`, `.recipe` — `RunicAltarBlockEntity`
  (`trySetLastRecipe`).
- `botania.brewery.mana_cost` — `BreweryBlockEntity.getManaCost()`.
- `botania.plate.completion` — `TerrestrialAgglomerationPlateBlockEntity`.
- `botania.portal.state`, `botania.portal.light_pylons` —
  `AlfheimPortalBlockEntity.ticksOpen/lightPylons()`.
- `botania.apothecary.fluid`, `.craft` — `PetalApothecary.setFluid/trySetLastRecipe`.
- `botania.flower.state`, `botania.flower.mana` — special/generating/functional
  flowers, redstone flag included.
- `botania.hourglass.time/lock/move/flip`, `botania.torch.side/toggle/rotate`.
- `botania.container.<slot>` — read/insert/clear through the public
  `Container` returned by `SimpleInventoryBlockEntity.getItemHandler()`.

## GUI_UNSUPPORTED

- **Forcing a terrasteel craft.** `TerrestrialAgglomerationPlateBlockEntity`
  only exposes `getCompletion()`; the craft is driven by its own tick while
  items and mana are present. No `start`/`setInputs` method exists.
- **Selecting an elven trade.** `AlfheimPortalBlockEntity` exposes no
  `startTrade`; trades are matched from items dropped into the portal.
- **Setting mana directly on non-`ManaReceiver` flowers.** Only
  `GeneratingFlowerBlockEntity.addMana` / `FunctionalFlowerBlockEntity.addMana`
  exist, and they are not part of the generic `ManaReceiver` contract.
