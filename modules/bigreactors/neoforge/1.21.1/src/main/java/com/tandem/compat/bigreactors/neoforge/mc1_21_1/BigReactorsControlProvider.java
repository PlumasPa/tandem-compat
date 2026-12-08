package com.tandem.compat.bigreactors.neoforge.mc1_21_1;

import com.tandem.api.ControlAction;
import com.tandem.api.ControlCodes;
import com.tandem.api.ControlDescriptor;
import com.tandem.api.ControlKind;
import com.tandem.api.ControlResult;
import com.tandem.api.MachineContext;
import com.tandem.api.MachineControlProvider;
import it.zerono.mods.extremereactors.gamecontent.multiblock.energizer.MultiBlockEnergizer;
import it.zerono.mods.extremereactors.gamecontent.multiblock.energizer.part.AbstractEnergizerEntity;
import it.zerono.mods.extremereactors.gamecontent.multiblock.reactor.IReactorWriter;
import it.zerono.mods.extremereactors.gamecontent.multiblock.reactor.MultiblockReactor;
import it.zerono.mods.extremereactors.gamecontent.multiblock.reactor.OperationalMode;
import it.zerono.mods.extremereactors.gamecontent.multiblock.reactor.WasteEjectionSetting;
import it.zerono.mods.extremereactors.gamecontent.multiblock.reactor.part.AbstractReactorEntity;
import it.zerono.mods.extremereactors.gamecontent.multiblock.reactor.part.ReactorControlRodEntity;
import it.zerono.mods.extremereactors.gamecontent.multiblock.turbine.ITurbineWriter;
import it.zerono.mods.extremereactors.gamecontent.multiblock.turbine.MultiblockTurbine;
import it.zerono.mods.extremereactors.gamecontent.multiblock.turbine.VentSetting;
import it.zerono.mods.extremereactors.gamecontent.multiblock.turbine.part.AbstractTurbineEntity;
import it.zerono.mods.zerocore.base.multiblock.part.io.power.IPowerPort;
import it.zerono.mods.zerocore.lib.data.IoDirection;
import it.zerono.mods.zerocore.lib.data.WideAmount;
import it.zerono.mods.zerocore.lib.energy.EnergySystem;
import net.minecraft.world.level.block.entity.BlockEntity;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Optional;
import java.util.Set;

/**
 * Tandem controls for Extreme Reactors 2 (mod id {@code bigreactors}, NeoForge 1.21.1).
 *
 * <p>The adapter uses the public controller interfaces
 * {@link IReactorWriter}/{@link ITurbineWriter} and {@link MultiBlockEnergizer}, reached through
 * {@code IMultiblockPart#getMultiblockController()} on any reactor/turbine/energizer part. That
 * means a controller block, a casing, a control rod or a power tap can all be the AI's target and
 * still control the formed machine.</p>
 *
 * <p>Covered: reactor on/off, SCRAM, control-rod insertion (global and per rod), waste ejection
 * mode, fuel/waste ejection; turbine on/off, intake rate, vent mode, inductor, SCRAM; energizer
 * on/off and stored energy; power-port input/output direction. No NBT is written and no GUI
 * packet is forged.</p>
 */
final class BigReactorsControlProvider implements MachineControlProvider {
    private static final String PREFIX = "extremereactors.";
    private static final String REACTOR_STATUS = PREFIX + "reactor.status";
    private static final String REACTOR_ACTIVE = PREFIX + "reactor.active";
    private static final String REACTOR_CONTROL_RODS = PREFIX + "reactor.control_rods";
    private static final String REACTOR_CONTROL_ROD_PREFIX = PREFIX + "reactor.control_rod.";
    private static final String REACTOR_WASTE = PREFIX + "reactor.waste_ejection";
    private static final String REACTOR_EJECT_FUEL = PREFIX + "reactor.eject_fuel";
    private static final String REACTOR_EJECT_WASTE = PREFIX + "reactor.eject_waste";
    private static final String REACTOR_SCRAM = PREFIX + "reactor.scram";
    private static final String TURBINE_STATUS = PREFIX + "turbine.status";
    private static final String TURBINE_ACTIVE = PREFIX + "turbine.active";
    private static final String TURBINE_INTAKE = PREFIX + "turbine.intake_rate";
    private static final String TURBINE_VENT = PREFIX + "turbine.vent";
    private static final String TURBINE_INDUCTOR = PREFIX + "turbine.inductor";
    private static final String TURBINE_SCRAM = PREFIX + "turbine.scram";
    private static final String ENERGIZER_STATUS = PREFIX + "energizer.status";
    private static final String ENERGIZER_ACTIVE = PREFIX + "energizer.active";
    private static final String PORT_STATUS = PREFIX + "port.status";
    private static final String PORT_IO = PREFIX + "port.io_direction";

    private static final int MAX_CONTROL_ROD_CONTROLS = 32;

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

    BigReactorsControlProvider(String providerId, String targetModId, String adapterVersion,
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
        return blockEntity instanceof AbstractReactorEntity
                || blockEntity instanceof AbstractTurbineEntity
                || blockEntity instanceof AbstractEnergizerEntity
                || blockEntity instanceof IPowerPort;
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
            if (blockEntity instanceof AbstractReactorEntity reactorPart) {
                addReactorControls(controls, reactorPart.getMultiblockController().orElse(null));
            }
            if (blockEntity instanceof AbstractTurbineEntity turbinePart) {
                addTurbineControls(controls, turbinePart.getMultiblockController().orElse(null));
            }
            if (blockEntity instanceof AbstractEnergizerEntity energizerPart) {
                addEnergizerControls(controls, energizerPart.getMultiblockController().orElse(null));
            }
            if (blockEntity instanceof IPowerPort port) {
                addPortControls(controls, port);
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
            return Audit.error("BIGREACTORS_ERROR", targetModId, context, controlId,
                    String.valueOf(action), error);
        }
        Audit.record(targetModId, context, controlId, String.valueOf(action), result);
        return result;
    }

    private ControlResult dispatch(MachineContext context, String controlId, ControlAction action,
                                   Map<String, Object> args) {
        if (REACTOR_STATUS.equals(controlId) || TURBINE_STATUS.equals(controlId)
                || ENERGIZER_STATUS.equals(controlId) || PORT_STATUS.equals(controlId)) {
            return ControlResult.fail(ControlCodes.READ_ONLY,
                    "Extreme Reactors status indicator '" + controlId + "' is read-only");
        }
        if (REACTOR_ACTIVE.equals(controlId)) {
            return invokeReactorActive(context, args);
        }
        if (REACTOR_CONTROL_RODS.equals(controlId)) {
            return invokeReactorControlRods(context, action, args);
        }
        if (controlId.startsWith(REACTOR_CONTROL_ROD_PREFIX)) {
            return invokeReactorControlRod(context, controlId, action, args);
        }
        if (REACTOR_WASTE.equals(controlId)) {
            return invokeReactorWaste(context, args);
        }
        if (REACTOR_EJECT_FUEL.equals(controlId)) {
            return invokeReactorEject(context, true);
        }
        if (REACTOR_EJECT_WASTE.equals(controlId)) {
            return invokeReactorEject(context, false);
        }
        if (REACTOR_SCRAM.equals(controlId)) {
            return invokeReactorScram(context);
        }
        if (TURBINE_ACTIVE.equals(controlId)) {
            return invokeTurbineActive(context, args);
        }
        if (TURBINE_INTAKE.equals(controlId)) {
            return invokeTurbineIntake(context, action, args);
        }
        if (TURBINE_VENT.equals(controlId)) {
            return invokeTurbineVent(context, args);
        }
        if (TURBINE_INDUCTOR.equals(controlId)) {
            return invokeTurbineInductor(context, args);
        }
        if (TURBINE_SCRAM.equals(controlId)) {
            return invokeTurbineScram(context);
        }
        if (ENERGIZER_ACTIVE.equals(controlId)) {
            return invokeEnergizerActive(context, args);
        }
        if (PORT_IO.equals(controlId)) {
            return invokePortIo(context, args);
        }
        return ControlResult.fail(ControlCodes.UNSUPPORTED_CONTROL,
                "Unknown Extreme Reactors control '" + controlId + "'");
    }

    // ------------------------------------------------------------------ describe: reactor

    private static void addReactorControls(List<ControlDescriptor> controls,
                                           MultiblockReactor reactor) {
        Map<String, String> status = new LinkedHashMap<>();
        status.put("formed", Boolean.toString(reactor != null));
        if (reactor != null) {
            status.put("active", Boolean.toString(reactor.isMachineActive()));
            status.put("operational_mode", operationalModeName(reactor.getOperationalMode()));
            status.put("fuel", Integer.toString(reactor.getFuelAmount()));
            status.put("fuel_capacity", Integer.toString(reactor.getCapacity()));
            status.put("waste", Integer.toString(reactor.getWasteAmount()));
            status.put("fuel_fertility", Float.toString(reactor.getFuelFertility()));
            status.put("fuel_heat", Double.toString(reactor.getFuelHeatValue().getAsDouble()));
            status.put("reactor_heat", Double.toString(reactor.getReactorHeatValue().getAsDouble()));
            status.put("energy_percent",
                    Double.toString(reactor.getEnergyStoredPercentage() * 100.0D));
            status.put("coolant", Integer.toString(reactor.getCoolantAmount()));
            status.put("vapor", Integer.toString(reactor.getVaporAmount()));
            status.put("fuel_rods", Integer.toString(reactor.getFuelRodsCount()));
            status.put("control_rods", Integer.toString(reactor.getControlRodsCount()));
            status.put("waste_ejection", wasteName(reactor.getWasteEjectionMode()));
            status.put("control_rod_insertion", Integer.toString(averageInsertion(reactor)));
            status.put("fuel_type", Values.safe(reactor.getFuel()
                    .map(reactant -> reactant.getName()).orElse("")));
        }
        controls.add(indicator(REACTOR_STATUS, "Reactor status", status));

        Map<String, String> activeMetadata = new LinkedHashMap<>();
        activeMetadata.put("value", Boolean.toString(reactor != null && reactor.isMachineActive()));
        activeMetadata.put("options", "true,false");
        controls.add(new ControlDescriptor(REACTOR_ACTIVE, "Reactor active",
                ControlKind.TOGGLE, TOGGLE_ACTIONS, reactor != null, false, activeMetadata));

        int average = reactor == null ? 0 : averageInsertion(reactor);
        Map<String, String> rodMetadata = new LinkedHashMap<>();
        rodMetadata.put("value", Integer.toString(average));
        rodMetadata.put("min", "0");
        rodMetadata.put("max", "100");
        rodMetadata.put("unit", "%");
        controls.add(new ControlDescriptor(REACTOR_CONTROL_RODS, "All control rods",
                ControlKind.SLIDER, SLIDER_ACTIONS, reactor != null, false, rodMetadata));

        for (int index = 0; reactor != null && index < MAX_CONTROL_ROD_CONTROLS
                && index < reactor.getControlRodsCount(); index++) {
            Optional<ReactorControlRodEntity> rod = reactor.getControlRodByIndex(index);
            if (rod.isEmpty()) {
                continue;
            }
            ReactorControlRodEntity entity = rod.get();
            Map<String, String> metadata = new LinkedHashMap<>();
            metadata.put("value", Integer.toString(entity.getInsertionRatio()));
            metadata.put("min", "0");
            metadata.put("max", "100");
            metadata.put("unit", "%");
            metadata.put("index", Integer.toString(index));
            metadata.put("name", Values.safe(entity.getName()));
            controls.add(new ControlDescriptor(REACTOR_CONTROL_ROD_PREFIX + index,
                    "Control rod " + index, ControlKind.SLIDER, SLIDER_ACTIONS, true, false,
                    metadata));
        }

        Map<String, String> wasteMetadata = new LinkedHashMap<>();
        wasteMetadata.put("value", reactor == null ? "automatic"
                : wasteName(reactor.getWasteEjectionMode()));
        wasteMetadata.put("options", "automatic,manual");
        controls.add(new ControlDescriptor(REACTOR_WASTE, "Waste ejection mode",
                ControlKind.DROPDOWN, SELECT_ACTIONS, reactor != null, false, wasteMetadata));

        controls.add(new ControlDescriptor(REACTOR_EJECT_FUEL, "Eject fuel",
                ControlKind.BUTTON, Set.of(ControlAction.CLICK), reactor != null, true,
                Map.of("warning", "ejects reactor fuel into access ports")));
        controls.add(new ControlDescriptor(REACTOR_EJECT_WASTE, "Eject waste",
                ControlKind.BUTTON, Set.of(ControlAction.CLICK), reactor != null, true,
                Map.of("warning", "ejects reactor waste into access ports")));
        controls.add(new ControlDescriptor(REACTOR_SCRAM, "SCRAM reactor",
                ControlKind.BUTTON, Set.of(ControlAction.CLICK), reactor != null, false,
                Map.of("effect", "deactivate and insert all control rods")));
    }

    private static int averageInsertion(MultiblockReactor reactor) {
        int count = Math.min(reactor.getControlRodsCount(), MAX_CONTROL_ROD_CONTROLS);
        if (count <= 0) {
            return 0;
        }
        int sum = 0;
        int seen = 0;
        for (int index = 0; index < count; index++) {
            Optional<ReactorControlRodEntity> rod = reactor.getControlRodByIndex(index);
            if (rod.isPresent()) {
                sum += rod.get().getInsertionRatio();
                seen++;
            }
        }
        return seen == 0 ? 0 : Math.round((float) sum / seen);
    }

    // ------------------------------------------------------------------ describe: turbine

    private static void addTurbineControls(List<ControlDescriptor> controls,
                                           MultiblockTurbine turbine) {
        Map<String, String> status = new LinkedHashMap<>();
        status.put("formed", Boolean.toString(turbine != null));
        if (turbine != null) {
            status.put("active", Boolean.toString(turbine.isMachineActive()));
            status.put("rotor_speed", Float.toString(turbine.getRotorSpeed()));
            status.put("max_rotor_speed", Float.toString(turbine.getMaxRotorSpeed()));
            status.put("rotor_blades", Integer.toString(turbine.getRotorBladesCount()));
            status.put("rotor_mass", Integer.toString(turbine.getRotorMass()));
            status.put("efficiency",
                    Float.toString(turbine.getRotorEfficiencyLastTick() * 100.0F));
            status.put("energy", Double.toString(turbine.getEnergyGeneratedLastTick()));
            status.put("steam", Integer.toString(turbine.getVaporAmount()));
            status.put("steam_consumed", Integer.toString(turbine.getFluidConsumedLastTick()));
            status.put("coolant", Integer.toString(turbine.getCoolantAmount()));
            status.put("intake_rate", Integer.toString(turbine.getMaxIntakeRate()));
            status.put("intake_max", Integer.toString(turbine.getMaxIntakeRateHardLimit()));
            status.put("vent", ventName(turbine.getVentSetting()));
            status.put("inductor", Boolean.toString(turbine.isInductorEngaged()));
            status.put("energy_percent",
                    Double.toString(turbine.getEnergyStoredPercentage() * 100.0D));
        }
        controls.add(indicator(TURBINE_STATUS, "Turbine status", status));

        Map<String, String> activeMetadata = new LinkedHashMap<>();
        activeMetadata.put("value", Boolean.toString(turbine != null && turbine.isMachineActive()));
        activeMetadata.put("options", "true,false");
        controls.add(new ControlDescriptor(TURBINE_ACTIVE, "Turbine active",
                ControlKind.TOGGLE, TOGGLE_ACTIONS, turbine != null, false, activeMetadata));

        Map<String, String> intakeMetadata = new LinkedHashMap<>();
        intakeMetadata.put("value", Integer.toString(turbine == null ? 0 : turbine.getMaxIntakeRate()));
        intakeMetadata.put("min", "0");
        intakeMetadata.put("max", Integer.toString(turbine == null
                ? 0 : turbine.getMaxIntakeRateHardLimit()));
        intakeMetadata.put("unit", "mB/t");
        controls.add(new ControlDescriptor(TURBINE_INTAKE, "Turbine intake rate",
                ControlKind.SLIDER, SLIDER_ACTIONS, turbine != null, false, intakeMetadata));

        Map<String, String> ventMetadata = new LinkedHashMap<>();
        ventMetadata.put("value", turbine == null ? "VentOverflow"
                : ventName(turbine.getVentSetting()));
        ventMetadata.put("options", "VentOverflow,VentAll,DoNotVent");
        controls.add(new ControlDescriptor(TURBINE_VENT, "Turbine vent mode",
                ControlKind.DROPDOWN, SELECT_ACTIONS, turbine != null, false, ventMetadata));

        Map<String, String> inductorMetadata = new LinkedHashMap<>();
        inductorMetadata.put("value", Boolean.toString(turbine != null
                && turbine.isInductorEngaged()));
        inductorMetadata.put("options", "true,false");
        controls.add(new ControlDescriptor(TURBINE_INDUCTOR, "Turbine inductor",
                ControlKind.TOGGLE, TOGGLE_ACTIONS, turbine != null, false, inductorMetadata));

        controls.add(new ControlDescriptor(TURBINE_SCRAM, "SCRAM turbine",
                ControlKind.BUTTON, Set.of(ControlAction.CLICK), turbine != null, false,
                Map.of("effect", "deactivate the turbine")));
    }

    // ------------------------------------------------------------------ describe: energizer/port

    private static void addEnergizerControls(List<ControlDescriptor> controls,
                                             MultiBlockEnergizer energizer) {
        Map<String, String> status = new LinkedHashMap<>();
        status.put("formed", Boolean.toString(energizer != null));
        if (energizer != null) {
            status.put("active", Boolean.toString(energizer.isMachineActive()));
            status.put("energy", wide(energizer.getEnergyStored(EnergySystem.REFERENCE)));
            status.put("energy_capacity", wide(energizer.getCapacity(EnergySystem.REFERENCE)));
            status.put("energy_percent",
                    Double.toString(energizer.getEnergyStoredPercentage() * 100.0D));
            status.put("io_rate", wide(energizer.getEnergyIoRate(EnergySystem.REFERENCE)));
            status.put("inserted_last_tick",
                    wide(energizer.getEnergyInsertedLastTick(EnergySystem.REFERENCE)));
            status.put("extracted_last_tick",
                    wide(energizer.getEnergyExtractedLastTick(EnergySystem.REFERENCE)));
        }
        controls.add(indicator(ENERGIZER_STATUS, "Energizer status", status));

        Map<String, String> activeMetadata = new LinkedHashMap<>();
        activeMetadata.put("value", Boolean.toString(energizer != null
                && energizer.isMachineActive()));
        activeMetadata.put("options", "true,false");
        controls.add(new ControlDescriptor(ENERGIZER_ACTIVE, "Energizer active",
                ControlKind.TOGGLE, TOGGLE_ACTIONS, energizer != null, false, activeMetadata));
    }

    private static void addPortControls(List<ControlDescriptor> controls, IPowerPort port) {
        IoDirection direction = port.getIoDirection();
        Map<String, String> status = new LinkedHashMap<>();
        status.put("io_direction", direction == null ? "output"
                : direction.getSerializedName());
        try {
            status.put("max_transfer", wide(port.getMaxTransferRate()));
        } catch (RuntimeException ignored) {
            // A part that is not attached yet has no transfer rate; direction is still useful.
        }
        controls.add(indicator(PORT_STATUS, "Power port status", status));

        Map<String, String> ioMetadata = new LinkedHashMap<>();
        ioMetadata.put("value", direction == null ? "output" : direction.getSerializedName());
        ioMetadata.put("options", "input,output");
        controls.add(new ControlDescriptor(PORT_IO, "Power port direction",
                ControlKind.DROPDOWN, SELECT_ACTIONS, true, false, ioMetadata));
    }

    // ------------------------------------------------------------------ invoke: reactor

    private ControlResult invokeReactorActive(MachineContext context, Map<String, Object> args) {
        MultiblockReactor reactor = reactor(context);
        if (reactor == null) {
            return ControlResult.fail("BIGREACTORS_NOT_FORMED",
                    "Reactor multiblock is not formed");
        }
        Boolean desired = Values.desiredBoolean(args, reactor.isMachineActive());
        if (desired == null) {
            return ControlResult.fail(ControlCodes.INVALID_ARGS,
                    "Expected true/false for reactor active");
        }
        reactor.setMachineActive(desired);
        return ok(REACTOR_ACTIVE, "value", desired, "reactor active -> " + desired);
    }

    private ControlResult invokeReactorControlRods(MachineContext context, ControlAction action,
                                                   Map<String, Object> args) {
        MultiblockReactor reactor = reactor(context);
        if (reactor == null) {
            return ControlResult.fail("BIGREACTORS_NOT_FORMED",
                    "Reactor multiblock is not formed");
        }
        Integer requested = Values.intValue(args, "value", "insertion", "percent");
        int current = averageInsertion(reactor);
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
                    "An insertion percentage is required");
        }
        desired = Values.clamp(desired, 0, 100);
        reactor.setControlRodsInsertionRatio(desired);
        return ok(REACTOR_CONTROL_RODS, "value", desired,
                "all control rods -> " + desired + "%");
    }

    private ControlResult invokeReactorControlRod(MachineContext context, String controlId,
                                                  ControlAction action,
                                                  Map<String, Object> args) {
        MultiblockReactor reactor = reactor(context);
        if (reactor == null) {
            return ControlResult.fail("BIGREACTORS_NOT_FORMED",
                    "Reactor multiblock is not formed");
        }
        int index;
        try {
            index = Integer.parseInt(controlId.substring(REACTOR_CONTROL_ROD_PREFIX.length()));
        } catch (NumberFormatException error) {
            return ControlResult.fail(ControlCodes.INVALID_ARGS, "Malformed control rod index");
        }
        Optional<ReactorControlRodEntity> rod = reactor.getControlRodByIndex(index);
        if (rod.isEmpty()) {
            return ControlResult.fail("BIGREACTORS_NO_ROD",
                    "Control rod " + index + " does not exist");
        }
        ReactorControlRodEntity entity = rod.get();
        Integer requested = Values.intValue(args, "value", "insertion", "percent");
        int current = entity.getInsertionRatio();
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
                    "An insertion percentage is required");
        }
        desired = Values.clamp(desired, 0, 100);
        ReactorControlRodEntity.setInsertionRatio(entity, desired);
        Map<String, Object> data = new LinkedHashMap<>();
        data.put("control", controlId);
        data.put("index", index);
        data.put("value", desired);
        return ControlResult.ok("control rod " + index + " -> " + desired + "%", data);
    }

    private ControlResult invokeReactorWaste(MachineContext context, Map<String, Object> args) {
        MultiblockReactor reactor = reactor(context);
        if (reactor == null) {
            return ControlResult.fail("BIGREACTORS_NOT_FORMED",
                    "Reactor multiblock is not formed");
        }
        String text = Values.text(args, "value", "mode");
        WasteEjectionSetting setting = wasteByName(text);
        if (setting == null) {
            return ControlResult.fail(ControlCodes.INVALID_ARGS,
                    "Unknown waste ejection mode '" + text + "'");
        }
        reactor.setWasteEjectionMode(setting);
        return ok(REACTOR_WASTE, "value", wasteName(setting),
                "waste ejection -> " + wasteName(setting));
    }

    private ControlResult invokeReactorEject(MachineContext context, boolean fuel) {
        MultiblockReactor reactor = reactor(context);
        if (reactor == null) {
            return ControlResult.fail("BIGREACTORS_NOT_FORMED",
                    "Reactor multiblock is not formed");
        }
        if (fuel) {
            reactor.ejectFuel(false);
            return ok(REACTOR_EJECT_FUEL, "value", true, "reactor fuel ejected");
        }
        reactor.ejectWaste(false);
        return ok(REACTOR_EJECT_WASTE, "value", true, "reactor waste ejected");
    }

    private ControlResult invokeReactorScram(MachineContext context) {
        MultiblockReactor reactor = reactor(context);
        if (reactor == null) {
            return ControlResult.fail("BIGREACTORS_NOT_FORMED",
                    "Reactor multiblock is not formed");
        }
        reactor.setMachineActive(false);
        reactor.setControlRodsInsertionRatio(100);
        Map<String, Object> data = new LinkedHashMap<>();
        data.put("active", false);
        data.put("control_rods", 100);
        return ControlResult.ok("reactor SCRAM: inactive, control rods 100%", data);
    }

    // ------------------------------------------------------------------ invoke: turbine

    private ControlResult invokeTurbineActive(MachineContext context, Map<String, Object> args) {
        MultiblockTurbine turbine = turbine(context);
        if (turbine == null) {
            return ControlResult.fail("BIGREACTORS_NOT_FORMED",
                    "Turbine multiblock is not formed");
        }
        Boolean desired = Values.desiredBoolean(args, turbine.isMachineActive());
        if (desired == null) {
            return ControlResult.fail(ControlCodes.INVALID_ARGS,
                    "Expected true/false for turbine active");
        }
        turbine.setMachineActive(desired);
        return ok(TURBINE_ACTIVE, "value", desired, "turbine active -> " + desired);
    }

    private ControlResult invokeTurbineIntake(MachineContext context, ControlAction action,
                                              Map<String, Object> args) {
        MultiblockTurbine turbine = turbine(context);
        if (turbine == null) {
            return ControlResult.fail("BIGREACTORS_NOT_FORMED",
                    "Turbine multiblock is not formed");
        }
        int current = turbine.getMaxIntakeRate();
        int max = turbine.getMaxIntakeRateHardLimit();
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
                    "An intake rate is required");
        }
        desired = Values.clamp(desired, 0, max);
        turbine.setMaxIntakeRate(desired);
        Map<String, Object> data = new LinkedHashMap<>();
        data.put("control", TURBINE_INTAKE);
        data.put("value", desired);
        data.put("max", max);
        return ControlResult.ok("turbine intake -> " + desired + " mB/t", data);
    }

    private ControlResult invokeTurbineVent(MachineContext context, Map<String, Object> args) {
        MultiblockTurbine turbine = turbine(context);
        if (turbine == null) {
            return ControlResult.fail("BIGREACTORS_NOT_FORMED",
                    "Turbine multiblock is not formed");
        }
        String text = Values.text(args, "value", "mode", "vent");
        VentSetting setting = ventByName(text);
        if (setting == null) {
            return ControlResult.fail(ControlCodes.INVALID_ARGS,
                    "Unknown turbine vent mode '" + text + "'");
        }
        turbine.setVentSetting(setting);
        return ok(TURBINE_VENT, "value", ventName(setting),
                "turbine vent -> " + ventName(setting));
    }

    private ControlResult invokeTurbineInductor(MachineContext context,
                                                Map<String, Object> args) {
        MultiblockTurbine turbine = turbine(context);
        if (turbine == null) {
            return ControlResult.fail("BIGREACTORS_NOT_FORMED",
                    "Turbine multiblock is not formed");
        }
        Boolean desired = Values.desiredBoolean(args, turbine.isInductorEngaged());
        if (desired == null) {
            return ControlResult.fail(ControlCodes.INVALID_ARGS,
                    "Expected true/false for turbine inductor");
        }
        turbine.setInductorEngaged(desired);
        return ok(TURBINE_INDUCTOR, "value", desired, "turbine inductor -> " + desired);
    }

    private ControlResult invokeTurbineScram(MachineContext context) {
        MultiblockTurbine turbine = turbine(context);
        if (turbine == null) {
            return ControlResult.fail("BIGREACTORS_NOT_FORMED",
                    "Turbine multiblock is not formed");
        }
        turbine.setMachineActive(false);
        return ok(TURBINE_SCRAM, "active", false, "turbine SCRAM: inactive");
    }

    // ------------------------------------------------------------------ invoke: energizer/port

    private ControlResult invokeEnergizerActive(MachineContext context,
                                                Map<String, Object> args) {
        MultiBlockEnergizer energizer = energizer(context);
        if (energizer == null) {
            return ControlResult.fail("BIGREACTORS_NOT_FORMED",
                    "Energizer multiblock is not formed");
        }
        Boolean desired = Values.desiredBoolean(args, energizer.isMachineActive());
        if (desired == null) {
            return ControlResult.fail(ControlCodes.INVALID_ARGS,
                    "Expected true/false for energizer active");
        }
        energizer.setMachineActive(desired);
        return ok(ENERGIZER_ACTIVE, "value", desired, "energizer active -> " + desired);
    }

    private ControlResult invokePortIo(MachineContext context, Map<String, Object> args) {
        IPowerPort port = context.blockEntity(IPowerPort.class);
        if (port == null) {
            return ControlResult.fail("BIGREACTORS_NO_PORT",
                    "Block entity is not an Extreme Reactors power port");
        }
        String text = Values.text(args, "value", "mode", "direction");
        IoDirection direction = ioByName(text);
        if (direction == null) {
            return ControlResult.fail(ControlCodes.INVALID_ARGS,
                    "Unknown power-port direction '" + text + "'");
        }
        port.setIoDirection(direction);
        return ok(PORT_IO, "value", direction.getSerializedName(),
                "power port -> " + direction.getSerializedName());
    }

    // ------------------------------------------------------------------ helpers

    private static MultiblockReactor reactor(MachineContext context) {
        AbstractReactorEntity part = context.blockEntity(AbstractReactorEntity.class);
        return part == null ? null : part.getMultiblockController().orElse(null);
    }

    private static MultiblockTurbine turbine(MachineContext context) {
        AbstractTurbineEntity part = context.blockEntity(AbstractTurbineEntity.class);
        return part == null ? null : part.getMultiblockController().orElse(null);
    }

    private static MultiBlockEnergizer energizer(MachineContext context) {
        AbstractEnergizerEntity part = context.blockEntity(AbstractEnergizerEntity.class);
        return part == null ? null : part.getMultiblockController().orElse(null);
    }

    private static ControlDescriptor indicator(String id, String label,
                                               Map<String, String> metadata) {
        return new ControlDescriptor(id, label, ControlKind.INDICATOR, Set.of(), true, false,
                metadata);
    }

    private static ControlResult ok(String controlId, String key, Object value, String message) {
        Map<String, Object> data = new LinkedHashMap<>();
        data.put("control", controlId);
        data.put(key, value);
        return ControlResult.ok(message, data);
    }

    private static String wide(WideAmount amount) {
        return amount == null ? "0" : Long.toString(amount.longValue());
    }

    private static String operationalModeName(OperationalMode mode) {
        return mode == null ? "Passive" : mode.name();
    }

    private static String wasteName(WasteEjectionSetting setting) {
        return setting == null ? "automatic" : setting.name().toLowerCase(Locale.ROOT);
    }

    private static WasteEjectionSetting wasteByName(String text) {
        String value = Values.lower(text);
        return switch (value) {
            case "automatic", "auto", "on", "true" -> WasteEjectionSetting.Automatic;
            case "manual", "off", "false" -> WasteEjectionSetting.Manual;
            default -> null;
        };
    }

    private static String ventName(VentSetting setting) {
        return setting == null ? "VentOverflow" : setting.name();
    }

    private static VentSetting ventByName(String text) {
        String value = Values.lower(text);
        return switch (value) {
            case "ventoverflow", "overflow", "default" -> VentSetting.VentOverflow;
            case "ventall", "all" -> VentSetting.VentAll;
            case "donotvent", "none", "closed" -> VentSetting.DoNotVent;
            default -> null;
        };
    }

    private static IoDirection ioByName(String text) {
        String value = Values.lower(text);
        return switch (value) {
            case "input", "in", "receive" -> IoDirection.Input;
            case "output", "out", "extract" -> IoDirection.Output;
            default -> null;
        };
    }
}
