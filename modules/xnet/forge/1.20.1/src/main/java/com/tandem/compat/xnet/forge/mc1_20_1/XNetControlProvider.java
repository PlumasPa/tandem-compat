package com.tandem.compat.xnet.forge.mc1_20_1;

import com.tandem.api.ControlAction;
import com.tandem.api.ControlDescriptor;
import com.tandem.api.ControlKind;
import com.tandem.api.ControlResult;
import com.tandem.api.MachineContext;
import com.tandem.api.MachineControlProvider;
import mcjty.xnet.modules.cables.blocks.ConnectorTileEntity;
import net.minecraft.core.Direction;
import net.minecraft.world.level.block.entity.BlockEntity;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;

/**
 * Tandem controls for XNet (6.x, Forge 1.20.1).
 *
 * <p>{@link ConnectorTileEntity} (and its advanced subclass) keeps its server-side connector
 * state in public accessors:</p>
 * <ul>
 *   <li>{@code xnet.connector.name} &mdash; {@link ConnectorTileEntity#setConnectorName};</li>
 *   <li>{@code xnet.connector.enabled.<side>} &mdash;
 *       {@link ConnectorTileEntity#setEnabled(Direction, boolean)} for all six sides;</li>
 *   <li>{@code xnet.connector.energy}, {@code max_energy}, {@code pulse_counter},
 *       {@code mimic} &mdash; read-only summary.</li>
 * </ul>
 *
 * <p>Channel and route configuration lives in the controller's network object and is only
 * reachable through the controller GUI in 6.1.10, so it is not exposed. No GUI is clicked, no
 * packet is forged and no NBT is written.</p>
 */
final class XNetControlProvider implements MachineControlProvider {
    private static final String PREFIX = "xnet.connector.";
    private static final String NAME = PREFIX + "name";
    private static final String ENABLED_PREFIX = PREFIX + "enabled.";

    private static final Set<ControlAction> TEXT_ACTIONS =
            Set.of(ControlAction.SET_VALUE, ControlAction.SUBMIT, ControlAction.CUSTOM);
    private static final Set<ControlAction> TOGGLE_ACTIONS =
            Set.of(ControlAction.CLICK, ControlAction.SET_VALUE, ControlAction.SELECT);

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
        return context != null
                && context.blockEntity(BlockEntity.class) instanceof ConnectorTileEntity;
    }

    @Override
    public List<ControlDescriptor> describe(MachineContext context) {
        BlockEntity blockEntity = context == null ? null : context.blockEntity(BlockEntity.class);
        if (!(blockEntity instanceof ConnectorTileEntity connector)) {
            return List.of();
        }
        List<ControlDescriptor> controls = new ArrayList<>();

        Map<String, String> name = new LinkedHashMap<>();
        name.put("value", connector.getConnectorName() == null
                ? "" : connector.getConnectorName());
        name.put("options", "text");
        controls.add(new ControlDescriptor(NAME, "Connector name",
                ControlKind.TEXT_FIELD, TEXT_ACTIONS, true, false, name));

        for (Direction side : Direction.values()) {
            String sideName = side.getName();
            Map<String, String> metadata = new LinkedHashMap<>();
            metadata.put("value", Boolean.toString(connector.isEnabled(side)));
            metadata.put("options", "true,false");
            metadata.put("side", sideName);
            controls.add(new ControlDescriptor(ENABLED_PREFIX + sideName,
                    "Connector " + sideName + " enabled", ControlKind.TOGGLE,
                    TOGGLE_ACTIONS, true, false, metadata));
        }

        Map<String, String> energy = new LinkedHashMap<>();
        energy.put("value", Integer.toString(connector.getEnergy()));
        energy.put("max", Integer.toString(connector.getMaxEnergy()));
        energy.put("scope", "global");
        controls.add(new ControlDescriptor(PREFIX + "energy", "Connector energy",
                ControlKind.INDICATOR, Set.of(), true, false, energy));

        Map<String, String> pulse = new LinkedHashMap<>();
        pulse.put("value", Integer.toString(connector.getPulseCounter()));
        pulse.put("scope", "global");
        controls.add(new ControlDescriptor(PREFIX + "pulse_counter", "Pulse counter",
                ControlKind.INDICATOR, Set.of(), true, false, pulse));

        Map<String, String> mimic = new LinkedHashMap<>();
        mimic.put("value", connector.getMimicBlock() == null
                ? "" : connector.getMimicBlock().toString());
        mimic.put("scope", "global");
        controls.add(new ControlDescriptor(PREFIX + "mimic", "Mimic block",
                ControlKind.INDICATOR, Set.of(), true, false, mimic));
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
        if (!(blockEntity instanceof ConnectorTileEntity connector)) {
            return ControlResult.fail("XNET_NO_CONNECTOR",
                    "Block entity is not an XNet connector");
        }
        Map<String, Object> args = arguments == null ? Map.of() : arguments;
        try {
            if (NAME.equals(controlId)) {
                String text = firstString(args, "value", "text", "name");
                String name = text == null ? "" : text.trim();
                if (name.length() > 64) {
                    return ControlResult.fail("BAD_VALUE",
                            "Connector name must be 64 characters or fewer");
                }
                connector.setConnectorName(name);
                connector.setChanged();
                Map<String, Object> data = new LinkedHashMap<>();
                data.put("control", NAME);
                data.put("value", name);
                return ControlResult.ok("connector name -> '" + name + "'", data);
            }
            if (controlId.startsWith(ENABLED_PREFIX)) {
                String sideName = controlId.substring(ENABLED_PREFIX.length());
                Direction side = Direction.byName(sideName);
                if (side == null) {
                    return ControlResult.fail("UNKNOWN_SIDE", "Unknown side '" + sideName + "'");
                }
                Boolean desired = desiredBoolean(args, connector.isEnabled(side));
                if (desired == null) {
                    return ControlResult.fail("BAD_VALUE", "Expected true/false for connector");
                }
                connector.setEnabled(side, desired);
                connector.setChanged();
                Map<String, Object> data = new LinkedHashMap<>();
                data.put("control", controlId);
                data.put("side", sideName);
                data.put("value", desired);
                return ControlResult.ok("connector " + sideName + " -> " + desired, data);
            }
            if (controlId.startsWith(PREFIX)) {
                return ControlResult.fail("READ_ONLY", "Connector readouts are read-only");
            }
        } catch (RuntimeException error) {
            return ControlResult.fail("XNET_ERROR", error.getClass().getSimpleName()
                    + (error.getMessage() == null ? "" : ": " + error.getMessage()));
        }
        return ControlResult.fail("UNKNOWN_CONTROL",
                "Unknown XNet control '" + controlId + "'");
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
        String text = firstString(args, "value", "text", "enabled", "state");
        if (text == null || text.isBlank()) {
            return !current;
        }
        String value = text.trim().toLowerCase(Locale.ROOT);
        if ("true".equals(value) || "on".equals(value) || "yes".equals(value)
                || "1".equals(value) || "enabled".equals(value)) {
            return Boolean.TRUE;
        }
        if ("false".equals(value) || "off".equals(value) || "no".equals(value)
                || "0".equals(value) || "disabled".equals(value)) {
            return Boolean.FALSE;
        }
        return null;
    }
}
