package com.tandem.compat.xycraft.neoforge.mc1_21_1;

import com.tandem.api.ControlAction;
import com.tandem.api.ControlDescriptor;
import com.tandem.api.ControlKind;
import com.tandem.api.ControlResult;
import com.tandem.api.MachineContext;
import com.tandem.api.MachineControlProvider;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.EnumProperty;
import net.neoforged.neoforge.capabilities.Capabilities;
import net.neoforged.neoforge.energy.IEnergyStorage;
import tv.soaryn.xycraft.machines.content.blocks.properties.IOMode;
import tv.soaryn.xycraft.machines.content.blocks.properties.MachineStateProperties;
import tv.soaryn.xycraft.machines.content.blocks.properties.MachineStatusColors;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;

/**
 * Tandem controls for XyCraft: Machines 0.7.53 on NeoForge 1.21.1.
 *
 * <p>XyCraft exposes no public per-face side-configuration object comparable to Mekanism's
 * {@code TileComponentConfig}. The visible machine "side" is the block-state property
 * {@link MachineStateProperties#IOMode} carried by multiblock IO ports/components. This
 * adapter reads and writes that public block-state property, and reads/writes energy through
 * the standard NeoForge {@link Capabilities.EnergyStorage#BLOCK} capability. The colored
 * multi-tank / producer faces themselves have no public setter (the GUI writes them through
 * internal packets), so that part is documented as GUI_UNSUPPORTED rather than forged.</p>
 */
final class XyCraftControlProvider implements MachineControlProvider {
    private static final String PREFIX = "xycraft.";
    private static final String ENERGY = PREFIX + "energy";
    private static final String ENERGY_EXTRACT = PREFIX + "energy.extract";
    private static final String IO_MODE = PREFIX + "io_mode";
    private static final String STATUS = PREFIX + "status";
    private static final String FLUID_MODE = PREFIX + "fluid_mode";
    private static final String CONNECTED = PREFIX + "connected";

    private static final Set<ControlAction> VALUE_ACTIONS =
            Set.of(ControlAction.SET_VALUE, ControlAction.SUBMIT, ControlAction.SELECT);

    private final String providerId;
    private final String targetModId;
    private final String adapterVersion;
    private final String compiledApiVersion;

    XyCraftControlProvider(String providerId, String targetModId, String adapterVersion,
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
        ServerLevel level = context.level(ServerLevel.class);
        if (blockEntity == null || level == null) {
            return false;
        }
        BlockPos pos = new BlockPos(context.x(), context.y(), context.z());
        BlockState state = level.getBlockState(pos);
        return energy(level, pos) != null
                || state.hasProperty(MachineStateProperties.IOMode)
                || state.hasProperty(MachineStateProperties.Status)
                || state.hasProperty(MachineStateProperties.FluidMode);
    }

    @Override
    public List<ControlDescriptor> describe(MachineContext context) {
        ServerLevel level = context.level(ServerLevel.class);
        if (level == null) {
            return List.of();
        }
        BlockPos pos = new BlockPos(context.x(), context.y(), context.z());
        BlockState state = level.getBlockState(pos);
        IEnergyStorage energy = energy(level, pos);
        List<ControlDescriptor> controls = new ArrayList<>();

        Map<String, String> energyMetadata = new LinkedHashMap<>();
        energyMetadata.put("stored", Integer.toString(energy == null ? 0 : energy.getEnergyStored()));
        energyMetadata.put("capacity", Integer.toString(energy == null ? 0 : energy.getMaxEnergyStored()));
        energyMetadata.put("can_receive", Boolean.toString(energy != null && energy.canReceive()));
        energyMetadata.put("can_extract", Boolean.toString(energy != null && energy.canExtract()));
        controls.add(new ControlDescriptor(ENERGY, "Energy buffer", ControlKind.INDICATOR,
                Set.of(), energy != null, false, energyMetadata));

        Map<String, String> extractMetadata = new LinkedHashMap<>();
        extractMetadata.put("value", "0");
        extractMetadata.put("amount", "1000");
        extractMetadata.put("scope", "energy");
        controls.add(new ControlDescriptor(ENERGY_EXTRACT, "Extract energy",
                ControlKind.TEXT_FIELD, VALUE_ACTIONS,
                energy != null && energy.canExtract(), true, extractMetadata));

        if (state.hasProperty(MachineStateProperties.IOMode)) {
            List<String> options = new ArrayList<>();
            for (IOMode mode : IOMode.values()) {
                options.add(mode.getSerializedName());
            }
            Map<String, String> metadata = new LinkedHashMap<>();
            metadata.put("value", state.getValue(MachineStateProperties.IOMode).getSerializedName());
            metadata.put("options", String.join(",", options));
            metadata.put("scope", "block_face_mode");
            controls.add(new ControlDescriptor(IO_MODE, "Machine port IO mode",
                    ControlKind.DROPDOWN, VALUE_ACTIONS, true, false, metadata));
        }
        if (state.hasProperty(MachineStateProperties.FluidMode)) {
            Map<String, String> metadata = new LinkedHashMap<>();
            metadata.put("value", state.getValue(MachineStateProperties.FluidMode).getSerializedName());
            metadata.put("readonly", "true");
            controls.add(new ControlDescriptor(FLUID_MODE, "Tank fluid mode",
                    ControlKind.INDICATOR, Set.of(), true, false, metadata));
        }
        if (state.hasProperty(MachineStateProperties.Status)) {
            MachineStatusColors status = state.getValue(MachineStateProperties.Status);
            Map<String, String> metadata = new LinkedHashMap<>();
            metadata.put("value", status.name().toLowerCase(Locale.ROOT));
            metadata.put("readonly", "true");
            controls.add(new ControlDescriptor(STATUS, "Machine status",
                    ControlKind.INDICATOR, Set.of(), true, false, metadata));
        }
        if (state.hasProperty(MachineStateProperties.Connected)) {
            Map<String, String> metadata = new LinkedHashMap<>();
            metadata.put("value", Boolean.toString(state.getValue(MachineStateProperties.Connected)));
            metadata.put("readonly", "true");
            controls.add(new ControlDescriptor(CONNECTED, "Pipe connected",
                    ControlKind.INDICATOR, Set.of(), true, false, metadata));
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
        Map<String, Object> args = arguments == null ? Map.of() : arguments;
        ServerLevel level = context.level(ServerLevel.class);
        if (level == null) {
            return ControlResult.fail("NO_LEVEL", "Machine context has no server level");
        }
        BlockPos pos = new BlockPos(context.x(), context.y(), context.z());
        BlockState state = level.getBlockState(pos);

        try {
            if (ENERGY_EXTRACT.equals(controlId)) {
                IEnergyStorage energy = energy(level, pos);
                if (energy == null) {
                    return ControlResult.fail("XYCRAFT_NO_ENERGY",
                            "Block exposes no NeoForge energy capability");
                }
                if (!energy.canExtract()) {
                    return ControlResult.fail("XYCRAFT_NO_EXTRACT",
                            "Energy buffer does not allow extraction");
                }
                Integer amount = intArg(args, "value", "amount", "count");
                if (amount == null || amount <= 0) {
                    return ControlResult.fail("BAD_VALUE", "A positive energy amount is required");
                }
                int extracted = energy.extractEnergy(amount, false);
                Map<String, Object> data = new LinkedHashMap<>();
                data.put("requested", amount);
                data.put("extracted", extracted);
                data.put("stored", energy.getEnergyStored());
                return ControlResult.ok("extracted " + extracted + " FE", data);
            }
            if (IO_MODE.equals(controlId)) {
                if (!state.hasProperty(MachineStateProperties.IOMode)) {
                    return ControlResult.fail("XYCRAFT_NO_IO_MODE",
                            "This block has no public IOMode property");
                }
                String text = firstString(args, "value", "mode", "text");
                IOMode mode = parseMode(text);
                if (mode == null) {
                    return ControlResult.fail("BAD_VALUE", "Unknown XyCraft IO mode '" + text + "'");
                }
                level.setBlock(pos, state.setValue(MachineStateProperties.IOMode, mode), 3);
                Map<String, Object> data = new LinkedHashMap<>();
                data.put("value", mode.getSerializedName());
                return ControlResult.ok("machine IO mode -> " + mode.getSerializedName(), data);
            }
        } catch (RuntimeException error) {
            return ControlResult.fail("XYCRAFT_ERROR",
                    error.getClass().getSimpleName()
                            + (error.getMessage() == null ? "" : ": " + error.getMessage()));
        }
        return ControlResult.fail("UNKNOWN_CONTROL", "Unknown XyCraft control '" + controlId + "'");
    }

    private static IEnergyStorage energy(ServerLevel level, BlockPos pos) {
        return level.getCapability(Capabilities.EnergyStorage.BLOCK, pos, null);
    }

    private static IOMode parseMode(String text) {
        if (text == null) {
            return null;
        }
        for (IOMode mode : IOMode.values()) {
            if (mode.name().equalsIgnoreCase(text)
                    || mode.getSerializedName().equalsIgnoreCase(text)) {
                return mode;
            }
        }
        return null;
    }

    private static Integer intArg(Map<String, Object> args, String... keys) {
        for (String key : keys) {
            Object raw = args.get(key);
            if (raw instanceof Number number) {
                return number.intValue();
            }
            if (raw != null) {
                try {
                    return Integer.parseInt(String.valueOf(raw).trim());
                } catch (NumberFormatException ignored) {
                    // Try the next key.
                }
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
