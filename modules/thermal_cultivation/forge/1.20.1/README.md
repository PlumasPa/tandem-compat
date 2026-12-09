# thermal_cultivation (Forge 1.20.1) - NO BLOCK-ENTITY CONTROL SURFACE

Thermal Cultivation **does have** a Forge 1.20.1 artifact on Modrinth
(`thermal_cultivation-1.20.1-11.0.1.24.jar`, 11.0.1), but it adds only crops and a
Potion Cake block.

The only block entity is `PotionCakeBlockEntity`, which extends
`net.minecraft.world.level.block.entity.BlockEntity` (not CoFH's `AugmentableBlockEntity`)
and exposes only `cacheEffects/applyEffects/getColor/createItemStackTag`. There is no
server-side setter for a machine control surface, so the family provider does not apply
and no module is produced.

Project page: https://modrinth.com/mod/thermal-cultivation