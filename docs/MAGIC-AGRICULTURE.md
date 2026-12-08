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

All five modules are build-verified with `compileJava` against the ATM10 5.4 jars below. No
in-game run has been performed yet.

## Target versions

| Mod | ATM10 5.4 jar | Adapter target range |
| --- | --- | --- |
| Mystical Agriculture | `MysticalAgriculture-1.21.1-8.0.20.jar` (Cucumber 8.0.15) | `[8.0,9)` |
| Mystical Agradditions | `MysticalAgradditions-1.21.1-8.0.10.jar` | `[8.0,9)` |
| Ars Nouveau | `ars_nouveau-1.21.1-5.10.6.jar` (GeckoLib 4.8.2) | `[5.10,6)` |
| Occultism | `occultism-1.21.1-neoforge-1.197.0.jar` (GeckoLib 4.8.2, Modonomicon 1.117.2) | `[1.197,1.198)` |
| Farmer's Delight | `FarmersDelight-1.21.1-1.2.9.jar` | `[1.2,1.3)` |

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

## Requested mods that are not present / not doable

The ATM10 5.4 `mods/` directory was inspected for this pass:

| Requested mod | Result |
| --- | --- |
| Botania | **Not present** in ATM10 5.4; no adapter possible. |
| Blood Magic | **Not present** in ATM10 5.4; no adapter possible. |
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
