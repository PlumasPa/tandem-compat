package com.tandem.compat.thermal_cultivation.forge.mc1_20_1;

import cofh.core.util.control.IReconfigurableTile;
import cofh.core.util.control.IRedstoneControllableTile;
import cofh.core.util.control.ITransferControllableTile;
import cofh.lib.api.control.IReconfigurable.SideConfig;
import cofh.lib.api.control.IRedstoneControllable.ControlMode;
import cofh.lib.common.energy.EnergyStorageCoFH;
import cofh.lib.common.fluid.FluidStorageCoFH;
import cofh.lib.common.fluid.SimpleTankInv;
import cofh.lib.common.inventory.SimpleItemInv;
import cofh.thermal.lib.common.block.entity.AugmentableBlockEntity;
import cofh.thermal.lib.common.block.entity.DynamoBlockEntity;
import cofh.thermal.lib.common.block.entity.MachineBlockEntity;
import cofh.thermal.lib.common.block.entity.StorageCellBlockEntity;
import com.tandem.api.ControlAction;
import com.tandem.api.ControlDescriptor;
import com.tandem.api.ControlKind;
import com.tandem.api.ControlResult;
import com.tandem.api.MachineContext;
import com.tandem.api.MachineControlProvider;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraftforge.fluids.FluidStack;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import java.util.UUID;

/**
 * Tandem controls for the Thermal Series 11.x on Forge 1.20.1.
 *
 * <p>All controls go through the public CoFH control modules and storage objects, never through
 * GUI clicks or NBT writes:</p>
 * <ul>
 *   <li>{@code thermal.side.<side>} &mdash; per-face {@code SIDE_NONE/INPUT/OUTPUT/BOTH/ACCESSIBLE}
 *       configuration ({@code IReconfigurable}) on machines, cells and devices;</li>
 *   <li>{@code thermal.auto_input}/{@code thermal.auto_output} &mdash; automatic item/fluid
 *       transfer ({@code ITransferControllable});</li>
 *   <li>{@code thermal.redstone.mode}/{@code thermal.redstone.threshold} &mdash; redstone run
 *       gate; in Thermal this is the server-side equivalent of the machine on/off switch;</li>
 *   <li>telemetry for energy, progress, speed, efficiency, item slots and fluid tanks.</li>
 * </ul>
 *
 * <p>Not supported server-side: editing the item/fluid filter contents (CoFH exposes only
 * {@code IFilter.read/write} NBT, no public mutator) and a hard "disable" flag (no public
 * {@code setActive}); both are reported as {@code GUI_UNSUPPORTED} in the module README.</p>
 */
final class ThermalControlProvider implements MachineControlProvider {
    private static final String SIDE = "thermal.side.";
    private static final String TANK = "thermal.tank.";
    private static final String SLOT = "thermal.slot.";

    private static final Set<ControlAction> BUTTON = Set.of(ControlAction.CLICK);
    private static final Set<ControlAction> TOGGLE = Set.of(
            ControlAction.CLICK, ControlAction.SET_VALUE, ControlAction.SELECT);
    private static final Set<ControlAction> DROPDOWN = Set.of(
            ControlAction.SELECT, ControlAction.SET_VALUE);
    private static final Set<ControlAction> SLIDER = Set.of(
            ControlAction.SET_VALUE, ControlAction.INCREMENT, ControlAction.DECREMENT);

    private final String providerId;
    private final String targetModId;
    private final String adapterVersion;
    private final String compiledApiVersion;

    ThermalControlProvider(String providerId, String targetModId, String adapterVersion,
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
        return be instanceof AugmentableBlockEntity;
    }

    @Override
    public List<ControlDescriptor> describe(MachineContext context) {
        if (context == null) {
            return List.of();
        }
        BlockEntity be = context.blockEntity(BlockEntity.class);
        if (!(be instanceof AugmentableBlockEntity machine)) {
            return List.of();
        }
        try {
            return describeUnsafe(machine);
        } catch (RuntimeException error) {
            Map<String, String> metadata = new LinkedHashMap<>();
            metadata.put("error", error.getClass().getSimpleName());
            return List.of(new ControlDescriptor("thermal.status", "Thermal machine",
                    ControlKind.INDICATOR, Set.of(), false, false, metadata));
        }
    }

    private List<ControlDescriptor> describeUnsafe(AugmentableBlockEntity machine) {
        List<ControlDescriptor> controls = new ArrayList<>();
        controls.add(indicator("thermal.status", "Thermal block", blockId(machine),
                Map.of("block_entity", machine.getClass().getSimpleName())));
        controls.add(indicator("thermal.active", "Active", Boolean.toString(machine.isActive),
                Map.of()));

        EnergyStorageCoFH energy = machine.getEnergyStorage();
        if (energy != null) {
            Map<String, String> metadata = new LinkedHashMap<>();
            metadata.put("value", energy.getEnergyStored() + " / " + energy.getMaxEnergyStored());
            metadata.put("stored", Integer.toString(energy.getEnergyStored()));
            metadata.put("capacity", Integer.toString(energy.getMaxEnergyStored()));
            metadata.put("unit", "RF");
            controls.add(new ControlDescriptor("thermal.energy", "Energy buffer",
                    ControlKind.INDICATOR, Set.of(), true, false, metadata));
        }

        if (machine instanceof MachineBlockEntity processor) {
            int percent = processor.getScaledProgress(100);
            Map<String, String> metadata = new LinkedHashMap<>();
            metadata.put("value", percent + "%");
            metadata.put("progress", Integer.toString(percent));
            metadata.put("speed", Integer.toString(processor.getCurSpeed()));
            metadata.put("max_speed", Integer.toString(processor.getMaxSpeed()));
            metadata.put("efficiency", Double.toString(processor.getEfficiency()));
            controls.add(new ControlDescriptor("thermal.progress", "Process progress",
                    ControlKind.INDICATOR, Set.of(), true, false, metadata));
        }
        if (machine instanceof DynamoBlockEntity dynamo) {
            Map<String, String> metadata = new LinkedHashMap<>();
            metadata.put("value", dynamo.getCurSpeed() + " / " + dynamo.getMaxSpeed());
            metadata.put("speed", Integer.toString(dynamo.getCurSpeed()));
            metadata.put("max_speed", Integer.toString(dynamo.getMaxSpeed()));
            metadata.put("efficiency", Double.toString(dynamo.getEfficiency()));
            controls.add(new ControlDescriptor("thermal.generation", "Generation rate",
                    ControlKind.INDICATOR, Set.of(), true, false, metadata));
        }

        if (machine instanceof IReconfigurableTile reconfigurable
                && reconfigurable.isReconfigurable()) {
            for (Direction direction : Direction.values()) {
                SideConfig current = reconfigurable.getSideConfig(direction);
                Map<String, String> metadata = new LinkedHashMap<>();
                metadata.put("value", shortName(current));
                metadata.put("options", "none,input,output,both,accessible");
                metadata.put("side", direction.getName());
                controls.add(new ControlDescriptor(SIDE + direction.getName(),
                        "Side " + direction.getName(), ControlKind.DROPDOWN, DROPDOWN,
                        true, false, metadata));
            }
        }

        if (machine instanceof ITransferControllableTile transfer
                && (transfer.hasTransferIn() || transfer.hasTransferOut())) {
            controls.add(new ControlDescriptor("thermal.auto_input", "Auto input",
                    ControlKind.TOGGLE, TOGGLE, transfer.hasTransferIn(), false,
                    Map.of("value", Boolean.toString(transfer.getTransferIn()))));
            controls.add(new ControlDescriptor("thermal.auto_output", "Auto output",
                    ControlKind.TOGGLE, TOGGLE, transfer.hasTransferOut(), false,
                    Map.of("value", Boolean.toString(transfer.getTransferOut()))));
        }

        if (machine.redstoneControl().isControllable()) {
            IRedstoneControllableTile redstone = machine;
            Map<String, String> mode = new LinkedHashMap<>();
            mode.put("value", redstone.getMode().name());
            mode.put("options", "DISABLED,LOW,HIGH,EQUAL,UNDER,UNDER_INC,OVER,OVER_INC");
            controls.add(new ControlDescriptor("thermal.redstone.mode", "Redstone mode",
                    ControlKind.DROPDOWN, DROPDOWN, true, false, mode));
            Map<String, String> threshold = new LinkedHashMap<>();
            threshold.put("value", Integer.toString(redstone.getThreshold()));
            threshold.put("min", "0");
            threshold.put("max", "15");
            threshold.put("step", "1");
            controls.add(new ControlDescriptor("thermal.redstone.threshold", "Redstone threshold",
                    ControlKind.SLIDER, SLIDER, true, false, threshold));
        }

        SimpleTankInv tanks = machine.getTankInv();
        int tankCount = tanks == null ? 0 : tanks.getTanks();
        for (int i = 0; i < tankCount; i++) {
            FluidStorageCoFH tank = machine.getTank(i);
            if (tank == null) {
                continue;
            }
            FluidStack fluid = tank.getFluidStack();
            String name = fluid == null || fluid.isEmpty() ? "" : fluidName(fluid);
            Map<String, String> metadata = new LinkedHashMap<>();
            metadata.put("value", name.isEmpty() ? "empty" : name + " " + tank.getAmount()
                    + " / " + tank.getCapacity());
            metadata.put("fluid", name);
            metadata.put("amount", Integer.toString(tank.getAmount()));
            metadata.put("capacity", Integer.toString(tank.getCapacity()));
            controls.add(new ControlDescriptor(TANK + i, "Tank " + i,
                    ControlKind.INDICATOR, Set.of(), true, false, metadata));
        }

        SimpleItemInv items = machine.getItemInv();
        int slots = items == null ? 0 : items.getSlots();
        for (int i = 0; i < slots; i++) {
            ItemStack stack = items.getStackInSlot(i);
            Map<String, String> metadata = new LinkedHashMap<>();
            if (stack == null || stack.isEmpty()) {
                metadata.put("value", "empty");
            } else {
                String id = BuiltInRegistries.ITEM.getKey(stack.getItem()).toString();
                metadata.put("value", id + " x" + stack.getCount());
                metadata.put("item", id);
                metadata.put("count", Integer.toString(stack.getCount()));
            }
            controls.add(new ControlDescriptor(SLOT + i, "Slot " + i,
                    ControlKind.INDICATOR, Set.of(), true, false, metadata));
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
        if (!(be instanceof AugmentableBlockEntity machine)) {
            return ControlResult.fail("THERMAL_NOT_SUPPORTED",
                    "Block entity is not a supported Thermal machine");
        }
        Map<String, Object> args = arguments == null ? Map.of() : arguments;
        try {
            if (controlId.startsWith(SIDE)) {
                return invokeSide(machine, controlId, args);
            }
            if ("thermal.auto_input".equals(controlId)) {
                return invokeTransfer(machine, true, args);
            }
            if ("thermal.auto_output".equals(controlId)) {
                return invokeTransfer(machine, false, args);
            }
            if ("thermal.redstone.mode".equals(controlId)) {
                return invokeRedstoneMode(machine, args);
            }
            if ("thermal.redstone.threshold".equals(controlId)) {
                return invokeRedstoneThreshold(machine, args);
            }
        } catch (RuntimeException error) {
            return ControlResult.fail("THERMAL_ERROR",
                    error.getClass().getSimpleName()
                            + (error.getMessage() == null ? "" : ": " + error.getMessage()));
        }
        return ControlResult.fail("UNKNOWN_CONTROL",
                "Unknown Thermal control '" + controlId + "'");
    }

    private static ControlResult invokeSide(AugmentableBlockEntity machine, String controlId,
                                            Map<String, Object> args) {
        if (!(machine instanceof IReconfigurableTile reconfigurable)
                || !reconfigurable.isReconfigurable()) {
            return ControlResult.fail("NOT_RECONFIGURABLE",
                    "This Thermal block has no side configuration");
        }
        String sideName = controlId.substring(SIDE.length());
        Direction direction = direction(sideName);
        if (direction == null) {
            return ControlResult.fail("BAD_VALUE", "Unknown side '" + sideName + "'");
        }
        SideConfig config = sideConfig(firstString(args, "value", "text", "option", "mode", "side_value"));
        Integer index = intObject(args, "index");
        if (config == null && index != null) {
            SideConfig[] values = SideConfig.values();
            if (index >= 0 && index < values.length) {
                config = values[index];
            }
        }
        if (config == null) {
            return ControlResult.fail("BAD_VALUE",
                    "Expected none/input/output/both/accessible");
        }
        if (!reconfigurable.setSideConfig(direction, config)) {
            return ControlResult.fail("SIDE_REJECTED",
                    "Thermal rejected that side configuration");
        }
        touch(machine);
        return ControlResult.ok("side " + direction.getName() + " -> " + shortName(config),
                Map.of("control", controlId, "side", direction.getName(),
                        "value", shortName(config)));
    }

    private static ControlResult invokeTransfer(AugmentableBlockEntity machine, boolean input,
                                                Map<String, Object> args) {
        if (!(machine instanceof ITransferControllableTile transfer)) {
            return ControlResult.fail("NO_TRANSFER_CONTROL",
                    "This Thermal block has no automatic transfer control");
        }
        boolean current = input ? transfer.getTransferIn() : transfer.getTransferOut();
        boolean value = boolArgument(args, !current);
        transfer.setControl(input ? value : transfer.getTransferIn(),
                input ? transfer.getTransferOut() : value);
        touch(machine);
        return ControlResult.ok((input ? "auto_input" : "auto_output") + " -> " + value,
                Map.of("value", value));
    }

    private static ControlResult invokeRedstoneMode(AugmentableBlockEntity machine,
                                                    Map<String, Object> args) {
        IRedstoneControllableTile redstone = machine;
        if (!redstone.isControllable()) {
            return ControlResult.fail("NO_REDSTONE_CONTROL",
                    "This Thermal block has no redstone control");
        }
        String text = firstString(args, "value", "text", "mode", "option");
        Integer index = intObject(args, "index");
        ControlMode mode = null;
        if (text != null) {
            String wanted = text.trim().toUpperCase(Locale.ROOT).replace('-', '_');
            for (ControlMode candidate : ControlMode.values()) {
                if (candidate.name().equals(wanted)) {
                    mode = candidate;
                    break;
                }
            }
        }
        if (mode == null && index != null) {
            ControlMode[] values = ControlMode.values();
            if (index >= 0 && index < values.length) {
                mode = values[index];
            }
        }
        if (mode == null) {
            return ControlResult.fail("BAD_VALUE", "Unknown redstone mode '" + text + "'");
        }
        redstone.setControl(redstone.getThreshold(), mode);
        touch(machine);
        return ControlResult.ok("redstone mode -> " + mode.name(),
                Map.of("value", mode.name()));
    }

    private static ControlResult invokeRedstoneThreshold(AugmentableBlockEntity machine,
                                                         Map<String, Object> args) {
        IRedstoneControllableTile redstone = machine;
        if (!redstone.isControllable()) {
            return ControlResult.fail("NO_REDSTONE_CONTROL",
                    "This Thermal block has no redstone control");
        }
        Integer value = intObject(args, "value", "amount", "threshold", "power");
        if (value == null) {
            return ControlResult.fail("BAD_VALUE", "An integer threshold is required");
        }
        int clamped = Math.max(0, Math.min(15, value));
        redstone.setControl(clamped, redstone.getMode());
        touch(machine);
        return ControlResult.ok("redstone threshold -> " + clamped,
                Map.of("value", clamped));
    }

    // ------------------------------------------------------------------ helpers

    private static Direction direction(String name) {
        for (Direction direction : Direction.values()) {
            if (direction.getName().equalsIgnoreCase(name)) {
                return direction;
            }
        }
        return null;
    }

    private static SideConfig sideConfig(String text) {
        if (text == null) {
            return null;
        }
        return switch (text.trim().toLowerCase(Locale.ROOT)) {
            case "none", "disabled", "off", "0" -> SideConfig.SIDE_NONE;
            case "input", "in", "1" -> SideConfig.SIDE_INPUT;
            case "output", "out", "2" -> SideConfig.SIDE_OUTPUT;
            case "both", "io", "3" -> SideConfig.SIDE_BOTH;
            case "accessible", "access", "4" -> SideConfig.SIDE_ACCESSIBLE;
            default -> null;
        };
    }

    private static String shortName(SideConfig config) {
        if (config == null) {
            return "none";
        }
        return switch (config) {
            case SIDE_NONE -> "none";
            case SIDE_INPUT -> "input";
            case SIDE_OUTPUT -> "output";
            case SIDE_BOTH -> "both";
            case SIDE_ACCESSIBLE -> "accessible";
        };
    }

    private static ControlDescriptor indicator(String id, String label, String value,
                                               Map<String, String> extra) {
        Map<String, String> metadata = new LinkedHashMap<>(extra);
        metadata.put("value", value);
        return new ControlDescriptor(id, label, ControlKind.INDICATOR, Set.of(),
                true, false, metadata);
    }

    private static String blockId(BlockEntity be) {
        return BuiltInRegistries.BLOCK_ENTITY_TYPE.getKey(be.getType()).toString();
    }

    private static String fluidName(FluidStack fluid) {
        Component name = fluid.getDisplayName();
        return name == null ? fluid.getFluid().toString() : name.getString();
    }

    private static void touch(AugmentableBlockEntity machine) {
        machine.callBlockUpdate();
        BlockEntity be = machine;
        be.setChanged();
        if (be.getLevel() != null) {
            BlockState state = be.getBlockState();
            BlockPos pos = be.getBlockPos();
            be.getLevel().sendBlockUpdated(pos, state, state, 3);
        }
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
}
