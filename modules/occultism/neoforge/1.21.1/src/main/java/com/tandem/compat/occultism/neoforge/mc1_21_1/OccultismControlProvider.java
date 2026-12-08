package com.tandem.compat.occultism.neoforge.mc1_21_1;

import com.klikli_dev.occultism.api.common.data.GlobalBlockPos;
import com.klikli_dev.occultism.api.common.data.MachineReference;
import com.klikli_dev.occultism.api.common.data.SortDirection;
import com.klikli_dev.occultism.api.common.data.SortType;
import com.klikli_dev.occultism.common.block.crops.IReplantableCrops;
import com.klikli_dev.occultism.common.block.crops.ReplantableCropsBlock;
import com.klikli_dev.occultism.common.blockentity.DimensionalMineshaftBlockEntity;
import com.klikli_dev.occultism.common.blockentity.GoldenSacrificialBowlBlockEntity;
import com.klikli_dev.occultism.common.blockentity.SacrificialBowlBlockEntity;
import com.klikli_dev.occultism.common.blockentity.StorageControllerBlockEntity;
import com.klikli_dev.occultism.crafting.recipe.RitualRecipe;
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
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.ItemInteractionResult;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.crafting.RecipeHolder;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.CropBlock;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.neoforged.neoforge.items.ItemStackHandler;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;

/**
 * Tandem controls for Occultism 1.197.x (NeoForge 1.21.1).
 *
 * <p>Uses the public ritual bowl state/start/stop methods, the public storage controller sort
 * setters/status, the public dimensional mineshaft state and the replantable-crop interface. No
 * GUI clicking and no NBT writes.</p>
 *
 * <p>Covered families:</p>
 * <ul>
 *   <li>sacrificial bowl &mdash; item, ritual recipe, progress, sacrifice/item-use flags and guarded
 *       start/stop;</li>
 *   <li>storage controller &mdash; item-type usage, linked machines, sort type/direction;</li>
 *   <li>dimensional mineshaft &mdash; mining time, rolls, input/output snapshots;</li>
 *   <li>replantable crops &mdash; crop/soil status and public replanting harvest.</li>
 * </ul>
 */
final class OccultismControlProvider implements MachineControlProvider {
    private static final Logger LOG = LoggerFactory.getLogger("tandem-compat/occultism");
    private static final String MOD_ID = "occultism";
    private static final String PREFIX = MOD_ID + ".";
    private static final String BOWL_STATUS = PREFIX + "ritual.status";
    private static final String BOWL_ACTIVATE = PREFIX + "ritual.activate";
    private static final String BOWL_START = PREFIX + "ritual.start";
    private static final String BOWL_STOP = PREFIX + "ritual.stop";
    private static final String BOWL_ITEM = PREFIX + "ritual.item";
    private static final String STORAGE_STATUS = PREFIX + "storage.status";
    private static final String STORAGE_SORT_TYPE = PREFIX + "storage.sort_type";
    private static final String STORAGE_SORT_DIRECTION = PREFIX + "storage.sort_direction";
    private static final String MINESHAFT_STATUS = PREFIX + "mineshaft.status";
    private static final String MINESHAFT_INPUT = PREFIX + "mineshaft.input";
    private static final String MINESHAFT_OUTPUT = PREFIX + "mineshaft.output";
    private static final String CROP_STATUS = PREFIX + "crop.status";
    private static final String CROP_HARVEST = PREFIX + "crop.harvest";

    private static final Set<ControlAction> SELECT_ACTIONS =
            Set.of(ControlAction.SELECT, ControlAction.SET_VALUE, ControlAction.CLICK);

    private final String providerId;
    private final String targetModId;
    private final String adapterVersion;
    private final String compiledApiVersion;

    OccultismControlProvider(String providerId, String targetModId, String adapterVersion,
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
        try {
            BlockEntity blockEntity = context.blockEntity(BlockEntity.class);
            if (blockEntity instanceof SacrificialBowlBlockEntity
                    || blockEntity instanceof StorageControllerBlockEntity
                    || blockEntity instanceof DimensionalMineshaftBlockEntity) {
                return true;
            }
            BlockState state = state(context);
            return state != null && state.getBlock() instanceof ReplantableCropsBlock;
        } catch (Throwable t) {
            LOG.debug("supports() failed for {}", context.posString(), t);
            return false;
        }
    }

    @Override
    public List<ControlDescriptor> describe(MachineContext context) {
        if (context == null) {
            return List.of();
        }
        try {
            List<ControlDescriptor> controls = new ArrayList<>();
            BlockEntity blockEntity = context.blockEntity(BlockEntity.class);
            if (blockEntity instanceof GoldenSacrificialBowlBlockEntity bowl) {
                describeGoldenBowl(controls, context, bowl);
            } else if (blockEntity instanceof SacrificialBowlBlockEntity bowl) {
                describeBowl(controls, bowl);
            } else if (blockEntity instanceof StorageControllerBlockEntity controller) {
                describeStorage(controls, controller);
            } else if (blockEntity instanceof DimensionalMineshaftBlockEntity mineshaft) {
                describeMineshaft(controls, mineshaft);
            } else {
                BlockState state = state(context);
                if (state != null && state.getBlock() instanceof ReplantableCropsBlock) {
                    describeCrop(controls, context, state);
                }
            }
            return List.copyOf(controls);
        } catch (Throwable t) {
            LOG.warn("describe() failed for {}; returning no controls", context.posString(), t);
            return List.of();
        }
    }

    @Override
    public ControlResult invoke(MachineContext context, String controlId, ControlAction action,
                                Map<String, Object> arguments) {
        return ControlRunner.run(providerId, context, controlId, action, () -> {
            if (context == null || controlId == null) {
                return ControlResult.fail(ControlCodes.INVALID_ARGS,
                        "A context and control id are required");
            }
            if (isIndicator(controlId)) {
                return ControlResult.fail(ControlCodes.READ_ONLY,
                        "Control '" + controlId + "' is read-only");
            }

            BlockEntity blockEntity = context.blockEntity(BlockEntity.class);
            if (blockEntity instanceof GoldenSacrificialBowlBlockEntity bowl) {
                if (BOWL_ACTIVATE.equals(controlId)) {
                    return activateBowl(context, bowl);
                }
                if (BOWL_START.equals(controlId)) {
                    return startBowl(context, bowl);
                }
                if (BOWL_STOP.equals(controlId)) {
                    return stopBowl(bowl);
                }
            } else if (blockEntity instanceof StorageControllerBlockEntity controller) {
                if (STORAGE_SORT_TYPE.equals(controlId)) {
                    return setSortType(controller, arguments);
                }
                if (STORAGE_SORT_DIRECTION.equals(controlId)) {
                    return setSortDirection(controller, arguments);
                }
            }

            if (CROP_HARVEST.equals(controlId)) {
                return harvestCrop(context);
            }

            if (controlId.startsWith(PREFIX)) {
                return ControlResult.fail("GUI_UNSUPPORTED",
                        "Control '" + controlId + "' has no public server-side API in Occultism"
                                + " 1.197.x; use the in-game GUI");
            }
            return ControlResult.fail(ControlCodes.CONTROL_NOT_FOUND,
                    "Unknown Occultism control '" + controlId + "'");
        });
    }

    private void describeBowl(List<ControlDescriptor> controls, SacrificialBowlBlockEntity bowl) {
        ItemStack stack = bowl.itemStackHandler.getStackInSlot(0);
        controls.add(indicator(BOWL_ITEM, "Sacrificial bowl item", itemMeta(stack)));
        controls.add(indicator(PREFIX + "bowl.status", "Sacrificial bowl", meta(
                "machine", "sacrificial_bowl",
                "golden", false,
                "item", itemId(stack))));
    }

    private void describeGoldenBowl(List<ControlDescriptor> controls, MachineContext context,
                                    GoldenSacrificialBowlBlockEntity bowl) {
        ItemStack stack = bowl.itemStackHandler.getStackInSlot(0);
        RecipeHolder<RitualRecipe> recipe = bowl.getCurrentRitualRecipe();
        int duration = recipe == null ? 0 : recipe.value().getDuration();
        int progress = duration <= 0 ? 0 : Math.min(100, bowl.currentTime * 100 / duration);
        ServerPlayer player = player(context);
        ItemStack held = player == null ? ItemStack.EMPTY : player.getMainHandItem();
        controls.add(indicator(BOWL_ITEM, "Sacrificial bowl item", itemMeta(stack)));
        controls.add(indicator(BOWL_STATUS, "Sacrificial ritual", meta(
                "machine", "golden_sacrificial_bowl",
                "golden", true,
                "active", bowl.ritualActive,
                "recipe", recipe == null ? "none" : recipe.id().toString(),
                "tier", bowl.tier,
                "current_time", bowl.currentTime,
                "duration", duration,
                "progress_percent", progress,
                "remaining_ingredients", bowl.remainingAdditionalIngredients == null ? 0
                        : bowl.remainingAdditionalIngredients.size(),
                "consumed_ingredients", bowl.consumedIngredients == null ? 0
                        : bowl.consumedIngredients.size(),
                "sacrifice_provided", bowl.sacrificeProvided,
                "item_use_provided", bowl.itemUseProvided,
                "casting_player", bowl.castingPlayerId == null ? "none"
                        : bowl.castingPlayerId.toString(),
                "held_item", itemId(held))));
        controls.add(new ControlDescriptor(BOWL_ACTIVATE, "Activate ritual",
                ControlKind.BUTTON, Set.of(ControlAction.CLICK),
                !bowl.ritualActive && !held.isEmpty(), true,
                meta("value", false,
                        "enabled", !bowl.ritualActive && !held.isEmpty(),
                        "held_item", itemId(held),
                        "tooltip", "Calls the public activate() with the held item")));
        controls.add(new ControlDescriptor(BOWL_START, "Restart current ritual",
                ControlKind.BUTTON, Set.of(ControlAction.CLICK),
                !bowl.ritualActive && recipe != null, true,
                meta("value", false,
                        "enabled", !bowl.ritualActive && recipe != null,
                        "recipe", recipe == null ? "none" : recipe.id().toString(),
                        "tooltip", "Calls startRitual() with the stored ritual recipe")));
        controls.add(new ControlDescriptor(BOWL_STOP, "Stop ritual",
                ControlKind.BUTTON, Set.of(ControlAction.CLICK), bowl.ritualActive, true,
                meta("value", false,
                        "enabled", bowl.ritualActive,
                        "tooltip", "Calls stopRitual(false); unfinished ingredients are lost")));
    }

    private void describeStorage(List<ControlDescriptor> controls,
                                 StorageControllerBlockEntity controller) {
        List<ItemStack> stacks = controller.getStacks();
        Map<GlobalBlockPos, MachineReference> linked = controller.getLinkedMachines();
        SortType sortType = controller.getSortType();
        SortDirection sortDirection = controller.getSortDirection();
        String sortTypeName = sortType == null ? "name" : sortType.getSerializedName();
        String sortDirectionName = sortDirection == null ? "down"
                : sortDirection.getSerializedName();
        List<String> machineNames = new ArrayList<>();
        if (linked != null) {
            for (MachineReference reference : linked.values()) {
                if (reference != null && reference.customName != null
                        && !reference.customName.isBlank()) {
                    machineNames.add(reference.customName);
                } else if (reference != null && reference.insertGlobalPos != null) {
                    machineNames.add(reference.insertGlobalPos.toString());
                }
            }
        }
        controls.add(indicator(STORAGE_STATUS, "Storage controller", meta(
                "machine", "storage_controller",
                "item_types", controller.getUsedItemTypes(),
                "max_item_types", controller.getMaxItemTypes(),
                "stacks", stacks == null ? 0 : stacks.size(),
                "linked_machines", linked == null ? 0 : linked.size(),
                "linked_names", String.join(",", machineNames),
                "sort_type", sortTypeName,
                "sort_direction", sortDirectionName,
                "order_stack", itemId(controller.getOrderStack()))));
        controls.add(new ControlDescriptor(STORAGE_SORT_TYPE, "Storage sort type",
                ControlKind.DROPDOWN, SELECT_ACTIONS, true, false,
                meta("value", sortTypeName,
                        "options", String.join(",", sortTypeNames()))));
        controls.add(new ControlDescriptor(STORAGE_SORT_DIRECTION, "Storage sort direction",
                ControlKind.DROPDOWN, SELECT_ACTIONS, true, false,
                meta("value", sortDirectionName,
                        "options", String.join(",", sortDirectionNames()))));
    }

    private void describeMineshaft(List<ControlDescriptor> controls,
                                   DimensionalMineshaftBlockEntity mineshaft) {
        controls.add(indicator(MINESHAFT_STATUS, "Dimensional mineshaft", meta(
                "machine", "dimensional_mineshaft",
                "mining_time", mineshaft.miningTime,
                "max_mining_time", mineshaft.maxMiningTime,
                "rolls_per_operation", mineshaft.rollsPerOperation,
                "redstone_signal", mineshaft.getRedstoneSignal(),
                "input", itemId(mineshaft.inputHandler.getStackInSlot(0)),
                "output", itemId(mineshaft.outputHandler.getStackInSlot(0)))));
        controls.add(indicator(MINESHAFT_INPUT, "Mineshaft input",
                slotMeta(0, "input", mineshaft.inputHandler.getStackInSlot(0))));
        controls.add(indicator(MINESHAFT_OUTPUT, "Mineshaft output",
                slotMeta(0, "output", mineshaft.outputHandler.getStackInSlot(0))));
    }

    private void describeCrop(List<ControlDescriptor> controls, MachineContext context,
                              BlockState state) {
        ServerLevel level = context.level(ServerLevel.class);
        if (level == null) {
            return;
        }
        BlockPos pos = new BlockPos(context.x(), context.y(), context.z());
        if (!(state.getBlock() instanceof CropBlock crop)) {
            return;
        }
        int age = crop.getAge(state);
        int maxAge = crop.getMaxAge();
        BlockState soil = level.getBlockState(pos.below());
        IReplantableCrops replantable = (IReplantableCrops) state.getBlock();
        controls.add(indicator(CROP_STATUS, "Occultism crop", meta(
                "crop", blockId(state.getBlock()),
                "age", age,
                "max_age", maxAge,
                "mature", age >= maxAge,
                "soil", blockId(soil.getBlock()),
                "seed", itemId(new ItemStack(replantable.getSeedsItem())),
                "produce", itemId(new ItemStack(replantable.getCropsItem())))));
        controls.add(new ControlDescriptor(CROP_HARVEST, "Harvest Occultism crop",
                ControlKind.BUTTON, Set.of(ControlAction.CLICK), age >= maxAge, true,
                meta("value", false,
                        "enabled", age >= maxAge,
                        "mature", age >= maxAge,
                        "tooltip", "Uses IReplantableCrops.onHarvest(); the crop is replanted")));
    }

    private ControlResult activateBowl(MachineContext context, GoldenSacrificialBowlBlockEntity bowl) {
        if (bowl.ritualActive) {
            return ControlResult.fail("ALREADY_ACTIVE", "The ritual is already active");
        }
        ServerPlayer player = player(context);
        if (player == null) {
            return ControlResult.fail("NO_ACTOR", "AI player is not online");
        }
        if (player.getMainHandItem().isEmpty()) {
            return ControlResult.fail("NO_HELD_ITEM",
                    "The activation item must be held in the main hand");
        }
        ServerLevel level = context.level(ServerLevel.class);
        BlockPos pos = new BlockPos(context.x(), context.y(), context.z());
        boolean activated = bowl.activate(level, pos, player, InteractionHand.MAIN_HAND, Direction.UP);
        bowl.setChanged();
        if (!activated || !bowl.ritualActive) {
            return ControlResult.fail("ACTIVATION_FAILED",
                    "The bowl rejected activation; check pentacle, ingredients and held item");
        }
        return ControlResult.ok("ritual activated", data(
                "recipe", bowl.getCurrentRitualRecipe() == null ? "none"
                        : bowl.getCurrentRitualRecipe().id().toString()));
    }

    private ControlResult startBowl(MachineContext context, GoldenSacrificialBowlBlockEntity bowl) {
        if (bowl.ritualActive) {
            return ControlResult.fail("ALREADY_ACTIVE", "The ritual is already active");
        }
        RecipeHolder<RitualRecipe> recipe = bowl.getCurrentRitualRecipe();
        if (recipe == null) {
            return ControlResult.fail("NO_RECIPE",
                    "No stored ritual recipe; use ritual.activate with the activation item");
        }
        ServerPlayer player = player(context);
        if (player == null) {
            return ControlResult.fail("NO_ACTOR", "AI player is not online");
        }
        bowl.startRitual(player, ItemStack.EMPTY, recipe);
        bowl.setChanged();
        if (!bowl.ritualActive) {
            return ControlResult.fail("START_FAILED", "The ritual did not enter the active state");
        }
        return ControlResult.ok("ritual restarted", data("recipe", recipe.id().toString()));
    }

    private ControlResult stopBowl(GoldenSacrificialBowlBlockEntity bowl) {
        if (!bowl.ritualActive) {
            return ControlResult.fail("NOT_ACTIVE", "The ritual is not active");
        }
        bowl.stopRitual(false);
        bowl.setChanged();
        return ControlResult.ok("ritual stopped", data("active", bowl.ritualActive));
    }

    private ControlResult setSortType(StorageControllerBlockEntity controller,
                                      Map<String, Object> arguments) {
        String text = firstString(arguments, "value", "text", "sort_type", "mode");
        if (text == null || text.isBlank()) {
            return ControlResult.fail(ControlCodes.INVALID_ARGS, "A sort type is required");
        }
        for (SortType type : SortType.values()) {
            if (type.getSerializedName().equalsIgnoreCase(text)
                    || type.name().equalsIgnoreCase(text)) {
                controller.setSortType(type);
                controller.onContentsChanged();
                controller.setChanged();
                return ControlResult.ok("storage sort type -> " + type.getSerializedName(),
                        data("value", type.getSerializedName()));
            }
        }
        return ControlResult.fail(ControlCodes.INVALID_ARGS,
                "Unknown sort type '" + text + "'; options=" + String.join(",", sortTypeNames()));
    }

    private ControlResult setSortDirection(StorageControllerBlockEntity controller,
                                           Map<String, Object> arguments) {
        String text = firstString(arguments, "value", "text", "sort_direction", "mode");
        if (text == null || text.isBlank()) {
            return ControlResult.fail(ControlCodes.INVALID_ARGS, "A sort direction is required");
        }
        for (SortDirection direction : SortDirection.values()) {
            if (direction.getSerializedName().equalsIgnoreCase(text)
                    || direction.name().equalsIgnoreCase(text)) {
                controller.setSortDirection(direction);
                controller.onContentsChanged();
                controller.setChanged();
                return ControlResult.ok("storage sort direction -> "
                                + direction.getSerializedName(),
                        data("value", direction.getSerializedName()));
            }
        }
        return ControlResult.fail(ControlCodes.INVALID_ARGS,
                "Unknown sort direction '" + text + "'; options="
                        + String.join(",", sortDirectionNames()));
    }

    private ControlResult harvestCrop(MachineContext context) {
        ServerLevel level = context.level(ServerLevel.class);
        if (level == null) {
            return ControlResult.fail("NO_LEVEL", "No server level in context");
        }
        BlockPos pos = new BlockPos(context.x(), context.y(), context.z());
        BlockState state = level.getBlockState(pos);
        if (!(state.getBlock() instanceof IReplantableCrops crops)) {
            return ControlResult.fail("NOT_A_CROP", "Target block is not a replantable crop");
        }
        if (!(state.getBlock() instanceof CropBlock crop)) {
            return ControlResult.fail("NOT_A_CROP", "Target block is not a CropBlock");
        }
        int age = crop.getAge(state);
        int maxAge = crop.getMaxAge();
        if (age < maxAge) {
            return ControlResult.fail("CROP_NOT_MATURE",
                    "Crop is not mature (" + age + "/" + maxAge + ")");
        }
        ServerPlayer player = player(context);
        if (player == null) {
            return ControlResult.fail("NO_ACTOR", "AI player is not online");
        }
        ItemInteractionResult result = crops.onHarvest(state, level, pos, player,
                InteractionHand.MAIN_HAND);
        if (result == ItemInteractionResult.SUCCESS || result == ItemInteractionResult.CONSUME) {
            return ControlResult.ok("harvested Occultism crop", data(
                    "crop", blockId(state.getBlock()),
                    "age", age,
                    "replanted", true));
        }
        return ControlResult.fail("HARVEST_FAILED",
                "The crop did not accept the harvest interaction");
    }

    private ServerPlayer player(MachineContext context) {
        ServerLevel level = context == null ? null : context.level(ServerLevel.class);
        return level == null ? null : ServerGuard.actor(context, level);
    }

    private BlockState state(MachineContext context) {
        ServerLevel level = context.level(ServerLevel.class);
        if (level == null) {
            return null;
        }
        BlockPos pos = new BlockPos(context.x(), context.y(), context.z());
        return level.isLoaded(pos) ? level.getBlockState(pos) : null;
    }

    private static boolean isIndicator(String controlId) {
        return BOWL_STATUS.equals(controlId) || BOWL_ITEM.equals(controlId)
                || STORAGE_STATUS.equals(controlId) || MINESHAFT_STATUS.equals(controlId)
                || MINESHAFT_INPUT.equals(controlId) || MINESHAFT_OUTPUT.equals(controlId)
                || CROP_STATUS.equals(controlId) || controlId.endsWith(".status")
                || controlId.endsWith(".input") || controlId.endsWith(".output");
    }

    private static List<String> sortTypeNames() {
        List<String> names = new ArrayList<>();
        for (SortType type : SortType.values()) {
            names.add(type.getSerializedName());
        }
        return names;
    }

    private static List<String> sortDirectionNames() {
        List<String> names = new ArrayList<>();
        for (SortDirection direction : SortDirection.values()) {
            names.add(direction.getSerializedName());
        }
        return names;
    }

    private static String firstString(Map<String, Object> arguments, String... keys) {
        if (arguments == null) {
            return null;
        }
        for (String key : keys) {
            Object value = arguments.get(key);
            if (value != null) {
                return String.valueOf(value);
            }
        }
        return null;
    }

    private static ControlDescriptor indicator(String id, String label,
                                               Map<String, String> metadata) {
        return new ControlDescriptor(id, label, ControlKind.INDICATOR, Set.of(),
                true, false, metadata);
    }

    private static Map<String, String> itemMeta(ItemStack stack) {
        Map<String, String> metadata = meta(
                "item", itemId(stack),
                "count", stack == null ? 0 : stack.getCount(),
                "empty", stack == null || stack.isEmpty());
        return metadata;
    }

    private static Map<String, String> slotMeta(int slot, String role, ItemStack stack) {
        Map<String, String> metadata = meta(
                "slot", slot,
                "role", role,
                "item", itemId(stack),
                "count", stack == null ? 0 : stack.getCount(),
                "empty", stack == null || stack.isEmpty());
        return metadata;
    }

    private static Map<String, String> meta(Object... values) {
        Map<String, String> metadata = new LinkedHashMap<>();
        for (int i = 0; i + 1 < values.length; i += 2) {
            metadata.put(String.valueOf(values[i]), String.valueOf(values[i + 1]));
        }
        return metadata;
    }

    private static Map<String, Object> data(Object... values) {
        Map<String, Object> metadata = new LinkedHashMap<>();
        for (int i = 0; i + 1 < values.length; i += 2) {
            metadata.put(String.valueOf(values[i]), values[i + 1]);
        }
        return metadata;
    }

    private static String itemId(ItemStack stack) {
        return stack == null || stack.isEmpty() ? "empty"
                : BuiltInRegistries.ITEM.getKey(stack.getItem()).toString();
    }

    private static String blockId(Block block) {
        return block == null ? "unknown" : BuiltInRegistries.BLOCK.getKey(block).toString();
    }
}
