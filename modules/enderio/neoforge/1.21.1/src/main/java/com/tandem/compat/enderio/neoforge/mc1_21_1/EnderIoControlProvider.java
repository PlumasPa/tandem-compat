package com.tandem.compat.enderio.neoforge.mc1_21_1;

import com.enderio.enderio.api.capacitor.CapacitorModifier;
import com.enderio.enderio.api.io.IOMode;
import com.enderio.enderio.api.io.RedstoneControl;
import com.enderio.enderio.api.soul.Soul;
import com.enderio.enderio.api.soul.binding.SoulBindable;
import com.enderio.enderio.foundation.block.entity.MachineBlockEntity;
import com.enderio.enderio.foundation.block.entity.PoweredMachineBlockEntity;
import com.enderio.enderio.foundation.inventory.MachineInventory;
import com.enderio.enderio.foundation.inventory.MachineInventoryLayout;
import com.enderio.enderio.foundation.state.MachineState;
import com.tandem.api.ControlAction;
import com.tandem.api.ControlCodes;
import com.tandem.api.ControlDescriptor;
import com.tandem.api.ControlKind;
import com.tandem.api.ControlResult;
import com.tandem.api.MachineContext;
import com.tandem.api.MachineControlProvider;
import net.minecraft.core.Direction;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.item.ItemStack;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;

/**
 * Tandem controls for Ender IO machines (8.2.x, NeoForge 1.21.1).
 *
 * <p>Everything is driven by Ender IO's public server-side API:</p>
 * <ul>
 *   <li>{@link MachineBlockEntity} implements {@link com.enderio.enderio.api.io.IOConfigurable},
 *       so per-side IO modes are read with {@code getIOMode(side)} and written with
 *       {@code setIOMode(side, mode)} (Ender IO translates absolute sides itself);</li>
 *   <li>{@link MachineBlockEntity#getRedstoneControl()} / {@code setRedstoneControl};</li>
 *   <li>{@link PoweredMachineBlockEntity} exposes FE storage and capacitor data;</li>
 *   <li>{@link MachineInventoryLayout} describes every slot's external/gui insert/extract
 *       permissions, which is how slot semantics are reported.</li>
 * </ul>
 *
 * <p>No menu is opened, no client packet is forged and no NBT is written.</p>
 */
final class EnderIoControlProvider implements MachineControlProvider {
    private static final String PREFIX = "enderio.";
    private static final String IO_PREFIX = PREFIX + "io.";
    private static final String REDSTONE = PREFIX + "redstone";
    private static final String STATUS = PREFIX + "status";
    private static final String ENERGY = PREFIX + "energy";
    private static final String CAPACITOR = PREFIX + "capacitor";
    private static final String SLOT_PREFIX = PREFIX + "slot.";
    private static final String SOUL = PREFIX + "soul";

    private static final Set<ControlAction> SELECT_ACTIONS =
            Set.of(ControlAction.SELECT, ControlAction.SET_VALUE);
    private static final List<RedstoneControl> REDSTONE_MODES = List.of(RedstoneControl.values());

    private final String providerId;
    private final String targetModId;
    private final String adapterVersion;
    private final String compiledApiVersion;

    EnderIoControlProvider(String providerId, String targetModId, String adapterVersion,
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
        return context.blockEntity(MachineBlockEntity.class) != null;
    }

    @Override
    public List<ControlDescriptor> describe(MachineContext context) {
        MachineBlockEntity machine = context.blockEntity(MachineBlockEntity.class);
        if (machine == null) {
            return List.of();
        }
        List<ControlDescriptor> controls = new ArrayList<>();

        if (machine.isIOConfigMutable()) {
            for (Direction side : Direction.values()) {
                List<String> options = new ArrayList<>();
                for (IOMode mode : IOMode.values()) {
                    if (machine.supportsIOMode(side, mode)) {
                        options.add(mode.getSerializedName());
                    }
                }
                if (!options.isEmpty()) {
                    controls.add(ioControl(side, machine.getIOMode(side), options));
                }
            }
        }

        if (machine.supportsRedstoneControl()) {
            Map<String, String> metadata = new LinkedHashMap<>();
            metadata.put("value", machine.getRedstoneControl().getSerializedName());
            metadata.put("options", join(REDSTONE_MODES.stream()
                    .map(RedstoneControl::getSerializedName).toList()));
            controls.add(new ControlDescriptor(REDSTONE, "Redstone control",
                    ControlKind.DROPDOWN, SELECT_ACTIONS, true, false, metadata));
        }

        controls.add(statusControl(machine));

        if (machine instanceof PoweredMachineBlockEntity powered) {
            controls.add(energyControl(powered));
            if (powered.supportsCapacitor()) {
                controls.add(capacitorControl(powered));
            }
        }

        if (machine.hasInventory()) {
            MachineInventory inventory = machine.getInventory();
            MachineInventoryLayout layout = inventory.layout();
            for (int slot = 0; slot < inventory.getSlots(); slot++) {
                controls.add(slotControl(slot, inventory.getStackInSlot(slot), layout));
            }
        }

        if (machine instanceof SoulBindable bindable && bindable.hasSoul()) {
            controls.add(soulControl(bindable.getBoundSoul()));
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
        MachineBlockEntity machine = context.blockEntity(MachineBlockEntity.class);
        if (machine == null) {
            return ControlResult.fail("ENDERIO_NOT_MACHINE",
                    "Block entity is not an Ender IO machine");
        }
        Map<String, Object> args = arguments == null ? Map.of() : arguments;
        try {
            if (controlId.startsWith(IO_PREFIX)) {
                return invokeIo(machine, controlId, args);
            }
            if (REDSTONE.equals(controlId)) {
                return invokeRedstone(machine, args);
            }
            if (STATUS.equals(controlId) || controlId.startsWith(SLOT_PREFIX)
                    || ENERGY.equals(controlId) || CAPACITOR.equals(controlId)
                    || SOUL.equals(controlId)) {
                return ControlResult.fail(ControlCodes.READ_ONLY,
                        "Control '" + controlId + "' is read-only");
            }
        } catch (RuntimeException error) {
            return ControlResult.fail("ENDERIO_ERROR",
                    error.getClass().getSimpleName()
                            + (error.getMessage() == null ? "" : ": " + error.getMessage()));
        }
        return ControlResult.fail(ControlCodes.UNSUPPORTED_CONTROL,
                "Unknown Ender IO control '" + controlId + "'");
    }

    private ControlResult invokeIo(MachineBlockEntity machine, String controlId,
                                   Map<String, Object> args) {
        Direction side = Direction.byName(controlId.substring(IO_PREFIX.length()));
        if (side == null) {
            return ControlResult.fail(ControlCodes.INVALID_ARGS,
                    "Unknown side in '" + controlId + "'");
        }
        if (!machine.isIOConfigMutable()) {
            return ControlResult.fail("ENDERIO_FIXED_IO",
                    "Machine IO configuration is not mutable");
        }
        String text = firstString(args, "value", "text", "mode");
        if (text == null || text.isBlank()) {
            return ControlResult.fail(ControlCodes.INVALID_ARGS,
                    "An IO mode is required (none/push/pull/both/disable)");
        }
        IOMode mode = parseIOMode(text);
        if (mode == null) {
            return ControlResult.fail(ControlCodes.INVALID_ARGS,
                    "Unknown Ender IO mode '" + text + "'");
        }
        if (!machine.supportsIOMode(side, mode)) {
            return ControlResult.fail("ENDERIO_UNSUPPORTED_MODE",
                    "Mode '" + mode.getSerializedName() + "' is not supported on "
                            + side.getSerializedName());
        }
        machine.setIOMode(side, mode);
        machine.setChanged();
        Map<String, Object> data = new LinkedHashMap<>();
        data.put("control", controlId);
        data.put("side", side.getSerializedName());
        data.put("value", mode.getSerializedName());
        return ControlResult.ok("IO " + side.getSerializedName() + " -> "
                + mode.getSerializedName(), data);
    }

    private ControlResult invokeRedstone(MachineBlockEntity machine, Map<String, Object> args) {
        if (!machine.supportsRedstoneControl()) {
            return ControlResult.fail("ENDERIO_NO_REDSTONE",
                    "Machine does not support redstone control");
        }
        String text = firstString(args, "value", "text", "mode");
        if (text == null || text.isBlank()) {
            return ControlResult.fail(ControlCodes.INVALID_ARGS,
                    "A redstone mode is required");
        }
        RedstoneControl control = parseRedstone(text);
        if (control == null) {
            return ControlResult.fail(ControlCodes.INVALID_ARGS,
                    "Unknown redstone mode '" + text + "'");
        }
        machine.setRedstoneControl(control);
        machine.setChanged();
        Map<String, Object> data = new LinkedHashMap<>();
        data.put("control", REDSTONE);
        data.put("value", control.getSerializedName());
        return ControlResult.ok("redstone -> " + control.getSerializedName(), data);
    }

    private static ControlDescriptor ioControl(Direction side, IOMode current,
                                               List<String> options) {
        Map<String, String> metadata = new LinkedHashMap<>();
        metadata.put("value", current.getSerializedName());
        metadata.put("options", join(options));
        metadata.put("side", side.getSerializedName());
        return new ControlDescriptor(IO_PREFIX + side.getSerializedName(),
                "IO " + side.getSerializedName(), ControlKind.DROPDOWN, SELECT_ACTIONS,
                true, false, metadata);
    }

    private static ControlDescriptor statusControl(MachineBlockEntity machine) {
        Set<MachineState> states = machine.getMachineStates();
        List<String> names = new ArrayList<>();
        for (MachineState state : states) {
            names.add(state.type().getSerializedName() + ":" + state.component().getString());
        }
        Map<String, String> metadata = new LinkedHashMap<>();
        metadata.put("value", names.isEmpty() ? "idle" : names.get(0));
        metadata.put("states", join(names));
        metadata.put("active", Boolean.toString(machine.isActive()));
        metadata.put("options", "idle,active,error,disabled");
        return new ControlDescriptor(STATUS, "Machine state", ControlKind.INDICATOR,
                Set.of(ControlAction.CLICK), true, false, metadata);
    }

    private static ControlDescriptor energyControl(PoweredMachineBlockEntity machine) {
        Map<String, String> metadata = new LinkedHashMap<>();
        metadata.put("value", Long.toString(machine.getEnergyStorage().getEnergyStored()));
        metadata.put("stored", Integer.toString(machine.getEnergyStorage().getEnergyStored()));
        metadata.put("capacity", Integer.toString(machine.getMaxEnergyStored()));
        metadata.put("max_use", Integer.toString(machine.getMaxEnergyUse()));
        metadata.put("energy_mode", machine.energyIOMode().name().toLowerCase(Locale.ROOT));
        metadata.put("unit", "FE");
        return new ControlDescriptor(ENERGY, "Energy", ControlKind.INDICATOR,
                Set.of(ControlAction.CLICK), true, false, metadata);
    }

    private static ControlDescriptor capacitorControl(PoweredMachineBlockEntity machine) {
        Map<String, String> metadata = new LinkedHashMap<>();
        ItemStack capacitor = machine.getCapacitorItem();
        metadata.put("installed", Boolean.toString(machine.isCapacitorInstalled()));
        metadata.put("required", Boolean.toString(machine.requiresCapacitor()));
        metadata.put("item", capacitor.isEmpty() ? "minecraft:air"
                : BuiltInRegistries.ITEM.getKey(capacitor.getItem()).toString());
        if (machine.isCapacitorInstalled()) {
            var data = machine.getCapacitorData();
            metadata.put("base", Float.toString(data.base()));
            List<String> modifiers = new ArrayList<>();
            for (Map.Entry<CapacitorModifier, Float> entry : data.modifiers().entrySet()) {
                modifiers.add(entry.getKey().getSerializedName() + "=" + entry.getValue());
            }
            metadata.put("modifiers", join(modifiers));
            metadata.put("value", Float.toString(data.base()));
        } else {
            metadata.put("value", "0.0");
        }
        return new ControlDescriptor(CAPACITOR, "Capacitor", ControlKind.INDICATOR,
                Set.of(ControlAction.CLICK), true, false, metadata);
    }

    private static ControlDescriptor slotControl(int slot, ItemStack stack,
                                                 MachineInventoryLayout layout) {
        boolean insert = layout.canInsert(slot) || layout.guiCanInsert(slot);
        boolean extract = layout.canExtract(slot) || layout.guiCanExtract(slot);
        String role;
        if (slot == layout.getCapacitorSlot()) {
            role = "capacitor";
        } else if (insert && extract) {
            role = "both";
        } else if (insert) {
            role = "input";
        } else if (extract) {
            role = "output";
        } else {
            role = "internal";
        }
        Map<String, String> metadata = new LinkedHashMap<>();
        metadata.put("slot", Integer.toString(slot));
        metadata.put("role", role);
        metadata.put("insert", Boolean.toString(insert));
        metadata.put("extract", Boolean.toString(extract));
        metadata.put("limit", Integer.toString(layout.getStackLimit(slot)));
        metadata.put("item", stack.isEmpty() ? "minecraft:air"
                : BuiltInRegistries.ITEM.getKey(stack.getItem()).toString());
        metadata.put("count", Integer.toString(stack.getCount()));
        metadata.put("value", stack.isEmpty() ? "" : stack.getCount() + "x " + metadata.get("item"));
        return new ControlDescriptor(SLOT_PREFIX + slot, "Slot " + slot + " (" + role + ")",
                ControlKind.INDICATOR, Set.of(ControlAction.CLICK), true, false, metadata);
    }

    private static ControlDescriptor soulControl(Soul soul) {
        Map<String, String> metadata = new LinkedHashMap<>();
        EntityType<?> type = soul.entityType();
        String id = type == null ? "none" : BuiltInRegistries.ENTITY_TYPE.getKey(type).toString();
        metadata.put("entity", id);
        metadata.put("value", id);
        return new ControlDescriptor(SOUL, "Bound soul", ControlKind.INDICATOR,
                Set.of(ControlAction.CLICK), true, false, metadata);
    }

    private static IOMode parseIOMode(String text) {
        String normalized = text.trim().toLowerCase(Locale.ROOT);
        if ("disabled".equals(normalized)) {
            normalized = "disable";
        }
        if ("off".equals(normalized)) {
            normalized = "none";
        }
        for (IOMode mode : IOMode.values()) {
            if (mode.getSerializedName().equals(normalized)
                    || mode.name().equalsIgnoreCase(normalized)) {
                return mode;
            }
        }
        return null;
    }

    private static RedstoneControl parseRedstone(String text) {
        String normalized = text.trim().toLowerCase(Locale.ROOT).replace('-', '_');
        for (RedstoneControl control : RedstoneControl.values()) {
            if (control.getSerializedName().equals(normalized)
                    || control.name().equalsIgnoreCase(normalized)) {
                return control;
            }
        }
        if ("always".equals(normalized) || "always_on".equals(normalized)) {
            return RedstoneControl.ALWAYS_ACTIVE;
        }
        if ("signal".equals(normalized) || "on_signal".equals(normalized)) {
            return RedstoneControl.ACTIVE_WITH_SIGNAL;
        }
        if ("no_signal".equals(normalized) || "without_signal".equals(normalized)) {
            return RedstoneControl.ACTIVE_WITHOUT_SIGNAL;
        }
        if ("never".equals(normalized) || "off".equals(normalized)) {
            return RedstoneControl.NEVER_ACTIVE;
        }
        return null;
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

    private static String join(List<String> values) {
        return String.join(",", values);
    }
}
