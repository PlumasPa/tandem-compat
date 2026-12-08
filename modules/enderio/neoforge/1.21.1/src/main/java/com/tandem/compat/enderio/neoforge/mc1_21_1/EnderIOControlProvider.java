package com.tandem.compat.enderio.neoforge.mc1_21_1;

import com.enderio.base.api.io.IOConfigurable;
import com.enderio.base.api.io.IOMode;
import com.enderio.base.api.misc.RedstoneControl;
import com.enderio.machines.common.blockentity.base.LegacyMachineBlockEntity;
import com.enderio.machines.common.blockentity.base.LegacyPoweredMachineBlockEntity;
import com.enderio.machines.common.blocks.base.blockentity.MachineBlockEntity;
import com.enderio.machines.common.blocks.base.blockentity.PoweredMachineBlockEntity;
import com.enderio.machines.common.blocks.base.energy.PoweredMachineEnergyStorage;
import com.enderio.machines.common.blocks.base.inventory.MachineInventory;
import com.enderio.machines.common.blocks.base.state.MachineState;
import com.enderio.machines.common.io.energy.IMachineEnergyStorage;
import com.tandem.api.ControlAction;
import com.tandem.api.ControlDescriptor;
import com.tandem.api.ControlKind;
import com.tandem.api.ControlMetadata;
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
 * Tandem controls for EnderIO 8.0.x (NeoForge 1.21.1).
 *
 * <p>The adapter uses EnderIO's public machine API:</p>
 * <ul>
 *   <li>{@link IOConfigurable} &mdash; per-side {@link IOMode} with the same support checks as the
 *       IO configuration GUI;</li>
 *   <li>{@link RedstoneControl} and the machine redstone setters;</li>
 *   <li>the public energy storage, capacitor and inventory accessors;</li>
 *   <li>the public machine state set used for the GUI status overlay.</li>
 * </ul>
 *
 * <p>Both the current {@link MachineBlockEntity} hierarchy and the older
 * {@link LegacyMachineBlockEntity} hierarchy are covered. No NBT is read or written and no GUI
 * packet is forged.</p>
 */
final class EnderIOControlProvider implements MachineControlProvider {
    private static final String PREFIX = "enderio.";
    private static final String SIDE_PREFIX = PREFIX + "side.";
    private static final String REDSTONE = PREFIX + "redstone";

    private static final Set<ControlAction> SIDE_ACTIONS =
            Set.of(ControlAction.SELECT, ControlAction.SET_VALUE, ControlAction.SUBMIT);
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
        BlockEntity blockEntity = context.blockEntity(BlockEntity.class);
        return blockEntity instanceof MachineBlockEntity
                || blockEntity instanceof LegacyMachineBlockEntity;
    }

    @Override
    public List<ControlDescriptor> describe(MachineContext context) {
        BlockEntity blockEntity = context == null ? null
                : context.blockEntity(BlockEntity.class);
        if (blockEntity == null) {
            return List.of();
        }
        List<ControlDescriptor> controls = new ArrayList<>();
        try {
            IOConfigurable io = ioConfigurable(blockEntity);
            if (io != null) {
                addSideControls(controls, io);
            }
            addRedstoneControls(controls, blockEntity);
            addActivityControls(controls, blockEntity);
            addEnergyControls(controls, blockEntity);
            addCapacitorControls(controls, blockEntity);
            addInventoryControls(controls, blockEntity);
            addStateControls(controls, blockEntity);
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
        if (blockEntity == null) {
            return ControlResult.fail("ENDERIO_NO_BLOCK_ENTITY",
                    "Block entity is not an EnderIO machine");
        }
        Map<String, Object> args = arguments == null ? Map.of() : arguments;
        try {
            if (REDSTONE.equals(controlId)) {
                return invokeRedstone(blockEntity, args);
            }
            if (controlId.startsWith(SIDE_PREFIX)) {
                return invokeSide(blockEntity, controlId, args);
            }
            if (controlId.startsWith(PREFIX)) {
                return ControlResult.fail("READ_ONLY", "This EnderIO control is read-only");
            }
        } catch (RuntimeException error) {
            return ControlResult.fail("ENDERIO_ERROR", describeError(error));
        }
        return ControlResult.fail("UNKNOWN_CONTROL",
                "Unknown EnderIO control '" + controlId + "'");
    }

    // ------------------------------------------------------------------ side IO

    private static void addSideControls(List<ControlDescriptor> controls, IOConfigurable io) {
        if (!io.isIOConfigMutable()) {
            return;
        }
        for (Direction side : Direction.values()) {
            List<String> options = supportedModes(io, side);
            if (options.isEmpty()) {
                continue;
            }
            Map<String, String> metadata = new LinkedHashMap<>();
            metadata.put(ControlMetadata.VALUE, modeName(io.getIOMode(side)));
            metadata.put(ControlMetadata.OPTIONS, String.join(",", options));
            metadata.put(ControlMetadata.SIDE, side.getName());
            metadata.put("scope", "side");
            controls.add(new ControlDescriptor(SIDE_PREFIX + side.getName(),
                    "Side " + side.getName(), ControlKind.DROPDOWN, SIDE_ACTIONS,
                    true, false, metadata));
        }
    }

    private static List<String> supportedModes(IOConfigurable io, Direction side) {
        List<String> options = new ArrayList<>();
        for (IOMode mode : IOMode.values()) {
            if (io.supportsIOMode(side, mode)) {
                options.add(modeName(mode));
            }
        }
        return options;
    }

    private static ControlResult invokeSide(BlockEntity blockEntity, String controlId,
                                            Map<String, Object> args) {
        IOConfigurable io = ioConfigurable(blockEntity);
        if (io == null) {
            return ControlResult.fail("ENDERIO_NO_IO_CONFIG",
                    "Machine does not expose an IO configuration");
        }
        if (!io.isIOConfigMutable()) {
            return ControlResult.fail("ENDERIO_IO_IMMUTABLE",
                    "This machine's IO configuration is not mutable");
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
        if (!io.supportsIOMode(side, mode)) {
            return ControlResult.fail("UNSUPPORTED_VALUE",
                    "IO mode '" + modeName(mode) + "' is not supported on side "
                            + side.getName());
        }
        io.setIOMode(side, mode);
        blockEntity.setChanged();
        Map<String, Object> data = new LinkedHashMap<>();
        data.put("control", controlId);
        data.put("side", side.getName());
        data.put("value", modeName(mode));
        return ControlResult.ok("side " + side.getName() + " -> " + modeName(mode), data);
    }

    // ------------------------------------------------------------------ redstone / activity

    private static void addRedstoneControls(List<ControlDescriptor> controls,
                                            BlockEntity blockEntity) {
        if (!supportsRedstone(blockEntity)) {
            return;
        }
        RedstoneControl current = redstoneControl(blockEntity);
        Map<String, String> metadata = new LinkedHashMap<>();
        metadata.put(ControlMetadata.VALUE, current == null ? "" : current.getSerializedName());
        metadata.put(ControlMetadata.OPTIONS, redstoneOptions());
        controls.add(new ControlDescriptor(REDSTONE, "Redstone control",
                ControlKind.DROPDOWN, SIDE_ACTIONS, true, false, metadata));
    }

    private static ControlResult invokeRedstone(BlockEntity blockEntity,
                                                Map<String, Object> args) {
        if (!supportsRedstone(blockEntity)) {
            return ControlResult.fail("ENDERIO_NO_REDSTONE",
                    "Machine does not support redstone control");
        }
        String text = firstString(args, "value", "text", "mode");
        RedstoneControl mode = parseRedstone(text);
        if (mode == null) {
            return ControlResult.fail("BAD_VALUE",
                    "Expected one of " + redstoneOptions());
        }
        setRedstoneControl(blockEntity, mode);
        blockEntity.setChanged();
        Map<String, Object> data = new LinkedHashMap<>();
        data.put("control", REDSTONE);
        data.put("value", mode.getSerializedName());
        return ControlResult.ok("redstone control -> " + mode.getSerializedName(), data);
    }

    private static void addActivityControls(List<ControlDescriptor> controls,
                                            BlockEntity blockEntity) {
        if (blockEntity instanceof MachineBlockEntity machine) {
            Map<String, String> metadata = new LinkedHashMap<>();
            metadata.put(ControlMetadata.VALUE, Boolean.toString(machine.isActive()));
            metadata.put(ControlMetadata.OPTIONS, "true,false");
            controls.add(new ControlDescriptor(PREFIX + "active", "Machine active",
                    ControlKind.INDICATOR, Set.of(), true, false, metadata));
        } else if (blockEntity instanceof LegacyMachineBlockEntity machine) {
            Map<String, String> metadata = new LinkedHashMap<>();
            metadata.put(ControlMetadata.VALUE, Boolean.toString(machine.canAct()));
            metadata.put(ControlMetadata.OPTIONS, "true,false");
            controls.add(new ControlDescriptor(PREFIX + "can_act", "Machine can act",
                    ControlKind.INDICATOR, Set.of(), true, false, metadata));
        }
    }

    // ------------------------------------------------------------------ energy / capacitor

    private static void addEnergyControls(List<ControlDescriptor> controls,
                                          BlockEntity blockEntity) {
        IMachineEnergyStorage energy = energyStorage(blockEntity);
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
                                             BlockEntity blockEntity) {
        boolean supported = blockEntity instanceof PoweredMachineBlockEntity
                || blockEntity instanceof LegacyPoweredMachineBlockEntity;
        if (!supported) {
            return;
        }
        boolean required = requiresCapacitor(blockEntity);
        boolean installed = capacitorInstalled(blockEntity);
        ItemStack capacitor = capacitorItem(blockEntity);
        Map<String, String> installedMetadata = new LinkedHashMap<>();
        installedMetadata.put(ControlMetadata.VALUE, Boolean.toString(installed));
        installedMetadata.put(ControlMetadata.OPTIONS, "true,false");
        installedMetadata.put("required", Boolean.toString(required));
        controls.add(new ControlDescriptor(PREFIX + "capacitor.installed",
                "Capacitor installed", ControlKind.INDICATOR, Set.of(), true, false,
                installedMetadata));
        Map<String, String> itemMetadata = new LinkedHashMap<>();
        itemMetadata.put(ControlMetadata.VALUE,
                capacitor.isEmpty() ? ""
                        : BuiltInRegistries.ITEM.getKey(capacitor.getItem()).toString());
        itemMetadata.put("count", capacitor.isEmpty() ? "0"
                : Integer.toString(capacitor.getCount()));
        controls.add(new ControlDescriptor(PREFIX + "capacitor.item", "Capacitor item",
                ControlKind.INDICATOR, Set.of(), true, false, itemMetadata));
        Map<String, String> requiredMetadata = new LinkedHashMap<>();
        requiredMetadata.put(ControlMetadata.VALUE, Boolean.toString(required));
        requiredMetadata.put(ControlMetadata.OPTIONS, "true,false");
        controls.add(new ControlDescriptor(PREFIX + "capacitor.required",
                "Capacitor required", ControlKind.INDICATOR, Set.of(), true, false,
                requiredMetadata));
    }

    // ------------------------------------------------------------------ inventory / state

    private static void addInventoryControls(List<ControlDescriptor> controls,
                                             BlockEntity blockEntity) {
        MachineInventory inventory = inventory(blockEntity);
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
        metadata.put(ControlMetadata.VALUE, Integer.toString(filled));
        metadata.put("slots", Integer.toString(inventory.getSlots()));
        metadata.put(ControlMetadata.UNIT, "slots");
        controls.add(new ControlDescriptor(PREFIX + "inventory", "Filled inventory slots",
                ControlKind.INDICATOR, Set.of(), true, false, metadata));
    }

    private static void addStateControls(List<ControlDescriptor> controls,
                                         BlockEntity blockEntity) {
        if (!(blockEntity instanceof MachineBlockEntity machine)) {
            return;
        }
        Set<MachineState> states = machine.getMachineStates();
        if (states == null) {
            return;
        }
        List<String> names = new ArrayList<>();
        for (MachineState state : states) {
            if (state != null && state.type() != null) {
                names.add(state.type().getSerializedName());
            }
        }
        Map<String, String> metadata = new LinkedHashMap<>();
        metadata.put(ControlMetadata.VALUE, String.join(",", names));
        metadata.put(ControlMetadata.OPTIONS, stateOptions());
        metadata.put("count", Integer.toString(names.size()));
        controls.add(new ControlDescriptor(PREFIX + "state", "Machine state",
                ControlKind.INDICATOR, Set.of(), true, false, metadata));
    }

    // ------------------------------------------------------------------ helpers

    private static IOConfigurable ioConfigurable(BlockEntity blockEntity) {
        if (blockEntity instanceof IOConfigurable io) {
            return io;
        }
        return null;
    }

    private static boolean supportsRedstone(BlockEntity blockEntity) {
        if (blockEntity instanceof MachineBlockEntity machine) {
            return machine.supportsRedstoneControl();
        }
        if (blockEntity instanceof LegacyMachineBlockEntity machine) {
            return machine.supportsRedstoneControl();
        }
        return false;
    }

    private static RedstoneControl redstoneControl(BlockEntity blockEntity) {
        if (blockEntity instanceof MachineBlockEntity machine) {
            return machine.getRedstoneControl();
        }
        if (blockEntity instanceof LegacyMachineBlockEntity machine) {
            return machine.getRedstoneControl();
        }
        return null;
    }

    private static void setRedstoneControl(BlockEntity blockEntity, RedstoneControl mode) {
        if (blockEntity instanceof MachineBlockEntity machine) {
            machine.setRedstoneControl(mode);
        } else if (blockEntity instanceof LegacyMachineBlockEntity machine) {
            machine.setRedstoneControl(mode);
        }
    }

    private static IMachineEnergyStorage energyStorage(BlockEntity blockEntity) {
        if (blockEntity instanceof PoweredMachineBlockEntity machine) {
            PoweredMachineEnergyStorage storage = machine.getEnergyStorage();
            return storage;
        }
        if (blockEntity instanceof LegacyPoweredMachineBlockEntity machine) {
            return machine.getEnergyStorage();
        }
        return null;
    }

    private static boolean requiresCapacitor(BlockEntity blockEntity) {
        if (blockEntity instanceof PoweredMachineBlockEntity machine) {
            return machine.requiresCapacitor();
        }
        if (blockEntity instanceof LegacyPoweredMachineBlockEntity machine) {
            return machine.requiresCapacitor();
        }
        return false;
    }

    private static boolean capacitorInstalled(BlockEntity blockEntity) {
        if (blockEntity instanceof PoweredMachineBlockEntity machine) {
            return machine.isCapacitorInstalled();
        }
        if (blockEntity instanceof LegacyPoweredMachineBlockEntity machine) {
            return machine.isCapacitorInstalled();
        }
        return false;
    }

    private static ItemStack capacitorItem(BlockEntity blockEntity) {
        if (blockEntity instanceof PoweredMachineBlockEntity machine) {
            return machine.getCapacitorItem();
        }
        if (blockEntity instanceof LegacyPoweredMachineBlockEntity machine) {
            return machine.getCapacitorItem();
        }
        return ItemStack.EMPTY;
    }

    private static MachineInventory inventory(BlockEntity blockEntity) {
        if (blockEntity instanceof MachineBlockEntity machine && machine.hasInventory()) {
            return machine.getInventory();
        }
        if (blockEntity instanceof LegacyMachineBlockEntity machine && machine.hasInventory()) {
            return machine.getInventory();
        }
        return null;
    }

    private static IOMode parseMode(String text) {
        for (IOMode mode : IOMode.values()) {
            if (modeName(mode).equalsIgnoreCase(text)
                    || mode.name().equalsIgnoreCase(text)) {
                return mode;
            }
        }
        return null;
    }

    private static String modeName(IOMode mode) {
        return mode == null ? "none" : mode.getSerializedName();
    }

    private static RedstoneControl parseRedstone(String text) {
        if (text == null) {
            return null;
        }
        for (RedstoneControl mode : RedstoneControl.values()) {
            if (mode.getSerializedName().equalsIgnoreCase(text)
                    || mode.name().equalsIgnoreCase(text)) {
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
            builder.append(mode.getSerializedName());
        }
        return builder.toString();
    }

    private static String stateOptions() {
        StringBuilder builder = new StringBuilder();
        for (com.enderio.machines.common.blocks.base.state.MachineStateType type
                : com.enderio.machines.common.blocks.base.state.MachineStateType.values()) {
            if (builder.length() > 0) {
                builder.append(',');
            }
            builder.append(type.getSerializedName());
        }
        return builder.toString();
    }

    private static ControlDescriptor indicator(String id, String label, String value,
                                                String unit) {
        Map<String, String> metadata = new LinkedHashMap<>();
        metadata.put(ControlMetadata.VALUE, value);
        metadata.put(ControlMetadata.UNIT, unit);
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

    private static String describeError(RuntimeException error) {
        return error.getClass().getSimpleName()
                + (error.getMessage() == null ? "" : ": " + error.getMessage());
    }
}
