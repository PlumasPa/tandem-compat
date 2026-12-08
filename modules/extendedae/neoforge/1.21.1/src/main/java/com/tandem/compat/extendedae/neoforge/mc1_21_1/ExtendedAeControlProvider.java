package com.tandem.compat.extendedae.neoforge.mc1_21_1;

import appeng.api.storage.cells.CellState;
import com.glodblock.github.extendedae.common.tileentities.TileExDrive;
import com.glodblock.github.extendedae.common.tileentities.TileExInterface;
import com.glodblock.github.extendedae.common.tileentities.TileExPatternProvider;
import com.glodblock.github.extendedae.common.tileentities.TileWirelessConnector;
import com.tandem.api.ControlAction;
import com.tandem.api.ControlDescriptor;
import com.tandem.api.ControlKind;
import com.tandem.api.ControlResult;
import com.tandem.api.MachineContext;
import com.tandem.api.MachineControlProvider;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.world.item.Item;
import net.minecraft.world.level.block.entity.BlockEntity;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;

/**
 * Tandem controls for ExtendedAE (2.2.x, NeoForge 1.21.1).
 *
 * <p>Covered blocks, all through public ExtendedAE/AE2 methods:</p>
 * <ul>
 *   <li>{@link TileWirelessConnector} &mdash; frequency, connected peer, power draw, link and
 *       disconnect;</li>
 *   <li>{@link TileExInterface} &mdash; config page index;</li>
 *   <li>{@link TileExDrive} &mdash; storage priority and cell states;</li>
 *   <li>{@link TileExPatternProvider} &mdash; pattern-provider priority and pattern count.</li>
 * </ul>
 *
 * <p>No ExtendedAE pattern-search client setting is exposed: it belongs to the pattern access
 * terminal's menu, not to the provider block. No GUI is opened and no packet is forged.</p>
 */
final class ExtendedAeControlProvider implements MachineControlProvider {
    private static final String PREFIX = "extendedae.";
    private static final String WIRELESS = PREFIX + "wireless.";
    private static final String INTERFACE = PREFIX + "interface.";
    private static final String DRIVE = PREFIX + "drive.";
    private static final String PATTERN = PREFIX + "pattern_provider.";

    private static final Set<ControlAction> NUMBER_ACTIONS =
            Set.of(ControlAction.SET_VALUE, ControlAction.INCREMENT, ControlAction.DECREMENT);
    private static final Set<ControlAction> LINK_ACTIONS =
            Set.of(ControlAction.CLICK, ControlAction.SET_VALUE, ControlAction.SUBMIT);
    private static final int MAX_CELLS = 32;
    private static final int MAX_PAGE = 15;

    private final String providerId;
    private final String targetModId;
    private final String adapterVersion;
    private final String compiledApiVersion;

    ExtendedAeControlProvider(String providerId, String targetModId, String adapterVersion,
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
        BlockEntity entity = context.blockEntity(BlockEntity.class);
        return entity instanceof TileWirelessConnector
                || entity instanceof TileExInterface
                || entity instanceof TileExDrive
                || entity instanceof TileExPatternProvider;
    }

    @Override
    public List<ControlDescriptor> describe(MachineContext context) {
        BlockEntity entity = context == null ? null : context.blockEntity(BlockEntity.class);
        if (entity == null) {
            return List.of();
        }
        List<ControlDescriptor> controls = new ArrayList<>();
        if (entity instanceof TileWirelessConnector connector) {
            addWirelessControls(controls, connector);
        }
        if (entity instanceof TileExInterface exInterface) {
            addInterfaceControls(controls, exInterface);
        }
        if (entity instanceof TileExDrive drive) {
            addDriveControls(controls, drive);
        }
        if (entity instanceof TileExPatternProvider provider) {
            addPatternProviderControls(controls, provider);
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
        BlockEntity entity = context.blockEntity(BlockEntity.class);
        if (entity == null) {
            return ControlResult.fail("EXTENDEDAE_NO_BLOCK",
                    "Block entity is not an ExtendedAE machine");
        }
        Map<String, Object> args = arguments == null ? Map.of() : arguments;
        try {
            if (controlId.startsWith(WIRELESS)) {
                if (!(entity instanceof TileWirelessConnector connector)) {
                    return ControlResult.fail("EXTENDEDAE_WRONG_BLOCK",
                            "This block is not an ExtendedAE wireless connector");
                }
                return invokeWireless(connector, controlId, args);
            }
            if (controlId.startsWith(INTERFACE)) {
                if (!(entity instanceof TileExInterface exInterface)) {
                    return ControlResult.fail("EXTENDEDAE_WRONG_BLOCK",
                            "This block is not an ExtendedAE interface");
                }
                return invokeInterface(exInterface, controlId, args);
            }
            if (controlId.startsWith(DRIVE)) {
                if (!(entity instanceof TileExDrive drive)) {
                    return ControlResult.fail("EXTENDEDAE_WRONG_BLOCK",
                            "This block is not an ExtendedAE drive");
                }
                return invokeDrive(drive, controlId, args);
            }
            if (controlId.startsWith(PATTERN)) {
                if (!(entity instanceof TileExPatternProvider provider)) {
                    return ControlResult.fail("EXTENDEDAE_WRONG_BLOCK",
                            "This block is not an ExtendedAE pattern provider");
                }
                return invokePatternProvider(provider, controlId, args);
            }
        } catch (RuntimeException error) {
            return ControlResult.fail("EXTENDEDAE_ERROR", describeError(error));
        }
        return ControlResult.fail("UNKNOWN_CONTROL", "Unknown ExtendedAE control '"
                + controlId + "'");
    }

    // ------------------------------------------------------------------ describe

    private static void addWirelessControls(List<ControlDescriptor> controls,
                                            TileWirelessConnector connector) {
        long frequency;
        boolean connected;
        double powerUse;
        try {
            frequency = connector.getFrequency();
            connected = connector.isConnected();
            powerUse = connector.getPowerUse();
        } catch (RuntimeException error) {
            return;
        }
        Map<String, String> frequencyMetadata = new LinkedHashMap<>();
        frequencyMetadata.put("value", Long.toString(frequency));
        controls.add(new ControlDescriptor(WIRELESS + "frequency", "Wireless frequency",
                ControlKind.INDICATOR, Set.of(), true, false, frequencyMetadata));

        Map<String, String> connectedMetadata = new LinkedHashMap<>();
        connectedMetadata.put("value", Boolean.toString(connected));
        connectedMetadata.put("options", "true,false");
        controls.add(new ControlDescriptor(WIRELESS + "connected", "Wireless link state",
                ControlKind.INDICATOR, Set.of(), true, false, connectedMetadata));

        Map<String, String> otherMetadata = new LinkedHashMap<>();
        var other = connector.getOtherSide();
        otherMetadata.put("value", other == null ? ""
                : other.getX() + "," + other.getY() + "," + other.getZ());
        controls.add(new ControlDescriptor(WIRELESS + "other", "Wireless peer",
                ControlKind.INDICATOR, Set.of(), true, false, otherMetadata));

        Map<String, String> powerMetadata = new LinkedHashMap<>();
        powerMetadata.put("value", Long.toString(Math.round(powerUse)));
        powerMetadata.put("unit", "AE/t");
        controls.add(new ControlDescriptor(WIRELESS + "power", "Wireless power draw",
                ControlKind.INDICATOR, Set.of(), true, false, powerMetadata));

        Map<String, String> linkMetadata = new LinkedHashMap<>();
        linkMetadata.put("arguments", "frequency");
        linkMetadata.put("value", Long.toString(frequency));
        linkMetadata.put("note", "linking replaces the current frequency");
        controls.add(new ControlDescriptor(WIRELESS + "link", "Link wireless connector",
                ControlKind.TEXT_FIELD, LINK_ACTIONS, true, true, linkMetadata));

        Map<String, String> disconnectMetadata = new LinkedHashMap<>();
        disconnectMetadata.put("value", Boolean.toString(connected));
        controls.add(new ControlDescriptor(WIRELESS + "disconnect",
                "Disconnect wireless connector", ControlKind.BUTTON,
                Set.of(ControlAction.CLICK), true, true, disconnectMetadata));
    }

    private static void addInterfaceControls(List<ControlDescriptor> controls,
                                             TileExInterface exInterface) {
        int page;
        try {
            page = exInterface.getPage();
        } catch (RuntimeException error) {
            return;
        }
        Map<String, String> metadata = new LinkedHashMap<>();
        metadata.put("value", Integer.toString(page));
        metadata.put("min", "0");
        metadata.put("max", Integer.toString(MAX_PAGE));
        controls.add(new ControlDescriptor(INTERFACE + "page", "Interface page",
                ControlKind.SLIDER, NUMBER_ACTIONS, true, false, metadata));
    }

    private static void addDriveControls(List<ControlDescriptor> controls,
                                         TileExDrive drive) {
        int priority;
        int cells;
        try {
            priority = drive.getPriority();
            cells = Math.max(0, drive.getCellCount());
        } catch (RuntimeException error) {
            return;
        }
        Map<String, String> priorityMetadata = new LinkedHashMap<>();
        priorityMetadata.put("value", Integer.toString(priority));
        priorityMetadata.put("min", Integer.toString(-1_000_000));
        priorityMetadata.put("max", Integer.toString(1_000_000));
        controls.add(new ControlDescriptor(DRIVE + "priority", "Drive priority",
                ControlKind.SLIDER, NUMBER_ACTIONS, true, false, priorityMetadata));

        Map<String, String> countMetadata = new LinkedHashMap<>();
        countMetadata.put("value", Integer.toString(cells));
        controls.add(new ControlDescriptor(DRIVE + "cells", "Drive cells",
                ControlKind.INDICATOR, Set.of(), true, false, countMetadata));

        int shown = Math.min(cells, MAX_CELLS);
        for (int slot = 0; slot < shown; slot++) {
            Item item;
            CellState state;
            try {
                item = drive.getCellItem(slot);
                state = drive.getCellStatus(slot);
            } catch (RuntimeException ignored) {
                continue;
            }
            Map<String, String> metadata = new LinkedHashMap<>();
            metadata.put("value", item == null
                    ? "" : BuiltInRegistries.ITEM.getKey(item).toString());
            metadata.put("state", state == null ? "" : state.name());
            metadata.put("slot", Integer.toString(slot));
            controls.add(new ControlDescriptor(DRIVE + "status." + slot,
                    "Drive cell " + slot, ControlKind.INDICATOR, Set.of(),
                    true, false, metadata));
        }
    }

    private static void addPatternProviderControls(List<ControlDescriptor> controls,
                                                   TileExPatternProvider provider) {
        if (provider.getLogic() == null) {
            return;
        }
        int priority;
        int patterns;
        try {
            priority = provider.getLogic().getPriority();
            patterns = provider.getLogic().getPatternInv().size();
        } catch (RuntimeException error) {
            return;
        }
        Map<String, String> priorityMetadata = new LinkedHashMap<>();
        priorityMetadata.put("value", Integer.toString(priority));
        priorityMetadata.put("min", Integer.toString(-1_000_000));
        priorityMetadata.put("max", Integer.toString(1_000_000));
        controls.add(new ControlDescriptor(PATTERN + "priority",
                "Pattern provider priority", ControlKind.SLIDER, NUMBER_ACTIONS,
                true, false, priorityMetadata));

        Map<String, String> patternMetadata = new LinkedHashMap<>();
        patternMetadata.put("value", Integer.toString(patterns));
        controls.add(new ControlDescriptor(PATTERN + "patterns", "Pattern slots",
                ControlKind.INDICATOR, Set.of(), true, false, patternMetadata));
    }

    // ------------------------------------------------------------------ invoke

    private static ControlResult invokeWireless(TileWirelessConnector connector,
                                                String controlId, Map<String, Object> args) {
        String property = controlId.substring(WIRELESS.length());
        if ("link".equals(property)) {
            Long frequency = longObject(args, "frequency", "value", "freq");
            if (frequency == null || frequency < 0L) {
                return ControlResult.fail("BAD_VALUE",
                        "Expected a non-negative frequency");
            }
            connector.setFrequency(frequency);
            connector.reactive();
            connector.setChanged();
            Map<String, Object> data = new LinkedHashMap<>();
            data.put("control", controlId);
            data.put("value", frequency);
            return ControlResult.ok("wireless connector linked at " + frequency, data);
        }
        if ("disconnect".equals(property)) {
            connector.disconnect();
            connector.setChanged();
            Map<String, Object> data = new LinkedHashMap<>();
            data.put("control", controlId);
            data.put("value", false);
            return ControlResult.ok("wireless connector disconnected", data);
        }
        return ControlResult.fail("READ_ONLY",
                "ExtendedAE wireless status is read-only");
    }

    private static ControlResult invokeInterface(TileExInterface exInterface,
                                                 String controlId, Map<String, Object> args) {
        String property = controlId.substring(INTERFACE.length());
        if (!"page".equals(property)) {
            return ControlResult.fail("UNKNOWN_CONTROL",
                    "Unknown ExtendedAE interface control '" + controlId + "'");
        }
        Integer requested = intObject(args, "value", "page", "index");
        if (requested == null) {
            return ControlResult.fail("BAD_VALUE", "Expected a numeric page index");
        }
        int page = Math.max(0, Math.min(requested, MAX_PAGE));
        exInterface.setPage(page);
        exInterface.setChanged();
        Map<String, Object> data = new LinkedHashMap<>();
        data.put("control", controlId);
        data.put("value", page);
        return ControlResult.ok("interface page -> " + page, data);
    }

    private static ControlResult invokeDrive(TileExDrive drive, String controlId,
                                             Map<String, Object> args) {
        if (!(DRIVE + "priority").equals(controlId)) {
            return ControlResult.fail("READ_ONLY", "ExtendedAE drive cells are read-only");
        }
        Integer requested = intObject(args, "value", "priority", "amount");
        if (requested == null) {
            return ControlResult.fail("BAD_VALUE", "Expected a numeric priority");
        }
        int priority = Math.max(-1_000_000, Math.min(requested, 1_000_000));
        drive.setPriority(priority);
        drive.setChanged();
        Map<String, Object> data = new LinkedHashMap<>();
        data.put("control", controlId);
        data.put("value", priority);
        return ControlResult.ok("drive priority -> " + priority, data);
    }

    private static ControlResult invokePatternProvider(TileExPatternProvider provider,
                                                       String controlId,
                                                       Map<String, Object> args) {
        if (!(PATTERN + "priority").equals(controlId)) {
            return ControlResult.fail("READ_ONLY",
                    "ExtendedAE pattern slots are read-only");
        }
        if (provider.getLogic() == null) {
            return ControlResult.fail("EXTENDEDAE_NO_LOGIC",
                    "Pattern provider logic is unavailable");
        }
        Integer requested = intObject(args, "value", "priority", "amount");
        if (requested == null) {
            return ControlResult.fail("BAD_VALUE", "Expected a numeric priority");
        }
        int priority = Math.max(-1_000_000, Math.min(requested, 1_000_000));
        provider.getLogic().setPriority(priority);
        provider.getLogic().saveChanges();
        provider.setChanged();
        Map<String, Object> data = new LinkedHashMap<>();
        data.put("control", controlId);
        data.put("value", priority);
        return ControlResult.ok("pattern provider priority -> " + priority, data);
    }

    // ------------------------------------------------------------------ helpers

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

    private static Long longObject(Map<String, Object> args, String... keys) {
        for (String key : keys) {
            Object raw = args.get(key);
            if (raw instanceof Number number) {
                return number.longValue();
            }
            if (raw != null) {
                try {
                    return Long.parseLong(String.valueOf(raw).trim());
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
