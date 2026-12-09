package com.tandem.compat.mekanismgenerators.forge.mc1_20_1;

import com.tandem.api.ControlAction;
import com.tandem.api.ControlCodes;
import com.tandem.api.ControlDescriptor;
import com.tandem.api.ControlKind;
import com.tandem.api.ControlResult;
import com.tandem.api.MachineContext;
import com.tandem.api.MachineControlProvider;
import mekanism.api.chemical.ChemicalStack;
import mekanism.api.chemical.IChemicalTank;
import mekanism.api.energy.IEnergyContainer;
import mekanism.api.fluid.IExtendedFluidTank;
import mekanism.common.capabilities.merged.MergedTank;
import mekanism.common.tile.TileEntityChemicalTank.GasMode;
import mekanism.generators.common.content.fission.FissionReactorMultiblockData;
import mekanism.generators.common.content.fusion.FusionReactorMultiblockData;
import mekanism.generators.common.content.turbine.TurbineMultiblockData;
import mekanism.generators.common.tile.TileEntityBioGenerator;
import mekanism.generators.common.tile.TileEntityGasGenerator;
import mekanism.generators.common.tile.TileEntityGenerator;
import mekanism.generators.common.tile.TileEntityHeatGenerator;
import mekanism.generators.common.tile.TileEntitySolarGenerator;
import mekanism.generators.common.tile.TileEntityWindGenerator;
import mekanism.generators.common.tile.fission.TileEntityFissionReactorCasing;
import mekanism.generators.common.tile.fission.TileEntityFissionReactorLogicAdapter;
import mekanism.generators.common.tile.fusion.TileEntityFusionReactorBlock;
import mekanism.generators.common.tile.fusion.TileEntityFusionReactorLogicAdapter;
import mekanism.generators.common.tile.turbine.TileEntityTurbineCasing;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraftforge.fluids.FluidStack;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;

/**
 * Tandem controls for Mekanism Generators 10.7.x (Forge 1.20.1).
 *
 * <p>Fission/fusion/turbine state is reached through public tile and multiblock APIs:
 * {@code TileEntityFissionReactorCasing#setReactorActive}, {@code setRateLimitFromPacket},
 * {@code TileEntityFusionReactorBlock#setInjectionRateFromPacket},
 * {@code FusionReactorMultiblockData#setBurning}, {@code TurbineMultiblockData#setDumpMode} and
 * the two public reactor logic-adapter enums. No NBT is written and no GUI packet is forged.</p>
 *
 * <p>Known public-API gaps (reported as {@code GUI_UNSUPPORTED} in the version matrix): fission
 * control-rod insertion and turbine vent/intake-rate setters have no public server API in
 * 10.7.17. The adapter never mutates those values through reflection or NBT.</p>
 */
final class MekanismGeneratorsControlProvider implements MachineControlProvider {
    private static final String PREFIX = "mekanismgenerators.";
    private static final String FUSION_STATUS = PREFIX + "fusion.status";
    private static final String FUSION_BURNING = PREFIX + "fusion.burning";
    private static final String FUSION_INJECTION = PREFIX + "fusion.injection_rate";
    private static final String FUSION_LOGIC = PREFIX + "fusion.logic_mode";
    private static final String FISSION_STATUS = PREFIX + "fission.status";
    private static final String FISSION_ACTIVE = PREFIX + "fission.active";
    private static final String FISSION_RATE_LIMIT = PREFIX + "fission.rate_limit";
    private static final String FISSION_LOGIC = PREFIX + "fission.logic_mode";
    private static final String TURBINE_STATUS = PREFIX + "turbine.status";
    private static final String TURBINE_DUMP_MODE = PREFIX + "turbine.dump_mode";
    private static final String GENERATOR_STATUS = PREFIX + "generator.status";

    private static final Set<ControlAction> TOGGLE_ACTIONS =
            Set.of(ControlAction.CLICK, ControlAction.SET_VALUE, ControlAction.SELECT);
    private static final Set<ControlAction> SELECT_ACTIONS =
            Set.of(ControlAction.SELECT, ControlAction.SET_VALUE);
    private static final Set<ControlAction> SLIDER_ACTIONS =
            Set.of(ControlAction.SET_VALUE, ControlAction.INCREMENT, ControlAction.DECREMENT);

    private final String providerId;
    private final String targetModId;
    private final String adapterVersion;
    private final String compiledApiVersion;

    MekanismGeneratorsControlProvider(String providerId, String targetModId, String adapterVersion,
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
        BlockEntity blockEntity = context.blockEntity(BlockEntity.class);
        return blockEntity instanceof TileEntityFusionReactorBlock
                || blockEntity instanceof TileEntityFissionReactorCasing
                || blockEntity instanceof TileEntityTurbineCasing
                || blockEntity instanceof TileEntityGenerator;
    }

    @Override
    public List<ControlDescriptor> describe(MachineContext context) {
        if (context == null) {
            return List.of();
        }
        try {
            BlockEntity blockEntity = context.blockEntity(BlockEntity.class);
            if (blockEntity == null) {
                return List.of();
            }
            List<ControlDescriptor> controls = new ArrayList<>();
            if (blockEntity instanceof TileEntityFusionReactorBlock fusionTile) {
                addFusionControls(controls, fusionTile.getMultiblock(), fusionTile);
                if (blockEntity instanceof TileEntityFusionReactorLogicAdapter adapter) {
                    addLogicControl(controls, FUSION_LOGIC, "Fusion logic mode",
                            adapter.getMode(), adapter.getModes());
                }
            } else if (blockEntity instanceof TileEntityFissionReactorCasing fissionTile) {
                addFissionControls(controls, fissionTile.getMultiblock(), fissionTile);
                if (blockEntity instanceof TileEntityFissionReactorLogicAdapter adapter) {
                    addLogicControl(controls, FISSION_LOGIC, "Fission logic mode",
                            adapter.getMode(), adapter.getModes());
                }
            } else if (blockEntity instanceof TileEntityTurbineCasing turbineTile) {
                addTurbineControls(controls, turbineTile.getMultiblock());
            } else if (blockEntity instanceof TileEntityGenerator generator) {
                addGeneratorStatus(controls, generator);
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
            return Audit.error("MEKANISMGENERATORS_ERROR", targetModId, context, controlId,
                    String.valueOf(action), error);
        }
        Audit.record(targetModId, context, controlId, String.valueOf(action), result);
        return result;
    }

    private ControlResult dispatch(MachineContext context, String controlId, ControlAction action,
                                   Map<String, Object> args) {
        if (FUSION_STATUS.equals(controlId) || FISSION_STATUS.equals(controlId)
                || TURBINE_STATUS.equals(controlId) || GENERATOR_STATUS.equals(controlId)) {
            return ControlResult.fail(ControlCodes.READ_ONLY,
                    "Mekanism Generators status indicator '" + controlId + "' is read-only");
        }
        if (FUSION_BURNING.equals(controlId)) {
            return invokeFusionBurning(context, args);
        }
        if (FUSION_INJECTION.equals(controlId)) {
            return invokeFusionInjection(context, action, args);
        }
        if (FUSION_LOGIC.equals(controlId) || FISSION_LOGIC.equals(controlId)) {
            return invokeLogicMode(context, controlId, args);
        }
        if (FISSION_ACTIVE.equals(controlId)) {
            return invokeFissionActive(context, args);
        }
        if (FISSION_RATE_LIMIT.equals(controlId)) {
            return invokeFissionRateLimit(context, action, args);
        }
        if (TURBINE_DUMP_MODE.equals(controlId)) {
            return invokeTurbineDumpMode(context, args);
        }
        return ControlResult.fail(ControlCodes.UNSUPPORTED_CONTROL,
                "Unknown Mekanism Generators control '" + controlId + "'");
    }

    // ------------------------------------------------------------------ describe

    private static void addFusionControls(List<ControlDescriptor> controls,
                                          FusionReactorMultiblockData data,
                                          TileEntityFusionReactorBlock tile) {
        boolean formed = data != null && data.isFormed();
        Map<String, String> status = new LinkedHashMap<>();
        status.put("formed", Boolean.toString(formed));
        if (formed) {
            status.put("burning", Boolean.toString(data.isBurning()));
            status.put("plasma_temperature", Double.toString(data.getPlasmaTemp()));
            status.put("case_temperature", Double.toString(data.getCaseTemp()));
            status.put("ignition_temperature", Double.toString(data.getIgnitionTemperature(false)));
            status.put("injection_rate", Integer.toString(data.getInjectionRate()));
            status.put("min_injection", Integer.toString(data.getMinInjectionRate(false)));
            status.put("max_injection", Integer.toString(FusionReactorMultiblockData.MAX_INJECTION));
            putChemical(status, "fuel", data.fuelTank);
            putChemical(status, "deuterium", data.deuteriumTank);
            putChemical(status, "tritium", data.tritiumTank);
            putChemical(status, "steam", data.steamTank);
            putFluid(status, "water", data.waterTank);
            putEnergy(status, data.energyContainer);
        }
        controls.add(indicator(FUSION_STATUS, "Fusion reactor status", status));

        Map<String, String> burnMetadata = new LinkedHashMap<>();
        burnMetadata.put("value", Boolean.toString(formed && data.isBurning()));
        burnMetadata.put("options", "true,false");
        burnMetadata.put("formed", Boolean.toString(formed));
        controls.add(new ControlDescriptor(FUSION_BURNING, "Fusion reactor burning",
                ControlKind.TOGGLE, TOGGLE_ACTIONS, formed, false, burnMetadata));

        int current = formed ? data.getInjectionRate() : 0;
        int min = formed ? Math.max(0, data.getMinInjectionRate(false)) : 0;
        int max = FusionReactorMultiblockData.MAX_INJECTION;
        Map<String, String> injectionMetadata = new LinkedHashMap<>();
        injectionMetadata.put("value", Integer.toString(current));
        injectionMetadata.put("min", Integer.toString(min));
        injectionMetadata.put("max", Integer.toString(max));
        injectionMetadata.put("unit", "mB/t");
        controls.add(new ControlDescriptor(FUSION_INJECTION, "Fusion injection rate",
                ControlKind.SLIDER, SLIDER_ACTIONS, formed, false, injectionMetadata));
    }

    private static void addFissionControls(List<ControlDescriptor> controls,
                                           FissionReactorMultiblockData data,
                                           TileEntityFissionReactorCasing tile) {
        boolean formed = data != null && data.isFormed();
        Map<String, String> status = new LinkedHashMap<>();
        status.put("formed", Boolean.toString(formed));
        if (formed) {
            status.put("active", Boolean.toString(data.isActive()));
            status.put("burning", Boolean.toString(data.isBurning()));
            status.put("force_disabled", Boolean.toString(data.isForceDisabled()));
            status.put("damage_percent", Long.toString(data.getDamagePercent()));
            status.put("boil_efficiency", Double.toString(data.getBoilEfficiency()));
            status.put("burn_rate", Double.toString(data.lastBurnRate));
            status.put("max_burn_rate", Long.toString(data.getMaxBurnRate()));
            status.put("rate_limit", Double.toString(data.rateLimit));
            status.put("fuel", Long.toString(data.fuelTank.getStored()));
            status.put("fuel_capacity", Long.toString(data.fuelTank.getCapacity()));
            status.put("waste", Long.toString(data.wasteTank.getStored()));
            status.put("heat", Double.toString(data.heatCapacitor.getTemperature()));
            putChemical(status, "gas_coolant", data.gasCoolantTank);
            putFluid(status, "fluid_coolant", data.fluidCoolantTank);
            putChemical(status, "heated_coolant", data.heatedCoolantTank);
        }
        controls.add(indicator(FISSION_STATUS, "Fission reactor status", status));

        Map<String, String> activeMetadata = new LinkedHashMap<>();
        activeMetadata.put("value", Boolean.toString(formed && data.isActive()));
        activeMetadata.put("options", "true,false");
        activeMetadata.put("formed", Boolean.toString(formed));
        controls.add(new ControlDescriptor(FISSION_ACTIVE, "Fission reactor active",
                ControlKind.TOGGLE, TOGGLE_ACTIONS, formed, false, activeMetadata));

        double currentRate = formed ? data.rateLimit : 0.0D;
        long maxRate = formed ? data.getMaxBurnRate() : 0L;
        Map<String, String> rateMetadata = new LinkedHashMap<>();
        rateMetadata.put("value", Double.toString(currentRate));
        rateMetadata.put("min", "0");
        rateMetadata.put("max", Long.toString(Math.max(0L, maxRate)));
        rateMetadata.put("unit", "mB/t");
        controls.add(new ControlDescriptor(FISSION_RATE_LIMIT, "Fission burn rate limit",
                ControlKind.SLIDER, SLIDER_ACTIONS, formed, false, rateMetadata));
    }

    private static void addTurbineControls(List<ControlDescriptor> controls,
                                           TurbineMultiblockData data) {
        boolean formed = data != null && data.isFormed();
        Map<String, String> status = new LinkedHashMap<>();
        status.put("formed", Boolean.toString(formed));
        if (formed) {
            status.put("dump_mode", gasModeName(data.dumpMode));
            status.put("production", Long.toString(data.getProductionRate().longValue()));
            status.put("max_production", Long.toString(data.getMaxProduction().longValue()));
            status.put("max_flow", Long.toString(data.getMaxFlowRate()));
            status.put("steam", Long.toString(data.gasTank.getStored()));
            status.put("steam_capacity", Long.toString(data.gasTank.getCapacity()));
            status.put("vent", Long.toString(data.ventTank.getFluidAmount()));
            status.put("vent_capacity", Integer.toString(data.ventTank.getCapacity()));
            status.put("blades", Integer.toString(data.blades));
            status.put("vents", Integer.toString(data.vents));
            status.put("coils", Integer.toString(data.coils));
            status.put("condensers", Integer.toString(data.condensers));
            status.put("energy", Long.toString(data.energyContainer.getEnergy().longValue()));
            status.put("energy_capacity",
                    Long.toString(data.energyContainer.getMaxEnergy().longValue()));
        }
        controls.add(indicator(TURBINE_STATUS, "Industrial turbine status", status));

        Map<String, String> modeMetadata = new LinkedHashMap<>();
        modeMetadata.put("value", formed ? gasModeName(data.dumpMode) : gasModeName(GasMode.IDLE));
        modeMetadata.put("options", gasModeOptions());
        controls.add(new ControlDescriptor(TURBINE_DUMP_MODE, "Turbine dump mode",
                ControlKind.DROPDOWN, SELECT_ACTIONS, formed, false, modeMetadata));
    }

    private static void addLogicControl(List<ControlDescriptor> controls, String controlId,
                                        String label, Enum<?> current, Enum<?>[] modes) {
        if (modes == null || modes.length == 0) {
            return;
        }
        Map<String, String> metadata = new LinkedHashMap<>();
        metadata.put("value", current == null ? "" : enumName(current));
        metadata.put("options", enumOptions(modes));
        controls.add(new ControlDescriptor(controlId, label, ControlKind.DROPDOWN,
                SELECT_ACTIONS, true, false, metadata));
    }

    private static void addGeneratorStatus(List<ControlDescriptor> controls,
                                           TileEntityGenerator generator) {
        Map<String, String> metadata = new LinkedHashMap<>();
        metadata.put("generator", generator.getClass().getSimpleName());
        metadata.put("max_output", Long.toString(generator.getMaxOutput().longValue()));
        if (generator.getEnergyContainer() != null) {
            metadata.put("energy",
                    Long.toString(generator.getEnergyContainer().getEnergy().longValue()));
            metadata.put("energy_capacity",
                    Long.toString(generator.getEnergyContainer().getMaxEnergy().longValue()));
        }
        if (generator instanceof TileEntityGasGenerator gas) {
            metadata.put("generation_rate", Long.toString(gas.getGenerationRate().longValue()));
            metadata.put("used", Double.toString(gas.getUsed()));
            metadata.put("max_burn_ticks", Integer.toString(gas.getMaxBurnTicks()));
            putChemical(metadata, "fuel", gas.fuelTank);
        } else if (generator instanceof TileEntityBioGenerator bio) {
            putFluid(metadata, "bio_fuel", bio.bioFuelTank);
        } else if (generator instanceof TileEntityHeatGenerator heat) {
            metadata.put("production_rate", Long.toString(heat.getProductionRate().longValue()));
            metadata.put("last_environment_loss", Double.toString(heat.getLastEnvironmentLoss()));
            putFluid(metadata, "lava", heat.lavaTank);
        } else if (generator instanceof TileEntitySolarGenerator solar) {
            metadata.put("production_rate", Long.toString(solar.getProductionRate().longValue()));
            metadata.put("can_see_sun", Boolean.toString(solar.canSeeSun()));
        } else if (generator instanceof TileEntityWindGenerator wind) {
            metadata.put("current_multiplier",
                    Double.toString(wind.getCurrentMultiplier().doubleValue()));
            metadata.put("angle", Double.toString(wind.getAngle()));
        }
        controls.add(indicator(GENERATOR_STATUS, "Generator status", metadata));
    }

    // ------------------------------------------------------------------ invoke

    private ControlResult invokeFusionBurning(MachineContext context, Map<String, Object> args) {
        TileEntityFusionReactorBlock tile = context.blockEntity(TileEntityFusionReactorBlock.class);
        if (tile == null) {
            return ControlResult.fail("MEKANISMGENERATORS_NO_FUSION",
                    "Block entity is not a fusion reactor");
        }
        FusionReactorMultiblockData data = tile.getMultiblock();
        if (data == null || !data.isFormed()) {
            return ControlResult.fail("MEKANISMGENERATORS_NOT_FORMED",
                    "Fusion reactor multiblock is not formed");
        }
        Boolean desired = Values.desiredBoolean(args, data.isBurning());
        if (desired == null) {
            return ControlResult.fail(ControlCodes.INVALID_ARGS,
                    "Expected true/false for fusion burning");
        }
        data.setBurning(desired);
        tile.setChanged();
        Map<String, Object> result = new LinkedHashMap<>();
        result.put("control", FUSION_BURNING);
        result.put("value", desired);
        return ControlResult.ok("fusion burning -> " + desired, result);
    }

    private ControlResult invokeFusionInjection(MachineContext context, ControlAction action,
                                                Map<String, Object> args) {
        TileEntityFusionReactorBlock tile = context.blockEntity(TileEntityFusionReactorBlock.class);
        if (tile == null) {
            return ControlResult.fail("MEKANISMGENERATORS_NO_FUSION",
                    "Block entity is not a fusion reactor");
        }
        FusionReactorMultiblockData data = tile.getMultiblock();
        if (data == null || !data.isFormed()) {
            return ControlResult.fail("MEKANISMGENERATORS_NOT_FORMED",
                    "Fusion reactor multiblock is not formed");
        }
        int current = data.getInjectionRate();
        int min = Math.max(0, data.getMinInjectionRate(false));
        int max = FusionReactorMultiblockData.MAX_INJECTION;
        Integer requested = Values.intValue(args, "value", "rate", "amount");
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
                    "An injection rate is required");
        }
        desired = Values.clamp(desired, min, max);
        tile.setInjectionRateFromPacket(desired);
        Map<String, Object> result = new LinkedHashMap<>();
        result.put("control", FUSION_INJECTION);
        result.put("value", desired);
        result.put("min", min);
        result.put("max", max);
        return ControlResult.ok("fusion injection rate -> " + desired, result);
    }

    private ControlResult invokeFissionActive(MachineContext context, Map<String, Object> args) {
        TileEntityFissionReactorCasing tile =
                context.blockEntity(TileEntityFissionReactorCasing.class);
        if (tile == null) {
            return ControlResult.fail("MEKANISMGENERATORS_NO_FISSION",
                    "Block entity is not a fission reactor");
        }
        FissionReactorMultiblockData data = tile.getMultiblock();
        if (data == null || !data.isFormed()) {
            return ControlResult.fail("MEKANISMGENERATORS_NOT_FORMED",
                    "Fission reactor multiblock is not formed");
        }
        Boolean desired = Values.desiredBoolean(args, data.isActive());
        if (desired == null) {
            return ControlResult.fail(ControlCodes.INVALID_ARGS,
                    "Expected true/false for fission reactor active");
        }
        tile.setReactorActive(desired);
        Map<String, Object> result = new LinkedHashMap<>();
        result.put("control", FISSION_ACTIVE);
        result.put("value", desired);
        return ControlResult.ok("fission reactor active -> " + desired, result);
    }

    private ControlResult invokeFissionRateLimit(MachineContext context, ControlAction action,
                                                 Map<String, Object> args) {
        TileEntityFissionReactorCasing tile =
                context.blockEntity(TileEntityFissionReactorCasing.class);
        if (tile == null) {
            return ControlResult.fail("MEKANISMGENERATORS_NO_FISSION",
                    "Block entity is not a fission reactor");
        }
        FissionReactorMultiblockData data = tile.getMultiblock();
        if (data == null || !data.isFormed()) {
            return ControlResult.fail("MEKANISMGENERATORS_NOT_FORMED",
                    "Fission reactor multiblock is not formed");
        }
        double current = data.rateLimit;
        double max = Math.max(0.0D, data.getMaxBurnRate());
        Double requested = Values.doubleValue(args, "value", "rate", "amount");
        double step = Values.doubleValue(args, "step") == null
                ? 1.0D : Values.doubleValue(args, "step");
        double desired;
        if (requested != null) {
            desired = requested;
        } else if (action == ControlAction.INCREMENT) {
            desired = current + Math.max(1.0D, step);
        } else if (action == ControlAction.DECREMENT) {
            desired = current - Math.max(1.0D, step);
        } else {
            return ControlResult.fail(ControlCodes.INVALID_ARGS,
                    "A burn rate limit is required");
        }
        desired = Values.clamp(desired, 0.0D, max);
        tile.setRateLimitFromPacket(desired);
        Map<String, Object> result = new LinkedHashMap<>();
        result.put("control", FISSION_RATE_LIMIT);
        result.put("value", desired);
        result.put("max", max);
        return ControlResult.ok("fission burn rate limit -> " + desired, result);
    }

    private ControlResult invokeTurbineDumpMode(MachineContext context,
                                                Map<String, Object> args) {
        TileEntityTurbineCasing tile = context.blockEntity(TileEntityTurbineCasing.class);
        if (tile == null) {
            return ControlResult.fail("MEKANISMGENERATORS_NO_TURBINE",
                    "Block entity is not an industrial turbine");
        }
        TurbineMultiblockData data = tile.getMultiblock();
        if (data == null || !data.isFormed()) {
            return ControlResult.fail("MEKANISMGENERATORS_NOT_FORMED",
                    "Turbine multiblock is not formed");
        }
        String text = Values.text(args, "value", "mode", "dump_mode");
        GasMode mode = gasModeByName(text);
        if (mode == null) {
            return ControlResult.fail(ControlCodes.INVALID_ARGS,
                    "Unknown turbine dump mode '" + text + "'");
        }
        data.setDumpMode(mode);
        tile.setChanged();
        Map<String, Object> result = new LinkedHashMap<>();
        result.put("control", TURBINE_DUMP_MODE);
        result.put("value", gasModeName(mode));
        return ControlResult.ok("turbine dump mode -> " + gasModeName(mode), result);
    }

    private ControlResult invokeLogicMode(MachineContext context, String controlId,
                                          Map<String, Object> args) {
        BlockEntity blockEntity = context.blockEntity(BlockEntity.class);
        String text = Values.text(args, "value", "mode", "logic");
        if (text == null || text.isBlank()) {
            return ControlResult.fail(ControlCodes.INVALID_ARGS,
                    "A logic mode value is required");
        }
        if (blockEntity instanceof TileEntityFusionReactorLogicAdapter adapter) {
            var mode = enumByName(adapter.getModes(), text);
            if (mode == null) {
                return ControlResult.fail(ControlCodes.INVALID_ARGS,
                        "Unknown fusion logic mode '" + text + "'");
            }
            adapter.setLogicTypeFromPacket(mode);
            Map<String, Object> result = new LinkedHashMap<>();
            result.put("control", controlId);
            result.put("value", enumName(mode));
            return ControlResult.ok("fusion logic mode -> " + enumName(mode), result);
        }
        if (blockEntity instanceof TileEntityFissionReactorLogicAdapter adapter) {
            var mode = enumByName(adapter.getModes(), text);
            if (mode == null) {
                return ControlResult.fail(ControlCodes.INVALID_ARGS,
                        "Unknown fission logic mode '" + text + "'");
            }
            adapter.setLogicTypeFromPacket(mode);
            Map<String, Object> result = new LinkedHashMap<>();
            result.put("control", controlId);
            result.put("value", enumName(mode));
            return ControlResult.ok("fission logic mode -> " + enumName(mode), result);
        }
        return ControlResult.fail("MEKANISMGENERATORS_NO_LOGIC_ADAPTER",
                "Block entity is not a reactor logic adapter");
    }

    // ------------------------------------------------------------------ helpers

    private static ControlDescriptor indicator(String id, String label,
                                               Map<String, String> metadata) {
        return new ControlDescriptor(id, label, ControlKind.INDICATOR,
                Set.of(ControlAction.CLICK, ControlAction.SET_VALUE), true, false, metadata);
    }

    private static void putEnergy(Map<String, String> metadata, IEnergyContainer container) {
        if (container == null) {
            return;
        }
        metadata.put("energy", Long.toString(container.getEnergy().longValue()));
        metadata.put("energy_capacity", Long.toString(container.getMaxEnergy().longValue()));
    }

    private static void putChemical(Map<String, String> metadata, String prefix,
                                    IChemicalTank tank) {
        if (tank == null) {
            return;
        }
        metadata.put(prefix, Long.toString(tank.getStored()));
        metadata.put(prefix + "_capacity", Long.toString(tank.getCapacity()));
        ChemicalStack stack = tank.getStack();
        if (stack != null && !stack.isEmpty()) {
            metadata.put(prefix + "_type", stack.getTranslationKey());
        }
    }

    private static void putFluid(Map<String, String> metadata, String prefix,
                                 IExtendedFluidTank tank) {
        if (tank == null) {
            return;
        }
        metadata.put(prefix, Integer.toString(tank.getFluidAmount()));
        metadata.put(prefix + "_capacity", Integer.toString(tank.getCapacity()));
        FluidStack fluid = tank.getFluid();
        if (fluid != null && !fluid.isEmpty()) {
            metadata.put(prefix + "_type", net.minecraft.core.registries.BuiltInRegistries.FLUID
                    .getKey(fluid.getFluid()).toString());
        }
    }

    private static void putMergedTank(Map<String, String> metadata, String prefix,
                                     MergedTank tank) {
        if (tank == null) {
            return;
        }
        putFluid(metadata, prefix, tank.getFluidTank());
    }

    private static String gasModeName(GasMode mode) {
        if (mode == null) {
            return "idle";
        }
        return switch (mode) {
            case IDLE -> "idle";
            case DUMPING_EXCESS -> "dumping_excess";
            case DUMPING -> "dumping";
        };
    }

    private static String gasModeOptions() {
        return "idle,dumping_excess,dumping";
    }

    private static GasMode gasModeByName(String text) {
        String value = Values.lower(text);
        return switch (value) {
            case "idle", "none" -> GasMode.IDLE;
            case "dumping_excess", "excess", "dump_excess" -> GasMode.DUMPING_EXCESS;
            case "dumping", "dump", "dump_all" -> GasMode.DUMPING;
            default -> null;
        };
    }

    private static String enumName(Enum<?> value) {
        if (value == null) {
            return "";
        }
        try {
            return value instanceof net.minecraft.util.StringRepresentable representable
                    ? representable.getSerializedName()
                    : value.name().toLowerCase(Locale.ROOT);
        } catch (RuntimeException ignored) {
            return value.name().toLowerCase(Locale.ROOT);
        }
    }

    private static String enumOptions(Enum<?>[] values) {
        StringBuilder options = new StringBuilder();
        for (Enum<?> value : values) {
            if (options.length() > 0) {
                options.append(',');
            }
            options.append(enumName(value));
        }
        return options.toString();
    }

    private static <E extends Enum<E>> E enumByName(E[] values, String text) {
        String wanted = Values.lower(text);
        for (E value : values) {
            if (enumName(value).equalsIgnoreCase(wanted)
                    || value.name().equalsIgnoreCase(wanted)) {
                return value;
            }
        }
        return null;
    }
}
