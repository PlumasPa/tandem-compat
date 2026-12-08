package com.tandem.compat.create.neoforge.mc1_21_1;

import com.simibubi.create.content.kinetics.base.KineticBlockEntity;
import com.simibubi.create.content.kinetics.belt.BeltBlockEntity;
import com.simibubi.create.content.kinetics.chainConveyor.ChainConveyorBlockEntity;
import com.simibubi.create.content.kinetics.crank.ValveHandleBlockEntity;
import com.simibubi.create.content.kinetics.deployer.DeployerBlockEntity;
import com.simibubi.create.content.kinetics.gauge.StressGaugeBlockEntity;
import com.simibubi.create.content.kinetics.mechanicalArm.ArmBlockEntity;
import com.simibubi.create.content.kinetics.motor.CreativeMotorBlockEntity;
import com.simibubi.create.content.kinetics.press.MechanicalPressBlockEntity;
import com.simibubi.create.content.kinetics.speedController.SpeedControllerBlockEntity;
import com.simibubi.create.content.kinetics.transmission.sequencer.Instruction;
import com.simibubi.create.content.kinetics.transmission.sequencer.InstructionSpeedModifiers;
import com.simibubi.create.content.kinetics.transmission.sequencer.SequencedGearshiftBlockEntity;
import com.simibubi.create.content.kinetics.transmission.sequencer.SequencerInstructions;
import com.simibubi.create.content.logistics.BigItemStack;
import com.simibubi.create.content.logistics.chute.ChuteBlockEntity;
import com.simibubi.create.content.logistics.depot.EjectorBlockEntity;
import com.simibubi.create.content.logistics.factoryBoard.FactoryPanelBehaviour;
import com.simibubi.create.content.logistics.packagePort.PackagePortBlockEntity;
import com.simibubi.create.content.logistics.packager.InventorySummary;
import com.simibubi.create.content.logistics.packager.PackagerBlockEntity;
import com.simibubi.create.content.logistics.redstoneRequester.RedstoneRequesterBlockEntity;
import com.simibubi.create.content.logistics.stockTicker.PackageOrderWithCrafts;
import com.simibubi.create.content.logistics.stockTicker.StockTickerBlockEntity;
import com.simibubi.create.content.logistics.tunnel.BrassTunnelBlockEntity;
import com.simibubi.create.content.schematics.cannon.SchematicannonBlockEntity;
import com.simibubi.create.content.schematics.table.SchematicTableBlockEntity;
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

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;

/**
 * Tandem controls for Create 6.0.x (NeoForge 1.21.1).
 *
 * <p>Only public, server-executable APIs are used. Control ids describe intent, never GUI
 * pixels:</p>
 * <ul>
 *   <li>{@code create.motor.speed}, {@code create.speed_controller.speed},
 *       {@code create.valve.angle}, {@code create.arm.selection_mode} and generic
 *       {@code create.value.<behaviour>} &mdash; scroll-value settings;</li>
 *   <li>{@code create.filter.<behaviour>} plus {@code .amount}/{@code .mode}, and
 *       {@code create.filter.<side>} on brass tunnels &mdash; filter slots;</li>
 *   <li>{@code create.sequencer.*} &mdash; sequenced gearshift instruction list;</li>
 *   <li>{@code create.schematicannon.*} and {@code create.schematic_table.*} &mdash; blueprint
 *       cannon options and table status;</li>
 *   <li>{@code create.package_port.*}, {@code create.redstone_requester.*},
 *       {@code create.stock_ticker.*}, {@code create.packager.*} &mdash; logistics addresses,
 *       requests and stock summaries;</li>
 *   <li>{@code create.belt.*}, {@code create.chute.*}, {@code create.chain_conveyor.*},
 *       {@code create.ejector.*}, {@code create.press.mode}, {@code create.manufacturer.stress}
 *       &mdash; telemetry and safe actions.</li>
 * </ul>
 *
 * <p>No NBT is written, no client packet is forged and no GUI is clicked. Recipe-grid editing
 * (mechanical crafter), arm interaction-point linking, chain-conveyor link creation (which costs
 * chain items) and schematic upload/placement remain {@code GUI_UNSUPPORTED}.</p>
 */
final class CreateControlProvider implements MachineControlProvider {
    private static final String FILTER = "create.filter.";
    private static final String VALUE = "create.value.";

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

    CreateControlProvider(String providerId, String targetModId, String adapterVersion,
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
        return be != null && be.getClass().getName().startsWith("com.simibubi.create.");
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
            return List.of(new ControlDescriptor("create.status", "Create machine", ControlKind.INDICATOR,
                    Set.of(), false, false, metadata));
        }
    }

    private List<ControlDescriptor> describeUnsafe(BlockEntity be) {
        List<ControlDescriptor> controls = new ArrayList<>();
        Links links = links(be);

        controls.add(indicator("create.block", "Create block",
                blockId(be), Map.of("block_entity", be.getClass().getSimpleName())));

        if (be instanceof KineticBlockEntity kinetic) {
            Map<String, String> metadata = new LinkedHashMap<>();
            metadata.put("unit", "rpm");
            metadata.put("theoretical", Float.toString(kinetic.getTheoreticalSpeed()));
            metadata.put("overstressed", Boolean.toString(kinetic.isOverStressed()));
            controls.add(new ControlDescriptor("create.kinetic.speed", "Kinetic speed",
                    ControlKind.INDICATOR, Set.of(), true, false, metadata));
        }
        if (be instanceof StressGaugeBlockEntity gauge) {
            controls.add(indicator("create.stress_gauge.stress", "Network stress",
                    trim(gauge.getNetworkStress()) + " / " + trim(gauge.getNetworkCapacity()),
                    Map.of("stress", Float.toString(gauge.getNetworkStress()),
                            "capacity", Float.toString(gauge.getNetworkCapacity()))));
        }

        for (Map.Entry<String, FilteringBehaviour> entry : links.filters.entrySet()) {
            controls.add(filterControl(entry.getKey(), entry.getValue()));
            controls.add(filterAmountControl(entry.getKey(), entry.getValue()));
            controls.add(filterModeControl(entry.getKey(), entry.getValue()));
        }
        for (Map.Entry<String, ScrollValueBehaviour> entry : links.values.entrySet()) {
            controls.add(valueControl(be, entry.getKey(), entry.getValue()));
        }

        if (be instanceof SequencedGearshiftBlockEntity sequencer) {
            controls.addAll(sequencerControls(sequencer));
        }
        if (be instanceof DeployerBlockEntity) {
            controls.add(new ControlDescriptor("create.deployer.toggle_mode", "Toggle deployer mode",
                    ControlKind.BUTTON, BUTTON, true, false,
                    Map.of("note", "Create exposes changeMode() but not the current mode")));
        }
        if (be instanceof MechanicalPressBlockEntity press && press.pressingBehaviour != null
                && press.pressingBehaviour.mode != null) {
            controls.add(indicator("create.press.mode", "Press mode",
                    press.pressingBehaviour.mode.name(), Map.of()));
        }
        if (be instanceof BeltBlockEntity belt) {
            controls.addAll(beltControls(belt));
        }
        if (be instanceof ChuteBlockEntity chute) {
            ItemStack item = chute.getItem();
            controls.add(indicator("create.chute.item", "Chute item",
                    item == null || item.isEmpty() ? ""
                            : BuiltInRegistries.ITEM.getKey(item.getItem()) + " x" + item.getCount(),
                    Map.of()));
        }
        if (be instanceof ChainConveyorBlockEntity conveyor) {
            controls.addAll(chainConveyorControls(conveyor));
        }
        if (be instanceof EjectorBlockEntity ejector) {
            controls.addAll(ejectorControls(ejector));
        }
        if (be instanceof SchematicannonBlockEntity cannon) {
            controls.addAll(schematicannonControls(cannon));
        }
        if (be instanceof SchematicTableBlockEntity table) {
            controls.addAll(schematicTableControls(table));
        }
        if (be instanceof PackagePortBlockEntity port) {
            controls.addAll(packagePortControls(port));
        }
        if (be instanceof RedstoneRequesterBlockEntity requester) {
            controls.addAll(redstoneRequesterControls(requester));
        }
        if (be instanceof StockTickerBlockEntity ticker) {
            controls.addAll(stockTickerControls(ticker));
        }
        if (be instanceof PackagerBlockEntity packager) {
            controls.addAll(packagerControls(packager));
        }
        if (be instanceof SmartBlockEntity smart) {
            for (BlockEntityBehaviour behaviour : smart.getAllBehaviours()) {
                if (behaviour instanceof FactoryPanelBehaviour panel) {
                    controls.addAll(factoryPanelControls(panel));
                }
            }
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
        BlockEntity be = context.blockEntity(BlockEntity.class);
        if (be == null || !be.getClass().getName().startsWith("com.simibubi.create.")) {
            return ControlResult.fail("CREATE_NOT_SUPPORTED",
                    "Block entity is not a supported Create machine");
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
            ControlResult special = invokeSpecial(context, be, controlId, action, args);
            if (special != null) {
                return special;
            }
        } catch (RuntimeException error) {
            return ControlResult.fail("CREATE_ERROR",
                    error.getClass().getSimpleName()
                            + (error.getMessage() == null ? "" : ": " + error.getMessage()));
        }
        return ControlResult.fail("UNKNOWN_CONTROL",
                "Unknown Create control '" + controlId + "'");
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
                    "No filter control '" + controlId + "' on this Create machine");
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
            return ControlResult.ok("filter cleared",
                    Map.of("control", base, "value", ""));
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
                // Keep the control visible even if one option list is temporarily unavailable.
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
        int[] range = rangeFor(be, id);
        if (range == null) {
            metadata.put("options", "integer");
            return new ControlDescriptor(id, labelFor(id, "Value"), ControlKind.TEXT_FIELD,
                    TEXT, true, false, metadata);
        }
        metadata.put("min", Integer.toString(range[0]));
        metadata.put("max", Integer.toString(range[1]));
        return new ControlDescriptor(id, labelFor(id, "Value"), ControlKind.SLIDER,
                SLIDER, true, false, metadata);
    }

    private ControlResult invokeValue(MachineContext context, BlockEntity be, Links links,
                                      String controlId, Map<String, Object> args) {
        ScrollValueBehaviour behaviour = links.values.get(controlId);
        if (behaviour == null) {
            return ControlResult.fail("NO_SUCH_VALUE",
                    "No scroll value '" + controlId + "' on this Create machine");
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

    private static int[] rangeFor(BlockEntity be, String id) {
        if ("create.motor.speed".equals(id)) {
            return new int[]{0, 256};
        }
        if ("create.speed_controller.speed".equals(id)) {
            return new int[]{-256, 256};
        }
        if ("create.valve.angle".equals(id)) {
            return new int[]{0, 360};
        }
        return null;
    }

    // ------------------------------------------------------------------ sequenced gearshift

    private static List<ControlDescriptor> sequencerControls(SequencedGearshiftBlockEntity sequencer) {
        List<ControlDescriptor> controls = new ArrayList<>();
        int count = sequencer.getInstructions() == null ? 0 : sequencer.getInstructions().size();
        controls.add(indicator("create.sequencer.count", "Sequencer instructions",
                Integer.toString(count), Map.of("count", Integer.toString(count))));
        controls.add(new ControlDescriptor("create.sequencer.add", "Add instruction",
                ControlKind.CUSTOM, Set.of(ControlAction.CUSTOM), true, false,
                Map.of("arguments", "type,value,speed",
                        "types", "TURN_ANGLE,TURN_DISTANCE,DELAY,AWAIT,END",
                        "speeds", "FORWARD_FAST,FORWARD,BACK,BACK_FAST")));
        controls.add(new ControlDescriptor("create.sequencer.remove_last", "Remove last instruction",
                ControlKind.BUTTON, BUTTON, count > 1, true, Map.of()));
        controls.add(new ControlDescriptor("create.sequencer.reset", "Reset instructions",
                ControlKind.BUTTON, BUTTON, true, true, Map.of()));
        controls.add(new ControlDescriptor("create.sequencer.run", "Run sequence",
                ControlKind.BUTTON, BUTTON, true, false, Map.of()));
        return controls;
    }

    private ControlResult invokeSequencer(BlockEntity be, String controlId,
                                          Map<String, Object> args) {
        if (!(be instanceof SequencedGearshiftBlockEntity sequencer)) {
            return ControlResult.fail("NOT_SEQUENCER", "Block entity is not a sequenced gearshift");
        }
        var instructions = sequencer.getInstructions();
        if (instructions == null) {
            return ControlResult.fail("VALUE_UNAVAILABLE", "Instruction list is not available");
        }
        if ("create.sequencer.run".equals(controlId)) {
            sequencer.risingFlank();
            markChanged(be);
            return ControlResult.ok("sequence started", Map.of());
        }
        if ("create.sequencer.reset".equals(controlId)) {
            instructions.clear();
            instructions.addAll(Instruction.createDefault());
            markChanged(be);
            return ControlResult.ok("instructions reset", Map.of("count", instructions.size()));
        }
        if ("create.sequencer.remove_last".equals(controlId)) {
            if (instructions.size() <= 1) {
                return ControlResult.fail("OUT_OF_RANGE", "No removable instruction remains");
            }
            // Create keeps END as the final instruction; remove the one before it.
            instructions.remove(instructions.size() - 2);
            markChanged(be);
            return ControlResult.ok("instruction removed", Map.of("count", instructions.size()));
        }
        if (!"create.sequencer.add".equals(controlId)) {
            return null;
        }
        String typeText = firstString(args, "type", "instruction");
        if (typeText == null) {
            return ControlResult.fail("BAD_VALUE", "Instruction type is required");
        }
        SequencerInstructions type;
        try {
            type = SequencerInstructions.valueOf(typeText.trim().toUpperCase(Locale.ROOT));
        } catch (IllegalArgumentException error) {
            return ControlResult.fail("BAD_VALUE", "Unknown instruction type '" + typeText + "'");
        }
        int value = intArgument(args, type.defaultValue, "value", "amount", "parameter");
        value = Math.max(0, Math.min(value, type.maxValue));
        InstructionSpeedModifiers speed = InstructionSpeedModifiers.FORWARD;
        String speedText = firstString(args, "speed", "modifier");
        if (speedText != null) {
            try {
                speed = InstructionSpeedModifiers.valueOf(
                        speedText.trim().toUpperCase(Locale.ROOT));
            } catch (IllegalArgumentException error) {
                return ControlResult.fail("BAD_VALUE", "Unknown speed modifier '" + speedText + "'");
            }
        }
        Instruction instruction = new Instruction(type, speed, value);
        if (instructions.isEmpty()) {
            instructions.add(instruction);
        } else {
            instructions.add(instructions.size() - 1, instruction);
        }
        markChanged(be);
        return ControlResult.ok("instruction added: " + type.name(),
                Map.of("type", type.name(), "value", value, "speed", speed.name(),
                        "count", instructions.size()));
    }

    // ------------------------------------------------------------------ schematic cannon / table

    private static List<ControlDescriptor> schematicannonControls(SchematicannonBlockEntity cannon) {
        List<ControlDescriptor> controls = new ArrayList<>();
        Map<String, String> mode = new LinkedHashMap<>();
        mode.put("value", Integer.toString(cannon.replaceMode));
        mode.put("options", "dont_replace,replace_solid,replace_any,replace_empty");
        controls.add(new ControlDescriptor("create.schematicannon.replace_mode", "Replace mode",
                ControlKind.DROPDOWN, DROPDOWN, true, false, mode));
        controls.add(new ControlDescriptor("create.schematicannon.skip_missing", "Skip missing items",
                ControlKind.TOGGLE, TOGGLE, true, false,
                Map.of("value", Boolean.toString(cannon.skipMissing))));
        controls.add(new ControlDescriptor("create.schematicannon.replace_block_entities",
                "Replace block entities", ControlKind.TOGGLE, TOGGLE, true, false,
                Map.of("value", Boolean.toString(cannon.replaceBlockEntities))));
        controls.add(indicator("create.schematicannon.state", "Schematicannon state",
                cannon.state == null ? "" : cannon.state.name(), Map.of()));
        controls.add(indicator("create.schematicannon.progress", "Printing progress",
                cannon.blocksPlaced + " / " + cannon.blocksToPlace,
                Map.of("placed", Integer.toString(cannon.blocksPlaced),
                        "total", Integer.toString(cannon.blocksToPlace),
                        "progress", Float.toString(cannon.schematicProgress))));
        controls.add(indicator("create.schematicannon.fuel", "Gunpowder fuel",
                Integer.toString(cannon.remainingFuel),
                Map.of("shots_per_gunpowder",
                        Integer.toString(cannon.getShotsPerGunpowder()))));
        if (cannon.statusMsg != null && !cannon.statusMsg.isBlank()) {
            controls.add(indicator("create.schematicannon.status", "Schematicannon status",
                    cannon.statusMsg, Map.of()));
        }
        controls.add(new ControlDescriptor("create.schematicannon.play", "Play",
                ControlKind.BUTTON, BUTTON, true, false, Map.of()));
        controls.add(new ControlDescriptor("create.schematicannon.pause", "Pause",
                ControlKind.BUTTON, BUTTON, true, false, Map.of()));
        controls.add(new ControlDescriptor("create.schematicannon.stop", "Stop",
                ControlKind.BUTTON, BUTTON, true, false, Map.of()));
        return controls;
    }

    private static List<ControlDescriptor> schematicTableControls(SchematicTableBlockEntity table) {
        List<ControlDescriptor> controls = new ArrayList<>();
        controls.add(indicator("create.schematic_table.uploading", "Uploading",
                Boolean.toString(table.isUploading), Map.of()));
        controls.add(indicator("create.schematic_table.schematic", "Uploaded schematic",
                table.uploadingSchematic == null ? "" : table.uploadingSchematic, Map.of()));
        controls.add(indicator("create.schematic_table.progress", "Upload progress",
                Float.toString(table.uploadingProgress), Map.of()));
        return controls;
    }

    private ControlResult invokeSchematicannon(BlockEntity be, String controlId,
                                               Map<String, Object> args) {
        if (!(be instanceof SchematicannonBlockEntity cannon)) {
            return null;
        }
        switch (controlId) {
            case "create.schematicannon.replace_mode" -> {
                String text = firstString(args, "value", "text", "mode", "option");
                Integer index = intObject(args, "index");
                int mode;
                if (index != null) {
                    mode = index;
                } else if (text != null) {
                    mode = switch (text.trim().toLowerCase(Locale.ROOT)) {
                        case "dont_replace", "dont", "none", "0" -> 0;
                        case "replace_solid", "solid", "1" -> 1;
                        case "replace_any", "any", "2" -> 2;
                        case "replace_empty", "empty", "3" -> 3;
                        default -> -1;
                    };
                } else {
                    return ControlResult.fail("BAD_VALUE", "Expected a replace mode");
                }
                if (mode < 0 || mode > 3) {
                    return ControlResult.fail("BAD_VALUE",
                            "Replace mode must be 0..3 or dont_replace/replace_solid/replace_any/replace_empty");
                }
                cannon.replaceMode = mode;
                cannon.sendUpdate = true;
                markChanged(be);
                return ControlResult.ok("replace mode -> " + mode, Map.of("value", mode));
            }
            case "create.schematicannon.skip_missing" -> {
                boolean value = boolArgument(args, !cannon.skipMissing);
                cannon.skipMissing = value;
                cannon.sendUpdate = true;
                markChanged(be);
                return ControlResult.ok("skip_missing -> " + value, Map.of("value", value));
            }
            case "create.schematicannon.replace_block_entities" -> {
                boolean value = boolArgument(args, !cannon.replaceBlockEntities);
                cannon.replaceBlockEntities = value;
                cannon.sendUpdate = true;
                markChanged(be);
                return ControlResult.ok("replace_block_entities -> " + value,
                        Map.of("value", value));
            }
            case "create.schematicannon.play" -> {
                cannon.state = SchematicannonBlockEntity.State.RUNNING;
                cannon.statusMsg = "running";
                cannon.sendUpdate = true;
                markChanged(be);
                return ControlResult.ok("schematicannon running", Map.of());
            }
            case "create.schematicannon.pause" -> {
                cannon.state = SchematicannonBlockEntity.State.PAUSED;
                cannon.statusMsg = "paused";
                cannon.sendUpdate = true;
                markChanged(be);
                return ControlResult.ok("schematicannon paused", Map.of());
            }
            case "create.schematicannon.stop" -> {
                cannon.state = SchematicannonBlockEntity.State.STOPPED;
                cannon.statusMsg = "stopped";
                cannon.sendUpdate = true;
                markChanged(be);
                return ControlResult.ok("schematicannon stopped", Map.of());
            }
            default -> {
                return null;
            }
        }
    }

    // ------------------------------------------------------------------ logistics

    private static List<ControlDescriptor> packagePortControls(PackagePortBlockEntity port) {
        List<ControlDescriptor> controls = new ArrayList<>();
        controls.add(new ControlDescriptor("create.package_port.accepts_packages",
                "Accepts packages", ControlKind.TOGGLE, TOGGLE, true, false,
                Map.of("value", Boolean.toString(port.acceptsPackages))));
        Map<String, String> address = new LinkedHashMap<>();
        address.put("value", port.addressFilter == null ? "" : port.addressFilter);
        address.put("options", "text");
        controls.add(new ControlDescriptor("create.package_port.address",
                "Package address filter", ControlKind.TEXT_FIELD, TEXT, true, false, address));
        String target = port.target == null ? "none" : port.target.getClass().getSimpleName();
        controls.add(indicator("create.package_port.target", "Package port target", target,
                Map.of("target", target, "filter", port.getFilterString())));
        return controls;
    }

    private ControlResult invokePackagePort(BlockEntity be, String controlId,
                                            Map<String, Object> args) {
        if (!(be instanceof PackagePortBlockEntity port)) {
            return null;
        }
        if ("create.package_port.accepts_packages".equals(controlId)) {
            boolean value = boolArgument(args, !port.acceptsPackages);
            port.acceptsPackages = value;
            port.filterChanged();
            markChanged(be);
            return ControlResult.ok("accepts_packages -> " + value, Map.of("value", value));
        }
        if ("create.package_port.address".equals(controlId)) {
            String text = firstString(args, "value", "text", "address", "filter");
            if (text == null) {
                return ControlResult.fail("BAD_VALUE", "An address string is required");
            }
            String address = text.trim();
            if (address.length() > 64) {
                return ControlResult.fail("BAD_VALUE", "Address must be at most 64 characters");
            }
            port.addressFilter = address;
            port.filterChanged();
            markChanged(be);
            return ControlResult.ok("address -> '" + address + "'", Map.of("value", address));
        }
        return null;
    }

    private static List<ControlDescriptor> redstoneRequesterControls(
            RedstoneRequesterBlockEntity requester) {
        List<ControlDescriptor> controls = new ArrayList<>();
        controls.add(new ControlDescriptor("create.redstone_requester.allow_partial",
                "Allow partial requests", ControlKind.TOGGLE, TOGGLE, true, false,
                Map.of("value", Boolean.toString(requester.allowPartialRequests))));
        Map<String, String> address = new LinkedHashMap<>();
        address.put("value", requester.encodedTargetAdress == null
                ? "" : requester.encodedTargetAdress);
        address.put("options", "text");
        controls.add(new ControlDescriptor("create.redstone_requester.target_address",
                "Request target address", ControlKind.TEXT_FIELD, TEXT, true, false, address));
        controls.add(indicator("create.redstone_requester.request", "Encoded request",
                requestSummary(requester.encodedRequest),
                Map.of("last_succeeded", Boolean.toString(requester.lastRequestSucceeded))));
        controls.add(new ControlDescriptor("create.redstone_requester.add_item",
                "Add requested item", ControlKind.CUSTOM, Set.of(ControlAction.CUSTOM), true, false,
                Map.of("arguments", "item,amount")));
        controls.add(new ControlDescriptor("create.redstone_requester.clear_request",
                "Clear requested items", ControlKind.BUTTON, BUTTON, true, true, Map.of()));
        controls.add(new ControlDescriptor("create.redstone_requester.trigger",
                "Trigger request", ControlKind.BUTTON, BUTTON, true, false, Map.of()));
        return controls;
    }

    private ControlResult invokeRedstoneRequester(BlockEntity be, String controlId,
                                                  Map<String, Object> args) {
        if (!(be instanceof RedstoneRequesterBlockEntity requester)) {
            return null;
        }
        switch (controlId) {
            case "create.redstone_requester.allow_partial" -> {
                boolean value = boolArgument(args, !requester.allowPartialRequests);
                requester.allowPartialRequests = value;
                markChanged(be);
                return ControlResult.ok("allow_partial -> " + value, Map.of("value", value));
            }
            case "create.redstone_requester.target_address" -> {
                String text = firstString(args, "value", "text", "address");
                if (text == null) {
                    return ControlResult.fail("BAD_VALUE", "An address string is required");
                }
                String address = text.trim();
                if (address.length() > 64) {
                    return ControlResult.fail("BAD_VALUE", "Address must be at most 64 characters");
                }
                requester.encodedTargetAdress = address;
                markChanged(be);
                return ControlResult.ok("target_address -> '" + address + "'",
                        Map.of("value", address));
            }
            case "create.redstone_requester.add_item" -> {
                String text = firstString(args, "item", "value", "text", "id");
                if (text == null) {
                    return ControlResult.fail("BAD_VALUE", "An item id is required");
                }
                int amount = intArgument(args, 1, "amount", "count");
                ParsedItem parsed = parseItem(text, amount);
                if (parsed.error() != null) {
                    return ControlResult.fail("BAD_VALUE", parsed.error());
                }
                List<BigItemStack> stacks = new ArrayList<>();
                if (requester.encodedRequest != null) {
                    for (BigItemStack existing : requester.encodedRequest.stacks()) {
                        stacks.add(existing == null ? null : new BigItemStack(
                                existing.stack.copy(), existing.count));
                    }
                    stacks.removeIf(java.util.Objects::isNull);
                }
                stacks.add(new BigItemStack(parsed.stack().copy(), Math.max(1, amount)));
                requester.encodedRequest = PackageOrderWithCrafts.simple(stacks);
                markChanged(be);
                return ControlResult.ok("request item added: " + text + " x" + amount,
                        Map.of("item", text, "amount", amount,
                                "entries", stacks.size()));
            }
            case "create.redstone_requester.clear_request" -> {
                requester.encodedRequest = PackageOrderWithCrafts.empty();
                markChanged(be);
                return ControlResult.ok("request cleared", Map.of());
            }
            case "create.redstone_requester.trigger" -> {
                requester.triggerRequest();
                markChanged(be);
                return ControlResult.ok("request triggered",
                        Map.of("last_succeeded", requester.lastRequestSucceeded));
            }
            default -> {
                return null;
            }
        }
    }

    private static List<ControlDescriptor> stockTickerControls(StockTickerBlockEntity ticker) {
        InventorySummary summary = ticker.getRecentSummary();
        int total = summary == null ? 0 : summary.getTotalCount();
        int stacks = summary == null ? 0 : summary.getStacks().size();
        List<ControlDescriptor> controls = new ArrayList<>();
        controls.add(indicator("create.stock_ticker.stock", "Stock summary",
                total + " items / " + stacks + " types",
                Map.of("total", Integer.toString(total), "types", Integer.toString(stacks))));
        controls.add(indicator("create.stock_ticker.links", "Contributing links",
                Integer.toString(summary == null ? 0 : summary.contributingLinks),
                Map.of("keeper", Boolean.toString(ticker.isKeeperPresent()))));
        return controls;
    }

    private static List<ControlDescriptor> packagerControls(PackagerBlockEntity packager) {
        String address = Boolean.TRUE.equals(packager.hasCustomComputerAddress)
                ? packager.customComputerAddress : packager.signBasedAddress;
        List<ControlDescriptor> controls = new ArrayList<>();
        controls.add(indicator("create.packager.address", "Packager address",
                address == null ? "" : address,
                Map.of("sign", packager.signBasedAddress == null ? "" : packager.signBasedAddress,
                        "custom", Boolean.toString(Boolean.TRUE.equals(
                                packager.hasCustomComputerAddress)))));
        controls.add(indicator("create.packager.redstone", "Redstone powered",
                Boolean.toString(packager.redstonePowered), Map.of()));
        controls.add(new ControlDescriptor("create.packager.trigger_stock_check",
                "Trigger stock check", ControlKind.BUTTON, BUTTON, true, false, Map.of()));
        return controls;
    }

    // ------------------------------------------------------------------ factory panels

    private static List<ControlDescriptor> factoryPanelControls(FactoryPanelBehaviour panel) {
        String slot = panel.slot == null ? "panel" : panel.slot.name().toLowerCase(Locale.ROOT);
        String prefix = "create.factory_panel." + slot + ".";
        List<ControlDescriptor> controls = new ArrayList<>();
        controls.add(new ControlDescriptor(prefix + "enabled", "Panel enabled",
                ControlKind.TOGGLE, TOGGLE, true, false,
                Map.of("value", Boolean.toString(panel.isActive()))));
        controls.add(indicator(prefix + "address", "Panel recipe address",
                panel.recipeAddress == null ? "" : panel.recipeAddress,
                Map.of("output", Integer.toString(panel.recipeOutput))));
        controls.add(indicator(prefix + "status", "Panel status",
                panel.satisfied ? "satisfied" : panel.promisedSatisfied ? "promised" : "waiting",
                Map.of("satisfied", Boolean.toString(panel.satisfied),
                        "promised", Boolean.toString(panel.promisedSatisfied),
                        "waiting", Boolean.toString(panel.waitingForNetwork))));
        return controls;
    }

    private ControlResult invokeFactoryPanel(BlockEntity be, String controlId,
                                             Map<String, Object> args) {
        if (!(be instanceof SmartBlockEntity smart)) {
            return null;
        }
        for (BlockEntityBehaviour behaviour : smart.getAllBehaviours()) {
            if (!(behaviour instanceof FactoryPanelBehaviour panel)) {
                continue;
            }
            String slot = panel.slot == null ? "panel" : panel.slot.name().toLowerCase(Locale.ROOT);
            if (!controlId.equals("create.factory_panel." + slot + ".enabled")) {
                continue;
            }
            boolean value = boolArgument(args, !panel.isActive());
            if (value) {
                panel.enable();
            } else {
                panel.disable();
            }
            markChanged(be);
            return ControlResult.ok("factory panel " + slot + " enabled -> " + value,
                    Map.of("value", value));
        }
        return null;
    }

    // ------------------------------------------------------------------ telemetry / safe actions

    private static List<ControlDescriptor> beltControls(BeltBlockEntity belt) {
        List<ControlDescriptor> controls = new ArrayList<>();
        controls.add(indicator("create.belt.speed", "Belt speed",
                trim(belt.getDirectionAwareBeltMovementSpeed()) + " rpm",
                Map.of("unit", "rpm", "absolute", Float.toString(belt.getBeltMovementSpeed()))));
        int items = 0;
        if (belt.getInventory() != null && belt.getInventory().getTransportedItems() != null) {
            items = belt.getInventory().getTransportedItems().size();
        }
        controls.add(indicator("create.belt.items", "Transported items",
                Integer.toString(items), Map.of("count", Integer.toString(items))));
        controls.add(indicator("create.belt.casing", "Belt casing",
                belt.casing == null ? "" : belt.casing.name(),
                Map.of("covered", Boolean.toString(belt.covered))));
        controls.add(indicator("create.belt.direction", "Belt movement",
                belt.getMovementFacing() == null ? "" : belt.getMovementFacing().getName(),
                Map.of()));
        return controls;
    }

    private static List<ControlDescriptor> chainConveyorControls(ChainConveyorBlockEntity conveyor) {
        int connections = conveyor.connections == null ? 0 : conveyor.connections.size();
        int packages = 0;
        if (conveyor.getLoopingPackages() != null) {
            packages += conveyor.getLoopingPackages().size();
        }
        if (conveyor.getTravellingPackages() != null) {
            for (List<?> list : conveyor.getTravellingPackages().values()) {
                if (list != null) {
                    packages += list.size();
                }
            }
        }
        List<ControlDescriptor> controls = new ArrayList<>();
        controls.add(indicator("create.chain_conveyor.connections", "Chain connections",
                Integer.toString(connections), Map.of("count", Integer.toString(connections))));
        controls.add(indicator("create.chain_conveyor.packages", "Packages on chain",
                Integer.toString(packages), Map.of("count", Integer.toString(packages))));
        controls.add(indicator("create.chain_conveyor.reversed", "Reversed",
                Boolean.toString(conveyor.reversed), Map.of()));
        controls.add(new ControlDescriptor("create.chain_conveyor.disconnect",
                "Disconnect chain", ControlKind.CUSTOM, Set.of(ControlAction.CUSTOM), true, true,
                Map.of("arguments", "x,y,z")));
        return controls;
    }

    private ControlResult invokeChainConveyor(BlockEntity be, String controlId,
                                              Map<String, Object> args) {
        if (!(be instanceof ChainConveyorBlockEntity conveyor)
                || !"create.chain_conveyor.disconnect".equals(controlId)) {
            return null;
        }
        Integer x = intObject(args, "x");
        Integer y = intObject(args, "y");
        Integer z = intObject(args, "z");
        if (x == null || y == null || z == null) {
            return ControlResult.fail("BAD_VALUE", "x, y and z are required");
        }
        BlockPos target = new BlockPos(x, y, z);
        boolean removed = conveyor.removeConnectionTo(target);
        if (!removed) {
            return ControlResult.fail("NO_SUCH_CONNECTION",
                    "No chain connection to " + target.toShortString());
        }
        markChanged(be);
        return ControlResult.ok("chain connection removed",
                Map.of("x", x, "y", y, "z", z));
    }

    private static List<ControlDescriptor> ejectorControls(EjectorBlockEntity ejector) {
        List<ControlDescriptor> controls = new ArrayList<>();
        controls.add(new ControlDescriptor("create.ejector.activate", "Activate ejector",
                ControlKind.BUTTON, BUTTON, true, false, Map.of()));
        BlockPos target = ejector.getTargetPosition();
        controls.add(indicator("create.ejector.target", "Ejector target",
                target == null ? "" : target.toShortString(),
                Map.of("state", ejector.getState() == null ? "" : ejector.getState().name())));
        return controls;
    }

    // ------------------------------------------------------------------ dispatch

    private ControlResult invokeSpecial(MachineContext context, BlockEntity be, String controlId,
                                        ControlAction action, Map<String, Object> args) {
        if (controlId.startsWith("create.sequencer.")) {
            return invokeSequencer(be, controlId, args);
        }
        if (controlId.startsWith("create.schematicannon.")) {
            return invokeSchematicannon(be, controlId, args);
        }
        if (controlId.startsWith("create.package_port.")) {
            return invokePackagePort(be, controlId, args);
        }
        if (controlId.startsWith("create.redstone_requester.")) {
            return invokeRedstoneRequester(be, controlId, args);
        }
        if (controlId.startsWith("create.factory_panel.")) {
            return invokeFactoryPanel(be, controlId, args);
        }
        if (controlId.startsWith("create.chain_conveyor.")) {
            return invokeChainConveyor(be, controlId, args);
        }
        if ("create.deployer.toggle_mode".equals(controlId)
                && be instanceof DeployerBlockEntity deployer) {
            deployer.changeMode();
            markChanged(be);
            return ControlResult.ok("deployer mode toggled", Map.of());
        }
        if ("create.ejector.activate".equals(controlId)
                && be instanceof EjectorBlockEntity ejector) {
            ejector.activate();
            markChanged(be);
            return ControlResult.ok("ejector activated", Map.of());
        }
        if ("create.packager.trigger_stock_check".equals(controlId)
                && be instanceof PackagerBlockEntity packager) {
            packager.triggerStockCheck();
            markChanged(be);
            return ControlResult.ok("stock check triggered", Map.of());
        }
        return null;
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
                        String id = FILTER + direction.getName();
                        filters.putIfAbsent(id, child);
                    }
                }
                continue;
            }
            if (behaviour instanceof FilteringBehaviour filter) {
                String name = sanitize(filter.getType() == null ? "filter" : filter.getType().getName());
                filters.putIfAbsent(unique(FILTER + name, filters), filter);
            } else if (behaviour instanceof ScrollValueBehaviour scroll) {
                String id = specificValueId(be, scroll);
                if (id == null) {
                    String name = sanitize(scroll.getType() == null ? "value" : scroll.getType().getName());
                    id = unique(VALUE + name, values);
                }
                values.putIfAbsent(id, scroll);
            }
        }
        return new Links(filters, values);
    }

    private static String specificValueId(BlockEntity be, ScrollValueBehaviour behaviour) {
        if (be instanceof CreativeMotorBlockEntity motor && motor.generatedSpeed == behaviour) {
            return "create.motor.speed";
        }
        if (be instanceof SpeedControllerBlockEntity controller
                && controller.targetSpeed == behaviour) {
            return "create.speed_controller.speed";
        }
        if (be instanceof ValveHandleBlockEntity valve && valve.angleInput == behaviour) {
            return "create.valve.angle";
        }
        if (be instanceof ArmBlockEntity && behaviour instanceof ScrollOptionBehaviour<?>) {
            return "create.arm.selection_mode";
        }
        if (be instanceof BrassTunnelBlockEntity && behaviour instanceof ScrollOptionBehaviour<?>) {
            return "create.brass_tunnel.mode";
        }
        return null;
    }

    private static boolean isSpecificValue(String controlId) {
        return "create.motor.speed".equals(controlId)
                || "create.speed_controller.speed".equals(controlId)
                || "create.valve.angle".equals(controlId)
                || "create.arm.selection_mode".equals(controlId)
                || "create.brass_tunnel.mode".equals(controlId);
    }

    private record Links(Map<String, FilteringBehaviour> filters,
                         Map<String, ScrollValueBehaviour> values) {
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

    private static String requestSummary(PackageOrderWithCrafts request) {
        if (request == null || request.isEmpty()) {
            return "empty";
        }
        int entries = request.stacks() == null ? 0 : request.stacks().size();
        int amount = 0;
        if (request.stacks() != null) {
            for (BigItemStack stack : request.stacks()) {
                if (stack != null) {
                    amount += stack.count;
                }
            }
        }
        return amount + " items / " + entries + " types";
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
