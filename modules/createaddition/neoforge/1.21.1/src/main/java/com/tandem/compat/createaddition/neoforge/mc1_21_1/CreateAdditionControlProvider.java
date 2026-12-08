package com.tandem.compat.createaddition.neoforge.mc1_21_1;

import com.mrh0.createaddition.blocks.digital_adapter.DigitalAdapterBlockEntity;
import com.mrh0.createaddition.blocks.electric_motor.ElectricMotorBlockEntity;
import com.mrh0.createaddition.blocks.liquid_blaze_burner.LiquidBlazeBurnerBlockEntity;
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
import net.minecraft.core.Direction;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;

/**
 * Shared generic controls for a Create-family addon.
 *
 * <p>Public Create behaviours are discovered from the block entity itself:</p>
 * <ul>
 *   <li>{@link FilteringBehaviour} (including sided brass-tunnel filters) &mdash; item filters,
 *       amount and exact/up-to mode;</li>
 *   <li>{@link ScrollValueBehaviour} &mdash; integer values and enum option lists;</li>
 *   <li>{@link KineticBlockEntity#getSpeed()} &mdash; read-only kinetic telemetry.</li>
 * </ul>
 *
 * <p>No NBT, no GUI clicking and no client packets. Addon-specific public APIs are added in
 * {@link #extraControls} and {@link #invokeExtra}.</p>
 */
final class CreateAdditionControlProvider implements MachineControlProvider {
    private static final String MOD = "createaddition";
    private static final String PREFIX = "com.mrh0.createaddition.";
    private static final String FILTER = MOD + ".filter.";
    private static final String VALUE = MOD + ".value.";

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
    private static final Set<ControlAction> BUTTON = Set.of(ControlAction.CLICK);

    private final String providerId;
    private final String targetModId;
    private final String adapterVersion;
    private final String compiledApiVersion;

    CreateAdditionControlProvider(String providerId, String targetModId, String adapterVersion,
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
        return be != null && be.getClass().getName().startsWith(PREFIX);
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
            List<ControlDescriptor> controls = new ArrayList<>();
            Links links = links(be);
            controls.add(indicator("createaddition.block", "Addon block",
                    BuiltInRegistries.BLOCK_ENTITY_TYPE.getKey(be.getType()).toString(),
                    Map.of("block_entity", be.getClass().getSimpleName())));
            if (be instanceof KineticBlockEntity kinetic) {
                Map<String, String> metadata = new LinkedHashMap<>();
                metadata.put("unit", "rpm");
                metadata.put("theoretical", Float.toString(kinetic.getTheoreticalSpeed()));
                metadata.put("overstressed", Boolean.toString(kinetic.isOverStressed()));
                controls.add(new ControlDescriptor("createaddition.kinetic.speed", "Kinetic speed",
                        ControlKind.INDICATOR, Set.of(), true, false, metadata));
            }
            for (Map.Entry<String, FilteringBehaviour> entry : links.filters.entrySet()) {
                controls.add(filterControl(entry.getKey(), entry.getValue()));
                controls.add(filterAmountControl(entry.getKey(), entry.getValue()));
                controls.add(filterModeControl(entry.getKey(), entry.getValue()));
            }
            for (Map.Entry<String, ScrollValueBehaviour> entry : links.values.entrySet()) {
                controls.add(valueControl(entry.getKey(), entry.getValue()));
            }
            controls.addAll(extraControls(be));
            return List.copyOf(controls);
        } catch (RuntimeException error) {
            return List.of(new ControlDescriptor("createaddition.status", "Addon machine",
                    ControlKind.INDICATOR, Set.of(), false, false,
                    Map.of("error", error.getClass().getSimpleName())));
        }
    }

    @Override
    public ControlResult invoke(MachineContext context, String controlId, ControlAction action,
                                Map<String, Object> arguments) {
        ControlResult guard = ServerGuard.verify(context);
        if (guard != null) {
            return guard;
        }
        BlockEntity be = context.blockEntity(BlockEntity.class);
        if (be == null || !be.getClass().getName().startsWith(PREFIX)) {
            return ControlResult.fail("ADDON_NOT_SUPPORTED",
                    "Block entity is not a supported createaddition machine");
        }
        Map<String, Object> args = arguments == null ? Map.of() : arguments;
        try {
            Links links = links(be);
            if (controlId.startsWith(FILTER)) {
                return invokeFilter(context, be, links, controlId, action, args);
            }
            if (controlId.startsWith(VALUE)) {
                return invokeValue(be, links, controlId, args);
            }
            ControlResult extra = invokeExtra(context, be, controlId, action, args);
            if (extra != null) {
                return extra;
            }
        } catch (RuntimeException error) {
            return ControlResult.fail("ADDON_ERROR",
                    error.getClass().getSimpleName()
                            + (error.getMessage() == null ? "" : ": " + error.getMessage()));
        }
        return ControlResult.fail("UNKNOWN_CONTROL",
                "Unknown createaddition control '" + controlId + "'");
    }

    /** Addon-specific public-API controls. */
    protected List<ControlDescriptor> extraControls(BlockEntity be) {
        List<ControlDescriptor> controls = new ArrayList<>();
        if (be instanceof ElectricMotorBlockEntity motor) {
            controls.add(slider("createaddition.electric_motor.rpm", "Electric motor RPM",
                    Math.round(motor.getRPM()), -256, 256,
                    Map.of("unit", "rpm", "energy", Integer.toString(motor.getEnergyConsumption()),
                            "stress", Integer.toString(motor.getGeneratedStress()))));
            controls.add(indicator("createaddition.electric_motor.energy", "Motor energy",
                    motor.getEnergyConsumption() + " FE/t",
                    Map.of("stress", Integer.toString(motor.getGeneratedStress()))));
        }
        if (be instanceof LiquidBlazeBurnerBlockEntity burner) {
            controls.add(indicator("createaddition.liquid_blaze_burner.heat", "Heat level",
                    burner.getHeatLevelFromBlock() == null ? ""
                            : burner.getHeatLevelFromBlock().name(),
                    Map.of("fuel", burner.getActiveFuel() == null ? ""
                                    : burner.getActiveFuel().name(),
                            "burn_time", Integer.toString(burner.getRemainingBurnTime()),
                            "creative", Boolean.toString(burner.isCreative()))));
        }
        if (be instanceof DigitalAdapterBlockEntity adapter) {
            controls.add(indicator("createaddition.digital_adapter.line", "Display line",
                    Integer.toString(adapter.getLine()), Map.of()));
            for (int i = 0; i < DigitalAdapterBlockEntity.MAX_LINES; i++) {
                Component line = adapter.getTextLine(i);
                Map<String, String> metadata = new LinkedHashMap<>();
                metadata.put("value", line == null ? "" : line.getString());
                metadata.put("options", "text");
                controls.add(new ControlDescriptor("createaddition.digital_adapter.text." + i,
                        "Display line " + i, ControlKind.TEXT_FIELD, TEXT, true, false, metadata));
            }
            controls.add(button("createaddition.digital_adapter.clear", "Clear display", true));
            for (Direction direction : Direction.values()) {
                controls.add(slider("createaddition.digital_adapter.target_speed."
                                + direction.getName(),
                        "Target speed " + direction.getName(),
                        adapter.getTargetSpeed(direction), -256, 256, Map.of("unit", "rpm")));
            }
        }
        return controls;
    }

    /** Addon-specific public-API actions; return {@code null} when not handled. */
    protected ControlResult invokeExtra(MachineContext context, BlockEntity be, String controlId,
                                        ControlAction action, Map<String, Object> args) {
        if ("createaddition.electric_motor.rpm".equals(controlId)
                && be instanceof ElectricMotorBlockEntity motor) {
            Integer rpm = intObject(args, "value", "amount", "speed", "rpm");
            if (rpm == null) {
                return ControlResult.fail("BAD_VALUE", "An integer RPM is required");
            }
            boolean accepted = motor.setRPM(rpm);
            if (!accepted) {
                return ControlResult.fail("VALUE_REJECTED", "Electric motor rejected the RPM");
            }
            markChanged(be);
            return ControlResult.ok("electric motor RPM requested: " + rpm,
                    Map.of("requested", rpm, "current", Math.round(motor.getRPM())));
        }
        if (be instanceof DigitalAdapterBlockEntity adapter) {
            if ("createaddition.digital_adapter.clear".equals(controlId)) {
                adapter.clearAll();
                markChanged(be);
                return ControlResult.ok("display cleared", Map.of());
            }
            if (controlId.startsWith("createaddition.digital_adapter.text.")) {
                int index;
                try {
                    index = Integer.parseInt(controlId.substring(
                            "createaddition.digital_adapter.text.".length()));
                } catch (NumberFormatException error) {
                    return ControlResult.fail("BAD_CONTROL", "Malformed display line control");
                }
                if (index < 0 || index >= DigitalAdapterBlockEntity.MAX_LINES) {
                    return ControlResult.fail("OUT_OF_RANGE", "Display line is out of range");
                }
                String text = firstString(args, "value", "text", "line");
                if (text == null) {
                    return ControlResult.fail("BAD_VALUE", "A display line string is required");
                }
                adapter.setTextLine(index, Component.literal(text));
                markChanged(be);
                return ControlResult.ok("display line " + index + " set",
                        Map.of("index", index, "value", text));
            }
            if (controlId.startsWith("createaddition.digital_adapter.target_speed.")) {
                String sideName = controlId.substring(
                        "createaddition.digital_adapter.target_speed.".length());
                Direction direction = directionByName(sideName);
                if (direction == null) {
                    return ControlResult.fail("BAD_CONTROL", "Unknown direction '" + sideName + "'");
                }
                Integer value = intObject(args, "value", "amount", "speed", "rpm");
                if (value == null) {
                    return ControlResult.fail("BAD_VALUE", "An integer target speed is required");
                }
                adapter.setTargetSpeed(direction, value);
                markChanged(be);
                return ControlResult.ok("target speed " + sideName + " -> " + value,
                        Map.of("side", sideName, "value", value));
            }
        }
        return null;
    }

    private static Direction directionByName(String name) {
        for (Direction direction : Direction.values()) {
            if (direction.getName().equalsIgnoreCase(name)) {
                return direction;
            }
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
                                       String controlId, ControlAction action,
                                       Map<String, Object> args) {
        String base = controlId;
        String suffix = "";
        int amountSuffix = controlId.endsWith(".amount") ? 8 : 0;
        int modeSuffix = controlId.endsWith(".mode") ? 6 : 0;
        if (amountSuffix > 0) {
            base = controlId.substring(0, controlId.length() - amountSuffix);
            suffix = "amount";
        } else if (modeSuffix > 0) {
            base = controlId.substring(0, controlId.length() - modeSuffix);
            suffix = "mode";
        }
        FilteringBehaviour filter = links.filters.get(base);
        if (filter == null) {
            return ControlResult.fail("NO_SUCH_FILTER",
                    "No filter control '" + controlId + "' on this createaddition machine");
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
            filter.setValueSettings(player, new ValueSettingsBehaviour.ValueSettings(row, clamped), false);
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
                    return ControlResult.fail("BAD_VALUE", "Mode index must be 0 (up_to) or 1 (exact)");
                }
                upTo = index == 0;
            } else if (text == null) {
                return ControlResult.fail("BAD_VALUE", "Expected up_to or exact");
            } else {
                String normalized = text.trim().toLowerCase(Locale.ROOT);
                if (normalized.equals("up_to") || normalized.equals("upto")
                        || normalized.equals("at_most") || normalized.equals("max")) {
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
                return ControlResult.fail("BAD_ACTION",
                        "Unknown filter action '" + operation + "' (use add or clear)");
            }
        } else if (action == ControlAction.CUSTOM) {
            return ControlResult.fail("BAD_ACTION",
                    "CUSTOM filter actions require action=add or action=clear");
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
            return ControlResult.fail("FILTER_REJECTED",
                    "This filter rejected item '" + text + "'");
        }
        markChanged(be);
        Map<String, Object> data = new LinkedHashMap<>();
        data.put("control", base);
        data.put("value", BuiltInRegistries.ITEM.getKey(parsed.stack().getItem()).toString());
        data.put("amount", parsed.stack().getCount());
        return ControlResult.ok("filter -> " + data.get("value") + " x" + data.get("amount"), data);
    }

    // ------------------------------------------------------------------ scroll values

    private static ControlDescriptor valueControl(String id, ScrollValueBehaviour behaviour) {
        if (behaviour instanceof ScrollOptionBehaviour<?> option) {
            String current = "";
            String options = "";
            try {
                Enum<?> selected = option.get();
                current = selected == null ? "" : selected.name();
                options = optionNames(selected);
            } catch (RuntimeException ignored) {
                // Keep the control visible even if the option list is temporarily unavailable.
            }
            Map<String, String> metadata = new LinkedHashMap<>();
            metadata.put("value", current);
            metadata.put("options", options);
            return new ControlDescriptor(id, labelFor(id, "Selection"), ControlKind.DROPDOWN,
                    DROPDOWN, true, false, metadata);
        }
        Map<String, String> metadata = new LinkedHashMap<>();
        metadata.put("value", Integer.toString(behaviour.getValue()));
        metadata.put("options", "integer");
        return new ControlDescriptor(id, labelFor(id, "Value"), ControlKind.TEXT_FIELD,
                TEXT, true, false, metadata);
    }

    private ControlResult invokeValue(BlockEntity be, Links links, String controlId,
                                      Map<String, Object> args) {
        ScrollValueBehaviour behaviour = links.values.get(controlId);
        if (behaviour == null) {
            return ControlResult.fail("NO_SUCH_VALUE",
                    "No scroll value '" + controlId + "' on this createaddition machine");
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
                String wanted = text.trim();
                for (Enum<?> value : values) {
                    if (value.name().equalsIgnoreCase(wanted)
                            || value.toString().equalsIgnoreCase(wanted)) {
                        match = value;
                        break;
                    }
                }
            }
            if (match == null) {
                return ControlResult.fail("BAD_VALUE",
                        "Expected one of " + optionNames(current));
            }
            option.setValue(match.ordinal());
            markChanged(be);
            return ControlResult.ok(controlId + " -> " + match.name(),
                    Map.of("control", controlId, "value", match.name()));
        }

        Integer value = intObject(args, "value", "amount", "speed", "rpm", "angle");
        if (value == null) {
            return ControlResult.fail("BAD_VALUE", "An integer value is required");
        }
        behaviour.setValue(value);
        markChanged(be);
        return ControlResult.ok(controlId + " -> " + behaviour.getValue(),
                Map.of("control", controlId, "value", behaviour.getValue()));
    }

    // ------------------------------------------------------------------ links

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

    private record Links(Map<String, FilteringBehaviour> filters,
                         Map<String, ScrollValueBehaviour> values) {
    }

    // ------------------------------------------------------------------ helpers

    protected static ControlDescriptor indicator(String id, String label, String value,
                                                  Map<String, String> extra) {
        Map<String, String> metadata = new LinkedHashMap<>(extra);
        metadata.put("value", value);
        return new ControlDescriptor(id, label, ControlKind.INDICATOR, Set.of(),
                true, false, metadata);
    }

    protected static ControlDescriptor slider(String id, String label, int value,
                                              int min, int max, Map<String, String> extra) {
        Map<String, String> metadata = new LinkedHashMap<>(extra);
        metadata.put("value", Integer.toString(value));
        metadata.put("min", Integer.toString(min));
        metadata.put("max", Integer.toString(max));
        metadata.put("step", "1");
        return new ControlDescriptor(id, label, ControlKind.SLIDER, SLIDER,
                true, false, metadata);
    }

    protected static ControlDescriptor toggle(String id, String label, boolean value) {
        return new ControlDescriptor(id, label, ControlKind.TOGGLE, TOGGLE, true, false,
                Map.of("value", Boolean.toString(value)));
    }

    protected static ControlDescriptor button(String id, String label, boolean destructive) {
        return new ControlDescriptor(id, label, ControlKind.BUTTON, BUTTON,
                true, destructive, Map.of());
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

    protected static ServerPlayer player(MachineContext context) {
        ServerLevel level = context.level(ServerLevel.class);
        return level == null ? null : ServerGuard.actor(context, level);
    }

    protected static void markChanged(BlockEntity be) {
        be.setChanged();
        if (be instanceof SmartBlockEntity smart) {
            smart.notifyUpdate();
        } else if (be.getLevel() != null) {
            BlockState state = be.getBlockState();
            be.getLevel().sendBlockUpdated(be.getBlockPos(), state, state, 3);
        }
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
        Enum<?>[] values = current.getDeclaringClass().getEnumConstants();
        List<String> names = new ArrayList<>();
        for (Enum<?> value : values) {
            names.add(value.name());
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

    protected static String firstString(Map<String, Object> args, String... keys) {
        for (String key : keys) {
            Object value = args.get(key);
            if (value != null) {
                return String.valueOf(value);
            }
        }
        return null;
    }

    protected static int intArgument(Map<String, Object> args, int fallback, String... keys) {
        Integer value = intObject(args, keys);
        return value == null ? fallback : value;
    }

    protected static Integer intObject(Map<String, Object> args, String... keys) {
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

    protected static boolean boolArgument(Map<String, Object> args, boolean fallback) {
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

    protected static String trim(float value) {
        if (Math.abs(value - Math.round(value)) < 0.001F) {
            return Integer.toString(Math.round(value));
        }
        return String.format(Locale.ROOT, "%.2f", value);
    }

    private record ParsedItem(ItemStack stack, String error) {
    }
}
