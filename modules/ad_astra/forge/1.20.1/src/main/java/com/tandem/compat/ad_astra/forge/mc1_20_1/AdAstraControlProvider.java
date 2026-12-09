package com.tandem.compat.ad_astra.forge.mc1_20_1;

import com.tandem.api.ControlAction;
import com.tandem.api.ControlCodes;
import com.tandem.api.ControlDescriptor;
import com.tandem.api.ControlResult;
import com.tandem.api.MachineContext;
import com.tandem.api.MachineControlProvider;
import earth.terrarium.adastra.common.blockentities.base.MachineBlockEntity;
import net.minecraft.world.level.block.entity.BlockEntity;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;

/**
 * Tandem controls for Tandem Compat - Ad Astra on Forge 1.20.1.
 *
 * <p>Supports block entities registered under the {@code ad_astra} namespace and exposes the
 * public Forge capability surface: energy, fluid tanks, and writable item slots. Item slot
 * writes go through {@link net.minecraftforge.items.IItemHandlerModifiable#setStackInSlot}
 * only; no NBT is written and no GUI is clicked.</p>
 */
final class AdAstraControlProvider implements MachineControlProvider {
    private static final String PREFIX = "ad_astra.";

    private final String providerId;
    private final String targetModId;
    private final String adapterVersion;
    private final String compiledApiVersion;

    AdAstraControlProvider(String providerId, String targetModId, String adapterVersion,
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
        BlockEntity be = context.blockEntity(BlockEntity.class);
        return be != null && "ad_astra".equals(CapabilityControls.namespace(be));
    }

    @Override
    public List<ControlDescriptor> describe(MachineContext context) {
        if (context == null) {
            return List.of();
        }
        BlockEntity be = context.blockEntity(BlockEntity.class);
        if (be == null || !"ad_astra".equals(CapabilityControls.namespace(be))) {
            return List.of();
        }
        try {
            return describeTarget(be);
        } catch (RuntimeException error) {
            Audit.describeFailed(targetModId, context, error);
            return List.of();
        }
    }

    private List<ControlDescriptor> describeTarget(BlockEntity be) {
        List<ControlDescriptor> controls = new ArrayList<>(CapabilityControls.describe(PREFIX, be));
        if (be instanceof MachineBlockEntity machine) {
            Map<String, String> metadata = new LinkedHashMap<>();
            metadata.put("value", Boolean.toString(machine.isLit()));
            metadata.put("options", "true,false");
            controls.add(new ControlDescriptor(PREFIX + "lit", "Machine lit",
                    com.tandem.api.ControlKind.TOGGLE,
                    Set.of(ControlAction.CLICK, ControlAction.SET_VALUE, ControlAction.SELECT),
                    true, false, metadata));
        }
        return List.copyOf(controls);
    }

    @Override
    public ControlResult invoke(MachineContext context, String controlId, ControlAction action,
                                Map<String, Object> arguments) {
        ControlResult guard = ServerGuard.verify(context);
        if (guard != null) {
            Audit.record(targetModId, context, controlId, String.valueOf(action), guard);
            return guard;
        }
        BlockEntity be = context.blockEntity(BlockEntity.class);
        if (be == null || !"ad_astra".equals(CapabilityControls.namespace(be))) {
            return ControlResult.fail(ControlCodes.UNSUPPORTED_CONTROL,
                    "Block entity is not a ad_astra block");
        }
        Map<String, Object> args = arguments == null ? Map.of() : arguments;
        ControlResult result;
        try {
            result = invokeTarget(be, controlId, action, args);
        } catch (RuntimeException error) {
            return Audit.error("AD_ASTRA_ERROR", targetModId, context, controlId,
                    String.valueOf(action), error);
        }
        Audit.record(targetModId, context, controlId, String.valueOf(action), result);
        return result;
    }

    private ControlResult invokeTarget(BlockEntity be, String controlId, ControlAction action,
                                       Map<String, Object> args) {
        if ((PREFIX + "lit").equals(controlId)) {
            if (!(be instanceof MachineBlockEntity machine)) {
                return ControlResult.fail(ControlCodes.UNSUPPORTED_CONTROL,
                        "This Ad Astra block has no lit flag");
            }
            Boolean desired = Values.desiredBoolean(args, machine.isLit());
            if (desired == null) {
                return ControlResult.fail(ControlCodes.INVALID_ARGS,
                        "Expected true/false for the lit flag");
            }
            machine.setLit(desired);
            be.setChanged();
            return ControlResult.ok("lit -> " + desired, Map.of("value", desired));
        }
        return CapabilityControls.invoke(PREFIX, be, controlId, action, args);
    }
}