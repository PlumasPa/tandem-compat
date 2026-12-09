package com.tandem.compat.mekanism.neoforge.mc1_20_1;

import com.tandem.api.ControlAction;
import com.tandem.api.ControlDescriptor;
import com.tandem.api.ControlKind;
import com.tandem.api.ControlResult;
import com.tandem.api.MachineContext;
import com.tandem.api.MachineControlProvider;
import mekanism.api.RelativeSide;
import mekanism.api.Upgrade;
import mekanism.api.energy.IEnergyContainer;
import mekanism.api.fluid.IExtendedFluidTank;
import mekanism.api.inventory.IInventorySlot;
import mekanism.api.math.FloatingLong;
import mekanism.api.security.SecurityMode;
import mekanism.common.lib.transmitter.TransmissionType;
import mekanism.common.tile.base.TileEntityMekanism;
import mekanism.common.tile.component.TileComponentConfig;
import mekanism.common.tile.component.TileComponentEjector;
import mekanism.common.tile.component.TileComponentSecurity;
import mekanism.common.tile.component.TileComponentUpgrade;
import mekanism.common.tile.component.config.ConfigInfo;
import mekanism.common.tile.component.config.DataType;
import mekanism.common.tile.interfaces.IHasMode;
import mekanism.common.tile.interfaces.IRedstoneControl.RedstoneControl;
import mekanism.common.tile.interfaces.ISideConfiguration;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraftforge.fluids.FluidStack;
import net.minecraftforge.fluids.capability.IFluidHandler;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;

/**
 * Tandem controls for Mekanism 10.4.x on NeoForge 1.20.1.
 *
 * <p>Only public tile APIs are used:</p>
 * <ul>
 *   <li>{@code mekanism.active} &mdash; the tile's on/off switch
 *       ({@code ITileActive.setActive});</li>
 *   <li>{@code mekanism.energy}, {@code mekanism.tank.*}, {@code mekanism.slot.*} &mdash;
 *       energy/fluid/item telemetry through the tile handlers;</li>
 *   <li>{@code mekanism.side.<transmission>.<side>} &mdash; per-face
 *       {@code DataType} configuration (input/output/energy/extra) for every supported
 *       transmission type;</li>
 *   <li>{@code mekanism.eject.strict_input}, {@code mekanism.redstone.mode} &mdash; ejector
 *       and redstone policy;</li>
 *   <li>{@code mekanism.upgrade.add}/{@code .remove} &mdash; upgrade counts through
 *       {@code TileComponentUpgrade};</li>
 *   <li>{@code mekanism.security} &mdash; owner and security mode.</li>
 * </ul>
 *
 * <p>Not supported: reading a machine's current operating mode. Mekanism exposes
 * {@code IHasMode.nextMode()/previousMode()} but no getter, so only the two cycle buttons are
 * offered. Gas/chemical contents are not exposed as controls (no public numeric read on the
 * tile interface); they remain {@code GUI_UNSUPPORTED} in the README.</p>
 */
final class MekanismControlProvider implements MachineControlProvider {
    private static final String SIDE = "mekanism.side.";
    private static final String TANK = "mekanism.tank.";
    private static final String SLOT = "mekanism.slot.";

    private static final Set<ControlAction> BUTTON = Set.of(ControlAction.CLICK);
    private static final Set<ControlAction> TOGGLE = Set.of(
            ControlAction.CLICK, ControlAction.SET_VALUE, ControlAction.SELECT);
    private static final Set<ControlAction> DROPDOWN = Set.of(
            ControlAction.SELECT, ControlAction.SET_VALUE);
    private static final Set<ControlAction> CUSTOM = Set.of(ControlAction.CUSTOM);

    private final String providerId;
    private final String targetModId;
    private final String adapterVersion;
    private final String compiledApiVersion;

    MekanismControlProvider(String providerId, String targetModId, String adapterVersion,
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
        return be instanceof TileEntityMekanism;
    }

    @Override
    public List<ControlDescriptor> describe(MachineContext context) {
        if (context == null) {
            return List.of();
        }
        BlockEntity be = context.blockEntity(BlockEntity.class);
        if (!(be instanceof TileEntityMekanism tile)) {
            return List.of();
        }
        try {
            return describeUnsafe(tile);
        } catch (RuntimeException error) {
            Map<String, String> metadata = new LinkedHashMap<>();
            metadata.put("error", error.getClass().getSimpleName());
            return List.of(new ControlDescriptor("mekanism.status", "Mekanism machine",
                    ControlKind.INDICATOR, Set.of(), false, false, metadata));
        }
    }

    private List<ControlDescriptor> describeUnsafe(TileEntityMekanism tile) {
        List<ControlDescriptor> controls = new ArrayList<>();
        controls.add(indicator("mekanism.status", "Mekanism block", blockId(tile),
                Map.of("block_entity", tile.getClass().getSimpleName(),
                        "direction", tile.getDirection().getName())));
        controls.add(new ControlDescriptor("mekanism.active", "Active",
                ControlKind.TOGGLE, TOGGLE, tile.isActivatable(), false,
                Map.of("value", Boolean.toString(tile.getActive()))));

        if (tile.canHandleEnergy()) {
            List<IEnergyContainer> containers = tile.getEnergyContainers(null);
            FloatingLong stored = FloatingLong.ZERO;
            FloatingLong capacity = FloatingLong.ZERO;
            for (IEnergyContainer container : containers) {
                stored = stored.add(container.getEnergy());
                capacity = capacity.add(container.getMaxEnergy());
            }
            Map<String, String> metadata = new LinkedHashMap<>();
            metadata.put("value", stored.toString() + " / " + capacity.toString());
            metadata.put("stored", stored.toString());
            metadata.put("capacity", capacity.toString());
            metadata.put("unit", "FE");
            controls.add(new ControlDescriptor("mekanism.energy", "Energy buffer",
                    ControlKind.INDICATOR, Set.of(), true, false, metadata));
        }

        if (tile.canHandleFluid()) {
            List<IExtendedFluidTank> tanks = tile.getFluidTanks(null);
            for (int i = 0; i < tanks.size(); i++) {
                IExtendedFluidTank tank = tanks.get(i);
                FluidStack fluid = tank.getFluid();
                String name = fluid == null || fluid.isEmpty() ? "" : fluid.getDisplayName().getString();
                Map<String, String> metadata = new LinkedHashMap<>();
                metadata.put("value", name.isEmpty() ? "empty" : name + " " + tank.getFluidAmount()
                        + " / " + tank.getCapacity());
                metadata.put("fluid", name);
                metadata.put("amount", Integer.toString(tank.getFluidAmount()));
                metadata.put("capacity", Integer.toString(tank.getCapacity()));
                controls.add(new ControlDescriptor(TANK + i, "Tank " + i,
                        ControlKind.INDICATOR, Set.of(), true, false, metadata));
            }
        }

        List<IInventorySlot> slots = tile.getInventorySlots(null);
        for (int i = 0; i < slots.size(); i++) {
            ItemStack stack = slots.get(i).getStack();
            Map<String, String> metadata = new LinkedHashMap<>();
            if (stack == null || stack.isEmpty()) {
                metadata.put("value", "empty");
            } else {
                String id = BuiltInRegistries.ITEM.getKey(stack.getItem()).toString();
                metadata.put("value", id + " x" + stack.getCount());
                metadata.put("item", id);
                metadata.put("count", Integer.toString(stack.getCount()));
            }
            controls.add(new ControlDescriptor(SLOT + i, "Slot " + i,
                    ControlKind.INDICATOR, Set.of(), true, false, metadata));
        }

        if (tile instanceof ISideConfiguration sideConfig) {
            TileComponentConfig config = sideConfig.getConfig();
            for (TransmissionType type : config.getTransmissions()) {
                ConfigInfo info = config.getConfig(type);
                if (info == null) {
                    continue;
                }
                Set<DataType> supported = info.getSupportedDataTypes();
                for (RelativeSide side : RelativeSide.values()) {
                    if (!info.isSideEnabled(side)) {
                        continue;
                    }
                    DataType current = info.getDataType(side);
                    Map<String, String> metadata = new LinkedHashMap<>();
                    metadata.put("value", current == null ? "NONE" : current.name());
                    metadata.put("options", dataTypes(supported));
                    metadata.put("transmission", type.getName());
                    metadata.put("side", side.name());
                    controls.add(new ControlDescriptor(
                            SIDE + type.getName() + "." + side.name(),
                            type.getName() + " " + side.name(), ControlKind.DROPDOWN,
                            DROPDOWN, true, false, metadata));
                }
            }
            TileComponentEjector ejector = sideConfig.getEjector();
            if (ejector != null) {
                controls.add(new ControlDescriptor("mekanism.eject.strict_input",
                        "Strict input", ControlKind.TOGGLE, TOGGLE, true, false,
                        Map.of("value", Boolean.toString(ejector.hasStrictInput()))));
            }
        }

        if (tile.supportsRedstone()) {
            Map<String, String> metadata = new LinkedHashMap<>();
            metadata.put("value", tile.getControlType().name());
            metadata.put("options", "DISABLED,HIGH,LOW,PULSE");
            metadata.put("power", Integer.toString(tile.getCurrentRedstoneLevel()));
            controls.add(new ControlDescriptor("mekanism.redstone.mode", "Redstone mode",
                    ControlKind.DROPDOWN, DROPDOWN, true, false, metadata));
        }

        if (tile.supportsUpgrades()) {
            TileComponentUpgrade upgrades = tile.getComponent();
            StringBuilder installed = new StringBuilder();
            for (Upgrade upgrade : Upgrade.values()) {
                int count = upgrades.getUpgrades(upgrade);
                if (count > 0) {
                    if (installed.length() > 0) {
                        installed.append(", ");
                    }
                    installed.append(upgrade.getRawName()).append('=').append(count);
                }
            }
            controls.add(indicator("mekanism.upgrades", "Installed upgrades",
                    installed.length() == 0 ? "none" : installed.toString(),
                    Map.of("supported", supportedUpgrades(upgrades))));
            controls.add(new ControlDescriptor("mekanism.upgrade.add", "Add upgrade",
                    ControlKind.CUSTOM, CUSTOM, true, false,
                    Map.of("arguments", "type,amount", "types", upgradeNames())));
            controls.add(new ControlDescriptor("mekanism.upgrade.remove", "Remove upgrade",
                    ControlKind.CUSTOM, CUSTOM, true, false,
                    Map.of("arguments", "type,amount", "types", upgradeNames())));
        }

        if (tile.hasSecurity()) {
            TileComponentSecurity security = tile.getSecurity();
            String owner;
            try {
                owner = security.getOwnerName();
            } catch (RuntimeException ignored) {
                owner = "unknown";
            }
            SecurityMode mode = security.getMode();
            controls.add(indicator("mekanism.security", "Security",
                    owner == null ? "unknown" : owner,
                    Map.of("mode", mode == null ? "unknown" : mode.name())));
        }

        if (tile instanceof IHasMode) {
            controls.add(new ControlDescriptor("mekanism.mode.next", "Next mode",
                    ControlKind.BUTTON, BUTTON, true, false, Map.of()));
            controls.add(new ControlDescriptor("mekanism.mode.previous", "Previous mode",
                    ControlKind.BUTTON, BUTTON, true, false, Map.of()));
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
        BlockEntity be = context.blockEntity(BlockEntity.class);
        if (!(be instanceof TileEntityMekanism tile)) {
            return ControlResult.fail("MEKANISM_NOT_SUPPORTED",
                    "Block entity is not a supported Mekanism tile");
        }
        Map<String, Object> args = arguments == null ? Map.of() : arguments;
        try {
            if ("mekanism.active".equals(controlId)) {
                if (!tile.isActivatable()) {
                    return ControlResult.fail("NOT_ACTIVATABLE", "This tile cannot be switched");
                }
                boolean value = boolArgument(args, !tile.getActive());
                tile.setActive(value);
                touch(tile);
                return ControlResult.ok("active -> " + value, Map.of("value", value));
            }
            if (controlId.startsWith(SIDE)) {
                return invokeSide(tile, controlId, args);
            }
            if ("mekanism.eject.strict_input".equals(controlId)) {
                if (!(tile instanceof ISideConfiguration sideConfig)
                        || sideConfig.getEjector() == null) {
                    return ControlResult.fail("NO_EJECTOR", "This tile has no ejector");
                }
                TileComponentEjector ejector = sideConfig.getEjector();
                boolean value = boolArgument(args, !ejector.hasStrictInput());
                ejector.setStrictInput(value);
                touch(tile);
                return ControlResult.ok("strict_input -> " + value, Map.of("value", value));
            }
            if ("mekanism.redstone.mode".equals(controlId)) {
                if (!tile.supportsRedstone()) {
                    return ControlResult.fail("NO_REDSTONE_CONTROL",
                            "This tile has no redstone control");
                }
                String text = firstString(args, "value", "text", "mode", "option");
                Integer index = intObject(args, "index");
                RedstoneControl mode = null;
                if (text != null) {
                    String wanted = text.trim().toUpperCase(Locale.ROOT);
                    for (RedstoneControl candidate : RedstoneControl.values()) {
                        if (candidate.name().equals(wanted)) {
                            mode = candidate;
                            break;
                        }
                    }
                }
                if (mode == null && index != null) {
                    RedstoneControl[] values = RedstoneControl.values();
                    if (index >= 0 && index < values.length) {
                        mode = values[index];
                    }
                }
                if (mode == null) {
                    return ControlResult.fail("BAD_VALUE", "Unknown redstone mode '" + text + "'");
                }
                tile.setControlType(mode);
                touch(tile);
                return ControlResult.ok("redstone -> " + mode.name(), Map.of("value", mode.name()));
            }
            if (controlId.startsWith("mekanism.upgrade.")) {
                return invokeUpgrade(tile, controlId, args);
            }
            if ("mekanism.mode.next".equals(controlId) && tile instanceof IHasMode modeTile) {
                modeTile.nextMode();
                touch(tile);
                return ControlResult.ok("mode advanced", Map.of());
            }
            if ("mekanism.mode.previous".equals(controlId) && tile instanceof IHasMode modeTile) {
                modeTile.previousMode();
                touch(tile);
                return ControlResult.ok("mode moved back", Map.of());
            }
        } catch (RuntimeException error) {
            return ControlResult.fail("MEKANISM_ERROR",
                    error.getClass().getSimpleName()
                            + (error.getMessage() == null ? "" : ": " + error.getMessage()));
        }
        return ControlResult.fail("UNKNOWN_CONTROL",
                "Unknown Mekanism control '" + controlId + "'");
    }

    private ControlResult invokeSide(TileEntityMekanism tile, String controlId,
                                     Map<String, Object> args) {
        if (!(tile instanceof ISideConfiguration sideConfig)) {
            return ControlResult.fail("NO_SIDE_CONFIG", "This tile has no side configuration");
        }
        String rest = controlId.substring(SIDE.length());
        int dot = rest.indexOf('.');
        if (dot < 0) {
            return ControlResult.fail("BAD_VALUE", "Malformed side control id");
        }
        TransmissionType type;
        RelativeSide side;
        try {
            String typeText = rest.substring(0, dot);
            type = null;
            for (TransmissionType candidate : TransmissionType.values()) {
                if (candidate.name().equalsIgnoreCase(typeText)
                        || candidate.getName().equalsIgnoreCase(typeText)) {
                    type = candidate;
                    break;
                }
            }
            if (type == null) {
                throw new IllegalArgumentException("unknown transmission " + typeText);
            }
            side = RelativeSide.valueOf(rest.substring(dot + 1).toUpperCase(Locale.ROOT));
        } catch (IllegalArgumentException error) {
            return ControlResult.fail("BAD_VALUE", "Unknown transmission or side");
        }
        TileComponentConfig config = sideConfig.getConfig();
        ConfigInfo info = config.getConfig(type);
        if (info == null) {
            return ControlResult.fail("NOT_SUPPORTED", "This tile does not support " + type.getName());
        }
        String text = firstString(args, "value", "text", "mode", "option");
        Integer index = intObject(args, "index");
        DataType dataType = null;
        if (text != null) {
            String wanted = text.trim().toUpperCase(Locale.ROOT);
            for (DataType candidate : DataType.values()) {
                if (candidate.name().equals(wanted)) {
                    dataType = candidate;
                    break;
                }
            }
        }
        if (dataType == null && index != null) {
            DataType[] values = DataType.values();
            if (index >= 0 && index < values.length) {
                dataType = values[index];
            }
        }
        if (dataType == null) {
            return ControlResult.fail("BAD_VALUE", "Unknown data type '" + text + "'");
        }
        if (!info.getSupportedDataTypes().contains(dataType)) {
            return ControlResult.fail("BAD_VALUE", dataType.name() + " is not supported here");
        }
        info.setDataType(dataType, side);
        config.sideChanged(type, side);
        touch(tile);
        return ControlResult.ok(type.getName() + " " + side.name() + " -> " + dataType.name(),
                Map.of("transmission", type.getName(), "side", side.name(),
                        "value", dataType.name()));
    }

    private ControlResult invokeUpgrade(TileEntityMekanism tile, String controlId,
                                        Map<String, Object> args) {
        if (!tile.supportsUpgrades()) {
            return ControlResult.fail("NO_UPGRADES", "This tile does not support upgrades");
        }
        String text = firstString(args, "type", "upgrade", "value");
        if (text == null) {
            return ControlResult.fail("BAD_VALUE", "An upgrade type is required");
        }
        Upgrade upgrade;
        try {
            upgrade = Upgrade.valueOf(text.trim().toUpperCase(Locale.ROOT));
        } catch (IllegalArgumentException error) {
            return ControlResult.fail("BAD_VALUE", "Unknown upgrade '" + text + "'");
        }
        TileComponentUpgrade component = tile.getComponent();
        if (!component.supports(upgrade)) {
            return ControlResult.fail("NOT_SUPPORTED", "This tile does not accept " + upgrade.getRawName());
        }
        int amount = Math.max(1, Math.min(intArgument(args, 1, "amount", "count"), 64));
        if ("mekanism.upgrade.add".equals(controlId)) {
            int added = component.addUpgrades(upgrade, amount);
            touch(tile);
            return ControlResult.ok("upgrade " + upgrade.getRawName() + " +" + added,
                    Map.of("type", upgrade.getRawName(), "added", added,
                            "total", component.getUpgrades(upgrade)));
        }
        int removed = 0;
        for (int i = 0; i < amount && component.getUpgrades(upgrade) > 0; i++) {
            int before = component.getUpgrades(upgrade);
            component.removeUpgrade(upgrade, false);
            if (component.getUpgrades(upgrade) >= before) {
                break;
            }
            removed++;
        }
        touch(tile);
        return ControlResult.ok("upgrade " + upgrade.getRawName() + " -" + removed,
                Map.of("type", upgrade.getRawName(), "removed", removed,
                        "total", component.getUpgrades(upgrade)));
    }

    // ------------------------------------------------------------------ helpers

    private static String dataTypes(Set<DataType> supported) {
        List<String> names = new ArrayList<>();
        for (DataType type : DataType.values()) {
            if (supported.contains(type)) {
                names.add(type.name());
            }
        }
        return names.isEmpty() ? "NONE" : String.join(",", names);
    }

    private static String upgradeNames() {
        StringBuilder out = new StringBuilder();
        for (Upgrade upgrade : Upgrade.values()) {
            if (out.length() > 0) {
                out.append(',');
            }
            out.append(upgrade.name());
        }
        return out.toString();
    }

    private static String supportedUpgrades(TileComponentUpgrade component) {
        StringBuilder out = new StringBuilder();
        for (Upgrade upgrade : component.getSupportedTypes()) {
            if (out.length() > 0) {
                out.append(',');
            }
            out.append(upgrade.name());
        }
        return out.toString();
    }

    private static ControlDescriptor indicator(String id, String label, String value,
                                               Map<String, String> extra) {
        Map<String, String> metadata = new LinkedHashMap<>(extra);
        metadata.put("value", value);
        return new ControlDescriptor(id, label, ControlKind.INDICATOR, Set.of(),
                true, false, metadata);
    }

    private static String blockId(BlockEntity be) {
        return BuiltInRegistries.BLOCK_ENTITY_TYPE.getKey(be.getType()).toString();
    }

    private static void touch(TileEntityMekanism tile) {
        tile.setChanged();
        if (tile.getLevel() != null) {
            BlockState state = tile.getBlockState();
            BlockPos pos = tile.getBlockPos();
            tile.getLevel().sendBlockUpdated(pos, state, state, 3);
        }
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

    private static int intArgument(Map<String, Object> args, int fallback, String... keys) {
        Integer value = intObject(args, keys);
        return value == null ? fallback : value;
    }

    private static Integer intObject(Map<String, Object> args, String... keys) {
        for (String key : keys) {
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
        }
        return null;
    }

    private static boolean boolArgument(Map<String, Object> args, boolean fallback) {
        Object raw = args.get("value");
        if (raw == null) {
            raw = args.get("enabled");
        }
        if (raw == null) {
            raw = args.get("state");
        }
        if (raw == null) {
            return fallback;
        }
        if (raw instanceof Boolean bool) {
            return bool;
        }
        if (raw instanceof Number number) {
            return number.intValue() != 0;
        }
        String text = String.valueOf(raw).trim().toLowerCase(Locale.ROOT);
        if (text.equals("true") || text.equals("on") || text.equals("yes") || text.equals("1")) {
            return true;
        }
        if (text.equals("false") || text.equals("off") || text.equals("no") || text.equals("0")) {
            return false;
        }
        return fallback;
    }
}
