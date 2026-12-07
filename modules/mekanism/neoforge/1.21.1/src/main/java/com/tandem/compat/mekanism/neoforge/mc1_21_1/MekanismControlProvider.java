package com.tandem.compat.mekanism.neoforge.mc1_21_1;

import com.tandem.api.ControlAction;
import com.tandem.api.ControlDescriptor;
import com.tandem.api.ControlKind;
import com.tandem.api.ControlResult;
import com.tandem.api.MachineContext;
import com.tandem.api.MachineControlProvider;
import mekanism.api.RelativeSide;
import mekanism.common.lib.transmitter.TransmissionType;
import mekanism.common.tile.component.TileComponentConfig;
import mekanism.common.tile.component.TileComponentEjector;
import mekanism.common.tile.component.config.ConfigInfo;
import mekanism.common.tile.component.config.DataType;
import mekanism.common.tile.interfaces.ISideConfiguration;
import net.minecraft.core.Direction;
import net.minecraft.world.level.block.entity.BlockEntity;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;

/**
 * Tandem controls for Mekanism configurable machines (10.7.x, NeoForge 1.21.1).
 *
 * <p>Everything is driven by the public server-side configuration API:
 * {@link ISideConfiguration#getConfig()} gives a
 * {@link mekanism.common.tile.component.TileComponentConfig}; each supported
 * {@link TransmissionType} exposes a {@link ConfigInfo} whose side map and
 * auto-eject flag are mutable. No NBT is read or written and no GUI packet is forged.</p>
 *
 * <p>Control ids describe intent, not GUI pixels:</p>
 * <ul>
 *   <li>{@code mekanism.side.<side>} &mdash; primary transmission side mode
 *       ({@code none/input/output/energy/...});</li>
 *   <li>{@code mekanism.side.<transmission>.<side>} &mdash; explicit transmission mode;</li>
 *   <li>{@code mekanism.eject[.<side>]} &mdash; global auto-eject toggle for the first ejectable
 *       transmission (the side suffix is accepted for symmetry and is recorded in metadata);</li>
 *   <li>{@code mekanism.strict_input} &mdash; strict item input toggle.</li>
 * </ul>
 *
 * <p>Sides are absolute ({@code north/east/south/west/up/down}) and are translated to
 * {@link RelativeSide} with the machine's facing, which is what the Mekanism GUI itself does.</p>
 */
final class MekanismControlProvider implements MachineControlProvider {
    private static final String PREFIX = "mekanism.";
    private static final String SIDE_PREFIX = PREFIX + "side.";
    private static final String EJECT_PREFIX = PREFIX + "eject.";
    private static final String EJECT = PREFIX + "eject";
    private static final String STRICT_INPUT = PREFIX + "strict_input";

    private static final List<TransmissionType> PREFERRED_TRANSMISSIONS = List.of(
            TransmissionType.ITEM, TransmissionType.ENERGY, TransmissionType.FLUID,
            TransmissionType.CHEMICAL, TransmissionType.HEAT);

    private static final Set<ControlAction> SIDE_ACTIONS =
            Set.of(ControlAction.SELECT, ControlAction.SET_VALUE);
    private static final Set<ControlAction> TOGGLE_ACTIONS =
            Set.of(ControlAction.CLICK, ControlAction.SET_VALUE, ControlAction.SELECT);

    private final String providerId;
    private final String targetModId;
    private final String adapterVersion;
    private final String compiledApiVersion;

    MekanismControlProvider(String providerId, String targetModId, String adapterVersion,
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
        ISideConfiguration sideConfiguration = context.blockEntity(ISideConfiguration.class);
        return sideConfiguration != null && sideConfiguration.getConfig() != null;
    }

    @Override
    public List<ControlDescriptor> describe(MachineContext context) {
        ISideConfiguration sideConfiguration = context.blockEntity(ISideConfiguration.class);
        if (sideConfiguration == null) {
            return List.of();
        }
        TileComponentConfig config = sideConfiguration.getConfig();
        if (config == null) {
            return List.of();
        }
        List<TransmissionType> transmissions = config.getTransmissions();
        if (transmissions == null || transmissions.isEmpty()) {
            return List.of();
        }

        Direction facing = sideConfiguration.getDirection();
        TransmissionType primary = primary(transmissions);
        TransmissionType ejectTransmission = null;
        List<ControlDescriptor> controls = new ArrayList<>();

        for (TransmissionType transmission : transmissions) {
            ConfigInfo info = config.getConfig(transmission);
            if (info == null) {
                continue;
            }
            List<String> options = options(info);
            for (Direction direction : Direction.values()) {
                RelativeSide relative = relativeSide(facing, direction);
                boolean enabled = info.isSideEnabled(relative) && !options.isEmpty();
                String value = dataTypeName(info.getDataType(relative));
                controls.add(sideControl(SIDE_PREFIX + transmissionName(transmission) + "."
                        + sideName(direction), transmission, direction, relative, options, value,
                        enabled));
                if (transmission == primary) {
                    controls.add(sideControl(SIDE_PREFIX + sideName(direction), transmission,
                            direction, relative, options, value, enabled));
                }
            }
            if (ejectTransmission == null && info.canEject()) {
                ejectTransmission = transmission;
            }
        }

        if (ejectTransmission != null) {
            ConfigInfo info = config.getConfig(ejectTransmission);
            if (info != null) {
                controls.add(ejectControl(EJECT, ejectTransmission, null, info));
                for (Direction direction : Direction.values()) {
                    controls.add(ejectControl(EJECT_PREFIX + sideName(direction), ejectTransmission,
                            direction, info));
                }
            }
        }

        TileComponentEjector ejector = sideConfiguration.getEjector();
        if (ejector != null) {
            Map<String, String> metadata = new LinkedHashMap<>();
            metadata.put("value", Boolean.toString(ejector.hasStrictInput()));
            metadata.put("options", "true,false");
            metadata.put("scope", "global");
            controls.add(new ControlDescriptor(STRICT_INPUT, "Strict item input",
                    ControlKind.TOGGLE, TOGGLE_ACTIONS, true, false, metadata));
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
        ISideConfiguration sideConfiguration = context.blockEntity(ISideConfiguration.class);
        if (sideConfiguration == null) {
            return ControlResult.fail("MEKANISM_NOT_CONFIGURABLE",
                    "Block entity is not a Mekanism side-configurable machine");
        }
        TileComponentConfig config = sideConfiguration.getConfig();
        if (config == null) {
            return ControlResult.fail("MEKANISM_NO_CONFIG",
                    "Machine does not expose a side configuration component");
        }
        BlockEntity blockEntity = context.blockEntity(BlockEntity.class);

        try {
            if (STRICT_INPUT.equals(controlId)) {
                return invokeStrictInput(sideConfiguration, blockEntity, args);
            }
            if (EJECT.equals(controlId) || controlId.startsWith(EJECT_PREFIX)) {
                return invokeEject(config, blockEntity, controlId, args);
            }
            if (controlId.startsWith(SIDE_PREFIX)) {
                return invokeSide(config, sideConfiguration, blockEntity, controlId, args);
            }
        } catch (RuntimeException error) {
            return ControlResult.fail("MEKANISM_ERROR",
                    error.getClass().getSimpleName()
                            + (error.getMessage() == null ? "" : ": " + error.getMessage()));
        }
        return ControlResult.fail("UNKNOWN_CONTROL", "Unknown Mekanism control '" + controlId + "'");
    }

    private ControlResult invokeStrictInput(ISideConfiguration sideConfiguration,
                                            BlockEntity blockEntity, Map<String, Object> args) {
        TileComponentEjector ejector = sideConfiguration.getEjector();
        if (ejector == null) {
            return ControlResult.fail("MEKANISM_NO_EJECTOR",
                    "Machine has no ejector component");
        }
        Boolean desired = desiredBoolean(args, ejector.hasStrictInput());
        if (desired == null) {
            return ControlResult.fail("BAD_VALUE", "Expected true/false for strict input");
        }
        ejector.setStrictInput(desired);
        if (blockEntity != null) {
            blockEntity.setChanged();
        }
        Map<String, Object> data = new LinkedHashMap<>();
        data.put("control", STRICT_INPUT);
        data.put("value", desired);
        return ControlResult.ok("strict input -> " + desired, data);
    }

    private ControlResult invokeEject(TileComponentConfig config, BlockEntity blockEntity,
                                     String controlId, Map<String, Object> args) {
        List<TransmissionType> transmissions = config.getTransmissions();
        if (transmissions == null || transmissions.isEmpty()) {
            return ControlResult.fail("MEKANISM_NO_TRANSMISSION",
                    "Machine has no configurable transmission");
        }

        TransmissionType transmission = null;
        Direction side = null;
        String remainder = controlId.length() > EJECT_PREFIX.length()
                ? controlId.substring(EJECT_PREFIX.length()) : "";
        if (!remainder.isEmpty()) {
            String[] parts = remainder.split("\\.");
            if (parts.length == 1) {
                transmission = transmissionByName(parts[0]);
                if (transmission == null) {
                    side = Direction.byName(parts[0]);
                    if (side == null) {
                        return ControlResult.fail("UNKNOWN_SIDE", "Unknown side '" + parts[0] + "'");
                    }
                }
            } else if (parts.length == 2) {
                transmission = transmissionByName(parts[0]);
                side = Direction.byName(parts[1]);
                if (transmission == null || side == null) {
                    return ControlResult.fail("UNKNOWN_TARGET",
                            "Unknown eject target '" + remainder + "'");
                }
            } else {
                return ControlResult.fail("UNKNOWN_CONTROL",
                        "Malformed eject control '" + controlId + "'");
            }
        }

        if (transmission == null) {
            transmission = primaryEjectable(config, transmissions);
        }
        if (transmission == null) {
            return ControlResult.fail("MEKANISM_NOT_EJECTABLE",
                    "No supported transmission can auto-eject");
        }
        ConfigInfo info = config.getConfig(transmission);
        if (info == null) {
            return ControlResult.fail("MEKANISM_NO_CONFIG",
                    "Transmission " + transmissionName(transmission) + " has no config");
        }
        if (!info.canEject()) {
            return ControlResult.fail("MEKANISM_NOT_EJECTABLE",
                    "Transmission " + transmissionName(transmission) + " cannot auto-eject");
        }

        Boolean desired = desiredBoolean(args, info.isEjecting());
        if (desired == null) {
            return ControlResult.fail("BAD_VALUE", "Expected true/false for auto-eject");
        }
        info.setEjecting(desired);
        if (blockEntity != null) {
            blockEntity.setChanged();
        }
        Map<String, Object> data = new LinkedHashMap<>();
        data.put("control", controlId);
        data.put("transmission", transmissionName(transmission));
        data.put("side", side == null ? "global" : sideName(side));
        data.put("scope", "global");
        data.put("value", desired);
        return ControlResult.ok("auto-eject (" + transmissionName(transmission) + ") -> " + desired,
                data);
    }

    private ControlResult invokeSide(TileComponentConfig config, ISideConfiguration sideConfiguration,
                                     BlockEntity blockEntity, String controlId,
                                     Map<String, Object> args) {
        String remainder = controlId.substring(SIDE_PREFIX.length());
        String[] parts = remainder.split("\\.");
        TransmissionType transmission;
        Direction side;
        if (parts.length == 1) {
            transmission = primary(config.getTransmissions());
            side = Direction.byName(parts[0]);
        } else if (parts.length == 2) {
            transmission = transmissionByName(parts[0]);
            side = Direction.byName(parts[1]);
        } else {
            return ControlResult.fail("UNKNOWN_CONTROL",
                    "Malformed side control '" + controlId + "'");
        }
        if (transmission == null || side == null) {
            return ControlResult.fail("UNKNOWN_TARGET",
                    "Unknown transmission/side in '" + controlId + "'");
        }
        ConfigInfo info = config.getConfig(transmission);
        if (info == null) {
            return ControlResult.fail("MEKANISM_NO_CONFIG",
                    "Transmission " + transmissionName(transmission) + " has no config");
        }
        RelativeSide relative = relativeSide(sideConfiguration.getDirection(), side);
        if (!info.isSideEnabled(relative)) {
            return ControlResult.fail("SIDE_DISABLED",
                    "Side " + sideName(side) + " is disabled for "
                            + transmissionName(transmission));
        }

        String text = firstString(args, "value", "text", "mode", "data_type");
        if (text == null || text.isBlank()) {
            return ControlResult.fail("BAD_VALUE", "A data type value is required");
        }
        DataType dataType = parseDataType(text);
        if (dataType == null) {
            return ControlResult.fail("BAD_VALUE", "Unknown Mekanism data type '" + text + "'");
        }
        if (!info.supports(dataType)) {
            return ControlResult.fail("UNSUPPORTED_VALUE",
                    "Data type '" + dataTypeName(dataType) + "' is not supported by "
                            + transmissionName(transmission));
        }
        boolean changed = info.setDataType(dataType, relative);
        if (changed) {
            // Mirrors the server handling of PacketSideData: revalidate capabilities for that
            // side and push a block-entity update so the client overlay stays in sync.
            config.sideChanged(transmission, relative);
        }
        if (blockEntity != null) {
            blockEntity.setChanged();
        }
        Map<String, Object> data = new LinkedHashMap<>();
        data.put("control", controlId);
        data.put("transmission", transmissionName(transmission));
        data.put("side", sideName(side));
        data.put("relative_side", relative.getSerializedName());
        data.put("value", dataTypeName(dataType));
        data.put("changed", changed);
        return ControlResult.ok("side " + sideName(side) + " ("
                + transmissionName(transmission) + ") -> " + dataTypeName(dataType), data);
    }

    private static ControlDescriptor sideControl(String id, TransmissionType transmission,
                                                  Direction side, RelativeSide relative,
                                                  List<String> options, String value,
                                                  boolean enabled) {
        Map<String, String> metadata = new LinkedHashMap<>();
        metadata.put("value", value);
        metadata.put("options", String.join(",", options));
        metadata.put("transmission", transmissionName(transmission));
        metadata.put("side", sideName(side));
        metadata.put("relative_side", relative.getSerializedName());
        metadata.put("scope", "side");
        return new ControlDescriptor(id, "Side " + sideName(side) + " ("
                + transmissionName(transmission) + ")", ControlKind.DROPDOWN, SIDE_ACTIONS,
                enabled, false, metadata);
    }

    private static ControlDescriptor ejectControl(String id, TransmissionType transmission,
                                                   Direction side, ConfigInfo info) {
        Map<String, String> metadata = new LinkedHashMap<>();
        metadata.put("value", Boolean.toString(info.isEjecting()));
        metadata.put("options", "true,false");
        metadata.put("transmission", transmissionName(transmission));
        metadata.put("side", side == null ? "global" : sideName(side));
        metadata.put("scope", "global");
        String where = side == null ? "" : " near " + sideName(side);
        return new ControlDescriptor(id, "Auto-eject " + transmissionName(transmission)
                + where, ControlKind.TOGGLE, TOGGLE_ACTIONS, true, false, metadata);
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
            return !current; // CLICK/TOGGLE semantics.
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

    private static String firstString(Map<String, Object> args, String... keys) {
        for (String key : keys) {
            Object value = args.get(key);
            if (value != null) {
                return String.valueOf(value);
            }
        }
        return null;
    }

    private static List<String> options(ConfigInfo info) {
        Set<DataType> supported = info.getSupportedDataTypes();
        List<String> names = new ArrayList<>();
        if (supported != null) {
            for (DataType type : DataType.values()) {
                if (supported.contains(type)) {
                    names.add(dataTypeName(type));
                }
            }
        }
        if (names.isEmpty()) {
            names.add(dataTypeName(DataType.NONE));
        }
        return names;
    }

    private static DataType parseDataType(String text) {
        for (DataType type : DataType.values()) {
            if (type.getSerializedName().equalsIgnoreCase(text)
                    || type.name().equalsIgnoreCase(text)) {
                return type;
            }
        }
        return null;
    }

    private static String dataTypeName(DataType type) {
        return type == null ? "none" : type.getSerializedName();
    }

    private static TransmissionType primary(List<TransmissionType> transmissions) {
        if (transmissions == null || transmissions.isEmpty()) {
            return null;
        }
        for (TransmissionType preferred : PREFERRED_TRANSMISSIONS) {
            if (transmissions.contains(preferred)) {
                return preferred;
            }
        }
        return transmissions.get(0);
    }

    private static TransmissionType primaryEjectable(TileComponentConfig config,
                                                     List<TransmissionType> transmissions) {
        for (TransmissionType preferred : PREFERRED_TRANSMISSIONS) {
            if (!transmissions.contains(preferred)) {
                continue;
            }
            ConfigInfo info = config.getConfig(preferred);
            if (info != null && info.canEject()) {
                return preferred;
            }
        }
        for (TransmissionType transmission : transmissions) {
            ConfigInfo info = config.getConfig(transmission);
            if (info != null && info.canEject()) {
                return transmission;
            }
        }
        return null;
    }

    private static TransmissionType transmissionByName(String name) {
        if (name == null) {
            return null;
        }
        for (TransmissionType transmission : TransmissionType.values()) {
            if (transmissionName(transmission).equalsIgnoreCase(name)
                    || transmission.name().equalsIgnoreCase(name)
                    || transmission.getSerializedName().equalsIgnoreCase(name)) {
                return transmission;
            }
        }
        return null;
    }

    private static String transmissionName(TransmissionType transmission) {
        return switch (transmission) {
            case ITEM -> "item";
            case ENERGY -> "energy";
            case FLUID -> "fluid";
            case CHEMICAL -> "chemical";
            case HEAT -> "heat";
            default -> transmission.getSerializedName().toLowerCase(Locale.ROOT);
        };
    }

    private static String sideName(Direction direction) {
        return direction == null ? "unknown" : direction.getName();
    }

    private static RelativeSide relativeSide(Direction facing, Direction side) {
        return facing == null ? RelativeSide.FRONT : RelativeSide.fromDirections(facing, side);
    }
}
