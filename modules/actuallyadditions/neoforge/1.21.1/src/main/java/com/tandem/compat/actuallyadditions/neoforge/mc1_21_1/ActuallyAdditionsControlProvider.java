package com.tandem.compat.actuallyadditions.neoforge.mc1_21_1;

import com.tandem.api.ControlAction;
import com.tandem.api.ControlDescriptor;
import com.tandem.api.ControlKind;
import com.tandem.api.ControlResult;
import com.tandem.api.MachineContext;
import com.tandem.api.MachineControlProvider;
import de.ellpeck.actuallyadditions.mod.tile.TileEntityBase;
import de.ellpeck.actuallyadditions.mod.tile.TileEntityCrusher;
import de.ellpeck.actuallyadditions.mod.tile.TileEntityInventoryBase;
import de.ellpeck.actuallyadditions.mod.util.ItemStackHandlerAA;
import net.minecraft.core.Direction;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.world.item.ItemStack;
import net.neoforged.neoforge.energy.IEnergyStorage;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;

/**
 * Tandem controls for Actually Additions machines (1.21.1, NeoForge).
 *
 * <p>Actually Additions exposes its machine state through public block-entity fields and the
 * NeoForge capability getters on {@link TileEntityBase}. This adapter uses
 * {@link TileEntityBase#getEnergyStorage(Direction)}, {@link TileEntityBase#isPulseMode},
 * {@link TileEntityBase#stopFromDropping}, {@link TileEntityBase#isRedstoneToggle()},
 * {@link TileEntityBase#respondsToPulses()} and the public slot list of
 * {@link TileEntityInventoryBase}. There is no public per-side IO mode API in 1.3.x, so sides are
 * reported read-only instead of guessing an internal mapping. No NBT is read or written.</p>
 */
final class ActuallyAdditionsControlProvider implements MachineControlProvider {
    private static final String PREFIX = "actuallyadditions.";
    private static final String STATUS = PREFIX + "status";
    private static final String ENERGY = PREFIX + "energy";
    private static final String PULSE_MODE = PREFIX + "pulse_mode";
    private static final String STOP_DROPPING = PREFIX + "stop_dropping";
    private static final String SIDE_PREFIX = PREFIX + "side.";
    private static final String INVENTORY_PREFIX = PREFIX + "inventory.";
    private static final String CRUSHER_AUTO_SPLIT = PREFIX + "crusher.auto_split";

    private static final Set<ControlAction> TOGGLE_ACTIONS =
            Set.of(ControlAction.CLICK, ControlAction.SET_VALUE, ControlAction.SELECT);

    private final String providerId;
    private final String targetModId;
    private final String adapterVersion;
    private final String compiledApiVersion;

    ActuallyAdditionsControlProvider(String providerId, String targetModId,
                                     String adapterVersion, String compiledApiVersion) {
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
        return context != null && context.blockEntity(TileEntityBase.class) != null;
    }

    @Override
    public List<ControlDescriptor> describe(MachineContext context) {
        TileEntityBase tile = context == null ? null : context.blockEntity(TileEntityBase.class);
        if (tile == null) {
            return List.of();
        }
        List<ControlDescriptor> controls = new ArrayList<>();
        controls.add(statusControl(tile));
        controls.add(energyControl(tile));
        controls.add(pulseModeControl(tile));
        controls.add(stopDroppingControl(tile));

        for (Direction side : Direction.values()) {
            controls.add(sideControl(tile, side));
        }

        if (tile instanceof TileEntityInventoryBase inventory && inventory.inv != null) {
            ItemStackHandlerAA handler = inventory.inv;
            for (int slot = 0; slot < handler.getSlots(); slot++) {
                controls.add(inventoryControl(slot, handler.getStackInSlot(slot)));
            }
        }

        if (tile instanceof TileEntityCrusher crusher) {
            Map<String, String> metadata = new LinkedHashMap<>();
            metadata.put("value", Boolean.toString(crusher.isAutoSplit));
            metadata.put("options", "true,false");
            metadata.put("scope", "machine");
            controls.add(new ControlDescriptor(CRUSHER_AUTO_SPLIT, "Crusher auto split",
                    ControlKind.TOGGLE, TOGGLE_ACTIONS, true, false, metadata));
            Map<String, String> doubleMetadata = new LinkedHashMap<>();
            doubleMetadata.put("value", Boolean.toString(crusher.isDouble));
            controls.add(new ControlDescriptor(PREFIX + "crusher.double", "Crusher double mode",
                    ControlKind.INDICATOR, Set.of(), true, false, doubleMetadata));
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
        TileEntityBase tile = context.blockEntity(TileEntityBase.class);
        if (tile == null) {
            return ControlResult.fail("ACTUALLYADDITIONS_NOT_A_TILE",
                    "Block entity is not an Actually Additions machine");
        }
        Map<String, Object> args = arguments == null ? Map.of() : arguments;
        try {
            if (STATUS.equals(controlId) || ENERGY.equals(controlId)
                    || controlId.startsWith(SIDE_PREFIX)
                    || controlId.startsWith(INVENTORY_PREFIX)
                    || (PREFIX + "crusher.double").equals(controlId)) {
                return ControlResult.fail("READ_ONLY", "Control '" + controlId + "' is read-only");
            }
            if (PULSE_MODE.equals(controlId)) {
                Boolean desired = desiredBoolean(args, tile.isPulseMode);
                if (desired == null) {
                    return ControlResult.fail("BAD_VALUE", "Expected true/false");
                }
                tile.isPulseMode = desired;
                tile.setChanged();
                tile.sendUpdate();
                return ok(controlId, "pulse mode", desired);
            }
            if (STOP_DROPPING.equals(controlId)) {
                Boolean desired = desiredBoolean(args, tile.stopFromDropping);
                if (desired == null) {
                    return ControlResult.fail("BAD_VALUE", "Expected true/false");
                }
                tile.stopFromDropping = desired;
                tile.setChanged();
                tile.sendUpdate();
                return ok(controlId, "stop dropping", desired);
            }
            if (CRUSHER_AUTO_SPLIT.equals(controlId)) {
                if (!(tile instanceof TileEntityCrusher crusher)) {
                    return ControlResult.fail("ACTUALLYADDITIONS_NOT_CRUSHER",
                            "Machine is not a crusher");
                }
                Boolean desired = desiredBoolean(args, crusher.isAutoSplit);
                if (desired == null) {
                    return ControlResult.fail("BAD_VALUE", "Expected true/false");
                }
                crusher.isAutoSplit = desired;
                crusher.setChanged();
                crusher.sendUpdate();
                return ok(controlId, "crusher auto split", desired);
            }
        } catch (RuntimeException error) {
            return ControlResult.fail("ACTUALLYADDITIONS_ERROR",
                    error.getClass().getSimpleName()
                            + (error.getMessage() == null ? "" : ": " + error.getMessage()));
        }
        return ControlResult.fail("UNKNOWN_CONTROL",
                "Unknown Actually Additions control '" + controlId + "'");
    }

    private static ControlResult ok(String controlId, String label, boolean value) {
        Map<String, Object> data = new LinkedHashMap<>();
        data.put("control", controlId);
        data.put("value", value);
        return ControlResult.ok(label + " -> " + value, data);
    }

    private static ControlDescriptor statusControl(TileEntityBase tile) {
        Map<String, String> metadata = new LinkedHashMap<>();
        metadata.put("redstone_powered", Boolean.toString(tile.isRedstonePowered));
        metadata.put("pulse_mode", Boolean.toString(tile.isPulseMode));
        metadata.put("redstone_toggle", Boolean.toString(tile.isRedstoneToggle()));
        metadata.put("responds_to_pulses", Boolean.toString(tile.respondsToPulses()));
        metadata.put("stop_dropping", Boolean.toString(tile.stopFromDropping));
        metadata.put("item_sides", presentSides(tile, Kind.ITEM));
        metadata.put("energy_sides", presentSides(tile, Kind.ENERGY));
        metadata.put("fluid_sides", presentSides(tile, Kind.FLUID));
        return new ControlDescriptor(STATUS, "Machine status", ControlKind.INDICATOR,
                Set.of(), true, false, metadata);
    }

    private static ControlDescriptor energyControl(TileEntityBase tile) {
        IEnergyStorage storage = firstEnergy(tile);
        Map<String, String> metadata = new LinkedHashMap<>();
        metadata.put("value", Integer.toString(storage == null ? 0 : storage.getEnergyStored()));
        metadata.put("capacity", Integer.toString(storage == null ? 0 : storage.getMaxEnergyStored()));
        metadata.put("unit", "FE");
        return new ControlDescriptor(ENERGY, "Energy buffer", ControlKind.INDICATOR,
                Set.of(), storage != null, false, metadata);
    }

    private static ControlDescriptor pulseModeControl(TileEntityBase tile) {
        Map<String, String> metadata = new LinkedHashMap<>();
        metadata.put("value", Boolean.toString(tile.isPulseMode));
        metadata.put("options", "true,false");
        metadata.put("enabled", Boolean.toString(tile.respondsToPulses()));
        return new ControlDescriptor(PULSE_MODE, "Redstone pulse mode", ControlKind.TOGGLE,
                TOGGLE_ACTIONS, tile.isRedstoneToggle(), false, metadata);
    }

    private static ControlDescriptor stopDroppingControl(TileEntityBase tile) {
        Map<String, String> metadata = new LinkedHashMap<>();
        metadata.put("value", Boolean.toString(tile.stopFromDropping));
        metadata.put("options", "true,false");
        return new ControlDescriptor(STOP_DROPPING, "Stop dropping items", ControlKind.TOGGLE,
                TOGGLE_ACTIONS, true, false, metadata);
    }

    private static ControlDescriptor sideControl(TileEntityBase tile, Direction side) {
        boolean item = tile.getItemHandler(side) != null;
        boolean energy = tile.getEnergyStorage(side) != null;
        boolean fluid = tile.getFluidHandler(side) != null;
        Map<String, String> metadata = new LinkedHashMap<>();
        metadata.put("side", side.getName());
        metadata.put("item", Boolean.toString(item));
        metadata.put("energy", Boolean.toString(energy));
        metadata.put("fluid", Boolean.toString(fluid));
        return new ControlDescriptor(SIDE_PREFIX + side.getName(), "Side " + side.getName(),
                ControlKind.INDICATOR, Set.of(), item || energy || fluid, false, metadata);
    }

    private static ControlDescriptor inventoryControl(int slot, ItemStack stack) {
        Map<String, String> metadata = new LinkedHashMap<>();
        metadata.put("slot", Integer.toString(slot));
        metadata.put("value", stack.isEmpty() ? ""
                : BuiltInRegistries.ITEM.getKey(stack.getItem()).toString());
        metadata.put("count", Integer.toString(stack.getCount()));
        return new ControlDescriptor(INVENTORY_PREFIX + slot, "Inventory slot " + slot,
                ControlKind.INDICATOR, Set.of(), true, false, metadata);
    }

    private enum Kind {
        ITEM, ENERGY, FLUID
    }

    private static String presentSides(TileEntityBase tile, Kind kind) {
        List<String> sides = new ArrayList<>();
        for (Direction side : Direction.values()) {
            boolean present = switch (kind) {
                case ITEM -> tile.getItemHandler(side) != null;
                case ENERGY -> tile.getEnergyStorage(side) != null;
                case FLUID -> tile.getFluidHandler(side) != null;
            };
            if (present) {
                sides.add(side.getName());
            }
        }
        return String.join(",", sides);
    }

    private static IEnergyStorage firstEnergy(TileEntityBase tile) {
        for (Direction side : Direction.values()) {
            IEnergyStorage storage = tile.getEnergyStorage(side);
            if (storage != null) {
                return storage;
            }
        }
        return null;
    }

    private static Boolean desiredBoolean(Map<String, Object> args, boolean current) {
        Object raw = null;
        for (String key : List.of("value", "enabled", "state", "text", "mode")) {
            if (args.containsKey(key)) {
                raw = args.get(key);
                break;
            }
        }
        if (raw == null) {
            return !current;
        }
        if (raw instanceof Boolean bool) {
            return bool;
        }
        if (raw instanceof Number number) {
            return number.intValue() != 0;
        }
        String text = String.valueOf(raw).trim().toLowerCase(Locale.ROOT);
        if (text.isEmpty() || "toggle".equals(text) || "cycle".equals(text)) {
            return !current;
        }
        if ("true".equals(text) || "on".equals(text) || "yes".equals(text) || "1".equals(text)
                || "enable".equals(text) || "enabled".equals(text)) {
            return true;
        }
        if ("false".equals(text) || "off".equals(text) || "no".equals(text) || "0".equals(text)
                || "disable".equals(text) || "disabled".equals(text)) {
            return false;
        }
        return null;
    }
}
