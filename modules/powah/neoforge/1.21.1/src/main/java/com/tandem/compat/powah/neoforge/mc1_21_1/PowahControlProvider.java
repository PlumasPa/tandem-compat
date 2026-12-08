package com.tandem.compat.powah.neoforge.mc1_21_1;

import com.tandem.api.ControlAction;
import com.tandem.api.ControlCodes;
import com.tandem.api.ControlDescriptor;
import com.tandem.api.ControlKind;
import com.tandem.api.ControlResult;
import com.tandem.api.MachineContext;
import com.tandem.api.MachineControlProvider;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.neoforged.neoforge.fluids.FluidStack;
import owmii.powah.block.Tier;
import owmii.powah.block.cable.CableTile;
import owmii.powah.block.ender.AbstractEnderTile;
import owmii.powah.block.furnator.FurnatorTile;
import owmii.powah.block.magmator.MagmatorTile;
import owmii.powah.block.reactor.ReactorPartTile;
import owmii.powah.block.reactor.ReactorTile;
import owmii.powah.lib.block.AbstractEnergyProvider;
import owmii.powah.lib.block.AbstractEnergyStorage;
import owmii.powah.lib.logistics.Redstone;
import owmii.powah.lib.logistics.Transfer;
import owmii.powah.lib.logistics.energy.Energy;
import owmii.powah.lib.logistics.energy.SideConfig;
import owmii.powah.util.Ticker;
import owmii.powah.util.math.RangedInt;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;

/**
 * Tandem controls for Powah 6.2.x energy machines (NeoForge 1.21.1).
 *
 * <p>Only public server-side tile APIs are used: {@link AbstractEnergyStorage#getEnergy()},
 * {@link AbstractEnergyStorage#getSideConfig()}, {@link AbstractEnergyStorage#getRedstoneMode()}
 * and {@link ReactorTile#setGenModeOn(boolean)}. No NBT is written, no GUI packet is forged and no
 * client screen is clicked.</p>
 *
 * <p>Control ids describe intent:</p>
 * <ul>
 *   <li>{@code powah.energy.stored} &mdash; read-only stored/capacity/percent/transfer;</li>
 *   <li>{@code powah.side.<side>} &mdash; per-face transfer mode
 *       ({@code none/input/output/both}), which is how Powah cells charge and discharge;</li>
 *   <li>{@code powah.redstone} &mdash; redstone policy ({@code ignore/on/off});</li>
 *   <li>{@code powah.generator.status} &mdash; read-only generation/burn state;</li>
 *   <li>{@code powah.reactor.gen_mode} &mdash; reactor auto-throttle generation mode;</li>
 *   <li>{@code powah.reactor.*} &mdash; read-only built/running/fuel/coolant/temperature/production
 *       state;</li>
 *   <li>{@code powah.ender.channel} &mdash; ender cell/gate channel.</li>
 * </ul>
 */
final class PowahControlProvider implements MachineControlProvider {
    private static final String PREFIX = "powah.";
    private static final String SIDE_PREFIX = PREFIX + "side.";
    private static final String ENERGY_STORED = PREFIX + "energy.stored";
    private static final String REDSTONE = PREFIX + "redstone";
    private static final String GENERATOR_STATUS = PREFIX + "generator.status";
    private static final String REACTOR_GEN_MODE = PREFIX + "reactor.gen_mode";
    private static final String REACTOR_RUNNING = PREFIX + "reactor.running";
    private static final String REACTOR_BUILT = PREFIX + "reactor.built";
    private static final String REACTOR_FUEL = PREFIX + "reactor.fuel";
    private static final String REACTOR_COOLANT = PREFIX + "reactor.coolant";
    private static final String REACTOR_TEMPERATURE = PREFIX + "reactor.temperature";
    private static final String REACTOR_PRODUCTION = PREFIX + "reactor.production";
    private static final String ENDER_CHANNEL = PREFIX + "ender.channel";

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

    PowahControlProvider(String providerId, String targetModId, String adapterVersion,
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
        return (blockEntity instanceof AbstractEnergyStorage<?, ?> storage
                && !(storage instanceof CableTile))
                || blockEntity instanceof ReactorPartTile;
    }

    @Override
    public List<ControlDescriptor> describe(MachineContext context) {
        if (context == null) {
            return List.of();
        }
        try {
            ReactorTile reactor = reactor(context);
            AbstractEnergyStorage<?, ?> storage = storage(context);
            if (storage == null && reactor != null) {
                storage = reactor;
            }
            if (storage == null && reactor == null) {
                return List.of();
            }
            List<ControlDescriptor> controls = new ArrayList<>();
            if (storage != null) {
                addEnergyControls(controls, storage);
            }
            if (storage instanceof AbstractEnergyProvider<?> provider) {
                addGeneratorControls(controls, provider);
            }
            if (storage instanceof AbstractEnderTile<?> ender) {
                addEnderControls(controls, ender);
            }
            if (reactor != null) {
                addReactorControls(controls, reactor);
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
            return Audit.error("POWAH_ERROR", targetModId, context, controlId,
                    String.valueOf(action), error);
        }
        Audit.record(targetModId, context, controlId, String.valueOf(action), result);
        return result;
    }

    private ControlResult dispatch(MachineContext context, String controlId, ControlAction action,
                                   Map<String, Object> args) {
        if (ENERGY_STORED.equals(controlId) || GENERATOR_STATUS.equals(controlId)
                || REACTOR_RUNNING.equals(controlId) || REACTOR_BUILT.equals(controlId)
                || REACTOR_FUEL.equals(controlId) || REACTOR_COOLANT.equals(controlId)
                || REACTOR_TEMPERATURE.equals(controlId) || REACTOR_PRODUCTION.equals(controlId)) {
            return ControlResult.fail(ControlCodes.READ_ONLY,
                    "Powah status indicator '" + controlId + "' is read-only");
        }
        if (controlId.startsWith(SIDE_PREFIX)) {
            return invokeSide(context, controlId, args);
        }
        if (REDSTONE.equals(controlId)) {
            return invokeRedstone(context, args);
        }
        if (REACTOR_GEN_MODE.equals(controlId)) {
            return invokeReactorGenMode(context, args);
        }
        if (ENDER_CHANNEL.equals(controlId)) {
            return invokeEnderChannel(context, action, args);
        }
        return ControlResult.fail(ControlCodes.UNSUPPORTED_CONTROL,
                "Unknown Powah control '" + controlId + "'");
    }

    // ------------------------------------------------------------------ describe

    private static void addEnergyControls(List<ControlDescriptor> controls,
                                          AbstractEnergyStorage<?, ?> storage) {
        Energy energy = storage.getEnergy();
        if (energy != null) {
            Map<String, String> metadata = new LinkedHashMap<>();
            metadata.put("value", Long.toString(energy.getStored()));
            metadata.put("stored", Long.toString(energy.getStored()));
            metadata.put("capacity", Long.toString(energy.getCapacity()));
            metadata.put("percent", Long.toString(energy.getPercent()));
            metadata.put("transfer", energy.getTransfer() + " FE/t");
            Tier tier = storage.getVariant();
            if (tier != null) {
                metadata.put("tier", tier.name().toLowerCase());
            }
            controls.add(new ControlDescriptor(ENERGY_STORED, "Stored energy",
                    ControlKind.INDICATOR, Set.of(), true, false, metadata));
        }

        SideConfig sideConfig = storage.getSideConfig();
        if (sideConfig != null) {
            for (Direction side : Direction.values()) {
                Transfer current = sideConfig.getType(side);
                Map<String, String> metadata = new LinkedHashMap<>();
                metadata.put("value", transferName(current));
                metadata.put("options", "none,input,output,both");
                metadata.put("side", side.getName());
                controls.add(new ControlDescriptor(SIDE_PREFIX + side.getName(),
                        "Energy IO " + side.getName(), ControlKind.DROPDOWN,
                        SELECT_ACTIONS, true, false, metadata));
            }
        }

        Map<String, String> redstoneMetadata = new LinkedHashMap<>();
        Redstone redstone = storage.getRedstoneMode();
        redstoneMetadata.put("value", redstone == null ? "ignore"
                : redstone.name().toLowerCase());
        redstoneMetadata.put("options", "ignore,on,off");
        controls.add(new ControlDescriptor(REDSTONE, "Redstone policy",
                ControlKind.DROPDOWN, SELECT_ACTIONS, true, false, redstoneMetadata));
    }

    private static void addGeneratorControls(List<ControlDescriptor> controls,
                                             AbstractEnergyProvider<?> provider) {
        Map<String, String> metadata = new LinkedHashMap<>();
        metadata.put("value", Long.toString(provider.getGeneration()));
        metadata.put("generation", Long.toString(provider.getGeneration()));
        metadata.put("generator", provider.getClass().getSimpleName());
        if (provider instanceof FurnatorTile furnator) {
            metadata.put("burning", Boolean.toString(furnator.isBurning()));
        } else if (provider instanceof MagmatorTile magmator) {
            metadata.put("burning", Boolean.toString(magmator.isBurning()));
        }
        controls.add(new ControlDescriptor(GENERATOR_STATUS, "Generator status",
                ControlKind.INDICATOR, Set.of(), true, false, metadata));
    }

    private static void addEnderControls(List<ControlDescriptor> controls,
                                         AbstractEnderTile<?> ender) {
        RangedInt channel = ender.getChannel();
        if (channel == null) {
            return;
        }
        Map<String, String> metadata = new LinkedHashMap<>();
        metadata.put("value", Integer.toString(channel.get()));
        metadata.put("min", Integer.toString(channel.getMin()));
        metadata.put("max", Integer.toString(channel.getMax()));
        metadata.put("max_channels", Integer.toString(ender.getMaxChannels()));
        controls.add(new ControlDescriptor(ENDER_CHANNEL, "Ender channel",
                ControlKind.SLIDER, SLIDER_ACTIONS, true, false, metadata));
    }

    private static void addReactorControls(List<ControlDescriptor> controls,
                                           ReactorTile reactor) {
        Map<String, String> genMetadata = new LinkedHashMap<>();
        genMetadata.put("value", Boolean.toString(reactor.isGenModeOn()));
        genMetadata.put("options", "true,false");
        genMetadata.put("scope", "global");
        controls.add(new ControlDescriptor(REACTOR_GEN_MODE, "Reactor auto-throttle",
                ControlKind.TOGGLE, TOGGLE_ACTIONS, true, false, genMetadata));

        controls.add(indicator(REACTOR_BUILT, "Reactor built",
                Boolean.toString(reactor.isBuilt())));
        controls.add(indicator(REACTOR_RUNNING, "Reactor running",
                Boolean.toString(reactor.isRunning())));

        Map<String, String> fuelMetadata = tickerMetadata(reactor.fuel);
        fuelMetadata.put("carbon", Double.toString(reactor.carbon.getTicks()));
        fuelMetadata.put("redstone", Double.toString(reactor.redstone.getTicks()));
        controls.add(new ControlDescriptor(REACTOR_FUEL, "Reactor fuel",
                ControlKind.INDICATOR, Set.of(), true, false, fuelMetadata));

        Map<String, String> coolantMetadata = new LinkedHashMap<>();
        coolantMetadata.put("solid_temp", Integer.toString(reactor.solidCoolantTemp));
        coolantMetadata.put("solid_coolant_ticks", Double.toString(reactor.solidCoolant.getTicks()));
        var tank = reactor.getTank();
        if (tank != null) {
            FluidStack fluid = tank.getFluid();
            coolantMetadata.put("fluid_amount", Integer.toString(tank.getFluidAmount()));
            coolantMetadata.put("fluid_capacity", Integer.toString(tank.getCapacity()));
            if (!fluid.isEmpty()) {
                coolantMetadata.put("fluid", BuiltInRegistries.FLUID
                        .getKey(fluid.getFluid()).toString());
            }
        }
        controls.add(new ControlDescriptor(REACTOR_COOLANT, "Reactor coolant",
                ControlKind.INDICATOR, Set.of(), true, false, coolantMetadata));

        Map<String, String> tempMetadata = tickerMetadata(reactor.temp);
        tempMetadata.put("solid_coolant_temperature", Integer.toString(reactor.solidCoolantTemp));
        controls.add(new ControlDescriptor(REACTOR_TEMPERATURE, "Reactor temperature",
                ControlKind.INDICATOR, Set.of(), true, false, tempMetadata));

        Map<String, String> productionMetadata = new LinkedHashMap<>();
        productionMetadata.put("value", Double.toString(reactor.calcProduction()));
        productionMetadata.put("production", Double.toString(reactor.calcProduction()));
        productionMetadata.put("consumption", Double.toString(reactor.calcConsumption()));
        productionMetadata.put("net", Double.toString(reactor.calc()));
        controls.add(new ControlDescriptor(REACTOR_PRODUCTION, "Reactor production",
                ControlKind.INDICATOR, Set.of(), true, false, productionMetadata));
    }

    private static ControlDescriptor indicator(String id, String label, String value) {
        Map<String, String> metadata = new LinkedHashMap<>();
        metadata.put("value", value);
        return new ControlDescriptor(id, label, ControlKind.INDICATOR, Set.of(), true, false,
                metadata);
    }

    private static Map<String, String> tickerMetadata(Ticker ticker) {
        Map<String, String> metadata = new LinkedHashMap<>();
        if (ticker == null) {
            metadata.put("value", "0");
            return metadata;
        }
        metadata.put("value", Double.toString(ticker.getTicks()));
        metadata.put("ticks", Double.toString(ticker.getTicks()));
        metadata.put("max", Double.toString(ticker.getMax()));
        metadata.put("percent", Double.toString(ticker.perCent()));
        return metadata;
    }

    // ------------------------------------------------------------------ invoke

    private ControlResult invokeSide(MachineContext context, String controlId,
                                     Map<String, Object> args) {
        AbstractEnergyStorage<?, ?> storage = storageOrReactor(context);
        if (storage == null) {
            return ControlResult.fail("POWAH_NO_STORAGE", "Block entity is not a Powah energy block");
        }
        SideConfig sideConfig = storage.getSideConfig();
        if (sideConfig == null) {
            return ControlResult.fail("POWAH_NO_SIDECONFIG",
                    "Powah block exposes no side configuration");
        }
        Direction side = Direction.byName(controlId.substring(SIDE_PREFIX.length()));
        if (side == null) {
            return ControlResult.fail(ControlCodes.INVALID_ARGS,
                    "Unknown side in '" + controlId + "'");
        }
        String text = Values.text(args, "value", "text", "mode", "transfer");
        if (text == null || text.isBlank()) {
            return ControlResult.fail(ControlCodes.INVALID_ARGS,
                    "A transfer mode is required (none/input/output/both)");
        }
        Transfer transfer = transferByName(text);
        if (transfer == null) {
            return ControlResult.fail(ControlCodes.INVALID_ARGS,
                    "Unknown Powah transfer mode '" + text + "'");
        }
        sideConfig.setType(side, transfer);
        storage.sync();
        BlockEntity blockEntity = context.blockEntity(BlockEntity.class);
        if (blockEntity != null) {
            blockEntity.setChanged();
        }
        Map<String, Object> data = new LinkedHashMap<>();
        data.put("control", controlId);
        data.put("side", side.getName());
        data.put("value", transferName(transfer));
        return ControlResult.ok("Powah " + side.getName() + " -> " + transferName(transfer), data);
    }

    private ControlResult invokeRedstone(MachineContext context, Map<String, Object> args) {
        AbstractEnergyStorage<?, ?> storage = storageOrReactor(context);
        if (storage == null) {
            return ControlResult.fail("POWAH_NO_STORAGE", "Block entity is not a Powah energy block");
        }
        String text = Values.text(args, "value", "text", "mode");
        if (text == null || text.isBlank()) {
            return ControlResult.fail(ControlCodes.INVALID_ARGS,
                    "A redstone policy is required (ignore/on/off)");
        }
        Redstone mode = redstoneByName(text);
        if (mode == null) {
            return ControlResult.fail(ControlCodes.INVALID_ARGS,
                    "Unknown Powah redstone policy '" + text + "'");
        }
        storage.setRedstoneMode(mode);
        storage.sync();
        Map<String, Object> data = new LinkedHashMap<>();
        data.put("control", REDSTONE);
        data.put("value", mode.name().toLowerCase());
        return ControlResult.ok("Powah redstone -> " + mode.name().toLowerCase(), data);
    }

    private ControlResult invokeReactorGenMode(MachineContext context, Map<String, Object> args) {
        ReactorTile reactor = reactor(context);
        if (reactor == null) {
            return ControlResult.fail("POWAH_NO_REACTOR", "Block entity is not a Powah reactor");
        }
        Boolean desired = Values.desiredBoolean(args, reactor.isGenModeOn());
        if (desired == null) {
            return ControlResult.fail(ControlCodes.INVALID_ARGS,
                    "Expected true/false for reactor auto-throttle");
        }
        reactor.setGenModeOn(desired);
        BlockEntity blockEntity = context.blockEntity(BlockEntity.class);
        if (blockEntity != null) {
            blockEntity.setChanged();
        }
        Map<String, Object> data = new LinkedHashMap<>();
        data.put("control", REACTOR_GEN_MODE);
        data.put("value", desired);
        return ControlResult.ok("reactor auto-throttle -> " + desired, data);
    }

    private ControlResult invokeEnderChannel(MachineContext context, ControlAction action,
                                             Map<String, Object> args) {
        BlockEntity blockEntity = context.blockEntity(BlockEntity.class);
        if (!(blockEntity instanceof AbstractEnderTile<?> ender)) {
            return ControlResult.fail("POWAH_NO_ENDER", "Block entity is not a Powah ender cell/gate");
        }
        RangedInt channel = ender.getChannel();
        if (channel == null) {
            return ControlResult.fail("POWAH_NO_CHANNEL", "Powah ender block has no channel");
        }
        int current = channel.get();
        Integer requested = Values.intValue(args, "value", "channel", "index");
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
                    "A channel value is required");
        }
        int min = channel.getMin();
        int max = Math.min(channel.getMax(), Math.max(min, ender.getMaxChannels() - 1));
        if (desired < min || desired > max) {
            return ControlResult.fail(ControlCodes.OUT_OF_RANGE,
                    "Channel " + desired + " is outside " + min + ".." + max);
        }
        channel.set(desired);
        ender.sync();
        ender.setChanged();
        Map<String, Object> data = new LinkedHashMap<>();
        data.put("control", ENDER_CHANNEL);
        data.put("value", desired);
        data.put("min", min);
        data.put("max", max);
        return ControlResult.ok("ender channel -> " + desired, data);
    }

    // ------------------------------------------------------------------ helpers

    private static AbstractEnergyStorage<?, ?> storage(MachineContext context) {
        AbstractEnergyStorage<?, ?> storage = context.blockEntity(AbstractEnergyStorage.class);
        if (storage instanceof CableTile) {
            // Cable connection is derived from neighbouring blocks; its SideConfig is not the
            // cable face model, so exposing it would misrepresent the cable.
            return null;
        }
        return storage;
    }

    private static AbstractEnergyStorage<?, ?> storageOrReactor(MachineContext context) {
        AbstractEnergyStorage<?, ?> storage = storage(context);
        return storage != null ? storage : reactor(context);
    }

    private static ReactorTile reactor(MachineContext context) {
        BlockEntity blockEntity = context.blockEntity(BlockEntity.class);
        if (blockEntity instanceof ReactorTile reactor) {
            return reactor;
        }
        if (blockEntity instanceof ReactorPartTile part) {
            return part.core().orElse(null);
        }
        return null;
    }

    private static String transferName(Transfer transfer) {
        if (transfer == null) {
            return "none";
        }
        return switch (transfer) {
            case NONE -> "none";
            case RECEIVE -> "input";
            case EXTRACT -> "output";
            case ALL -> "both";
        };
    }

    private static Transfer transferByName(String text) {
        String value = Values.lower(text);
        return switch (value) {
            case "none", "off", "disabled" -> Transfer.NONE;
            case "input", "in", "receive", "charge" -> Transfer.RECEIVE;
            case "output", "out", "extract", "discharge" -> Transfer.EXTRACT;
            case "both", "all", "in_out", "in/out" -> Transfer.ALL;
            default -> null;
        };
    }

    private static Redstone redstoneByName(String text) {
        String value = Values.lower(text);
        return switch (value) {
            case "ignore", "none", "off_ignore" -> Redstone.IGNORE;
            case "on", "high", "enabled" -> Redstone.ON;
            case "off", "low", "disabled" -> Redstone.OFF;
            default -> null;
        };
    }
}
