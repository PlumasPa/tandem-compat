# Magic / agriculture adapters (NeoForge 1.21.1)

This note records the ATM10 5.4 magic/agriculture pass: what was implemented, what is
deliberately unsupported, and which requested mods are not present in the pack.

The adapters are independent jars under `modules/<mod>/neoforge/1.21.1/`. They follow the same
contract as the machine adapters:

- **Two-stage loading**: `CompatMod` / `CompatGate` never import target classes; only
  `CompatBootstrap` and the provider may.
- **Version gates**: Tandem core/API major check, target mod presence, and the target range
  declared in `META-INF/neoforge.mods.toml` (`declaredRange`), not a duplicated constant.
- **ServerGuard**: server thread, live non-spectator actor, same dimension, `mayInteract`,
  loaded chunk, eight-block reach and live-menu match before any mutation.
- **Exception isolation / audit**: `ControlRunner` runs the guard, turns target exceptions into
  `PROVIDER_ERROR`, and writes one structured audit line per accepted control with provider,
  control, action, actor and position.
- **Public API first**: no GUI clicks, no NBT reads/writes, no reflection into mod internals.
  GUI-only requests return `GUI_UNSUPPORTED`.

All nine modules are build-verified with `compileJava`/direct `javac` against the jars below. No
in-game run has been performed yet.

## Target versions

| Mod | ATM10 5.4 jar | Adapter target range |
| --- | --- | --- |
| Mystical Agriculture | `MysticalAgriculture-1.21.1-8.0.20.jar` (Cucumber 8.0.15) | `[8.0,9)` |
| Mystical Agradditions | `MysticalAgradditions-1.21.1-8.0.10.jar` | `[8.0,9)` |
| Ars Nouveau | `ars_nouveau-1.21.1-5.10.6.jar` (GeckoLib 4.8.2) | `[5.10,6)` |
| Occultism | `occultism-1.21.1-neoforge-1.197.0.jar` (GeckoLib 4.8.2, Modonomicon 1.117.2) | `[1.197,1.198)` |
| Farmer's Delight | `FarmersDelight-1.21.1-1.2.9.jar` | `[1.2,1.3)` |
| Eidolon: Repraised | `eidolon_repraised-1.21.1-0.5.0.9.jar` | `[0.5.0,0.6)` |
| Malum | `malum-1.21.1-1.8.2.jar` (Lodestone 1.8.2) | `[1.8,1.9)` |
| Goety | `goety-3.2.3.jar` | `[3.2,3.3)` |
| Nature's Aura | `NaturesAura-41.10.jar` | `[41.0,42)` |

Third-party jars are copied into each module's `libs/` directory for `compileOnly` access and are
never committed or shaded.

## Implemented coverage

### Mystical Agriculture (`mysticalagriculture`)

- Machine status/progress/fuel/FE and read-only slot snapshots for Essence Furnace, Reprocessor,
  Soul Extractor and Soulium Spawner.
- Infusion altar status, pedestal fill/positions, read-only altar slots, and destructive
  `altar.activate` via the public `InfusionAltarTileEntity.activate()`.
- Infusion pedestal and Essence Vessel read-only snapshots.
- Crop status (id, tier, age, mature, soil/effective soil, seed, essence, crux, secondary chance)
  and destructive `crop.harvest`. Only crops whose registry namespace is `mysticalagriculture`
  are claimed.
- 8.0.x has no public per-side IO-mode API, so item/energy IO is reported read-only rather than
  fabricated.

### Mystical Agradditions (`mysticalagradditions`)

- Infused farmland status (tier, moisture, fertility).
- Crop status and destructive harvest for crops whose registry namespace is
  `mysticalagradditions`; these use the same public Mystical Agriculture crop API.
- No machines exist in 8.0.10, so no machine controls are exposed.

### Ars Nouveau (`ars_nouveau`)

- `source.status` on every public `AbstractSourceMachine` (source jars, relays, imbuement etc.):
  current/max/percent, transfer rate, accept/provide.
- Imbuement chamber input, recipe id, pedestal count/fill, draining flag and source.
- Enchanting apparatus input, pedestal count, crafting flag and destructive `apparatus.craft`
  via public `craftingPossible()` / `attemptCraft()`.
- Ritual brazier status (ritual id/name, running/done/progress, source cost, needs-source, off,
  can-start), `ritual.enabled` pause/resume via the public `isOff` field, and destructive
  `ritual.start` via public `startRitual(player)`.
- Magebloom / sourceberry bush crop status and destructive harvest.
- Ritual creation and tablet insertion are item-driven; the adapter does not fabricate a ritual.
  It can pause, resume and start an existing ritual.

### Occultism (`occultism`)

- Golden sacrificial bowl: item, active/recipe/tier/progress/duration, remaining/consumed
  ingredients, sacrifice/item-use flags, caster and held item.
- `ritual.activate` (public `activate()` with held activation item), `ritual.start` (public
  `startRitual()` for a stored recipe) and `ritual.stop` (public `stopRitual(false)`).
- Storage controller: used/max item types, stack count, linked machines/names, order stack,
  `storage.sort_type` and `storage.sort_direction` via public setters.
- Dimensional mineshaft: mining time, max time, rolls, redstone, input/output snapshots.
- Replantable crops: status plus destructive `crop.harvest` calling public
  `IReplantableCrops.onHarvest()` (the crop is replanted).
- Spirit fire has no block entity/public server API and is not claimed. Storage item movement,
  deposit orders and familiar/book screens are GUI/network operations and are not synthesized.

### Farmer's Delight (`farmersdelight`)

- Read-only cooking pot status (heated, meal/container, slot roles), skillet status/item, stove
  status/slots, cutting board status/item, basket status/slots.
- Cooking starts automatically when heated; there is no public server "start cooking" method.
  Item movement, serving and cutting-board tool use are menu-only.
- All requests for those actions return `GUI_UNSUPPORTED`; no NBT is read or written.

### Eidolon: Repraised (`eidolon_repraised`)

- Crucible: public `FluidTank` fluid/amount/capacity, `hasWater`, stirs/stir ticks, step plan and
  public container slots; destructive `crucible.stir` (public `stir(pos)`) and `crucible.fill`
  (public `fill()`, 1000 mB water).
- Brazier and censer: `can_start` and destructive `start` via the public
  `IBurner.startBurning(player, level, pos)` path, plus `extinguish()`.
- Goblet public entity type (`setEntityType`), effigy `ready()`/`pray()`, necrotic focus item and
  public `take()`, soul enchanter status.
- The burning/ritual flag is package-private in 0.5.0.9 and there is no public "start ritual by
  id" entry point, so those reads/actions return `GUI_UNSUPPORTED` rather than using NBT or
  reflection.

### Malum (`malum`)

- Spirit altar: public `recipe`, `isCrafting`, `progress`, `spiritAmount`, `warmupTimer`,
  accelerator count, possible-recipe count, and the public input/extra/spirit inventories.
- Spirit crucible: public multiblock component positions, `attributes`, `recipe`, `isCrafting`,
  `progress`, `spiritAmount` and the public input/spirit/augment/core-augment inventories.
- Spirit catalyzer (public `burnTicks`/modifier/components), ritual plinth, spirit jar (public
  `contents`) and spirit diode (public type/frequency/signals).
- `altar.use` calls the public `onUse(player, main hand)` interaction; item IO is a public
  `ItemStackHandler` simulate→execute insert/extract. Malum has no public "start infusion by
  recipe id" method, so direct start/stop requests are `GUI_UNSUPPORTED`.

### Goety (`goety`)

- Dark altar: full public ritual state (`currentRitualRecipe`, `currentRitualRecipeId`,
  `currentTime`, structure/convert time, XP, sacrifice, consumed/remaining ingredients, casting
  player, structure search), public altar inventory, `altar.activate` via the checked public
  `activate(level, pos, player, hand, direction)`, `altar.start` by recipe id via
  `RecipeManager.byKey` + public `startRitual`, `altar.stop`/`clear`, and `show_area`.
- Necro brazier: public recipe/current time/items plus `activate(level)` and `stopBrazier(false)`.
- Pedestal public item and `setLocked(int)`; soul absorber, soul mender and soul candle public
  container/`ISoulCandle` state.

### Nature's Aura (`naturesaura`)

- Nature altar: public aura container (stored/max/percent/colour), `isComplete`, redstone and the
  public item handler, with per-slot indicators.
- Offering table and wood stand: public `ItemStackHandler` contents and per-slot indicators.
- Aura bloom public `justGenerated`/redstone; flower/moss/oak generators report public redstone
  and `wantsLimitRemover()`.
- Item IO on all three inventories uses the same public handler with simulate→execute semantics.
- Tree-ritual start by recipe id has no public server method, so it is `GUI_UNSUPPORTED`; inserting
  the ritual item remains the normal interaction.

## Requested mods that are not present / not doable

The ATM10 5.4 `mods/` directory was inspected for this pass:

| Requested mod | Result |
| --- | --- |
| Botania | **Upstream has no 1.21.1 artifact.** Modrinth lists only Fabric/Forge/Quilt through 1.20.1 (latest `1.20.1-456`, 2026-09-17); the NeoForge 1.21.1 version query returns `[]`. GitHub has a `1.21.1-porting` branch but no release or jar. `UNSUPPORTED` on 1.21.1 NeoForge, not because of any pack. |
| Blood Magic | **Upstream has no 1.21.1 artifact.** Modrinth declares only `forge` and game versions through 1.20.1; the NeoForge 1.21.1 version query returns `[]`. GitHub has a `1.21.1` branch but no release or jar. `UNSUPPORTED` on 1.21.1 NeoForge, not because of any pack. |
| Mystical Automation | **Not present** in ATM10 5.4; no adapter possible. |
| Croptopia | **Not present** in ATM10 5.4; no adapter possible. |
| Mystical Customization | Present (`6.0.0`) but data-only crop/customization content; no machine or crop block API of its own, so no adapter. |
| Botany Pots Mystical | Present (`botanypotsmystical-...`) but it is an add-on for Botany Pots; no separate machine API is targeted here. |
| Ars add-ons (`ars_additions`, `ars_elemental`, `ars_creo`, `ars_technica`, ...) | Present, but out of scope for this pass; their blocks are not claimed by the Ars Nouveau provider unless they expose the same public base classes. |

## Known limitations

- Build-verified only; no in-game integration test yet.
- Crop harvest is a normal block break for Mystical Agriculture / Agradditions / Ars Nouveau
  crops. It does not auto-replant or consume a seed. Occultism crops use their public replanting
  harvest method.
- Machine item movement is not exposed anywhere: the modules report slot snapshots and rely on
  the in-game GUI or other Tandem actions for transport.
- `ritual.start` / `ritual.activate` on Occultism require a prepared bowl and, for initial
  activation, the correct activation item in the AI's main hand.
- Target ranges are minor-line gates (for example Occultism `[1.197,1.198)`), not exact pins.
