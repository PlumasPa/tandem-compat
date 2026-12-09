package com.tandem.compat.farmersdelight.forge.mc1_20_1;

import com.tandem.api.ControlAction;
import com.tandem.api.ControlCodes;
import com.tandem.api.ControlDescriptor;
import com.tandem.api.ControlResult;
import com.tandem.api.MachineContext;
import com.tandem.api.MachineControlProvider;
import net.minecraft.world.level.block.entity.BlockEntity;
import vectorwing.farmersdelight.common.block.entity.CookingPotBlockEntity;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * Tandem controls for Tandem Compat - Farmer's Delight on Forge 1.20.1.
 *
 * <p>Supports block entities registered under the {@code farmersdelight} namespace and exposes the
 * public Forge capability surface: energy, fluid tanks, and writable item slots. Item slot
 * writes go through {@link net.minecraftforge.items.IItemHandlerModifiable#setStackInSlot}
 * only; no NBT is written and no GUI is clicked.</p>
 */
final class FarmersdelightControlProvider implements MachineControlProvider {
    private static final String PREFIX = "farmersdelight.";

    private final String providerId;
    private final String targetModId;
    private final String adapterVersion;
    private final String compiledApiVersion;

    FarmersdelightControlProvider(String providerId, String targetModId, String adapterVersion,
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
        return be != null && "farmersdelight".equals(CapabilityControls.namespace(be));
    }

    @Override
    public List<ControlDescriptor> describe(MachineContext context) {
        if (context == null) {
            return List.of();
        }
        BlockEntity be = context.blockEntity(BlockEntity.class);
        if (be == null || !"farmersdelight".equals(CapabilityControls.namespace(be))) {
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
        if (be instanceof CookingPotBlockEntity pot) {
            Map<String, String> metadata = new LinkedHashMap<>();
            metadata.put("value", Boolean.toString(pot.isHeated()));
            controls.add(new ControlDescriptor(PREFIX + "heated", "Heated",
                    com.tandem.api.ControlKind.INDICATOR, java.util.Set.of(), true, false,
                    metadata));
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
        if (be == null || !"farmersdelight".equals(CapabilityControls.namespace(be))) {
            return ControlResult.fail(ControlCodes.UNSUPPORTED_CONTROL,
                    "Block entity is not a farmersdelight block");
        }
        Map<String, Object> args = arguments == null ? Map.of() : arguments;
        ControlResult result;
        try {
            result = invokeTarget(be, controlId, action, args);
        } catch (RuntimeException error) {
            return Audit.error("FARMERSDELIGHT_ERROR", targetModId, context, controlId,
                    String.valueOf(action), error);
        }
        Audit.record(targetModId, context, controlId, String.valueOf(action), result);
        return result;
    }

    private ControlResult invokeTarget(BlockEntity be, String controlId, ControlAction action,
                                       Map<String, Object> args) {
        return CapabilityControls.invoke(PREFIX, be, controlId, action, args);
    }
}