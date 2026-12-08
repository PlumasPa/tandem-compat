package com.tandem.compat.modernindustrialization.neoforge.mc1_21_1;

import aztech.modern_industrialization.api.energy.CableTier;
import aztech.modern_industrialization.api.energy.CableTierHolder;
import aztech.modern_industrialization.api.machine.component.CrafterAccess;
import aztech.modern_industrialization.api.machine.component.EnergyAccess;
import aztech.modern_industrialization.api.machine.component.FluidAccess;
import aztech.modern_industrialization.api.machine.holder.CrafterComponentHolder;
import aztech.modern_industrialization.api.machine.holder.EnergyComponentHolder;
import aztech.modern_industrialization.api.machine.holder.EnergyListComponentHolder;
import aztech.modern_industrialization.inventory.ConfigurableFluidStack;
import aztech.modern_industrialization.inventory.ConfigurableItemStack;
import aztech.modern_industrialization.inventory.MIInventory;
import aztech.modern_industrialization.machines.MachineBlockEntity;
import aztech.modern_industrialization.machines.components.ActiveShapeComponent;
import aztech.modern_industrialization.machines.components.OrientationComponent;
import aztech.modern_industrialization.machines.multiblocks.MultiblockMachineBlockEntity;
import com.tandem.api.ControlAction;
import com.tandem.api.ControlCodes;
import com.tandem.api.ControlDescriptor;
import com.tandem.api.ControlKind;
import com.tandem.api.ControlResult;
import com.tandem.api.MachineContext;
import com.tandem.api.MachineControlProvider;
import net.minecraft.core.Direction;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.world.item.ItemStack;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;

/**
 * Tandem controls for Modern Industrialization machines and multiblocks (2.5.x, NeoForge 1.21.1).
 *
 * <p>MI exposes a public machine-component API and the exact server-side paths its own GUI packets
 * use:</p>
 * <ul>
 *   <li>{@link EnergyComponentHolder}/{@link EnergyListComponentHolder} &rarr; EU stored/capacity;</li>
 *   <li>{@link CrafterComponentHolder} &rarr; progress, efficiency and recipe EU/t;</li>
 *   <li>{@link MIInventory} &rarr; item/fluid slots (read-only snapshot);</li>
 *   <li>{@link OrientationComponent} &rarr; facing/output side and auto-extract flags. Writes copy
 *       {@code SetAutoExtractPacket}: mutate the field, {@code setChanged()} then {@code sync()};</li>
 *   <li>{@link ActiveShapeComponent#setShape} &rarr; multiblock shape selection (the same call the
 *       MI menu packet makes); {@link MultiblockMachineBlockEntity#isShapeValid()} is read-only.</li>
 * </ul>
 *
 * <p>No menu is opened, no client packet is forged and no NBT is written.</p>
 */
final class ModernIndustrializationControlProvider implements MachineControlProvider {
    private static final String PREFIX = "mi.";
    private static final String STATUS = PREFIX + "status";
    private static final String ENERGY = PREFIX + "energy";
    private static final String PROGRESS = PREFIX + "progress";
    private static final String ITEM_PREFIX = PREFIX + "item.";
    private static final String FLUID_PREFIX = PREFIX + "fluid.";
    private static final String AUTO_EXTRACT_ITEM = PREFIX + "auto_extract.item";
    private static final String AUTO_EXTRACT_FLUID = PREFIX + "auto_extract.fluid";
    private static final String OUTPUT_SIDE = PREFIX + "output_side";
    private static final String FACING = PREFIX + "facing";
    private static final String SHAPE = PREFIX + "multiblock.shape";
    private static final String FORMED = PREFIX + "multiblock.formed";

    private static final Set<ControlAction> TOGGLE_ACTIONS =
            Set.of(ControlAction.CLICK, ControlAction.SET_VALUE);
    private static final Set<ControlAction> SELECT_ACTIONS =
            Set.of(ControlAction.SELECT, ControlAction.SET_VALUE);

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
        MachineBlockEntity machine = context.blockEntity(MachineBlockEntity.class);
        if (machine == null) {
            return List.of();
        }
        List<ControlDescriptor> controls = new ArrayList<>();
        controls.add(statusControl(machine));

        if (machine instanceof EnergyComponentHolder holder) {
            EnergyAccess energy = holder.getEnergyComponent();
            if (energy != null) {
                controls.add(energyControl(energy.getEu(), energy.getCapacity()));
            }
        } else if (machine instanceof EnergyListComponentHolder holder) {
            long stored = 0L;
            long capacity = 0L;
            List<? extends EnergyAccess> components = holder.getEnergyComponents();
            if (components != null) {
                for (EnergyAccess energy : components) {
                    if (energy != null) {
                        stored += energy.getEu();
                        capacity += energy.getCapacity();
                    }
                }
            }
            if (capacity > 0L) {
                controls.add(energyControl(stored, capacity));
            }
        }

        if (machine instanceof CrafterComponentHolder holder) {
            CrafterAccess crafter = holder.getCrafterComponent();
            if (crafter != null) {
                controls.add(progressControl(crafter));
            }
        }

        if (machine instanceof CableTierHolder holder) {
            CableTier tier = holder.getCableTier();
            if (tier != null) {
                Map<String, String> metadata = new LinkedHashMap<>();
                metadata.put("value", tier.name);
                metadata.put("tier", tier.name);
                metadata.put("max_transfer", Long.toString(tier.getMaxTransfer()));
                controls.add(new ControlDescriptor(PREFIX + "cable_tier", "Cable tier",
                        ControlKind.INDICATOR, Set.of(ControlAction.CLICK), true, false,
                        metadata));
            }
        }

        OrientationComponent orientation = machine.orientation;
        if (orientation != null) {
            if (orientation.params.hasFacing) {
                controls.add(sideControl(FACING, "Facing", orientation.facingDirection,
                        false));
            }
            if (orientation.params.hasOutput) {
                controls.add(sideControl(OUTPUT_SIDE, "Output side",
                        orientation.outputDirection, true));
            }
            if (orientation.params.hasExtractItems) {
                controls.add(toggle(AUTO_EXTRACT_ITEM, "Auto-extract items",
                        orientation.extractItems));
            }
            if (orientation.params.hasExtractFluids) {
                controls.add(toggle(AUTO_EXTRACT_FLUID, "Auto-extract fluids",
                        orientation.extractFluids));
            }
        }

        if (machine instanceof MultiblockMachineBlockEntity multiblock) {
            Map<String, String> metadata = new LinkedHashMap<>();
            metadata.put("value", Boolean.toString(multiblock.isShapeValid()));
            metadata.put("options", "true,false");
            metadata.put("shape_id", multiblock.getActiveShapeId());
            controls.add(new ControlDescriptor(FORMED, "Multiblock formed",
                    ControlKind.INDICATOR, Set.of(ControlAction.CLICK), true, false,
                    metadata));
            ActiveShapeComponent shapes = machine.components
                    .getNullable(ActiveShapeComponent.class);
            if (shapes != null && shapes.shapeTemplates.length > 1) {
                controls.add(shapeControl(shapes, multiblock.getActiveShapeId()));
            }
        }

        MIInventory inventory = machine.getInventory();
        if (inventory != null) {
            List<ConfigurableItemStack> items = inventory.getItemStacks();
            for (int slot = 0; slot < items.size(); slot++) {
                controls.add(itemControl(slot, items.get(slot)));
            }
            List<ConfigurableFluidStack> fluids = inventory.getFluidStacks();
            for (int tank = 0; tank < fluids.size(); tank++) {
                controls.add(fluidControl(tank, fluids.get(tank)));
            }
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
            return ControlResult.fail("MI_NOT_MACHINE",
                    "Block entity is not a Modern Industrialization machine");
        }
        Map<String, Object> args = arguments == null ? Map.of() : arguments;
        try {
            if (AUTO_EXTRACT_ITEM.equals(controlId) || AUTO_EXTRACT_FLUID.equals(controlId)) {
                return invokeAutoExtract(machine, controlId, args);
            }
            if (OUTPUT_SIDE.equals(controlId)) {
                return invokeOutputSide(machine, args);
            }
            if (FACING.equals(controlId)) {
                return invokeFacing(machine, args);
            }
            if (SHAPE.equals(controlId)) {
                return invokeShape(machine, args);
            }
            if (STATUS.equals(controlId) || ENERGY.equals(controlId)
                    || PROGRESS.equals(controlId) || FORMED.equals(controlId)
                    || controlId.startsWith(ITEM_PREFIX) || controlId.startsWith(FLUID_PREFIX)
                    || (PREFIX + "cable_tier").equals(controlId)) {
                return ControlResult.fail(ControlCodes.READ_ONLY,
                        "Control '" + controlId + "' is read-only");
            }
        } catch (RuntimeException error) {
            return ControlResult.fail("MI_ERROR",
                    error.getClass().getSimpleName()
                            + (error.getMessage() == null ? "" : ": " + error.getMessage()));
        }
        return ControlResult.fail(ControlCodes.UNSUPPORTED_CONTROL,
                "Unknown Modern Industrialization control '" + controlId + "'");
    }

    private ControlResult invokeAutoExtract(MachineBlockEntity machine, String controlId,
                                            Map<String, Object> args) {
        OrientationComponent orientation = machine.orientation;
        if (orientation == null) {
            return ControlResult.fail("MI_NO_ORIENTATION",
                    "Machine has no orientation component");
        }
        boolean isItem = AUTO_EXTRACT_ITEM.equals(controlId);
        if (isItem && !orientation.params.hasExtractItems) {
            return ControlResult.fail(ControlCodes.UNSUPPORTED_CONTROL,
                    "Machine cannot auto-extract items");
        }
        if (!isItem && !orientation.params.hasExtractFluids) {
            return ControlResult.fail(ControlCodes.UNSUPPORTED_CONTROL,
                    "Machine cannot auto-extract fluids");
        }
        boolean current = isItem ? orientation.extractItems : orientation.extractFluids;
        Boolean desired = desiredBoolean(args, current);
        if (desired == null) {
            return ControlResult.fail(ControlCodes.INVALID_ARGS,
                    "Expected true/false for auto-extract");
        }
        if (isItem) {
            orientation.extractItems = desired;
        } else {
            orientation.extractFluids = desired;
        }
        machine.setChanged();
        machine.sync();
        Map<String, Object> data = new LinkedHashMap<>();
        data.put("control", controlId);
        data.put("value", desired);
        return ControlResult.ok("auto-extract " + (isItem ? "items" : "fluids")
                + " -> " + desired, data);
    }

    private ControlResult invokeOutputSide(MachineBlockEntity machine, Map<String, Object> args) {
        OrientationComponent orientation = machine.orientation;
        if (orientation == null || !orientation.params.hasOutput) {
            return ControlResult.fail(ControlCodes.UNSUPPORTED_CONTROL,
                    "Machine has no configurable output side");
        }
        String text = firstString(args, "value", "text", "side", "mode");
        Direction side = text == null ? null : Direction.byName(text.trim().toLowerCase(Locale.ROOT));
        if (side == null) {
            return ControlResult.fail(ControlCodes.INVALID_ARGS,
                    "A side name is required (north/south/east/west/up/down)");
        }
        orientation.outputDirection = side;
        machine.invalidateCapabilities();
        machine.setChanged();
        machine.sync();
        Map<String, Object> data = new LinkedHashMap<>();
        data.put("control", OUTPUT_SIDE);
        data.put("side", side.getSerializedName());
        return ControlResult.ok("output side -> " + side.getSerializedName(), data);
    }

    private ControlResult invokeFacing(MachineBlockEntity machine, Map<String, Object> args) {
        OrientationComponent orientation = machine.orientation;
        if (orientation == null || !orientation.params.hasFacing) {
            return ControlResult.fail(ControlCodes.UNSUPPORTED_CONTROL,
                    "Machine has no configurable facing");
        }
        String text = firstString(args, "value", "text", "side", "mode");
        Direction side = text == null ? null : Direction.byName(text.trim().toLowerCase(Locale.ROOT));
        if (side == null) {
            return ControlResult.fail(ControlCodes.INVALID_ARGS,
                    "A side name is required (north/south/east/west/up/down)");
        }
        if (!orientation.params.canBeVertical && side.getAxis().isVertical()) {
            return ControlResult.fail(ControlCodes.INVALID_ARGS,
                    "This machine cannot face up or down");
        }
        orientation.facingDirection = side;
        machine.setChanged();
        machine.sync();
        Map<String, Object> data = new LinkedHashMap<>();
        data.put("control", FACING);
        data.put("side", side.getSerializedName());
        return ControlResult.ok("facing -> " + side.getSerializedName(), data);
    }

    private ControlResult invokeShape(MachineBlockEntity machine, Map<String, Object> args) {
        if (!(machine instanceof MultiblockMachineBlockEntity)) {
            return ControlResult.fail(ControlCodes.UNSUPPORTED_CONTROL,
                    "Machine is not a multiblock");
        }
        ActiveShapeComponent shapes = machine.components.getNullable(ActiveShapeComponent.class);
        if (shapes == null) {
            return ControlResult.fail(ControlCodes.UNSUPPORTED_CONTROL,
                    "Multiblock has no selectable shape");
        }
        Integer index = desiredIndex(args, shapes.getActiveShapeIndex());
        if (index == null) {
            return ControlResult.fail(ControlCodes.INVALID_ARGS,
                    "Expected a shape index");
        }
        if (index < 0 || index >= shapes.shapeTemplates.length) {
            return ControlResult.fail(ControlCodes.OUT_OF_RANGE,
                    "Shape index " + index + " is outside 0.."
                            + (shapes.shapeTemplates.length - 1));
        }
        shapes.setShape((MultiblockMachineBlockEntity) machine, index);
        Map<String, Object> data = new LinkedHashMap<>();
        data.put("control", SHAPE);
        data.put("value", index);
        data.put("shape_id", ((MultiblockMachineBlockEntity) machine).getActiveShapeId());
        return ControlResult.ok("shape -> " + index, data);
    }

    private static ControlDescriptor statusControl(MachineBlockEntity machine) {
        Map<String, String> metadata = new LinkedHashMap<>();
        String blockId = BuiltInRegistries.BLOCK.getKey(machine.getBlockState().getBlock())
                .toString();
        metadata.put("value", blockId);
        metadata.put("block", blockId);
        metadata.put("auto_extract_items",
                Boolean.toString(machine.orientation != null
                        && machine.orientation.extractItems));
        metadata.put("auto_extract_fluids",
                Boolean.toString(machine.orientation != null
                        && machine.orientation.extractFluids));
        return new ControlDescriptor(STATUS, "Machine", ControlKind.INDICATOR,
                Set.of(ControlAction.CLICK), true, false, metadata);
    }

    private static ControlDescriptor energyControl(long stored, long capacity) {
        Map<String, String> metadata = new LinkedHashMap<>();
        metadata.put("value", Long.toString(stored));
        metadata.put("stored", Long.toString(stored));
        metadata.put("capacity", Long.toString(capacity));
        metadata.put("unit", "EU");
        return new ControlDescriptor(ENERGY, "Energy", ControlKind.INDICATOR,
                Set.of(ControlAction.CLICK), true, false, metadata);
    }

    private static ControlDescriptor progressControl(CrafterAccess crafter) {
        Map<String, String> metadata = new LinkedHashMap<>();
        float progress = crafter.getProgress();
        metadata.put("value", Float.toString(progress));
        metadata.put("progress", Float.toString(progress));
        metadata.put("active_recipe", Boolean.toString(crafter.hasActiveRecipe()));
        metadata.put("multiple_recipes", Boolean.toString(crafter.matchesMultipleRecipes()));
        metadata.put("efficiency", Integer.toString(crafter.getEfficiencyTicks()));
        metadata.put("max_efficiency", Integer.toString(crafter.getMaxEfficiencyTicks()));
        metadata.put("recipe_eu", Long.toString(crafter.getCurrentRecipeEu()));
        metadata.put("base_recipe_eu", Long.toString(crafter.getBaseRecipeEu()));
        return new ControlDescriptor(PROGRESS, "Crafting progress", ControlKind.INDICATOR,
                Set.of(ControlAction.CLICK), true, false, metadata);
    }

    private static ControlDescriptor itemControl(int slot, ConfigurableItemStack stack) {
        ItemStack content = stack == null ? ItemStack.EMPTY : stack.toStack();
        Map<String, String> metadata = new LinkedHashMap<>();
        metadata.put("slot", Integer.toString(slot));
        metadata.put("role", stack == null ? "internal"
                : stack.canPlayerInsert() && stack.canPlayerExtract() ? "both"
                : stack.canPlayerInsert() ? "input"
                : stack.canPlayerExtract() ? "output" : "internal");
        metadata.put("item", content.isEmpty() ? "minecraft:air"
                : BuiltInRegistries.ITEM.getKey(content.getItem()).toString());
        metadata.put("count", Integer.toString(content.getCount()));
        metadata.put("amount", Long.toString(stack == null ? 0L : stack.getAmount()));
        metadata.put("capacity", Long.toString(stack == null ? 0L : stack.getCapacity()));
        metadata.put("locked", Boolean.toString(stack != null && stack.isPlayerLocked()));
        metadata.put("value", content.isEmpty() ? ""
                : content.getCount() + "x " + metadata.get("item"));
        return new ControlDescriptor(ITEM_PREFIX + slot, "Item slot " + slot,
                ControlKind.INDICATOR, Set.of(ControlAction.CLICK), true, false, metadata);
    }

    private static ControlDescriptor fluidControl(int tank, ConfigurableFluidStack stack) {
        String fluidId = "minecraft:empty";
        long amount = 0L;
        long capacity = 0L;
        if (stack != null) {
            amount = stack.getAmount();
            capacity = stack.getCapacity();
            FluidAccess access = stack;
            if (!access.getVariant().isBlank()) {
                fluidId = BuiltInRegistries.FLUID.getKey(access.getVariant().getFluid())
                        .toString();
            }
        }
        Map<String, String> metadata = new LinkedHashMap<>();
        metadata.put("tank", Integer.toString(tank));
        metadata.put("fluid", fluidId);
        metadata.put("amount", Long.toString(amount));
        metadata.put("capacity", Long.toString(capacity));
        metadata.put("value", Long.toString(amount));
        return new ControlDescriptor(FLUID_PREFIX + tank, "Fluid tank " + tank,
                ControlKind.INDICATOR, Set.of(ControlAction.CLICK), true, false, metadata);
    }

    private static ControlDescriptor toggle(String id, String label, boolean value) {
        Map<String, String> metadata = new LinkedHashMap<>();
        metadata.put("value", Boolean.toString(value));
        metadata.put("options", "true,false");
        return new ControlDescriptor(id, label, ControlKind.TOGGLE, TOGGLE_ACTIONS,
                true, false, metadata);
    }

    private static ControlDescriptor sideControl(String id, String label, Direction current,
                                                 boolean nullable) {
        List<String> options = new ArrayList<>();
        for (Direction direction : Direction.values()) {
            options.add(direction.getSerializedName());
        }
        Map<String, String> metadata = new LinkedHashMap<>();
        metadata.put("value", current == null ? (nullable ? "null" : "north")
                : current.getSerializedName());
        metadata.put("options", String.join(",", options));
        return new ControlDescriptor(id, label, ControlKind.DROPDOWN, SELECT_ACTIONS,
                true, false, metadata);
    }

    private static ControlDescriptor shapeControl(ActiveShapeComponent shapes,
                                                   String activeShapeId) {
        List<String> options = new ArrayList<>();
        for (int i = 0; i < shapes.shapeTemplates.length; i++) {
            options.add(Integer.toString(i));
        }
        Map<String, String> metadata = new LinkedHashMap<>();
        metadata.put("value", Integer.toString(shapes.getActiveShapeIndex()));
        metadata.put("options", String.join(",", options));
        metadata.put("active_shape", activeShapeId);
        return new ControlDescriptor(SHAPE, "Multiblock shape", ControlKind.DROPDOWN,
                SELECT_ACTIONS, true, false, metadata);
    }

    private static Integer desiredIndex(Map<String, Object> args, int current) {
        Object raw = null;
        for (String key : List.of("value", "index", "text")) {
            if (args.containsKey(key)) {
                raw = args.get(key);
                break;
            }
        }
        if (raw == null) {
            return current;
        }
        if (raw instanceof Number number) {
            return number.intValue();
        }
        try {
            return Integer.parseInt(String.valueOf(raw).trim());
        } catch (NumberFormatException ignored) {
            return null;
        }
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
}
