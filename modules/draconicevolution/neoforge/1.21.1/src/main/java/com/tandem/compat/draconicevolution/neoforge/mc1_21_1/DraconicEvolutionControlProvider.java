package com.tandem.compat.draconicevolution.neoforge.mc1_21_1;

import com.brandon3055.draconicevolution.blocks.energynet.tileentity.TileCrystalBase;
import com.brandon3055.draconicevolution.blocks.energynet.tileentity.TileCrystalDirectIO;
import com.brandon3055.draconicevolution.blocks.energynet.tileentity.TileCrystalWirelessIO;
import com.brandon3055.draconicevolution.blocks.machines.EnergyPylon;
import com.brandon3055.draconicevolution.blocks.reactor.tileentity.TileReactorComponent;
import com.brandon3055.draconicevolution.blocks.reactor.tileentity.TileReactorCore;
import com.brandon3055.draconicevolution.blocks.tileentity.TileEnergyCore;
import com.brandon3055.draconicevolution.blocks.tileentity.TileEnergyPylon;
import com.brandon3055.draconicevolution.blocks.tileentity.TileEnergyTransfuser;
import com.brandon3055.draconicevolution.blocks.tileentity.TileGenerator;
import com.tandem.api.ControlAction;
import com.tandem.api.ControlCodes;
import com.tandem.api.ControlDescriptor;
import com.tandem.api.ControlKind;
import com.tandem.api.ControlResult;
import com.tandem.api.MachineContext;
import com.tandem.api.MachineControlProvider;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.level.block.entity.BlockEntity;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;

/**
 * Tandem controls for the energy portion of Draconic Evolution 3.1.x
 * (NeoForge 1.21.1).
 *
 * <p>The adapter uses the public tile APIs and Brandon's Core managed data fields:
 * {@code TileEnergyCore#toggleActivation/deactivateCore},
 * {@code TileReactorCore#chargeReactor/activateReactor/shutdownReactor/toggleFailSafe},
 * {@code TileEnergyPylon#ioMode/direction}, {@code TileEnergyTransfuser#ioModes/balancedMode},
 * {@code TileGenerator#mode} and {@code TileCrystalDirectIO#outputMode} /
 * {@code TileCrystalWirelessIO#inputMode}. No NBT is written and no packet is forged.</p>
 *
 * <p>Energy core tier/branding controls, reactor fuel injection and crystal link creation are
 * not exposed: the public API has no server-side setter for them.</p>
 */
final class DraconicEvolutionControlProvider implements MachineControlProvider {
    private static final String PREFIX = "draconicevolution.";
    private static final String CORE_STATUS = PREFIX + "energy_core.status";
    private static final String CORE_ACTIVE = PREFIX + "energy_core.active";
    private static final String REACTOR_STATUS = PREFIX + "reactor.status";
    private static final String REACTOR_CHARGE = PREFIX + "reactor.charge";
    private static final String REACTOR_ACTIVATE = PREFIX + "reactor.activate";
    private static final String REACTOR_SHUTDOWN = PREFIX + "reactor.shutdown";
    private static final String REACTOR_FAILSAFE = PREFIX + "reactor.failsafe";
    private static final String COMPONENT_STATUS = PREFIX + "reactor.component.status";
    private static final String COMPONENT_RS_MODE = PREFIX + "reactor.component.rs_mode";
    private static final String PYLON_STATUS = PREFIX + "energy_pylon.status";
    private static final String PYLON_IO_MODE = PREFIX + "energy_pylon.io_mode";
    private static final String PYLON_DIRECTION = PREFIX + "energy_pylon.direction";
    private static final String TRANSFUSER_STATUS = PREFIX + "energy_transfuser.status";
    private static final String TRANSFUSER_BALANCED = PREFIX + "energy_transfuser.balanced";
    private static final String TRANSFUSER_IO_PREFIX = PREFIX + "energy_transfuser.io.";
    private static final String GENERATOR_STATUS = PREFIX + "generator.status";
    private static final String GENERATOR_MODE = PREFIX + "generator.mode";
    private static final String CRYSTAL_STATUS = PREFIX + "crystal.status";
    private static final String CRYSTAL_IO_MODE = PREFIX + "crystal.io_mode";

    private static final Direction[] TRANSFUSER_SIDES = {
            Direction.NORTH, Direction.EAST, Direction.SOUTH, Direction.WEST
    };

    private static final Set<ControlAction> TOGGLE_ACTIONS =
            Set.of(ControlAction.CLICK, ControlAction.SET_VALUE, ControlAction.SELECT);
    private static final Set<ControlAction> SELECT_ACTIONS =
            Set.of(ControlAction.SELECT, ControlAction.SET_VALUE);

    private final String providerId;
    private final String targetModId;
    private final String adapterVersion;
    private final String compiledApiVersion;

    DraconicEvolutionControlProvider(String providerId, String targetModId, String adapterVersion,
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
        return blockEntity instanceof TileEnergyCore
                || blockEntity instanceof TileReactorCore
                || blockEntity instanceof TileReactorComponent
                || blockEntity instanceof TileEnergyPylon
                || blockEntity instanceof TileEnergyTransfuser
                || blockEntity instanceof TileGenerator
                || blockEntity instanceof TileCrystalBase;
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
            if (blockEntity instanceof TileEnergyCore core) {
                addEnergyCoreControls(controls, core);
            }
            if (blockEntity instanceof TileReactorCore reactor) {
                addReactorControls(controls, reactor);
            }
            if (blockEntity instanceof TileReactorComponent component) {
                addReactorComponentControls(controls, component);
            }
            if (blockEntity instanceof TileEnergyPylon pylon) {
                addPylonControls(controls, pylon);
            }
            if (blockEntity instanceof TileEnergyTransfuser transfuser) {
                addTransfuserControls(controls, transfuser);
            }
            if (blockEntity instanceof TileGenerator generator) {
                addGeneratorControls(controls, generator);
            }
            if (blockEntity instanceof TileCrystalBase crystal) {
                addCrystalControls(controls, crystal);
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
            return Audit.error("DRACONICEVOLUTION_ERROR", targetModId, context, controlId,
                    String.valueOf(action), error);
        }
        Audit.record(targetModId, context, controlId, String.valueOf(action), result);
        return result;
    }

    private ControlResult dispatch(MachineContext context, String controlId, ControlAction action,
                                   Map<String, Object> args) {
        if (CORE_STATUS.equals(controlId) || REACTOR_STATUS.equals(controlId)
                || COMPONENT_STATUS.equals(controlId) || PYLON_STATUS.equals(controlId)
                || TRANSFUSER_STATUS.equals(controlId) || GENERATOR_STATUS.equals(controlId)
                || CRYSTAL_STATUS.equals(controlId)) {
            return ControlResult.fail(ControlCodes.READ_ONLY,
                    "Draconic Evolution status indicator '" + controlId + "' is read-only");
        }
        if (CORE_ACTIVE.equals(controlId)) {
            return invokeCoreActive(context, args);
        }
        if (REACTOR_CHARGE.equals(controlId)) {
            return invokeReactorCharge(context);
        }
        if (REACTOR_ACTIVATE.equals(controlId)) {
            return invokeReactorActivate(context);
        }
        if (REACTOR_SHUTDOWN.equals(controlId)) {
            return invokeReactorShutdown(context);
        }
        if (REACTOR_FAILSAFE.equals(controlId)) {
            return invokeReactorFailsafe(context, args);
        }
        if (COMPONENT_RS_MODE.equals(controlId)) {
            return invokeComponentRsMode(context, args);
        }
        if (PYLON_IO_MODE.equals(controlId)) {
            return invokePylonIoMode(context, args);
        }
        if (PYLON_DIRECTION.equals(controlId)) {
            return invokePylonDirection(context, args);
        }
        if (TRANSFUSER_BALANCED.equals(controlId)) {
            return invokeTransfuserBalanced(context, args);
        }
        if (controlId.startsWith(TRANSFUSER_IO_PREFIX)) {
            return invokeTransfuserIo(context, controlId, args);
        }
        if (GENERATOR_MODE.equals(controlId)) {
            return invokeGeneratorMode(context, args);
        }
        if (CRYSTAL_IO_MODE.equals(controlId)) {
            return invokeCrystalIoMode(context, args);
        }
        return ControlResult.fail(ControlCodes.UNSUPPORTED_CONTROL,
                "Unknown Draconic Evolution control '" + controlId + "'");
    }

    // ------------------------------------------------------------------ describe

    private static void addEnergyCoreControls(List<ControlDescriptor> controls,
                                              TileEnergyCore core) {
        Map<String, String> status = new LinkedHashMap<>();
        status.put("tier", Integer.toString(core.tier.get()));
        status.put("active", Boolean.toString(core.active.get()));
        status.put("structure_valid", Boolean.toString(core.isStructureValid()));
        status.put("core_valid", Boolean.toString(core.coreValid.get()));
        status.put("stabilizers_valid", Boolean.toString(core.stabilizersValid.get()));
        status.put("fill_percent", Float.toString(core.fillPercent.get()));
        if (core.energy != null) {
            status.put("energy", Long.toString(core.energy.getOPStored()));
            status.put("energy_capacity", Long.toString(core.energy.getMaxOPStored()));
        }
        status.put("energy_target", Values.safe(core.energyTarget.get()));
        controls.add(indicator(CORE_STATUS, "Energy core status", status));

        Map<String, String> metadata = new LinkedHashMap<>();
        metadata.put("value", Boolean.toString(core.active.get()));
        metadata.put("options", "true,false");
        metadata.put("structure_valid", Boolean.toString(core.isStructureValid()));
        controls.add(new ControlDescriptor(CORE_ACTIVE, "Energy core active",
                ControlKind.TOGGLE, TOGGLE_ACTIONS, core.isStructureValid(), false, metadata));
    }

    private static void addReactorControls(List<ControlDescriptor> controls,
                                           TileReactorCore reactor) {
        Map<String, String> status = new LinkedHashMap<>();
        status.put("state", reactor.reactorState.get() == null ? "INVALID"
                : reactor.reactorState.get().name());
        status.put("structure_valid", Boolean.toString(reactor.structureValid.get()));
        status.put("structure_error", Values.safe(reactor.structureError.get()));
        status.put("reactable_fuel", Double.toString(reactor.reactableFuel.get()));
        status.put("converted_fuel", Double.toString(reactor.convertedFuel.get()));
        status.put("temperature", Double.toString(reactor.temperature.get()));
        status.put("shield_charge", Double.toString(reactor.shieldCharge.get()));
        status.put("max_shield_charge", Double.toString(reactor.maxShieldCharge.get()));
        status.put("saturation", Long.toString(reactor.saturation.get()));
        status.put("max_saturation", Long.toString(reactor.maxSaturation.get()));
        status.put("generation_rate", Double.toString(reactor.generationRate.get()));
        status.put("field_drain", Integer.toString(reactor.fieldDrain.get()));
        status.put("fuel_use_rate", Double.toString(reactor.fuelUseRate.get()));
        status.put("explosion_countdown", Integer.toString(reactor.explosionCountdown.get()));
        status.put("fail_safe", Boolean.toString(reactor.failSafeMode.get()));
        controls.add(indicator(REACTOR_STATUS, "Reactor status", status));

        controls.add(new ControlDescriptor(REACTOR_CHARGE, "Charge reactor",
                ControlKind.BUTTON, Set.of(ControlAction.CLICK), reactor.canCharge(), false,
                Map.of("effect", "start reactor charge-up")));
        controls.add(new ControlDescriptor(REACTOR_ACTIVATE, "Activate reactor",
                ControlKind.BUTTON, Set.of(ControlAction.CLICK), reactor.canActivate(), false,
                Map.of("effect", "ignite the reactor")));
        controls.add(new ControlDescriptor(REACTOR_SHUTDOWN, "Shutdown reactor",
                ControlKind.BUTTON, Set.of(ControlAction.CLICK), reactor.canStop(), false,
                Map.of("effect", "shut the reactor down")));

        Map<String, String> meta = new LinkedHashMap<>();
        meta.put("value", Boolean.toString(reactor.failSafeMode.get()));
        meta.put("options", "true,false");
        controls.add(new ControlDescriptor(REACTOR_FAILSAFE, "Reactor fail-safe",
                ControlKind.TOGGLE, TOGGLE_ACTIONS, true, false, meta));
    }

    private static void addReactorComponentControls(List<ControlDescriptor> controls,
                                                    TileReactorComponent component) {
        Map<String, String> status = new LinkedHashMap<>();
        status.put("bound", Boolean.toString(component.isBound.get()));
        status.put("core_present", Boolean.toString(component.tryGetCore() != null));
        status.put("rs_power", Integer.toString(component.rsPower.get()));
        status.put("failure_imminent", Boolean.toString(component.coreFalureIminent));
        status.put("facing", component.facing.get() == null ? ""
                : component.facing.get().getName());
        controls.add(indicator(COMPONENT_STATUS, "Reactor component status", status));

        Map<String, String> meta = new LinkedHashMap<>();
        meta.put("value", component.rsMode.get() == null ? "" : component.rsMode.get().name());
        meta.put("options", enumOptions(TileReactorComponent.RSMode.values()));
        controls.add(new ControlDescriptor(COMPONENT_RS_MODE, "Component redstone mode",
                ControlKind.DROPDOWN, SELECT_ACTIONS, true, false, meta));
    }

    private static void addPylonControls(List<ControlDescriptor> controls,
                                         TileEnergyPylon pylon) {
        BlockPos core = pylon.getCore() == null ? null : pylon.getCore().getBlockPos();
        Map<String, String> status = new LinkedHashMap<>();
        status.put("structure_valid", Boolean.toString(pylon.structureValid.get()));
        status.put("core_present", Boolean.toString(core != null));
        status.put("core_pos", core == null ? "" : core.getX() + "," + core.getY() + "," + core.getZ());
        status.put("io_mode", pylon.ioMode.get() == null ? "OUTPUT" : pylon.ioMode.get().name());
        status.put("direction", pylon.direction.get() == null ? "" : pylon.direction.get().getName());
        controls.add(indicator(PYLON_STATUS, "Energy pylon status", status));

        Map<String, String> io = new LinkedHashMap<>();
        io.put("value", pylon.ioMode.get() == null ? "OUTPUT" : pylon.ioMode.get().name());
        io.put("options", "OUTPUT,INPUT");
        controls.add(new ControlDescriptor(PYLON_IO_MODE, "Energy pylon IO mode",
                ControlKind.DROPDOWN, SELECT_ACTIONS, true, false, io));

        Map<String, String> direction = new LinkedHashMap<>();
        direction.put("value", pylon.direction.get() == null ? ""
                : pylon.direction.get().getName());
        direction.put("options", "down,up,north,south,west,east");
        controls.add(new ControlDescriptor(PYLON_DIRECTION, "Energy pylon direction",
                ControlKind.DROPDOWN, SELECT_ACTIONS, true, false, direction));
    }

    private static void addTransfuserControls(List<ControlDescriptor> controls,
                                              TileEnergyTransfuser transfuser) {
        Map<String, String> status = new LinkedHashMap<>();
        if (transfuser.opStorage != null) {
            status.put("energy", Long.toString(transfuser.opStorage.getOPStored()));
            status.put("energy_capacity",
                    Long.toString(transfuser.opStorage.getMaxOPStored()));
        }
        status.put("balanced", Boolean.toString(transfuser.balancedMode.get()));
        controls.add(indicator(TRANSFUSER_STATUS, "Energy transfuser status", status));

        Map<String, String> balanced = new LinkedHashMap<>();
        balanced.put("value", Boolean.toString(transfuser.balancedMode.get()));
        balanced.put("options", "true,false");
        controls.add(new ControlDescriptor(TRANSFUSER_BALANCED, "Transfuser balanced mode",
                ControlKind.TOGGLE, TOGGLE_ACTIONS, true, false, balanced));

        for (int index = 0; index < TRANSFUSER_SIDES.length; index++) {
            if (transfuser.ioModes == null || index >= transfuser.ioModes.length) {
                break;
            }
            Direction side = TRANSFUSER_SIDES[index];
            var mode = transfuser.ioModes[index].get();
            Map<String, String> meta = new LinkedHashMap<>();
            meta.put("value", mode == null ? "disabled" : mode.name().toLowerCase(Locale.ROOT));
            meta.put("options", "charge,discharge,buffer,disabled");
            meta.put("side", side.getName());
            meta.put("index", Integer.toString(index));
            controls.add(new ControlDescriptor(TRANSFUSER_IO_PREFIX + side.getName(),
                    "Transfuser IO " + side.getName(), ControlKind.DROPDOWN, SELECT_ACTIONS,
                    true, false, meta));
        }
    }

    private static void addGeneratorControls(List<ControlDescriptor> controls,
                                             TileGenerator generator) {
        Map<String, String> status = new LinkedHashMap<>();
        status.put("mode", generator.mode.get() == null ? "NORMAL"
                : generator.mode.get().name());
        status.put("active", Boolean.toString(generator.active.get()));
        status.put("fuel_value", Integer.toString(generator.fuelValue.get()));
        status.put("fuel_remaining", Integer.toString(generator.fuelRemaining.get()));
        status.put("production_rate", Integer.toString(generator.productionRate.get()));
        if (generator.opStorage != null) {
            status.put("energy", Long.toString(generator.opStorage.getOPStored()));
            status.put("energy_capacity",
                    Long.toString(generator.opStorage.getMaxOPStored()));
        }
        controls.add(indicator(GENERATOR_STATUS, "Generator status", status));

        Map<String, String> meta = new LinkedHashMap<>();
        meta.put("value", generator.mode.get() == null ? "NORMAL"
                : generator.mode.get().name());
        meta.put("options", enumOptions(TileGenerator.Mode.values()));
        controls.add(new ControlDescriptor(GENERATOR_MODE, "Generator mode",
                ControlKind.DROPDOWN, SELECT_ACTIONS, true, false, meta));
    }

    private static void addCrystalControls(List<ControlDescriptor> controls,
                                           TileCrystalBase crystal) {
        List<BlockPos> links = crystal.getLinks();
        Map<String, String> status = new LinkedHashMap<>();
        status.put("crystal_type", crystal.getCrystalType() == null ? ""
                : crystal.getCrystalType().name());
        status.put("tier", Integer.toString(crystal.getTier()));
        status.put("energy", Long.toString(crystal.getEnergyStored()));
        status.put("energy_capacity", Long.toString(crystal.getMaxEnergyStored()));
        status.put("links", Integer.toString(links == null ? 0 : links.size()));
        controls.add(indicator(CRYSTAL_STATUS, "Energy crystal status", status));

        if (crystal instanceof TileCrystalDirectIO direct) {
            Map<String, String> meta = new LinkedHashMap<>();
            meta.put("value", Boolean.toString(direct.outputMode.get()));
            meta.put("options", "true,false");
            meta.put("meaning", "true=output, false=input");
            controls.add(new ControlDescriptor(CRYSTAL_IO_MODE, "Crystal output mode",
                    ControlKind.TOGGLE, TOGGLE_ACTIONS, true, false, meta));
        } else if (crystal instanceof TileCrystalWirelessIO wireless) {
            Map<String, String> meta = new LinkedHashMap<>();
            meta.put("value", Boolean.toString(wireless.inputMode.get()));
            meta.put("options", "true,false");
            meta.put("meaning", "true=input, false=output");
            controls.add(new ControlDescriptor(CRYSTAL_IO_MODE, "Crystal input mode",
                    ControlKind.TOGGLE, TOGGLE_ACTIONS, true, false, meta));
        }
    }

    // ------------------------------------------------------------------ invoke

    private ControlResult invokeCoreActive(MachineContext context, Map<String, Object> args) {
        TileEnergyCore core = context.blockEntity(TileEnergyCore.class);
        if (core == null) {
            return ControlResult.fail("DRACONICEVOLUTION_NO_CORE",
                    "Block entity is not an energy core");
        }
        boolean current = core.active.get();
        Boolean desired = Values.desiredBoolean(args, current);
        if (desired == null) {
            return ControlResult.fail(ControlCodes.INVALID_ARGS,
                    "Expected true/false for energy core active");
        }
        if (desired == current) {
            return ok(CORE_ACTIVE, "value", desired, "energy core already " + desired);
        }
        if (desired && !core.isStructureValid()) {
            return ControlResult.fail("DRACONICEVOLUTION_STRUCTURE_INVALID",
                    "Energy core structure is not valid");
        }
        if (desired) {
            core.toggleActivation();
        } else {
            core.deactivateCore();
        }
        return ok(CORE_ACTIVE, "value", desired, "energy core active -> " + desired);
    }

    private ControlResult invokeReactorCharge(MachineContext context) {
        TileReactorCore reactor = context.blockEntity(TileReactorCore.class);
        if (reactor == null) {
            return ControlResult.fail("DRACONICEVOLUTION_NO_REACTOR",
                    "Block entity is not a reactor core");
        }
        if (!reactor.canCharge()) {
            return ControlResult.fail("DRACONICEVOLUTION_CANNOT_CHARGE",
                    "Reactor cannot charge in its current state");
        }
        reactor.chargeReactor();
        return ok(REACTOR_CHARGE, "state", "charging", "reactor charging");
    }

    private ControlResult invokeReactorActivate(MachineContext context) {
        TileReactorCore reactor = context.blockEntity(TileReactorCore.class);
        if (reactor == null) {
            return ControlResult.fail("DRACONICEVOLUTION_NO_REACTOR",
                    "Block entity is not a reactor core");
        }
        if (!reactor.canActivate()) {
            return ControlResult.fail("DRACONICEVOLUTION_CANNOT_ACTIVATE",
                    "Reactor cannot activate in its current state");
        }
        reactor.activateReactor();
        return ok(REACTOR_ACTIVATE, "state", "running", "reactor activated");
    }

    private ControlResult invokeReactorShutdown(MachineContext context) {
        TileReactorCore reactor = context.blockEntity(TileReactorCore.class);
        if (reactor == null) {
            return ControlResult.fail("DRACONICEVOLUTION_NO_REACTOR",
                    "Block entity is not a reactor core");
        }
        if (!reactor.canStop()) {
            return ControlResult.fail("DRACONICEVOLUTION_CANNOT_STOP",
                    "Reactor cannot stop in its current state");
        }
        reactor.shutdownReactor();
        return ok(REACTOR_SHUTDOWN, "state", "stopping", "reactor shutdown");
    }

    private ControlResult invokeReactorFailsafe(MachineContext context,
                                                Map<String, Object> args) {
        TileReactorCore reactor = context.blockEntity(TileReactorCore.class);
        if (reactor == null) {
            return ControlResult.fail("DRACONICEVOLUTION_NO_REACTOR",
                    "Block entity is not a reactor core");
        }
        Boolean desired = Values.desiredBoolean(args, reactor.failSafeMode.get());
        if (desired == null) {
            return ControlResult.fail(ControlCodes.INVALID_ARGS,
                    "Expected true/false for reactor fail-safe");
        }
        reactor.failSafeMode.set(desired);
        reactor.setChanged();
        return ok(REACTOR_FAILSAFE, "value", desired, "reactor fail-safe -> " + desired);
    }

    private ControlResult invokeComponentRsMode(MachineContext context,
                                                Map<String, Object> args) {
        TileReactorComponent component = context.blockEntity(TileReactorComponent.class);
        if (component == null) {
            return ControlResult.fail("DRACONICEVOLUTION_NO_COMPONENT",
                    "Block entity is not a reactor component");
        }
        String text = Values.text(args, "value", "mode");
        TileReactorComponent.RSMode mode = enumByName(TileReactorComponent.RSMode.values(), text);
        if (mode == null) {
            return ControlResult.fail(ControlCodes.INVALID_ARGS,
                    "Unknown redstone mode '" + text + "'");
        }
        ServerPlayer player = ServerGuard.player(context);
        if (player != null) {
            component.setRSMode(player, mode);
        } else {
            component.rsMode.set(mode);
            component.setChanged();
        }
        return ok(COMPONENT_RS_MODE, "value", mode.name(),
                "reactor component redstone -> " + mode.name());
    }

    private ControlResult invokePylonIoMode(MachineContext context, Map<String, Object> args) {
        TileEnergyPylon pylon = context.blockEntity(TileEnergyPylon.class);
        if (pylon == null) {
            return ControlResult.fail("DRACONICEVOLUTION_NO_PYLON",
                    "Block entity is not an energy pylon");
        }
        String text = Values.text(args, "value", "mode");
        EnergyPylon.Mode mode = ioModeByName(text);
        if (mode == null) {
            return ControlResult.fail(ControlCodes.INVALID_ARGS,
                    "Unknown energy pylon IO mode '" + text + "'");
        }
        pylon.ioMode.set(mode);
        pylon.setChanged();
        return ok(PYLON_IO_MODE, "value", mode.name(), "energy pylon -> " + mode.name());
    }

    private ControlResult invokePylonDirection(MachineContext context,
                                               Map<String, Object> args) {
        TileEnergyPylon pylon = context.blockEntity(TileEnergyPylon.class);
        if (pylon == null) {
            return ControlResult.fail("DRACONICEVOLUTION_NO_PYLON",
                    "Block entity is not an energy pylon");
        }
        String text = Values.text(args, "value", "direction");
        Direction direction = Direction.byName(text);
        if (direction == null) {
            return ControlResult.fail(ControlCodes.INVALID_ARGS,
                    "Unknown energy pylon direction '" + text + "'");
        }
        pylon.direction.set(direction);
        pylon.setChanged();
        return ok(PYLON_DIRECTION, "value", direction.getName(),
                "energy pylon direction -> " + direction.getName());
    }

    private ControlResult invokeTransfuserBalanced(MachineContext context,
                                                   Map<String, Object> args) {
        TileEnergyTransfuser transfuser = context.blockEntity(TileEnergyTransfuser.class);
        if (transfuser == null) {
            return ControlResult.fail("DRACONICEVOLUTION_NO_TRANSFUSER",
                    "Block entity is not an energy transfuser");
        }
        Boolean desired = Values.desiredBoolean(args, transfuser.balancedMode.get());
        if (desired == null) {
            return ControlResult.fail(ControlCodes.INVALID_ARGS,
                    "Expected true/false for transfuser balanced mode");
        }
        transfuser.balancedMode.set(desired);
        transfuser.setChanged();
        return ok(TRANSFUSER_BALANCED, "value", desired,
                "transfuser balanced -> " + desired);
    }

    private ControlResult invokeTransfuserIo(MachineContext context, String controlId,
                                             Map<String, Object> args) {
        TileEnergyTransfuser transfuser = context.blockEntity(TileEnergyTransfuser.class);
        if (transfuser == null) {
            return ControlResult.fail("DRACONICEVOLUTION_NO_TRANSFUSER",
                    "Block entity is not an energy transfuser");
        }
        String sideName = controlId.substring(TRANSFUSER_IO_PREFIX.length());
        Direction side = Direction.byName(sideName);
        int index = -1;
        for (int i = 0; i < TRANSFUSER_SIDES.length; i++) {
            if (TRANSFUSER_SIDES[i] == side) {
                index = i;
                break;
            }
        }
        if (index < 0 || transfuser.ioModes == null || index >= transfuser.ioModes.length) {
            return ControlResult.fail(ControlCodes.INVALID_ARGS,
                    "Unknown transfuser side '" + sideName + "'");
        }
        String text = Values.text(args, "value", "mode");
        TileEnergyTransfuser.ItemIOMode mode = itemIoByName(text);
        if (mode == null) {
            return ControlResult.fail(ControlCodes.INVALID_ARGS,
                    "Unknown transfuser IO mode '" + text + "'");
        }
        transfuser.ioModes[index].set(mode);
        transfuser.setChanged();
        return ok(TRANSFUSER_IO_PREFIX + sideName, "value", mode.name().toLowerCase(Locale.ROOT),
                "transfuser " + sideName + " -> " + mode.name().toLowerCase(Locale.ROOT));
    }

    private ControlResult invokeGeneratorMode(MachineContext context,
                                              Map<String, Object> args) {
        TileGenerator generator = context.blockEntity(TileGenerator.class);
        if (generator == null) {
            return ControlResult.fail("DRACONICEVOLUTION_NO_GENERATOR",
                    "Block entity is not a Draconic Evolution generator");
        }
        String text = Values.text(args, "value", "mode");
        TileGenerator.Mode mode = enumByName(TileGenerator.Mode.values(), text);
        if (mode == null) {
            return ControlResult.fail(ControlCodes.INVALID_ARGS,
                    "Unknown generator mode '" + text + "'");
        }
        generator.mode.set(mode);
        generator.setChanged();
        return ok(GENERATOR_MODE, "value", mode.name(), "generator mode -> " + mode.name());
    }

    private ControlResult invokeCrystalIoMode(MachineContext context,
                                              Map<String, Object> args) {
        BlockEntity blockEntity = context.blockEntity(BlockEntity.class);
        if (blockEntity instanceof TileCrystalDirectIO direct) {
            Boolean value = args == null ? null : Values.desiredBoolean(args, direct.outputMode.get());
            if (value == null) {
                return ControlResult.fail(ControlCodes.INVALID_ARGS,
                        "Expected true/false for crystal output mode");
            }
            direct.outputMode.set(value);
            direct.setChanged();
            return ok(CRYSTAL_IO_MODE, "value", value, "crystal output -> " + value);
        }
        if (blockEntity instanceof TileCrystalWirelessIO wireless) {
            Boolean value = args == null ? null : Values.desiredBoolean(args, wireless.inputMode.get());
            if (value == null) {
                return ControlResult.fail(ControlCodes.INVALID_ARGS,
                        "Expected true/false for crystal input mode");
            }
            wireless.inputMode.set(value);
            wireless.setChanged();
            return ok(CRYSTAL_IO_MODE, "value", value, "crystal input -> " + value);
        }
        return ControlResult.fail("DRACONICEVOLUTION_NO_CRYSTAL_IO",
                "Block entity is not a direct/wireless energy crystal");
    }

    // ------------------------------------------------------------------ helpers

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

    private static String enumOptions(Enum<?>[] values) {
        StringBuilder options = new StringBuilder();
        for (Enum<?> value : values) {
            if (options.length() > 0) {
                options.append(',');
            }
            options.append(value.name());
        }
        return options.toString();
    }

    private static <E extends Enum<E>> E enumByName(E[] values, String text) {
        String wanted = Values.lower(text);
        if (wanted.isEmpty()) {
            return null;
        }
        for (E value : values) {
            if (value.name().equalsIgnoreCase(wanted)
                    || value.name().toLowerCase(Locale.ROOT).equals(wanted)) {
                return value;
            }
        }
        return null;
    }

    private static EnergyPylon.Mode ioModeByName(String text) {
        String value = Values.lower(text);
        return switch (value) {
            case "input", "in", "receive" -> EnergyPylon.Mode.INPUT;
            case "output", "out", "extract" -> EnergyPylon.Mode.OUTPUT;
            default -> null;
        };
    }

    private static TileEnergyTransfuser.ItemIOMode itemIoByName(String text) {
        String value = Values.lower(text);
        return switch (value) {
            case "charge", "charging" -> TileEnergyTransfuser.ItemIOMode.CHARGE;
            case "discharge", "discharging" -> TileEnergyTransfuser.ItemIOMode.DISCHARGE;
            case "buffer", "both" -> TileEnergyTransfuser.ItemIOMode.BUFFER;
            case "disabled", "off", "none" -> TileEnergyTransfuser.ItemIOMode.DISABLED;
            default -> null;
        };
    }
}
