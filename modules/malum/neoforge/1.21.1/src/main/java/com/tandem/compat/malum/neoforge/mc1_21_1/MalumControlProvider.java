package com.tandem.compat.malum.neoforge.mc1_21_1;

import com.sammy.malum.common.block.curiosities.redstone.SpiritDiodeBlockEntity;
import com.sammy.malum.common.block.curiosities.ritual_plinth.RitualPlinthBlockEntity;
import com.sammy.malum.common.block.curiosities.spirit_altar.SpiritAltarBlockEntity;
import com.sammy.malum.common.block.curiosities.spirit_catalyzer.SpiritCatalyzerCoreBlockEntity;
import com.sammy.malum.common.block.curiosities.spirit_crucible.SpiritCrucibleCoreBlockEntity;
import com.sammy.malum.common.block.storage.jar.SpiritJarBlockEntity;
import com.sammy.malum.common.data.component.SpiritJarContentsComponent;
import com.sammy.malum.common.recipe.SpiritFocusingRecipe;
import com.sammy.malum.common.recipe.SpiritInfusionRecipe;
import com.sammy.malum.registry.common.recipe.MalumRecipeTypes;
import com.tandem.api.ControlAction;
import com.tandem.api.ControlCodes;
import com.tandem.api.ControlDescriptor;
import com.tandem.api.ControlKind;
import com.tandem.api.ControlResult;
import com.tandem.api.MachineContext;
import com.tandem.api.MachineControlProvider;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.ItemInteractionResult;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.crafting.RecipeHolder;
import net.minecraft.world.item.crafting.RecipeType;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.neoforged.neoforge.items.ItemStackHandler;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import team.lodestar.lodestone.systems.blockentity.LodestoneBlockEntityInventory;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;

/**
 * Tandem controls for Malum 1.8.x (NeoForge 1.21.1).
 *
 * <p>Uses the public block-entity fields and methods of Malum: {@code SpiritAltarBlockEntity}'s
 * public {@code progress/isCrafting/spiritAmount/recipe}, its public inventories and
 * {@code onUse(player, hand)}, the {@code SpiritCrucibleCoreBlockEntity} public multiblock state
 * and inventories, the catalyzer's public {@code burnTicks}, and the ritual plinth/spirit jar/
 * spirit diode public state. Item IO goes through the same public
 * {@link LodestoneBlockEntityInventory} handlers that hoppers use, with
 * {@code simulate -> execute} semantics. No GUI clicking, no NBT reads or writes and no
 * reflection.</p>
 *
 * <p>Malum has no public "start infusion by recipe id" method: infusion starts when the player
 * uses the altar with the correct item. The adapter therefore exposes the public
 * {@code altar.use} interaction and the public inventory IO, and reports any direct start/stop
 * request as {@code GUI_UNSUPPORTED}.</p>
 */
final class MalumControlProvider implements MachineControlProvider {
    private static final Logger LOG = LoggerFactory.getLogger("tandem-compat/malum");
    private static final String MOD_ID = "malum";
    private static final String PREFIX = MOD_ID + ".";

    private static final String ALTAR_STATUS = PREFIX + "altar.status";
    private static final String ALTAR_SLOT = PREFIX + "altar.slot";
    private static final String ALTAR_EXTRA = PREFIX + "altar.extra";
    private static final String ALTAR_SPIRIT = PREFIX + "altar.spirit";
    private static final String ALTAR_INSERT = PREFIX + "altar.insert";
    private static final String ALTAR_EXTRACT = PREFIX + "altar.extract";
    private static final String ALTAR_USE = PREFIX + "altar.use";
    private static final String CRUCIBLE_STATUS = PREFIX + "crucible.status";
    private static final String CRUCIBLE_SLOT = PREFIX + "crucible.slot";
    private static final String CRUCIBLE_SPIRIT = PREFIX + "crucible.spirit";
    private static final String CRUCIBLE_AUGMENT = PREFIX + "crucible.augment";
    private static final String CRUCIBLE_INSERT = PREFIX + "crucible.insert";
    private static final String CRUCIBLE_EXTRACT = PREFIX + "crucible.extract";
    private static final String CATALYZER_STATUS = PREFIX + "catalyzer.status";
    private static final String CATALYZER_SLOT = PREFIX + "catalyzer.slot";
    private static final String CATALYZER_INSERT = PREFIX + "catalyzer.insert";
    private static final String CATALYZER_EXTRACT = PREFIX + "catalyzer.extract";
    private static final String PLINTH_STATUS = PREFIX + "ritual_plinth.status";
    private static final String JAR_STATUS = PREFIX + "spirit_jar.status";
    private static final String JAR_ABSORB = PREFIX + "spirit_jar.absorb";
    private static final String DIODE_STATUS = PREFIX + "spirit_diode.status";

    private static final Set<ControlAction> CLICK = Set.of(ControlAction.CLICK);
    private static final Set<ControlAction> SUBMIT = Set.of(ControlAction.SUBMIT,
            ControlAction.SET_VALUE, ControlAction.CLICK);

    private final String providerId;
    private final String targetModId;
    private final String adapterVersion;
    private final String compiledApiVersion;

    MalumControlProvider(String providerId, String targetModId, String adapterVersion,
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
            return blockEntity instanceof SpiritAltarBlockEntity
                    || blockEntity instanceof SpiritCrucibleCoreBlockEntity
                    || blockEntity instanceof SpiritCatalyzerCoreBlockEntity
                    || blockEntity instanceof RitualPlinthBlockEntity
                    || blockEntity instanceof SpiritJarBlockEntity
                    || blockEntity instanceof SpiritDiodeBlockEntity;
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
            if (blockEntity instanceof SpiritAltarBlockEntity altar) {
                describeAltar(controls, altar);
            } else if (blockEntity instanceof SpiritCrucibleCoreBlockEntity crucible) {
                describeCrucible(controls, crucible);
            } else if (blockEntity instanceof SpiritCatalyzerCoreBlockEntity catalyzer) {
                describeCatalyzer(controls, catalyzer);
            } else if (blockEntity instanceof RitualPlinthBlockEntity plinth) {
                controls.add(indicator(PLINTH_STATUS, "Ritual plinth", meta(
                        "machine", "ritual_plinth",
                        "block", blockId(plinth),
                        "server_state_api", "none in 1.8.2")));
            } else if (blockEntity instanceof SpiritJarBlockEntity jar) {
                describeJar(controls, jar);
            } else if (blockEntity instanceof SpiritDiodeBlockEntity diode) {
                controls.add(indicator(DIODE_STATUS, "Spirit diode", meta(
                        "machine", "spirit_diode",
                        "type", diode.type == null ? "unknown" : diode.type.name(),
                        "frequency", diode.frequency,
                        "adjusted_frequency", diode.getAdjustedFrequency(),
                        "cached_input_signal", diode.cachedInputSignal,
                        "output_signal", diode.getOutputSignal())));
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
            if (blockEntity instanceof SpiritAltarBlockEntity altar) {
                if (ALTAR_USE.equals(controlId)) {
                    return useAltar(context, altar);
                }
                if (ALTAR_INSERT.equals(controlId)) {
                    return insert(context, target(altar, arguments), arguments);
                }
                if (ALTAR_EXTRACT.equals(controlId)) {
                    return extract(context, target(altar, arguments), arguments);
                }
            } else if (blockEntity instanceof SpiritCrucibleCoreBlockEntity crucible) {
                if (CRUCIBLE_INSERT.equals(controlId)) {
                    return insert(context, crucibleTarget(crucible, arguments), arguments);
                }
                if (CRUCIBLE_EXTRACT.equals(controlId)) {
                    return extract(context, crucibleTarget(crucible, arguments), arguments);
                }
            } else if (blockEntity instanceof SpiritCatalyzerCoreBlockEntity catalyzer) {
                if (CATALYZER_INSERT.equals(controlId)) {
                    return insert(context, target(catalyzer, arguments), arguments);
                }
                if (CATALYZER_EXTRACT.equals(controlId)) {
                    return extract(context, target(catalyzer, arguments), arguments);
                }
            } else if (blockEntity instanceof SpiritJarBlockEntity jar) {
                if (JAR_ABSORB.equals(controlId)) {
                    return absorbJar(context, jar);
                }
            }
            if (controlId.startsWith(PREFIX)) {
                return ControlResult.fail("GUI_UNSUPPORTED",
                        "Control '" + controlId + "' has no public server-side API in Malum"
                                + " 1.8.2; infusion/focusing starts from the public item"
                                + " interaction, not from a recipe-id method");
            }
            return ControlResult.fail(ControlCodes.CONTROL_NOT_FOUND,
                    "Unknown Malum control '" + controlId + "'");
        });
    }

    // ---------------------------------------------------------------- describe

    private void describeAltar(List<ControlDescriptor> controls, SpiritAltarBlockEntity altar) {
        ServerLevel level = level(altar);
        String recipe = recipeId(level, altar.recipe);
        controls.add(indicator(ALTAR_STATUS, "Spirit altar", meta(
                "machine", "spirit_altar",
                "recipe", recipe,
                "crafting", altar.isCrafting,
                "progress", altar.progress,
                "spirit_amount", altar.spiritAmount,
                "warmup_timer", altar.warmupTimer,
                "accelerators", altar.acceleratorPositions == null ? 0
                        : altar.acceleratorPositions.size(),
                "possible_recipes", altar.possibleRecipes == null ? 0
                        : altar.possibleRecipes.size(),
                "duration_hint", altar.recipe instanceof SpiritInfusionRecipe
                        ? "spirit infusion" : "unknown")));
        describeHandler(controls, altar.inventory, ALTAR_SLOT, "altar input");
        describeHandler(controls, altar.extrasInventory, ALTAR_EXTRA, "altar extra");
        describeHandler(controls, altar.spiritInventory, ALTAR_SPIRIT, "altar spirit");
        controls.add(new ControlDescriptor(ALTAR_USE, "Use altar with held item",
                ControlKind.BUTTON, CLICK, true, true,
                meta("value", false,
                        "tooltip", "Calls the public onUse(player, main hand); the same path a"
                                + " player uses to start an infusion")));
        controls.add(insertControl(ALTAR_INSERT, "Insert altar item", "inventory,extra,spirit"));
        controls.add(extractControl(ALTAR_EXTRACT, "Extract altar item", "inventory,extra,spirit"));
    }

    private void describeCrucible(List<ControlDescriptor> controls,
                                  SpiritCrucibleCoreBlockEntity crucible) {
        ServerLevel level = level(crucible);
        String recipe = recipeId(level, crucible.recipe);
        int components = crucible.getComponentPositions() == null ? 0
                : crucible.getComponentPositions().size();
        controls.add(indicator(CRUCIBLE_STATUS, "Spirit crucible", meta(
                "machine", "spirit_crucible",
                "recipe", recipe,
                "crafting", crucible.isCrafting,
                "progress", crucible.progress,
                "spirit_amount", crucible.spiritAmount,
                "structure_components", components,
                "attributes", crucible.attributes == null ? "none" : "present",
                "active_spirit", spiritId(crucible.getActiveSpiritType()))));
        describeHandler(controls, crucible.inventory, CRUCIBLE_SLOT, "crucible input");
        describeHandler(controls, crucible.spiritInventory, CRUCIBLE_SPIRIT, "crucible spirit");
        describeHandler(controls, crucible.augmentInventory, CRUCIBLE_AUGMENT, "crucible augment");
        controls.add(insertControl(CRUCIBLE_INSERT, "Insert crucible item",
                "inventory,spirit,augment"));
        controls.add(extractControl(CRUCIBLE_EXTRACT, "Extract crucible item",
                "inventory,spirit,augment"));
    }

    private void describeCatalyzer(List<ControlDescriptor> controls,
                                   SpiritCatalyzerCoreBlockEntity catalyzer) {
        int components = catalyzer.getComponentPositions() == null ? 0
                : catalyzer.getComponentPositions().size();
        controls.add(indicator(CATALYZER_STATUS, "Spirit catalyzer", meta(
                "machine", "spirit_catalyzer",
                "burn_ticks", catalyzer.burnTicks,
                "modifier", catalyzer.modifier == null ? "none" : "present",
                "structure_components", components)));
        describeHandler(controls, catalyzer.inventory, CATALYZER_SLOT, "catalyzer input");
        controls.add(insertControl(CATALYZER_INSERT, "Insert catalyzer item", "inventory"));
        controls.add(extractControl(CATALYZER_EXTRACT, "Extract catalyzer item", "inventory"));
    }

    private void describeJar(List<ControlDescriptor> controls, SpiritJarBlockEntity jar) {
        SpiritJarContentsComponent contents = jar.contents;
        controls.add(indicator(JAR_STATUS, "Spirit jar", meta(
                "machine", "spirit_jar",
                "spirit", contents == null ? "empty" : spiritId(contents.getSpirit()),
                "count", contents == null ? 0 : contents.count(),
                "insert_api", "insertAllSpirits(player)")));
        controls.add(new ControlDescriptor(JAR_ABSORB, "Absorb held spirits",
                ControlKind.BUTTON, CLICK, true, true,
                meta("value", false,
                        "tooltip", "Calls the public insertAllSpirits(player)")));
    }

    private void describeHandler(List<ControlDescriptor> controls, ItemStackHandler handler,
                                 String prefix, String label) {
        if (handler == null) {
            return;
        }
        for (int i = 0; i < handler.getSlots(); i++) {
            ItemStack stack = handler.getStackInSlot(i);
            controls.add(indicator(prefix + "." + i, label + " slot " + i,
                    slotMeta(i, label, stack)));
        }
    }

    // ---------------------------------------------------------------- invoke

    private ControlResult useAltar(MachineContext context, SpiritAltarBlockEntity altar) {
        ServerPlayer player = player(context);
        if (player == null) {
            return ControlResult.fail("NO_ACTOR", "AI player is not online");
        }
        ItemInteractionResult result = altar.onUse(player, InteractionHand.MAIN_HAND);
        altar.setChanged();
        if (result == ItemInteractionResult.FAIL) {
            return ControlResult.fail("INTERACTION_REJECTED",
                    "The altar rejected the interaction; check the central item and held item");
        }
        return ControlResult.ok("altar interaction accepted", data(
                "result", result.name(),
                "held_item", itemId(player.getMainHandItem())));
    }

    private ControlResult insert(MachineContext context, ItemStackHandler handler,
                                 Map<String, Object> arguments) {
        if (handler == null) {
            return ControlResult.fail(ControlCodes.INVALID_ARGS,
                    "Unknown or missing inventory target");
        }
        ItemStack requested = requestedStack(arguments);
        if (requested == null) {
            return ControlResult.fail(ControlCodes.INVALID_ARGS,
                    "A valid item registry id and positive count are required");
        }
        ItemStack remaining = requested.copy();
        for (int i = 0; i < handler.getSlots() && !remaining.isEmpty(); i++) {
            if (!handler.isItemValid(i, remaining)) {
                continue;
            }
            remaining = handler.insertItem(i, remaining, false);
        }
        int inserted = requested.getCount() - remaining.getCount();
        if (inserted <= 0) {
            return ControlResult.fail("INVENTORY_FULL",
                    "The public inventory accepted none of " + itemId(requested));
        }
        changed(context);
        return ControlResult.ok("inserted " + inserted + " x " + itemId(requested), data(
                "item", itemId(requested),
                "inserted", inserted,
                "remaining", remaining.getCount()));
    }

    private ControlResult extract(MachineContext context, ItemStackHandler handler,
                                  Map<String, Object> arguments) {
        if (handler == null) {
            return ControlResult.fail(ControlCodes.INVALID_ARGS,
                    "Unknown or missing inventory target");
        }
        ResourceLocation id = itemIdArgument(arguments);
        int count = countArgument(arguments, 1);
        if (id == null || count <= 0) {
            return ControlResult.fail(ControlCodes.INVALID_ARGS,
                    "A valid item registry id and positive count are required");
        }
        Item item = BuiltInRegistries.ITEM.get(id);
        int extracted = 0;
        for (int i = 0; i < handler.getSlots() && extracted < count; i++) {
            ItemStack stack = handler.getStackInSlot(i);
            if (stack == null || stack.isEmpty() || !stack.is(item)) {
                continue;
            }
            ItemStack taken = handler.extractItem(i, count - extracted, false);
            extracted += taken.getCount();
        }
        if (extracted <= 0) {
            return ControlResult.fail("ITEM_NOT_FOUND",
                    "No " + id + " is present in the public inventory");
        }
        changed(context);
        return ControlResult.ok("extracted " + extracted + " x " + id, data(
                "item", id.toString(),
                "extracted", extracted));
    }

    private ControlResult absorbJar(MachineContext context, SpiritJarBlockEntity jar) {
        ServerPlayer player = player(context);
        if (player == null) {
            return ControlResult.fail("NO_ACTOR", "AI player is not online");
        }
        int inserted = jar.insertAllSpirits(player);
        jar.setChanged();
        return ControlResult.ok("spirit jar absorbed " + inserted, data(
                "inserted", inserted,
                "count", jar.contents == null ? 0 : jar.contents.count()));
    }

    // ---------------------------------------------------------------- targets

    private static ItemStackHandler target(SpiritAltarBlockEntity altar,
                                           Map<String, Object> arguments) {
        return switch (targetName(arguments)) {
            case "extra" -> altar.extrasInventory;
            case "spirit" -> altar.spiritInventory;
            default -> altar.inventory;
        };
    }

    private static ItemStackHandler target(SpiritCatalyzerCoreBlockEntity catalyzer,
                                           Map<String, Object> arguments) {
        return "augment".equals(targetName(arguments)) ? catalyzer.augmentInventory
                : catalyzer.inventory;
    }

    private static ItemStackHandler crucibleTarget(SpiritCrucibleCoreBlockEntity crucible,
                                                   Map<String, Object> arguments) {
        return switch (targetName(arguments)) {
            case "spirit" -> crucible.spiritInventory;
            case "augment" -> crucible.augmentInventory;
            case "core_augment" -> crucible.coreAugmentInventory;
            default -> crucible.inventory;
        };
    }

    private static String targetName(Map<String, Object> arguments) {
        String text = firstString(arguments, "target", "inventory", "slot_group");
        return text == null ? "inventory" : text.trim().toLowerCase(Locale.ROOT);
    }

    // ---------------------------------------------------------------- helpers

    private void changed(MachineContext context) {
        BlockEntity blockEntity = context.blockEntity(BlockEntity.class);
        if (blockEntity != null) {
            blockEntity.setChanged();
        }
    }

    private ServerPlayer player(MachineContext context) {
        ServerLevel level = context == null ? null : context.level(ServerLevel.class);
        return level == null ? null : ServerGuard.actor(context, level);
    }

    private static ServerLevel level(BlockEntity blockEntity) {
        return blockEntity.getLevel() instanceof ServerLevel serverLevel ? serverLevel : null;
    }

    private static String recipeId(ServerLevel level, Object recipe) {
        if (recipe == null) {
            return "none";
        }
        if (level == null) {
            return recipe.getClass().getSimpleName();
        }
        RecipeType<?> type = null;
        if (recipe instanceof SpiritInfusionRecipe) {
            type = MalumRecipeTypes.SPIRIT_INFUSION.get();
        } else if (recipe instanceof SpiritFocusingRecipe) {
            type = MalumRecipeTypes.SPIRIT_FOCUSING.get();
        }
        if (type == null) {
            return recipe.getClass().getSimpleName();
        }
        for (RecipeHolder<?> holder : allRecipes(level, type)) {
            if (holder.value() == recipe) {
                return holder.id().toString();
            }
        }
        return recipe.getClass().getSimpleName();
    }

    @SuppressWarnings({"rawtypes", "unchecked"})
    private static List<RecipeHolder<?>> allRecipes(ServerLevel level, RecipeType<?> type) {
        return (List) level.getRecipeManager().getAllRecipesFor((RecipeType) type);
    }

    private static String spiritId(Object spirit) {
        if (spirit instanceof com.sammy.malum.core.systems.spirit.type.SpiritLike like) {
            ResourceLocation id = like.getRegistryName();
            return id == null ? "unknown" : id.toString();
        }
        return spirit == null ? "none" : spirit.getClass().getSimpleName();
    }

    private static ItemStack requestedStack(Map<String, Object> arguments) {
        ResourceLocation id = itemIdArgument(arguments);
        int count = countArgument(arguments, 1);
        if (id == null || count <= 0 || !BuiltInRegistries.ITEM.containsKey(id)) {
            return null;
        }
        Item item = BuiltInRegistries.ITEM.get(id);
        return new ItemStack(item, Math.min(count, item.getDefaultInstance().getMaxStackSize()));
    }

    private static ResourceLocation itemIdArgument(Map<String, Object> arguments) {
        String text = firstString(arguments, "item", "id", "value");
        if (text == null || text.isBlank()) {
            return null;
        }
        return ResourceLocation.tryParse(text.trim().toLowerCase(Locale.ROOT));
    }

    private static int countArgument(Map<String, Object> arguments, int fallback) {
        if (arguments == null) {
            return fallback;
        }
        Object raw = arguments.containsKey("count") ? arguments.get("count")
                : arguments.get("amount");
        if (raw instanceof Number number) {
            return number.intValue();
        }
        if (raw != null) {
            try {
                return Integer.parseInt(String.valueOf(raw).trim());
            } catch (NumberFormatException ignored) {
                return fallback;
            }
        }
        return fallback;
    }

    private static boolean isIndicator(String controlId) {
        return controlId.endsWith(".status")
                || controlId.contains(".slot.")
                || controlId.contains(".extra.")
                || controlId.contains(".spirit.")
                || controlId.contains(".augment.");
    }

    private static ControlDescriptor insertControl(String id, String label, String targets) {
        return new ControlDescriptor(id, label, ControlKind.TEXT_FIELD, SUBMIT, true, false,
                meta("value", "", "arguments", "item,count,target",
                        "targets", targets,
                        "tooltip", "Uses the public inventory handler with simulate -> execute"));
    }

    private static ControlDescriptor extractControl(String id, String label, String targets) {
        return new ControlDescriptor(id, label, ControlKind.TEXT_FIELD, SUBMIT, true, true,
                meta("value", "", "arguments", "item,count,target",
                        "targets", targets,
                        "tooltip", "Removes up to count from the public inventory handler"));
    }

    private static ControlDescriptor indicator(String id, String label,
                                               Map<String, String> metadata) {
        return new ControlDescriptor(id, label, ControlKind.INDICATOR, Set.of(),
                true, false, metadata);
    }

    private static Map<String, String> slotMeta(int slot, String role, ItemStack stack) {
        return meta("slot", slot,
                "role", role,
                "item", itemId(stack),
                "count", stack == null ? 0 : stack.getCount(),
                "empty", stack == null || stack.isEmpty());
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

    private static String itemId(ItemStack stack) {
        return stack == null || stack.isEmpty() ? "empty"
                : BuiltInRegistries.ITEM.getKey(stack.getItem()).toString();
    }

    private static String blockId(BlockEntity blockEntity) {
        return BuiltInRegistries.BLOCK.getKey(blockEntity.getBlockState().getBlock()).toString();
    }
}
