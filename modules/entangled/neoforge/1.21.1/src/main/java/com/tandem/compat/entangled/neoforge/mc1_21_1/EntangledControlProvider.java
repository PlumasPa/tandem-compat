package com.tandem.compat.entangled.neoforge.mc1_21_1;

import com.supermartijn642.entangled.EntangledBlock;
import com.supermartijn642.entangled.EntangledBlockEntity;
import com.tandem.api.ControlAction;
import com.tandem.api.ControlDescriptor;
import com.tandem.api.ControlKind;
import com.tandem.api.ControlResult;
import com.tandem.api.MachineContext;
import com.tandem.api.MachineControlProvider;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.ResourceKey;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;

/**
 * Tandem controls for Entangled (1.3.x, NeoForge 1.21.1).
 *
 * <p>Entangled is a single-block link: the public {@link EntangledBlockEntity} API exposes
 * {@link EntangledBlockEntity#isBound()}, {@link EntangledBlockEntity#isBoundAndValid()}, the
 * bound dimension/position/state, {@link EntangledBlockEntity#bind(BlockPos, ResourceLocation)}
 * and {@link EntangledBlockEntity#unbind()}, plus the redstone read-out. The adapter validates a
 * new binding with {@link EntangledBlock#canBindTo} before mutating the block entity. No NBT is
 * read or written.</p>
 */
final class EntangledControlProvider implements MachineControlProvider {
    private static final String PREFIX = "entangled.";
    private static final String STATUS = PREFIX + "status";
    private static final String BIND = PREFIX + "bind";
    private static final String UNBIND = PREFIX + "unbind";
    private static final String ANALOG_OUTPUT = PREFIX + "analog_output";
    private static final String SIGNAL_PREFIX = PREFIX + "signal.";

    private static final Set<ControlAction> SET_ACTIONS = Set.of(ControlAction.SET_VALUE);
    private static final Set<ControlAction> CLICK_ACTIONS =
            Set.of(ControlAction.CLICK, ControlAction.SUBMIT);

    private final String providerId;
    private final String targetModId;
    private final String adapterVersion;
    private final String compiledApiVersion;

    EntangledControlProvider(String providerId, String targetModId, String adapterVersion,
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
        return context != null && context.blockEntity(EntangledBlockEntity.class) != null;
    }

    @Override
    public List<ControlDescriptor> describe(MachineContext context) {
        EntangledBlockEntity tile = context == null
                ? null : context.blockEntity(EntangledBlockEntity.class);
        if (tile == null) {
            return List.of();
        }
        List<ControlDescriptor> controls = new ArrayList<>();
        controls.add(statusControl(tile));
        controls.add(bindControl());
        controls.add(unbindControl());

        Map<String, String> analog = new LinkedHashMap<>();
        analog.put("value", Integer.toString(tile.getAnalogOutputSignal()));
        analog.put("max", "15");
        controls.add(new ControlDescriptor(ANALOG_OUTPUT, "Analog output",
                ControlKind.INDICATOR, Set.of(), true, false, analog));

        for (Direction side : Direction.values()) {
            Map<String, String> metadata = new LinkedHashMap<>();
            metadata.put("side", side.getName());
            metadata.put("signal", Integer.toString(tile.getRedstoneSignal(side)));
            metadata.put("direct_signal", Integer.toString(tile.getDirectRedstoneSignal(side)));
            controls.add(new ControlDescriptor(SIGNAL_PREFIX + side.getName(),
                    "Signal " + side.getName(), ControlKind.INDICATOR, Set.of(), true, false,
                    metadata));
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
        EntangledBlockEntity tile = context.blockEntity(EntangledBlockEntity.class);
        if (tile == null) {
            return ControlResult.fail("ENTANGLED_NOT_A_LINK",
                    "Block entity is not an Entangled link");
        }
        Map<String, Object> args = arguments == null ? Map.of() : arguments;
        try {
            if (STATUS.equals(controlId) || ANALOG_OUTPUT.equals(controlId)
                    || controlId.startsWith(SIGNAL_PREFIX)) {
                return ControlResult.fail("READ_ONLY", "Control '" + controlId + "' is read-only");
            }
            if (BIND.equals(controlId)) {
                return invokeBind(context, tile, args);
            }
            if (UNBIND.equals(controlId)) {
                boolean wasBound = tile.isBound();
                tile.unbind();
                Map<String, Object> data = new LinkedHashMap<>();
                data.put("control", UNBIND);
                data.put("was_bound", wasBound);
                return ControlResult.ok(wasBound ? "link cleared" : "link was already clear", data);
            }
        } catch (RuntimeException error) {
            return ControlResult.fail("ENTANGLED_ERROR",
                    error.getClass().getSimpleName()
                            + (error.getMessage() == null ? "" : ": " + error.getMessage()));
        }
        return ControlResult.fail("UNKNOWN_CONTROL",
                "Unknown Entangled control '" + controlId + "'");
    }

    private ControlResult invokeBind(MachineContext context, EntangledBlockEntity tile,
                                     Map<String, Object> args) {
        Integer x = intArg(args, "x");
        Integer y = intArg(args, "y");
        Integer z = intArg(args, "z");
        String dimension = firstString(args, "dimension", "dim", "level");
        if (x == null || y == null || z == null || dimension == null) {
            return ControlResult.fail("BAD_VALUE", "x, y, z and dimension are required");
        }
        ResourceLocation dimensionId = ResourceLocation.tryParse(dimension.trim());
        if (dimensionId == null) {
            return ControlResult.fail("BAD_VALUE", "Invalid dimension id '" + dimension + "'");
        }
        ServerLevel level = context.level(ServerLevel.class);
        if (level == null) {
            return ControlResult.fail("NO_LEVEL", "Machine context has no server level");
        }
        BlockPos target = new BlockPos(x, y, z);
        ResourceLocation fromDimension = level.dimension().location();
        if (!EntangledBlock.canBindTo(fromDimension, tile.getBlockPos(), dimensionId, target)) {
            return ControlResult.fail("ENTANGLED_INVALID_TARGET",
                    "Block cannot be entangled to " + dimensionId + " " + target.toShortString());
        }
        tile.bind(target, dimensionId);
        Map<String, Object> data = new LinkedHashMap<>();
        data.put("control", BIND);
        data.put("dimension", dimensionId.toString());
        data.put("x", x);
        data.put("y", y);
        data.put("z", z);
        data.put("valid", tile.isBoundAndValid());
        return ControlResult.ok("bound to " + dimensionId + " " + target.toShortString(), data);
    }

    private static ControlDescriptor statusControl(EntangledBlockEntity tile) {
        Map<String, String> metadata = new LinkedHashMap<>();
        metadata.put("bound", Boolean.toString(tile.isBound()));
        metadata.put("valid", Boolean.toString(tile.isBoundAndValid()));
        BlockPos pos = tile.getBoundBlockPos();
        ResourceKey<Level> dimension = tile.getBoundDimensionIdentifier();
        BlockState state = tile.getBoundBlockState();
        metadata.put("dimension", dimension == null ? "" : dimension.location().toString());
        metadata.put("x", pos == null ? "" : Integer.toString(pos.getX()));
        metadata.put("y", pos == null ? "" : Integer.toString(pos.getY()));
        metadata.put("z", pos == null ? "" : Integer.toString(pos.getZ()));
        metadata.put("block", state == null ? ""
                : BuiltInRegistries.BLOCK.getKey(state.getBlock()).toString());
        return new ControlDescriptor(STATUS, "Entangled link", ControlKind.INDICATOR,
                Set.of(), true, false, metadata);
    }

    private static ControlDescriptor bindControl() {
        Map<String, String> metadata = new LinkedHashMap<>();
        metadata.put("accepts", "x, y, z and dimension");
        metadata.put("destructive", "false");
        return new ControlDescriptor(BIND, "Bind to target", ControlKind.TEXT_FIELD,
                SET_ACTIONS, true, false, metadata);
    }

    private static ControlDescriptor unbindControl() {
        Map<String, String> metadata = new LinkedHashMap<>();
        metadata.put("destructive", "true");
        return new ControlDescriptor(UNBIND, "Clear binding", ControlKind.BUTTON,
                CLICK_ACTIONS, true, true, metadata);
    }

    private static Integer intArg(Map<String, Object> args, String key) {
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
