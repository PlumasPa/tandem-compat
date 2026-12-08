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
import net.minecraft.resources.ResourceKey;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;

import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;

/**
 * Tandem controls for Entangled (1.3.x, NeoForge 1.21.1).
 *
 * <p>Entangled blocks proxy another block through a bound target. The adapter uses the public
 * block-entity API only: {@link EntangledBlockEntity#bind(BlockPos, ResourceLocation)},
 * {@link EntangledBlockEntity#unbind()}, {@code isBound()}, {@code isBoundAndValid()},
 * {@code getBoundBlockPos()} and {@code getBoundDimensionIdentifier()}. It never opens the binder
 * item GUI and never writes raw NBT.</p>
 *
 * <ul>
 *   <li>{@code entangled.bound} / {@code entangled.valid} &mdash; indicators;</li>
 *   <li>{@code entangled.target} &mdash; bound position + dimension + block id;</li>
 *   <li>{@code entangled.bind} &mdash; bind to {@code x,y,z,dimension} (destructive: replaces the
 *       old target);</li>
 *   <li>{@code entangled.unbind} &mdash; clear the target (destructive).</li>
 * </ul>
 */
final class EntangledControlProvider implements MachineControlProvider {
    private static final String PREFIX = "entangled.";
    private static final String BIND = PREFIX + "bind";
    private static final String UNBIND = PREFIX + "unbind";

    private static final Set<ControlAction> BIND_ACTIONS =
            Set.of(ControlAction.CLICK, ControlAction.SET_VALUE, ControlAction.SUBMIT);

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
        if (context == null) {
            return false;
        }
        return context.blockEntity(EntangledBlockEntity.class) != null;
    }

    @Override
    public List<ControlDescriptor> describe(MachineContext context) {
        EntangledBlockEntity entity = context == null
                ? null : context.blockEntity(EntangledBlockEntity.class);
        if (entity == null) {
            return List.of();
        }
        boolean bound = entity.isBound();
        boolean valid = entity.isBoundAndValid();

        Map<String, String> boundMetadata = new LinkedHashMap<>();
        boundMetadata.put("value", Boolean.toString(bound));
        boundMetadata.put("options", "true,false");
        Map<String, String> validMetadata = new LinkedHashMap<>();
        validMetadata.put("value", Boolean.toString(valid));
        validMetadata.put("options", "true,false");

        Map<String, String> targetMetadata = new LinkedHashMap<>();
        BlockPos target = entity.getBoundBlockPos();
        ResourceKey<Level> dimension = entity.getBoundDimensionIdentifier();
        targetMetadata.put("value", target == null ? "" : formatPos(target));
        targetMetadata.put("pos", target == null ? "" : formatPos(target));
        targetMetadata.put("dimension", dimension == null
                ? "" : dimension.location().toString());
        BlockState state = entity.getBoundBlockState();
        targetMetadata.put("block", state == null ? ""
                : net.minecraft.core.registries.BuiltInRegistries.BLOCK
                        .getKey(state.getBlock()).toString());

        Map<String, String> bindMetadata = new LinkedHashMap<>();
        bindMetadata.put("arguments", "x,y,z,dimension");
        bindMetadata.put("dimension", context.dimensionId());
        bindMetadata.put("value", target == null ? "" : formatPos(target));
        bindMetadata.put("note", "binding replaces the current target");

        Map<String, String> unbindMetadata = new LinkedHashMap<>();
        unbindMetadata.put("value", Boolean.toString(bound));

        return List.of(
                new ControlDescriptor(PREFIX + "bound", "Bound", ControlKind.INDICATOR,
                        Set.of(), true, false, boundMetadata),
                new ControlDescriptor(PREFIX + "valid", "Target valid", ControlKind.INDICATOR,
                        Set.of(), true, false, validMetadata),
                new ControlDescriptor(PREFIX + "target", "Bound target", ControlKind.INDICATOR,
                        Set.of(), true, false, targetMetadata),
                new ControlDescriptor(BIND, "Bind target", ControlKind.TEXT_FIELD,
                        BIND_ACTIONS, true, true, bindMetadata),
                new ControlDescriptor(UNBIND, "Unbind target", ControlKind.BUTTON,
                        Set.of(ControlAction.CLICK), true, true, unbindMetadata)
        );
    }

    @Override
    public ControlResult invoke(MachineContext context, String controlId, ControlAction action,
                                Map<String, Object> arguments) {
        ControlResult guard = ServerGuard.verify(context);
        if (guard != null) {
            return guard;
        }
        EntangledBlockEntity entity = context.blockEntity(EntangledBlockEntity.class);
        if (entity == null) {
            return ControlResult.fail("ENTANGLED_NO_BLOCK",
                    "Block entity is not an Entangled block");
        }
        Map<String, Object> args = arguments == null ? Map.of() : arguments;
        try {
            if (UNBIND.equals(controlId)) {
                if (!entity.isBound()) {
                    return ControlResult.ok("Entangled block is already unbound");
                }
                entity.unbind();
                entity.setChanged();
                Map<String, Object> data = new LinkedHashMap<>();
                data.put("control", UNBIND);
                data.put("value", false);
                return ControlResult.ok("Entangled block unbound", data);
            }
            if (BIND.equals(controlId)) {
                return invokeBind(entity, context, args);
            }
            if ((PREFIX + "bound").equals(controlId) || (PREFIX + "valid").equals(controlId)
                    || (PREFIX + "target").equals(controlId)) {
                return ControlResult.fail("READ_ONLY", "Entangled target status is read-only");
            }
        } catch (RuntimeException error) {
            return ControlResult.fail("ENTANGLED_ERROR", describeError(error));
        }
        return ControlResult.fail("UNKNOWN_CONTROL", "Unknown Entangled control '" + controlId + "'");
    }

    private static ControlResult invokeBind(EntangledBlockEntity entity, MachineContext context,
                                            Map<String, Object> args) {
        BlockPos target = parsePos(args);
        if (target == null) {
            return ControlResult.fail("BAD_VALUE",
                    "Expected x, y, z (or pos=\"x,y,z\") for the bind target");
        }
        String dimensionText = firstString(args, "dimension", "dim", "world");
        ResourceLocation dimension = dimensionText == null || dimensionText.isBlank()
                ? ResourceLocation.tryParse(context.dimensionId())
                : ResourceLocation.tryParse(dimensionText.trim());
        if (dimension == null) {
            return ControlResult.fail("BAD_VALUE",
                    "Invalid dimension id '" + dimensionText + "'");
        }
        ResourceLocation currentDimension = ResourceLocation.tryParse(context.dimensionId());
        if (currentDimension != null
                && !EntangledBlock.canBindTo(currentDimension, new BlockPos(context.x(),
                context.y(), context.z()), dimension, target)) {
            return ControlResult.fail("ENTANGLED_BIND_REJECTED",
                    "Entangled config or distance rules reject this target");
        }
        entity.bind(target, dimension);
        entity.setChanged();
        Map<String, Object> data = new LinkedHashMap<>();
        data.put("control", BIND);
        data.put("pos", formatPos(target));
        data.put("dimension", dimension.toString());
        data.put("value", formatPos(target));
        return ControlResult.ok("Entangled block bound to " + dimension + " " + formatPos(target),
                data);
    }

    // ------------------------------------------------------------------ helpers

    private static BlockPos parsePos(Map<String, Object> args) {
        Integer x = intObject(args, "x");
        Integer y = intObject(args, "y");
        Integer z = intObject(args, "z");
        if (x != null && y != null && z != null) {
            return new BlockPos(x, y, z);
        }
        String packed = firstString(args, "pos", "position", "target", "value");
        if (packed == null || packed.isBlank()) {
            return null;
        }
        String[] parts = packed.trim().split(",");
        if (parts.length != 3) {
            return null;
        }
        try {
            return new BlockPos(Integer.parseInt(parts[0].trim()),
                    Integer.parseInt(parts[1].trim()),
                    Integer.parseInt(parts[2].trim()));
        } catch (NumberFormatException error) {
            return null;
        }
    }

    private static String formatPos(BlockPos pos) {
        return pos.getX() + "," + pos.getY() + "," + pos.getZ();
    }

    private static Integer intObject(Map<String, Object> args, String key) {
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

    private static String describeError(RuntimeException error) {
        return error.getClass().getSimpleName()
                + (error.getMessage() == null ? "" : ": " + error.getMessage());
    }
}
