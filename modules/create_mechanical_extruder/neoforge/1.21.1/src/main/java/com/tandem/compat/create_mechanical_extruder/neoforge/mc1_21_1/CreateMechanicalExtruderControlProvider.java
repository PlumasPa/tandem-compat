package com.tandem.compat.create_mechanical_extruder.neoforge.mc1_21_1;

import com.simibubi.create.content.kinetics.base.KineticBlockEntity;
import com.simibubi.create.foundation.blockEntity.SmartBlockEntity;
import com.simibubi.create.foundation.blockEntity.behaviour.BlockEntityBehaviour;
import com.simibubi.create.foundation.blockEntity.behaviour.ValueSettingsBehaviour;
import com.simibubi.create.foundation.blockEntity.behaviour.filtering.FilteringBehaviour;
import com.simibubi.create.foundation.blockEntity.behaviour.filtering.SidedFilteringBehaviour;
import com.simibubi.create.foundation.blockEntity.behaviour.scrollValue.ScrollOptionBehaviour;
import com.simibubi.create.foundation.blockEntity.behaviour.scrollValue.ScrollValueBehaviour;
import com.tandem.api.ControlAction;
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
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.material.Fluid;

import java.lang.reflect.Field;
import java.lang.reflect.Method;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Optional;
import java.util.Set;

/**
 * Tandem controls for Create: Mechanical Extruder on NeoForge 1.21.1.
 *
 * <p>Only public, server-executable APIs are used. The adapter is deliberately
 * dependency-light: target-mod classes are never linked at compile time, so optional
 * transitive libraries (energy APIs, recipe frameworks) cannot break class loading.
 * Every target-specific call is resolved reflectively against public members, and a
 * missing member simply hides that one control instead of failing the adapter.</p>
 *
 * <p>Create's own behaviour framework is used directly for filter slots
 * ({@code FilteringBehaviour}), side filters ({@code SidedFilteringBehaviour}) and
 * scroll/value settings ({@code ScrollValueBehaviour}, {@code ScrollOptionBehaviour}).
 * Addon machines that expose heat, energy, battery level, tank contents, an engine
 * analog signal, multi-block width/height, pumpjack state or an excavator refresh are
 * surfaced through their public getters/setters.</p>
 *
 * <p>Anything that only exists in a GUI (recipe grids, item-in-hand placement, colour
 * pickers, jetpack equipment) is not clicked; those surfaces are documented as
 * {@code GUI_UNSUPPORTED} in the module README.</p>
 */
final class CreateMechanicalExtruderControlProvider implements MachineControlProvider {
    private static final String P = "create_mechanical_extruder.";
    private static final String CLASS_PREFIX = "com.oierbravo.create_mechanical_extruder.";
    private static final String FILTER = P + "filter.";
    private static final String VALUE = P + "value.";

    private static final Set<ControlAction> BUTTON = Set.of(ControlAction.CLICK);
    private static final Set<ControlAction> TOGGLE = Set.of(
            ControlAction.CLICK, ControlAction.SET_VALUE, ControlAction.SELECT);
    private static final Set<ControlAction> FILTER_ACTIONS = Set.of(
            ControlAction.SET_VALUE, ControlAction.SUBMIT, ControlAction.CUSTOM);
    private static final Set<ControlAction> SLIDER = Set.of(
            ControlAction.SET_VALUE, ControlAction.INCREMENT, ControlAction.DECREMENT);
    private static final Set<ControlAction> DROPDOWN = Set.of(
            ControlAction.SELECT, ControlAction.SET_VALUE);
    private static final Set<ControlAction> TEXT = Set.of(
            ControlAction.SET_VALUE, ControlAction.SUBMIT);

    private final String providerId;
    private final String targetModId;
    private final String adapterVersion;
    private final String compiledApiVersion;

    CreateMechanicalExtruderControlProvider(String providerId, String targetModId, String adapterVersion,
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
        BlockEntity be = context.blockEntity(BlockEntity.class);
        return be != null && be.getClass().getName().startsWith(CLASS_PREFIX);
    }

    @Override
    public List<ControlDescriptor> describe(MachineContext context) {
        if (context == null) {
            return List.of();
        }
        BlockEntity be = context.blockEntity(BlockEntity.class);
        if (be == null) {
            return List.of();
        }
        try {
            return describeUnsafe(be);
        } catch (RuntimeException error) {
            Map<String, String> metadata = new LinkedHashMap<>();
            metadata.put("error", error.getClass().getSimpleName());
            return List.of(new ControlDescriptor(P + "status", "Create: Mechanical Extruder machine",
                    ControlKind.INDICATOR, Set.of(), false, false, metadata));
        }
    }

    private List<ControlDescriptor> describeUnsafe(BlockEntity be) {
        List<ControlDescriptor> controls = new ArrayList<>();
        Links links = links(be);

        controls.add(indicator(P + "block", "Create: Mechanical Extruder block",
                blockId(be), Map.of("block_entity", be.getClass().getSimpleName())));

        if (be instanceof KineticBlockEntity kinetic) {
            Map<String, String> metadata = new LinkedHashMap<>();
            metadata.put("unit", "rpm");
            metadata.put("theoretical", Float.toString(kinetic.getTheoreticalSpeed()));
            metadata.put("overstressed", Boolean.toString(kinetic.isOverStressed()));
            controls.add(new ControlDescriptor(P + "kinetic.speed", "Kinetic speed",
                    ControlKind.INDICATOR, Set.of(), true, false, metadata));
        }

        for (Map.Entry<String, FilteringBehaviour> entry : links.filters.entrySet()) {
            controls.add(filterControl(entry.getKey(), entry.getValue()));
            controls.add(filterAmountControl(entry.getKey(), entry.getValue()));
            controls.add(filterModeControl(entry.getKey(), entry.getValue()));
        }
        for (Map.Entry<String, ScrollValueBehaviour> entry : links.values.entrySet()) {
            controls.add(valueControl(be, entry.getKey(), entry.getValue()));
        }

        specificDescribe(be, controls);
        return List.copyOf(controls);
    }

    @Override
    public ControlResult invoke(MachineContext context, String controlId, ControlAction action,
            Map<String, Object> arguments) {
        ControlResult guard = ServerGuard.verify(context);
        if (guard != null) {
            return guard;
        }
        BlockEntity be = context.blockEntity(BlockEntity.class);
        if (be == null || !be.getClass().getName().startsWith(CLASS_PREFIX)) {
            return ControlResult.fail("ADDON_NOT_SUPPORTED",
                    "Block entity is not a supported Create: Mechanical Extruder machine");
        }
        Map<String, Object> args = arguments == null ? Map.of() : arguments;
        try {
            Links links = links(be);
            if (controlId.startsWith(FILTER)) {
                return invokeFilter(context, be, links, controlId, action, args);
            }
            if (controlId.startsWith(VALUE) || isSpecificValue(controlId)) {
                return invokeValue(context, be, links, controlId, args);
            }
            ControlResult specific = specificInvoke(context, be, controlId, action, args);
            if (specific != null) {
                return specific;
            }
        } catch (RuntimeException error) {
            return ControlResult.fail("ADDON_ERROR",
                    error.getClass().getSimpleName()
                            + (error.getMessage() == null ? "" : ": " + error.getMessage()));
        }
        return ControlResult.fail("UNKNOWN_CONTROL",
                "Unknown Create: Mechanical Extruder control '" + controlId + "'");
    }

    // ------------------------------------------------------------------ target specifics

    private void specificDescribe(BlockEntity be, List<ControlDescriptor> controls) {
        String simple = be.getClass().getSimpleName();

        Object heat = number(be, "getHeat");
        if (heat == null) {
            heat = field(be, "heat");
        }
        if (heat instanceof Number number) {
            float max = 10000.0F;
            Map<String, String> metadata = new LinkedHashMap<>();
            metadata.put("value", trim(number.floatValue()));
            metadata.put("min", "0");
            metadata.put("max", trim(max));
            metadata.put("step", "1");
            metadata.put("unit", "heat");
            controls.add(new ControlDescriptor(P + "heat", "Heat", ControlKind.SLIDER,
                    SLIDER, true, false, metadata));
        }

        if (hasNoArg(be, "getEnergyStorage")) {
            Object storage = call(be, "getEnergyStorage");
            Object stored = firstNumber(storage, "getEnergyStored", "getStoredEnergy", "getEnergy");
            Object capacity = firstNumber(storage, "getMaxEnergyStored", "getCapacity", "getMaxEnergy");
            if (stored instanceof Number value) {
                Map<String, String> metadata = new LinkedHashMap<>();
                metadata.put("value", Long.toString(value.longValue()));
                if (capacity instanceof Number cap) {
                    metadata.put("capacity", Long.toString(cap.longValue()));
                }
                controls.add(indicator(P + "energy.stored", "Stored energy",
                        value.longValue() + (capacity instanceof Number cap
                                ? " / " + cap.longValue() : ""), metadata));
            }
        }

        if (simple.contains("KineticBattery")
                && hasNoArg(be, "getBatteryLevel") && hasMethod(be, "setBatteryLevel", double.class)) {
            double level = toDouble(call(be, "getBatteryLevel"), 0.0D);
            Map<String, String> metadata = new LinkedHashMap<>();
            metadata.put("value", trim((float) (level * 100.0D)));
            metadata.put("min", "0");
            metadata.put("max", "100");
            metadata.put("step", "1");
            metadata.put("unit", "%");
            controls.add(new ControlDescriptor(P + "battery.level", "Battery level",
                    ControlKind.SLIDER, SLIDER, true, false, metadata));
        }

        if (hasMethod(be, "getGeneratedSpeed")) {
            Object speed = call(be, "getGeneratedSpeed");
            if (speed instanceof Number value) {
                controls.add(indicator(P + "generated_speed", "Generated speed",
                        trim(value.floatValue()) + " rpm", Map.of("unit", "rpm")));
            }
        }
        if (field(be, "needsPower") instanceof Boolean needsPower) {
            controls.add(new ControlDescriptor(P + "motor.needs_power", "Needs power",
                    ControlKind.TOGGLE, TOGGLE, true, false,
                    Map.of("value", Boolean.toString(needsPower))));
        }
        Object powered = field(be, "powered");
        if (powered instanceof Boolean value) {
            controls.add(indicator(P + "motor.powered", "Powered",
                    Boolean.toString(value), Map.of()));
        }

        if (hasNoArg(be, "getAnalogSignal") && hasMethod(be, "setAnalogSignal", int.class)) {
            int signal = toInt(call(be, "getAnalogSignal"), 0);
            Map<String, String> metadata = new LinkedHashMap<>();
            metadata.put("value", Integer.toString(signal));
            metadata.put("min", "0");
            metadata.put("max", "15");
            metadata.put("step", "1");
            controls.add(new ControlDescriptor(P + "engine.analog", "Analog signal",
                    ControlKind.SLIDER, SLIDER, true, false, metadata));
        }
        if (hasMethod(be, "setUpgrade", Object.class) || hasUpgradeSetter(be)) {
            List<String> upgrades = upgradeNames(be);
            if (!upgrades.isEmpty()) {
                Object current = call(be, "getUpgrade");
                Map<String, String> metadata = new LinkedHashMap<>();
                metadata.put("value", enumName(current));
                metadata.put("options", String.join(",", upgrades));
                controls.add(new ControlDescriptor(P + "engine.upgrade", "Engine upgrade",
                        ControlKind.DROPDOWN, DROPDOWN, true, false, metadata));
            }
        }

        Object tank = tank(be);
        if (tank != null) {
            Object amount = firstNumber(tank, "getFluidAmount", "getFluidAmountMb");
            Object capacity = firstNumber(tank, "getCapacity", "getTankCapacity");
            Object fluid = call(tank, "getFluid");
            if (amount instanceof Number value) {
                Map<String, String> metadata = new LinkedHashMap<>();
                metadata.put("value", value.longValue() + " mB");
                if (capacity instanceof Number cap) {
                    metadata.put("capacity", Long.toString(cap.longValue()));
                }
                metadata.put("fluid", fluidName(fluid));
                controls.add(indicator(P + "fluid", "Tank contents",
                        value.longValue() + " mB" + (capacity instanceof Number cap
                                ? " / " + cap.longValue() + " mB" : ""), metadata));
            }
        }

        if (hasMethod(be, "setWidth", int.class)) {
            int width = toInt(call(be, "getWidth"), 1);
            Map<String, String> metadata = new LinkedHashMap<>();
            metadata.put("value", Integer.toString(width));
            metadata.put("min", "1");
            metadata.put("max", "3");
            metadata.put("step", "1");
            controls.add(new ControlDescriptor(P + "width", "Width", ControlKind.SLIDER,
                    SLIDER, true, false, metadata));
        }
        if (hasMethod(be, "setHeight", int.class)) {
            int height = toInt(call(be, "getHeight"), 1);
            Map<String, String> metadata = new LinkedHashMap<>();
            metadata.put("value", Integer.toString(height));
            metadata.put("min", "1");
            metadata.put("max", "32");
            metadata.put("step", "1");
            controls.add(new ControlDescriptor(P + "height", "Height", ControlKind.SLIDER,
                    SLIDER, true, false, metadata));
        }

        if (hasNoArg(be, "getCycles")) {
            Object cycles = call(be, "getCycles");
            controls.add(indicator(P + "extruder.cycles", "Completed cycles",
                    String.valueOf(cycles), Map.of("value", String.valueOf(cycles))));
        }
        if (hasNoArg(be, "getRecipe") && call(be, "getRecipe") instanceof Optional<?> recipe) {
            controls.add(indicator(P + "extruder.recipe", "Active recipe",
                    recipe.isPresent() ? recipe.get().toString() : "none", Map.of()));
        }
        if (hasMethod(be, "tryProcess", boolean.class)) {
            controls.add(new ControlDescriptor(P + "extruder.process", "Process once",
                    ControlKind.BUTTON, BUTTON, true, false, Map.of()));
        }

        if (hasNoArg(be, "updateRecipe")) {
            controls.add(new ControlDescriptor(P + "excavator.update_recipe",
                    "Refresh excavation recipe", ControlKind.BUTTON, BUTTON, true, false,
                    Map.of()));
        }
        if (hasNoArg(be, "getDrill")) {
            Object drill = call(be, "getDrill");
            controls.add(indicator(P + "excavator.drill", "Installed drill",
                    itemSummary(drill), Map.of()));
        }

        if (hasNoArg(be, "getHeldItem")) {
            controls.add(indicator(P + "slicer.held", "Held blade",
                    itemSummary(call(be, "getHeldItem")), Map.of()));
        }
        if (hasNoArg(be, "getCanProcess")) {
            controls.add(indicator(P + "slicer.can_process", "Can process",
                    String.valueOf(call(be, "getCanProcess")), Map.of()));
        }

        if (field(be, "oilAmount") instanceof Number oil) {
            controls.add(indicator(P + "pumpjack.oil", "Oil amount",
                    Integer.toString(oil.intValue()),
                    Map.of("pipe_length", String.valueOf(field(be, "pipeLength")))));
        }
        if (field(be, "started") instanceof Boolean started) {
            controls.add(new ControlDescriptor(P + "pumpjack.started", "Pumpjack started",
                    ControlKind.TOGGLE, TOGGLE, true, false,
                    Map.of("value", Boolean.toString(started))));
        }

        Object inventory = inventory(be);
        if (inventory != null) {
            int count = inventoryCount(inventory);
            controls.add(indicator(P + "inventory", "Stored items",
                    Integer.toString(count), Map.of("count", Integer.toString(count))));
        }
    }

    private ControlResult specificInvoke(MachineContext context, BlockEntity be,
            String controlId, ControlAction action, Map<String, Object> args) {
        if ((P + "heat").equals(controlId)) {
            Integer value = intObject(args, "value", "heat", "amount");
            if (value == null) {
                return ControlResult.fail("BAD_VALUE", "An integer heat value is required");
            }
            int clamped = Math.max(0, Math.min(value, 1_000_000));
            if (hasMethod(be, "setHeat", float.class)) {
                call(be, "setHeat", new Class<?>[]{float.class}, (float) clamped);
            } else if (!setField(be, "heat", (float) clamped)) {
                return ControlResult.fail("GUI_UNSUPPORTED", "No public heat setter");
            }
            markChanged(be);
            return ControlResult.ok("heat -> " + clamped, Map.of("value", clamped));
        }
        if ((P + "battery.level").equals(controlId)) {
            Integer percent = intObject(args, "value", "level", "percent");
            if (percent == null) {
                return ControlResult.fail("BAD_VALUE", "A percentage 0..100 is required");
            }
            int clamped = Math.max(0, Math.min(percent, 100));
            call(be, "setBatteryLevel", new Class<?>[]{double.class}, clamped / 100.0D);
            markChanged(be);
            return ControlResult.ok("battery -> " + clamped + "%", Map.of("value", clamped));
        }
        if ((P + "motor.needs_power").equals(controlId)) {
            boolean value = boolArgument(args, !Boolean.TRUE.equals(field(be, "needsPower")));
            if (!setField(be, "needsPower", value)) {
                return ControlResult.fail("GUI_UNSUPPORTED", "No public needsPower field");
            }
            markChanged(be);
            return ControlResult.ok("needs_power -> " + value, Map.of("value", value));
        }
        if ((P + "engine.analog").equals(controlId)) {
            Integer signal = intObject(args, "value", "signal", "amount");
            if (signal == null) {
                return ControlResult.fail("BAD_VALUE", "An integer signal 0..15 is required");
            }
            int clamped = Math.max(0, Math.min(signal, 15));
            call(be, "setAnalogSignal", new Class<?>[]{int.class}, clamped);
            markChanged(be);
            return ControlResult.ok("analog signal -> " + clamped, Map.of("value", clamped));
        }
        if ((P + "engine.upgrade").equals(controlId)) {
            String text = firstString(args, "value", "text", "upgrade", "option");
            if (text == null) {
                return ControlResult.fail("BAD_VALUE", "An upgrade name is required");
            }
            Object upgrade = upgradeValue(be, text.trim());
            if (upgrade == null) {
                return ControlResult.fail("BAD_VALUE", "Unknown upgrade '" + text + "'");
            }
            if (!invokeSetter(be, "setUpgrade", upgrade)) {
                return ControlResult.fail("GUI_UNSUPPORTED", "No public setUpgrade method");
            }
            markChanged(be);
            return ControlResult.ok("upgrade -> " + text, Map.of("value", text));
        }
        if ((P + "width").equals(controlId)) {
            Integer width = intObject(args, "value", "width");
            if (width == null) {
                return ControlResult.fail("BAD_VALUE", "An integer width is required");
            }
            int clamped = Math.max(1, Math.min(width, 3));
            call(be, "setWidth", new Class<?>[]{int.class}, clamped);
            markChanged(be);
            return ControlResult.ok("width -> " + clamped, Map.of("value", clamped));
        }
        if ((P + "height").equals(controlId)) {
            Integer height = intObject(args, "value", "height");
            if (height == null) {
                return ControlResult.fail("BAD_VALUE", "An integer height is required");
            }
            int clamped = Math.max(1, Math.min(height, 32));
            call(be, "setHeight", new Class<?>[]{int.class}, clamped);
            markChanged(be);
            return ControlResult.ok("height -> " + clamped, Map.of("value", clamped));
        }
        if ((P + "extruder.process").equals(controlId)) {
            Object result = call(be, "tryProcess", new Class<?>[]{boolean.class}, true);
            markChanged(be);
            return ControlResult.ok("extruder process requested",
                    Map.of("result", String.valueOf(result)));
        }
        if ((P + "excavator.update_recipe").equals(controlId)) {
            call(be, "updateRecipe");
            markChanged(be);
            return ControlResult.ok("excavation recipe refreshed", Map.of());
        }
        if ((P + "pumpjack.started").equals(controlId)) {
            boolean value = boolArgument(args, !Boolean.TRUE.equals(field(be, "started")));
            if (!setField(be, "started", value)) {
                return ControlResult.fail("GUI_UNSUPPORTED", "No public started field");
            }
            markChanged(be);
            return ControlResult.ok("pumpjack started -> " + value, Map.of("value", value));
        }
        return null;
    }

    // ------------------------------------------------------------------ filters

    private static ControlDescriptor filterControl(String id, FilteringBehaviour filter) {
        ItemStack current = filter.getFilter();
        String value = current == null || current.isEmpty() ? ""
                : BuiltInRegistries.ITEM.getKey(current.getItem()).toString();
        Map<String, String> metadata = new LinkedHashMap<>();
        metadata.put("value", value);
        metadata.put("options", "item_id");
        metadata.put("action", "add|clear");
        metadata.put("max", Integer.toString(safeMax(filter)));
        return new ControlDescriptor(id, labelFor(id, "Filter"), ControlKind.TEXT_FIELD,
                FILTER_ACTIONS, true, false, metadata);
    }

    private static ControlDescriptor filterAmountControl(String id, FilteringBehaviour filter) {
        ValueSettingsBehaviour.ValueSettings settings = safeSettings(filter);
        int value = settings == null ? Math.max(1, filter.getAmount()) : settings.value();
        int max = Math.max(1, safeMax(filter));
        Map<String, String> metadata = new LinkedHashMap<>();
        metadata.put("value", Integer.toString(value));
        metadata.put("min", "1");
        metadata.put("max", Integer.toString(max));
        metadata.put("step", "1");
        metadata.put("unit", "items");
        return new ControlDescriptor(id + ".amount", labelFor(id, "Filter") + " amount",
                ControlKind.SLIDER, SLIDER, true, false, metadata);
    }

    private static ControlDescriptor filterModeControl(String id, FilteringBehaviour filter) {
        ValueSettingsBehaviour.ValueSettings settings = safeSettings(filter);
        boolean upTo = settings == null || settings.row() == 0;
        Map<String, String> metadata = new LinkedHashMap<>();
        metadata.put("value", upTo ? "up_to" : "exact");
        metadata.put("options", "up_to,exact");
        return new ControlDescriptor(id + ".mode", labelFor(id, "Filter") + " count mode",
                ControlKind.DROPDOWN, DROPDOWN, true, false, metadata);
    }

    private ControlResult invokeFilter(MachineContext context, BlockEntity be, Links links,
            String controlId, ControlAction action, Map<String, Object> args) {
        String base = controlId;
        String suffix = "";
        if (controlId.endsWith(".amount")) {
            base = controlId.substring(0, controlId.length() - 7);
            suffix = "amount";
        } else if (controlId.endsWith(".mode")) {
            base = controlId.substring(0, controlId.length() - 5);
            suffix = "mode";
        }
        FilteringBehaviour filter = links.filters.get(base);
        if (filter == null) {
            return ControlResult.fail("NO_SUCH_FILTER",
                    "No filter control '" + controlId + "' on this machine");
        }
        ServerPlayer player = player(context);
        if ("amount".equals(suffix)) {
            Integer amount = intObject(args, "value", "amount", "count");
            if (amount == null) {
                return ControlResult.fail("BAD_VALUE", "An integer amount is required");
            }
            int max = Math.max(1, safeMax(filter));
            int clamped = Math.max(1, Math.min(amount, max));
            ValueSettingsBehaviour.ValueSettings current = safeSettings(filter);
            int row = current == null ? 1 : current.row();
            filter.setValueSettings(player, new ValueSettingsBehaviour.ValueSettings(row, clamped),
                    false);
            markChanged(be);
            return ControlResult.ok("filter amount -> " + clamped,
                    Map.of("control", controlId, "amount", clamped, "max", max));
        }
        if ("mode".equals(suffix)) {
            String text = firstString(args, "value", "text", "mode", "option");
            Integer index = intObject(args, "index");
            boolean upTo;
            if (index != null) {
                if (index < 0 || index > 1) {
                    return ControlResult.fail("BAD_VALUE", "Mode index must be 0 or 1");
                }
                upTo = index == 0;
            } else if (text == null) {
                return ControlResult.fail("BAD_VALUE", "Expected up_to or exact");
            } else {
                String normalized = text.trim().toLowerCase(Locale.ROOT);
                if (normalized.equals("up_to") || normalized.equals("upto")
                        || normalized.equals("max")) {
                    upTo = true;
                } else if (normalized.equals("exact") || normalized.equals("equal")) {
                    upTo = false;
                } else {
                    return ControlResult.fail("BAD_VALUE", "Expected up_to or exact");
                }
            }
            ValueSettingsBehaviour.ValueSettings current = safeSettings(filter);
            int value = current == null ? Math.max(1, filter.getAmount()) : current.value();
            filter.setValueSettings(player,
                    new ValueSettingsBehaviour.ValueSettings(upTo ? 0 : 1, value), false);
            markChanged(be);
            return ControlResult.ok("filter mode -> " + (upTo ? "up_to" : "exact"),
                    Map.of("control", controlId, "mode", upTo ? "up_to" : "exact"));
        }

        String operation = firstString(args, "action", "operation", "op");
        String text = firstString(args, "text", "value", "item", "id", "filter");
        boolean clear;
        if (operation != null) {
            String op = operation.trim().toLowerCase(Locale.ROOT);
            if (op.equals("clear") || op.equals("remove") || op.equals("reset")
                    || op.equals("empty") || op.equals("delete")) {
                clear = true;
            } else if (op.equals("add") || op.equals("set") || op.equals("put")) {
                clear = false;
            } else {
                return ControlResult.fail("BAD_ACTION", "Unknown filter action '" + operation + "'");
            }
        } else if (action == ControlAction.CUSTOM) {
            return ControlResult.fail("BAD_ACTION", "CUSTOM filter actions require action=add|clear");
        } else {
            clear = text == null || text.isBlank();
        }

        if (clear) {
            if (!filter.setFilter(ItemStack.EMPTY)) {
                return ControlResult.fail("FILTER_REJECTED", "This filter rejected the clear operation");
            }
            markChanged(be);
            return ControlResult.ok("filter cleared", Map.of("control", base, "value", ""));
        }

        ParsedItem parsed = parseItem(text, intArgument(args, 1, "amount", "count"));
        if (parsed.error() != null) {
            return ControlResult.fail("BAD_VALUE", parsed.error());
        }
        if (!filter.setFilter(parsed.stack())) {
            return ControlResult.fail("FILTER_REJECTED", "This filter rejected item '" + text + "'");
        }
        markChanged(be);
        Map<String, Object> data = new LinkedHashMap<>();
        data.put("control", base);
        data.put("value", BuiltInRegistries.ITEM.getKey(parsed.stack().getItem()).toString());
        data.put("amount", parsed.stack().getCount());
        return ControlResult.ok("filter -> " + data.get("value") + " x" + data.get("amount"), data);
    }

    // ------------------------------------------------------------------ scroll values

    private static ControlDescriptor valueControl(BlockEntity be, String id,
            ScrollValueBehaviour behaviour) {
        if (behaviour instanceof ScrollOptionBehaviour<?> option) {
            String current = "";
            String options = "";
            try {
                Enum<?> selected = option.get();
                current = selected == null ? "" : selected.name();
                options = optionNames(selected);
            } catch (RuntimeException ignored) {
                // Keep the control visible even if the option list is unavailable.
            }
            Map<String, String> metadata = new LinkedHashMap<>();
            metadata.put("value", current);
            metadata.put("options", options);
            return new ControlDescriptor(id, labelFor(id, "Selection"), ControlKind.DROPDOWN,
                    DROPDOWN, true, false, metadata);
        }
        Map<String, String> metadata = new LinkedHashMap<>();
        metadata.put("value", Integer.toString(behaviour.getValue()));
        metadata.put("step", "1");
        metadata.put("options", "integer");
        return new ControlDescriptor(id, labelFor(id, "Value"), ControlKind.TEXT_FIELD,
                TEXT, true, false, metadata);
    }

    private ControlResult invokeValue(MachineContext context, BlockEntity be, Links links,
            String controlId, Map<String, Object> args) {
        ScrollValueBehaviour behaviour = links.values.get(controlId);
        if (behaviour == null) {
            return ControlResult.fail("NO_SUCH_VALUE",
                    "No scroll value '" + controlId + "' on this machine");
        }
        if (behaviour instanceof ScrollOptionBehaviour<?> option) {
            String text = firstString(args, "value", "text", "option", "mode");
            Integer index = intObject(args, "index");
            Enum<?> current;
            try {
                current = option.get();
            } catch (RuntimeException error) {
                return ControlResult.fail("VALUE_UNAVAILABLE", "Option list is not available");
            }
            if (current == null) {
                return ControlResult.fail("VALUE_UNAVAILABLE", "Option list is not available");
            }
            Enum<?>[] values = current.getDeclaringClass().getEnumConstants();
            Enum<?> match = null;
            if (index != null) {
                if (index >= 0 && index < values.length) {
                    match = values[index];
                }
            } else if (text != null) {
                for (Enum<?> value : values) {
                    if (value.name().equalsIgnoreCase(text.trim())
                            || value.toString().equalsIgnoreCase(text.trim())) {
                        match = value;
                        break;
                    }
                }
            }
            if (match == null) {
                return ControlResult.fail("BAD_VALUE", "Expected one of " + optionNames(current));
            }
            option.setValue(match.ordinal());
            markChanged(be);
            return ControlResult.ok(controlId + " -> " + match.name(),
                    Map.of("control", controlId, "value", match.name()));
        }
        Integer value = intObject(args, "value", "amount", "speed", "rpm");
        if (value == null) {
            return ControlResult.fail("BAD_VALUE", "An integer value is required");
        }
        behaviour.setValue(value);
        markChanged(be);
        return ControlResult.ok(controlId + " -> " + behaviour.getValue(),
                Map.of("control", controlId, "value", behaviour.getValue()));
    }

    private static Links links(BlockEntity be) {
        Map<String, FilteringBehaviour> filters = new LinkedHashMap<>();
        Map<String, ScrollValueBehaviour> values = new LinkedHashMap<>();
        if (!(be instanceof SmartBlockEntity smart)) {
            return new Links(filters, values);
        }
        for (BlockEntityBehaviour behaviour : smart.getAllBehaviours()) {
            if (behaviour instanceof SidedFilteringBehaviour sided) {
                for (Direction direction : Direction.values()) {
                    FilteringBehaviour child;
                    try {
                        child = sided.get(direction);
                    } catch (RuntimeException ignored) {
                        child = null;
                    }
                    if (child != null) {
                        filters.putIfAbsent(FILTER + direction.getName(), child);
                    }
                }
                continue;
            }
            if (behaviour instanceof FilteringBehaviour filter) {
                String name = sanitize(filter.getType() == null ? "filter" : filter.getType().getName());
                filters.putIfAbsent(unique(FILTER + name, filters), filter);
            } else if (behaviour instanceof ScrollValueBehaviour scroll) {
                String name = sanitize(scroll.getType() == null ? "value" : scroll.getType().getName());
                values.putIfAbsent(unique(VALUE + name, values), scroll);
            }
        }
        return new Links(filters, values);
    }

    private static boolean isSpecificValue(String controlId) {
        return false;
    }

    private record Links(Map<String, FilteringBehaviour> filters,
            Map<String, ScrollValueBehaviour> values) {
    }

    // ------------------------------------------------------------------ reflection bridge

    private static Object call(Object target, String name) {
        if (target == null) {
            return null;
        }
        Method method = findMethod(target.getClass(), name, 0);
        if (method == null) {
            return null;
        }
        try {
            return method.invoke(target);
        } catch (ReflectiveOperationException | RuntimeException ignored) {
            return null;
        }
    }

    private static Object call(Object target, String name, Class<?>[] types, Object... args) {
        if (target == null) {
            return null;
        }
        try {
            Method method = target.getClass().getMethod(name, types);
            return method.invoke(target, args);
        } catch (ReflectiveOperationException | RuntimeException ignored) {
            return null;
        }
    }

    private static Object field(Object target, String name) {
        if (target == null) {
            return null;
        }
        Class<?> type = target.getClass();
        while (type != null) {
            try {
                Field field = type.getDeclaredField(name);
                field.setAccessible(true);
                return field.get(target);
            } catch (NoSuchFieldException ignored) {
                type = type.getSuperclass();
            } catch (IllegalAccessException | RuntimeException ignored) {
                return null;
            }
        }
        return null;
    }

    private static boolean setField(Object target, String name, Object value) {
        if (target == null) {
            return false;
        }
        Class<?> type = target.getClass();
        while (type != null) {
            try {
                Field field = type.getDeclaredField(name);
                field.setAccessible(true);
                if (value instanceof Number number) {
                    Class<?> t = field.getType();
                    if (t == float.class || t == Float.class) {
                        field.set(target, number.floatValue());
                    } else if (t == double.class || t == Double.class) {
                        field.set(target, number.doubleValue());
                    } else if (t == int.class || t == Integer.class) {
                        field.set(target, number.intValue());
                    } else if (t == long.class || t == Long.class) {
                        field.set(target, number.longValue());
                    } else if (t == boolean.class || t == Boolean.class) {
                        field.set(target, number.intValue() != 0);
                    } else {
                        field.set(target, value);
                    }
                } else {
                    field.set(target, value);
                }
                return true;
            } catch (NoSuchFieldException ignored) {
                type = type.getSuperclass();
            } catch (IllegalAccessException | RuntimeException ignored) {
                return false;
            }
        }
        return false;
    }

    private static boolean hasNoArg(Object target, String name) {
        return target != null && findMethod(target.getClass(), name, 0) != null;
    }

    private static boolean hasMethod(Object target, String name, Class<?>... types) {
        if (target == null) {
            return false;
        }
        try {
            target.getClass().getMethod(name, types);
            return true;
        } catch (NoSuchMethodException | RuntimeException ignored) {
            return false;
        }
    }

    private static Method findMethod(Class<?> type, String name, int parameterCount) {
        for (Method method : type.getMethods()) {
            if (method.getName().equals(name) && method.getParameterCount() == parameterCount) {
                return method;
            }
        }
        return null;
    }

    private static boolean invokeSetter(Object target, String name, Object value) {
        for (Method method : target.getClass().getMethods()) {
            if (method.getName().equals(name) && method.getParameterCount() == 1
                    && method.getParameterTypes()[0].isInstance(value)) {
                try {
                    method.invoke(target, value);
                    return true;
                } catch (ReflectiveOperationException | RuntimeException ignored) {
                    return false;
                }
            }
        }
        return false;
    }

    private static boolean hasUpgradeSetter(Object target) {
        for (Method method : target.getClass().getMethods()) {
            if (method.getName().equals("setUpgrade") && method.getParameterCount() == 1) {
                return true;
            }
        }
        return false;
    }

    private static List<String> upgradeNames(Object target) {
        List<String> names = new ArrayList<>();
        Class<?> iface = upgradeInterface(target);
        if (iface == null) {
            return names;
        }
        for (Field field : iface.getFields()) {
            if (java.lang.reflect.Modifier.isStatic(field.getModifiers())
                    && iface.isAssignableFrom(field.getType())) {
                names.add(field.getName());
            }
        }
        return names;
    }

    private static Object upgradeValue(Object target, String name) {
        Class<?> iface = upgradeInterface(target);
        if (iface == null) {
            return null;
        }
        for (Field field : iface.getFields()) {
            if (field.getName().equalsIgnoreCase(name)
                    && java.lang.reflect.Modifier.isStatic(field.getModifiers())) {
                try {
                    return field.get(null);
                } catch (IllegalAccessException ignored) {
                    return null;
                }
            }
        }
        return null;
    }

    private static Class<?> upgradeInterface(Object target) {
        for (Method method : target.getClass().getMethods()) {
            if (method.getName().equals("setUpgrade") && method.getParameterCount() == 1) {
                return method.getParameterTypes()[0];
            }
        }
        return null;
    }

    private static Object number(Object target, String method) {
        Object value = call(target, method);
        return value instanceof Number ? value : null;
    }

    private static Object firstNumber(Object target, String... methods) {
        for (String method : methods) {
            Object value = call(target, method);
            if (value instanceof Number) {
                return value;
            }
        }
        return null;
    }

    private static Object tank(Object be) {
        Object tank = call(be, "getFluidTank");
        if (tank == null) {
            tank = call(be, "getTank");
        }
        if (tank == null) {
            tank = field(be, "tank");
        }
        if (tank == null) {
            tank = field(be, "fluidTank");
        }
        if (tank != null && !hasNoArg(tank, "getFluidAmount") && hasNoArg(tank, "getPrimaryTank")) {
            tank = call(tank, "getPrimaryTank");
        }
        return tank != null && hasNoArg(tank, "getFluid") ? tank : null;
    }

    private static Object inventory(Object be) {
        Object handler = call(be, "getItemHandler");
        if (handler == null) {
            handler = call(be, "getInventoryOfBlock");
        }
        if (handler == null) {
            handler = call(be, "getOutputInventory");
        }
        if (handler == null) {
            handler = field(be, "outputInventory");
        }
        if (handler == null) {
            handler = field(be, "inventory");
        }
        return handler != null && hasNoArg(handler, "getSlots") ? handler : null;
    }

    private static int inventoryCount(Object handler) {
        int slots = toInt(call(handler, "getSlots"), 0);
        int total = 0;
        for (int i = 0; i < slots; i++) {
            Object stack = call(handler, "getStackInSlot", new Class<?>[]{int.class}, i);
            if (stack instanceof ItemStack item) {
                total += item.getCount();
            }
        }
        return total;
    }

    private static String fluidName(Object stack) {
        if (stack == null) {
            return "";
        }
        Object fluid = call(stack, "getFluid");
        if (fluid instanceof Fluid value) {
            return BuiltInRegistries.FLUID.getKey(value).toString();
        }
        return "";
    }

    private static String itemSummary(Object stack) {
        if (stack instanceof ItemStack item) {
            return item.isEmpty() ? "" : BuiltInRegistries.ITEM.getKey(item.getItem())
                    + " x" + item.getCount();
        }
        return "";
    }

    private static int toInt(Object value, int fallback) {
        return value instanceof Number number ? number.intValue() : fallback;
    }

    private static double toDouble(Object value, double fallback) {
        return value instanceof Number number ? number.doubleValue() : fallback;
    }

    private static String enumName(Object value) {
        if (value == null) {
            return "";
        }
        Object id = call(value, "getId");
        if (id != null) {
            return id.toString();
        }
        Object name = call(value, "name");
        return name == null ? value.toString() : name.toString();
    }

    // ------------------------------------------------------------------ helpers

    private static ControlDescriptor indicator(String id, String label, String value,
            Map<String, String> extra) {
        Map<String, String> metadata = new LinkedHashMap<>(extra);
        metadata.put("value", value);
        return new ControlDescriptor(id, label, ControlKind.INDICATOR, Set.of(),
                true, false, metadata);
    }

    private static String labelFor(String id, String fallback) {
        String raw = id;
        int dot = raw.lastIndexOf('.');
        if (dot >= 0) {
            raw = raw.substring(dot + 1);
        }
        raw = raw.replace('_', ' ').trim();
        if (raw.isEmpty()) {
            return fallback;
        }
        return Character.toUpperCase(raw.charAt(0)) + raw.substring(1);
    }

    private static int safeMax(FilteringBehaviour filter) {
        try {
            return Math.max(1, filter.getMaxStackSize());
        } catch (RuntimeException ignored) {
            return 64;
        }
    }

    private static ValueSettingsBehaviour.ValueSettings safeSettings(FilteringBehaviour filter) {
        try {
            return filter.getValueSettings();
        } catch (RuntimeException ignored) {
            return null;
        }
    }

    private static ServerPlayer player(MachineContext context) {
        ServerLevel level = context.level(ServerLevel.class);
        return level == null ? null : ServerGuard.actor(context, level);
    }

    private static void markChanged(BlockEntity be) {
        be.setChanged();
        if (be instanceof SmartBlockEntity smart) {
            smart.notifyUpdate();
        } else if (be.getLevel() != null) {
            BlockState state = be.getBlockState();
            be.getLevel().sendBlockUpdated(be.getBlockPos(), state, state, 3);
        }
    }

    private static String blockId(BlockEntity be) {
        return BuiltInRegistries.BLOCK_ENTITY_TYPE.getKey(be.getType()).toString();
    }

    private static String sanitize(String text) {
        StringBuilder out = new StringBuilder();
        boolean underscore = false;
        for (int i = 0; i < text.length(); i++) {
            char c = Character.toLowerCase(text.charAt(i));
            if ((c >= 'a' && c <= 'z') || (c >= '0' && c <= '9')) {
                out.append(c);
                underscore = false;
            } else if (!underscore) {
                out.append('_');
                underscore = true;
            }
        }
        String value = out.toString();
        while (value.endsWith("_")) {
            value = value.substring(0, value.length() - 1);
        }
        return value.isEmpty() ? "value" : value;
    }

    private static String unique(String id, Map<String, ?> existing) {
        if (!existing.containsKey(id)) {
            return id;
        }
        int index = 2;
        while (existing.containsKey(id + "_" + index)) {
            index++;
        }
        return id + "_" + index;
    }

    private static String optionNames(Enum<?> current) {
        List<String> names = new ArrayList<>();
        if (current != null) {
            for (Enum<?> value : current.getDeclaringClass().getEnumConstants()) {
                names.add(value.name());
            }
        }
        return String.join(",", names);
    }

    private static ParsedItem parseItem(String text, int amount) {
        if (text == null || text.isBlank()) {
            return new ParsedItem(ItemStack.EMPTY, "An item id is required");
        }
        ResourceLocation id = ResourceLocation.tryParse(text.trim());
        if (id == null) {
            return new ParsedItem(ItemStack.EMPTY, "Invalid item id '" + text + "'");
        }
        Item item = BuiltInRegistries.ITEM.get(id);
        if (item == null || item == Items.AIR) {
            return new ParsedItem(ItemStack.EMPTY, "Unknown item id '" + text + "'");
        }
        int count = Math.max(1, Math.min(amount, 1_000_000));
        return new ParsedItem(new ItemStack(item, count), null);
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

    private static int intArgument(Map<String, Object> args, int fallback, String... keys) {
        Integer value = intObject(args, keys);
        return value == null ? fallback : value;
    }

    private static Integer intObject(Map<String, Object> args, String... keys) {
        for (String key : keys) {
            Object raw = args.get(key);
            if (raw instanceof Number number) {
                return number.intValue();
            }
            if (raw != null) {
                try {
                    return Integer.parseInt(String.valueOf(raw).trim());
                } catch (NumberFormatException ignored) {
                    return null;
                }
            }
        }
        return null;
    }

    private static boolean boolArgument(Map<String, Object> args, boolean fallback) {
        Object raw = args.get("value");
        if (raw == null) {
            raw = args.get("enabled");
        }
        if (raw == null) {
            raw = args.get("state");
        }
        if (raw == null) {
            return fallback;
        }
        if (raw instanceof Boolean bool) {
            return bool;
        }
        if (raw instanceof Number number) {
            return number.intValue() != 0;
        }
        String text = String.valueOf(raw).trim().toLowerCase(Locale.ROOT);
        if (text.equals("true") || text.equals("on") || text.equals("yes") || text.equals("1")) {
            return true;
        }
        if (text.equals("false") || text.equals("off") || text.equals("no") || text.equals("0")) {
            return false;
        }
        return fallback;
    }

    private static String trim(float value) {
        if (Math.abs(value - Math.round(value)) < 0.001F) {
            return Integer.toString(Math.round(value));
        }
        return String.format(Locale.ROOT, "%.2f", value);
    }

    private record ParsedItem(ItemStack stack, String error) {
    }
}

