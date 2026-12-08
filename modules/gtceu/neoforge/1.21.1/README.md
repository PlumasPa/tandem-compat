# Tandem Compat — GregTech CEu Modern (NeoForge 1.21.1)

Server-side control adapter for **GregTech CEu Modern 7.0.x** on **NeoForge 1.21.1**.

| | |
|---|---|
| Module | `modules/gtceu/neoforge/1.21.1` |
| Compat mod id | `tandem_compat_gtceu` |
| Provider id | `tandem-compat:gtceu` |
| Target mod | `gtceu` `[7.0,8)` |
| Compiled against | GregTech CEu `gtceu-1.21.1-7.0.2` |
| Compile-only deps | `ldlib-neoforge-1.21.1-1.0.35.a`, `configuration-neoforge-1.21.1-3.1.1` |
| Status | build-verified, no in-game run yet |

## Why these compile-only jars

GregTech 7.0.2 is compiled against LDLib **1.0.35.a**. LDLib 1.0.41 removed
`com.lowdragmc.lowdraglib.syncdata.IEnhancedManaged`, so it cannot be used to compile (or to run)
GregTech 7.0.2 even though GregTech's metadata range is `[1.0.35.a,)`. The same applies to
`configuration` 3.1.x. Do not drop a newer LDLib into `libs/`.

## Two-stage loading

`CompatMod` / `CompatGate` / `SimpleVersionRange` contain no GregTech, LDLib or Configuration
imports. They check Tandem core, Tandem API major version and the `gtceu` range from
`neoforge.mods.toml`; only then is `CompatBootstrap` (and `GtceuControlProvider`) loaded. Any
failure in stage 2 is caught and logged as `adapter disabled`.

## Controls

Control ids describe intent; nothing clicks a LDLib screen and nothing writes NBT.

| Control id | Kind | Action |
|---|---|---|
| `gtceu.working` | toggle | `IControllable.setWorkingEnabled` (soft-hammer pause) |
| `gtceu.suspend_after_finish` | button | one-shot `RecipeLogic.setSuspendAfterFinish` |
| `gtceu.recipe.status` | indicator | `RecipeLogic.getStatus` idle/working/waiting/suspend |
| `gtceu.recipe.progress` | indicator | progress / max / percent / duration / recipe id |
| `gtceu.recipe_type` | dropdown | `IRecipeLogicMachine.setActiveRecipeType` when >1 type |
| `gtceu.energy` | indicator | EU stored/capacity and IO voltage/amperage (multiblock hatches summed) |
| `gtceu.tier` | indicator | `ITieredMachine` tier + max voltage |
| `gtceu.overclock` | slider | `IOverclockMachine.setOverclockTier` |
| `gtceu.auto_output.item` / `.fluid` | toggle | `IAutoOutputItem/Fluid` |
| `gtceu.output_side.item` / `.fluid` | dropdown | output facing |
| `gtceu.input_from_output.item` / `.fluid` | toggle | allow input on output side |
| `gtceu.multiblock.formed` | indicator | `IMultiController.isFormed` |
| `gtceu.multiblock.parts` | indicator | part count + part machine ids (max 32) |
| `gtceu.circuit` | indicator | circuit slot item (`IHasCircuitSlot`) |
| `gtceu.item.<handler>.<slot>` | indicator | machine item traits: slot content + `handlerIO` |
| `gtceu.fluid.<tank>.<tank>` | indicator | machine fluid traits: fluid/amount/capacity + `handlerIO` |
| `gtceu.cover.<side>.id` | indicator | attached cover id, IO/rate/manual IO if applicable |
| `gtceu.cover.<side>.io` | dropdown | conveyor/pump `setIo` (`in`/`out`) |
| `gtceu.cover.<side>.rate` | slider | conveyor/pump `setTransferRate` (1..max) |
| `gtceu.cover.<side>.working` | toggle | conveyor/pump working-enabled |
| `gtceu.cover.<side>.place` | button | place a cover item from the AI inventory (`CoverPlaceBehavior`) |
| `gtceu.cover.<side>.remove` | button (destructive) | `ICoverable.removeCover(drop=true, side, player)` |

`<side>` is an absolute world side (`north/south/east/west/up/down`). Cover placement consumes the
cover item from the AI player inventory (unless creative), exactly like the item's own use path.

## API evidence

| API | Used for |
|---|---|
| `MetaMachine.getMachine(Level, BlockPos)` | machine resolution from `MachineContext` |
| `GTCapabilityHelper.getControllable/getEnergyContainer` | pause and EU state |
| `IRecipeLogicMachine` / `RecipeLogic` | status, progress, active recipe type |
| `IOverclockMachine` | overclock tier (when implemented) |
| `IAutoOutputItem` / `IAutoOutputFluid` | output side, auto-output, input-from-output |
| `IMultiController` / `IMultiPart` | formed state and parts |
| `NotifiableItemStackHandler` / `NotifiableFluidTank` | slot/tank snapshots with `handlerIO` semantics |
| `ICoverable` / `CoverBehavior` / `IIOCover` | cover listing, removal |
| `ConveyorCover` / `PumpCover` | cover IO, transfer rate, working toggle |
| `CoverPlaceBehavior` + `IComponentItem` | resolve a cover item's `CoverDefinition` |

All are public server-side classes; no reflection into GregTech internals is used.

## Addon coverage

GregTech addons are covered by the same provider because every GT machine is a `MetaMachine` and
every coverable block provides `ICoverable`; no addon mod id is hard-coded. The 1.21.1 packs named in
the research document (CTNH 1.20.1, 星辉科技 1.20.1, Monifactory 1.20.1) do not list a separate
1.21.1 GregTech addon module. Addons that extend `MetaMachine`/`MultiblockControllerMachine` are
therefore detected automatically; addons that only add GUI widgets (e.g. custom machine modes) are
not claimed.

## Not supported (documented, not faked)

- LDLib screen clicks / `mouseClicked` / slot clicks: never used.
- Cover filter contents (ghost slots) and conveyor distribution mode: the setter semantics live in
  the cover GUI and are not part of the public API surface used here.
- Assembler/miner custom mode selection that has no server-side public setter: reported as
  `UNSUPPORTED_CONTROL` instead of writing NBT.
- Direct item/fluid transfer is not part of the Tandem provider contract in API 1.0.0; slot state is
  exposed read-only.

## Test plan (not yet executed)

Minimum instance: Tandem + GTCEu 7.0.2 + LDLib 1.0.35.a + Configuration 3.1.1, one
`gtceu:lv_macerator` and one formed multiblock (e.g. large chemical reactor).

1. **open/snapshot** — `gui_snapshot {pos}`: expect `gtceu.working`, recipe indicators, energy and
   cover controls; on the multiblock expect `gtceu.multiblock.formed=true` once formed.
2. **click** — toggle `gtceu.working` and read the status indicator; set `gtceu.auto_output.item` and
   `gtceu.cover.north.io`; verify the machine/cover state changes without a menu being open.
3. **transfer** — not part of API 1.0.0; verify slot indicators follow hopper traffic and that no
   `container_transfer` is attempted against GT handlers.
4. **fallback** — remove GTCEu and start: expect
   `target mod 'gtceu' is not installed; adapter stays inert` and no `NoClassDefFoundError`.
5. **version gate** — install GTCEu 8.x: expect
   `outside supported range [7.0,8); adapter disabled`.
6. **unsupported control** — `gtceu.cover.north.place` with no cover item: expect
   `GTCEU_NO_COVER_ITEM`, not an exception.

