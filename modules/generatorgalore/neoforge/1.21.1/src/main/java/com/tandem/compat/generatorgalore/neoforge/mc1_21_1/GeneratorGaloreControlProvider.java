package com.tandem.compat.generatorgalore.neoforge.mc1_21_1;

import com.tandem.api.ControlAction;
import com.tandem.api.ControlCodes;
import com.tandem.api.ControlDescriptor;
import com.tandem.api.ControlKind;
import com.tandem.api.ControlResult;
import com.tandem.api.MachineContext;
import com.tandem.api.MachineControlProvider;
import cy.jdkdigital.generatorgalore.common.block.entity.GeneratorBlockEntity;
import net.minecraft.core.registries.BuiltInRegistries;
import net.neoforged.neoforge.fluids.FluidStack;

import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;

/**
 * Tandem status adapter for Generator Galore 1.21.1 (NeoForge 1.21.1).
 *
 * <p>Generator Galore 1.6.3 exposes generator energy, burn time and fuel tank state publicly,
 * but no server-side method to toggle the generator or change its fuel. The adapter therefore
 * exposes read-only indicators only. Fuel insertion and the item charge slot remain
 * {@code GUI_UNSUPPORTED}; the adapter never writes NBT or forges a menu packet.</p>
 */
final class GeneratorGaloreControlProvider implements MachineControlProvider {
    private static final String PREFIX = "generatorgalore.";
    private static final String STATUS = PREFIX + "status";
    private static final String BURNING = PREFIX + "burning";
    private static final String FUEL = PREFIX + "fuel";

    private final String providerId;
    private final String targetModId;
    private final String adapterVersion;
    private final String compiledApiVersion;

    GeneratorGaloreControlProvider(String providerId, String targetModId, String adapterVersion,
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
        return context != null && context.blockEntity(GeneratorBlockEntity.class) != null;
    }

    @Override
    public List<ControlDescriptor> describe(MachineContext context) {
        if (context == null) {
            return List.of();
        }
        try {
            GeneratorBlockEntity generator = context.blockEntity(GeneratorBlockEntity.class);
            if (generator == null) {
                return List.of();
            }
            Map<String, String> metadata = new LinkedHashMap<>();
            metadata.put("generator", generator.generator.getId().toString());
            metadata.put("fuel_type", generator.generator.getFuelType() == null ? ""
                    : generator.generator.getFuelType().name());
            metadata.put("energy", Integer.toString(generator.energyHandler.getEnergyStored()));
            metadata.put("energy_capacity",
                    Integer.toString(generator.energyHandler.getMaxEnergyStored()));
            metadata.put("generation_rate", Double.toString(generator.getGenerationRate()));
            metadata.put("consumption_rate",
                    Double.toString(generator.generator.getConsumptionRate()));
            metadata.put("lit", Boolean.toString(generator.isLit()));
            metadata.put("lit_time", Integer.toString(generator.litTime));
            metadata.put("lit_duration", Integer.toString(generator.litDuration));
            metadata.put("transfer_rate", Double.toString(generator.generator.getTransferRate()));
            metadata.put("buffer_capacity", Integer.toString(generator.generator.getBufferCapacity()));

            Map<String, String> burning = new LinkedHashMap<>();
            burning.put("value", Boolean.toString(generator.isLit()));
            burning.put("lit_time", Integer.toString(generator.litTime));
            burning.put("lit_duration", Integer.toString(generator.litDuration));

            Map<String, String> fuel = new LinkedHashMap<>();
            FluidStack fluid = generator.fluidInventory.getFluid();
            fuel.put("fluid_amount", Integer.toString(generator.fluidInventory.getFluidAmount()));
            fuel.put("fluid_capacity", Integer.toString(generator.fluidInventory.getCapacity()));
            if (fluid != null && !fluid.isEmpty()) {
                fuel.put("fluid", BuiltInRegistries.FLUID.getKey(fluid.getFluid()).toString());
            }

            return List.of(
                    new ControlDescriptor(STATUS, "Generator status", ControlKind.INDICATOR,
                            Set.of(), true, false, metadata),
                    new ControlDescriptor(BURNING, "Generator burning", ControlKind.INDICATOR,
                            Set.of(), true, false, burning),
                    new ControlDescriptor(FUEL, "Generator fluid fuel", ControlKind.INDICATOR,
                            Set.of(), true, false, fuel));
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
        ControlResult result = ControlResult.fail(ControlCodes.READ_ONLY,
                "Generator Galore 1.6.3 exposes no public generator control; '"
                        + controlId + "' is read-only (GUI_UNSUPPORTED)");
        Audit.record(targetModId, context, controlId, String.valueOf(action), result);
        return result;
    }
}
