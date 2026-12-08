package com.tandem.compat.goety.neoforge.mc1_21_1;

import com.Polarice3.Goety.api.blocks.entities.ISoulCandle;
import com.Polarice3.Goety.common.blocks.entities.DarkAltarBlockEntity;
import com.Polarice3.Goety.common.blocks.entities.NecroBrazierBlockEntity;
import com.Polarice3.Goety.common.blocks.entities.PedestalBlockEntity;
import com.Polarice3.Goety.common.blocks.entities.SoulAbsorberBlockEntity;
import com.Polarice3.Goety.common.blocks.entities.SoulCandlestickBlockEntity;
import com.Polarice3.Goety.common.blocks.entities.SoulMenderBlockEntity;
import com.Polarice3.Goety.common.crafting.RitualRecipe;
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
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.crafting.RecipeHolder;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.neoforged.neoforge.items.ItemStackHandler;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Optional;
import java.util.Set;

/**
 * Tandem controls for Goety 3.2.x (NeoForge 1.21.1).
 *
 * <p>The dark altar exposes a complete public ritual API: {@code activate(...)},
 * {@code startRitual(...)}, {@code stopRitual(boolean)}, {@code clearRitual()} and the public
 * {@code currentRitualRecipe/currentTime/structureTime/...} fields. The necro brazier exposes
 * {@code activate(level)} / {@code stopBrazier(boolean)}, and the pedestal, soul absorber and
 * soul candle expose public inventory/state accessors. No GUI clicks, no NBT reads or writes,
 * no reflection.</p>
 *
 * <p>Starting a ritual by recipe id uses {@code RecipeManager.byKey} plus the public
 * {@code startRitual}; it does not validate the multiblock/candles for the caller, so the
 * adapter prefers {@code altar.activate} (the normal right-click path, with checks) and marks a
 * direct start as destructive.</p>
 */
final class GoetyControlProvider implements MachineControlProvider {
    private static final Logger LOG = LoggerFactory.getLogger("tandem-compat/goety");
    private static final String MOD_ID = "goety";
    private static final String PREFIX = MOD_ID + ".";

    private static final String ALTAR_STATUS = PREFIX + "altar.status";
    private static final String ALTAR_SLOT = PREFIX + "altar.slot";
    private static final String ALTAR_ACTIVATE = PREFIX + "altar.activate";
    private static final String ALTAR_START = PREFIX + "altar.start";
    private static final String ALTAR_STOP = PREFIX + "altar.stop";
    private static final String ALTAR_CLEAR = PREFIX + "altar.clear";
    private static final String ALTAR_SHOW_AREA = PREFIX + "altar.show_area";
    private static final String PEDESTAL_STATUS = PREFIX + "pedestal.status";
    private static final String PEDESTAL_LOCK = PREFIX + "pedestal.lock";
    private static final String BRAZIER_STATUS = PREFIX + "necro_brazier.status";
    private static final String BRAZIER_ACTIVATE = PREFIX + "necro_brazier.activate";
    private static final String BRAZIER_STOP = PREFIX + "necro_brazier.stop";
    private static final String BRAZIER_SLOT = PREFIX + "necro_brazier.slot";
    private static final String ABSORBER_STATUS = PREFIX + "soul_absorber.status";
    private static final String ABSORBER_SLOT = PREFIX + "soul_absorber.slot";
    private static final String MENDER_STATUS = PREFIX + "soul_mender.status";
    private static final String MENDER_SLOT = PREFIX + "soul_mender.slot";
    private static final String CANDLE_STATUS = PREFIX + "soul_candle.status";

    private static final Set<ControlAction> CLICK = Set.of(ControlAction.CLICK);
    private static final Set<ControlAction> SUBMIT = Set.of(ControlAction.SUBMIT,
            ControlAction.SET_VALUE, ControlAction.CLICK);
    private static final Set<ControlAction> SELECT = Set.of(ControlAction.SELECT,
            ControlAction.SET_VALUE, ControlAction.CLICK);

    private final String providerId;
    private final String targetModId;
    private final String adapterVersion;
    private final String compiledApiVersion;

    GoetyControlProvider(String providerId, String targetModId, String adapterVersion,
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
            return blockEntity instanceof DarkAltarBlockEntity
                    || blockEntity instanceof PedestalBlockEntity
                    || blockEntity instanceof NecroBrazierBlockEntity
                    || blockEntity instanceof SoulAbsorberBlockEntity
                    || blockEntity instanceof SoulMenderBlockEntity
                    || blockEntity instanceof SoulCandlestickBlockEntity
                    || blockEntity instanceof ISoulCandle;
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
            if (blockEntity instanceof DarkAltarBlockEntity altar) {
                describeAltar(controls, altar);
            } else if (blockEntity instanceof PedestalBlockEntity pedestal) {
                describePedestal(controls, pedestal);
            } else if (blockEntity instanceof NecroBrazierBlockEntity brazier) {
                describeBrazier(controls, brazier);
            } else if (blockEntity instanceof SoulAbsorberBlockEntity absorber) {
                describeContainer(controls, absorber.getContainerSize(), absorber::getItem,
                        ABSORBER_STATUS, ABSORBER_SLOT, "soul_absorber");
            } else if (blockEntity instanceof SoulMenderBlockEntity mender) {
                describeContainer(controls, mender.getContainerSize(), mender::getItem,
                        MENDER_STATUS, MENDER_SLOT, "soul_mender");
            } else if (blockEntity instanceof ISoulCandle candle) {
                controls.add(indicator(CANDLE_STATUS, "Soul candle", meta(
                        "machine", "soul_candle",
                        "souls", candle.getSouls(),
                        "cage", candle.checkCage(),
                        "drain_amount", candle.soulDrainAmount())));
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
            if (blockEntity instanceof DarkAltarBlockEntity altar) {
                if (ALTAR_ACTIVATE.equals(controlId)) {
                    return activateAltar(context, altar);
                }
                if (ALTAR_START.equals(controlId)) {
                    return startAltar(context, altar, arguments);
                }
                if (ALTAR_STOP.equals(controlId)) {
                    return stopAltar(altar);
                }
                if (ALTAR_CLEAR.equals(controlId)) {
                    return clearAltar(altar);
                }
                if (ALTAR_SHOW_AREA.equals(controlId)) {
                    return showArea(altar, arguments);
                }
            } else if (blockEntity instanceof PedestalBlockEntity pedestal) {
                if (PEDESTAL_LOCK.equals(controlId)) {
                    return setPedestalLock(pedestal, arguments);
                }
            } else if (blockEntity instanceof NecroBrazierBlockEntity brazier) {
                if (BRAZIER_ACTIVATE.equals(controlId)) {
                    return activateBrazier(context, brazier);
                }
                if (BRAZIER_STOP.equals(controlId)) {
                    return stopBrazier(brazier);
                }
            }

            if (controlId.startsWith(PREFIX)) {
                return ControlResult.fail("GUI_UNSUPPORTED",
                        "Control '" + controlId + "' has no public server-side API in Goety"
                                + " 3.2.3; use the in-game GUI or normal block interaction");
            }
            return ControlResult.fail(ControlCodes.CONTROL_NOT_FOUND,
                    "Unknown Goety control '" + controlId + "'");
        });
    }

    // ---------------------------------------------------------------- describe

    private void describeAltar(List<ControlDescriptor> controls, DarkAltarBlockEntity altar) {
        RitualRecipe recipe = altar.getCurrentRitualRecipe();
        String recipeId = recipe != null ? recipe.getId().toString()
                : altar.currentRitualRecipeId == null ? "none"
                : altar.currentRitualRecipeId.toString();
        int duration = recipe == null ? 0 : recipe.getDuration();
        int progress = duration <= 0 ? 0 : Math.min(100, altar.currentTime * 100 / duration);
        List<String> consumed = new ArrayList<>();
        if (altar.consumedIngredients != null) {
            for (ItemStack stack : altar.consumedIngredients) {
                consumed.add(itemId(stack) + "x" + (stack == null ? 0 : stack.getCount()));
            }
        }
        controls.add(indicator(ALTAR_STATUS, "Dark altar", meta(
                "machine", "dark_altar",
                "recipe", recipeId,
                "ritual_type", recipe == null ? "none" : recipe.getRitualType().toString(),
                "active", recipe != null,
                "current_time", altar.currentTime,
                "duration", duration,
                "progress_percent", progress,
                "structure_time", altar.structureTime,
                "convert_time", altar.convertTime,
                "experience_taken", altar.experienceTaken,
                "xp_level_cost", recipe == null ? 0 : recipe.getXPLevelCost(),
                "soul_cost", recipe == null ? 0 : recipe.getSoulCost(),
                "sacrifice_provided", altar.sacrificeProvided,
                "requires_sacrifice", recipe != null && recipe.requiresSacrifice(),
                "remaining_ingredients", altar.remainingAdditionalIngredients == null ? 0
                        : altar.remainingAdditionalIngredients.size(),
                "consumed_ingredients", consumed.size(),
                "casting_player", altar.castingPlayerId == null ? "none"
                        : altar.castingPlayerId.toString(),
                "structure_pos", altar.findStructurePos == null ? "none"
                        : altar.findStructurePos.toShortString(),
                "structure_search_failed", altar.structureSearchFailed,
                "show_area", altar.isShowArea())));
        for (int i = 0; i < altar.itemStackHandler.getSlots(); i++) {
            controls.add(indicator(ALTAR_SLOT + "." + i, "Altar slot " + i,
                    slotMeta(i, "altar", altar.itemStackHandler.getStackInSlot(i))));
        }
        controls.add(new ControlDescriptor(ALTAR_ACTIVATE, "Activate ritual",
                ControlKind.BUTTON, CLICK, recipe == null, true,
                meta("value", false, "enabled", recipe == null,
                        "tooltip", "Calls the public activate(level, pos, player, hand, up);"
                                + " validates structure, pedestals and held activation item")));
        controls.add(new ControlDescriptor(ALTAR_START, "Start ritual by id",
                ControlKind.TEXT_FIELD, SUBMIT, true, true,
                meta("value", "",
                        "arguments", "recipe",
                        "tooltip", "Recipe id; calls the public startRitual(player, held,"
                                + " recipe, id) without re-validating the multiblock")));
        controls.add(new ControlDescriptor(ALTAR_STOP, "Stop ritual",
                ControlKind.BUTTON, CLICK, recipe != null, true,
                meta("value", false, "enabled", recipe != null,
                        "tooltip", "Calls stopRitual(false); unfinished ingredients are lost")));
        controls.add(new ControlDescriptor(ALTAR_CLEAR, "Clear ritual state",
                ControlKind.BUTTON, CLICK, recipe != null, true,
                meta("value", false, "enabled", recipe != null,
                        "tooltip", "Calls clearRitual()")));
        boolean showArea = altar.isShowArea();
        controls.add(new ControlDescriptor(ALTAR_SHOW_AREA, "Show ritual area",
                ControlKind.TOGGLE, SELECT, true, false,
                meta("value", showArea, "options", "true,false",
                        "tooltip", "Calls the public setShowArea()")));
    }

    private void describePedestal(List<ControlDescriptor> controls,
                                  PedestalBlockEntity pedestal) {
        controls.add(indicator(PEDESTAL_STATUS, "Pedestal", meta(
                "machine", "pedestal",
                "locked", pedestal.isLocked(),
                "lock_state", pedestal.getLocked(),
                "item", itemId(pedestal.itemStackHandler.getStackInSlot(0)))));
        controls.add(new ControlDescriptor(PEDESTAL_LOCK, "Pedestal lock state",
                ControlKind.DROPDOWN, SELECT, true, false,
                meta("value", pedestal.getLocked(), "options", "0,1,2",
                        "tooltip", "Calls the public setLocked(int)")));
    }

    private void describeBrazier(List<ControlDescriptor> controls, NecroBrazierBlockEntity brazier) {
        String recipe = brazier.getRecipe() == null ? "none"
                : brazier.getRecipe().getId().toString();
        int slots = brazier.getItems() == null ? 0 : brazier.getItems().size();
        controls.add(indicator(BRAZIER_STATUS, "Necro brazier", meta(
                "machine", "necro_brazier",
                "recipe", recipe,
                "current_time", brazier.currentTime,
                "slots", slots,
                "active", brazier.getRecipe() != null)));
        for (int i = 0; i < slots; i++) {
            controls.add(indicator(BRAZIER_SLOT + "." + i, "Brazier slot " + i,
                    slotMeta(i, "brazier", brazier.getItems().get(i))));
        }
        controls.add(new ControlDescriptor(BRAZIER_ACTIVATE, "Activate brazier",
                ControlKind.BUTTON, CLICK, brazier.getRecipe() != null, true,
                meta("value", false, "enabled", brazier.getRecipe() != null,
                        "tooltip", "Calls the public activate(level)")));
        controls.add(new ControlDescriptor(BRAZIER_STOP, "Stop brazier",
                ControlKind.BUTTON, CLICK, true, true,
                meta("value", false, "tooltip", "Calls the public stopBrazier(false)")));
    }

    private void describeContainer(List<ControlDescriptor> controls, int size,
                                   java.util.function.IntFunction<ItemStack> getter,
                                   String statusId, String slotPrefix, String machine) {
        List<String> items = new ArrayList<>();
        for (int i = 0; i < size; i++) {
            ItemStack stack = getter.apply(i);
            items.add(itemId(stack) + "x" + (stack == null ? 0 : stack.getCount()));
        }
        controls.add(indicator(statusId, machine, meta(
                "machine", machine,
                "slots", size,
                "contents", String.join(",", items))));
        for (int i = 0; i < size; i++) {
            controls.add(indicator(slotPrefix + "." + i, machine + " slot " + i,
                    slotMeta(i, machine, getter.apply(i))));
        }
    }

    // ---------------------------------------------------------------- invoke

    private ControlResult activateAltar(MachineContext context, DarkAltarBlockEntity altar) {
        if (altar.getCurrentRitualRecipe() != null) {
            return ControlResult.fail("ALREADY_ACTIVE", "The altar already runs a ritual");
        }
        ServerLevel level = context.level(ServerLevel.class);
        ServerPlayer player = player(context);
        if (level == null || player == null) {
            return ControlResult.fail("NO_ACTOR", "AI player or server level is unavailable");
        }
        BlockPos pos = new BlockPos(context.x(), context.y(), context.z());
        if (player.getMainHandItem().isEmpty()) {
            return ControlResult.fail("NO_HELD_ITEM",
                    "The ritual activation item must be held in the main hand");
        }
        boolean activated = altar.activate(level, pos, player, InteractionHand.MAIN_HAND,
                Direction.UP);
        altar.setChanged();
        if (!activated || altar.getCurrentRitualRecipe() == null) {
            return ControlResult.fail("ACTIVATION_FAILED",
                    "The altar rejected activation; check the ritual structure, candles,"
                            + " pedestal ingredients and the held activation item");
        }
        return ControlResult.ok("ritual activated", data(
                "recipe", altar.getCurrentRitualRecipe().getId().toString()));
    }

    private ControlResult startAltar(MachineContext context, DarkAltarBlockEntity altar,
                                     Map<String, Object> arguments) {
        if (altar.getCurrentRitualRecipe() != null) {
            return ControlResult.fail("ALREADY_ACTIVE", "The altar already runs a ritual");
        }
        String text = firstString(arguments, "recipe", "value", "id");
        if (text == null || text.isBlank()) {
            return ControlResult.fail(ControlCodes.INVALID_ARGS, "A ritual recipe id is required");
        }
        ResourceLocation id = ResourceLocation.tryParse(text.trim().toLowerCase(Locale.ROOT));
        ServerLevel level = context.level(ServerLevel.class);
        ServerPlayer player = player(context);
        if (level == null || player == null) {
            return ControlResult.fail("NO_ACTOR", "AI player or server level is unavailable");
        }
        if (id == null) {
            return ControlResult.fail(ControlCodes.INVALID_ARGS, "Malformed recipe id '" + text + "'");
        }
        Optional<RecipeHolder<?>> holder = level.getRecipeManager().byKey(id);
        if (holder.isEmpty() || !(holder.get().value() instanceof RitualRecipe recipe)) {
            return ControlResult.fail("RECIPE_NOT_FOUND", "No ritual recipe named " + id);
        }
        altar.startRitual(player, player.getMainHandItem().copy(), recipe,
                recipe.getId());
        altar.setChanged();
        if (altar.getCurrentRitualRecipe() == null) {
            return ControlResult.fail("START_FAILED", "The ritual did not enter the active state");
        }
        return ControlResult.ok("ritual started", data(
                "recipe", recipe.getId().toString(),
                "ritual_type", recipe.getRitualType().toString()));
    }

    private ControlResult stopAltar(DarkAltarBlockEntity altar) {
        if (altar.getCurrentRitualRecipe() == null) {
            return ControlResult.fail("NOT_ACTIVE", "The altar runs no ritual");
        }
        altar.stopRitual(false);
        altar.setChanged();
        return ControlResult.ok("ritual stopped", data(
                "active_after", altar.getCurrentRitualRecipe() != null));
    }

    private ControlResult clearAltar(DarkAltarBlockEntity altar) {
        altar.clearRitual();
        altar.setChanged();
        return ControlResult.ok("ritual state cleared", data(
                "active_after", altar.getCurrentRitualRecipe() != null));
    }

    private ControlResult showArea(DarkAltarBlockEntity altar, Map<String, Object> arguments) {
        boolean desired = desiredBoolean(arguments, altar.isShowArea());
        altar.setShowArea(desired);
        altar.setChanged();
        return ControlResult.ok("show area -> " + desired, data("value", desired));
    }

    private ControlResult setPedestalLock(PedestalBlockEntity pedestal,
                                          Map<String, Object> arguments) {
        Object raw = arguments == null ? null : arguments.get("value");
        int value;
        if (raw instanceof Number number) {
            value = number.intValue();
        } else if (raw != null) {
            try {
                value = Integer.parseInt(String.valueOf(raw).trim());
            } catch (NumberFormatException error) {
                return ControlResult.fail(ControlCodes.INVALID_ARGS,
                        "Pedestal lock must be 0..2");
            }
        } else {
            value = (pedestal.getLocked() + 1) % 3;
        }
        if (value < 0 || value > 2) {
            return ControlResult.fail(ControlCodes.INVALID_ARGS, "Pedestal lock must be 0..2");
        }
        pedestal.setLocked(value);
        pedestal.setChanged();
        return ControlResult.ok("pedestal lock -> " + value, data("value", value));
    }

    private ControlResult activateBrazier(MachineContext context, NecroBrazierBlockEntity brazier) {
        if (brazier.getRecipe() == null) {
            return ControlResult.fail("NO_RECIPE",
                    "The brazier has no matching recipe; insert the correct items first");
        }
        boolean activated = brazier.activate(context.level(ServerLevel.class));
        brazier.setChanged();
        if (!activated) {
            return ControlResult.fail("ACTIVATION_FAILED", "The brazier rejected activation");
        }
        return ControlResult.ok("brazier activated", data(
                "recipe", brazier.getRecipe() == null ? "none"
                        : brazier.getRecipe().getId().toString()));
    }

    private ControlResult stopBrazier(NecroBrazierBlockEntity brazier) {
        brazier.stopBrazier(false);
        brazier.setChanged();
        return ControlResult.ok("brazier stopped");
    }

    // ---------------------------------------------------------------- helpers

    private ServerPlayer player(MachineContext context) {
        ServerLevel level = context == null ? null : context.level(ServerLevel.class);
        return level == null ? null : ServerGuard.actor(context, level);
    }

    private static boolean desiredBoolean(Map<String, Object> arguments, boolean current) {
        Object raw = arguments == null ? null : arguments.get("value");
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
        return "true".equals(text) || "on".equals(text) || "1".equals(text)
                || "yes".equals(text) || "enable".equals(text) || "enabled".equals(text);
    }

    private static boolean isIndicator(String controlId) {
        return controlId.endsWith(".status")
                || controlId.contains(".slot.");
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
}
