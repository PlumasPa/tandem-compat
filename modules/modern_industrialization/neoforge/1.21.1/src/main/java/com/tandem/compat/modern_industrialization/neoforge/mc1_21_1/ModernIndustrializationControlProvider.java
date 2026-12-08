package com.tandem.compat.modern_industrialization.neoforge.mc1_21_1;

import aztech.modern_industrialization.machines.MachineBlockEntity;
import aztech.modern_industrialization.machines.components.CrafterComponent;
import aztech.modern_industrialization.machines.components.EnergyComponent;
import aztech.modern_industrialization.machines.components.IsActiveComponent;
import aztech.modern_industrialization.machines.components.MachineInventoryComponent;
import aztech.modern_industrialization.machines.components.OrientationComponent;
import aztech.modern_industrialization.machines.components.OverdriveComponent;
import aztech.modern_industrialization.machines.components.RedstoneControlComponent;
import aztech.modern_industrialization.machines.components.UpgradeComponent;
import com.tandem.api.ControlAction;
import com.tandem.api.ControlDescriptor;
import com.tandem.api.ControlKind;
import com.tandem.api.ControlMetadata;
import com.tandem.api.ControlResult;
import com.tandem.api.MachineContext;
import com.tandem.api.MachineControlProvider;
import net.minecraft.core.Direction;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.entity.BlockEntity;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;

/**
 * Tandem controls for Modern Industrialization 2.4.x (NeoForge 1.21.1).
 *
 * <p>MI machines use a single output side plus item/fluid auto-extract switches, not a full
 * arbitrary side map. The adapter exposes exactly that public {@link OrientationComponent} state,
 * plus the components the server already tracks:</p>
 * <ul>
 *   <li>{@link OrientationComponent} &mdash; facing, output side, item/fluid auto-extract;</li>
 *   <li>{@link IsActiveComponent}, {@link RedstoneControlComponent} &mdash; active/redstone state;</li>
 *   <li>{@link EnergyComponent}, {@link CrafterComponent} &mdash; energy and recipe progress;</li>
 *   <li>{@link MachineInventoryComponent}, {@link UpgradeComponent} &mdash; inventory and upgrade
 *       readouts.</li>
 * </ul>
 *
 * <p>Because Extended Industrialization and Industrialization Overdrive register subclasses of
 * {@link MachineBlockEntity}, the same provider covers those addon machines without a second
 * module. No NBT is read or written; no GUI packet is forged.</p>
 */
final class ModernIndustrializationControlProvider implements MachineControlProvider {
    private static final String PREFIX = "modern_industrialization.";
    private static final String OUTPUT_SIDE = PREFIX + "output_side";
    private static final String EXTRACT_ITEMS = PREFIX + "extract_items";
    private static final String EXTRACT_FLUIDS = PREFIX + "extract_fluids";

    private static final Set<ControlAction> DROPDOWN_ACTIONS =
            Set.of(ControlAction.SELECT, ControlAction.SET_VALUE, ControlAction.SUBMIT);
    private static final Set<ControlAction> TOGGLE_ACTIONS =
            Set.of(ControlAction.CLICK, ControlAction.SET_VALUE, ControlAction.SELECT);

    private final String providerId;
    private final String targetModId;
    private final String adapterVersion;
    private final String compiledApiVersion;

    ModernIndustrializationControlProvider(String providerId, String targetModId,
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
        if (context == null) {
            return false;
        }
        return context.blockEntity(MachineBlockEntity.class) != null;
    }

    @Override
    public List<ControlDescriptor> describe(MachineContext context) {
        MachineBlockEntity machine = context == null ? null
                : context.blockEntity(MachineBlockEntity.class);
        if (machine == null) {
            return List.of();
        }
        List<ControlDescriptor> controls = new ArrayList<>();
        try {
            addOrientationControls(controls, machine);
            addStateControls(controls, machine);
            addEnergyControls(controls, machine);
            addProgressControls(controls, machine);
            addInventoryControls(controls, machine);
            addUpgradeControls(controls, machine);
        } catch (RuntimeException ignored) {
            // A single missing component must not hide the rest of the controls.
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
        MachineBlockEntity machine = context.blockEntity(MachineBlockEntity.class);
        if (machine == null) {
            return ControlResult.fail("MI_NO_MACHINE",
                    "Block entity is not a Modern Industrialization machine");
        }
        Map<String, Object> args = arguments == null ? Map.of() : arguments;
        try {
            if (OUTPUT_SIDE.equals(controlId)) {
                return invokeOutputSide(machine, args);
            }
            if (EXTRACT_ITEMS.equals(controlId)) {
                return invokeExtract(machine, true, args);
            }
            if (EXTRACT_FLUIDS.equals(controlId)) {
                return invokeExtract(machine, false, args);
            }
        } catch (RuntimeException error) {
            return ControlResult.fail("MI_ERROR", describeError(error));
        }
        return ControlResult.fail("UNKNOWN_CONTROL",
                "Unknown Modern Industrialization control '" + controlId + "'");
    }

    // ------------------------------------------------------------------ orientation

    private static void addOrientationControls(List<ControlDescriptor> controls,
                                               MachineBlockEntity machine) {
        OrientationComponent orientation = machine.orientation;
        if (orientation == null) {
            return;
        }
        if (orientation.params.hasFacing) {
            Map<String, String> metadata = new LinkedHashMap<>();
            metadata.put(ControlMetadata.VALUE, sideName(orientation.facingDirection));
            metadata.put(ControlMetadata.SIDE, sideName(orientation.facingDirection));
            controls.add(new ControlDescriptor(PREFIX + "facing", "Machine facing",
                    ControlKind.INDICATOR, Set.of(), true, false, metadata));
        }
        if (orientation.params.hasOutput) {
            Map<String, String> metadata = new LinkedHashMap<>();
            metadata.put(ControlMetadata.VALUE, sideName(orientation.outputDirection));
            metadata.put(ControlMetadata.OPTIONS, sideOptions(orientation.params.canBeVertical));
            metadata.put(ControlMetadata.SIDE, sideName(orientation.outputDirection));
            metadata.put("scope", "output");
            controls.add(new ControlDescriptor(OUTPUT_SIDE, "Output side",
                    ControlKind.DROPDOWN, DROPDOWN_ACTIONS, true, false, metadata));
        }
        if (orientation.params.hasExtractItems) {
            controls.add(toggle(EXTRACT_ITEMS, "Auto-extract items",
                    orientation.extractItems, "item"));
        }
        if (orientation.params.hasExtractFluids) {
            controls.add(toggle(EXTRACT_FLUIDS, "Auto-extract fluids",
                    orientation.extractFluids, "fluid"));
        }
    }

    private ControlResult invokeOutputSide(MachineBlockEntity machine, Map<String, Object> args) {
        OrientationComponent orientation = machine.orientation;
        if (orientation == null || !orientation.params.hasOutput) {
            return ControlResult.fail("MI_NO_OUTPUT_SIDE",
                    "This machine has no configurable output side");
        }
        String text = firstString(args, "value", "text", "side");
        Direction side = Direction.byName(text == null ? "" : text.trim().toLowerCase(Locale.ROOT));
        if (side == null) {
            return ControlResult.fail("BAD_VALUE", "Unknown side '" + text + "'");
        }
        if (!orientation.params.canBeVertical
                && (side == Direction.UP || side == Direction.DOWN)) {
            return ControlResult.fail("BAD_VALUE",
                    "This machine only accepts horizontal output sides");
        }
        orientation.outputDirection = side;
        machine.setChanged();
        machine.sync();
        Map<String, Object> data = new LinkedHashMap<>();
        data.put("control", OUTPUT_SIDE);
        data.put("value", sideName(side));
        return ControlResult.ok("output side -> " + sideName(side), data);
    }

    private ControlResult invokeExtract(MachineBlockEntity machine, boolean items,
                                        Map<String, Object> args) {
        OrientationComponent orientation = machine.orientation;
        if (orientation == null) {
            return ControlResult.fail("MI_NO_ORIENTATION",
                    "Machine has no orientation component");
        }
        if (items && !orientation.params.hasExtractItems) {
            return ControlResult.fail("MI_NO_ITEM_EXTRACT",
                    "This machine has no item auto-extract switch");
        }
        if (!items && !orientation.params.hasExtractFluids) {
            return ControlResult.fail("MI_NO_FLUID_EXTRACT",
                    "This machine has no fluid auto-extract switch");
        }
        boolean current = items ? orientation.extractItems : orientation.extractFluids;
        Boolean desired = desiredBoolean(args, current);
        if (desired == null) {
            return ControlResult.fail("BAD_VALUE", "Expected true/false");
        }
        if (items) {
            orientation.extractItems = desired;
        } else {
            orientation.extractFluids = desired;
        }
        machine.setChanged();
        machine.sync();
        Map<String, Object> data = new LinkedHashMap<>();
        data.put("control", items ? EXTRACT_ITEMS : EXTRACT_FLUIDS);
        data.put("value", desired);
        return ControlResult.ok((items ? "item" : "fluid") + " auto-extract -> " + desired, data);
    }

    // ------------------------------------------------------------------ state / energy / progress

    private static void addStateControls(List<ControlDescriptor> controls,
                                         MachineBlockEntity machine) {
        IsActiveComponent active = machine.components.getNullable(IsActiveComponent.class);
        if (active != null) {
            Map<String, String> metadata = new LinkedHashMap<>();
            metadata.put(ControlMetadata.VALUE, Boolean.toString(active.isActive));
            metadata.put(ControlMetadata.OPTIONS, "true,false");
            controls.add(new ControlDescriptor(PREFIX + "active", "Machine active",
                    ControlKind.INDICATOR, Set.of(), true, false, metadata));
        }
        RedstoneControlComponent redstone =
                machine.components.getNullable(RedstoneControlComponent.class);
        if (redstone != null) {
            Map<String, String> metadata = new LinkedHashMap<>();
            metadata.put(ControlMetadata.VALUE,
                    Boolean.toString(redstone.doAllowNormalOperation(machine)));
            metadata.put(ControlMetadata.OPTIONS, "true,false");
            controls.add(new ControlDescriptor(PREFIX + "redstone_allows",
                    "Redstone allows operation", ControlKind.INDICATOR, Set.of(), true, false,
                    metadata));
        }
        Map<String, String> signal = new LinkedHashMap<>();
        signal.put(ControlMetadata.VALUE, Boolean.toString(machine.hasRedstoneHighSignal()));
        signal.put(ControlMetadata.OPTIONS, "true,false");
        controls.add(new ControlDescriptor(PREFIX + "redstone_high", "Redstone signal high",
                ControlKind.INDICATOR, Set.of(), true, false, signal));

        OverdriveComponent overdrive = machine.components.getNullable(OverdriveComponent.class);
        if (overdrive != null) {
            Map<String, String> metadata = new LinkedHashMap<>();
            metadata.put(ControlMetadata.VALUE, Boolean.toString(overdrive.shouldOverdrive()));
            metadata.put(ControlMetadata.OPTIONS, "true,false");
            controls.add(new ControlDescriptor(PREFIX + "overdrive", "Overdrive active",
                    ControlKind.INDICATOR, Set.of(), true, false, metadata));
        }
    }

    private static void addEnergyControls(List<ControlDescriptor> controls,
                                          MachineBlockEntity machine) {
        EnergyComponent energy = machine.components.getNullable(EnergyComponent.class);
        if (energy == null) {
            return;
        }
        controls.add(indicator(PREFIX + "energy", "Energy stored",
                Long.toString(energy.getEu()), "EU"));
        controls.add(indicator(PREFIX + "energy_capacity", "Energy capacity",
                Long.toString(energy.getCapacity()), "EU"));
    }

    private static void addProgressControls(List<ControlDescriptor> controls,
                                            MachineBlockEntity machine) {
        CrafterComponent crafter = machine.components.getNullable(CrafterComponent.class);
        if (crafter == null) {
            return;
        }
        Map<String, String> progress = new LinkedHashMap<>();
        progress.put(ControlMetadata.VALUE,
                String.format(Locale.ROOT, "%.4f", crafter.getProgress()));
        progress.put(ControlMetadata.MIN, "0");
        progress.put(ControlMetadata.MAX, "1");
        progress.put(ControlMetadata.STEP, "0.01");
        progress.put(ControlMetadata.UNIT, "fraction");
        progress.put("active_recipe", Boolean.toString(crafter.hasActiveRecipe()));
        controls.add(new ControlDescriptor(PREFIX + "progress", "Recipe progress",
                ControlKind.INDICATOR, Set.of(), true, false, progress));
        controls.add(indicator(PREFIX + "recipe_eu", "Current recipe EU/t",
                Long.toString(crafter.getCurrentRecipeEu()), "EU/t"));
        controls.add(indicator(PREFIX + "base_recipe_eu", "Base recipe EU/t",
                Long.toString(crafter.getBaseRecipeEu()), "EU/t"));
    }

    private static void addInventoryControls(List<ControlDescriptor> controls,
                                             MachineBlockEntity machine) {
        MachineInventoryComponent inventory =
                machine.components.getNullable(MachineInventoryComponent.class);
        if (inventory == null) {
            return;
        }
        Map<String, String> metadata = new LinkedHashMap<>();
        metadata.put(ControlMetadata.VALUE, Integer.toString(inventory.itemInputCount
                + inventory.itemOutputCount));
        metadata.put("item_inputs", Integer.toString(inventory.itemInputCount));
        metadata.put("item_outputs", Integer.toString(inventory.itemOutputCount));
        metadata.put("fluid_inputs", Integer.toString(inventory.fluidInputCount));
        metadata.put("fluid_outputs", Integer.toString(inventory.fluidOutputCount));
        metadata.put(ControlMetadata.UNIT, "slots");
        controls.add(new ControlDescriptor(PREFIX + "inventory", "Inventory slots",
                ControlKind.INDICATOR, Set.of(), true, false, metadata));
    }

    private static void addUpgradeControls(List<ControlDescriptor> controls,
                                           MachineBlockEntity machine) {
        UpgradeComponent upgrade = machine.components.getNullable(UpgradeComponent.class);
        if (upgrade == null) {
            return;
        }
        ItemStack stack = upgrade.getDrop();
        Map<String, String> metadata = new LinkedHashMap<>();
        metadata.put(ControlMetadata.VALUE,
                stack.isEmpty() ? ""
                        : BuiltInRegistries.ITEM.getKey(stack.getItem()).toString());
        metadata.put("count", stack.isEmpty() ? "0" : Integer.toString(stack.getCount()));
        metadata.put("max_eu_per_tick", Long.toString(upgrade.getAddMaxEUPerTick()));
        controls.add(new ControlDescriptor(PREFIX + "upgrade", "Installed upgrade",
                ControlKind.INDICATOR, Set.of(), true, false, metadata));
    }

    // ------------------------------------------------------------------ helpers

    private static ControlDescriptor toggle(String id, String label, boolean value, String type) {
        Map<String, String> metadata = new LinkedHashMap<>();
        metadata.put(ControlMetadata.VALUE, Boolean.toString(value));
        metadata.put(ControlMetadata.OPTIONS, "true,false");
        metadata.put("type", type);
        return new ControlDescriptor(id, label, ControlKind.TOGGLE, TOGGLE_ACTIONS,
                true, false, metadata);
    }

    private static ControlDescriptor indicator(String id, String label, String value,
                                                String unit) {
        Map<String, String> metadata = new LinkedHashMap<>();
        metadata.put(ControlMetadata.VALUE, value);
        metadata.put(ControlMetadata.UNIT, unit);
        return new ControlDescriptor(id, label, ControlKind.INDICATOR, Set.of(), true, false,
                metadata);
    }

    private static String sideName(Direction side) {
        return side == null ? "unknown" : side.getName();
    }

    private static String sideOptions(boolean vertical) {
        if (vertical) {
            return "north,east,south,west,up,down";
        }
        return "north,east,south,west";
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
