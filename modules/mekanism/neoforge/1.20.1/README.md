# tandem-compat-mekanism (NeoForge 1.20.1)

Target: Mekanism 10.4.16.x, range `[10.4.16,10.5)`.

## Compile inputs (`libs/`, compile-only, not committed)

- `Mekanism-1.20.1-10.4.16.80.jar`

## Control surface

- `mekanism.status`, `mekanism.active` 鈥?`TileEntityMekanism.getActive()/
  setActive(boolean)` (`ITileActive`); the real machine on/off switch.
- `mekanism.energy` 鈥?summed `IEnergyContainer` stored/capacity (FE).
- `mekanism.tank.<i>` 鈥?`IExtendedFluidTank` fluid / amount / capacity.
- `mekanism.slot.<i>` 鈥?`IInventorySlot.getStack()` read-only view.
- `mekanism.side.<energy|fluid|gas|item|heat|...>.<FRONT|LEFT|RIGHT|BACK|TOP|BOTTOM>`
  鈥?`TileComponentConfig.getConfig(type).setDataType(dataType, side)` with
  `sideChanged` refresh; options come from `getSupportedDataTypes()`.
- `mekanism.eject.strict_input` 鈥?`TileComponentEjector.setStrictInput`.
- `mekanism.redstone.mode` 鈥?`setControlType(RedstoneControl)`.
- `mekanism.upgrades`, `mekanism.upgrade.add`, `mekanism.upgrade.remove` 鈥?  `TileComponentUpgrade.getUpgrades/addUpgrades/removeUpgrade`.
- `mekanism.security` 鈥?`TileComponentSecurity.getOwnerName()/getMode()`.
- `mekanism.mode.next/previous` 鈥?`IHasMode.nextMode()/previousMode()`.

## GUI_UNSUPPORTED

- **Reading the current operating mode.** Mekanism's `IHasMode` only exposes
  `nextMode()` and `previousMode()`; there is no `getMode()` on the interface,
  so the adapter cannot show or set a specific mode.
- **Gas / chemical contents.** `TileEntityMekanism` implements the chemical tile
  interfaces but exposes no public numeric getter on the tile itself
  (`IGasTile` has no `getGas`); reading would require the capability holder.
- **Security mode changes.** `setMode(SecurityMode)` is public but changing a
  machine's security owner/mode is an administrative action outside the AI
  control contract; only the read-only owner/mode indicator is exposed.
