package com.tandem.compat.mekmm.neoforge.mc1_21_1;

import com.jerry.mekaf.common.tile.factory.TileEntityAdvancedFactoryBase;
import com.jerry.meklm.common.tile.INotNeedConfig;
import com.tandem.api.ControlAction;
import com.tandem.api.ControlDescriptor;
import com.tandem.api.ControlKind;
import com.tandem.api.ControlMetadata;
import com.tandem.api.ControlResult;
import com.tandem.api.MachineContext;
import com.tandem.api.MachineControlProvider;
import mekanism.api.chemical.IChemicalTank;
import mekanism.api.energy.IEnergyContainer;
import mekanism.api.fluid.IExtendedFluidTank;
import mekanism.api.inventory.IInventorySlot;
import mekanism.common.tile.base.TileEntityMekanism;
import mekanism.common.tile.interfaces.IRedstoneControl;
import net.minecraft.core.Direction;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.entity.BlockEntity;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;

/**
 * Tandem controls for Mekanism: MoreMachine 1.2.x (NeoForge 1.21.1).
 *
 * <p>MoreMachine machines extend Mekanism's configurable machine base, so the generic Mekanism
 * adapter (or any other provider that understands {@code ISideConfiguration}) already covers side
 * IO and ejector controls. This adapter adds the MoreMachine-specific state that the generic
 * adapter cannot see:</p>
 * <ul>
 *   <li>advanced factory activity, per-process progress, sorting and tick requirements;</li>
 *   <li>large machine config-needed state;</li>
 *   <li>inherited Mekanism energy/fluid/chemical/inventory readouts and redstone mode.</li>
 * </ul>
 *
 * <p>MekanismGenerators is intentionally not covered. No NBT is read or written; the API is the
 * public server-side tile API used by the machine itself.</p>
 */
final class MekmmControlProvider implements MachineControlProvider {
    private static final String PREFIX = "mekmm.";
    private static final String REDSTONE = PREFIX + "redstone";
    private static final String SORTING = PREFIX + "sorting";
    private static final String PROGRESS_PREFIX = PREFIX + "progress.";

    private static final Set<ControlAction> DROPDOWN_ACTIONS =
            Set.of(ControlAction.SELECT, ControlAction.SET_VALUE, ControlAction.SUBMIT);
    private static final Set<ControlAction> TOGGLE_ACTIONS =
            Set.of(ControlAction.CLICK, ControlAction.SET_VALUE, ControlAction.SELECT);

    private final String providerId;
    private final String targetModId;
    private final String adapterVersion;
    private final String compiledApiVersion;

    MekmmControlProvider(String providerId, String targetModId, String adapterVersion,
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
        return blockEntity instanceof TileEntityAdvancedFactoryBase<?>
                || blockEntity instanceof INotNeedConfig;
    }

    @Override
    public List<ControlDescriptor> describe(MachineContext context) {
        BlockEntity blockEntity = context == null ? null
                : context.blockEntity(BlockEntity.class);
        if (!(blockEntity instanceof TileEntityMekanism machine)) {
            return List.of();
        }
        List<ControlDescriptor> controls = new ArrayList<>();
        try {
            addCommonControls(controls, machine);
            if (machine instanceof TileEntityAdvancedFactoryBase<?> factory) {
                addFactoryControls(controls, factory);
            }
            if (machine instanceof INotNeedConfig notNeedConfig) {
                Map<String, String> metadata = new LinkedHashMap<>();
                metadata.put(ControlMetadata.VALUE, Boolean.toString(!notNeedConfig.notNeedConfig()));
                metadata.put(ControlMetadata.OPTIONS, "true,false");
                controls.add(new ControlDescriptor(PREFIX + "config_needed",
                        "Configuration needed", ControlKind.INDICATOR, Set.of(), true, false,
                        metadata));
            }
        } catch (RuntimeException ignored) {
            // A single missing tank/container must not hide the rest of the controls.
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
        if (!(blockEntity instanceof TileEntityMekanism machine)) {
            return ControlResult.fail("MEKMM_NO_MACHINE",
                    "Block entity is not a Mekanism MoreMachine machine");
        }
        Map<String, Object> args = arguments == null ? Map.of() : arguments;
        try {
            if (REDSTONE.equals(controlId)) {
                return invokeRedstone(machine, args);
            }
            if (SORTING.equals(controlId) && machine instanceof TileEntityAdvancedFactoryBase<?> factory) {
                return invokeSorting(factory, args);
            }
            if (controlId.startsWith(PREFIX)) {
                return ControlResult.fail("READ_ONLY", "This MoreMachine control is read-only");
            }
        } catch (RuntimeException error) {
            return ControlResult.fail("MEKMM_ERROR", describeError(error));
        }
        return ControlResult.fail("UNKNOWN_CONTROL",
                "Unknown MoreMachine control '" + controlId + "'");
    }

    // ------------------------------------------------------------------ common

    private static void addCommonControls(List<ControlDescriptor> controls,
                                          TileEntityMekanism machine) {
        Map<String, String> active = new LinkedHashMap<>();
        active.put(ControlMetadata.VALUE, Boolean.toString(machine.getActive()));
        active.put(ControlMetadata.OPTIONS, "true,false");
        controls.add(new ControlDescriptor(PREFIX + "active", "Machine active",
                ControlKind.INDICATOR, Set.of(), true, false, active));

        Map<String, String> facing = new LinkedHashMap<>();
        Direction direction = machine.getDirection();
        facing.put(ControlMetadata.VALUE, direction == null ? "unknown" : direction.getName());
        facing.put(ControlMetadata.SIDE, direction == null ? "unknown" : direction.getName());
        controls.add(new ControlDescriptor(PREFIX + "facing", "Machine facing",
                ControlKind.INDICATOR, Set.of(), true, false, facing));

        IRedstoneControl.RedstoneControl current = machine.getControlType();
        if (current != null) {
            Map<String, String> metadata = new LinkedHashMap<>();
            metadata.put(ControlMetadata.VALUE, current.getSerializedName());
            metadata.put(ControlMetadata.OPTIONS, redstoneOptions(machine));
            controls.add(new ControlDescriptor(REDSTONE, "Redstone control",
                    ControlKind.DROPDOWN, DROPDOWN_ACTIONS, true, false, metadata));
        }
        Map<String, String> powered = new LinkedHashMap<>();
        powered.put(ControlMetadata.VALUE, Boolean.toString(machine.isPowered()));
        powered.put(ControlMetadata.OPTIONS, "true,false");
        controls.add(new ControlDescriptor(PREFIX + "powered", "Redstone powered",
                ControlKind.INDICATOR, Set.of(), true, false, powered));

        long energy = 0L;
        long energyCapacity = 0L;
        for (IEnergyContainer container : safe(machine.getEnergyContainers(null))) {
            energy += container.getEnergy();
            energyCapacity += container.getMaxEnergy();
        }
        if (energyCapacity > 0L) {
            controls.add(indicator(PREFIX + "energy", "Energy stored",
                    Long.toString(energy), "FE"));
            controls.add(indicator(PREFIX + "energy_capacity", "Energy capacity",
                    Long.toString(energyCapacity), "FE"));
        }

        long fluid = 0L;
        long fluidCapacity = 0L;
        for (IExtendedFluidTank tank : safe(machine.getFluidTanks(null))) {
            fluid += tank.getFluidAmount();
            fluidCapacity += tank.getCapacity();
        }
        if (fluidCapacity > 0L) {
            controls.add(indicator(PREFIX + "fluid", "Stored fluid",
                    Long.toString(fluid), "mB"));
            controls.add(indicator(PREFIX + "fluid_capacity", "Fluid capacity",
                    Long.toString(fluidCapacity), "mB"));
        }

        long chemical = 0L;
        long chemicalCapacity = 0L;
        for (IChemicalTank tank : safe(machine.getChemicalTanks(null))) {
            chemical += tank.getStored();
            chemicalCapacity += tank.getCapacity();
        }
        if (chemicalCapacity > 0L) {
            controls.add(indicator(PREFIX + "chemical", "Stored chemical",
                    Long.toString(chemical), "mB"));
            controls.add(indicator(PREFIX + "chemical_capacity", "Chemical capacity",
                    Long.toString(chemicalCapacity), "mB"));
        }

        int filled = 0;
        int slots = 0;
        for (IInventorySlot slot : safe(machine.getInventorySlots(null))) {
            slots++;
            ItemStack stack = slot.getStack();
            if (stack != null && !stack.isEmpty()) {
                filled++;
            }
        }
        if (slots > 0) {
            Map<String, String> metadata = new LinkedHashMap<>();
            metadata.put(ControlMetadata.VALUE, Integer.toString(filled));
            metadata.put("slots", Integer.toString(slots));
            metadata.put(ControlMetadata.UNIT, "slots");
            controls.add(new ControlDescriptor(PREFIX + "items", "Filled inventory slots",
                    ControlKind.INDICATOR, Set.of(), true, false, metadata));
        }
    }

    // ------------------------------------------------------------------ advanced factories

    private static void addFactoryControls(List<ControlDescriptor> controls,
                                           TileEntityAdvancedFactoryBase<?> factory) {
        int[] progress = factory.progress;
        int max = factory.getTicksRequired();
        if (progress != null) {
            for (int i = 0; i < progress.length; i++) {
                Map<String, String> metadata = new LinkedHashMap<>();
                metadata.put(ControlMetadata.VALUE, Integer.toString(progress[i]));
                metadata.put("max", Integer.toString(max));
                metadata.put(ControlMetadata.UNIT, "ticks");
                metadata.put("process", Integer.toString(i));
                controls.add(new ControlDescriptor(PROGRESS_PREFIX + i,
                        "Process " + i + " progress", ControlKind.INDICATOR, Set.of(),
                        true, false, metadata));
            }
        }
        Map<String, String> sorting = new LinkedHashMap<>();
        sorting.put(ControlMetadata.VALUE, Boolean.toString(factory.isSorting()));
        sorting.put(ControlMetadata.OPTIONS, "true,false");
        controls.add(new ControlDescriptor(SORTING, "Auto-sort output",
                ControlKind.TOGGLE, TOGGLE_ACTIONS, true, false, sorting));

        controls.add(indicator(PREFIX + "ticks_required", "Ticks required",
                Integer.toString(max), "ticks"));
        controls.add(indicator(PREFIX + "operations_per_tick", "Operations per tick",
                Integer.toString(factory.getOperationsPerTick()), "operations"));
        controls.add(indicator(PREFIX + "last_usage", "Last energy usage",
                Long.toString(factory.getLastUsage()), "FE/t"));
        controls.add(indicator(PREFIX + "recipe_energy", "Recipe energy required",
                Long.toString(factory.getRecipeEnergyRequired()), "FE"));
        controls.add(indicator(PREFIX + "factory_type", "Advanced factory type",
                factory.getAdvancedFactoryType() == null ? "unknown"
                        : factory.getAdvancedFactoryType().name().toLowerCase(Locale.ROOT),
                "type"));
    }

    private ControlResult invokeSorting(TileEntityAdvancedFactoryBase<?> factory,
                                        Map<String, Object> args) {
        boolean current = factory.isSorting();
        Boolean desired = desiredBoolean(args, current);
        if (desired == null) {
            return ControlResult.fail("BAD_VALUE", "Expected true/false");
        }
        if (desired != current) {
            factory.toggleSorting();
        }
        factory.setChanged();
        Map<String, Object> data = new LinkedHashMap<>();
        data.put("control", SORTING);
        data.put("value", desired);
        return ControlResult.ok("auto-sort -> " + desired, data);
    }

    // ------------------------------------------------------------------ redstone

    private ControlResult invokeRedstone(TileEntityMekanism machine,
                                         Map<String, Object> args) {
        IRedstoneControl.RedstoneControl current = machine.getControlType();
        if (current == null) {
            return ControlResult.fail("MEKMM_NO_REDSTONE",
                    "Machine has no redstone control type");
        }
        String text = firstString(args, "value", "text", "mode");
        IRedstoneControl.RedstoneControl mode = parseRedstone(text);
        if (mode == null) {
            return ControlResult.fail("BAD_VALUE",
                    "Expected one of " + optionNames(IRedstoneControl.RedstoneControl.values()));
        }
        if (!machine.supportsMode(mode)) {
            return ControlResult.fail("UNSUPPORTED_VALUE",
                    "Redstone mode " + mode.getSerializedName() + " is not supported");
        }
        machine.setControlType(mode);
        machine.setChanged();
        Map<String, Object> data = new LinkedHashMap<>();
        data.put("control", REDSTONE);
        data.put("value", mode.getSerializedName());
        return ControlResult.ok("redstone control -> " + mode.getSerializedName(), data);
    }

    private static String redstoneOptions(TileEntityMekanism machine) {
        StringBuilder builder = new StringBuilder();
        for (IRedstoneControl.RedstoneControl mode
                : IRedstoneControl.RedstoneControl.values()) {
            if (!machine.supportsMode(mode)) {
                continue;
            }
            if (builder.length() > 0) {
                builder.append(',');
            }
            builder.append(mode.getSerializedName());
        }
        return builder.toString();
    }

    private static IRedstoneControl.RedstoneControl parseRedstone(String text) {
        if (text == null) {
            return null;
        }
        for (IRedstoneControl.RedstoneControl mode
                : IRedstoneControl.RedstoneControl.values()) {
            if (mode.getSerializedName().equalsIgnoreCase(text)
                    || mode.name().equalsIgnoreCase(text)) {
                return mode;
            }
        }
        return null;
    }

    // ------------------------------------------------------------------ helpers

    private static <T> List<T> safe(List<T> list) {
        return list == null ? List.of() : list;
    }

    private static ControlDescriptor indicator(String id, String label, String value,
                                                String unit) {
        Map<String, String> metadata = new LinkedHashMap<>();
        metadata.put(ControlMetadata.VALUE, value);
        metadata.put(ControlMetadata.UNIT, unit);
        return new ControlDescriptor(id, label, ControlKind.INDICATOR, Set.of(), true, false,
                metadata);
    }

    private static String optionNames(Enum<?>[] values) {
        StringBuilder builder = new StringBuilder();
        for (Enum<?> value : values) {
            if (builder.length() > 0) {
                builder.append(',');
            }
            builder.append(value.name());
        }
        return builder.toString();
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
        if ("true".equals(text) || "on".equals(text) || "yes".equals(text)
                || "1".equals(text) || "enable".equals(text) || "enabled".equals(text)) {
            return true;
        }
        if ("false".equals(text) || "off".equals(text) || "no".equals(text)
                || "0".equals(text) || "disable".equals(text) || "disabled".equals(text)) {
            return false;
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

    private static String describeError(RuntimeException error) {
        return error.getClass().getSimpleName()
                + (error.getMessage() == null ? "" : ": " + error.getMessage());
    }
}
