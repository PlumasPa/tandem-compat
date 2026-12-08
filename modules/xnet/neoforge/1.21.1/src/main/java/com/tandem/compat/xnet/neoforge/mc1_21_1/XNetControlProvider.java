package com.tandem.compat.xnet.neoforge.mc1_21_1;

import com.tandem.api.ControlAction;
import com.tandem.api.ControlDescriptor;
import com.tandem.api.ControlKind;
import com.tandem.api.ControlResult;
import com.tandem.api.MachineContext;
import com.tandem.api.MachineControlProvider;
import mcjty.rftoolsbase.api.xnet.channels.IChannelType;
import mcjty.rftoolsbase.api.xnet.keys.NetworkId;
import mcjty.rftoolsbase.api.xnet.keys.SidedPos;
import mcjty.xnet.modules.cables.blocks.ConnectorTileEntity;
import mcjty.xnet.modules.controller.ChannelInfo;
import mcjty.xnet.modules.controller.blocks.TileEntityController;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.world.level.block.state.BlockState;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;

/**
 * Tandem controls for XNet controllers and cable connectors (7.0.x, NeoForge 1.21.1).
 *
 * <p>Controllers expose their live channel list through
 * {@link TileEntityController#getChannels()}, and each {@link ChannelInfo} has public
 * {@code setChannelName}/{@code setEnabled} mutators. Connectors expose
 * {@link ConnectorTileEntity#setEnabled(Direction, boolean)},
 * {@link ConnectorTileEntity#setConnectorName(String)}, the per-side power output and the local
 * energy buffer. Channel creation/removal and connector JSON settings are handled by private
 * command methods in 7.0.x, so those operations are reported as unavailable instead of being
 * emulated through GUI packets. No NBT is read or written.</p>
 */
final class XNetControlProvider implements MachineControlProvider {
    private static final String PREFIX = "xnet.";
    private static final String CHANNEL_PREFIX = PREFIX + "channel.";
    private static final String CONNECTED_PREFIX = PREFIX + "connected.";
    private static final String CONNECTOR_PREFIX = PREFIX + "connector.";
    private static final String CONTROLLER_STATUS = PREFIX + "status";
    private static final String CONNECTOR_STATUS = CONNECTOR_PREFIX + "status";
    private static final String CONNECTOR_NAME = CONNECTOR_PREFIX + "name";
    private static final String CONNECTOR_ENERGY = CONNECTOR_PREFIX + "energy";
    private static final String CONNECTOR_PULSES = CONNECTOR_PREFIX + "pulse_counter";
    private static final String CONNECTOR_ENABLED_PREFIX = CONNECTOR_PREFIX + "enabled.";
    private static final String CONNECTOR_POWER_PREFIX = CONNECTOR_PREFIX + "power.";

    private static final Set<ControlAction> SET_ACTIONS =
            Set.of(ControlAction.SET_VALUE, ControlAction.SELECT);
    private static final Set<ControlAction> TOGGLE_ACTIONS =
            Set.of(ControlAction.CLICK, ControlAction.SET_VALUE, ControlAction.SELECT);
    private static final Set<ControlAction> TEXT_ACTIONS = Set.of(ControlAction.SET_VALUE);

    private final String providerId;
    private final String targetModId;
    private final String adapterVersion;
    private final String compiledApiVersion;

    XNetControlProvider(String providerId, String targetModId, String adapterVersion,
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
        return context.blockEntity(TileEntityController.class) != null
                || context.blockEntity(ConnectorTileEntity.class) != null;
    }

    @Override
    public List<ControlDescriptor> describe(MachineContext context) {
        if (context == null) {
            return List.of();
        }
        List<ControlDescriptor> controls = new ArrayList<>();
        TileEntityController controller = context.blockEntity(TileEntityController.class);
        if (controller != null) {
            controls.addAll(describeController(controller));
        }
        ConnectorTileEntity connector = context.blockEntity(ConnectorTileEntity.class);
        if (connector != null) {
            controls.addAll(describeConnector(connector));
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
        try {
            if (controlId.startsWith(CONNECTOR_PREFIX)) {
                ConnectorTileEntity connector = context.blockEntity(ConnectorTileEntity.class);
                return connector == null
                        ? ControlResult.fail("XNET_NOT_CONNECTOR",
                                "Block entity is not an XNet connector")
                        : invokeConnector(connector, controlId, args);
            }
            if (CONTROLLER_STATUS.equals(controlId) || controlId.startsWith(CONNECTED_PREFIX)
                    || controlId.startsWith(CHANNEL_PREFIX)) {
                TileEntityController controller = context.blockEntity(TileEntityController.class);
                return controller == null
                        ? ControlResult.fail("XNET_NOT_CONTROLLER",
                                "Block entity is not an XNet controller")
                        : invokeController(controller, controlId, args);
            }
        } catch (RuntimeException error) {
            return ControlResult.fail("XNET_ERROR",
                    error.getClass().getSimpleName()
                            + (error.getMessage() == null ? "" : ": " + error.getMessage()));
        }
        return ControlResult.fail("UNKNOWN_CONTROL", "Unknown XNet control '" + controlId + "'");
    }

    private static List<ControlDescriptor> describeController(TileEntityController controller) {
        List<ControlDescriptor> controls = new ArrayList<>();
        List<ChannelInfo> channels;
        try {
            channels = controller.getChannels();
        } catch (RuntimeException error) {
            channels = List.of();
        }
        List<SidedPos> connected;
        try {
            connected = controller.getConnectedBlockPositions();
        } catch (RuntimeException error) {
            connected = List.of();
        }

        Map<String, String> status = new LinkedHashMap<>();
        NetworkId networkId = controller.getNetworkId();
        status.put("network", networkId == null ? "" : networkId.toString());
        status.put("channels", Integer.toString(channels == null ? 0 : channels.size()));
        status.put("max_channels", Integer.toString(ChannelInfo.MAX_CHANNELS));
        status.put("connected_blocks", Integer.toString(connected == null ? 0 : connected.size()));
        status.put("colors", Integer.toString(controller.getColors()));
        controls.add(new ControlDescriptor(CONTROLLER_STATUS, "Network status",
                ControlKind.INDICATOR, Set.of(), true, false, status));

        if (channels != null) {
            for (int i = 0; i < channels.size(); i++) {
                ChannelInfo channel = channels.get(i);
                if (channel == null || channel.isEmpty()) {
                    continue;
                }
                Map<String, String> metadata = new LinkedHashMap<>();
                metadata.put("name", channel.getChannelName() == null ? "" : channel.getChannelName());
                metadata.put("enabled", Boolean.toString(channel.isEnabled()));
                IChannelType type = channel.getType();
                metadata.put("type", type == null ? "" : type.getID());
                metadata.put("connectors", Integer.toString(
                        channel.getConnectors() == null ? 0 : channel.getConnectors().size()));
                metadata.put("index", Integer.toString(i));
                controls.add(new ControlDescriptor(CHANNEL_PREFIX + i, "Channel " + i,
                        ControlKind.INDICATOR, Set.of(), true, false, metadata));

                Map<String, String> name = new LinkedHashMap<>();
                name.put("value", channel.getChannelName() == null ? "" : channel.getChannelName());
                name.put("accepts", "text");
                controls.add(new ControlDescriptor(CHANNEL_PREFIX + i + ".name",
                        "Channel " + i + " name", ControlKind.TEXT_FIELD, TEXT_ACTIONS,
                        true, false, name));

                Map<String, String> enabled = new LinkedHashMap<>();
                enabled.put("value", Boolean.toString(channel.isEnabled()));
                enabled.put("options", "true,false");
                controls.add(new ControlDescriptor(CHANNEL_PREFIX + i + ".enabled",
                        "Channel " + i + " enabled", ControlKind.TOGGLE, TOGGLE_ACTIONS,
                        true, false, enabled));
            }
        }

        if (connected != null) {
            for (int i = 0; i < connected.size(); i++) {
                SidedPos sided = connected.get(i);
                Map<String, String> metadata = new LinkedHashMap<>();
                metadata.put("x", Integer.toString(sided.pos().getX()));
                metadata.put("y", Integer.toString(sided.pos().getY()));
                metadata.put("z", Integer.toString(sided.pos().getZ()));
                metadata.put("side", sided.side() == null ? "" : sided.side().getName());
                controls.add(new ControlDescriptor(CONNECTED_PREFIX + i, "Connected " + i,
                        ControlKind.INDICATOR, Set.of(), true, false, metadata));
            }
        }
        return controls;
    }

    private static List<ControlDescriptor> describeConnector(ConnectorTileEntity connector) {
        List<ControlDescriptor> controls = new ArrayList<>();
        Map<String, String> status = new LinkedHashMap<>();
        status.put("name", connector.getConnectorName() == null ? "" : connector.getConnectorName());
        status.put("energy", Integer.toString(connector.getEnergy()));
        status.put("energy_capacity", Integer.toString(connector.getMaxEnergy()));
        status.put("pulse_counter", Integer.toString(connector.getPulseCounter()));
        BlockState mimic = connector.getMimicBlock();
        status.put("mimic", mimic == null ? ""
                : BuiltInRegistries.BLOCK.getKey(mimic.getBlock()).toString());
        controls.add(new ControlDescriptor(CONNECTOR_STATUS, "Connector status",
                ControlKind.INDICATOR, Set.of(), true, false, status));

        Map<String, String> name = new LinkedHashMap<>();
        name.put("value", connector.getConnectorName() == null ? "" : connector.getConnectorName());
        name.put("accepts", "text");
        controls.add(new ControlDescriptor(CONNECTOR_NAME, "Connector name",
                ControlKind.TEXT_FIELD, TEXT_ACTIONS, true, false, name));

        Map<String, String> energy = new LinkedHashMap<>();
        energy.put("value", Integer.toString(connector.getEnergy()));
        energy.put("capacity", Integer.toString(connector.getMaxEnergy()));
        energy.put("unit", "FE");
        controls.add(new ControlDescriptor(CONNECTOR_ENERGY, "Connector energy",
                ControlKind.INDICATOR, Set.of(), true, false, energy));

        Map<String, String> pulses = new LinkedHashMap<>();
        pulses.put("value", Integer.toString(connector.getPulseCounter()));
        controls.add(new ControlDescriptor(CONNECTOR_PULSES, "Pulse counter",
                ControlKind.INDICATOR, Set.of(), true, false, pulses));

        for (Direction side : Direction.values()) {
            Map<String, String> enabled = new LinkedHashMap<>();
            enabled.put("value", Boolean.toString(connector.isEnabled(side)));
            enabled.put("options", "true,false");
            enabled.put("side", side.getName());
            controls.add(new ControlDescriptor(CONNECTOR_ENABLED_PREFIX + side.getName(),
                    "Enabled " + side.getName(), ControlKind.TOGGLE, TOGGLE_ACTIONS,
                    true, false, enabled));

            Map<String, String> power = new LinkedHashMap<>();
            power.put("value", Integer.toString(connector.getPowerOut(side)));
            power.put("side", side.getName());
            controls.add(new ControlDescriptor(CONNECTOR_POWER_PREFIX + side.getName(),
                    "Power " + side.getName(), ControlKind.INDICATOR, Set.of(), true, false,
                    power));
        }
        return controls;
    }

    private ControlResult invokeController(TileEntityController controller, String controlId,
                                           Map<String, Object> args) {
        if (CONTROLLER_STATUS.equals(controlId) || controlId.startsWith(CONNECTED_PREFIX)) {
            return ControlResult.fail("READ_ONLY", "Control '" + controlId + "' is read-only");
        }
        String remainder = controlId.substring(CHANNEL_PREFIX.length());
        String[] parts = remainder.split("\\.");
        int index;
        try {
            index = Integer.parseInt(parts[0]);
        } catch (NumberFormatException error) {
            return ControlResult.fail("UNKNOWN_CONTROL", "Malformed channel index");
        }
        List<ChannelInfo> channels = controller.getChannels();
        if (channels == null || index < 0 || index >= channels.size()) {
            return ControlResult.fail("OUT_OF_RANGE",
                    "Channel " + index + " is outside 0.." + (channels == null ? 0 : channels.size() - 1));
        }
        ChannelInfo channel = channels.get(index);
        if (channel == null || channel.isEmpty()) {
            return ControlResult.fail("XNET_EMPTY_CHANNEL", "Channel " + index + " is empty");
        }
        if (parts.length == 1) {
            return ControlResult.fail("READ_ONLY", "Control '" + controlId + "' is read-only");
        }
        String field = parts[1];
        if ("name".equals(field)) {
            String text = firstString(args, "value", "text", "name");
            if (text == null) {
                return ControlResult.fail("BAD_VALUE", "A channel name is required");
            }
            channel.setChannelName(text.trim());
            controller.markAsDirty();
            controller.setChanged();
            Map<String, Object> data = new LinkedHashMap<>();
            data.put("control", controlId);
            data.put("value", text.trim());
            return ControlResult.ok("channel " + index + " name -> " + text.trim(), data);
        }
        if ("enabled".equals(field)) {
            Boolean desired = desiredBoolean(args, channel.isEnabled());
            if (desired == null) {
                return ControlResult.fail("BAD_VALUE", "Expected true/false");
            }
            channel.setEnabled(desired);
            controller.markAsDirty();
            controller.setChanged();
            Map<String, Object> data = new LinkedHashMap<>();
            data.put("control", controlId);
            data.put("value", desired);
            return ControlResult.ok("channel " + index + " enabled -> " + desired, data);
        }
        return ControlResult.fail("UNKNOWN_CONTROL",
                "Unknown channel control '" + controlId + "'");
    }

    private ControlResult invokeConnector(ConnectorTileEntity connector, String controlId,
                                          Map<String, Object> args) {
        if (CONNECTOR_STATUS.equals(controlId) || CONNECTOR_ENERGY.equals(controlId)
                || CONNECTOR_PULSES.equals(controlId)
                || controlId.startsWith(CONNECTOR_POWER_PREFIX)) {
            return ControlResult.fail("READ_ONLY", "Control '" + controlId + "' is read-only");
        }
        if (CONNECTOR_NAME.equals(controlId)) {
            String text = firstString(args, "value", "text", "name");
            if (text == null) {
                return ControlResult.fail("BAD_VALUE", "A connector name is required");
            }
            connector.setConnectorName(text.trim());
            connector.markDirtyClient();
            Map<String, Object> data = new LinkedHashMap<>();
            data.put("control", controlId);
            data.put("value", text.trim());
            return ControlResult.ok("connector name -> " + text.trim(), data);
        }
        if (controlId.startsWith(CONNECTOR_ENABLED_PREFIX)) {
            Direction side = Direction.byName(
                    controlId.substring(CONNECTOR_ENABLED_PREFIX.length()));
            if (side == null) {
                return ControlResult.fail("UNKNOWN_SIDE", "Unknown connector side");
            }
            Boolean desired = desiredBoolean(args, connector.isEnabled(side));
            if (desired == null) {
                return ControlResult.fail("BAD_VALUE", "Expected true/false");
            }
            connector.setEnabled(side, desired);
            connector.possiblyMarkNetworkDirty(connector.getBlockPos());
            connector.markDirtyClient();
            Map<String, Object> data = new LinkedHashMap<>();
            data.put("control", controlId);
            data.put("side", side.getName());
            data.put("value", desired);
            return ControlResult.ok("connector " + side.getName() + " enabled -> " + desired, data);
        }
        return ControlResult.fail("UNKNOWN_CONTROL",
                "Unknown connector control '" + controlId + "'");
    }

    private static Integer intArg(Map<String, Object> args) {
        Object raw = args.get("value");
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
        if ("true".equals(text) || "on".equals(text) || "yes".equals(text) || "1".equals(text)
                || "enable".equals(text) || "enabled".equals(text)) {
            return true;
        }
        if ("false".equals(text) || "off".equals(text) || "no".equals(text) || "0".equals(text)
                || "disable".equals(text) || "disabled".equals(text)) {
            return false;
        }
        return null;
    }
}
