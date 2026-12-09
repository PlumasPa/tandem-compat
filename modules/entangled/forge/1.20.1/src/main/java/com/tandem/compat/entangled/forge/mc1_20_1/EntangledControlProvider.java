package com.tandem.compat.entangled.forge.mc1_20_1;

import com.supermartijn642.entangled.EntangledBlockEntity;
import com.tandem.api.ControlAction;
import com.tandem.api.ControlDescriptor;
import com.tandem.api.ControlKind;
import com.tandem.api.ControlResult;
import com.tandem.api.MachineContext;
import com.tandem.api.MachineControlProvider;
import net.minecraft.core.BlockPos;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.level.block.entity.BlockEntity;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;

/**
 * Tandem controls for Entangled (1.3.x, Forge 1.20.1).
 *
 * <p>{@link EntangledBlockEntity} exposes its binding API directly:</p>
 * <ul>
 *   <li>{@code entangled.target} &mdash; bind the block to a {@code x,y,z} position
 *       ({@link EntangledBlockEntity#bind(BlockPos, ResourceLocation)});</li>
 *   <li>{@code entangled.dimension} &mdash; dimension id used by the binding;</li>
 *   <li>{@code entangled.unbind} &mdash; {@link EntangledBlockEntity#unbind()};</li>
 *   <li>{@code entangled.bound} and {@code bound_state} &mdash; read-only summary.</li>
 * </ul>
 *
 * <p>No GUI is clicked, no packet is forged and no NBT is written. The block's render/entity
 * mirroring is untouched; only the stored binding is changed.</p>
 */
final class EntangledControlProvider implements MachineControlProvider {
    private static final String PREFIX = "entangled.";
    private static final String TARGET = PREFIX + "target";
    private static final String DIMENSION = PREFIX + "dimension";
    private static final String UNBIND = PREFIX + "unbind";
    private static final String BOUND = PREFIX + "bound";
    private static final String BOUND_STATE = PREFIX + "bound_state";

    private static final Set<ControlAction> TEXT_ACTIONS =
            Set.of(ControlAction.SET_VALUE, ControlAction.SUBMIT, ControlAction.CUSTOM);
    private static final Set<ControlAction> BUTTON_ACTIONS =
            Set.of(ControlAction.CLICK, ControlAction.CUSTOM);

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
        return context != null
                && context.blockEntity(BlockEntity.class) instanceof EntangledBlockEntity;
    }

    @Override
    public List<ControlDescriptor> describe(MachineContext context) {
        BlockEntity blockEntity = context == null ? null : context.blockEntity(BlockEntity.class);
        if (!(blockEntity instanceof EntangledBlockEntity entangled)) {
            return List.of();
        }
        List<ControlDescriptor> controls = new ArrayList<>();

        Map<String, String> target = new LinkedHashMap<>();
        target.put("value", position(entangled.isBound() ? entangled.getBoundBlockPos() : null));
        target.put("options", "x,y,z");
        target.put("action", "set|clear");
        controls.add(new ControlDescriptor(TARGET, "Bound target position",
                ControlKind.TEXT_FIELD, TEXT_ACTIONS, true, false, target));

        Map<String, String> dimension = new LinkedHashMap<>();
        dimension.put("value", entangled.isBound()
                ? entangled.getBoundDimensionIdentifier().location().toString() : "");
        dimension.put("options", "dimension_id");
        controls.add(new ControlDescriptor(DIMENSION, "Bound target dimension",
                ControlKind.TEXT_FIELD, TEXT_ACTIONS, true, false, dimension));

        controls.add(new ControlDescriptor(UNBIND, "Unbind target",
                ControlKind.BUTTON, BUTTON_ACTIONS, entangled.isBound(), false, Map.of()));

        Map<String, String> bound = new LinkedHashMap<>();
        bound.put("value", Boolean.toString(entangled.isBound()));
        bound.put("valid", Boolean.toString(entangled.isBoundAndValid()));
        bound.put("scope", "global");
        controls.add(new ControlDescriptor(BOUND, "Binding state",
                ControlKind.INDICATOR, Set.of(), true, false, bound));

        Map<String, String> state = new LinkedHashMap<>();
        state.put("value", entangled.isBound() && entangled.getBoundBlockState() != null
                ? entangled.getBoundBlockState().toString() : "");
        state.put("scope", "global");
        controls.add(new ControlDescriptor(BOUND_STATE, "Bound block state",
                ControlKind.INDICATOR, Set.of(), true, false, state));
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
        if (!(blockEntity instanceof EntangledBlockEntity entangled)) {
            return ControlResult.fail("ENT_NO_BLOCK",
                    "Block entity is not an Entangled block");
        }
        Map<String, Object> args = arguments == null ? Map.of() : arguments;
        try {
            if (UNBIND.equals(controlId)) {
                entangled.unbind();
                entangled.setChanged();
                return ControlResult.ok("entangled block unbound");
            }
            if (TARGET.equals(controlId)) {
                String text = firstString(args, "value", "text", "pos", "target");
                if (text == null || text.isBlank()
                        || isClear(firstString(args, "action", "operation"))) {
                    entangled.unbind();
                    entangled.setChanged();
                    return ControlResult.ok("entangled block unbound");
                }
                BlockPos pos = parsePos(text);
                if (pos == null) {
                    return ControlResult.fail("BAD_VALUE",
                            "Target must be 'x,y,z' (got '" + text + "')");
                }
                String dimensionText = firstString(args, "dimension", "dim", "level");
                ResourceLocation dimension = dimensionText == null || dimensionText.isBlank()
                        ? currentDimension(context) : ResourceLocation.tryParse(dimensionText.trim());
                if (dimension == null) {
                    return ControlResult.fail("BAD_DIMENSION",
                            "Invalid dimension id '" + dimensionText + "'");
                }
                entangled.bind(pos, dimension);
                entangled.update();
                entangled.setChanged();
                Map<String, Object> data = new LinkedHashMap<>();
                data.put("control", TARGET);
                data.put("value", position(pos));
                data.put("dimension", dimension.toString());
                return ControlResult.ok("entangled target -> " + dimension + " "
                        + position(pos), data);
            }
            if (DIMENSION.equals(controlId)) {
                String text = firstString(args, "value", "text", "dimension", "dim", "level");
                ResourceLocation dimension = text == null || text.isBlank()
                        ? null : ResourceLocation.tryParse(text.trim());
                if (dimension == null) {
                    return ControlResult.fail("BAD_DIMENSION",
                            "A dimension id is required (got '" + text + "')");
                }
                if (!entangled.isBound()) {
                    return ControlResult.fail("ENT_NOT_BOUND",
                            "Bind a target position before changing the dimension");
                }
                entangled.bind(entangled.getBoundBlockPos(), dimension);
                entangled.update();
                entangled.setChanged();
                Map<String, Object> data = new LinkedHashMap<>();
                data.put("control", DIMENSION);
                data.put("value", dimension.toString());
                return ControlResult.ok("entangled dimension -> " + dimension, data);
            }
            if (BOUND.equals(controlId) || BOUND_STATE.equals(controlId)) {
                return ControlResult.fail("READ_ONLY", "Binding readouts are read-only");
            }
        } catch (RuntimeException error) {
            return ControlResult.fail("ENT_ERROR", error.getClass().getSimpleName()
                    + (error.getMessage() == null ? "" : ": " + error.getMessage()));
        }
        return ControlResult.fail("UNKNOWN_CONTROL",
                "Unknown Entangled control '" + controlId + "'");
    }

    private static ResourceLocation currentDimension(MachineContext context) {
        return ResourceLocation.tryParse(context.dimensionId());
    }

    private static BlockPos parsePos(String text) {
        String[] parts = text.trim().split("[, ]+");
        if (parts.length != 3) {
            return null;
        }
        try {
            return new BlockPos(Integer.parseInt(parts[0]), Integer.parseInt(parts[1]),
                    Integer.parseInt(parts[2]));
        } catch (NumberFormatException error) {
            return null;
        }
    }

    private static String position(BlockPos pos) {
        return pos == null ? "" : pos.getX() + "," + pos.getY() + "," + pos.getZ();
    }

    private static boolean isClear(String operation) {
        if (operation == null) {
            return false;
        }
        String op = operation.trim().toLowerCase(Locale.ROOT);
        return "clear".equals(op) || "remove".equals(op) || "reset".equals(op)
                || "unbind".equals(op);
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
