# tandem-compat-blood_magic (Forge 1.20.1)

Target: Blood Magic 3.3.8-50, range `[3.3.8,3.3.9)` (the jar version string is
`1.20.1-3.3.8-50`; the gate strips the Minecraft prefix).

## Compile inputs (`libs/`, compile-only, not committed)

- `BloodMagic-1.18-1.20.1-3.3.8-50.jar`
- `curios-forge-5.14.1+1.20.1.jar`
- `mixinextras-forge-0.2.0.jar` (extracted from the mod's jar-in-jar)

## Control surface

- `bloodmagic.status` — block id / block-entity type.
- `bloodmagic.altar.blood/progress/start/pause/output/fill` —
  `TileAltar`: `getCurrentBlood/getCapacity/getTier/getProgress`,
  `startCycle()`, `requestPauseAfterCrafting(int)`,
  `getOutputState/setOutputState`, `fillMainTank(int)`.
- `bloodmagic.soulforge.progress`, `bloodmagic.soulforge.will` —
  `TileSoulForge.getProgressForGui()/getWill(type)`.
- `bloodmagic.ritual.current/state/stop/active/inverted/redstoned/cooldown` —
  `TileMasterRitualStone` (`getCurrentRitual`, `stopRitual`,
  `setActive/setInverted/setRedstoned`, `setCooldown`).
- `bloodmagic.array.state/craft/rotate` — `TileAlchemyArray.attemptCraft()`,
  `getRotation/setRotation`.
- `bloodmagic.incense.state` — `TileIncenseAltar` tranquility/incense/road distance.
- `bloodmagic.demon.will/fill` — `TileDemonCrucible` and
  `TileDemonCrystallizer` (`getCurrentWill`, `fillDemonWill`).
- `bloodmagic.container.<slot>` — read/insert/clear through the public
  `Container` implemented by `TileInventory`.

## GUI_UNSUPPORTED

- **Starting a chosen ritual by id.** Blood Magic keeps `RitualManager` private
  and `TileMasterRitualStone.activateRitual(ItemStack, Player, Ritual)` needs a
  live `Ritual` instance selected from the held item. The adapter therefore
  supports stop + state flags, not start-by-name. Missing public method:
  a registry lookup such as `RitualManager#getRitual(String)` exposed on the API.
- **Soul forge crafting.** `TileSoulForge.craftItem(RecipeTartaricForge)` needs a
  recipe object; there is no public "craft current inputs" entry point.
- **Altar tier upgrades.** `checkTier()` exists but requires the player's
  upgrade item in hand; no server-side tier setting is exposed.
