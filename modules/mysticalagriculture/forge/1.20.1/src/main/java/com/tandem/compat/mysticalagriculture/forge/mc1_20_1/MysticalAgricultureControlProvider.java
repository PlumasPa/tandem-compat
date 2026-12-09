package com.tandem.compat.mysticalagriculture.forge.mc1_20_1;

import com.blakebr0.cucumber.energy.DynamicEnergyStorage;
import com.blakebr0.cucumber.inventory.BaseItemStackHandler;
import com.blakebr0.mysticalagriculture.api.crop.Crop;
import com.blakebr0.mysticalagriculture.api.crop.CropTier;
import com.blakebr0.mysticalagriculture.block.MysticalCropBlock;
import com.blakebr0.mysticalagriculture.tileentity.EssenceFurnaceTileEntity;
import com.blakebr0.mysticalagriculture.tileentity.EssenceVesselTileEntity;
import com.blakebr0.mysticalagriculture.tileentity.InfusionAltarTileEntity;
import com.blakebr0.mysticalagriculture.tileentity.InfusionPedestalTileEntity;
import com.blakebr0.mysticalagriculture.tileentity.ReprocessorTileEntity;
import com.blakebr0.mysticalagriculture.tileentity.SoulExtractorTileEntity;
import com.blakebr0.mysticalagriculture.tileentity.SouliumSpawnerTileEntity;
import com.tandem.api.ControlAction;
import com.tandem.api.ControlCodes;
import com.tandem.api.ControlDescriptor;
import com.tandem.api.ControlKind;
import com.tandem.api.ControlResult;
import com.tandem.api.MachineContext;
import com.tandem.api.MachineControlProvider;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.CropBlock;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.IntegerProperty;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;

/**
 * Tandem controls for Mystical Agriculture 8.x (Forge 1.20.1).
 *
 * <p>The adapter uses the public server-side API only: machine inventory/energy/progress getters,
 * the public infusion altar activation method and the public crop registry. It never clicks a GUI
 * and never writes NBT.</p>
 *
 * <p>Covered blocks:</p>
 * <ul>
 *   <li>Essence Furnace, Reprocessor, Soul Extractor and Soulium Spawner &mdash; progress, fuel,
 *       FE and read-only slot snapshots;</li>
 *   <li>Infusion Altar &mdash; status, pedestal snapshot and the public {@code activate()} call;</li>
 *   <li>Infusion Pedestal and Essence Vessel &mdash; read-only slot snapshots;</li>
 *   <li>Mystical Agriculture crop blocks &mdash; crop/tier/soil status and a destructive harvest
 *       action.</li>
 * </ul>
 *
 * <p>Mystical Agriculture has no public per-side item/energy configuration API in 8.0.x. The
 * adapter therefore reports the machine inventory rather than inventing side modes. Requests for
 * GUI-only actions return {@code GUI_UNSUPPORTED}.</p>
 */
final class MysticalAgricultureControlProvider implements MachineControlProvider {
    private static final Logger LOG = LoggerFactory.getLogger("tandem-compat/mysticalagriculture");
    private static final String MOD_ID = "mysticalagriculture";
    private static final String PREFIX = MOD_ID + ".";
    private static final String STATUS = PREFIX + "machine.status";
    private static final String PROGRESS = PREFIX + "machine.progress";
    private static final String FUEL = PREFIX + "machine.fuel";
    private static final String ENERGY = PREFIX + "machine.energy";
    private static final String SLOT_PREFIX = PREFIX + "machine.slot.";
    private static final String ALTAR_STATUS = PREFIX + "altar.status";
    private static final String ALTAR_PEDESTALS = PREFIX + "altar.pedestals";
    private static final String ALTAR_ACTIVATE = PREFIX + "altar.activate";
    private static final String ALTAR_SLOT_PREFIX = PREFIX + "altar.slot.";
    private static final String CROP_STATUS = PREFIX + "crop.status";
    private static final String CROP_HARVEST = PREFIX + "crop.harvest";

    private static final Set<ControlAction> TOGGLE_ACTIONS =
            Set.of(ControlAction.CLICK, ControlAction.SET_VALUE, ControlAction.SELECT);
    private static final int MAX_SLOTS = 24;

    private final String providerId;
    private final String targetModId;
    private final String adapterVersion;
    private final String compiledApiVersion;

    MysticalAgricultureControlProvider(String providerId, String targetModId,
                                       String adapterVersion, String compiledApiVersion) {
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
            if (blockEntity instanceof EssenceFurnaceTileEntity
                    || blockEntity instanceof ReprocessorTileEntity
                    || blockEntity instanceof SoulExtractorTileEntity
                    || blockEntity instanceof SouliumSpawnerTileEntity
                    || blockEntity instanceof InfusionAltarTileEntity
                    || blockEntity instanceof InfusionPedestalTileEntity
                    || blockEntity instanceof EssenceVesselTileEntity) {
                return true;
            }
            return ownedCrop(context) != null;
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
            if (blockEntity instanceof EssenceFurnaceTileEntity furnace) {
                describeFurnace(controls, furnace);
            } else if (blockEntity instanceof ReprocessorTileEntity reprocessor) {
                describeMachine(controls, "reprocessor", reprocessor.getInventory(),
                        reprocessor.getProgress(), reprocessor.getOperationTime(),
                        reprocessor.getFuelLeft(), reprocessor.getFuelItemValue(),
                        reprocessor.getFuelUsage(), reprocessor.getEnergy(),
                        reprocessor.getActiveRecipe() != null);
            } else if (blockEntity instanceof SoulExtractorTileEntity extractor) {
                describeMachine(controls, "soul_extractor", extractor.getInventory(),
                        extractor.getProgress(), extractor.getOperationTime(),
                        extractor.getFuelLeft(), extractor.getFuelItemValue(),
                        extractor.getFuelUsage(), extractor.getEnergy(),
                        extractor.getActiveRecipe() != null);
            } else if (blockEntity instanceof SouliumSpawnerTileEntity spawner) {
                describeMachine(controls, "soulium_spawner", spawner.getInventory(),
                        spawner.getProgress(), spawner.getOperationTime(), spawner.getFuelLeft(),
                        spawner.getFuelItemValue(), spawner.getFuelUsage(), spawner.getEnergy(),
                        spawner.getActiveRecipe() != null);
            } else if (blockEntity instanceof InfusionAltarTileEntity altar) {
                describeAltar(controls, context, altar);
            } else if (blockEntity instanceof InfusionPedestalTileEntity pedestal) {
                describeInventory(controls, PREFIX + "pedestal.slot.", "pedestal",
                        pedestal.getInventory(), Set.of());
                controls.add(indicator(PREFIX + "pedestal.status", "Infusion pedestal",
                        meta("machine", "infusion_pedestal",
                                "slots", pedestal.getInventory().getSlots())));
            } else if (blockEntity instanceof EssenceVesselTileEntity vessel) {
                describeInventory(controls, PREFIX + "vessel.slot.", "vessel",
                        vessel.getInventory(), Set.of());
                controls.add(indicator(PREFIX + "vessel.status", "Essence vessel",
                        meta("machine", "essence_vessel",
                                "slots", vessel.getInventory().getSlots())));
            } else {
                MysticalCropBlock cropBlock = ownedCrop(context);
                if (cropBlock != null) {
                    describeCrop(controls, context, cropBlock);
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
            if (blockEntity instanceof InfusionAltarTileEntity altar) {
                if (ALTAR_ACTIVATE.equals(controlId)) {
                    return activateAltar(context, altar);
                }
            } else if (blockEntity instanceof EssenceFurnaceTileEntity
                    || blockEntity instanceof ReprocessorTileEntity
                    || blockEntity instanceof SoulExtractorTileEntity
                    || blockEntity instanceof SouliumSpawnerTileEntity
                    || blockEntity instanceof InfusionPedestalTileEntity
                    || blockEntity instanceof EssenceVesselTileEntity) {
                if (controlId.startsWith(SLOT_PREFIX)) {
                    return ControlResult.fail(ControlCodes.READ_ONLY,
                            "Machine slots are exposed as read-only snapshots");
                }
            }

            if (CROP_HARVEST.equals(controlId)) {
                return harvestCrop(context);
            }

            if (controlId.startsWith(PREFIX)) {
                return ControlResult.fail("GUI_UNSUPPORTED",
                        "Control '" + controlId + "' has no public server-side API in Mystical"
                                + " Agriculture 8.0.x; use the in-game GUI");
            }
            return ControlResult.fail(ControlCodes.CONTROL_NOT_FOUND,
                    "Unknown Mystical Agriculture control '" + controlId + "'");
        });
    }

    /**
     * Essence furnaces extend vanilla {@code AbstractFurnaceBlockEntity}. 7.0.x exposes items and
     * the used recipe but not cooking progress or burn ticks through a public API, so only the
     * item slots and the active-recipe flag are reported.
     */
    private void describeFurnace(List<ControlDescriptor> controls,
                                 EssenceFurnaceTileEntity furnace) {
        int slots = Math.min(furnace.getContainerSize(), MAX_SLOTS);
        Map<String, String> status = meta(
                "machine", "essence_furnace",
                "recipe_present", furnace.getRecipeUsed() != null,
                "slots", slots,
                "gui_unsupported", "cooking_progress,fuel");
        controls.add(indicator(STATUS, "Essence Furnace status", status));
        for (int slot = 0; slot < slots; slot++) {
            controls.add(indicator(SLOT_PREFIX + slot, "Essence Furnace slot " + slot,
                    slotMeta(slot, slot == 2 ? "output" : "input", furnace.getItem(slot))));
        }
    }

    private void describeMachine(List<ControlDescriptor> controls, String machine,
                                 BaseItemStackHandler inventory, int progress, int operationTime,
                                 int fuelLeft, int fuelValue, int fuelUsage,
                                 DynamicEnergyStorage energy, boolean recipePresent) {
        int fuelCapacity = ReprocessorTileEntity.FUEL_CAPACITY;
        int percent = operationTime <= 0 ? 0 : Math.min(100, progress * 100 / operationTime);
        Map<String, String> status = meta(
                "machine", machine,
                "progress", progress,
                "operation_time", operationTime,
                "progress_percent", percent,
                "fuel_left", fuelLeft,
                "fuel_capacity", fuelCapacity,
                "fuel_usage", fuelUsage,
                "fuel_item_value", fuelValue,
                "recipe_present", recipePresent);
        if (energy != null) {
            status.put("energy", String.valueOf(energy.getEnergyStored()));
            status.put("energy_capacity", String.valueOf(energy.getMaxEnergyStored()));
        }
        controls.add(indicator(STATUS, title(machine) + " status", status));
        controls.add(indicator(PROGRESS, title(machine) + " progress", meta(
                "machine", machine,
                "value", progress,
                "max", operationTime,
                "percent", percent,
                "unit", "ticks")));
        controls.add(indicator(FUEL, title(machine) + " fuel", meta(
                "machine", machine,
                "value", fuelLeft,
                "max", fuelCapacity,
                "usage", fuelUsage,
                "item_value", fuelValue,
                "unit", "burn_ticks")));
        if (energy != null) {
            controls.add(indicator(ENERGY, title(machine) + " energy", meta(
                    "machine", machine,
                    "value", energy.getEnergyStored(),
                    "max", energy.getMaxEnergyStored(),
                    "unit", "FE")));
        }
        describeInventory(controls, SLOT_PREFIX, machine, inventory, outputSlots(inventory));
    }

    private void describeAltar(List<ControlDescriptor> controls, MachineContext context,
                               InfusionAltarTileEntity altar) {
        ServerLevel level = context.level(ServerLevel.class);
        List<BlockPos> pedestalPositions = altar.getPedestalPositions();
        int total = 0;
        int filled = 0;
        StringBuilder positions = new StringBuilder();
        if (level != null && pedestalPositions != null) {
            for (BlockPos pos : pedestalPositions) {
                total++;
                if (!positions.isEmpty()) {
                    positions.append(',');
                }
                positions.append(pos.toShortString());
                BlockEntity blockEntity = level.getBlockEntity(pos);
                if (blockEntity instanceof InfusionPedestalTileEntity pedestal
                        && !pedestal.getInventory().getStackInSlot(0).isEmpty()) {
                    filled++;
                }
            }
        }
        controls.add(indicator(ALTAR_STATUS, "Infusion altar", meta(
                "machine", "infusion_altar",
                "active", altar.isActive(),
                "recipe_present", altar.getActiveRecipe() != null,
                "pedestals", total,
                "pedestals_filled", filled,
                "pedestal_positions", positions.toString(),
                "slots", altar.getInventory().getSlots())));
        controls.add(indicator(ALTAR_PEDESTALS, "Infusion pedestals", meta(
                "count", total,
                "filled", filled,
                "positions", positions.toString())));
        Map<String, String> activateMeta = meta(
                "value", false,
                "enabled", !altar.isActive() && altar.getActiveRecipe() != null,
                "unit", "activation",
                "tooltip", "Calls the public InfusionAltarTileEntity.activate() server method");
        controls.add(new ControlDescriptor(ALTAR_ACTIVATE, "Activate infusion altar",
                ControlKind.BUTTON, TOGGLE_ACTIONS,
                !altar.isActive() && altar.getActiveRecipe() != null, true, activateMeta));
        describeInventory(controls, ALTAR_SLOT_PREFIX, "infusion_altar", altar.getInventory(),
                Set.of());
    }

    private void describeCrop(List<ControlDescriptor> controls, MachineContext context,
                              MysticalCropBlock cropBlock) {
        ServerLevel level = context.level(ServerLevel.class);
        if (level == null) {
            return;
        }
        BlockPos pos = new BlockPos(context.x(), context.y(), context.z());
        BlockState state = level.getBlockState(pos);
        if (!(state.getBlock() instanceof CropBlock crop)) {
            return;
        }
        Crop definition = cropBlock.getCrop();
        int age = crop.getAge(state);
        int maxAge = crop.getMaxAge();
        BlockState soil = level.getBlockState(pos.below());
        CropTier tier = definition == null ? null : definition.getTier();
        boolean effectiveSoil = tier != null && tier.isEffectiveFarmland(soil.getBlock());
        Map<String, String> status = meta(
                "crop", definition == null ? context.blockId() : definition.getId().toString(),
                "name", definition == null ? "unknown" : definition.getName(),
                "tier", tier == null ? "unknown" : tier.getName(),
                "tier_value", tier == null ? 0 : tier.getValue(),
                "age", age,
                "max_age", maxAge,
                "mature", age >= maxAge,
                "soil", blockId(soil.getBlock()),
                "soil_effective", effectiveSoil,
                "seed", definition == null || definition.getSeedsItem() == null
                        ? "none" : itemId(new ItemStack(definition.getSeedsItem())),
                "essence", definition == null || definition.getEssenceItem() == null
                        ? "none" : itemId(new ItemStack(definition.getEssenceItem())),
                "crux", definition == null || definition.getCruxBlock() == null
                        ? "none" : blockId(definition.getCruxBlock()),
                "secondary_chance", definition == null ? 0.0D
                        : definition.getBaseSecondaryChance(),
                "respects_farmland", definition != null && definition.respectsEffectiveFarmland());
        controls.add(indicator(CROP_STATUS, "Mystical crop", status));
        Map<String, String> harvest = meta(
                "value", false,
                "enabled", age >= maxAge,
                "mature", age >= maxAge,
                "crop", status.get("crop"),
                "tooltip", "Breaks the mature crop with normal loot drops; it does not replant");
        controls.add(new ControlDescriptor(CROP_HARVEST, "Harvest mystical crop",
                ControlKind.BUTTON, Set.of(ControlAction.CLICK), age >= maxAge, true, harvest));
    }

    private void describeInventory(List<ControlDescriptor> controls, String slotPrefix,
                                   String machine, BaseItemStackHandler inventory,
                                   Set<Integer> outputSlots) {
        if (inventory == null) {
            return;
        }
        int slots = Math.min(inventory.getSlots(), MAX_SLOTS);
        for (int slot = 0; slot < slots; slot++) {
            ItemStack stack = inventory.getStackInSlot(slot);
            String role = outputSlots.contains(slot) ? "output" : "input";
            controls.add(indicator(slotPrefix + slot, title(machine) + " slot " + slot,
                    slotMeta(slot, role, stack)));
        }
    }

    private ControlResult activateAltar(MachineContext context, InfusionAltarTileEntity altar) {
        if (altar.isActive()) {
            return ControlResult.fail("ALREADY_ACTIVE", "The infusion altar is already active");
        }
        if (altar.getActiveRecipe() == null) {
            return ControlResult.fail("NO_RECIPE",
                    "The altar has no matching infusion recipe with its current inputs");
        }
        altar.activate();
        altar.setChanged();
        if (!altar.isActive()) {
            return ControlResult.fail("ACTIVATION_FAILED",
                    "The altar did not start; check its pedestals and input items");
        }
        return ControlResult.ok("infusion altar activated",
                data("machine", "infusion_altar", "active", true));
    }

    private ControlResult harvestCrop(MachineContext context) {
        ServerLevel level = context.level(ServerLevel.class);
        if (level == null) {
            return ControlResult.fail("NO_LEVEL", "No server level in context");
        }
        BlockPos pos = new BlockPos(context.x(), context.y(), context.z());
        BlockState state = level.getBlockState(pos);
        if (!(state.getBlock() instanceof MysticalCropBlock cropBlock)) {
            return ControlResult.fail("NOT_A_CROP", "Target block is not a Mystical Agriculture crop");
        }
        if (cropBlock.getCrop() == null || !MOD_ID.equals(cropBlock.getCrop().getModId())) {
            return ControlResult.fail("NOT_OWNED_CROP",
                    "Crop belongs to another mod's Mystical Agriculture add-on");
        }
        CropBlock crop = cropBlock;
        int age = crop.getAge(state);
        int maxAge = crop.getMaxAge();
        if (age < maxAge) {
            return ControlResult.fail("CROP_NOT_MATURE",
                    "Crop is not mature (" + age + "/" + maxAge + ")");
        }
        ServerPlayer player = ServerGuard.actor(context, level);
        List<ItemStack> drops = Block.getDrops(state, level, pos, null, player,
                player == null ? ItemStack.EMPTY : player.getMainHandItem());
        boolean removed = level.destroyBlock(pos, true, player);
        if (!removed) {
            return ControlResult.fail("HARVEST_FAILED", "The crop block could not be removed");
        }
        return ControlResult.ok("harvested mystical crop", data(
                "crop", cropBlock.getCrop() == null ? context.blockId()
                        : cropBlock.getCrop().getId().toString(),
                "age", age,
                "drops", describeDrops(drops)));
    }

    private MysticalCropBlock ownedCrop(MachineContext context) {
        ServerLevel level = context.level(ServerLevel.class);
        if (level == null) {
            return null;
        }
        BlockPos pos = new BlockPos(context.x(), context.y(), context.z());
        if (!level.isLoaded(pos)) {
            return null;
        }
        BlockState state = level.getBlockState(pos);
        if (!(state.getBlock() instanceof MysticalCropBlock cropBlock)) {
            return null;
        }
        Crop crop = cropBlock.getCrop();
        return crop != null && MOD_ID.equals(crop.getModId()) ? cropBlock : null;
    }

    private static boolean isIndicator(String controlId) {
        return STATUS.equals(controlId) || PROGRESS.equals(controlId) || FUEL.equals(controlId)
                || ENERGY.equals(controlId) || ALTAR_STATUS.equals(controlId)
                || ALTAR_PEDESTALS.equals(controlId) || CROP_STATUS.equals(controlId)
                || controlId.endsWith(".status") || controlId.startsWith(SLOT_PREFIX)
                || controlId.startsWith(ALTAR_SLOT_PREFIX);
    }

    private static ControlDescriptor indicator(String id, String label,
                                               Map<String, String> metadata) {
        return new ControlDescriptor(id, label, ControlKind.INDICATOR,
                Set.of(ControlAction.CLICK, ControlAction.SET_VALUE), true, false, metadata);
    }

    private static Map<String, String> slotMeta(int slot, String role, ItemStack stack) {
        Map<String, String> metadata = meta(
                "slot", slot,
                "role", role,
                "empty", stack == null || stack.isEmpty());
        if (stack != null && !stack.isEmpty()) {
            metadata.put("item", itemId(stack));
            metadata.put("count", String.valueOf(stack.getCount()));
            metadata.put("max_count", String.valueOf(stack.getMaxStackSize()));
        } else {
            metadata.put("item", "empty");
            metadata.put("count", "0");
        }
        return metadata;
    }

    private static Set<Integer> outputSlots(BaseItemStackHandler inventory) {
        Set<Integer> slots = new LinkedHashSet<>();
        int[] outputs = inventory == null ? null : inventory.getOutputSlots();
        if (outputs != null) {
            for (int slot : outputs) {
                slots.add(slot);
            }
        }
        return slots;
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

    private static String title(String machine) {
        String[] parts = machine.split("_");
        StringBuilder title = new StringBuilder();
        for (String part : parts) {
            if (!title.isEmpty()) {
                title.append(' ');
            }
            title.append(part.substring(0, 1).toUpperCase(Locale.ROOT)).append(part.substring(1));
        }
        return title.toString();
    }

    private static String itemId(ItemStack stack) {
        return stack == null || stack.isEmpty() ? "empty"
                : BuiltInRegistries.ITEM.getKey(stack.getItem()).toString();
    }

    private static String blockId(Block block) {
        return block == null ? "unknown" : BuiltInRegistries.BLOCK.getKey(block).toString();
    }

    private static String describeDrops(List<ItemStack> drops) {
        if (drops == null || drops.isEmpty()) {
            return "none";
        }
        List<String> parts = new ArrayList<>();
        for (ItemStack stack : drops) {
            if (stack != null && !stack.isEmpty()) {
                parts.add(stack.getCount() + "x " + itemId(stack));
            }
        }
        return String.join(",", parts);
    }
}
