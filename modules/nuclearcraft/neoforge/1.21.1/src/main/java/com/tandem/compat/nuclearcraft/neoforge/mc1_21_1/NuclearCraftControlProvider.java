package com.tandem.compat.nuclearcraft.neoforge.mc1_21_1;

import com.tandem.api.ControlAction;
import com.tandem.api.ControlDescriptor;
import com.tandem.api.ControlKind;
import com.tandem.api.ControlResult;
import com.tandem.api.MachineContext;
import com.tandem.api.MachineControlProvider;
import igentuman.nc.block_entity.GlobalBlockEntity;
import igentuman.nc.block_entity.MultiblockControllerBE;
import igentuman.nc.block_entity.MultiblockPortBE;
import igentuman.nc.block_entity.UniversalProcessorBE;
import net.minecraft.world.level.block.entity.BlockEntity;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;

/**
 * Tandem controls for NuclearCraft: Neoteric 1.3.x on NeoForge 1.21.1.
 *
 * <p>Public fields/methods only: {@code UniversalProcessorBE#redstoneMode} and
 * {@code toggleRedstoneMode()}, {@code MultiblockControllerBE#setForceShutdown(boolean)},
 * {@code MultiblockPortBE#redstoneModes()/getRedstoneMode()/cycleRedstoneMode()}, and the
 * public {@code GlobalBlockEntity#energyStorage}/{@code progress}/{@code maxProgress}.</p>
 */
final class NuclearCraftControlProvider implements MachineControlProvider {
    private static final String PREFIX = "nuclearcraft.";
    private static final String REDSTONE_MODE = PREFIX + "redstone_mode";
    private static final String FORCE_SHUTDOWN = PREFIX + "force_shutdown";
    private static final String PORT_REDSTONE = PREFIX + "port.redstone_mode";
    private static final String ENERGY = PREFIX + "energy";
    private static final String PROGRESS = PREFIX + "progress";

    private static final Set<ControlAction> TOGGLE_ACTIONS =
            Set.of(ControlAction.CLICK, ControlAction.SET_VALUE, ControlAction.SELECT);
    private static final Set<ControlAction> VALUE_ACTIONS =
            Set.of(ControlAction.SET_VALUE, ControlAction.SUBMIT, ControlAction.SELECT);

    private final String providerId;
    private final String targetModId;
    private final String adapterVersion;
    private final String compiledApiVersion;

    NuclearCraftControlProvider(String providerId, String targetModId, String adapterVersion,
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
        return blockEntity instanceof GlobalBlockEntity;
    }

    @Override
    public List<ControlDescriptor> describe(MachineContext context) {
        BlockEntity blockEntity = context.blockEntity(BlockEntity.class);
        if (!(blockEntity instanceof GlobalBlockEntity machine)) {
            return List.of();
        }
        List<ControlDescriptor> controls = new ArrayList<>();

        Map<String, String> energy = new LinkedHashMap<>();
        energy.put("stored", Long.toString(machine.energyStorage.getEnergyStoredL()));
        energy.put("capacity", Long.toString(machine.energyStorage.getMaxEnergyStoredL()));
        energy.put("unit", "FE");
        controls.add(new ControlDescriptor(ENERGY, "Energy buffer", ControlKind.INDICATOR,
                Set.of(), machine.hasEnergyStorage(), false, energy));

        Map<String, String> progress = new LinkedHashMap<>();
        progress.put("value", Integer.toString(machine.progress));
        progress.put("max", Integer.toString(machine.maxProgress));
        controls.add(new ControlDescriptor(PROGRESS, "Work progress", ControlKind.INDICATOR,
                Set.of(), true, false, progress));

        if (blockEntity instanceof UniversalProcessorBE processor) {
            Map<String, String> metadata = new LinkedHashMap<>();
            metadata.put("value", Integer.toString(processor.redstoneMode));
            metadata.put("options", "0,1");
            metadata.put("scope", "processor");
            controls.add(new ControlDescriptor(REDSTONE_MODE, "Redstone control",
                    ControlKind.DROPDOWN, VALUE_ACTIONS, true, false, metadata));
        }

        if (blockEntity instanceof MultiblockControllerBE controller) {
            Map<String, String> metadata = new LinkedHashMap<>();
            metadata.put("value", Boolean.toString(controller.forceShutdown));
            metadata.put("formed", Boolean.toString(controller.structureFormed()));
            metadata.put("options", "true,false");
            controls.add(new ControlDescriptor(FORCE_SHUTDOWN, "Force shutdown",
                    ControlKind.TOGGLE, TOGGLE_ACTIONS, true, true, metadata));
        }

        if (blockEntity instanceof MultiblockPortBE port) {
            String[] modes = port.redstoneModes();
            Map<String, String> metadata = new LinkedHashMap<>();
            metadata.put("value", Integer.toString(port.getRedstoneMode()));
            metadata.put("options", modes == null ? "" : String.join(",", modes));
            metadata.put("current",
                    modes != null && port.getRedstoneMode() >= 0 && port.getRedstoneMode() < modes.length
                            ? modes[port.getRedstoneMode()] : "unknown");
            controls.add(new ControlDescriptor(PORT_REDSTONE, "Port redstone mode",
                    ControlKind.DROPDOWN, VALUE_ACTIONS, port.supportsRedstone(), false, metadata));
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
        Map<String, Object> args = arguments == null ? Map.of() : arguments;
        BlockEntity blockEntity = context.blockEntity(BlockEntity.class);
        if (!(blockEntity instanceof GlobalBlockEntity machine)) {
            return ControlResult.fail("NUCLEARCRAFT_NO_MACHINE",
                    "Block entity is not a NuclearCraft machine");
        }

        try {
            if (REDSTONE_MODE.equals(controlId) && machine instanceof UniversalProcessorBE processor) {
                Integer value = intArg(args, "value", "mode");
                if (value == null) {
                    value = processor.redstoneMode == 0 ? 1 : 0;
                }
                if (value != 0 && value != 1) {
                    return ControlResult.fail("BAD_VALUE", "NuclearCraft redstone mode is 0 or 1");
                }
                processor.redstoneMode = value;
                processor.setChanged();
                return ControlResult.ok("redstone mode -> " + value, Map.of("value", value));
            }
            if (FORCE_SHUTDOWN.equals(controlId) && machine instanceof MultiblockControllerBE controller) {
                Boolean desired = desiredBoolean(args, controller.forceShutdown);
                if (desired == null) {
                    return ControlResult.fail("BAD_VALUE", "Expected true/false for force shutdown");
                }
                controller.setForceShutdown(desired);
                controller.setChanged();
                return ControlResult.ok("force shutdown -> " + desired,
                        Map.of("value", desired, "formed", controller.structureFormed()));
            }
            if (PORT_REDSTONE.equals(controlId) && machine instanceof MultiblockPortBE port) {
                String text = firstString(args, "value", "mode", "text");
                return invokePortRedstone(port, text);
            }
        } catch (RuntimeException error) {
            return ControlResult.fail("NUCLEARCRAFT_ERROR",
                    error.getClass().getSimpleName()
                            + (error.getMessage() == null ? "" : ": " + error.getMessage()));
        }
        return ControlResult.fail("UNKNOWN_CONTROL",
                "Unknown NuclearCraft control '" + controlId + "'");
    }

    private ControlResult invokePortRedstone(MultiblockPortBE port, String text) {
        String[] modes = port.redstoneModes();
        if (modes == null || modes.length == 0) {
            return ControlResult.fail("NUCLEARCRAFT_NO_REDSTONE",
                    "Port exposes no redstone modes");
        }
        int target = port.getRedstoneMode();
        if (text == null || text.isBlank() || "cycle".equalsIgnoreCase(text)) {
            target = (target + 1) % modes.length;
        } else {
            target = -1;
            for (int i = 0; i < modes.length; i++) {
                if (modes[i].equalsIgnoreCase(text.trim())) {
                    target = i;
                    break;
                }
            }
            if (target < 0) {
                try {
                    target = Integer.parseInt(text.trim());
                } catch (NumberFormatException ignored) {
                    return ControlResult.fail("BAD_VALUE",
                            "Unknown port redstone mode '" + text + "'");
                }
            }
            if (target < 0 || target >= modes.length) {
                return ControlResult.fail("BAD_VALUE",
                        "Port redstone mode must be in [0," + modes.length + ")");
            }
        }
        int guard = 0;
        while (port.getRedstoneMode() != target && guard++ <= modes.length * 2) {
            port.cycleRedstoneMode();
        }
        port.setChanged();
        Map<String, Object> data = new LinkedHashMap<>();
        data.put("value", port.getRedstoneMode());
        data.put("mode", modes[port.getRedstoneMode()]);
        return ControlResult.ok("port redstone -> " + modes[port.getRedstoneMode()], data);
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
        if ("true".equals(text) || "on".equals(text) || "yes".equals(text)
                || "1".equals(text) || "enable".equals(text) || "enabled".equals(text)) {
            return true;
        }
        if ("false".equals(text) || "off".equals(text) || "no".equals(text)
                || "0".equals(text) || "disable".equals(text) || "disabled".equals(text)) {
            return false;
        }
        return null;
    }

    private static Integer intArg(Map<String, Object> args, String... keys) {
        for (String key : keys) {
            Object raw = args.get(key);
            if (raw instanceof Number number) {
                return number.intValue();
            }
            if (raw != null) {
                try {
                    return Integer.parseInt(String.valueOf(raw).trim());
                } catch (NumberFormatException ignored) {
                    // Try the next key.
                }
            }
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
}
