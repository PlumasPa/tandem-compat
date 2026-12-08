package com.tandem.compat.gtceu.neoforge.mc1_21_1;

import com.gregtechceu.gtceu.api.capability.GTCapabilityHelper;
import com.gregtechceu.gtceu.api.capability.IControllable;
import com.gregtechceu.gtceu.api.capability.ICoverable;
import com.gregtechceu.gtceu.api.capability.IEnergyContainer;
import com.gregtechceu.gtceu.api.capability.recipe.IO;
import com.gregtechceu.gtceu.api.cover.CoverBehavior;
import com.gregtechceu.gtceu.api.cover.CoverDefinition;
import com.gregtechceu.gtceu.api.cover.IIOCover;
import com.gregtechceu.gtceu.api.item.IComponentItem;
import com.gregtechceu.gtceu.api.item.component.IItemComponent;
import com.gregtechceu.gtceu.api.machine.MetaMachine;
import com.gregtechceu.gtceu.api.machine.feature.IAutoOutputFluid;
import com.gregtechceu.gtceu.api.machine.feature.IAutoOutputItem;
import com.gregtechceu.gtceu.api.machine.feature.IHasCircuitSlot;
import com.gregtechceu.gtceu.api.machine.feature.IOverclockMachine;
import com.gregtechceu.gtceu.api.machine.feature.IRecipeLogicMachine;
import com.gregtechceu.gtceu.api.machine.feature.ITieredMachine;
import com.gregtechceu.gtceu.api.machine.feature.multiblock.IMultiController;
import com.gregtechceu.gtceu.api.machine.feature.multiblock.IMultiPart;
import com.gregtechceu.gtceu.api.machine.trait.MachineTrait;
import com.gregtechceu.gtceu.api.machine.trait.NotifiableFluidTank;
import com.gregtechceu.gtceu.api.machine.trait.NotifiableItemStackHandler;
import com.gregtechceu.gtceu.api.machine.trait.RecipeLogic;
import com.gregtechceu.gtceu.api.recipe.GTRecipeType;
import com.gregtechceu.gtceu.api.recipe.kind.GTRecipe;
import com.gregtechceu.gtceu.common.cover.ConveyorCover;
import com.gregtechceu.gtceu.common.cover.PumpCover;
import com.gregtechceu.gtceu.common.item.behavior.CoverPlaceBehavior;
import com.tandem.api.ControlAction;
import com.tandem.api.ControlCodes;
import com.tandem.api.ControlDescriptor;
import com.tandem.api.ControlKind;
import com.tandem.api.ControlResult;
import com.tandem.api.MachineContext;
import com.tandem.api.MachineControlProvider;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.item.ItemStack;
import net.neoforged.neoforge.fluids.FluidStack;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;

/**
 * Tandem controls for GregTech CEu Modern machines (7.0.x, NeoForge 1.21.1).
 *
 * <p>Only GregTech's public server-side API is used: {@link MetaMachine},
 * {@link IRecipeLogicMachine}/{@link RecipeLogic}, {@link IOverclockMachine},
 * {@link IAutoOutputItem}/{@link IAutoOutputFluid}, {@link IMultiController},
 * {@link ICoverable}/{@link CoverBehavior} and the machine traits. The provider never opens a
 * menu, never forges a client packet and never writes NBT.</p>
 *
 * <p>Control ids describe intent, not GUI pixels:</p>
 * <ul>
 *   <li>{@code gtceu.working}, {@code gtceu.suspend_after_finish} &mdash; machine pause control;</li>
 *   <li>{@code gtceu.recipe.status}/{@code .progress}/{@code .type} &mdash; recipe state;</li>
 *   <li>{@code gtceu.auto_output.item|fluid}, {@code gtceu.output_side.item|fluid},
 *       {@code gtceu.input_from_output.item|fluid} &mdash; sided item/fluid IO;</li>
 *   <li>{@code gtceu.overclock} &mdash; overclock tier when the machine implements it;</li>
 *   <li>{@code gtceu.cover.<side>.<id|io|rate|working|place|remove>} &mdash; covers;</li>
 *   <li>{@code gtceu.energy}, {@code gtceu.tier}, {@code gtceu.multiblock.formed},
 *       {@code gtceu.circuit} and {@code gtceu.item|fluid.<trait>.<n>} &mdash; read-only state.</li>
 * </ul>
 */
final class GtceuControlProvider implements MachineControlProvider {
    private static final String PREFIX = "gtceu.";
    private static final String WORKING = PREFIX + "working";
    private static final String SUSPEND = PREFIX + "suspend_after_finish";
    private static final String RECIPE_STATUS = PREFIX + "recipe.status";
    private static final String RECIPE_PROGRESS = PREFIX + "recipe.progress";
    private static final String RECIPE_TYPE = PREFIX + "recipe_type";
    private static final String ENERGY = PREFIX + "energy";
    private static final String TIER = PREFIX + "tier";
    private static final String OVERCLOCK = PREFIX + "overclock";
    private static final String AUTO_ITEM = PREFIX + "auto_output.item";
    private static final String AUTO_FLUID = PREFIX + "auto_output.fluid";
    private static final String OUTPUT_ITEM_SIDE = PREFIX + "output_side.item";
    private static final String OUTPUT_FLUID_SIDE = PREFIX + "output_side.fluid";
    private static final String INPUT_FROM_OUTPUT_ITEM = PREFIX + "input_from_output.item";
    private static final String INPUT_FROM_OUTPUT_FLUID = PREFIX + "input_from_output.fluid";
    private static final String MB_FORMED = PREFIX + "multiblock.formed";
    private static final String MB_PARTS = PREFIX + "multiblock.parts";
    private static final String CIRCUIT = PREFIX + "circuit";
    private static final String COVER_PREFIX = PREFIX + "cover.";
    private static final String ITEM_PREFIX = PREFIX + "item.";
    private static final String FLUID_PREFIX = PREFIX + "fluid.";

    /** Upper bounds so a machine with huge traits cannot flood the control list. */
    private static final int MAX_ITEM_SLOTS = 64;
    private static final int MAX_FLUID_TANKS = 32;
    private static final int MAX_MB_PARTS = 32;

    private static final Set<ControlAction> TOGGLE_ACTIONS =
            Set.of(ControlAction.CLICK, ControlAction.SET_VALUE);
    private static final Set<ControlAction> SELECT_ACTIONS =
            Set.of(ControlAction.SELECT, ControlAction.SET_VALUE);
    private static final Set<ControlAction> VALUE_ACTIONS =
            Set.of(ControlAction.SET_VALUE, ControlAction.INCREMENT, ControlAction.DECREMENT);

    private final String providerId;
    private final String targetModId;
    private final String adapterVersion;
    private final String compiledApiVersion;

    GtceuControlProvider(String providerId, String targetModId, String adapterVersion,
                         String compiledApiVersion) {
        this.providerId = providerId;
        this.targetModId = targetModId;
        this.adapterVersion = adapterVersion;
        this.compiledApiVersion = compiledApiVersion;
    }

    @Override
    public String id() {
        return providerId;
    }

    @Override
    public String modId() {
        return targetModId;
    }

    @Override
    public String version() {
        return adapterVersion;
    }

    @Override
    public String apiVersion() {
        return compiledApiVersion;
    }

    @Override
    public boolean supports(MachineContext context) {
        if (context == null) {
            return false;
        }
        ServerLevel level = context.level(ServerLevel.class);
        if (level == null) {
            return false;
        }
        return MetaMachine.getMachine(level, new BlockPos(context.x(), context.y(), context.z()))
                != null;
    }

    @Override
    public List<ControlDescriptor> describe(MachineContext context) {
        ServerLevel level = context.level(ServerLevel.class);
        MetaMachine machine = machine(context, level);
        if (machine == null) {
            return List.of();
        }
        List<ControlDescriptor> controls = new ArrayList<>();
        IControllable controllable = GTCapabilityHelper.getControllable(level, machine.getPos(),
                null);
        if (controllable != null) {
            controls.add(toggle(WORKING, "Working enabled", controllable.isWorkingEnabled(),
                    "Machine pause/resume (soft hammer equivalent)"));
        }

        if (machine instanceof IRecipeLogicMachine recipeMachine) {
            RecipeLogic logic = recipeMachine.getRecipeLogic();
            if (logic != null) {
                controls.add(recipeStatus(logic));
                controls.add(recipeProgress(logic));
            }
            GTRecipeType[] types = recipeMachine.getRecipeTypes();
            if (types != null && types.length > 1) {
                controls.add(recipeTypeControl(recipeMachine));
            }
            controls.add(new ControlDescriptor(SUSPEND, "Suspend after current recipe",
                    ControlKind.BUTTON, Set.of(ControlAction.CLICK), true, false,
                    Map.of("hint", "one-shot: set arguments value=false to clear")));
        }

        if (machine instanceof IOverclockMachine overclock) {
            controls.add(overclockControl(overclock));
        }

        if (machine instanceof ITieredMachine tiered) {
            Map<String, String> metadata = new LinkedHashMap<>();
            metadata.put("value", Integer.toString(tiered.getTier()));
            metadata.put("tier", Integer.toString(tiered.getTier()));
            metadata.put("max_voltage", Long.toString(tiered.getMaxVoltage()));
            controls.add(new ControlDescriptor(TIER, "Machine tier", ControlKind.INDICATOR,
                    Set.of(ControlAction.CLICK), true, false, metadata));
        }

        controls.addAll(energyControls(level, machine));

        if (machine instanceof IAutoOutputItem autoItem) {
            controls.add(toggle(AUTO_ITEM, "Auto-output items",
                    autoItem.isAutoOutputItems(), null));
            controls.add(sideControl(OUTPUT_ITEM_SIDE, "Item output side",
                    autoItem.getOutputFacingItems()));
            controls.add(toggle(INPUT_FROM_OUTPUT_ITEM, "Allow item input from output side",
                    autoItem.isAllowInputFromOutputSideItems(), null));
        }
        if (machine instanceof IAutoOutputFluid autoFluid) {
            controls.add(toggle(AUTO_FLUID, "Auto-output fluids",
                    autoFluid.isAutoOutputFluids(), null));
            controls.add(sideControl(OUTPUT_FLUID_SIDE, "Fluid output side",
                    autoFluid.getOutputFacingFluids()));
            controls.add(toggle(INPUT_FROM_OUTPUT_FLUID,
                    "Allow fluid input from output side",
                    autoFluid.isAllowInputFromOutputSideFluids(), null));
        }

        if (machine instanceof IMultiController controller) {
            Map<String, String> formed = new LinkedHashMap<>();
            formed.put("value", Boolean.toString(controller.isFormed()));
            formed.put("options", "true,false");
            controls.add(new ControlDescriptor(MB_FORMED, "Multiblock formed",
                    ControlKind.INDICATOR, Set.of(ControlAction.CLICK), true, false, formed));
            List<IMultiPart> parts = controller.getParts();
            List<String> partIds = new ArrayList<>();
            if (parts != null) {
                for (int i = 0; i < parts.size() && i < MAX_MB_PARTS; i++) {
                    IMultiPart part = parts.get(i);
                    if (part != null) {
                        partIds.add(part.self().getDefinition().getId().toString());
                    }
                }
            }
            Map<String, String> metadata = new LinkedHashMap<>();
            metadata.put("value", Integer.toString(parts == null ? 0 : parts.size()));
            metadata.put("count", Integer.toString(parts == null ? 0 : parts.size()));
            metadata.put("parts", String.join(",", partIds));
            controls.add(new ControlDescriptor(MB_PARTS, "Multiblock parts",
                    ControlKind.INDICATOR, Set.of(ControlAction.CLICK), true, false, metadata));
        }

        if (machine instanceof IHasCircuitSlot circuitSlot && circuitSlot.isCircuitSlotEnabled()) {
            controls.add(circuitControl(circuitSlot));
        }

        controls.addAll(coverControls(machine));
        controls.addAll(traitSlots(machine));
        return List.copyOf(controls);
    }

    @Override
    public ControlResult invoke(MachineContext context, String controlId, ControlAction action,
                                Map<String, Object> arguments) {
        ControlResult guard = ServerGuard.verify(context);
        if (guard != null) {
            return guard;
        }
        ServerLevel level = context.level(ServerLevel.class);
        MetaMachine machine = machine(context, level);
        if (machine == null) {
            return ControlResult.fail("GTCEU_NOT_MACHINE",
                    "Block entity is not a GregTech meta machine");
        }
        Map<String, Object> args = arguments == null ? Map.of() : arguments;
        try {
            if (WORKING.equals(controlId)) {
                return invokeWorking(level, machine, args);
            }
            if (SUSPEND.equals(controlId)) {
                return invokeSuspend(machine, args);
            }
            if (RECIPE_TYPE.equals(controlId)) {
                return invokeRecipeType(machine, args);
            }
            if (OVERCLOCK.equals(controlId)) {
                return invokeOverclock(machine, args);
            }
            if (AUTO_ITEM.equals(controlId) || AUTO_FLUID.equals(controlId)) {
                return invokeAutoOutput(machine, controlId, args);
            }
            if (OUTPUT_ITEM_SIDE.equals(controlId) || OUTPUT_FLUID_SIDE.equals(controlId)) {
                return invokeOutputSide(machine, controlId, args);
            }
            if (INPUT_FROM_OUTPUT_ITEM.equals(controlId)
                    || INPUT_FROM_OUTPUT_FLUID.equals(controlId)) {
                return invokeInputFromOutput(machine, controlId, args);
            }
            if (controlId.startsWith(COVER_PREFIX)) {
                return invokeCover(context, level, machine, controlId, args);
            }
            if (RECIPE_STATUS.equals(controlId) || RECIPE_PROGRESS.equals(controlId)
                    || ENERGY.equals(controlId) || TIER.equals(controlId)
                    || MB_FORMED.equals(controlId) || MB_PARTS.equals(controlId)
                    || CIRCUIT.equals(controlId) || controlId.startsWith(ITEM_PREFIX)
                    || controlId.startsWith(FLUID_PREFIX)) {
                return ControlResult.fail(ControlCodes.READ_ONLY,
                        "Control '" + controlId + "' is read-only");
            }
        } catch (RuntimeException error) {
            return ControlResult.fail("GTCEU_ERROR",
                    error.getClass().getSimpleName()
                            + (error.getMessage() == null ? "" : ": " + error.getMessage()));
        }
        return ControlResult.fail(ControlCodes.UNSUPPORTED_CONTROL,
                "Unknown GregTech control '" + controlId + "'");
    }

    // ---------------------------------------------------------------------
    // Machine state
    // ---------------------------------------------------------------------

    private ControlResult invokeWorking(ServerLevel level, MetaMachine machine,
                                        Map<String, Object> args) {
        IControllable controllable = GTCapabilityHelper.getControllable(level, machine.getPos(),
                null);
        if (controllable == null) {
            return ControlResult.fail(ControlCodes.UNSUPPORTED_CONTROL,
                    "Machine has no working-enabled control");
        }
        Boolean desired = desiredBoolean(args, controllable.isWorkingEnabled());
        if (desired == null) {
            return ControlResult.fail(ControlCodes.INVALID_ARGS,
                    "Expected true/false for working state");
        }
        controllable.setWorkingEnabled(desired);
        machine.markDirty();
        Map<String, Object> data = new LinkedHashMap<>();
        data.put("control", WORKING);
        data.put("value", desired);
        return ControlResult.ok("working -> " + desired, data);
    }

    private ControlResult invokeSuspend(MetaMachine machine, Map<String, Object> args) {
        if (!(machine instanceof IRecipeLogicMachine recipeMachine)
                || recipeMachine.getRecipeLogic() == null) {
            return ControlResult.fail(ControlCodes.UNSUPPORTED_CONTROL,
                    "Machine has no recipe logic");
        }
        Boolean desired = desiredBoolean(args, true);
        if (desired == null) {
            return ControlResult.fail(ControlCodes.INVALID_ARGS,
                    "Expected true/false for suspend-after-finish");
        }
        recipeMachine.getRecipeLogic().setSuspendAfterFinish(desired);
        machine.markDirty();
        return ControlResult.ok("suspend after finish -> " + desired,
                Map.of("control", SUSPEND, "value", desired));
    }

    private ControlResult invokeRecipeType(MetaMachine machine, Map<String, Object> args) {
        if (!(machine instanceof IRecipeLogicMachine recipeMachine)) {
            return ControlResult.fail(ControlCodes.UNSUPPORTED_CONTROL,
                    "Machine has no recipe types");
        }
        GTRecipeType[] types = recipeMachine.getRecipeTypes();
        if (types == null || types.length == 0) {
            return ControlResult.fail(ControlCodes.UNSUPPORTED_CONTROL,
                    "Machine exposes no recipe types");
        }
        Object raw = first(args, "value", "index", "text", "type");
        int index;
        if (raw == null) {
            return ControlResult.fail(ControlCodes.INVALID_ARGS, "A recipe type is required");
        }
        if (raw instanceof Number number) {
            index = number.intValue();
        } else {
            String text = String.valueOf(raw).trim();
            index = -1;
            for (int i = 0; i < types.length; i++) {
                if (types[i].registryName.toString().equalsIgnoreCase(text)
                        || Integer.toString(i).equals(text)) {
                    index = i;
                    break;
                }
            }
        }
        if (index < 0 || index >= types.length) {
            return ControlResult.fail(ControlCodes.OUT_OF_RANGE,
                    "Recipe type " + raw + " is outside 0.." + (types.length - 1));
        }
        recipeMachine.setActiveRecipeType(index);
        machine.markDirty();
        Map<String, Object> data = new LinkedHashMap<>();
        data.put("control", RECIPE_TYPE);
        data.put("value", index);
        data.put("recipe_type", types[index].registryName.toString());
        return ControlResult.ok("recipe type -> " + types[index].registryName, data);
    }

    private ControlResult invokeOverclock(MetaMachine machine, Map<String, Object> args) {
        if (!(machine instanceof IOverclockMachine overclock)) {
            return ControlResult.fail(ControlCodes.UNSUPPORTED_CONTROL,
                    "Machine has no overclock control");
        }
        int current = overclock.getOverclockTier();
        Object raw = first(args, "value", "tier", "text");
        int desired;
        if (raw == null) {
            if (args.containsKey("increment") || args.containsKey("delta")) {
                desired = current + 1;
            } else {
                return ControlResult.fail(ControlCodes.INVALID_ARGS,
                        "An overclock tier is required");
            }
        } else if (raw instanceof Number number) {
            desired = number.intValue();
        } else {
            try {
                desired = Integer.parseInt(String.valueOf(raw).trim());
            } catch (NumberFormatException error) {
                return ControlResult.fail(ControlCodes.INVALID_ARGS,
                        "Expected an integer overclock tier");
            }
        }
        if (desired < overclock.getMinOverclockTier()
                || desired > overclock.getMaxOverclockTier()) {
            return ControlResult.fail(ControlCodes.OUT_OF_RANGE,
                    "Overclock tier " + desired + " is outside "
                            + overclock.getMinOverclockTier() + ".."
                            + overclock.getMaxOverclockTier());
        }
        overclock.setOverclockTier(desired);
        machine.markDirty();
        Map<String, Object> data = new LinkedHashMap<>();
        data.put("control", OVERCLOCK);
        data.put("value", desired);
        data.put("voltage", overclock.getOverclockVoltage());
        return ControlResult.ok("overclock -> " + desired, data);
    }

    private ControlResult invokeAutoOutput(MetaMachine machine, String controlId,
                                           Map<String, Object> args) {
        boolean item = AUTO_ITEM.equals(controlId);
        if (item && !(machine instanceof IAutoOutputItem autoItem)) {
            return ControlResult.fail(ControlCodes.UNSUPPORTED_CONTROL,
                    "Machine has no item auto-output");
        }
        if (!item && !(machine instanceof IAutoOutputFluid)) {
            return ControlResult.fail(ControlCodes.UNSUPPORTED_CONTROL,
                    "Machine has no fluid auto-output");
        }
        boolean current = item ? ((IAutoOutputItem) machine).isAutoOutputItems()
                : ((IAutoOutputFluid) machine).isAutoOutputFluids();
        Boolean desired = desiredBoolean(args, current);
        if (desired == null) {
            return ControlResult.fail(ControlCodes.INVALID_ARGS,
                    "Expected true/false for auto-output");
        }
        if (item) {
            ((IAutoOutputItem) machine).setAutoOutputItems(desired);
        } else {
            ((IAutoOutputFluid) machine).setAutoOutputFluids(desired);
        }
        machine.markDirty();
        machine.notifyBlockUpdate();
        return ControlResult.ok("auto-output " + (item ? "items" : "fluids") + " -> " + desired,
                Map.of("control", controlId, "value", desired));
    }

    private ControlResult invokeOutputSide(MetaMachine machine, String controlId,
                                           Map<String, Object> args) {
        boolean item = OUTPUT_ITEM_SIDE.equals(controlId);
        String text = firstString(args, "value", "side", "text");
        Direction side = text == null ? null
                : Direction.byName(text.trim().toLowerCase(Locale.ROOT));
        if (side == null) {
            return ControlResult.fail(ControlCodes.INVALID_ARGS,
                    "A side name is required (north/south/east/west/up/down)");
        }
        if (item) {
            if (!(machine instanceof IAutoOutputItem autoItem)) {
                return ControlResult.fail(ControlCodes.UNSUPPORTED_CONTROL,
                        "Machine has no item output side");
            }
            autoItem.setOutputFacingItems(side);
        } else {
            if (!(machine instanceof IAutoOutputFluid autoFluid)) {
                return ControlResult.fail(ControlCodes.UNSUPPORTED_CONTROL,
                        "Machine has no fluid output side");
            }
            autoFluid.setOutputFacingFluids(side);
        }
        machine.markDirty();
        machine.notifyBlockUpdate();
        Map<String, Object> data = new LinkedHashMap<>();
        data.put("control", controlId);
        data.put("side", side.getSerializedName());
        return ControlResult.ok("output side -> " + side.getSerializedName(), data);
    }

    private ControlResult invokeInputFromOutput(MetaMachine machine, String controlId,
                                                Map<String, Object> args) {
        boolean item = INPUT_FROM_OUTPUT_ITEM.equals(controlId);
        if (item && !(machine instanceof IAutoOutputItem autoItem)) {
            return ControlResult.fail(ControlCodes.UNSUPPORTED_CONTROL,
                    "Machine has no item output side");
        }
        if (!item && !(machine instanceof IAutoOutputFluid)) {
            return ControlResult.fail(ControlCodes.UNSUPPORTED_CONTROL,
                    "Machine has no fluid output side");
        }
        boolean current = item
                ? ((IAutoOutputItem) machine).isAllowInputFromOutputSideItems()
                : ((IAutoOutputFluid) machine).isAllowInputFromOutputSideFluids();
        Boolean desired = desiredBoolean(args, current);
        if (desired == null) {
            return ControlResult.fail(ControlCodes.INVALID_ARGS,
                    "Expected true/false for input-from-output");
        }
        if (item) {
            ((IAutoOutputItem) machine).setAllowInputFromOutputSideItems(desired);
        } else {
            ((IAutoOutputFluid) machine).setAllowInputFromOutputSideFluids(desired);
        }
        machine.markDirty();
        machine.notifyBlockUpdate();
        return ControlResult.ok("input from output side -> " + desired,
                Map.of("control", controlId, "value", desired));
    }

    // ---------------------------------------------------------------------
    // Covers
    // ---------------------------------------------------------------------

    private ControlResult invokeCover(MachineContext context, ServerLevel level,
                                      MetaMachine machine, String controlId,
                                      Map<String, Object> args) {
        String remainder = controlId.substring(COVER_PREFIX.length());
        int dot = remainder.indexOf('.');
        if (dot <= 0) {
            return ControlResult.fail(ControlCodes.UNSUPPORTED_CONTROL,
                    "Malformed cover control '" + controlId + "'");
        }
        Direction side = Direction.byName(remainder.substring(0, dot));
        String action = remainder.substring(dot + 1);
        if (side == null) {
            return ControlResult.fail(ControlCodes.INVALID_ARGS,
                    "Unknown cover side in '" + controlId + "'");
        }
        ICoverable coverable = machine.getCoverContainer();
        if (coverable == null) {
            return ControlResult.fail(ControlCodes.UNSUPPORTED_CONTROL,
                    "Machine is not coverable");
        }
        switch (action) {
            case "remove":
                return removeCover(level, machine, coverable, side, context);
            case "place":
                return placeCover(level, machine, coverable, side, context, args);
            case "io":
                return setCoverIo(machine, coverable, side, args);
            case "rate":
                return setCoverRate(machine, coverable, side, args);
            case "working":
                return setCoverWorking(machine, coverable, side, args);
            default:
                return ControlResult.fail(ControlCodes.UNSUPPORTED_CONTROL,
                        "Unknown cover action '" + action + "'");
        }
    }

    private ControlResult removeCover(ServerLevel level, MetaMachine machine,
                                      ICoverable coverable, Direction side,
                                      MachineContext context) {
        CoverBehavior cover = coverable.getCoverAtSide(side);
        if (cover == null) {
            return ControlResult.fail("GTCEU_NO_COVER",
                    "No cover on " + side.getSerializedName());
        }
        ServerPlayer player = ServerGuard.actor(context, level);
        String coverId = cover.coverDefinition.getId().toString();
        if (!coverable.removeCover(true, side, player)) {
            return ControlResult.fail("GTCEU_COVER_REMOVE_FAILED",
                    "GregTech refused to remove the cover");
        }
        machine.markDirty();
        Map<String, Object> data = new LinkedHashMap<>();
        data.put("control", COVER_PREFIX + side.getSerializedName() + ".remove");
        data.put("cover", coverId);
        return ControlResult.ok("removed " + coverId + " from "
                + side.getSerializedName(), data);
    }

    private ControlResult placeCover(ServerLevel level, MetaMachine machine,
                                     ICoverable coverable, Direction side,
                                     MachineContext context, Map<String, Object> args) {
        if (coverable.getCoverAtSide(side) != null) {
            return ControlResult.fail("GTCEU_COVER_PRESENT",
                    "A cover is already attached to " + side.getSerializedName());
        }
        ServerPlayer player = ServerGuard.actor(context, level);
        if (player == null) {
            return ControlResult.fail(ControlCodes.NO_PERMISSION, "AI player is not online");
        }
        String wanted = firstString(args, "value", "item", "cover", "text");
        int slot = -1;
        CoverDefinition definition = null;
        for (int i = 0; i < player.getInventory().getContainerSize(); i++) {
            ItemStack stack = player.getInventory().getItem(i);
            CoverDefinition candidate = coverDefinition(stack);
            if (candidate == null) {
                continue;
            }
            String itemId = BuiltInRegistries.ITEM.getKey(stack.getItem()).toString();
            if (wanted == null || wanted.isBlank() || wanted.equalsIgnoreCase(itemId)
                    || wanted.equalsIgnoreCase(candidate.getId().toString())) {
                slot = i;
                definition = candidate;
                break;
            }
        }
        if (definition == null) {
            return ControlResult.fail("GTCEU_NO_COVER_ITEM",
                    wanted == null
                            ? "AI player carries no GregTech cover"
                            : "AI player carries no cover matching '" + wanted + "'");
        }
        if (!coverable.canPlaceCoverOnSide(definition, side)) {
            return ControlResult.fail("GTCEU_COVER_NOT_PLACEABLE",
                    "Cover cannot be placed on " + side.getSerializedName());
        }
        ItemStack stack = player.getInventory().getItem(slot);
        boolean placed = coverable.placeCoverOnSide(side, stack, definition, player);
        if (!placed) {
            return ControlResult.fail("GTCEU_COVER_PLACE_FAILED",
                    "GregTech refused to place the cover");
        }
        if (!player.isCreative()) {
            stack.shrink(1);
            player.getInventory().setItem(slot, stack);
        }
        machine.markDirty();
        Map<String, Object> data = new LinkedHashMap<>();
        data.put("control", COVER_PREFIX + side.getSerializedName() + ".place");
        data.put("cover", definition.getId().toString());
        data.put("side", side.getSerializedName());
        return ControlResult.ok("placed " + definition.getId() + " on "
                + side.getSerializedName(), data);
    }

    private ControlResult setCoverIo(MetaMachine machine, ICoverable coverable,
                                     Direction side, Map<String, Object> args) {
        CoverBehavior cover = coverable.getCoverAtSide(side);
        if (!(cover instanceof ConveyorCover) && !(cover instanceof PumpCover)) {
            return ControlResult.fail(ControlCodes.UNSUPPORTED_CONTROL,
                    "Cover on " + side.getSerializedName() + " has no IO mode");
        }
        String text = firstString(args, "value", "mode", "text");
        IO io = parseIo(text);
        if (io == null) {
            return ControlResult.fail(ControlCodes.INVALID_ARGS,
                    "Expected import/export (in/out)");
        }
        if (cover instanceof ConveyorCover conveyor) {
            conveyor.setIo(io);
        } else {
            ((PumpCover) cover).setIo(io);
        }
        machine.markDirty();
        machine.notifyBlockUpdate();
        Map<String, Object> data = new LinkedHashMap<>();
        data.put("control", COVER_PREFIX + side.getSerializedName() + ".io");
        data.put("value", io.name().toLowerCase(Locale.ROOT));
        return ControlResult.ok("cover " + side.getSerializedName() + " io -> "
                + io.name().toLowerCase(Locale.ROOT), data);
    }

    private ControlResult setCoverRate(MetaMachine machine, ICoverable coverable,
                                       Direction side, Map<String, Object> args) {
        CoverBehavior cover = coverable.getCoverAtSide(side);
        int rate;
        int max;
        if (cover instanceof ConveyorCover conveyor) {
            max = conveyor.maxItemTransferRate;
        } else if (cover instanceof PumpCover pump) {
            max = pump.maxFluidTransferRate;
        } else {
            return ControlResult.fail(ControlCodes.UNSUPPORTED_CONTROL,
                    "Cover on " + side.getSerializedName() + " has no transfer rate");
        }
        Object raw = first(args, "value", "rate", "text");
        if (raw == null) {
            return ControlResult.fail(ControlCodes.INVALID_ARGS, "A transfer rate is required");
        }
        try {
            rate = raw instanceof Number number ? number.intValue()
                    : Integer.parseInt(String.valueOf(raw).trim());
        } catch (NumberFormatException error) {
            return ControlResult.fail(ControlCodes.INVALID_ARGS,
                    "Expected an integer transfer rate");
        }
        if (rate < 1 || rate > max) {
            return ControlResult.fail(ControlCodes.OUT_OF_RANGE,
                    "Transfer rate " + rate + " is outside 1.." + max);
        }
        if (cover instanceof ConveyorCover conveyor) {
            conveyor.setTransferRate(rate);
        } else {
            ((PumpCover) cover).setTransferRate(rate);
        }
        machine.markDirty();
        Map<String, Object> data = new LinkedHashMap<>();
        data.put("control", COVER_PREFIX + side.getSerializedName() + ".rate");
        data.put("value", rate);
        data.put("max", max);
        return ControlResult.ok("cover " + side.getSerializedName() + " rate -> " + rate, data);
    }

    private ControlResult setCoverWorking(MetaMachine machine, ICoverable coverable,
                                          Direction side, Map<String, Object> args) {
        CoverBehavior cover = coverable.getCoverAtSide(side);
        if (!(cover instanceof IControllable controllable)) {
            return ControlResult.fail(ControlCodes.UNSUPPORTED_CONTROL,
                    "Cover on " + side.getSerializedName() + " has no working toggle");
        }
        Boolean desired = desiredBoolean(args, controllable.isWorkingEnabled());
        if (desired == null) {
            return ControlResult.fail(ControlCodes.INVALID_ARGS,
                    "Expected true/false for cover working state");
        }
        controllable.setWorkingEnabled(desired);
        machine.markDirty();
        return ControlResult.ok("cover " + side.getSerializedName() + " working -> " + desired,
                Map.of("control", COVER_PREFIX + side.getSerializedName() + ".working",
                        "value", desired));
    }

    private static List<ControlDescriptor> coverControls(MetaMachine machine) {
        List<ControlDescriptor> controls = new ArrayList<>();
        ICoverable coverable = machine.getCoverContainer();
        if (coverable == null) {
            return controls;
        }
        for (Direction side : Direction.values()) {
            CoverBehavior cover = coverable.getCoverAtSide(side);
            String base = COVER_PREFIX + side.getSerializedName() + ".";
            if (cover == null) {
                controls.add(placeCoverControl(side));
                continue;
            }
            Map<String, String> metadata = new LinkedHashMap<>();
            metadata.put("side", side.getSerializedName());
            metadata.put("cover", cover.coverDefinition.getId().toString());
            metadata.put("value", cover.coverDefinition.getId().toString());
            if (cover instanceof IIOCover ioCover) {
                metadata.put("io", ioCover.getIo().name().toLowerCase(Locale.ROOT));
                metadata.put("rate", Integer.toString(ioCover.getTransferRate()));
                metadata.put("manual_io",
                        ioCover.getManualIOMode().name().toLowerCase(Locale.ROOT));
            }
            controls.add(new ControlDescriptor(base + "id", "Cover " + side.getSerializedName(),
                    ControlKind.INDICATOR, Set.of(ControlAction.CLICK), true, false, metadata));

            if (cover instanceof ConveyorCover conveyor) {
                controls.add(ioControl(base + "io", side, conveyor.getIo()));
                controls.add(rateControl(base + "rate", side, conveyor.getTransferRate(),
                        conveyor.maxItemTransferRate, "items/t"));
                controls.add(toggle(base + "working", "Cover " + side.getSerializedName()
                        + " working", conveyor.isWorkingEnabled(), null));
                controls.add(removeCoverControl(side));
            } else if (cover instanceof PumpCover pump) {
                controls.add(ioControl(base + "io", side, pump.getIo()));
                controls.add(rateControl(base + "rate", side, pump.getTransferRate(),
                        pump.maxFluidTransferRate, "mB/t"));
                controls.add(toggle(base + "working", "Cover " + side.getSerializedName()
                        + " working", pump.isWorkingEnabled(), null));
                controls.add(removeCoverControl(side));
            }
        }
        return controls;
    }

    private static ControlDescriptor placeCoverControl(Direction side) {
        Map<String, String> metadata = new LinkedHashMap<>();
        metadata.put("side", side.getSerializedName());
        metadata.put("hint", "arguments value = cover item id; uses an item from the AI inventory");
        return new ControlDescriptor(COVER_PREFIX + side.getSerializedName() + ".place",
                "Place cover on " + side.getSerializedName(), ControlKind.BUTTON,
                Set.of(ControlAction.CLICK, ControlAction.SUBMIT), true, false, metadata);
    }

    private static ControlDescriptor removeCoverControl(Direction side) {
        Map<String, String> metadata = new LinkedHashMap<>();
        metadata.put("side", side.getSerializedName());
        metadata.put("destructive", "true");
        return new ControlDescriptor(COVER_PREFIX + side.getSerializedName() + ".remove",
                "Remove cover from " + side.getSerializedName(), ControlKind.BUTTON,
                Set.of(ControlAction.CLICK), true, true, metadata);
    }

    private static ControlDescriptor ioControl(String id, Direction side, IO current) {
        Map<String, String> metadata = new LinkedHashMap<>();
        metadata.put("value", current.name().toLowerCase(Locale.ROOT));
        metadata.put("options", "in,out");
        metadata.put("side", side.getSerializedName());
        return new ControlDescriptor(id, "Cover IO " + side.getSerializedName(),
                ControlKind.DROPDOWN, SELECT_ACTIONS, true, false, metadata);
    }

    private static ControlDescriptor rateControl(String id, Direction side, int value, int max,
                                                 String unit) {
        Map<String, String> metadata = new LinkedHashMap<>();
        metadata.put("value", Integer.toString(value));
        metadata.put("min", "1");
        metadata.put("max", Integer.toString(max));
        metadata.put("step", "1");
        metadata.put("unit", unit);
        metadata.put("side", side.getSerializedName());
        return new ControlDescriptor(id, "Cover rate " + side.getSerializedName(),
                ControlKind.SLIDER, VALUE_ACTIONS, true, false, metadata);
    }

    // ---------------------------------------------------------------------
    // Read-only descriptors
    // ---------------------------------------------------------------------

    private static ControlDescriptor recipeStatus(RecipeLogic logic) {
        Map<String, String> metadata = new LinkedHashMap<>();
        metadata.put("value", logic.getStatus().getSerializedName());
        metadata.put("options", "idle,working,waiting,suspend");
        metadata.put("active", Boolean.toString(logic.isActive()));
        metadata.put("working_enabled", Boolean.toString(logic.isWorkingEnabled()));
        return new ControlDescriptor(RECIPE_STATUS, "Recipe status", ControlKind.INDICATOR,
                Set.of(ControlAction.CLICK), true, false, metadata);
    }

    private static ControlDescriptor recipeProgress(RecipeLogic logic) {
        GTRecipe recipe = logic.getLastRecipe();
        Map<String, String> metadata = new LinkedHashMap<>();
        metadata.put("value", Integer.toString(logic.getProgress()));
        metadata.put("progress", Integer.toString(logic.getProgress()));
        metadata.put("max_progress", Integer.toString(logic.getMaxProgress()));
        metadata.put("percent", Double.toString(logic.getProgressPercent()));
        metadata.put("duration", Integer.toString(logic.getDuration()));
        metadata.put("recipe", recipe == null || recipe.id == null ? ""
                : recipe.id.toString());
        return new ControlDescriptor(RECIPE_PROGRESS, "Recipe progress",
                ControlKind.INDICATOR, Set.of(ControlAction.CLICK), true, false, metadata);
    }

    private static ControlDescriptor recipeTypeControl(IRecipeLogicMachine machine) {
        GTRecipeType[] types = machine.getRecipeTypes();
        List<String> options = new ArrayList<>();
        for (GTRecipeType type : types) {
            options.add(type.registryName.toString());
        }
        Map<String, String> metadata = new LinkedHashMap<>();
        metadata.put("value", Integer.toString(machine.getActiveRecipeType()));
        metadata.put("options", String.join(",", options));
        metadata.put("recipe_type", machine.getRecipeType().registryName.toString());
        return new ControlDescriptor(RECIPE_TYPE, "Recipe type", ControlKind.DROPDOWN,
                SELECT_ACTIONS, true, false, metadata);
    }

    private static ControlDescriptor overclockControl(IOverclockMachine overclock) {
        Map<String, String> metadata = new LinkedHashMap<>();
        metadata.put("value", Integer.toString(overclock.getOverclockTier()));
        metadata.put("min", Integer.toString(overclock.getMinOverclockTier()));
        metadata.put("max", Integer.toString(overclock.getMaxOverclockTier()));
        metadata.put("step", "1");
        metadata.put("voltage", Long.toString(overclock.getOverclockVoltage()));
        return new ControlDescriptor(OVERCLOCK, "Overclock tier", ControlKind.SLIDER,
                VALUE_ACTIONS, true, false, metadata);
    }

    private static List<ControlDescriptor> energyControls(ServerLevel level,
                                                          MetaMachine machine) {
        List<ControlDescriptor> controls = new ArrayList<>();
        long stored = 0L;
        long capacity = 0L;
        long inputVoltage = 0L;
        long inputAmperage = 0L;
        long outputVoltage = 0L;
        long outputAmperage = 0L;
        boolean any = false;

        IEnergyContainer main = GTCapabilityHelper.getEnergyContainer(level, machine.getPos(),
                null);
        if (main != null) {
            any = true;
            stored += main.getEnergyStored();
            capacity += main.getEnergyCapacity();
            inputVoltage = Math.max(inputVoltage, main.getInputVoltage());
            inputAmperage = Math.max(inputAmperage, main.getInputAmperage());
            outputVoltage = Math.max(outputVoltage, main.getOutputVoltage());
            outputAmperage = Math.max(outputAmperage, main.getOutputAmperage());
        }
        if (machine instanceof IMultiController controller && controller.getParts() != null) {
            for (IMultiPart part : controller.getParts()) {
                if (part == null) {
                    continue;
                }
                IEnergyContainer partContainer = GTCapabilityHelper.getEnergyContainer(level,
                        part.self().getPos(), null);
                if (partContainer == null) {
                    continue;
                }
                any = true;
                stored += partContainer.getEnergyStored();
                capacity += partContainer.getEnergyCapacity();
                inputVoltage = Math.max(inputVoltage, partContainer.getInputVoltage());
                inputAmperage += partContainer.getInputAmperage();
                outputVoltage = Math.max(outputVoltage, partContainer.getOutputVoltage());
                outputAmperage += partContainer.getOutputAmperage();
            }
        }
        if (!any) {
            return controls;
        }
        Map<String, String> metadata = new LinkedHashMap<>();
        metadata.put("value", Long.toString(stored));
        metadata.put("stored", Long.toString(stored));
        metadata.put("capacity", Long.toString(capacity));
        metadata.put("input_voltage", Long.toString(inputVoltage));
        metadata.put("input_amperage", Long.toString(inputAmperage));
        metadata.put("output_voltage", Long.toString(outputVoltage));
        metadata.put("output_amperage", Long.toString(outputAmperage));
        metadata.put("unit", "EU");
        controls.add(new ControlDescriptor(ENERGY, "Energy", ControlKind.INDICATOR,
                Set.of(ControlAction.CLICK), true, false, metadata));
        return controls;
    }

    private static ControlDescriptor circuitControl(IHasCircuitSlot circuitSlot) {
        NotifiableItemStackHandler handler = circuitSlot.getCircuitInventory();
        ItemStack stack = ItemStack.EMPTY;
        if (handler != null && handler.getSlots() > 0) {
            stack = handler.getStackInSlot(0);
        }
        Map<String, String> metadata = new LinkedHashMap<>();
        metadata.put("item", stack.isEmpty() ? "minecraft:air"
                : BuiltInRegistries.ITEM.getKey(stack.getItem()).toString());
        metadata.put("count", Integer.toString(stack.getCount()));
        metadata.put("value", stack.isEmpty() ? "" : metadata.get("item"));
        return new ControlDescriptor(CIRCUIT, "Circuit", ControlKind.INDICATOR,
                Set.of(ControlAction.CLICK), true, false, metadata);
    }

    private static List<ControlDescriptor> traitSlots(MetaMachine machine) {
        List<ControlDescriptor> controls = new ArrayList<>();
        int itemHandlerIndex = 0;
        int fluidTankIndex = 0;
        int itemSlots = 0;
        int fluidTanks = 0;
        for (MachineTrait trait : machine.getTraits()) {
            if (trait instanceof NotifiableItemStackHandler handler && itemSlots < MAX_ITEM_SLOTS) {
                int handlerId = itemHandlerIndex++;
                String io = handler.handlerIO.name().toLowerCase(Locale.ROOT);
                for (int slot = 0; slot < handler.getSlots() && itemSlots < MAX_ITEM_SLOTS;
                     slot++, itemSlots++) {
                    ItemStack stack = handler.getStackInSlot(slot);
                    Map<String, String> metadata = new LinkedHashMap<>();
                    metadata.put("handler", Integer.toString(handlerId));
                    metadata.put("slot", Integer.toString(slot));
                    metadata.put("io", io);
                    metadata.put("item", stack.isEmpty() ? "minecraft:air"
                            : BuiltInRegistries.ITEM.getKey(stack.getItem()).toString());
                    metadata.put("count", Integer.toString(stack.getCount()));
                    metadata.put("value", stack.isEmpty() ? ""
                            : stack.getCount() + "x " + metadata.get("item"));
                    controls.add(new ControlDescriptor(ITEM_PREFIX + handlerId + "." + slot,
                            "Item " + handlerId + "/" + slot, ControlKind.INDICATOR,
                            Set.of(ControlAction.CLICK), true, false, metadata));
                }
            } else if (trait instanceof NotifiableFluidTank tank && fluidTanks < MAX_FLUID_TANKS) {
                int tankId = fluidTankIndex++;
                String io = tank.handlerIO.name().toLowerCase(Locale.ROOT);
                for (int index = 0; index < tank.getTanks() && fluidTanks < MAX_FLUID_TANKS;
                     index++, fluidTanks++) {
                    FluidStack fluid = tank.getFluidInTank(index);
                    Map<String, String> metadata = new LinkedHashMap<>();
                    metadata.put("handler", Integer.toString(tankId));
                    metadata.put("tank", Integer.toString(index));
                    metadata.put("io", io);
                    metadata.put("fluid", fluid.isEmpty() ? "minecraft:empty"
                            : BuiltInRegistries.FLUID.getKey(fluid.getFluid()).toString());
                    metadata.put("amount", Integer.toString(fluid.getAmount()));
                    metadata.put("capacity", Integer.toString(tank.getTankCapacity(index)));
                    metadata.put("value", Integer.toString(fluid.getAmount()));
                    controls.add(new ControlDescriptor(FLUID_PREFIX + tankId + "." + index,
                            "Tank " + tankId + "/" + index, ControlKind.INDICATOR,
                            Set.of(ControlAction.CLICK), true, false, metadata));
                }
            }
        }
        return controls;
    }

    // ---------------------------------------------------------------------
    // Helpers
    // ---------------------------------------------------------------------

    private static MetaMachine machine(MachineContext context, ServerLevel level) {
        if (context == null || level == null) {
            return null;
        }
        return MetaMachine.getMachine(level, new BlockPos(context.x(), context.y(), context.z()));
    }

    private static CoverDefinition coverDefinition(ItemStack stack) {
        if (stack == null || stack.isEmpty()) {
            return null;
        }
        if (stack.getItem() instanceof IComponentItem componentItem) {
            List<IItemComponent> components = componentItem.getComponents();
            if (components != null) {
                for (IItemComponent component : components) {
                    if (component instanceof CoverPlaceBehavior behavior) {
                        return behavior.coverDefinition();
                    }
                }
            }
        }
        return null;
    }

    private static IO parseIo(String text) {
        if (text == null) {
            return null;
        }
        String normalized = text.trim().toLowerCase(Locale.ROOT);
        switch (normalized) {
            case "in":
            case "import":
            case "input":
                return IO.IN;
            case "out":
            case "export":
            case "output":
                return IO.OUT;
            case "both":
                return IO.BOTH;
            case "none":
                return IO.NONE;
            default:
                return null;
        }
    }

    private static ControlDescriptor toggle(String id, String label, boolean value,
                                             String tooltip) {
        Map<String, String> metadata = new LinkedHashMap<>();
        metadata.put("value", Boolean.toString(value));
        metadata.put("options", "true,false");
        if (tooltip != null) {
            metadata.put("tooltip", tooltip);
        }
        return new ControlDescriptor(id, label, ControlKind.TOGGLE, TOGGLE_ACTIONS,
                true, false, metadata);
    }

    private static ControlDescriptor sideControl(String id, String label, Direction current) {
        List<String> options = new ArrayList<>();
        for (Direction direction : Direction.values()) {
            options.add(direction.getSerializedName());
        }
        Map<String, String> metadata = new LinkedHashMap<>();
        metadata.put("value", current == null ? "null" : current.getSerializedName());
        metadata.put("options", String.join(",", options));
        return new ControlDescriptor(id, label, ControlKind.DROPDOWN, SELECT_ACTIONS,
                true, false, metadata);
    }

    private static Boolean desiredBoolean(Map<String, Object> args, boolean current) {
        Object raw = first(args, "value", "enabled", "state", "text", "mode");
        if (raw == null) {
            return !current;
        }
        if (raw instanceof Boolean bool) {
            return bool;
        }
        if (raw instanceof Number number) {
            return number.intValue() != 0;
        }
        String text = String.valueOf(raw).trim().toLowerCase(Locale.ROOT);
        if (text.isEmpty() || "toggle".equals(text) || "cycle".equals(text)) {
            return !current;
        }
        if ("true".equals(text) || "on".equals(text) || "yes".equals(text)
                || "1".equals(text) || "enable".equals(text) || "enabled".equals(text)) {
            return true;
        }
        if ("false".equals(text) || "off".equals(text) || "no".equals(text)
                || "0".equals(text) || "disable".equals(text) || "disabled".equals(text)) {
            return false;
        }
        return null;
    }

    private static Object first(Map<String, Object> args, String... keys) {
        for (String key : keys) {
            if (args.containsKey(key)) {
                return args.get(key);
            }
        }
        return null;
    }

    private static String firstString(Map<String, Object> args, String... keys) {
        Object value = first(args, keys);
        return value == null ? null : String.valueOf(value);
    }
}
