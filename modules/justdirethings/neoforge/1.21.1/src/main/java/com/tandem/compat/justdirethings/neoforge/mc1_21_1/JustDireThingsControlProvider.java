package com.tandem.compat.justdirethings.neoforge.mc1_21_1;

import com.direwolf20.justdirethings.common.blockentities.BlockBreakerT1BE;
import com.direwolf20.justdirethings.common.blockentities.basebe.AreaAffectingBE;
import com.direwolf20.justdirethings.common.blockentities.basebe.BaseMachineBE;
import com.direwolf20.justdirethings.common.blockentities.basebe.FilterableBE;
import com.direwolf20.justdirethings.common.blockentities.basebe.PoweredMachineBE;
import com.direwolf20.justdirethings.common.blockentities.basebe.RedstoneControlledBE;
import com.direwolf20.justdirethings.common.containers.handlers.FilterBasicHandler;
import com.direwolf20.justdirethings.setup.Config;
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
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;

/**
 * Tandem controls for Just Dire Things machines (1.5.x, NeoForge 1.21.1).
 *
 * <p>All values come from public machine interfaces: {@link RedstoneControlledBE} for the
 * redstone mode, {@link BaseMachineBE#getTickSpeed()} for the tick speed,
 * {@link AreaAffectingBE} for the working area, {@link FilterableBE} for the ghost item filter and
 * {@link PoweredMachineBE} for the energy buffer. {@link AreaAffectingBE#setAreaSettings} performs
 * the same clamping and dirty/sync notification as the GUI. No NBT is read or written.</p>
 */
final class JustDireThingsControlProvider implements MachineControlProvider {
    private static final String PREFIX = "justdirethings.";
    private static final String STATUS = PREFIX + "status";
    private static final String ENERGY = PREFIX + "energy";
    private static final String REDSTONE = PREFIX + "redstone";
    private static final String TICK_SPEED = PREFIX + "tick_speed";
    private static final String FILTER_PREFIX = PREFIX + "filter.";
    private static final String AREA_PREFIX = PREFIX + "area.";
    private static final String BREAKER_SNEAKING = PREFIX + "breaker.sneaking";

    private static final Set<ControlAction> SET_ACTIONS =
            Set.of(ControlAction.SET_VALUE, ControlAction.SELECT);
    private static final Set<ControlAction> TOGGLE_ACTIONS =
            Set.of(ControlAction.CLICK, ControlAction.SET_VALUE, ControlAction.SELECT);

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
        return context != null && context.blockEntity(BaseMachineBE.class) != null;
    }

    @Override
    public List<ControlDescriptor> describe(MachineContext context) {
        BaseMachineBE machine = context == null ? null : context.blockEntity(BaseMachineBE.class);
        if (machine == null) {
            return List.of();
        }
        List<ControlDescriptor> controls = new ArrayList<>();
        controls.add(statusControl(machine));
        controls.add(tickSpeedControl(machine));

        if (machine instanceof RedstoneControlledBE redstone) {
            controls.add(redstoneControl(redstone));
        }
        if (machine instanceof PoweredMachineBE powered) {
            controls.add(energyControl(powered));
        }
        if (machine instanceof AreaAffectingBE area) {
            controls.addAll(areaControls(area));
        }
        if (machine instanceof FilterableBE filter) {
            controls.addAll(filterControls(filter));
        }
        if (machine instanceof BlockBreakerT1BE breaker) {
            Map<String, String> metadata = new LinkedHashMap<>();
            metadata.put("value", Boolean.toString(breaker.sneaking));
            metadata.put("options", "true,false");
            controls.add(new ControlDescriptor(BREAKER_SNEAKING, "Break while sneaking",
                    ControlKind.TOGGLE, TOGGLE_ACTIONS, true, false, metadata));
        }
        return List.copyOf(controls);
    }

    @Override
    public ControlResult invoke(MachineContext context, String controlId, ControlAction action,
                                Map<String, Object> arguments) {
        ControlResult guard = ServerGuard.verify(context);
        if (guard != null) {
            return guard;
        }
        BaseMachineBE machine = context.blockEntity(BaseMachineBE.class);
        if (machine == null) {
            return ControlResult.fail("JUSTDIRETHINGS_NOT_A_MACHINE",
                    "Block entity is not a Just Dire Things machine");
        }
        Map<String, Object> args = arguments == null ? Map.of() : arguments;
        try {
            if (STATUS.equals(controlId) || ENERGY.equals(controlId)) {
                return ControlResult.fail("READ_ONLY", "Control '" + controlId + "' is read-only");
            }
            if (TICK_SPEED.equals(controlId)) {
                return invokeTickSpeed(machine, args);
            }
            if (REDSTONE.equals(controlId)) {
                return invokeRedstone(machine, args);
            }
            if (controlId.startsWith(AREA_PREFIX)) {
                return invokeArea(machine, controlId, args);
            }
            if (controlId.startsWith(FILTER_PREFIX)) {
                return invokeFilter(machine, controlId, args);
            }
            if (BREAKER_SNEAKING.equals(controlId)) {
                if (!(machine instanceof BlockBreakerT1BE breaker)) {
                    return ControlResult.fail("JUSTDIRETHINGS_NOT_BREAKER",
                            "Machine is not a block breaker");
                }
                Boolean desired = desiredBoolean(args, breaker.sneaking);
                if (desired == null) {
                    return ControlResult.fail("BAD_VALUE", "Expected true/false");
                }
                breaker.sneaking = desired;
                breaker.setBreakerSettings(desired);
                return ok(controlId, "break while sneaking", desired);
            }
        } catch (RuntimeException error) {
            return ControlResult.fail("JUSTDIRETHINGS_ERROR",
                    error.getClass().getSimpleName()
                            + (error.getMessage() == null ? "" : ": " + error.getMessage()));
        }
        return ControlResult.fail("UNKNOWN_CONTROL",
                "Unknown Just Dire Things control '" + controlId + "'");
    }

    private ControlResult invokeTickSpeed(BaseMachineBE machine, Map<String, Object> args) {
        Integer value = intArg(args);
        if (value == null) {
            return ControlResult.fail("BAD_VALUE", "Expected an integer tick speed");
        }
        int minimum = Config.MINIMUM_MACHINE_TICK_SPEED.get();
        int clamped = Math.max(minimum, Math.min(1200, value));
        machine.setTickSpeed(clamped);
        machine.setChanged();
        Map<String, Object> data = new LinkedHashMap<>();
        data.put("control", TICK_SPEED);
        data.put("value", clamped);
        return ControlResult.ok("tick speed -> " + clamped, data);
    }

    private ControlResult invokeRedstone(BaseMachineBE machine, Map<String, Object> args) {
        if (!(machine instanceof RedstoneControlledBE controlled)) {
            return ControlResult.fail("JUSTDIRETHINGS_NO_REDSTONE",
                    "Machine has no redstone control");
        }
        String text = firstString(args, "value", "text", "mode");
        RedstoneMode desired = parseRedstoneMode(text);
        if (desired == null) {
            return ControlResult.fail("BAD_VALUE", "Expected ignored/low/high/pulse");
        }
        controlled.setRedstoneSettings(desired.ordinal());
        Map<String, Object> data = new LinkedHashMap<>();
        data.put("control", REDSTONE);
        data.put("value", redstoneName(desired));
        return ControlResult.ok("redstone -> " + redstoneName(desired), data);
    }

    private ControlResult invokeArea(BaseMachineBE machine, String controlId, Map<String, Object> args) {
        if (!(machine instanceof AreaAffectingBE area)) {
            return ControlResult.fail("JUSTDIRETHINGS_NO_AREA", "Machine has no area settings");
        }
        AreaAffectingData data = area.getAreaAffectingData();
        if (data == null) {
            return ControlResult.fail("JUSTDIRETHINGS_NO_AREA", "Machine has no area data");
        }
        double xr = data.xRadius;
        double yr = data.yRadius;
        double zr = data.zRadius;
        int xo = data.xOffset;
        int yo = data.yOffset;
        int zo = data.zOffset;
        boolean render = data.renderArea;

        String field = controlId.substring(AREA_PREFIX.length());
        switch (field) {
            case "radius.x" -> xr = requiredDouble(args);
            case "radius.y" -> yr = requiredDouble(args);
            case "radius.z" -> zr = requiredDouble(args);
            case "offset.x" -> xo = requiredInt(args);
            case "offset.y" -> yo = requiredInt(args);
            case "offset.z" -> zo = requiredInt(args);
            case "render" -> {
                Boolean desired = desiredBoolean(args, render);
                if (desired == null) {
                    return ControlResult.fail("BAD_VALUE", "Expected true/false");
                }
                render = desired;
            }
            default -> {
                return ControlResult.fail("UNKNOWN_CONTROL",
                        "Unknown area control '" + controlId + "'");
            }
        }
        area.setAreaSettings(xr, yr, zr, xo, yo, zo, render);
        machine.setChanged();
        Map<String, Object> result = new LinkedHashMap<>();
        result.put("control", controlId);
        result.put("x_radius", xr);
        result.put("y_radius", yr);
        result.put("z_radius", zr);
        result.put("x_offset", xo);
        result.put("y_offset", yo);
        result.put("z_offset", zo);
        result.put("render", render);
        return ControlResult.ok("area updated", result);
    }

    private ControlResult invokeFilter(BaseMachineBE machine, String controlId,
                                       Map<String, Object> args) {
        if (!(machine instanceof FilterableBE filterable)) {
            return ControlResult.fail("JUSTDIRETHINGS_NO_FILTER", "Machine has no filter");
        }
        FilterData data = filterable.getFilterData();
        FilterBasicHandler handler = filterable.getFilterHandler();
        if (data == null || handler == null) {
            return ControlResult.fail("JUSTDIRETHINGS_NO_FILTER", "Machine has no filter data");
        }
        String field = controlId.substring(FILTER_PREFIX.length());
        if ("allowlist".equals(field)) {
            Boolean desired = desiredBoolean(args, data.allowlist);
            if (desired == null) {
                return ControlResult.fail("BAD_VALUE", "Expected true/false");
            }
            data.allowlist = desired;
            data.filterCache.clear();
            machine.markDirtyClient();
            return ok(controlId, "filter allowlist", desired);
        }
        if ("compare_nbt".equals(field)) {
            Boolean desired = desiredBoolean(args, data.compareNBT);
            if (desired == null) {
                return ControlResult.fail("BAD_VALUE", "Expected true/false");
            }
            data.compareNBT = desired;
            data.filterCache.clear();
            machine.markDirtyClient();
            return ok(controlId, "filter compare NBT", desired);
        }
        if (field.startsWith("slot.")) {
            int slot;
            try {
                slot = Integer.parseInt(field.substring("slot.".length()));
            } catch (NumberFormatException error) {
                return ControlResult.fail("UNKNOWN_CONTROL", "Malformed filter slot '" + field + "'");
            }
            if (slot < 0 || slot >= handler.getSlots()) {
                return ControlResult.fail("OUT_OF_RANGE",
                        "Filter slot " + slot + " is outside 0.." + (handler.getSlots() - 1));
            }
            String text = firstString(args, "item", "value", "text", "id");
            ItemStack stack = parseStack(text);
            if (stack == null) {
                return ControlResult.fail("BAD_VALUE", "Unknown item id '" + text + "'");
            }
            handler.setStackInSlot(slot, stack);
            data.filterCache.clear();
            machine.markDirtyClient();
            Map<String, Object> result = new LinkedHashMap<>();
            result.put("control", controlId);
            result.put("slot", slot);
            result.put("value", stack.isEmpty() ? ""
                    : BuiltInRegistries.ITEM.getKey(stack.getItem()).toString());
            return ControlResult.ok("filter slot " + slot + " updated", result);
        }
        return ControlResult.fail("UNKNOWN_CONTROL",
                "Unknown filter control '" + controlId + "'");
    }

    private static ControlResult ok(String controlId, String label, boolean value) {
        Map<String, Object> data = new LinkedHashMap<>();
        data.put("control", controlId);
        data.put("value", value);
        return ControlResult.ok(label + " -> " + value, data);
    }

    private static ControlDescriptor statusControl(BaseMachineBE machine) {
        Map<String, String> metadata = new LinkedHashMap<>();
        metadata.put("tick_speed", Integer.toString(machine.getTickSpeed()));
        metadata.put("direction", machine.getDirectionValue() == null
                ? "none" : machine.getDirectionValue().getName());
        if (machine instanceof RedstoneControlledBE redstone
                && redstone.getRedstoneControlData() != null) {
            metadata.put("redstone", redstoneName(redstone.getRedstoneControlData().redstoneMode));
        }
        if (machine instanceof PoweredMachineBE powered) {
            metadata.put("energy", Integer.toString(powered.getEnergyStored()));
            metadata.put("energy_capacity", Integer.toString(powered.getMaxEnergy()));
            metadata.put("energy_cost", Integer.toString(powered.getStandardEnergyCost()));
        }
        if (machine instanceof FilterableBE filter && filter.getFilterData() != null) {
            metadata.put("filter_allowlist", Boolean.toString(filter.getFilterData().allowlist));
            metadata.put("filter_compare_nbt", Boolean.toString(filter.getFilterData().compareNBT));
        }
        return new ControlDescriptor(STATUS, "Machine status", ControlKind.INDICATOR,
                Set.of(), true, false, metadata);
    }

    private static ControlDescriptor tickSpeedControl(BaseMachineBE machine) {
        Map<String, String> metadata = new LinkedHashMap<>();
        metadata.put("value", Integer.toString(machine.getTickSpeed()));
        metadata.put("min", Integer.toString(Config.MINIMUM_MACHINE_TICK_SPEED.get()));
        metadata.put("max", "1200");
        metadata.put("unit", "ticks");
        return new ControlDescriptor(TICK_SPEED, "Tick speed", ControlKind.SLIDER,
                SET_ACTIONS, true, false, metadata);
    }

    private static ControlDescriptor redstoneControl(RedstoneControlledBE controlled) {
        RedstoneControlData data = controlled.getRedstoneControlData();
        Map<String, String> metadata = new LinkedHashMap<>();
        metadata.put("value", redstoneName(data == null ? null : data.redstoneMode));
        metadata.put("options", "ignored,low,high,pulse");
        return new ControlDescriptor(REDSTONE, "Redstone mode", ControlKind.DROPDOWN,
                SET_ACTIONS, data != null, false, metadata);
    }

    private static ControlDescriptor energyControl(PoweredMachineBE powered) {
        Map<String, String> metadata = new LinkedHashMap<>();
        metadata.put("value", Integer.toString(powered.getEnergyStored()));
        metadata.put("capacity", Integer.toString(powered.getMaxEnergy()));
        metadata.put("cost", Integer.toString(powered.getStandardEnergyCost()));
        metadata.put("unit", "FE");
        return new ControlDescriptor(ENERGY, "Energy buffer", ControlKind.INDICATOR,
                Set.of(), true, false, metadata);
    }

    private static List<ControlDescriptor> areaControls(AreaAffectingBE area) {
        AreaAffectingData data = area.getAreaAffectingData();
        if (data == null) {
            return List.of();
        }
        List<ControlDescriptor> controls = new ArrayList<>();
        controls.add(numberControl(AREA_PREFIX + "radius.x", "Area radius X", data.xRadius, 0, 5));
        controls.add(numberControl(AREA_PREFIX + "radius.y", "Area radius Y", data.yRadius, 0, 5));
        controls.add(numberControl(AREA_PREFIX + "radius.z", "Area radius Z", data.zRadius, 0, 5));
        controls.add(numberControl(AREA_PREFIX + "offset.x", "Area offset X", data.xOffset, -9, 9));
        controls.add(numberControl(AREA_PREFIX + "offset.y", "Area offset Y", data.yOffset, -9, 9));
        controls.add(numberControl(AREA_PREFIX + "offset.z", "Area offset Z", data.zOffset, -9, 9));
        Map<String, String> metadata = new LinkedHashMap<>();
        metadata.put("value", Boolean.toString(data.renderArea));
        metadata.put("options", "true,false");
        controls.add(new ControlDescriptor(AREA_PREFIX + "render", "Show area",
                ControlKind.TOGGLE, TOGGLE_ACTIONS, true, false, metadata));
        return controls;
    }

    private static ControlDescriptor numberControl(String id, String label, double value,
                                                   double min, double max) {
        Map<String, String> metadata = new LinkedHashMap<>();
        metadata.put("value", formatNumber(value));
        metadata.put("min", formatNumber(min));
        metadata.put("max", formatNumber(max));
        return new ControlDescriptor(id, label, ControlKind.SLIDER, SET_ACTIONS, true, false,
                metadata);
    }

    private static List<ControlDescriptor> filterControls(FilterableBE filterable) {
        FilterData data = filterable.getFilterData();
        FilterBasicHandler handler = filterable.getFilterHandler();
        if (data == null || handler == null) {
            return List.of();
        }
        List<ControlDescriptor> controls = new ArrayList<>();
        Map<String, String> allowlist = new LinkedHashMap<>();
        allowlist.put("value", Boolean.toString(data.allowlist));
        allowlist.put("options", "true,false");
        controls.add(new ControlDescriptor(FILTER_PREFIX + "allowlist", "Filter allowlist",
                ControlKind.TOGGLE, TOGGLE_ACTIONS, true, false, allowlist));
        Map<String, String> compare = new LinkedHashMap<>();
        compare.put("value", Boolean.toString(data.compareNBT));
        compare.put("options", "true,false");
        controls.add(new ControlDescriptor(FILTER_PREFIX + "compare_nbt", "Filter compare NBT",
                ControlKind.TOGGLE, TOGGLE_ACTIONS, true, false, compare));
        for (int slot = 0; slot < handler.getSlots(); slot++) {
            ItemStack stack = handler.getStackInSlot(slot);
            Map<String, String> metadata = new LinkedHashMap<>();
            metadata.put("value", stack.isEmpty() ? ""
                    : BuiltInRegistries.ITEM.getKey(stack.getItem()).toString());
            metadata.put("slot", Integer.toString(slot));
            metadata.put("accepts", "item id, or empty to clear");
            controls.add(new ControlDescriptor(FILTER_PREFIX + "slot." + slot,
                    "Filter slot " + slot, ControlKind.TEXT_FIELD, Set.of(ControlAction.SET_VALUE),
                    true, false, metadata));
        }
        return controls;
    }

    private static RedstoneMode parseRedstoneMode(String text) {
        if (text == null) {
            return null;
        }
        for (RedstoneMode mode : RedstoneMode.values()) {
            if (mode.name().equalsIgnoreCase(text.trim())
                    || redstoneName(mode).equalsIgnoreCase(text.trim())) {
                return mode;
            }
        }
        return null;
    }

    private static String redstoneName(RedstoneMode mode) {
        return mode == null ? "ignored" : mode.name().toLowerCase(Locale.ROOT);
    }

    private static Integer intArg(Map<String, Object> args) {
        for (String key : List.of("value", "tick_speed", "ticks", "number")) {
            Object raw = args.get(key);
            if (raw instanceof Number number) {
                return number.intValue();
            }
            if (raw != null) {
                try {
                    return (int) Math.round(Double.parseDouble(String.valueOf(raw).trim()));
                } catch (NumberFormatException ignored) {
                    // try the next key
                }
            }
        }
        return null;
    }

    private static int requiredInt(Map<String, Object> args) {
        Integer value = intArg(args);
        return value == null ? 0 : value;
    }

    private static double requiredDouble(Map<String, Object> args) {
        for (String key : List.of("value", "amount", "number")) {
            Object raw = args.get(key);
            if (raw instanceof Number number) {
                return number.doubleValue();
            }
            if (raw != null) {
                try {
                    return Double.parseDouble(String.valueOf(raw).trim());
                } catch (NumberFormatException ignored) {
                    // try the next key
                }
            }
        }
        return 0.0D;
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
        if ("true".equals(text) || "on".equals(text) || "yes".equals(text) || "1".equals(text)
                || "enable".equals(text) || "enabled".equals(text)) {
            return true;
        }
        if ("false".equals(text) || "off".equals(text) || "no".equals(text) || "0".equals(text)
                || "disable".equals(text) || "disabled".equals(text)) {
            return false;
        }
        return null;
    }

    private static ItemStack parseStack(String text) {
        if (text == null) {
            return null;
        }
        String value = text.trim();
        if (value.isEmpty() || "empty".equalsIgnoreCase(value) || "none".equalsIgnoreCase(value)
                || "air".equalsIgnoreCase(value)) {
            return ItemStack.EMPTY;
        }
        ResourceLocation id = ResourceLocation.tryParse(value);
        if (id == null) {
            return null;
        }
        Item item = BuiltInRegistries.ITEM.get(id);
        if (item == null || item == net.minecraft.world.item.Items.AIR) {
            return null;
        }
        return new ItemStack(item);
    }

    private static String formatNumber(double value) {
        if (value == Math.rint(value)) {
            return Long.toString(Math.round(value));
        }
        return Double.toString(value);
    }
}
