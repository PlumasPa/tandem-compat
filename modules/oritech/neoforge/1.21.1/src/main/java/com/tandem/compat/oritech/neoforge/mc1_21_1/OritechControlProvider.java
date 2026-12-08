package com.tandem.compat.oritech.neoforge.mc1_21_1;

import com.tandem.api.ControlAction;
import com.tandem.api.ControlDescriptor;
import com.tandem.api.ControlKind;
import com.tandem.api.ControlResult;
import com.tandem.api.MachineContext;
import com.tandem.api.MachineControlProvider;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.world.Container;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.entity.BlockEntity;
import rearth.oritech.api.energy.containers.DynamicEnergyStorage;
import rearth.oritech.block.base.entity.ExpandableEnergyStorageBlockEntity;
import rearth.oritech.block.base.entity.MachineBlockEntity;
import rearth.oritech.block.base.entity.UpgradableMachineBlockEntity;
import rearth.oritech.util.InventoryInputMode;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;

/**
 * Tandem controls for Oritech machines (0.19.x, NeoForge 1.21.1).
 *
 * <p>Oritech machines expose a public {@link DynamicEnergyStorage}, progress/work state, an
 * inventory input mode and a displayed {@link Container}. The adapter reads those values and
 * switches the input mode by cycling the public {@code cycleInputMode()} API; nothing is written
 * directly to NBT and no client packet is forged.</p>
 *
 * <p>Controls:</p>
 * <ul>
 *   <li>{@code oritech.energy.stored|capacity} &mdash; FE buffer;</li>
 *   <li>{@code oritech.progress} / {@code .active} &mdash; machine progress and work state;</li>
 *   <li>{@code oritech.input_mode} &mdash; {@code FILL_LEFT_TO_RIGHT}, {@code FILL_EVENLY} or
 *       {@code SIDED} (machines with cycle support);</li>
 *   <li>{@code oritech.redstone_signal} / {@code .redstone_effect} &mdash; redstone telemetry on
 *       upgradable machines and energy storage;</li>
 *   <li>{@code oritech.slot.<n>} &mdash; displayed inventory (read-only).</li>
 * </ul>
 */
final class OritechControlProvider implements MachineControlProvider {
    private static final String PREFIX = "oritech.";
    private static final Set<ControlAction> SELECT_ACTIONS =
            Set.of(ControlAction.SELECT, ControlAction.SET_VALUE);

    private final String providerId;
    private final String targetModId;
    private final String adapterVersion;
    private final String compiledApiVersion;

    OritechControlProvider(String providerId, String targetModId, String adapterVersion,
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
                || blockEntity instanceof ExpandableEnergyStorageBlockEntity;
    }

    @Override
    public List<ControlDescriptor> describe(MachineContext context) {
        if (context == null) {
            return List.of();
        }
        BlockEntity blockEntity = context.blockEntity(BlockEntity.class);
        if (blockEntity == null) {
            return List.of();
        }
        List<ControlDescriptor> controls = new ArrayList<>();
        try {
            if (blockEntity instanceof MachineBlockEntity machine) {
                addEnergy(controls, machine.getEnergyStorage());
                controls.add(indicator(PREFIX + "progress", "Progress",
                        String.format(Locale.ROOT, "%.2f", machine.getProgress())));
                controls.add(indicator(PREFIX + "active", "Actively working",
                        Boolean.toString(machine.isActivelyWorking())));
                addInputMode(controls, machine.getInventoryInputMode(),
                        machine instanceof UpgradableMachineBlockEntity);
                if (machine instanceof UpgradableMachineBlockEntity upgradable) {
                    controls.add(indicator(PREFIX + "redstone_signal", "Redstone signal",
                            Integer.toString(upgradable.receivedRedstoneSignal())));
                    controls.add(indicator(PREFIX + "redstone_effect", "Redstone effect",
                            String.valueOf(upgradable.currentRedstoneEffect())));
                }
                addSlots(controls, machine.getDisplayedInventory());
            } else if (blockEntity instanceof ExpandableEnergyStorageBlockEntity storage) {
                addEnergy(controls, storage.energyStorage);
                addInputMode(controls, storage.getInventoryInputMode(), false);
                controls.add(indicator(PREFIX + "redstone_signal", "Redstone signal",
                        Integer.toString(storage.receivedRedstoneSignal())));
                controls.add(indicator(PREFIX + "redstone_effect", "Redstone effect",
                        String.valueOf(storage.currentRedstoneEffect())));
                addSlots(controls, storage.getDisplayedInventory());
            }
        } catch (RuntimeException ignored) {
            // A single broken component must not hide the rest of the machine.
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
            return ControlResult.fail("ORITECH_NO_BLOCK_ENTITY",
                    "Block entity is not an Oritech machine");
        }
        Map<String, Object> args = arguments == null ? Map.of() : arguments;
        try {
            if ((PREFIX + "input_mode").equals(controlId)
                    && blockEntity instanceof MachineBlockEntity machine) {
                if (!(machine instanceof UpgradableMachineBlockEntity)) {
                    return ControlResult.fail("UNSUPPORTED_CONTROL",
                            "This Oritech machine cannot cycle its input mode");
                }
                String text = firstString(args, "value", "text", "mode");
                InventoryInputMode desired = parseEnum(InventoryInputMode.class, text);
                if (desired == null) {
                    return ControlResult.fail("BAD_VALUE",
                            "Expected one of " + optionNames(InventoryInputMode.values()));
                }
                InventoryInputMode before = machine.getInventoryInputMode();
                for (int attempt = 0; attempt < InventoryInputMode.values().length
                        && machine.getInventoryInputMode() != desired; attempt++) {
                    machine.cycleInputMode();
                }
                if (machine.getInventoryInputMode() != desired) {
                    return ControlResult.fail("ACTION_REJECTED",
                            "Oritech did not accept input mode " + desired.name());
                }
                machine.setChanged();
                Map<String, Object> data = new LinkedHashMap<>();
                data.put("control", controlId);
                data.put("from", before == null ? "" : before.name());
                data.put("value", desired.name());
                return ControlResult.ok("input mode -> " + desired.name(), data);
            }
            if (controlId.startsWith(PREFIX)) {
                return ControlResult.fail("READ_ONLY",
                        "Oritech energy/progress/inventory state is read-only");
            }
        } catch (RuntimeException error) {
            return ControlResult.fail("ORITECH_ERROR", error.getClass().getSimpleName()
                    + (error.getMessage() == null ? "" : ": " + error.getMessage()));
        }
        return ControlResult.fail("UNKNOWN_CONTROL",
                "Unknown Oritech control '" + controlId + "'");
    }

    // ------------------------------------------------------------------ describe

    private static void addEnergy(List<ControlDescriptor> controls,
                                  DynamicEnergyStorage energy) {
        if (energy == null) {
            return;
        }
        controls.add(indicator(PREFIX + "energy.stored", "Stored energy",
                Long.toString(energy.getAmount())));
        controls.add(indicator(PREFIX + "energy.capacity", "Energy capacity",
                Long.toString(energy.getCapacity())));
    }

    private static void addInputMode(List<ControlDescriptor> controls,
                                     InventoryInputMode mode, boolean settable) {
        Map<String, String> metadata = new LinkedHashMap<>();
        metadata.put("value", mode == null ? "" : mode.name());
        metadata.put("options", optionNames(InventoryInputMode.values()));
        metadata.put("settable", Boolean.toString(settable));
        controls.add(new ControlDescriptor(PREFIX + "input_mode", "Inventory input mode",
                settable ? ControlKind.DROPDOWN : ControlKind.INDICATOR,
                settable ? SELECT_ACTIONS : Set.of(), true, false, metadata));
    }

    private static void addSlots(List<ControlDescriptor> controls, Container inventory) {
        if (inventory == null) {
            return;
        }
        for (int index = 0; index < inventory.getContainerSize() && index < 32; index++) {
            ItemStack stack = inventory.getItem(index);
            Map<String, String> metadata = new LinkedHashMap<>();
            metadata.put("value", stack.isEmpty() ? ""
                    : BuiltInRegistries.ITEM.getKey(stack.getItem()).toString());
            metadata.put("amount", Integer.toString(stack.getCount()));
            metadata.put("index", Integer.toString(index));
            metadata.put("size", Integer.toString(inventory.getContainerSize()));
            controls.add(new ControlDescriptor(PREFIX + "slot." + index, "Slot " + index,
                    ControlKind.INDICATOR, Set.of(), true, false, metadata));
        }
    }

    private static ControlDescriptor indicator(String id, String label, String value) {
        Map<String, String> metadata = new LinkedHashMap<>();
        metadata.put("value", value);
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

    private static <E extends Enum<E>> E parseEnum(Class<E> type, String text) {
        if (text == null) {
            return null;
        }
        String wanted = text.trim();
        for (E value : type.getEnumConstants()) {
            if (value.name().equalsIgnoreCase(wanted)) {
                return value;
            }
        }
        return null;
    }

    private static String optionNames(Enum<?>[] values) {
        StringBuilder builder = new StringBuilder();
        for (Enum<?> value : values) {
            if (builder.length() > 0) {
                builder.append(',');
            }
            builder.append(value.name());
        }
        return builder.toString();
    }
}
