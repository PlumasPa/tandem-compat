package com.tandem.compat.pipez.neoforge.mc1_21_1;

import com.tandem.api.ControlAction;
import com.tandem.api.ControlDescriptor;
import com.tandem.api.ControlKind;
import com.tandem.api.ControlResult;
import com.tandem.api.MachineContext;
import com.tandem.api.MachineControlProvider;
import de.maxhenkel.pipez.Upgrade;
import de.maxhenkel.pipez.blocks.tileentity.PipeLogicTileEntity;
import de.maxhenkel.pipez.blocks.tileentity.PipeTileEntity;
import de.maxhenkel.pipez.blocks.tileentity.UpgradeTileEntity;
import de.maxhenkel.pipez.blocks.tileentity.types.EnergyPipeType;
import de.maxhenkel.pipez.blocks.tileentity.types.FluidPipeType;
import de.maxhenkel.pipez.blocks.tileentity.types.ItemPipeType;
import de.maxhenkel.pipez.blocks.tileentity.types.PipeType;
import net.minecraft.core.Direction;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;

/**
 * Tandem controls for Pipez (1.2.x, NeoForge 1.21.1).
 *
 * <p>All controls come from the public pipe block-entity API:</p>
 * <ul>
 *   <li>{@link PipeTileEntity#setExtracting(Direction, boolean)} and
 *       {@link PipeTileEntity#setDisconnected(Direction, boolean)} &mdash; per-side input/output and
 *       cable isolation;</li>
 *   <li>{@link UpgradeTileEntity#setFilterMode(Direction, PipeType, UpgradeTileEntity.FilterMode)},
 *       {@code setDistribution(...)} and {@code setRedstoneMode(...)} &mdash; per-side and
 *       per-resource-type transfer policy;</li>
 *   <li>{@link UpgradeTileEntity#getFilters(Direction, PipeType)}, {@code getUpgrade(Direction)} and
 *       {@link PipeLogicTileEntity#isEnabled(Direction, PipeType)} &mdash; read-only status.</li>
 * </ul>
 *
 * <p>Filter contents are shown as a count only: Pipez has no stable public filter-entry setter in
 * 1.2.19, so the adapter does not forge filter tags. No GUI is opened and no packet is sent.</p>
 */
final class PipezControlProvider implements MachineControlProvider {
    private static final String PREFIX = "pipez.";
    private static final String SIDE_PREFIX = PREFIX + "side.";
    private static final String TYPE_PREFIX = PREFIX + "type.";

    private static final Set<ControlAction> TOGGLE_ACTIONS =
            Set.of(ControlAction.CLICK, ControlAction.SET_VALUE, ControlAction.SELECT);
    private static final Set<ControlAction> SELECT_ACTIONS =
            Set.of(ControlAction.SELECT, ControlAction.SET_VALUE);

    private static final TypeRef[] TYPES = {
            new TypeRef("item", ItemPipeType.INSTANCE, true),
            new TypeRef("fluid", FluidPipeType.INSTANCE, true),
            new TypeRef("energy", EnergyPipeType.INSTANCE, false)
    };

    private final String providerId;
    private final String targetModId;
    private final String adapterVersion;
    private final String compiledApiVersion;

    PipezControlProvider(String providerId, String targetModId, String adapterVersion,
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
        return context.blockEntity(PipeLogicTileEntity.class) != null;
    }

    @Override
    public List<ControlDescriptor> describe(MachineContext context) {
        PipeLogicTileEntity pipe = context == null
                ? null : context.blockEntity(PipeLogicTileEntity.class);
        if (pipe == null) {
            return List.of();
        }
        List<ControlDescriptor> controls = new ArrayList<>();
        List<String> presentTypes = new ArrayList<>();
        for (TypeRef type : TYPES) {
            boolean present;
            try {
                present = pipe.hasType(type.type());
            } catch (RuntimeException error) {
                present = false;
            }
            if (present) {
                presentTypes.add(type.name());
            }
        }
        for (Direction side : Direction.values()) {
            String sideName = side.getName();
            addSideControls(controls, pipe, side);
            for (TypeRef type : TYPES) {
                if (!presentTypes.contains(type.name())) {
                    continue;
                }
                addTypeControls(controls, pipe, side, type);
            }
        }
        Map<String, String> typesMetadata = new LinkedHashMap<>();
        typesMetadata.put("value", String.join(",", presentTypes));
        typesMetadata.put("options", "item,fluid,energy");
        controls.add(new ControlDescriptor(PREFIX + "types", "Pipe resource types",
                ControlKind.INDICATOR, Set.of(), true, false, typesMetadata));
        return List.copyOf(controls);
    }

    @Override
    public ControlResult invoke(MachineContext context, String controlId, ControlAction action,
                                Map<String, Object> arguments) {
        ControlResult guard = ServerGuard.verify(context);
        if (guard != null) {
            return guard;
        }
        PipeLogicTileEntity pipe = context.blockEntity(PipeLogicTileEntity.class);
        if (pipe == null) {
            return ControlResult.fail("PIPEZ_NO_PIPE", "Block entity is not a Pipez pipe");
        }
        Map<String, Object> args = arguments == null ? Map.of() : arguments;
        try {
            if (controlId.startsWith(SIDE_PREFIX)) {
                return invokeSide(pipe, controlId, args);
            }
            if (controlId.startsWith(TYPE_PREFIX)) {
                return invokeType(pipe, controlId, args);
            }
            if ((PREFIX + "types").equals(controlId)) {
                return ControlResult.fail("READ_ONLY", "Pipe resource types are read-only");
            }
        } catch (RuntimeException error) {
            return ControlResult.fail("PIPEZ_ERROR", describeError(error));
        }
        return ControlResult.fail("UNKNOWN_CONTROL", "Unknown Pipez control '" + controlId + "'");
    }

    // ------------------------------------------------------------------ describe

    private static void addSideControls(List<ControlDescriptor> controls, PipeLogicTileEntity pipe,
                                        Direction side) {
        String sideName = side.getName();
        boolean extracting;
        boolean disconnected;
        try {
            extracting = pipe.isExtracting(side);
            disconnected = pipe.isDisconnected(side);
        } catch (RuntimeException error) {
            return;
        }

        Map<String, String> extractMetadata = new LinkedHashMap<>();
        extractMetadata.put("value", Boolean.toString(extracting));
        extractMetadata.put("options", "true,false");
        extractMetadata.put("side", sideName);
        controls.add(new ControlDescriptor(SIDE_PREFIX + sideName + ".extract",
                "Extract from " + sideName, ControlKind.TOGGLE, TOGGLE_ACTIONS,
                true, false, extractMetadata));

        Map<String, String> disconnectMetadata = new LinkedHashMap<>();
        disconnectMetadata.put("value", Boolean.toString(disconnected));
        disconnectMetadata.put("options", "true,false");
        disconnectMetadata.put("side", sideName);
        controls.add(new ControlDescriptor(SIDE_PREFIX + sideName + ".disconnect",
                "Disconnect " + sideName, ControlKind.TOGGLE, TOGGLE_ACTIONS,
                true, false, disconnectMetadata));

        Map<String, String> connections = new LinkedHashMap<>();
        connections.put("value", Integer.toString(countConnections(pipe, side)));
        connections.put("side", sideName);
        controls.add(new ControlDescriptor(SIDE_PREFIX + sideName + ".connections",
                "Connections on " + sideName, ControlKind.INDICATOR, Set.of(),
                true, false, connections));
    }

    private static void addTypeControls(List<ControlDescriptor> controls, PipeLogicTileEntity pipe,
                                        Direction side, TypeRef type) {
        String sideName = side.getName();
        String prefix = TYPE_PREFIX + type.name() + "." + sideName + ".";
        try {
            UpgradeTileEntity.FilterMode filterMode = pipe.getFilterMode(side, type.type());
            UpgradeTileEntity.Distribution distribution = pipe.getDistribution(side, type.type());
            UpgradeTileEntity.RedstoneMode redstone = pipe.getRedstoneMode(side, type.type());
            Upgrade upgrade = pipe.getUpgrade(side);

            if (type.filter()) {
                Map<String, String> metadata = new LinkedHashMap<>();
                metadata.put("value", filterMode == null ? "" : filterMode.name());
                metadata.put("options", "WHITELIST,BLACKLIST");
                metadata.put("side", sideName);
                metadata.put("type", type.name());
                controls.add(new ControlDescriptor(prefix + "filter_mode",
                        "Filter mode (" + type.name() + " " + sideName + ")",
                        ControlKind.DROPDOWN, SELECT_ACTIONS, true, false, metadata));

                int filterCount = filterCount(pipe, side, type);
                Map<String, String> countMetadata = new LinkedHashMap<>();
                countMetadata.put("value", Integer.toString(filterCount));
                countMetadata.put("side", sideName);
                countMetadata.put("type", type.name());
                controls.add(new ControlDescriptor(prefix + "filters",
                        "Filter entries (" + type.name() + " " + sideName + ")",
                        ControlKind.INDICATOR, Set.of(), true, false, countMetadata));
            }

            Map<String, String> distributionMetadata = new LinkedHashMap<>();
            distributionMetadata.put("value", distribution == null ? "" : distribution.name());
            distributionMetadata.put("options", "NEAREST,FURTHEST,ROUND_ROBIN,RANDOM");
            distributionMetadata.put("side", sideName);
            distributionMetadata.put("type", type.name());
            controls.add(new ControlDescriptor(prefix + "distribution",
                    "Distribution (" + type.name() + " " + sideName + ")",
                    ControlKind.DROPDOWN, SELECT_ACTIONS, true, false, distributionMetadata));

            Map<String, String> redstoneMetadata = new LinkedHashMap<>();
            redstoneMetadata.put("value", redstone == null ? "" : redstone.name());
            redstoneMetadata.put("options", "IGNORED,OFF_WHEN_POWERED,ON_WHEN_POWERED,ALWAYS_OFF");
            redstoneMetadata.put("side", sideName);
            redstoneMetadata.put("type", type.name());
            controls.add(new ControlDescriptor(prefix + "redstone",
                    "Redstone mode (" + type.name() + " " + sideName + ")",
                    ControlKind.DROPDOWN, SELECT_ACTIONS, true, false, redstoneMetadata));

            Map<String, String> upgradeMetadata = new LinkedHashMap<>();
            upgradeMetadata.put("value", upgrade == null ? "" : upgrade.getName());
            upgradeMetadata.put("side", sideName);
            upgradeMetadata.put("type", type.name());
            controls.add(new ControlDescriptor(prefix + "upgrade",
                    "Upgrade (" + type.name() + " " + sideName + ")",
                    ControlKind.INDICATOR, Set.of(), true, false, upgradeMetadata));

            boolean enabled = pipe.isEnabled(side, type.type());
            Map<String, String> enabledMetadata = new LinkedHashMap<>();
            enabledMetadata.put("value", Boolean.toString(enabled));
            enabledMetadata.put("options", "true,false");
            enabledMetadata.put("side", sideName);
            enabledMetadata.put("type", type.name());
            controls.add(new ControlDescriptor(prefix + "enabled",
                    "Enabled (" + type.name() + " " + sideName + ")",
                    ControlKind.INDICATOR, Set.of(), true, false, enabledMetadata));
        } catch (RuntimeException ignored) {
            // A single broken side/type must not hide the rest of the pipe.
        }
    }

    // ------------------------------------------------------------------ invoke

    private static ControlResult invokeSide(PipeLogicTileEntity pipe, String controlId,
                                            Map<String, Object> args) {
        String remainder = controlId.substring(SIDE_PREFIX.length());
        String[] parts = remainder.split("\\.");
        if (parts.length != 2) {
            return ControlResult.fail("UNKNOWN_CONTROL", "Malformed Pipez side control");
        }
        Direction side = Direction.byName(parts[0]);
        if (side == null) {
            return ControlResult.fail("UNKNOWN_SIDE", "Unknown side '" + parts[0] + "'");
        }
        if ("extract".equals(parts[1])) {
            Boolean desired = desiredBoolean(args, pipe.isExtracting(side));
            if (desired == null) {
                return ControlResult.fail("BAD_VALUE", "Expected true/false for extraction");
            }
            pipe.setExtracting(side, desired);
            pipe.setChanged();
            Map<String, Object> data = new LinkedHashMap<>();
            data.put("control", controlId);
            data.put("side", side.getName());
            data.put("value", desired);
            return ControlResult.ok("extract " + side.getName() + " -> " + desired, data);
        }
        if ("disconnect".equals(parts[1])) {
            Boolean desired = desiredBoolean(args, pipe.isDisconnected(side));
            if (desired == null) {
                return ControlResult.fail("BAD_VALUE", "Expected true/false for disconnect");
            }
            pipe.setDisconnected(side, desired);
            pipe.setChanged();
            Map<String, Object> data = new LinkedHashMap<>();
            data.put("control", controlId);
            data.put("side", side.getName());
            data.put("value", desired);
            return ControlResult.ok("disconnect " + side.getName() + " -> " + desired, data);
        }
        if ("connections".equals(parts[1])) {
            return ControlResult.fail("READ_ONLY", "Pipe connections are read-only");
        }
        return ControlResult.fail("UNKNOWN_CONTROL", "Unknown Pipez side control '" + controlId + "'");
    }

    private static ControlResult invokeType(PipeLogicTileEntity pipe, String controlId,
                                            Map<String, Object> args) {
        String remainder = controlId.substring(TYPE_PREFIX.length());
        String[] parts = remainder.split("\\.");
        if (parts.length < 3) {
            return ControlResult.fail("UNKNOWN_CONTROL", "Malformed Pipez type control");
        }
        TypeRef type = typeByName(parts[0]);
        if (type == null) {
            return ControlResult.fail("UNKNOWN_TYPE", "Unknown pipe type '" + parts[0] + "'");
        }
        if (!pipe.hasType(type.type())) {
            return ControlResult.fail("PIPEZ_TYPE_ABSENT",
                    "This pipe has no " + type.name() + " channel");
        }
        Direction side = Direction.byName(parts[1]);
        if (side == null) {
            return ControlResult.fail("UNKNOWN_SIDE", "Unknown side '" + parts[1] + "'");
        }
        String property = parts[2];
        String value = firstString(args, "value", "mode", "text");

        if ("filter_mode".equals(property)) {
            if (!type.filter()) {
                return ControlResult.fail("PIPEZ_NO_FILTER",
                        "The " + type.name() + " channel has no filter");
            }
            UpgradeTileEntity.FilterMode mode = match(UpgradeTileEntity.FilterMode.values(), value);
            if (mode == null) {
                return ControlResult.fail("BAD_VALUE", "Expected WHITELIST or BLACKLIST");
            }
            pipe.setFilterMode(side, type.type(), mode);
            return okResult(pipe, controlId, "filter_mode", mode.name(), side, type);
        }
        if ("distribution".equals(property)) {
            UpgradeTileEntity.Distribution mode =
                    match(UpgradeTileEntity.Distribution.values(), value);
            if (mode == null) {
                return ControlResult.fail("BAD_VALUE",
                        "Expected NEAREST, FURTHEST, ROUND_ROBIN or RANDOM");
            }
            pipe.setDistribution(side, type.type(), mode);
            return okResult(pipe, controlId, "distribution", mode.name(), side, type);
        }
        if ("redstone".equals(property)) {
            UpgradeTileEntity.RedstoneMode mode =
                    match(UpgradeTileEntity.RedstoneMode.values(), value);
            if (mode == null) {
                return ControlResult.fail("BAD_VALUE",
                        "Expected IGNORED, OFF_WHEN_POWERED, ON_WHEN_POWERED or ALWAYS_OFF");
            }
            pipe.setRedstoneMode(side, type.type(), mode);
            return okResult(pipe, controlId, "redstone", mode.name(), side, type);
        }
        if ("filters".equals(property) || "upgrade".equals(property)
                || "enabled".equals(property)) {
            return ControlResult.fail("READ_ONLY", "Pipez " + property + " status is read-only");
        }
        return ControlResult.fail("UNKNOWN_CONTROL", "Unknown Pipez type control '" + controlId + "'");
    }

    private static ControlResult okResult(PipeLogicTileEntity pipe, String controlId,
                                          String property, String value, Direction side,
                                          TypeRef type) {
        pipe.setChanged();
        Map<String, Object> data = new LinkedHashMap<>();
        data.put("control", controlId);
        data.put("property", property);
        data.put("value", value);
        data.put("side", side.getName());
        data.put("type", type.name());
        return ControlResult.ok(property + " (" + type.name() + " " + side.getName()
                + ") -> " + value, data);
    }

    // ------------------------------------------------------------------ helpers

    @SuppressWarnings({"rawtypes", "unchecked"})
    private static int filterCount(PipeLogicTileEntity pipe, Direction side, TypeRef type) {
        List<?> filters = pipe.getFilters(side, (PipeType) type.type());
        return filters == null ? 0 : filters.size();
    }

    private static int countConnections(PipeLogicTileEntity pipe, Direction side) {
        int count = 0;
        List<PipeTileEntity.Connection> connections = pipe.getConnections();
        if (connections == null) {
            return 0;
        }
        for (PipeTileEntity.Connection connection : connections) {
            if (connection != null && connection.getDirection() == side) {
                count++;
            }
        }
        return count;
    }

    private static TypeRef typeByName(String name) {
        for (TypeRef type : TYPES) {
            if (type.name().equalsIgnoreCase(name)) {
                return type;
            }
        }
        return null;
    }

    private static <E extends Enum<E>> E match(E[] values, String text) {
        if (text == null || text.isBlank()) {
            return null;
        }
        String wanted = text.trim().toUpperCase(Locale.ROOT).replace('-', '_').replace(' ', '_');
        for (E value : values) {
            if (value.name().equals(wanted)) {
                return value;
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

    private record TypeRef(String name, PipeType<?, ?> type, boolean filter) {
    }
}
