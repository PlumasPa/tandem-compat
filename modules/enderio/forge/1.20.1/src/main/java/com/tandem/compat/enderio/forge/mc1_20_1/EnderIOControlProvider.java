package com.tandem.compat.enderio.forge.mc1_20_1;

import com.enderio.api.io.IIOConfig;
import com.enderio.api.io.IOMode;
import com.enderio.api.misc.RedstoneControl;
import com.enderio.machines.common.blockentity.MachineState;
import com.enderio.machines.common.blockentity.MachineStateType;
import com.enderio.machines.common.blockentity.base.MachineBlockEntity;
import com.enderio.machines.common.blockentity.base.PoweredMachineBlockEntity;
import com.enderio.machines.common.io.energy.IMachineEnergyStorage;
import com.enderio.machines.common.io.item.MachineInventory;
import com.tandem.api.ControlAction;
import com.tandem.api.ControlDescriptor;
import com.tandem.api.ControlKind;
import com.tandem.api.ControlResult;
import com.tandem.api.MachineContext;
import com.tandem.api.MachineControlProvider;
import net.minecraft.core.Direction;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.entity.BlockEntity;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;

/**
 * Tandem controls for Ender IO 6.2.x (Forge 1.20.1).
 *
 * <p>Uses the public machine API only:</p>
 * <ul>
 *   <li>{@link IIOConfig} &mdash; per-side {@link IOMode} with the machine's own support checks;</li>
 *   <li>{@link RedstoneControl} on {@link MachineBlockEntity};</li>
 *   <li>public energy storage, capacitor and inventory accessors;</li>
 *   <li>the machine state set used for the GUI status overlay;</li>
 *   <li>the configurable machine range.</li>
 * </ul>
 *
 * <p>No NBT is read or written and no GUI packet is forged.</p>
 */
final class EnderIOControlProvider implements MachineControlProvider {
    private static final String PREFIX = "enderio.";
    private static final String SIDE_PREFIX = PREFIX + "side.";
    private static final String REDSTONE = PREFIX + "redstone";
    private static final String RANGE = PREFIX + "range";

    private static final Set<ControlAction> SIDE_ACTIONS =
            Set.of(ControlAction.SELECT, ControlAction.SET_VALUE, ControlAction.SUBMIT);
    private static final Set<ControlAction> RANGE_ACTIONS =
            Set.of(ControlAction.SET_VALUE, ControlAction.INCREMENT, ControlAction.DECREMENT);

    private final String providerId;
    private final String targetModId;
    private final String adapterVersion;
    private final String compiledApiVersion;

    EnderIOControlProvider(String providerId, String targetModId, String adapterVersion,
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
        return context.blockEntity(BlockEntity.class) instanceof MachineBlockEntity;
    }

    @Override
    public List<ControlDescriptor> describe(MachineContext context) {
        BlockEntity blockEntity = context == null ? null
                : context.blockEntity(BlockEntity.class);
        if (!(blockEntity instanceof MachineBlockEntity machine)) {
            return List.of();
        }
        List<ControlDescriptor> controls = new ArrayList<>();
        try {
            addSideControls(controls, machine);
            addRedstoneControls(controls, machine);
            addActivityControls(controls, machine);
            addEnergyControls(controls, machine);
            addCapacitorControls(controls, machine);
            addInventoryControls(controls, machine);
            addStateControls(controls, machine);
            addRangeControls(controls, machine);
        } catch (RuntimeException ignored) {
            // A single broken machine family must not hide the rest of the controls.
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
        BlockEntity blockEntity = context.blockEntity(BlockEntity.class);
        if (!(blockEntity instanceof MachineBlockEntity machine)) {
            return ControlResult.fail("ENDERIO_NO_MACHINE",
                    "Block entity is not an Ender IO machine");
        }
        Map<String, Object> args = arguments == null ? Map.of() : arguments;
        try {
            if (REDSTONE.equals(controlId)) {
                return invokeRedstone(machine, args);
            }
            if (RANGE.equals(controlId)) {
                return invokeRange(machine, action, args);
            }
            if (controlId.startsWith(SIDE_PREFIX)) {
                return invokeSide(machine, controlId, args);
            }
            if (controlId.startsWith(PREFIX)) {
                return ControlResult.fail("READ_ONLY", "This Ender IO control is read-only");
            }
        } catch (RuntimeException error) {
            return ControlResult.fail("ENDERIO_ERROR", describeError(error));
        }
        return ControlResult.fail("UNKNOWN_CONTROL",
                "Unknown Ender IO control '" + controlId + "'");
    }

    // ------------------------------------------------------------------ side IO

    private static void addSideControls(List<ControlDescriptor> controls,
                                        MachineBlockEntity machine) {
        IIOConfig io = machine.getIOConfig();
        if (io == null) {
            return;
        }
        for (Direction side : Direction.values()) {
            List<String> options = supportedModes(io, side);
            if (options.isEmpty()) {
                continue;
            }
            Map<String, String> metadata = new LinkedHashMap<>();
            metadata.put("value", modeName(io.getMode(side)));
            metadata.put("options", String.join(",", options));
            metadata.put("side", side.getName());
            metadata.put("scope", "side");
            controls.add(new ControlDescriptor(SIDE_PREFIX + side.getName(),
                    "Side " + side.getName(), ControlKind.DROPDOWN, SIDE_ACTIONS,
                    true, false, metadata));
        }
    }

    private static List<String> supportedModes(IIOConfig io, Direction side) {
        List<String> options = new ArrayList<>();
        for (IOMode mode : IOMode.values()) {
            if (io.supportsMode(side, mode)) {
                options.add(modeName(mode));
            }
        }
        return options;
    }

    private static ControlResult invokeSide(MachineBlockEntity machine, String controlId,
                                            Map<String, Object> args) {
        IIOConfig io = machine.getIOConfig();
        if (io == null) {
            return ControlResult.fail("ENDERIO_NO_IO_CONFIG",
                    "Machine does not expose an IO configuration");
        }
        String sideName = controlId.substring(SIDE_PREFIX.length());
        Direction side = Direction.byName(sideName);
        if (side == null) {
            return ControlResult.fail("UNKNOWN_SIDE", "Unknown side '" + sideName + "'");
        }
        String text = firstString(args, "value", "text", "mode", "io_mode");
        if (text == null || text.isBlank()) {
            return ControlResult.fail("BAD_VALUE", "An IO mode is required");
        }
        IOMode mode = parseMode(text);
        if (mode == null) {
            return ControlResult.fail("BAD_VALUE", "Unknown IO mode '" + text + "'");
        }
        if (!io.supportsMode(side, mode)) {
            return ControlResult.fail("UNSUPPORTED_VALUE",
                    "IO mode '" + modeName(mode) + "' is not supported on side "
                            + side.getName());
        }
        io.setMode(side, mode);
        machine.setChanged();
        Map<String, Object> data = new LinkedHashMap<>();
        data.put("control", controlId);
        data.put("side", side.getName());
        data.put("value", modeName(mode));
        return ControlResult.ok("side " + side.getName() + " -> " + modeName(mode), data);
    }

    // ------------------------------------------------------------------ redstone / activity

    private static void addRedstoneControls(List<ControlDescriptor> controls,
                                            MachineBlockEntity machine) {
        if (!machine.supportsRedstoneControl()) {
            return;
        }
        RedstoneControl current = machine.getRedstoneControl();
        Map<String, String> metadata = new LinkedHashMap<>();
        metadata.put("value", current == null ? "" : current.name().toLowerCase(Locale.ROOT));
        metadata.put("options", redstoneOptions());
        controls.add(new ControlDescriptor(REDSTONE, "Redstone control",
                ControlKind.DROPDOWN, SIDE_ACTIONS, true, false, metadata));
    }

    private static ControlResult invokeRedstone(MachineBlockEntity machine,
                                                Map<String, Object> args) {
        if (!machine.supportsRedstoneControl()) {
            return ControlResult.fail("ENDERIO_NO_REDSTONE",
                    "Machine does not support redstone control");
        }
        String text = firstString(args, "value", "text", "mode");
        RedstoneControl mode = parseRedstone(text);
        if (mode == null) {
            return ControlResult.fail("BAD_VALUE",
                    "Expected one of " + redstoneOptions());
        }
        machine.setRedstoneControl(mode);
        machine.setChanged();
        Map<String, Object> data = new LinkedHashMap<>();
        data.put("control", REDSTONE);
        data.put("value", mode.name().toLowerCase(Locale.ROOT));
        return ControlResult.ok("redstone control -> " + data.get("value"), data);
    }

    private static void addActivityControls(List<ControlDescriptor> controls,
                                            MachineBlockEntity machine) {
        Map<String, String> metadata = new LinkedHashMap<>();
        metadata.put("value", Boolean.toString(machine.canAct()));
        controls.add(new ControlDescriptor(PREFIX + "can_act", "Machine can act",
                ControlKind.INDICATOR, Set.of(), true, false, metadata));
    }

    // ------------------------------------------------------------------ energy / capacitor

    private static void addEnergyControls(List<ControlDescriptor> controls,
                                          MachineBlockEntity machine) {
        if (!(machine instanceof PoweredMachineBlockEntity powered)) {
            return;
        }
        IMachineEnergyStorage energy = powered.getEnergyStorage();
        if (energy == null) {
            return;
        }
        controls.add(indicator(PREFIX + "energy", "Energy stored",
                Integer.toString(energy.getEnergyStored()), "FE"));
        controls.add(indicator(PREFIX + "energy_capacity", "Energy capacity",
                Integer.toString(energy.getMaxEnergyStored()), "FE"));
        controls.add(indicator(PREFIX + "max_energy_use", "Maximum energy use",
                Integer.toString(energy.getMaxEnergyUse()), "FE/t"));
    }

    private static void addCapacitorControls(List<ControlDescriptor> controls,
                                             MachineBlockEntity machine) {
        if (!(machine instanceof PoweredMachineBlockEntity powered)) {
            return;
        }
        boolean required = powered.requiresCapacitor();
        boolean installed = powered.isCapacitorInstalled();
        ItemStack capacitor = powered.getCapacitorItem();
        Map<String, String> installedMetadata = new LinkedHashMap<>();
        installedMetadata.put("value", Boolean.toString(installed));
        installedMetadata.put("required", Boolean.toString(required));
        controls.add(new ControlDescriptor(PREFIX + "capacitor.installed",
                "Capacitor installed", ControlKind.INDICATOR, Set.of(), true, false,
                installedMetadata));
        Map<String, String> itemMetadata = new LinkedHashMap<>();
        itemMetadata.put("value", capacitor == null || capacitor.isEmpty() ? ""
                : BuiltInRegistries.ITEM.getKey(capacitor.getItem()).toString());
        itemMetadata.put("count", capacitor == null || capacitor.isEmpty() ? "0"
                : Integer.toString(capacitor.getCount()));
        controls.add(new ControlDescriptor(PREFIX + "capacitor.item", "Capacitor item",
                ControlKind.INDICATOR, Set.of(), true, false, itemMetadata));
    }

    // ------------------------------------------------------------------ inventory / state

    private static void addInventoryControls(List<ControlDescriptor> controls,
                                             MachineBlockEntity machine) {
        MachineInventory inventory = machine.getInventory();
        if (inventory == null) {
            return;
        }
        int filled = 0;
        for (int i = 0; i < inventory.getSlots(); i++) {
            if (!inventory.getStackInSlot(i).isEmpty()) {
                filled++;
            }
        }
        Map<String, String> metadata = new LinkedHashMap<>();
        metadata.put("value", Integer.toString(filled));
        metadata.put("slots", Integer.toString(inventory.getSlots()));
        metadata.put("unit", "slots");
        controls.add(new ControlDescriptor(PREFIX + "inventory", "Filled inventory slots",
                ControlKind.INDICATOR, Set.of(), true, false, metadata));
    }

    private static void addStateControls(List<ControlDescriptor> controls,
                                         MachineBlockEntity machine) {
        Set<MachineState> states = machine.getMachineStates();
        if (states == null) {
            return;
        }
        List<String> names = new ArrayList<>();
        for (MachineState state : states) {
            if (state != null && state.type() != null) {
                names.add(state.type().name().toLowerCase(Locale.ROOT));
            }
        }
        Map<String, String> metadata = new LinkedHashMap<>();
        metadata.put("value", String.join(",", names));
        metadata.put("options", stateOptions());
        metadata.put("count", Integer.toString(names.size()));
        controls.add(new ControlDescriptor(PREFIX + "state", "Machine state",
                ControlKind.INDICATOR, Set.of(), true, false, metadata));
    }

    private static void addRangeControls(List<ControlDescriptor> controls,
                                         MachineBlockEntity machine) {
        if (machine.getMaxRange() <= 0) {
            return;
        }
        Map<String, String> metadata = new LinkedHashMap<>();
        metadata.put("value", Integer.toString(machine.getRange()));
        metadata.put("min", "0");
        metadata.put("max", Integer.toString(machine.getMaxRange()));
        metadata.put("step", "1");
        controls.add(new ControlDescriptor(RANGE, "Machine range",
                ControlKind.SLIDER, RANGE_ACTIONS, true, false, metadata));
    }

    private static ControlResult invokeRange(MachineBlockEntity machine, ControlAction action,
                                             Map<String, Object> args) {
        int max = machine.getMaxRange();
        if (max <= 0) {
            return ControlResult.fail("ENDERIO_NO_RANGE", "Machine has no configurable range");
        }
        int current = machine.getRange();
        Integer requested = intObject(args, "value", "range");
        Integer stepValue = intObject(args, "step");
        int step = stepValue == null ? 1 : Math.max(1, stepValue);
        int desired;
        if (requested != null) {
            desired = requested;
        } else if (action == ControlAction.INCREMENT) {
            desired = current + step;
        } else if (action == ControlAction.DECREMENT) {
            desired = current - step;
        } else {
            return ControlResult.fail("BAD_VALUE", "A range value is required");
        }
        desired = Math.max(0, Math.min(max, desired));
        machine.setRange(desired);
        machine.setChanged();
        Map<String, Object> data = new LinkedHashMap<>();
        data.put("control", RANGE);
        data.put("value", desired);
        data.put("max", max);
        return ControlResult.ok("machine range -> " + desired, data);
    }

    // ------------------------------------------------------------------ helpers

    private static IOMode parseMode(String text) {
        for (IOMode mode : IOMode.values()) {
            if (modeName(mode).equalsIgnoreCase(text) || mode.name().equalsIgnoreCase(text)) {
                return mode;
            }
        }
        return null;
    }

    private static String modeName(IOMode mode) {
        return mode == null ? "none" : mode.name().toLowerCase(Locale.ROOT);
    }

    private static RedstoneControl parseRedstone(String text) {
        if (text == null) {
            return null;
        }
        String wanted = text.trim().toUpperCase(Locale.ROOT).replace('-', '_');
        for (RedstoneControl mode : RedstoneControl.values()) {
            if (mode.name().equals(wanted)) {
                return mode;
            }
        }
        return null;
    }

    private static String redstoneOptions() {
        StringBuilder builder = new StringBuilder();
        for (RedstoneControl mode : RedstoneControl.values()) {
            if (builder.length() > 0) {
                builder.append(',');
            }
            builder.append(mode.name().toLowerCase(Locale.ROOT));
        }
        return builder.toString();
    }

    private static String stateOptions() {
        StringBuilder builder = new StringBuilder();
        for (MachineStateType type : MachineStateType.values()) {
            if (builder.length() > 0) {
                builder.append(',');
            }
            builder.append(type.name().toLowerCase(Locale.ROOT));
        }
        return builder.toString();
    }

    private static ControlDescriptor indicator(String id, String label, String value,
                                               String unit) {
        Map<String, String> metadata = new LinkedHashMap<>();
        metadata.put("value", value);
        metadata.put("unit", unit);
        return new ControlDescriptor(id, label, ControlKind.INDICATOR, Set.of(), true, false,
                metadata);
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

    private static String describeError(RuntimeException error) {
        return error.getClass().getSimpleName()
                + (error.getMessage() == null ? "" : ": " + error.getMessage());
    }
}
