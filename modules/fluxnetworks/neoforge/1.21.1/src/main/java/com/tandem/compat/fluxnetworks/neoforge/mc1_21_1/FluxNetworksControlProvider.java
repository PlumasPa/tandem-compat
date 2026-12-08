package com.tandem.compat.fluxnetworks.neoforge.mc1_21_1;

import com.tandem.api.ControlAction;
import com.tandem.api.ControlCodes;
import com.tandem.api.ControlDescriptor;
import com.tandem.api.ControlKind;
import com.tandem.api.ControlResult;
import com.tandem.api.MachineContext;
import com.tandem.api.MachineControlProvider;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.level.block.entity.BlockEntity;
import sonar.fluxnetworks.api.network.SecurityLevel;
import sonar.fluxnetworks.common.connection.FluxNetwork;
import sonar.fluxnetworks.common.connection.NetworkStatistics;
import sonar.fluxnetworks.common.connection.TransferHandler;
import sonar.fluxnetworks.common.device.TileFluxDevice;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;

/**
 * Tandem controls for Flux Networks 8.0.x (NeoForge 1.21.1).
 *
 * <p>Device settings use the public {@link TransferHandler} API and
 * {@link TileFluxDevice#setForcedLoading(boolean)}; network settings use the public
 * {@link FluxNetwork} methods. Every network mutation is gated by
 * {@link FluxNetwork#canPlayerAccess(net.minecraft.world.entity.player.Player)} so the adapter
 * cannot exceed the AI player's normal access level. No NBT is written and no packet is forged.</p>
 *
 * <p>Flux points/plugs/storage/controllers are all covered. Wireless network membership and
 * per-side connector routing have no public server setter in 8.0.0, so they are intentionally not
 * exposed.</p>
 */
final class FluxNetworksControlProvider implements MachineControlProvider {
    private static final String PREFIX = "fluxnetworks.";
    private static final String DEVICE_STATUS = PREFIX + "device.status";
    private static final String PRIORITY = PREFIX + "priority";
    private static final String LIMIT = PREFIX + "limit";
    private static final String LIMIT_DISABLED = PREFIX + "limit_disabled";
    private static final String SURGE = PREFIX + "surge";
    private static final String CHUNK_LOADING = PREFIX + "chunk_loading";
    private static final String NETWORK_STATUS = PREFIX + "network.status";
    private static final String NETWORK_NAME = PREFIX + "network.name";
    private static final String NETWORK_SECURITY = PREFIX + "network.security";

    private static final Set<ControlAction> TOGGLE_ACTIONS =
            Set.of(ControlAction.CLICK, ControlAction.SET_VALUE, ControlAction.SELECT);
    private static final Set<ControlAction> SELECT_ACTIONS =
            Set.of(ControlAction.SELECT, ControlAction.SET_VALUE);
    private static final Set<ControlAction> SLIDER_ACTIONS =
            Set.of(ControlAction.SET_VALUE, ControlAction.INCREMENT, ControlAction.DECREMENT);
    private static final Set<ControlAction> TEXT_ACTIONS =
            Set.of(ControlAction.SET_VALUE, ControlAction.SUBMIT);

    private final String providerId;
    private final String targetModId;
    private final String adapterVersion;
    private final String compiledApiVersion;

    FluxNetworksControlProvider(String providerId, String targetModId, String adapterVersion,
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
        return context != null && context.blockEntity(TileFluxDevice.class) != null;
    }

    @Override
    public List<ControlDescriptor> describe(MachineContext context) {
        if (context == null) {
            return List.of();
        }
        try {
            TileFluxDevice device = context.blockEntity(TileFluxDevice.class);
            if (device == null) {
                return List.of();
            }
            List<ControlDescriptor> controls = new ArrayList<>();
            TransferHandler handler = device.getTransferHandler();
            FluxNetwork network = device.getNetwork();
            ServerPlayer player = ServerGuard.player(context);
            boolean deviceAccess = player != null && device.canPlayerAccess(player);

            addDeviceStatus(controls, device, handler, network);
            if (handler != null) {
                addPriorityControl(controls, device, handler, deviceAccess);
                addLimitControls(controls, device, handler, deviceAccess);
                addToggle(controls, SURGE, "Surge mode", handler.getSurgeMode(), deviceAccess);
            }
            addToggle(controls, CHUNK_LOADING, "Chunk loading", device.isForcedLoading(),
                    deviceAccess);
            if (network != null && network.isValid()) {
                addNetworkControls(controls, network, player);
            }
            return List.copyOf(controls);
        } catch (RuntimeException error) {
            Audit.describeFailed(targetModId, context, error);
            return List.of();
        }
    }

    @Override
    public ControlResult invoke(MachineContext context, String controlId, ControlAction action,
                                Map<String, Object> arguments) {
        ControlResult guard = ServerGuard.verify(context);
        if (guard != null) {
            Audit.record(targetModId, context, controlId, String.valueOf(action), guard);
            return guard;
        }
        Map<String, Object> args = arguments == null ? Map.of() : arguments;
        ControlResult result;
        try {
            result = dispatch(context, controlId, action, args);
        } catch (RuntimeException error) {
            return Audit.error("FLUXNETWORKS_ERROR", targetModId, context, controlId,
                    String.valueOf(action), error);
        }
        Audit.record(targetModId, context, controlId, String.valueOf(action), result);
        return result;
    }

    private ControlResult dispatch(MachineContext context, String controlId, ControlAction action,
                                   Map<String, Object> args) {
        if (DEVICE_STATUS.equals(controlId) || NETWORK_STATUS.equals(controlId)) {
            return ControlResult.fail(ControlCodes.READ_ONLY,
                    "Flux Networks status indicator '" + controlId + "' is read-only");
        }
        if (PRIORITY.equals(controlId)) {
            return invokePriority(context, action, args);
        }
        if (LIMIT.equals(controlId)) {
            return invokeLimit(context, action, args);
        }
        if (LIMIT_DISABLED.equals(controlId)) {
            return invokeLimitDisabled(context, args);
        }
        if (SURGE.equals(controlId)) {
            return invokeSurge(context, args);
        }
        if (CHUNK_LOADING.equals(controlId)) {
            return invokeChunkLoading(context, args);
        }
        if (NETWORK_NAME.equals(controlId)) {
            return invokeNetworkName(context, args);
        }
        if (NETWORK_SECURITY.equals(controlId)) {
            return invokeNetworkSecurity(context, args);
        }
        return ControlResult.fail(ControlCodes.UNSUPPORTED_CONTROL,
                "Unknown Flux Networks control '" + controlId + "'");
    }

    // ------------------------------------------------------------------ describe

    private static void addDeviceStatus(List<ControlDescriptor> controls, TileFluxDevice device,
                                        TransferHandler handler, FluxNetwork network) {
        Map<String, String> metadata = new LinkedHashMap<>();
        metadata.put("network_id", Integer.toString(device.getNetworkID()));
        metadata.put("device_type", device.getDeviceType() == null ? ""
                : device.getDeviceType().name());
        metadata.put("owner", device.getOwnerUUID() == null ? ""
                : device.getOwnerUUID().toString());
        metadata.put("custom_name", Values.safe(device.getCustomName()));
        metadata.put("priority", Integer.toString(device.getRawPriority()));
        metadata.put("limit", Long.toString(device.getRawLimit()));
        metadata.put("max_transfer", Long.toString(device.getMaxTransferLimit()));
        metadata.put("disable_limit", Boolean.toString(device.getDisableLimit()));
        metadata.put("surge", Boolean.toString(device.getSurgeMode()));
        metadata.put("chunk_loading", Boolean.toString(device.isForcedLoading()));
        metadata.put("buffer", Long.toString(device.getTransferBuffer()));
        metadata.put("change", Long.toString(device.getTransferChange()));
        if (handler != null) {
            metadata.put("handler", handler.getClass().getSimpleName());
        }
        if (network != null && network.isValid()) {
            metadata.put("network_name", Values.safe(network.getNetworkName()));
            metadata.put("network_owner", network.getOwnerUUID() == null ? ""
                    : network.getOwnerUUID().toString());
            metadata.put("security", network.getSecurityLevel() == null ? ""
                    : network.getSecurityLevel().name());
        }
        controls.add(new ControlDescriptor(DEVICE_STATUS, "Flux device status",
                ControlKind.INDICATOR, Set.of(), true, false, metadata));
    }

    private static void addPriorityControl(List<ControlDescriptor> controls,
                                           TileFluxDevice device, TransferHandler handler,
                                           boolean enabled) {
        Map<String, String> metadata = new LinkedHashMap<>();
        metadata.put("value", Integer.toString(handler.getRawPriority()));
        metadata.put("min", Integer.toString(TransferHandler.PRI_USER_MIN));
        metadata.put("max", Integer.toString(TransferHandler.PRI_USER_MAX));
        controls.add(new ControlDescriptor(PRIORITY, "Transfer priority",
                ControlKind.SLIDER, SLIDER_ACTIONS, enabled, false, metadata));
    }

    private static void addLimitControls(List<ControlDescriptor> controls,
                                         TileFluxDevice device, TransferHandler handler,
                                         boolean enabled) {
        Map<String, String> metadata = new LinkedHashMap<>();
        metadata.put("value", Long.toString(handler.getRawLimit()));
        metadata.put("min", "0");
        metadata.put("max", Long.toString(device.getMaxTransferLimit()));
        metadata.put("disabled", Boolean.toString(handler.getDisableLimit()));
        metadata.put("unit", "FE/t");
        controls.add(new ControlDescriptor(LIMIT, "Transfer limit",
                ControlKind.SLIDER, SLIDER_ACTIONS, enabled, false, metadata));

        addToggle(controls, LIMIT_DISABLED, "Disable transfer limit",
                handler.getDisableLimit(), enabled);
    }

    private static void addNetworkControls(List<ControlDescriptor> controls,
                                           FluxNetwork network, ServerPlayer player) {
        boolean accessible = player != null && network.canPlayerAccess(player);
        Map<String, String> status = new LinkedHashMap<>();
        status.put("network_id", Integer.toString(network.getNetworkID()));
        status.put("name", Values.safe(network.getNetworkName()));
        status.put("owner", network.getOwnerUUID() == null ? ""
                : network.getOwnerUUID().toString());
        status.put("security", network.getSecurityLevel() == null ? ""
                : network.getSecurityLevel().name());
        status.put("members", Integer.toString(network.getAllMembers().size()));
        status.put("accessible", Boolean.toString(accessible));
        NetworkStatistics statistics = network.getStatistics();
        if (statistics != null) {
            status.put("plugs", Integer.toString(statistics.fluxPlugCount));
            status.put("points", Integer.toString(statistics.fluxPointCount));
            status.put("storage", Integer.toString(statistics.fluxStorageCount));
            status.put("controllers", Integer.toString(statistics.fluxControllerCount));
            status.put("energy_input", Long.toString(statistics.energyInput));
            status.put("energy_output", Long.toString(statistics.energyOutput));
            status.put("total_energy", Long.toString(statistics.totalEnergy));
            status.put("total_buffer", Long.toString(statistics.totalBuffer));
        }
        controls.add(new ControlDescriptor(NETWORK_STATUS, "Flux network status",
                ControlKind.INDICATOR, Set.of(), true, false, status));

        Map<String, String> nameMetadata = new LinkedHashMap<>();
        nameMetadata.put("value", Values.safe(network.getNetworkName()));
        nameMetadata.put("max_length", Integer.toString(FluxNetwork.MAX_NETWORK_NAME_LENGTH));
        controls.add(new ControlDescriptor(NETWORK_NAME, "Network name",
                ControlKind.TEXT_FIELD, TEXT_ACTIONS, accessible, false, nameMetadata));

        Map<String, String> securityMetadata = new LinkedHashMap<>();
        securityMetadata.put("value", network.getSecurityLevel() == null ? ""
                : network.getSecurityLevel().name());
        securityMetadata.put("options", securityOptions());
        controls.add(new ControlDescriptor(NETWORK_SECURITY, "Network security",
                ControlKind.DROPDOWN, SELECT_ACTIONS, accessible, false, securityMetadata));
    }

    private static void addToggle(List<ControlDescriptor> controls, String id, String label,
                                  boolean value, boolean enabled) {
        Map<String, String> metadata = new LinkedHashMap<>();
        metadata.put("value", Boolean.toString(value));
        metadata.put("options", "true,false");
        controls.add(new ControlDescriptor(id, label, ControlKind.TOGGLE,
                TOGGLE_ACTIONS, enabled, false, metadata));
    }

    // ------------------------------------------------------------------ invoke

    private ControlResult invokePriority(MachineContext context, ControlAction action,
                                         Map<String, Object> args) {
        TileFluxDevice device = device(context);
        TransferHandler handler = device == null ? null : device.getTransferHandler();
        if (handler == null) {
            return ControlResult.fail("FLUXNETWORKS_NO_HANDLER",
                    "Flux device has no initialised transfer handler");
        }
        ControlResult denied = devicePermission(context, device);
        if (denied != null) {
            return denied;
        }
        Integer requested = Values.intValue(args, "value", "priority");
        int current = handler.getRawPriority();
        int step = Values.intValue(args, "step") == null ? 1 : Values.intValue(args, "step");
        int desired;
        if (requested != null) {
            desired = requested;
        } else if (action == ControlAction.INCREMENT) {
            desired = current + Math.max(1, step);
        } else if (action == ControlAction.DECREMENT) {
            desired = current - Math.max(1, step);
        } else {
            return ControlResult.fail(ControlCodes.INVALID_ARGS,
                    "A priority value is required");
        }
        desired = Values.clamp(desired, TransferHandler.PRI_USER_MIN,
                TransferHandler.PRI_USER_MAX);
        if (!handler.setPriority(desired)) {
            return ControlResult.fail("FLUXNETWORKS_PRIORITY_REJECTED",
                    "Flux Networks rejected priority " + desired);
        }
        device.sendBlockUpdate();
        Map<String, Object> data = new LinkedHashMap<>();
        data.put("control", PRIORITY);
        data.put("value", desired);
        return ControlResult.ok("Flux priority -> " + desired, data);
    }

    private ControlResult invokeLimit(MachineContext context, ControlAction action,
                                      Map<String, Object> args) {
        TileFluxDevice device = device(context);
        TransferHandler handler = device == null ? null : device.getTransferHandler();
        if (handler == null) {
            return ControlResult.fail("FLUXNETWORKS_NO_HANDLER",
                    "Flux device has no initialised transfer handler");
        }
        ControlResult denied = devicePermission(context, device);
        if (denied != null) {
            return denied;
        }
        long current = handler.getRawLimit();
        long max = Math.max(0L, device.getMaxTransferLimit());
        Long requested = Values.longValue(args, "value", "limit", "amount");
        long step = Values.longValue(args, "step") == null ? 1L : Values.longValue(args, "step");
        long desired;
        if (requested != null) {
            desired = requested;
        } else if (action == ControlAction.INCREMENT) {
            desired = current + Math.max(1L, step);
        } else if (action == ControlAction.DECREMENT) {
            desired = current - Math.max(1L, step);
        } else {
            return ControlResult.fail(ControlCodes.INVALID_ARGS,
                    "A transfer limit is required");
        }
        desired = Values.clamp(desired, 0L, max);
        handler.setLimit(desired);
        device.sendBlockUpdate();
        Map<String, Object> data = new LinkedHashMap<>();
        data.put("control", LIMIT);
        data.put("value", desired);
        data.put("max", max);
        return ControlResult.ok("Flux limit -> " + desired, data);
    }

    private ControlResult invokeLimitDisabled(MachineContext context,
                                              Map<String, Object> args) {
        TileFluxDevice device = device(context);
        TransferHandler handler = device == null ? null : device.getTransferHandler();
        if (handler == null) {
            return ControlResult.fail("FLUXNETWORKS_NO_HANDLER",
                    "Flux device has no initialised transfer handler");
        }
        ControlResult denied = devicePermission(context, device);
        if (denied != null) {
            return denied;
        }
        Boolean desired = Values.desiredBoolean(args, handler.getDisableLimit());
        if (desired == null) {
            return ControlResult.fail(ControlCodes.INVALID_ARGS,
                    "Expected true/false for disabled limit");
        }
        handler.setDisableLimit(desired);
        device.sendBlockUpdate();
        return ok(LIMIT_DISABLED, "value", desired, "Flux limit disabled -> " + desired);
    }

    private ControlResult invokeSurge(MachineContext context, Map<String, Object> args) {
        TileFluxDevice device = device(context);
        TransferHandler handler = device == null ? null : device.getTransferHandler();
        if (handler == null) {
            return ControlResult.fail("FLUXNETWORKS_NO_HANDLER",
                    "Flux device has no initialised transfer handler");
        }
        ControlResult denied = devicePermission(context, device);
        if (denied != null) {
            return denied;
        }
        Boolean desired = Values.desiredBoolean(args, handler.getSurgeMode());
        if (desired == null) {
            return ControlResult.fail(ControlCodes.INVALID_ARGS,
                    "Expected true/false for surge mode");
        }
        if (!handler.setSurgeMode(desired)) {
            return ControlResult.fail("FLUXNETWORKS_SURGE_REJECTED",
                    "Flux Networks rejected surge mode " + desired);
        }
        device.sendBlockUpdate();
        return ok(SURGE, "value", desired, "Flux surge -> " + desired);
    }

    private ControlResult invokeChunkLoading(MachineContext context,
                                             Map<String, Object> args) {
        TileFluxDevice device = device(context);
        if (device == null) {
            return ControlResult.fail("FLUXNETWORKS_NO_DEVICE",
                    "Block entity is not a Flux Networks device");
        }
        ControlResult denied = devicePermission(context, device);
        if (denied != null) {
            return denied;
        }
        Boolean desired = Values.desiredBoolean(args, device.isForcedLoading());
        if (desired == null) {
            return ControlResult.fail(ControlCodes.INVALID_ARGS,
                    "Expected true/false for chunk loading");
        }
        device.setForcedLoading(desired);
        device.sendBlockUpdate();
        return ok(CHUNK_LOADING, "value", desired, "Flux chunk loading -> " + desired);
    }

    private ControlResult invokeNetworkName(MachineContext context,
                                            Map<String, Object> args) {
        TileFluxDevice device = device(context);
        FluxNetwork network = device == null ? null : device.getNetwork();
        if (network == null || !network.isValid()) {
            return ControlResult.fail("FLUXNETWORKS_NO_NETWORK",
                    "Flux device is not connected to a network");
        }
        ServerPlayer player = ServerGuard.player(context);
        if (player == null || !network.canPlayerAccess(player)) {
            return ControlResult.fail(ControlCodes.NO_PERMISSION,
                    "AI player cannot modify this Flux network");
        }
        String text = Values.text(args, "value", "name", "text");
        if (text == null || text.isBlank()) {
            return ControlResult.fail(ControlCodes.INVALID_ARGS,
                    "A network name is required");
        }
        if (!network.setNetworkName(text)) {
            return ControlResult.fail("FLUXNETWORKS_NAME_REJECTED",
                    "Flux Networks rejected network name");
        }
        device.sendBlockUpdate();
        return ok(NETWORK_NAME, "value", text, "Flux network name -> " + text);
    }

    private ControlResult invokeNetworkSecurity(MachineContext context,
                                                Map<String, Object> args) {
        TileFluxDevice device = device(context);
        FluxNetwork network = device == null ? null : device.getNetwork();
        if (network == null || !network.isValid()) {
            return ControlResult.fail("FLUXNETWORKS_NO_NETWORK",
                    "Flux device is not connected to a network");
        }
        ServerPlayer player = ServerGuard.player(context);
        if (player == null || !network.canPlayerAccess(player)) {
            return ControlResult.fail(ControlCodes.NO_PERMISSION,
                    "AI player cannot modify this Flux network");
        }
        String text = Values.text(args, "value", "mode", "security");
        SecurityLevel level = securityByName(text);
        if (level == null) {
            return ControlResult.fail(ControlCodes.INVALID_ARGS,
                    "Unknown security level '" + text + "'");
        }
        if (!network.setSecurityLevel(level)) {
            return ControlResult.fail("FLUXNETWORKS_SECURITY_REJECTED",
                    "Flux Networks rejected security level " + level.name());
        }
        device.sendBlockUpdate();
        return ok(NETWORK_SECURITY, "value", level.name(),
                "Flux network security -> " + level.name());
    }

    // ------------------------------------------------------------------ helpers

    private static TileFluxDevice device(MachineContext context) {
        return context.blockEntity(TileFluxDevice.class);
    }

    private static ControlResult devicePermission(MachineContext context, TileFluxDevice device) {
        ServerPlayer player = ServerGuard.player(context);
        if (player == null || !device.canPlayerAccess(player)) {
            return ControlResult.fail(ControlCodes.NO_PERMISSION,
                    "AI player cannot modify this Flux device");
        }
        return null;
    }

    private static ControlResult ok(String controlId, String key, Object value, String message) {
        Map<String, Object> data = new LinkedHashMap<>();
        data.put("control", controlId);
        data.put(key, value);
        return ControlResult.ok(message, data);
    }

    private static String securityOptions() {
        StringBuilder options = new StringBuilder();
        for (SecurityLevel level : SecurityLevel.values()) {
            if (options.length() > 0) {
                options.append(',');
            }
            options.append(level.name());
        }
        return options.toString();
    }

    private static SecurityLevel securityByName(String text) {
        String value = Values.lower(text);
        for (SecurityLevel level : SecurityLevel.values()) {
            if (level.name().equalsIgnoreCase(value)) {
                return level;
            }
        }
        return null;
    }
}
