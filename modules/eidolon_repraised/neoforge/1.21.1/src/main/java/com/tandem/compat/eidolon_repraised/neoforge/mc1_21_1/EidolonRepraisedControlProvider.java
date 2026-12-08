package com.tandem.compat.eidolon_repraised.neoforge.mc1_21_1;

import alexthw.eidolon_repraised.common.tile.BrazierTileEntity;
import alexthw.eidolon_repraised.common.tile.CenserTileEntity;
import alexthw.eidolon_repraised.common.tile.CrucibleTileEntity;
import alexthw.eidolon_repraised.common.tile.EffigyTileEntity;
import alexthw.eidolon_repraised.common.tile.GobletTileEntity;
import alexthw.eidolon_repraised.common.tile.IBurner;
import alexthw.eidolon_repraised.common.tile.NecroticFocusTileEntity;
import alexthw.eidolon_repraised.common.tile.SoulEnchanterTileEntity;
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
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.neoforged.neoforge.fluids.FluidStack;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;

/**
 * Tandem controls for Eidolon: Repraised 0.5.x (NeoForge 1.21.1).
 *
 * <p>Every mutation goes through a public server-side method: the crucible's
 * {@link CrucibleTileEntity#stir(BlockPos)} / {@link CrucibleTileEntity#fill()} and public
 * {@code tank}, the brazier/censer {@link IBurner#startBurning} / {@link IBurner#extinguish},
 * the effigy {@code pray()}, the goblet {@code setEntityType} and the necrotic focus
 * {@code take()}. No GUI clicking, no NBT reads or writes and no reflection.</p>
 *
 * <p>Eidolon rituals are discovered from the block layout and started by interacting with the
 * brazier while holding the focus item. There is no public "start ritual by id" entry point in
 * 0.5.0.9, so only the public burner start path is exposed; a direct ritual start returns
 * {@code GUI_UNSUPPORTED}.</p>
 */
final class EidolonRepraisedControlProvider implements MachineControlProvider {
    private static final Logger LOG = LoggerFactory.getLogger("tandem-compat/eidolon_repraised");
    private static final String MOD_ID = "eidolon_repraised";
    private static final String PREFIX = MOD_ID + ".";

    private static final String CRUCIBLE_STATUS = PREFIX + "crucible.status";
    private static final String CRUCIBLE_STIR = PREFIX + "crucible.stir";
    private static final String CRUCIBLE_FILL = PREFIX + "crucible.fill";
    private static final String CRUCIBLE_ITEM = PREFIX + "crucible.item";
    private static final String BRAZIER_STATUS = PREFIX + "brazier.status";
    private static final String BRAZIER_START = PREFIX + "brazier.start";
    private static final String BRAZIER_EXTINGUISH = PREFIX + "brazier.extinguish";
    private static final String CENSER_STATUS = PREFIX + "censer.status";
    private static final String CENSER_START = PREFIX + "censer.start";
    private static final String CENSER_EXTINGUISH = PREFIX + "censer.extinguish";
    private static final String GOBLET_STATUS = PREFIX + "goblet.status";
    private static final String GOBLET_TYPE = PREFIX + "goblet.type";
    private static final String EFFIGY_STATUS = PREFIX + "effigy.status";
    private static final String EFFIGY_PRAY = PREFIX + "effigy.pray";
    private static final String FOCUS_STATUS = PREFIX + "focus.status";
    private static final String FOCUS_TAKE = PREFIX + "focus.take";
    private static final String SOUL_ENCHANTER_STATUS = PREFIX + "soul_enchanter.status";

    private static final Set<ControlAction> CLICK = Set.of(ControlAction.CLICK);
    private static final Set<ControlAction> SELECT = Set.of(ControlAction.SELECT,
            ControlAction.SET_VALUE, ControlAction.CLICK);

    private final String providerId;
    private final String targetModId;
    private final String adapterVersion;
    private final String compiledApiVersion;

    EidolonRepraisedControlProvider(String providerId, String targetModId, String adapterVersion,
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
            return blockEntity instanceof CrucibleTileEntity
                    || blockEntity instanceof BrazierTileEntity
                    || blockEntity instanceof CenserTileEntity
                    || blockEntity instanceof GobletTileEntity
                    || blockEntity instanceof EffigyTileEntity
                    || blockEntity instanceof NecroticFocusTileEntity
                    || blockEntity instanceof SoulEnchanterTileEntity;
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
            if (blockEntity instanceof CrucibleTileEntity crucible) {
                describeCrucible(controls, crucible);
            } else if (blockEntity instanceof BrazierTileEntity brazier) {
                describeBurner(controls, brazier, "brazier", BRAZIER_STATUS, BRAZIER_START,
                        BRAZIER_EXTINGUISH);
            } else if (blockEntity instanceof CenserTileEntity censer) {
                describeCenser(controls, censer);
            } else if (blockEntity instanceof GobletTileEntity goblet) {
                describeGoblet(controls, goblet);
            } else if (blockEntity instanceof EffigyTileEntity effigy) {
                describeEffigy(controls, effigy);
            } else if (blockEntity instanceof NecroticFocusTileEntity focus) {
                describeFocus(controls, focus);
            } else if (blockEntity instanceof SoulEnchanterTileEntity) {
                controls.add(indicator(SOUL_ENCHANTER_STATUS, "Soul enchanter", meta(
                        "machine", "soul_enchanter",
                        "state", "gui_only",
                        "gui_unsupported", true,
                        "missing_api", "SoulEnchanterTileEntity has no server-side state or"
                                + " public action methods")));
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
            if (blockEntity instanceof CrucibleTileEntity crucible) {
                if (CRUCIBLE_STIR.equals(controlId)) {
                    return stirCrucible(context, crucible);
                }
                if (CRUCIBLE_FILL.equals(controlId)) {
                    return fillCrucible(crucible);
                }
            } else if (blockEntity instanceof BrazierTileEntity brazier) {
                if (BRAZIER_START.equals(controlId)) {
                    return startBurner(context, brazier, "brazier");
                }
                if (BRAZIER_EXTINGUISH.equals(controlId)) {
                    return extinguishBurner(brazier, "brazier");
                }
            } else if (blockEntity instanceof CenserTileEntity censer) {
                if (CENSER_START.equals(controlId)) {
                    return startBurner(context, censer, "censer");
                }
                if (CENSER_EXTINGUISH.equals(controlId)) {
                    return extinguishBurner(censer, "censer");
                }
            } else if (blockEntity instanceof GobletTileEntity goblet) {
                if (GOBLET_TYPE.equals(controlId)) {
                    return setGobletType(goblet, arguments);
                }
            } else if (blockEntity instanceof EffigyTileEntity effigy) {
                if (EFFIGY_PRAY.equals(controlId)) {
                    return prayEffigy(effigy);
                }
            } else if (blockEntity instanceof NecroticFocusTileEntity focus) {
                if (FOCUS_TAKE.equals(controlId)) {
                    return takeFocus(focus);
                }
            }

            if (controlId.startsWith(PREFIX)) {
                return ControlResult.fail("GUI_UNSUPPORTED",
                        "Control '" + controlId + "' has no public server-side API in"
                                + " Eidolon: Repraised 0.5.0.9; use the in-game GUI or normal"
                                + " block interaction");
            }
            return ControlResult.fail(ControlCodes.CONTROL_NOT_FOUND,
                    "Unknown Eidolon control '" + controlId + "'");
        });
    }

    // ---------------------------------------------------------------- describe

    private void describeCrucible(List<ControlDescriptor> controls, CrucibleTileEntity crucible) {
        FluidStack fluid = crucible.tank.getFluid();
        List<CrucibleTileEntity.CrucibleStep> steps = crucible.getSteps();
        List<String> stepTexts = new ArrayList<>();
        if (steps != null) {
            for (CrucibleTileEntity.CrucibleStep step : steps) {
                List<String> contents = new ArrayList<>();
                if (step.getContents() != null) {
                    for (ItemStack stack : step.getContents()) {
                        contents.add(itemId(stack) + "x" + (stack == null ? 0 : stack.getCount()));
                    }
                }
                stepTexts.add(step.getStirs() + ":" + String.join("+", contents));
            }
        }
        controls.add(indicator(CRUCIBLE_STATUS, "Crucible", meta(
                "machine", "crucible",
                "has_water", crucible.hasWater,
                "fluid", fluid == null || fluid.isEmpty() ? "empty"
                        : BuiltInRegistries.FLUID.getKey(fluid.getFluid()).toString(),
                "fluid_amount", fluid == null ? 0 : fluid.getAmount(),
                "fluid_capacity", crucible.tank.getCapacity(),
                "stirs", crucible.getStirs(),
                "stir_ticks", crucible.getStirTicks(),
                "steps", steps == null ? 0 : steps.size(),
                "step_plan", String.join("|", stepTexts))));
        for (int i = 0; i < crucible.getContainerSize(); i++) {
            ItemStack stack = crucible.getItem(i);
            controls.add(indicator(CRUCIBLE_ITEM + "." + i, "Crucible slot " + i,
                    slotMeta(i, "content", stack)));
        }
        controls.add(new ControlDescriptor(CRUCIBLE_STIR, "Stir crucible",
                ControlKind.BUTTON, CLICK, true, false,
                meta("value", false,
                        "tooltip", "Calls the public stir(pos) once")));
        controls.add(new ControlDescriptor(CRUCIBLE_FILL, "Fill with water",
                ControlKind.BUTTON, CLICK,
                fluid == null || fluid.getAmount() < 1000, true,
                meta("value", false,
                        "tooltip", "Calls the public fill(): requests 1000 mB of water")));
    }

    private void describeBurner(List<ControlDescriptor> controls, IBurner burner, String machine,
                                String statusId, String startId, String extinguishId) {
        boolean canStart = burner.canStartBurning();
        controls.add(indicator(statusId, "Ritual " + machine, meta(
                "machine", machine,
                "can_start", canStart,
                "ritual_start_api", "IBurner.startBurning(player, level, pos)",
                "ritual_state_api", "none (burning flag is package-private)")));
        controls.add(new ControlDescriptor(startId, "Start " + machine,
                ControlKind.BUTTON, CLICK, canStart, true,
                meta("value", false, "enabled", canStart,
                        "tooltip", "Calls startBurning(player, level, pos); the focus item must"
                                + " be held in the main hand")));
        controls.add(new ControlDescriptor(extinguishId, "Extinguish " + machine,
                ControlKind.BUTTON, CLICK, true, true,
                meta("value", false,
                        "tooltip", "Calls extinguish(); any unfinished ritual is lost")));
    }

    private void describeCenser(List<ControlDescriptor> controls, CenserTileEntity censer) {
        ItemStack stack = censer.getStack();
        boolean canStart = censer.canStartBurning();
        String incense = censer.incense() == null ? "none"
                : censer.incense().getClass().getSimpleName();
        controls.add(indicator(CENSER_STATUS, "Censer", meta(
                "machine", "censer",
                "item", itemId(stack),
                "can_start", canStart,
                "incense", incense,
                "ritual_start_api", "IBurner.startBurning(player, level, pos)",
                "ritual_state_api", "none (burning flag is package-private)")));
        controls.add(new ControlDescriptor(CENSER_START, "Start censer",
                ControlKind.BUTTON, CLICK, canStart, true,
                meta("value", false, "enabled", canStart,
                        "tooltip", "Calls startBurning(player, level, pos) after inserting the"
                                + " incense item")));
        controls.add(new ControlDescriptor(CENSER_EXTINGUISH, "Extinguish censer",
                ControlKind.BUTTON, CLICK, true, true,
                meta("value", false, "tooltip", "Calls extinguish()")));
    }

    private void describeGoblet(List<ControlDescriptor> controls, GobletTileEntity goblet) {
        EntityType<?> type = goblet.getEntityType();
        String id = type == null ? "none"
                : BuiltInRegistries.ENTITY_TYPE.getKey(type).toString();
        controls.add(indicator(GOBLET_STATUS, "Goblet", meta(
                "machine", "goblet",
                "entity_type", id)));
        controls.add(new ControlDescriptor(GOBLET_TYPE, "Goblet entity type",
                ControlKind.TEXT_FIELD, Set.of(ControlAction.SET_VALUE, ControlAction.SUBMIT),
                true, false,
                meta("value", id,
                        "tooltip", "Calls setEntityType(); value is an entity-type registry id")));
    }

    private void describeEffigy(List<ControlDescriptor> controls, EffigyTileEntity effigy) {
        boolean ready = effigy.ready();
        controls.add(indicator(EFFIGY_STATUS, "Effigy", meta(
                "machine", "effigy",
                "ready", ready)));
        controls.add(new ControlDescriptor(EFFIGY_PRAY, "Pray at effigy",
                ControlKind.BUTTON, CLICK, ready, true,
                meta("value", false, "enabled", ready,
                        "tooltip", "Calls the public pray()")));
    }

    private void describeFocus(List<ControlDescriptor> controls, NecroticFocusTileEntity focus) {
        ItemStack stack = focus.getStack();
        controls.add(indicator(FOCUS_STATUS, "Necrotic focus", meta(
                "machine", "necrotic_focus",
                "item", itemId(stack),
                "provider_api", "IRitualItemFocus.provide()/take()")));
        controls.add(new ControlDescriptor(FOCUS_TAKE, "Take focus item",
                ControlKind.BUTTON, CLICK, !stack.isEmpty(), true,
                meta("value", false, "enabled", !stack.isEmpty(),
                        "tooltip", "Calls the public take(); the item is removed")));
    }

    // ---------------------------------------------------------------- invoke

    private ControlResult stirCrucible(MachineContext context, CrucibleTileEntity crucible) {
        BlockPos pos = new BlockPos(context.x(), context.y(), context.z());
        crucible.stir(pos);
        crucible.setChanged();
        return ControlResult.ok("crucible stirred", data(
                "stirs", crucible.getStirs(),
                "stir_ticks", crucible.getStirTicks()));
    }

    private ControlResult fillCrucible(CrucibleTileEntity crucible) {
        crucible.fill();
        crucible.setChanged();
        FluidStack fluid = crucible.tank.getFluid();
        return ControlResult.ok("crucible fill requested", data(
                "fluid", fluid == null || fluid.isEmpty() ? "empty"
                        : BuiltInRegistries.FLUID.getKey(fluid.getFluid()).toString(),
                "fluid_amount", fluid == null ? 0 : fluid.getAmount()));
    }

    private ControlResult startBurner(MachineContext context, IBurner burner, String machine) {
        if (!burner.canStartBurning()) {
            return ControlResult.fail("CANNOT_START",
                    "The " + machine + " cannot start: insert the required item or focus first");
        }
        ServerLevel level = context.level(ServerLevel.class);
        ServerPlayer player = player(context);
        if (level == null || player == null) {
            return ControlResult.fail("NO_ACTOR", "AI player or server level is unavailable");
        }
        BlockPos pos = new BlockPos(context.x(), context.y(), context.z());
        burner.startBurning(player, level, pos);
        markChanged(context);
        return ControlResult.ok(machine + " start requested", data(
                "machine", machine,
                "can_start_after", burner.canStartBurning()));
    }

    private ControlResult extinguishBurner(IBurner burner, String machine) {
        burner.extinguish();
        return ControlResult.ok(machine + " extinguished", data("machine", machine));
    }

    private ControlResult setGobletType(GobletTileEntity goblet, Map<String, Object> arguments) {
        String text = firstString(arguments, "value", "text", "entity_type", "type");
        if (text == null || text.isBlank()) {
            return ControlResult.fail(ControlCodes.INVALID_ARGS,
                    "An entity-type registry id is required");
        }
        ResourceLocation id = ResourceLocation.tryParse(text.trim().toLowerCase(Locale.ROOT));
        if (id == null || !BuiltInRegistries.ENTITY_TYPE.containsKey(id)) {
            return ControlResult.fail(ControlCodes.INVALID_ARGS,
                    "Unknown entity type '" + text + "'");
        }
        EntityType<?> type = BuiltInRegistries.ENTITY_TYPE.get(id);
        goblet.setEntityType(type);
        goblet.setChanged();
        return ControlResult.ok("goblet entity type -> " + id, data("entity_type", id.toString()));
    }

    private ControlResult prayEffigy(EffigyTileEntity effigy) {
        if (!effigy.ready()) {
            return ControlResult.fail("NOT_READY", "The effigy is not ready yet");
        }
        effigy.pray();
        effigy.setChanged();
        return ControlResult.ok("effigy prayer accepted", data("ready_after", effigy.ready()));
    }

    private ControlResult takeFocus(NecroticFocusTileEntity focus) {
        if (focus.getStack().isEmpty()) {
            return ControlResult.fail("EMPTY", "The focus holds no item");
        }
        focus.take();
        focus.setChanged();
        return ControlResult.ok("focus item taken", data("empty_after", focus.getStack().isEmpty()));
    }

    // ---------------------------------------------------------------- helpers

    private void markChanged(MachineContext context) {
        BlockEntity blockEntity = context.blockEntity(BlockEntity.class);
        if (blockEntity != null) {
            blockEntity.setChanged();
        }
    }

    private ServerPlayer player(MachineContext context) {
        ServerLevel level = context == null ? null : context.level(ServerLevel.class);
        return level == null ? null : ServerGuard.actor(context, level);
    }

    private static boolean isIndicator(String controlId) {
        return controlId.endsWith(".status") || controlId.startsWith(CRUCIBLE_ITEM + ".");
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
