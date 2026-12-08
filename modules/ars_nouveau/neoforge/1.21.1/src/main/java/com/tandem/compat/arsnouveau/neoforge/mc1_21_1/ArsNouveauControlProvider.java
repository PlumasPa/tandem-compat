package com.tandem.compat.arsnouveau.neoforge.mc1_21_1;

import com.hollingsworth.arsnouveau.api.ritual.AbstractRitual;
import com.hollingsworth.arsnouveau.api.source.AbstractSourceMachine;
import com.hollingsworth.arsnouveau.common.block.MageBloomCrop;
import com.hollingsworth.arsnouveau.common.block.SourceBerryBush;
import com.hollingsworth.arsnouveau.common.block.tile.EnchantingApparatusTile;
import com.hollingsworth.arsnouveau.common.block.tile.ImbuementTile;
import com.hollingsworth.arsnouveau.common.block.tile.RitualBrazierTile;
import com.tandem.api.ControlAction;
import com.tandem.api.ControlCodes;
import com.tandem.api.ControlDescriptor;
import com.tandem.api.ControlKind;
import com.tandem.api.ControlResult;
import com.tandem.api.MachineContext;
import com.tandem.api.MachineControlProvider;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.crafting.RecipeHolder;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.CropBlock;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.IntegerProperty;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;

/**
 * Tandem controls for Ars Nouveau 5.x (NeoForge 1.21.1).
 *
 * <p>Only public API is used: {@link AbstractSourceMachine} source storage, the public
 * {@link RitualBrazierTile} ritual/off fields and start method, the public imbuement/apparatus
 * block-entity getters, and block-state crop access. No pixel clicking and no NBT writes.</p>
 *
 * <p>Covered families:</p>
 * <ul>
 *   <li>source jars and every {@link AbstractSourceMachine} &mdash; source/mana status;</li>
 *   <li>ritual brazier &mdash; ritual identity/progress/cost, pause/resume and guarded start;</li>
 *   <li>imbuement chamber &mdash; input, pedestal count, recipe and source status;</li>
 *   <li>enchanting apparatus &mdash; altar input, pedestal count, public craft attempt;</li>
 *   <li>magebloom and sourceberry bush &mdash; growth/soil status and guarded harvest.</li>
 * </ul>
 */
final class ArsNouveauControlProvider implements MachineControlProvider {
    private static final Logger LOG = LoggerFactory.getLogger("tandem-compat/ars_nouveau");
    private static final String MOD_ID = "ars_nouveau";
    private static final String PREFIX = MOD_ID + ".";
    private static final String SOURCE_STATUS = PREFIX + "source.status";
    private static final String IMBUEMENT_STATUS = PREFIX + "imbuement.status";
    private static final String IMBUEMENT_PEDESTALS = PREFIX + "imbuement.pedestals";
    private static final String APPARATUS_STATUS = PREFIX + "apparatus.status";
    private static final String APPARATUS_CRAFT = PREFIX + "apparatus.craft";
    private static final String RITUAL_STATUS = PREFIX + "ritual.status";
    private static final String RITUAL_ENABLED = PREFIX + "ritual.enabled";
    private static final String RITUAL_START = PREFIX + "ritual.start";
    private static final String CROP_STATUS = PREFIX + "crop.status";
    private static final String CROP_HARVEST = PREFIX + "crop.harvest";

    private static final Set<ControlAction> TOGGLE_ACTIONS =
            Set.of(ControlAction.CLICK, ControlAction.SET_VALUE, ControlAction.SELECT);

    private final String providerId;
    private final String targetModId;
    private final String adapterVersion;
    private final String compiledApiVersion;

    ArsNouveauControlProvider(String providerId, String targetModId, String adapterVersion,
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
            if (blockEntity instanceof AbstractSourceMachine
                    || blockEntity instanceof RitualBrazierTile
                    || blockEntity instanceof EnchantingApparatusTile) {
                return true;
            }
            BlockState state = state(context);
            return state != null && (state.getBlock() instanceof MageBloomCrop
                    || state.getBlock() instanceof SourceBerryBush);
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
            if (blockEntity instanceof AbstractSourceMachine source) {
                describeSource(controls, context, source);
                if (blockEntity instanceof ImbuementTile imbuement) {
                    describeImbuement(controls, context, imbuement);
                }
            } else if (blockEntity instanceof RitualBrazierTile brazier) {
                describeRitual(controls, context, brazier);
            } else if (blockEntity instanceof EnchantingApparatusTile apparatus) {
                describeApparatus(controls, context, apparatus);
            } else {
                BlockState state = state(context);
                if (state != null && (state.getBlock() instanceof MageBloomCrop
                        || state.getBlock() instanceof SourceBerryBush)) {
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
            if (blockEntity instanceof RitualBrazierTile brazier) {
                if (RITUAL_ENABLED.equals(controlId)) {
                    return toggleRitual(context, brazier, arguments);
                }
                if (RITUAL_START.equals(controlId)) {
                    return startRitual(context, brazier);
                }
            } else if (blockEntity instanceof EnchantingApparatusTile apparatus) {
                if (APPARATUS_CRAFT.equals(controlId)) {
                    return craftAtApparatus(context, apparatus);
                }
            }

            if (CROP_HARVEST.equals(controlId)) {
                return harvestCrop(context);
            }

            if (controlId.startsWith(PREFIX)) {
                return ControlResult.fail("GUI_UNSUPPORTED",
                        "Control '" + controlId + "' has no public server-side API in Ars"
                                + " Nouveau 5.x; use the in-game GUI");
            }
            return ControlResult.fail(ControlCodes.CONTROL_NOT_FOUND,
                    "Unknown Ars Nouveau control '" + controlId + "'");
        });
    }

    private void describeSource(List<ControlDescriptor> controls, MachineContext context,
                                AbstractSourceMachine source) {
        int current = source.getSource();
        int max = source.getMaxSource();
        int percent = max <= 0 ? 0 : Math.min(100, current * 100 / max);
        controls.add(indicator(SOURCE_STATUS, "Source storage", meta(
                "machine", blockEntityId(source),
                "source", current,
                "max_source", max,
                "percent", percent,
                "transfer_rate", source.getTransferRate(),
                "can_accept", source.canAcceptSource(),
                "can_provide", source.canProvideSource(),
                "unit", "source")));
    }

    private void describeImbuement(List<ControlDescriptor> controls, MachineContext context,
                                   ImbuementTile imbuement) {
        ItemStack stack = imbuement.getStack();
        List<ItemStack> pedestals = imbuement.getPedestalItems();
        RecipeHolder<?> recipe = imbuement.getRecipeNow();
        controls.add(indicator(IMBUEMENT_STATUS, "Imbuement chamber", meta(
                "machine", "imbuement_chamber",
                "input", itemId(stack),
                "input_count", stack == null ? 0 : stack.getCount(),
                "pedestals", pedestals == null ? 0 : pedestals.size(),
                "pedestals_filled", pedestals == null ? 0 : filled(pedestals),
                "recipe", recipe == null ? "none" : recipe.id().toString(),
                "draining", imbuement.draining,
                "source", imbuement.getSource(),
                "max_source", imbuement.getMaxSource())));
        controls.add(indicator(IMBUEMENT_PEDESTALS, "Imbuement pedestals", meta(
                "count", pedestals == null ? 0 : pedestals.size(),
                "filled", pedestals == null ? 0 : filled(pedestals))));
    }

    private void describeApparatus(List<ControlDescriptor> controls, MachineContext context,
                                   EnchantingApparatusTile apparatus) {
        ItemStack item = apparatus.getItem(0);
        List<ItemStack> pedestals = apparatus.getPedestalItems();
        ServerPlayer player = ServerGuard.actor(context, context.level(ServerLevel.class));
        boolean possible = player != null && item != null && !item.isEmpty()
                && !apparatus.isCrafting && apparatus.craftingPossible(item, player);
        controls.add(indicator(APPARATUS_STATUS, "Enchanting apparatus", meta(
                "machine", "enchanting_apparatus",
                "input", itemId(item),
                "input_count", item == null ? 0 : item.getCount(),
                "crafting", apparatus.isCrafting,
                "craftable", possible,
                "pedestals", pedestals == null ? 0 : pedestals.size(),
                "pedestals_filled", pedestals == null ? 0 : filled(pedestals))));
        controls.add(new ControlDescriptor(APPARATUS_CRAFT, "Craft at apparatus",
                ControlKind.BUTTON, Set.of(ControlAction.CLICK), possible, true,
                meta("value", false,
                        "enabled", possible,
                        "crafting", apparatus.isCrafting,
                        "tooltip", "Calls the public EnchantingApparatusTile.attemptCraft()")));
    }

    private void describeRitual(List<ControlDescriptor> controls, MachineContext context,
                                RitualBrazierTile brazier) {
        AbstractRitual ritual = brazier.ritual;
        ServerPlayer player = ServerGuard.actor(context, context.level(ServerLevel.class));
        boolean canStart = ritual != null && player != null && ritual.canStart(player);
        Map<String, String> status = meta(
                "machine", "ritual_brazier",
                "has_ritual", ritual != null,
                "ritual", ritual == null || ritual.getRegistryName() == null
                        ? "none" : ritual.getRegistryName().toString(),
                "name", ritual == null ? "none" : ritual.getName(),
                "running", ritual != null && ritual.isRunning(),
                "done", ritual != null && ritual.isDone(),
                "progress", ritual == null ? 0 : ritual.getProgress(),
                "source_cost", ritual == null ? 0 : ritual.getSourceCost(),
                "needs_source", ritual != null && ritual.needsSourceNow(),
                "off", brazier.isOff,
                "can_start", canStart,
                "can_take_another", brazier.canTakeAnotherRitual());
        controls.add(indicator(RITUAL_STATUS, "Ritual brazier", status));
        controls.add(new ControlDescriptor(RITUAL_ENABLED, "Ritual enabled",
                ControlKind.TOGGLE, TOGGLE_ACTIONS, ritual != null, false,
                meta("value", !brazier.isOff,
                        "options", "true,false",
                        "scope", "ritual",
                        "tooltip", "Pauses/resumes the brazier tick; the ritual object is kept")));
        controls.add(new ControlDescriptor(RITUAL_START, "Start ritual",
                ControlKind.BUTTON, Set.of(ControlAction.CLICK),
                ritual != null && !ritual.isRunning() && ritual.isDone() == false && canStart,
                true,
                meta("value", false,
                        "enabled", ritual != null && !ritual.isRunning() && canStart,
                        "ritual", status.get("ritual"),
                        "tooltip", "Calls RitualBrazierTile.startRitual(player)")));
    }

    private void describeCrop(List<ControlDescriptor> controls, MachineContext context,
                              BlockState state) {
        ServerLevel level = context.level(ServerLevel.class);
        if (level == null) {
            return;
        }
        BlockPos pos = new BlockPos(context.x(), context.y(), context.z());
        IntegerProperty ageProperty = ageProperty(state);
        if (ageProperty == null) {
            return;
        }
        int age = state.getValue(ageProperty);
        int maxAge = maxAge(ageProperty);
        BlockState soil = level.getBlockState(pos.below());
        controls.add(indicator(CROP_STATUS, "Ars crop", meta(
                "crop", blockId(state.getBlock()),
                "age", age,
                "max_age", maxAge,
                "mature", age >= maxAge,
                "soil", blockId(soil.getBlock()),
                "sourceberry", state.getBlock() instanceof SourceBerryBush,
                "magebloom", state.getBlock() instanceof MageBloomCrop)));
        controls.add(new ControlDescriptor(CROP_HARVEST, "Harvest Ars crop",
                ControlKind.BUTTON, Set.of(ControlAction.CLICK), age >= maxAge, true,
                meta("value", false,
                        "enabled", age >= maxAge,
                        "mature", age >= maxAge,
                        "tooltip", "Breaks the mature crop with normal loot drops")));
    }

    private ControlResult toggleRitual(MachineContext context, RitualBrazierTile brazier,
                                       Map<String, Object> arguments) {
        if (brazier.ritual == null) {
            return ControlResult.fail("NO_RITUAL", "The brazier has no ritual");
        }
        Boolean enabled = desiredBoolean(arguments == null ? Map.of() : arguments, !brazier.isOff);
        if (enabled == null) {
            return ControlResult.fail(ControlCodes.INVALID_ARGS,
                    "Expected true/false for ritual enabled");
        }
        brazier.isOff = !enabled;
        brazier.setChanged();
        brazier.updateBlock();
        return ControlResult.ok("ritual " + (enabled ? "enabled" : "paused"), data(
                "ritual", brazier.ritual.getRegistryName() == null ? "unknown"
                        : brazier.ritual.getRegistryName().toString(),
                "enabled", enabled,
                "off", brazier.isOff));
    }

    private ControlResult startRitual(MachineContext context, RitualBrazierTile brazier) {
        if (brazier.ritual == null) {
            return ControlResult.fail("NO_RITUAL", "The brazier has no ritual");
        }
        ServerPlayer player = ServerGuard.actor(context, context.level(ServerLevel.class));
        if (player == null) {
            return ControlResult.fail("NO_ACTOR", "AI player is not online");
        }
        if (brazier.ritual.isRunning()) {
            return ControlResult.fail("ALREADY_RUNNING", "The ritual is already running");
        }
        if (!brazier.ritual.canStart(player)) {
            return ControlResult.fail("CONDITIONS_UNMET",
                    "The ritual cannot start with the current brazier state");
        }
        brazier.startRitual(player);
        brazier.setChanged();
        if (!brazier.ritual.isRunning()) {
            return ControlResult.fail("START_FAILED", "The ritual did not enter the running state");
        }
        return ControlResult.ok("ritual started", data(
                "ritual", brazier.ritual.getRegistryName() == null ? "unknown"
                        : brazier.ritual.getRegistryName().toString(),
                "running", true));
    }

    private ControlResult craftAtApparatus(MachineContext context,
                                           EnchantingApparatusTile apparatus) {
        ServerPlayer player = ServerGuard.actor(context, context.level(ServerLevel.class));
        if (player == null) {
            return ControlResult.fail("NO_ACTOR", "AI player is not online");
        }
        ItemStack item = apparatus.getItem(0);
        if (item == null || item.isEmpty()) {
            return ControlResult.fail("NO_INPUT", "The apparatus has no input item");
        }
        if (apparatus.isCrafting) {
            return ControlResult.fail("ALREADY_CRAFTING", "The apparatus is already crafting");
        }
        if (!apparatus.craftingPossible(item, player)) {
            return ControlResult.fail("NO_RECIPE",
                    "No matching apparatus recipe for the current input and pedestals");
        }
        boolean started = apparatus.attemptCraft(item, player);
        apparatus.setChanged();
        if (!started) {
            return ControlResult.fail("CRAFT_FAILED", "The apparatus rejected the craft attempt");
        }
        return ControlResult.ok("apparatus craft started", data(
                "input", itemId(item),
                "crafting", apparatus.isCrafting));
    }

    private ControlResult harvestCrop(MachineContext context) {
        ServerLevel level = context.level(ServerLevel.class);
        if (level == null) {
            return ControlResult.fail("NO_LEVEL", "No server level in context");
        }
        BlockPos pos = new BlockPos(context.x(), context.y(), context.z());
        BlockState state = level.getBlockState(pos);
        if (!(state.getBlock() instanceof MageBloomCrop)
                && !(state.getBlock() instanceof SourceBerryBush)) {
            return ControlResult.fail("NOT_A_CROP", "Target block is not an Ars Nouveau crop");
        }
        IntegerProperty ageProperty = ageProperty(state);
        if (ageProperty == null) {
            return ControlResult.fail("NO_AGE", "Crop has no age property");
        }
        int age = state.getValue(ageProperty);
        int maxAge = maxAge(ageProperty);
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
        return ControlResult.ok("harvested Ars crop", data(
                "crop", blockId(state.getBlock()),
                "age", age,
                "drops", describeDrops(drops)));
    }

    private static boolean isIndicator(String controlId) {
        return SOURCE_STATUS.equals(controlId) || IMBUEMENT_STATUS.equals(controlId)
                || IMBUEMENT_PEDESTALS.equals(controlId) || APPARATUS_STATUS.equals(controlId)
                || RITUAL_STATUS.equals(controlId) || CROP_STATUS.equals(controlId)
                || controlId.endsWith(".status");
    }

    private BlockState state(MachineContext context) {
        ServerLevel level = context.level(ServerLevel.class);
        if (level == null) {
            return null;
        }
        BlockPos pos = new BlockPos(context.x(), context.y(), context.z());
        return level.isLoaded(pos) ? level.getBlockState(pos) : null;
    }

    private static IntegerProperty ageProperty(BlockState state) {
        if (state.hasProperty(CropBlock.AGE)) {
            return CropBlock.AGE;
        }
        if (state.hasProperty(MageBloomCrop.AGE_0_4)) {
            return MageBloomCrop.AGE_0_4;
        }
        if (state.hasProperty(SourceBerryBush.AGE)) {
            return SourceBerryBush.AGE;
        }
        return null;
    }

    private static int maxAge(IntegerProperty property) {
        int max = 0;
        for (int value : property.getPossibleValues()) {
            max = Math.max(max, value);
        }
        return max;
    }

    private static int filled(List<ItemStack> stacks) {
        int filled = 0;
        for (ItemStack stack : stacks) {
            if (stack != null && !stack.isEmpty()) {
                filled++;
            }
        }
        return filled;
    }

    private static Boolean desiredBoolean(Map<String, Object> args, boolean current) {
        Object raw = null;
        for (String key : List.of("value", "enabled", "state", "text", "mode")) {
            if (args.containsKey(key)) {
                raw = args.get(key);
                break;
            }
        }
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

    private static ControlDescriptor indicator(String id, String label,
                                               Map<String, String> metadata) {
        return new ControlDescriptor(id, label, ControlKind.INDICATOR, Set.of(),
                true, false, metadata);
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

    private static String blockEntityId(BlockEntity blockEntity) {
        return blockEntity == null ? "unknown"
                : BuiltInRegistries.BLOCK_ENTITY_TYPE.getKey(blockEntity.getType()).toString();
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
