package com.tandem.compat.pneumaticcraft.neoforge.mc1_21_1;

import com.tandem.api.ControlAction;
import com.tandem.api.ControlDescriptor;
import com.tandem.api.ControlKind;
import com.tandem.api.ControlMetadata;
import com.tandem.api.ControlResult;
import com.tandem.api.MachineContext;
import com.tandem.api.MachineControlProvider;
import me.desht.pneumaticcraft.api.tileentity.IAirHandler;
import me.desht.pneumaticcraft.common.block.entity.AbstractAirHandlingBlockEntity;
import me.desht.pneumaticcraft.common.block.entity.AbstractPneumaticCraftBlockEntity;
import me.desht.pneumaticcraft.common.block.entity.IRedstoneControl;
import me.desht.pneumaticcraft.common.block.entity.ISideConfigurable;
import me.desht.pneumaticcraft.common.block.entity.RedstoneController;
import me.desht.pneumaticcraft.common.block.entity.SideConfigurator;
import me.desht.pneumaticcraft.common.block.entity.SideConfigurator.ConnectionEntry;
import me.desht.pneumaticcraft.common.block.entity.SideConfigurator.RelativeFace;
import net.minecraft.core.Direction;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.neoforged.neoforge.energy.IEnergyStorage;
import net.neoforged.neoforge.fluids.capability.IFluidHandler;
import net.neoforged.neoforge.items.IItemHandler;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;

/**
 * Tandem controls for PneumaticCraft: Repressurized 8.2.x (NeoForge 1.21.1).
 *
 * <p>The adapter uses the public server-side machine classes. It does not read or write NBT,
 * does not click a {@code Screen}, and does not send target-mod packets:</p>
 * <ul>
 *   <li>{@link ISideConfigurable} exposes {@link SideConfigurator}s, the same handler map the
 *       side-configuration GUI edits. Each absolute side is mapped to
 *       {@link RelativeFace} with {@link ISideConfigurable#byIndex()}.</li>
 *   <li>{@link IRedstoneControl} exposes a {@link RedstoneController} with an index-based mode
 *       list.</li>
 *   <li>{@link AbstractAirHandlingBlockEntity} exposes its {@link IAirHandler} pressure/volume.</li>
 *   <li>{@link AbstractPneumaticCraftBlockEntity} exposes sided item/fluid/energy capabilities.</li>
 * </ul>
 *
 * <p>Side handlers are set by name. The public API only exposes the current handler, not the
 * complete handler list, so the adapter cycles the real GUI handler until the requested id is
 * reached and restores the original handler when the id is not registered. This is a normal
 * server-side state change, not a GUI click.</p>
 */
final class PneumaticCraftControlProvider implements MachineControlProvider {
    private static final String PREFIX = "pneumaticcraft.";
    private static final String SIDE_PREFIX = PREFIX + "side.";
    private static final String REDSTONE = PREFIX + "redstone";

    private static final int SIDE_HANDLER_LIMIT = 128;

    private static final Set<ControlAction> TEXT_ACTIONS =
            Set.of(ControlAction.SET_VALUE, ControlAction.SUBMIT, ControlAction.CUSTOM);
    private static final Set<ControlAction> DROPDOWN_ACTIONS =
            Set.of(ControlAction.SELECT, ControlAction.SET_VALUE, ControlAction.SUBMIT);
    private static final Set<ControlAction> TOGGLE_ACTIONS =
            Set.of(ControlAction.CLICK, ControlAction.SET_VALUE, ControlAction.SELECT);

    private final String providerId;
    private final String targetModId;
    private final String adapterVersion;
    private final String compiledApiVersion;

    PneumaticCraftControlProvider(String providerId, String targetModId, String adapterVersion,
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
        return blockEntity instanceof AbstractPneumaticCraftBlockEntity
                || blockEntity instanceof ISideConfigurable
                || blockEntity instanceof IRedstoneControl<?>;
    }

    @Override
    public List<ControlDescriptor> describe(MachineContext context) {
        if (context == null) {
            return List.of();
        }
        BlockEntity blockEntity = context.blockEntity(BlockEntity.class);
        if (blockEntity == null) {
            return List.of();
        }
        List<ControlDescriptor> controls = new ArrayList<>();
        try {
            addSideControls(controls, blockEntity);
            addRedstoneControls(controls, blockEntity);
            addAirControls(controls, blockEntity);
            addEnergyControls(controls, blockEntity);
            addUpgradeControls(controls, blockEntity);
        } catch (RuntimeException ignored) {
            // One broken machine family must not hide the rest of the control list.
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
        BlockEntity blockEntity = context.blockEntity(BlockEntity.class);
        if (blockEntity == null) {
            return ControlResult.fail("PNEUMATICCRAFT_NO_BLOCK_ENTITY",
                    "Block entity is not a PneumaticCraft machine");
        }
        Map<String, Object> args = arguments == null ? Map.of() : arguments;
        try {
            if (REDSTONE.equals(controlId)) {
                return invokeRedstone(blockEntity, args);
            }
            if (controlId.startsWith(SIDE_PREFIX)) {
                return invokeSide(blockEntity, controlId, args);
            }
        } catch (RuntimeException error) {
            return ControlResult.fail("PNEUMATICCRAFT_ERROR", describeError(error));
        }
        return ControlResult.fail("UNKNOWN_CONTROL",
                "Unknown PneumaticCraft control '" + controlId + "'");
    }

    // ------------------------------------------------------------------ side

    private static void addSideControls(List<ControlDescriptor> controls, BlockEntity blockEntity) {
        if (!(blockEntity instanceof ISideConfigurable configurable)) {
            return;
        }
        for (SideConfigurator<?> configurator : configurable.getSideConfigurators()) {
            if (configurator == null) {
                continue;
            }
            String configId = configurator.getID();
            for (Direction direction : Direction.values()) {
                RelativeFace face = relativeFace(configurable, direction);
                ConnectionEntry<?> entry = configurator.getEntry(face);
                String value = entry == null || entry.id() == null ? "" : entry.id();
                Map<String, String> metadata = new LinkedHashMap<>();
                metadata.put(ControlMetadata.VALUE, value);
                metadata.put(ControlMetadata.OPTIONS, currentOption(value));
                metadata.put(ControlMetadata.SIDE, direction.getName());
                metadata.put("configurator", configId);
                metadata.put("relative_face", face.getSerializedName());
                metadata.put("scope", "side");
                metadata.put("set", "handler_id");
                controls.add(new ControlDescriptor(
                        SIDE_PREFIX + configId + "." + direction.getName(),
                        "Side " + direction.getName() + " (" + configId + ")",
                        ControlKind.TEXT_FIELD, TEXT_ACTIONS, true, false, metadata));
            }
        }
    }

    private static ControlResult invokeSide(BlockEntity blockEntity, String controlId,
                                            Map<String, Object> args) {
        if (!(blockEntity instanceof ISideConfigurable configurable)) {
            return ControlResult.fail("PNEUMATICCRAFT_NO_SIDE_CONFIG",
                    "Machine does not implement ISideConfigurable");
        }
        String remainder = controlId.substring(SIDE_PREFIX.length());
        int dot = remainder.lastIndexOf('.');
        if (dot <= 0 || dot == remainder.length() - 1) {
            return ControlResult.fail("UNKNOWN_CONTROL",
                    "Malformed PneumaticCraft side control '" + controlId + "'");
        }
        String configId = remainder.substring(0, dot);
        String sideName = remainder.substring(dot + 1);
        Direction direction = Direction.byName(sideName);
        if (direction == null) {
            return ControlResult.fail("UNKNOWN_SIDE", "Unknown side '" + sideName + "'");
        }
        SideConfigurator<?> configurator = findConfigurator(configurable, configId);
        if (configurator == null) {
            return ControlResult.fail("UNKNOWN_CONFIGURATOR",
                    "Machine has no side configurator '" + configId + "'");
        }
        RelativeFace face = relativeFace(configurable, direction);
        String desired = firstString(args, "value", "text", "handler", "mode");
        if (desired == null || desired.isBlank()) {
            return ControlResult.fail("BAD_VALUE",
                    "A side handler id is required (for example 'none', 'item' or 'fluid')");
        }
        String target = desired.trim();
        ConnectionEntry<?> current = configurator.getEntry(face);
        String currentId = current == null ? "" : current.id();
        if (target.equalsIgnoreCase(currentId)) {
            return sideOk(controlId, configId, direction, face, currentId, false);
        }

        // The public API has no entry list. Cycle the real handler map until the requested id is
        // reached; if it never appears, restore the original handler before returning an error.
        boolean changed = false;
        for (int i = 0; i < SIDE_HANDLER_LIMIT; i++) {
            if (!configurator.handleButtonPress(configurator.getButtonTag(face), false)) {
                break;
            }
            ConnectionEntry<?> entry = configurator.getEntry(face);
            String id = entry == null ? "" : entry.id();
            if (target.equalsIgnoreCase(id)) {
                changed = true;
                break;
            }
        }
        if (!changed) {
            restoreHandler(configurator, face, currentId);
            return ControlResult.fail("UNKNOWN_HANDLER",
                    "Side handler '" + target + "' is not registered on this machine");
        }
        notifyChanged(blockEntity);
        return sideOk(controlId, configId, direction, face, target, true);
    }

    private static void restoreHandler(SideConfigurator<?> configurator, RelativeFace face,
                                       String originalId) {
        if (originalId == null) {
            return;
        }
        for (int i = 0; i < SIDE_HANDLER_LIMIT; i++) {
            ConnectionEntry<?> entry = configurator.getEntry(face);
            String id = entry == null ? "" : entry.id();
            if (originalId.equalsIgnoreCase(id)) {
                return;
            }
            if (!configurator.handleButtonPress(configurator.getButtonTag(face), false)) {
                return;
            }
        }
    }

    private static SideConfigurator<?> findConfigurator(ISideConfigurable configurable,
                                                        String id) {
        for (SideConfigurator<?> configurator : configurable.getSideConfigurators()) {
            if (configurator != null && id.equals(configurator.getID())) {
                return configurator;
            }
        }
        return null;
    }

    /**
     * Mirrors the rotation matrix in {@link SideConfigurator}: FRONT is {@code byIndex()},
     * BACK its opposite, LEFT the clockwise face and RIGHT the counter-clockwise face.
     */
    private static RelativeFace relativeFace(ISideConfigurable configurable, Direction side) {
        if (side == Direction.UP) {
            return RelativeFace.TOP;
        }
        if (side == Direction.DOWN) {
            return RelativeFace.BOTTOM;
        }
        Direction facing = configurable.byIndex();
        if (facing == null) {
            facing = Direction.NORTH;
        }
        if (side == facing) {
            return RelativeFace.FRONT;
        }
        if (side == facing.getOpposite()) {
            return RelativeFace.BACK;
        }
        if (side == facing.getClockWise()) {
            return RelativeFace.LEFT;
        }
        if (side == facing.getCounterClockWise()) {
            return RelativeFace.RIGHT;
        }
        return RelativeFace.FRONT;
    }

    private static ControlResult sideOk(String controlId, String configId, Direction side,
                                        RelativeFace face, String value, boolean changed) {
        Map<String, Object> data = new LinkedHashMap<>();
        data.put("control", controlId);
        data.put("configurator", configId);
        data.put("side", side.getName());
        data.put("relative_face", face.getSerializedName());
        data.put("value", value);
        data.put("changed", changed);
        return ControlResult.ok("side " + side.getName() + " (" + configId + ") -> " + value,
                data);
    }

    // ------------------------------------------------------------------ redstone

    private static void addRedstoneControls(List<ControlDescriptor> controls,
                                            BlockEntity blockEntity) {
        if (!(blockEntity instanceof IRedstoneControl<?> redstoneControl)) {
            return;
        }
        RedstoneController<?> controller = redstoneControl.getRedstoneController();
        if (controller == null) {
            return;
        }
        int count = controller.getModeCount();
        if (count <= 0) {
            return;
        }
        List<String> modes = new ArrayList<>();
        for (int i = 0; i < count; i++) {
            RedstoneController.RedstoneMode<?> mode = controller.getModeDetails(i);
            if (mode != null && mode.getId() != null) {
                modes.add(mode.getId());
            }
        }
        int current = controller.getCurrentMode();
        String currentId = current >= 0 && current < count
                ? controller.getModeDetails(current).getId() : "";
        Map<String, String> metadata = new LinkedHashMap<>();
        metadata.put(ControlMetadata.VALUE, currentId);
        metadata.put(ControlMetadata.OPTIONS, String.join(",", modes));
        metadata.put(ControlMetadata.SELECTED, Integer.toString(current));
        controls.add(new ControlDescriptor(REDSTONE, "Redstone mode",
                ControlKind.DROPDOWN, DROPDOWN_ACTIONS, true, false, metadata));

        Map<String, String> powerMetadata = new LinkedHashMap<>();
        powerMetadata.put(ControlMetadata.VALUE,
                Integer.toString(controller.getCurrentRedstonePower()));
        powerMetadata.put(ControlMetadata.UNIT, "signal");
        controls.add(new ControlDescriptor(PREFIX + "redstone.power", "Redstone signal",
                ControlKind.INDICATOR, Set.of(), true, false, powerMetadata));

        Map<String, String> runMetadata = new LinkedHashMap<>();
        runMetadata.put(ControlMetadata.VALUE, Boolean.toString(controller.shouldRun()));
        runMetadata.put(ControlMetadata.OPTIONS, "true,false");
        controls.add(new ControlDescriptor(PREFIX + "redstone.running",
                "Machine may run", ControlKind.INDICATOR, Set.of(), true, false,
                runMetadata));
    }

    private static ControlResult invokeRedstone(BlockEntity blockEntity,
                                                Map<String, Object> args) {
        if (!(blockEntity instanceof IRedstoneControl<?> redstoneControl)) {
            return ControlResult.fail("PNEUMATICCRAFT_NO_REDSTONE",
                    "Machine does not implement IRedstoneControl");
        }
        RedstoneController<?> controller = redstoneControl.getRedstoneController();
        if (controller == null) {
            return ControlResult.fail("PNEUMATICCRAFT_NO_REDSTONE",
                    "Machine has no redstone controller");
        }
        String text = firstString(args, "value", "text", "mode", "id");
        if (text == null || text.isBlank()) {
            return ControlResult.fail("BAD_VALUE", "A redstone mode id is required");
        }
        int target = indexOfMode(controller, text);
        if (target < 0) {
            return ControlResult.fail("BAD_VALUE",
                    "Unknown redstone mode '" + text + "'");
        }
        controller.setCurrentMode(target);
        notifyChanged(blockEntity);
        Map<String, Object> data = new LinkedHashMap<>();
        data.put("control", REDSTONE);
        data.put("value", controller.getModeDetails(target).getId());
        data.put("index", target);
        return ControlResult.ok("redstone mode -> " + data.get("value"), data);
    }

    private static int indexOfMode(RedstoneController<?> controller, String text) {
        try {
            int index = Integer.parseInt(text.trim());
            if (index >= 0 && index < controller.getModeCount()) {
                return index;
            }
        } catch (NumberFormatException ignored) {
            // Fall through to an id lookup.
        }
        for (int i = 0; i < controller.getModeCount(); i++) {
            RedstoneController.RedstoneMode<?> mode = controller.getModeDetails(i);
            if (mode != null && mode.getId() != null && mode.getId().equalsIgnoreCase(text)) {
                return i;
            }
        }
        return -1;
    }

    // ------------------------------------------------------------------ air / energy / upgrades

    private static void addAirControls(List<ControlDescriptor> controls, BlockEntity blockEntity) {
        if (!(blockEntity instanceof AbstractAirHandlingBlockEntity airHandling)) {
            return;
        }
        IAirHandler air = airHandling.getAirHandler(null);
        if (air == null) {
            return;
        }
        controls.add(indicator(PREFIX + "air.pressure", "Air pressure",
                Float.toString(air.getPressure()), "bar"));
        controls.add(indicator(PREFIX + "air.air", "Air amount",
                Integer.toString(air.getAir()), "mL"));
        controls.add(indicator(PREFIX + "air.volume", "Air volume",
                Integer.toString(air.getVolume()), "mL"));
        controls.add(indicator(PREFIX + "air.max_pressure", "Maximum pressure",
                Float.toString(air.maxPressure()), "bar"));
    }

    private static void addEnergyControls(List<ControlDescriptor> controls,
                                          BlockEntity blockEntity) {
        if (!(blockEntity instanceof AbstractPneumaticCraftBlockEntity machine)) {
            return;
        }
        IEnergyStorage energy = energyHandler(machine);
        if (energy == null) {
            return;
        }
        controls.add(indicator(PREFIX + "energy", "Energy stored",
                Integer.toString(energy.getEnergyStored()), "FE"));
        controls.add(indicator(PREFIX + "energy_capacity", "Energy capacity",
                Integer.toString(energy.getMaxEnergyStored()), "FE"));
    }

    private static void addUpgradeControls(List<ControlDescriptor> controls,
                                           BlockEntity blockEntity) {
        if (!(blockEntity instanceof AbstractPneumaticCraftBlockEntity machine)) {
            return;
        }
        IItemHandler upgrades = machine.getUpgradeHandler();
        if (upgrades == null) {
            return;
        }
        int filled = 0;
        List<ControlDescriptor> slots = new ArrayList<>();
        for (int i = 0; i < upgrades.getSlots(); i++) {
            ItemStack stack = upgrades.getStackInSlot(i);
            if (!stack.isEmpty()) {
                filled++;
            }
            Map<String, String> metadata = new LinkedHashMap<>();
            metadata.put(ControlMetadata.VALUE,
                    stack.isEmpty() ? ""
                            : BuiltInRegistries.ITEM.getKey(stack.getItem()).toString());
            metadata.put("count", Integer.toString(stack.getCount()));
            metadata.put("slot", Integer.toString(i));
            slots.add(new ControlDescriptor(PREFIX + "upgrade." + i,
                    "Upgrade slot " + i, ControlKind.INDICATOR, Set.of(), true, false,
                    metadata));
        }
        controls.add(indicator(PREFIX + "upgrade.count", "Installed upgrades",
                Integer.toString(filled), "items"));
        controls.addAll(slots);
    }

    private static IEnergyStorage energyHandler(AbstractPneumaticCraftBlockEntity machine) {
        IEnergyStorage handler = machine.getEnergyHandler(null);
        if (handler != null) {
            return handler;
        }
        for (Direction direction : Direction.values()) {
            handler = machine.getEnergyHandler(direction);
            if (handler != null) {
                return handler;
            }
        }
        return null;
    }

    private static ControlDescriptor indicator(String id, String label, String value,
                                                String unit) {
        Map<String, String> metadata = new LinkedHashMap<>();
        metadata.put(ControlMetadata.VALUE, value);
        metadata.put(ControlMetadata.UNIT, unit);
        return new ControlDescriptor(id, label, ControlKind.INDICATOR, Set.of(), true, false,
                metadata);
    }

    // ------------------------------------------------------------------ helpers

    private static void notifyChanged(BlockEntity blockEntity) {
        blockEntity.setChanged();
        if (blockEntity instanceof AbstractPneumaticCraftBlockEntity machine) {
            machine.sendDescriptionPacket();
        }
    }

    private static String currentOption(String value) {
        return value == null || value.isBlank() ? "none" : value;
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

    private static String describeError(RuntimeException error) {
        return error.getClass().getSimpleName()
                + (error.getMessage() == null ? "" : ": " + error.getMessage());
    }
}
