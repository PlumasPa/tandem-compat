package com.tandem.compat.justdirethings.forge.mc1_20_1;

import com.direwolf20.justdirethings.common.blockentities.basebe.AreaAffectingBE;
import com.direwolf20.justdirethings.common.blockentities.basebe.BaseMachineBE;
import com.direwolf20.justdirethings.common.blockentities.basebe.FilterableBE;
import com.direwolf20.justdirethings.common.blockentities.basebe.RedstoneControlledBE;
import com.direwolf20.justdirethings.common.containers.handlers.FilterBasicHandler;
import com.direwolf20.justdirethings.util.MiscHelpers.RedstoneMode;
import com.direwolf20.justdirethings.util.interfacehelpers.AreaAffectingData;
import com.direwolf20.justdirethings.util.interfacehelpers.FilterData;
import com.direwolf20.justdirethings.util.interfacehelpers.RedstoneControlData;
import com.tandem.api.ControlAction;
import com.tandem.api.ControlDescriptor;
import com.tandem.api.ControlKind;
import com.tandem.api.ControlResult;
import com.tandem.api.MachineContext;
import com.tandem.api.MachineControlProvider;
import net.minecraft.core.Direction;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.entity.BlockEntity;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;

/**
 * Tandem controls for Just Dire Things (1.x, Forge 1.20.1).
 *
 * <p>The interface-based machine hierarchy exposes all of these as public server-side state:</p>
 * <ul>
 *   <li>{@link BaseMachineBE} &mdash; {@code tick_speed} and {@code direction} for every
 *       machine;</li>
 *   <li>{@link AreaAffectingBE} &mdash; {@code area.radius_x/y/z} and
 *       {@code area.offset_x/y/z};</li>
 *   <li>{@link RedstoneControlledBE} &mdash; {@code redstone} mode;</li>
 *   <li>{@link FilterableBE} &mdash; {@code filter.allowlist}, {@code filter.compare_nbt} and the
 *       nine filter slots (item id).</li>
 * </ul>
 *
 * <p>No GUI is clicked, no packet is forged and no NBT is written.</p>
 */
final class JustDireThingsControlProvider implements MachineControlProvider {
    private static final String PREFIX = "justdirethings.";
    private static final String TICK_SPEED = PREFIX + "tick_speed";
    private static final String DIRECTION = PREFIX + "direction";
    private static final String REDSTONE = PREFIX + "redstone";
    private static final String ALLOWLIST = PREFIX + "filter.allowlist";
    private static final String COMPARE_NBT = PREFIX + "filter.compare_nbt";
    private static final String AREA_PREFIX = PREFIX + "area.";
    private static final String FILTER_PREFIX = PREFIX + "filter.slot.";

    private static final Set<ControlAction> TOGGLE_ACTIONS =
            Set.of(ControlAction.CLICK, ControlAction.SET_VALUE, ControlAction.SELECT);
    private static final Set<ControlAction> SELECT_ACTIONS =
            Set.of(ControlAction.SET_VALUE, ControlAction.SELECT, ControlAction.SUBMIT);
    private static final Set<ControlAction> NUMBER_ACTIONS =
            Set.of(ControlAction.SET_VALUE, ControlAction.INCREMENT, ControlAction.DECREMENT);

    private final String providerId;
    private final String targetModId;
    private final String adapterVersion;
    private final String compiledApiVersion;

    JustDireThingsControlProvider(String providerId, String targetModId, String adapterVersion,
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
        return context != null
                && context.blockEntity(BlockEntity.class) instanceof BaseMachineBE;
    }

    @Override
    public List<ControlDescriptor> describe(MachineContext context) {
        BlockEntity blockEntity = context == null ? null : context.blockEntity(BlockEntity.class);
        if (!(blockEntity instanceof BaseMachineBE machine)) {
            return List.of();
        }
        List<ControlDescriptor> controls = new ArrayList<>();

        Map<String, String> tickSpeed = new LinkedHashMap<>();
        tickSpeed.put("value", Integer.toString(machine.getTickSpeed()));
        tickSpeed.put("min", "1");
        tickSpeed.put("max", "1200");
        controls.add(new ControlDescriptor(TICK_SPEED, "Machine tick speed",
                ControlKind.SLIDER, NUMBER_ACTIONS, true, false, tickSpeed));

        Map<String, String> direction = new LinkedHashMap<>();
        direction.put("value", Integer.toString(machine.getDirection()));
        direction.put("options", directionOptions());
        controls.add(new ControlDescriptor(DIRECTION, "Machine facing",
                ControlKind.DROPDOWN, SELECT_ACTIONS, true, false, direction));

        if (blockEntity instanceof AreaAffectingBE area) {
            AreaAffectingData data = area.getAreaAffectingData();
            if (data != null) {
                addAxis(controls, "radius_x", data.xRadius, 0.0D, 5.0D, true);
                addAxis(controls, "radius_y", data.yRadius, 0.0D, 5.0D, true);
                addAxis(controls, "radius_z", data.zRadius, 0.0D, 5.0D, true);
                addAxis(controls, "offset_x", data.xOffset, -9.0D, 9.0D, false);
                addAxis(controls, "offset_y", data.yOffset, -9.0D, 9.0D, false);
                addAxis(controls, "offset_z", data.zOffset, -9.0D, 9.0D, false);
            }
        }

        if (blockEntity instanceof RedstoneControlledBE redstone) {
            RedstoneControlData data = redstone.getRedstoneControlData();
            if (data != null && data.redstoneMode != null) {
                Map<String, String> metadata = new LinkedHashMap<>();
                metadata.put("value", data.redstoneMode.name());
                metadata.put("options", redstoneOptions());
                controls.add(new ControlDescriptor(REDSTONE, "Redstone mode",
                        ControlKind.DROPDOWN, SELECT_ACTIONS, true, false, metadata));
            }
        }

        if (blockEntity instanceof FilterableBE filterable) {
            FilterData data = filterable.getFilterData();
            if (data != null) {
                Map<String, String> allowlist = new LinkedHashMap<>();
                allowlist.put("value", Boolean.toString(data.allowlist));
                allowlist.put("options", "true,false");
                controls.add(new ControlDescriptor(ALLOWLIST, "Filter is allowlist",
                        ControlKind.TOGGLE, TOGGLE_ACTIONS, true, false, allowlist));

                Map<String, String> compareNbt = new LinkedHashMap<>();
                compareNbt.put("value", Boolean.toString(data.compareNBT));
                compareNbt.put("options", "true,false");
                controls.add(new ControlDescriptor(COMPARE_NBT, "Filter compares NBT",
                        ControlKind.TOGGLE, TOGGLE_ACTIONS, true, false, compareNbt));

                FilterBasicHandler handler = filterable.getFilterHandler();
                if (handler != null) {
                    int slots = Math.max(0, handler.getSlots());
                    for (int index = 0; index < slots; index++) {
                        ItemStack current = handler.getStackInSlot(index);
                        Map<String, String> metadata = new LinkedHashMap<>();
                        metadata.put("value", current == null || current.isEmpty()
                                ? "" : BuiltInRegistries.ITEM.getKey(current.getItem()).toString());
                        metadata.put("options", "item_id");
                        metadata.put("action", "set|clear");
                        metadata.put("index", Integer.toString(index));
                        metadata.put("size", Integer.toString(slots));
                        controls.add(new ControlDescriptor(FILTER_PREFIX + index,
                                "Filter slot " + index, ControlKind.TEXT_FIELD,
                                Set.of(ControlAction.SET_VALUE, ControlAction.SUBMIT,
                                        ControlAction.CUSTOM),
                                true, false, metadata));
                    }
                }
            }
        }
        return List.copyOf(controls);
    }

    private static void addAxis(List<ControlDescriptor> controls, String axis, double value,
                                double min, double max, boolean decimal) {
        Map<String, String> metadata = new LinkedHashMap<>();
        metadata.put("value", decimal
                ? String.format(Locale.ROOT, "%.2f", value) : Integer.toString((int) value));
        metadata.put("min", decimal
                ? String.format(Locale.ROOT, "%.1f", min) : Integer.toString((int) min));
        metadata.put("max", decimal
                ? String.format(Locale.ROOT, "%.1f", max) : Integer.toString((int) max));
        metadata.put("axis", axis);
        controls.add(new ControlDescriptor(AREA_PREFIX + axis,
                "Area " + axis.replace('_', ' '), ControlKind.SLIDER,
                NUMBER_ACTIONS, true, false, metadata));
    }

    @Override
    public ControlResult invoke(MachineContext context, String controlId, ControlAction action,
                                Map<String, Object> arguments) {
        ControlResult guard = ServerGuard.verify(context);
        if (guard != null) {
            return guard;
        }
        BlockEntity blockEntity = context.blockEntity(BlockEntity.class);
        if (!(blockEntity instanceof BaseMachineBE machine)) {
            return ControlResult.fail("JDT_NO_MACHINE",
                    "Block entity is not a Just Dire Things machine");
        }
        Map<String, Object> args = arguments == null ? Map.of() : arguments;
        try {
            if (TICK_SPEED.equals(controlId)) {
                Integer value = intValue(args, machine.getTickSpeed());
                if (value == null || value < 1 || value > 1200) {
                    return ControlResult.fail("BAD_VALUE", "Tick speed must be 1..1200");
                }
                machine.setTickSpeed(value);
                machine.markDirtyClient();
                return ok(controlId, value, "tick speed -> " + value);
            }
            if (DIRECTION.equals(controlId)) {
                Integer value = intValue(args, machine.getDirection());
                if (value == null || value < 0 || value >= Direction.values().length) {
                    return ControlResult.fail("BAD_VALUE",
                            "Facing must be 0.." + (Direction.values().length - 1));
                }
                machine.setDirection(value);
                machine.markDirtyClient();
                return ok(controlId, Direction.values()[value].getName(),
                        "facing -> " + Direction.values()[value].getName());
            }
            if (controlId.startsWith(AREA_PREFIX)) {
                return invokeArea(machine, controlId, args);
            }
            if (REDSTONE.equals(controlId)) {
                if (!(blockEntity instanceof RedstoneControlledBE redstone)) {
                    return ControlResult.fail("JDT_NO_REDSTONE",
                            "This machine has no redstone control");
                }
                RedstoneControlData data = redstone.getRedstoneControlData();
                RedstoneMode mode = parseMode(firstString(args, "value", "text", "mode"));
                if (data == null || mode == null) {
                    return ControlResult.fail("BAD_VALUE",
                            "Redstone mode must be one of " + redstoneOptions());
                }
                data.redstoneMode = mode;
                machine.markDirtyClient();
                return ok(controlId, mode.name(), "redstone -> " + mode.name());
            }
            if (ALLOWLIST.equals(controlId) || COMPARE_NBT.equals(controlId)) {
                if (!(blockEntity instanceof FilterableBE filterable)) {
                    return ControlResult.fail("JDT_NO_FILTER",
                            "This machine has no filter");
                }
                FilterData data = filterable.getFilterData();
                if (data == null) {
                    return ControlResult.fail("JDT_NO_FILTER", "This machine has no filter data");
                }
                boolean current = ALLOWLIST.equals(controlId) ? data.allowlist : data.compareNBT;
                Boolean desired = desiredBoolean(args, current);
                if (desired == null) {
                    return ControlResult.fail("BAD_VALUE", "Expected true/false");
                }
                if (ALLOWLIST.equals(controlId)) {
                    data.allowlist = desired;
                } else {
                    data.compareNBT = desired;
                }
                machine.markDirtyClient();
                return ok(controlId, desired, controlId + " -> " + desired);
            }
            if (controlId.startsWith(FILTER_PREFIX)) {
                return invokeFilter(machine, controlId, args);
            }
        } catch (RuntimeException error) {
            return ControlResult.fail("JDT_ERROR", error.getClass().getSimpleName()
                    + (error.getMessage() == null ? "" : ": " + error.getMessage()));
        }
        return ControlResult.fail("UNKNOWN_CONTROL",
                "Unknown Just Dire Things control '" + controlId + "'");
    }

    private static ControlResult invokeArea(BaseMachineBE machine, String controlId,
                                            Map<String, Object> args) {
        if (!(machine instanceof AreaAffectingBE area)) {
            return ControlResult.fail("JDT_NO_AREA", "This machine has no area settings");
        }
        AreaAffectingData data = area.getAreaAffectingData();
        if (data == null) {
            return ControlResult.fail("JDT_NO_AREA", "This machine has no area data");
        }
        String axis = controlId.substring(AREA_PREFIX.length());
        double xRadius = data.xRadius;
        double yRadius = data.yRadius;
        double zRadius = data.zRadius;
        int xOffset = data.xOffset;
        int yOffset = data.yOffset;
        int zOffset = data.zOffset;
        String text = firstString(args, "value", "text", "amount");
        if (text == null || text.isBlank()) {
            return ControlResult.fail("BAD_VALUE", "A numeric value is required for " + axis);
        }
        try {
            switch (axis) {
                case "radius_x" -> xRadius = clamp(Double.parseDouble(text.trim()), 0.0D, 5.0D);
                case "radius_y" -> yRadius = clamp(Double.parseDouble(text.trim()), 0.0D, 5.0D);
                case "radius_z" -> zRadius = clamp(Double.parseDouble(text.trim()), 0.0D, 5.0D);
                case "offset_x" -> xOffset = (int) clamp(Double.parseDouble(text.trim()), -9.0D, 9.0D);
                case "offset_y" -> yOffset = (int) clamp(Double.parseDouble(text.trim()), -9.0D, 9.0D);
                case "offset_z" -> zOffset = (int) clamp(Double.parseDouble(text.trim()), -9.0D, 9.0D);
                default -> {
                    return ControlResult.fail("UNKNOWN_CONTROL",
                            "Unknown area control '" + controlId + "'");
                }
            }
        } catch (NumberFormatException error) {
            return ControlResult.fail("BAD_VALUE", "Expected a number for " + axis);
        }
        area.setAreaSettings(xRadius, yRadius, zRadius, xOffset, yOffset, zOffset,
                data.renderArea);
        machine.markDirtyClient();
        Map<String, Object> result = new LinkedHashMap<>();
        result.put("control", controlId);
        result.put("axis", axis);
        result.put("value", text.trim());
        return ControlResult.ok("area " + axis + " -> " + text.trim(), result);
    }

    private static ControlResult invokeFilter(BaseMachineBE machine, String controlId,
                                              Map<String, Object> args) {
        if (!(machine instanceof FilterableBE filterable)) {
            return ControlResult.fail("JDT_NO_FILTER", "This machine has no filter");
        }
        FilterBasicHandler handler = filterable.getFilterHandler();
        if (handler == null) {
            return ControlResult.fail("JDT_NO_FILTER", "This machine has no filter slots");
        }
        int index;
        try {
            index = Integer.parseInt(controlId.substring(FILTER_PREFIX.length()));
        } catch (NumberFormatException error) {
            return ControlResult.fail("UNKNOWN_CONTROL", "Malformed filter slot");
        }
        if (index < 0 || index >= handler.getSlots()) {
            return ControlResult.fail("NO_SUCH_FILTER", "Filter slot " + index + " does not exist");
        }
        String text = firstString(args, "value", "text", "item", "id", "filter");
        if (text == null || text.isBlank() || isClear(firstString(args, "action", "operation"))) {
            handler.setStackInSlot(index, ItemStack.EMPTY);
            machine.markDirtyClient();
            return ok(controlId, "", "filter " + index + " cleared");
        }
        ResourceLocation id = ResourceLocation.tryParse(text.trim());
        if (id == null) {
            return ControlResult.fail("BAD_VALUE", "Invalid item id '" + text + "'");
        }
        Item item = BuiltInRegistries.ITEM.get(id);
        if (item == null || item == Items.AIR) {
            return ControlResult.fail("BAD_VALUE", "Unknown item id '" + text + "'");
        }
        handler.setStackInSlot(index, new ItemStack(item));
        machine.markDirtyClient();
        return ok(controlId, id.toString(), "filter " + index + " -> " + id);
    }

    private static ControlResult ok(String controlId, Object value, String message) {
        Map<String, Object> data = new LinkedHashMap<>();
        data.put("control", controlId);
        data.put("value", value);
        return ControlResult.ok(message, data);
    }

    private static double clamp(double value, double min, double max) {
        return Math.max(min, Math.min(max, value));
    }

    private static String directionOptions() {
        StringBuilder joined = new StringBuilder();
        Direction[] values = Direction.values();
        for (int i = 0; i < values.length; i++) {
            if (joined.length() > 0) {
                joined.append(',');
            }
            joined.append(i).append(':').append(values[i].getName());
        }
        return joined.toString();
    }

    private static String redstoneOptions() {
        StringBuilder joined = new StringBuilder();
        for (RedstoneMode mode : RedstoneMode.values()) {
            if (joined.length() > 0) {
                joined.append(',');
            }
            joined.append(mode.name());
        }
        return joined.toString();
    }

    private static RedstoneMode parseMode(String text) {
        if (text == null || text.isBlank()) {
            return null;
        }
        String normalized = text.trim().toUpperCase(Locale.ROOT);
        int colon = normalized.indexOf(':');
        if (colon >= 0) {
            normalized = normalized.substring(0, colon);
        }
        for (RedstoneMode mode : RedstoneMode.values()) {
            if (mode.name().equals(normalized)) {
                return mode;
            }
        }
        return null;
    }

    private static boolean isClear(String operation) {
        if (operation == null) {
            return false;
        }
        String op = operation.trim().toLowerCase(Locale.ROOT);
        return "clear".equals(op) || "remove".equals(op) || "reset".equals(op)
                || "empty".equals(op);
    }

    private static String firstString(Map<String, Object> args, String... keys) {
        for (String key : keys) {
            Object value = args.get(key);
            if (value != null) {
                return String.valueOf(value);
            }
        }
        return null;
    }

    private static Integer intValue(Map<String, Object> args, int current) {
        String text = firstString(args, "value", "text", "amount", "speed", "count");
        if (text == null || text.isBlank()) {
            return current;
        }
        int colon = text.indexOf(':');
        String numeric = colon >= 0 ? text.substring(0, colon) : text;
        try {
            return Integer.parseInt(numeric.trim());
        } catch (NumberFormatException error) {
            return null;
        }
    }

    private static Boolean desiredBoolean(Map<String, Object> args, boolean current) {
        String text = firstString(args, "value", "text", "enabled", "state");
        if (text == null || text.isBlank()) {
            return !current;
        }
        String value = text.trim().toLowerCase(Locale.ROOT);
        if ("true".equals(value) || "on".equals(value) || "yes".equals(value)
                || "1".equals(value)) {
            return Boolean.TRUE;
        }
        if ("false".equals(value) || "off".equals(value) || "no".equals(value)
                || "0".equals(value)) {
            return Boolean.FALSE;
        }
        return null;
    }
}
