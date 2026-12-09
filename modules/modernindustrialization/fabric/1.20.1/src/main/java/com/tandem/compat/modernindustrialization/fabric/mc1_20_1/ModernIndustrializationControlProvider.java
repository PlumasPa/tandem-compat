package com.tandem.compat.modernindustrialization.fabric.mc1_20_1;

import aztech.modern_industrialization.api.machine.component.CrafterAccess;
import aztech.modern_industrialization.api.machine.component.EnergyAccess;
import aztech.modern_industrialization.api.machine.holder.CrafterComponentHolder;
import aztech.modern_industrialization.api.machine.holder.EnergyComponentHolder;
import aztech.modern_industrialization.api.machine.holder.EnergyListComponentHolder;
import aztech.modern_industrialization.inventory.ConfigurableFluidStack;
import aztech.modern_industrialization.inventory.ConfigurableItemStack;
import aztech.modern_industrialization.inventory.MIInventory;
import aztech.modern_industrialization.machines.MachineBlockEntity;
import aztech.modern_industrialization.machines.components.IsActiveComponent;
import com.tandem.api.ControlAction;
import com.tandem.api.ControlCodes;
import com.tandem.api.ControlDescriptor;
import com.tandem.api.ControlKind;
import com.tandem.api.ControlResult;
import com.tandem.api.MachineContext;
import com.tandem.api.MachineControlProvider;
import net.fabricmc.fabric.api.transfer.v1.item.ItemVariant;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.entity.BlockEntity;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;

/**
 * Tandem controls for Modern Industrialization machines on Fabric 1.20.1.
 *
 * <p>Reads the public machine component API: {@link IsActiveComponent} for activity,
 * {@link EnergyAccess} for EU storage, {@link CrafterAccess} for recipe progress and the
 * configurable MI inventory for item/fluid slots. Item slots accept a direct server-side
 * insert/clear; fluid and generic energy transfers are not emulated and return
 * {@code CAPABILITY_MISSING}.</p>
 */
final class ModernIndustrializationControlProvider implements MachineControlProvider {
    private static final String PREFIX = "modern_industrialization.";
    private static final String ACTIVE = PREFIX + "machine.active";
    private static final String ENERGY = PREFIX + "machine.energy";
    private static final String PROGRESS = PREFIX + "machine.progress";
    private static final String SLOT_PREFIX = PREFIX + "slot.";
    private static final String FLUID_PREFIX = PREFIX + "fluid.";
    private static final String ENERGY_TRANSFER = PREFIX + "energy.transfer";
    private static final String FLUID_TRANSFER = PREFIX + "fluid.transfer";

    private static final Set<ControlAction> VALUE_ACTIONS =
            Set.of(ControlAction.SET_VALUE, ControlAction.SUBMIT, ControlAction.CUSTOM);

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
        if (context == null || !context.blockId().startsWith("modern_industrialization:")) {
            return false;
        }
        return context.blockEntity(BlockEntity.class) instanceof MachineBlockEntity;
    }

    @Override
    public List<ControlDescriptor> describe(MachineContext context) {
        BlockEntity blockEntity = context.blockEntity(BlockEntity.class);
        if (!(blockEntity instanceof MachineBlockEntity machine)) {
            return List.of();
        }
        try {
            List<ControlDescriptor> controls = new ArrayList<>();
            boolean active = machine.mapComponentOrDefault(IsActiveComponent.class,
                    component -> component.isActive, false);
            Map<String, String> status = new LinkedHashMap<>();
            status.put("value", Boolean.toString(active));
            status.put("active", Boolean.toString(active));
            status.put("machine", machine.getClass().getSimpleName());
            controls.add(new ControlDescriptor(ACTIVE, "Machine active",
                    ControlKind.INDICATOR, Set.of(), true, false, status));

            EnergyAccess energy = energy(machine);
            if (energy != null) {
                Map<String, String> metadata = new LinkedHashMap<>();
                metadata.put("value", Long.toString(energy.getEu()));
                metadata.put("stored", Long.toString(energy.getEu()));
                metadata.put("capacity", Long.toString(energy.getCapacity()));
                metadata.put("unit", "EU");
                controls.add(new ControlDescriptor(ENERGY, "Stored energy",
                        ControlKind.INDICATOR, Set.of(), true, false, metadata));
                controls.add(unsupportedTransfer(ENERGY_TRANSFER, "Energy transfer",
                        "CAPABILITY_MISSING"));
            }

            CrafterAccess crafter = crafter(machine);
            if (crafter != null) {
                boolean activeRecipe = crafter.hasActiveRecipe();
                float ratio = activeRecipe ? crafter.getProgress() : 0.0F;
                Map<String, String> progress = new LinkedHashMap<>();
                progress.put("value", String.format(Locale.ROOT, "%.3f", ratio));
                progress.put("progress", String.format(Locale.ROOT, "%.3f", ratio));
                progress.put("active_recipe", Boolean.toString(activeRecipe));
                progress.put("efficiency_ticks", Integer.toString(crafter.getEfficiencyTicks()));
                progress.put("max_efficiency_ticks",
                        Integer.toString(crafter.getMaxEfficiencyTicks()));
                // The EU accessors require a resolved recipe; an idle machine has none.
                progress.put("base_recipe_eu", Long.toString(activeRecipe
                        ? crafter.getBaseRecipeEu() : 0L));
                progress.put("current_recipe_eu", Long.toString(activeRecipe
                        ? crafter.getCurrentRecipeEu() : 0L));
                controls.add(new ControlDescriptor(PROGRESS, "Recipe progress",
                        ControlKind.INDICATOR, Set.of(), true, false, progress));
            }

            MIInventory inventory = machine.getInventory();
            if (inventory != null) {
                List<ConfigurableItemStack> items = inventory.getItemStacks();
                int size = Math.max(0, Math.min(items.size(), 64));
                for (int slot = 0; slot < size; slot++) {
                    ConfigurableItemStack stack = items.get(slot);
                    Map<String, String> metadata = new LinkedHashMap<>();
                    metadata.put("value", stack.isEmpty() ? ""
                            : BuiltInRegistries.ITEM
                                    .getKey(stack.getResource().getItem()).toString());
                    metadata.put("amount", Long.toString(stack.getAmount()));
                    metadata.put("capacity", Long.toString(stack.getCapacity()));
                    metadata.put("placeholder", "minecraft:item_id");
                    metadata.put("action", "set|clear");
                    metadata.put("index", Integer.toString(slot));
                    metadata.put("size", Integer.toString(size));
                    controls.add(new ControlDescriptor(SLOT_PREFIX + slot,
                            "Item slot " + slot, ControlKind.TEXT_FIELD, VALUE_ACTIONS,
                            true, false, metadata));
                }
                List<ConfigurableFluidStack> fluids = inventory.getFluidStacks();
                int fluidSize = Math.max(0, Math.min(fluids.size(), 32));
                for (int slot = 0; slot < fluidSize; slot++) {
                    ConfigurableFluidStack stack = fluids.get(slot);
                    Map<String, String> metadata = new LinkedHashMap<>();
                    metadata.put("value", stack.isEmpty() ? ""
                            : BuiltInRegistries.FLUID
                                    .getKey(stack.getResource().getFluid()).toString());
                    metadata.put("amount", Long.toString(stack.getAmount()));
                    metadata.put("capacity", Long.toString(stack.getCapacity()));
                    metadata.put("unit", "mB");
                    metadata.put("index", Integer.toString(slot));
                    controls.add(new ControlDescriptor(FLUID_PREFIX + slot,
                            "Fluid tank " + slot, ControlKind.INDICATOR, Set.of(),
                            true, false, metadata));
                }
                if (!fluids.isEmpty()) {
                    controls.add(unsupportedTransfer(FLUID_TRANSFER, "Fluid transfer",
                            "CAPABILITY_MISSING"));
                }
            }
            return List.copyOf(controls);
        } catch (RuntimeException error) {
            // A single unsupported component must not hide the rest of the controls.
            return List.of();
        }
    }

    @Override
    public ControlResult invoke(MachineContext context, String controlId, ControlAction action,
                                Map<String, Object> arguments) {
        ControlResult guard = ServerGuard.verify(context);
        if (guard != null) {
            return guard;
        }
        BlockEntity blockEntity = context.blockEntity(BlockEntity.class);
        if (!(blockEntity instanceof MachineBlockEntity machine)) {
            return ControlResult.fail("MI_NO_MACHINE",
                    "Block entity is not a Modern Industrialization machine");
        }
        Map<String, Object> args = arguments == null ? Map.of() : arguments;
        try {
            if (ENERGY_TRANSFER.equals(controlId) || FLUID_TRANSFER.equals(controlId)) {
                return ControlResult.fail("CAPABILITY_MISSING",
                        "Fabric exposes no standard energy/fluid capability; '" + controlId
                                + "' is not emulated by this adapter");
            }
            if (ACTIVE.equals(controlId) || ENERGY.equals(controlId)
                    || PROGRESS.equals(controlId) || controlId.startsWith(FLUID_PREFIX)) {
                return ControlResult.fail(ControlCodes.READ_ONLY,
                        "Modern Industrialization indicator '" + controlId + "' is read-only");
            }
            if (controlId.startsWith(SLOT_PREFIX)) {
                return invokeSlot(machine, controlId, args);
            }
        } catch (RuntimeException error) {
            return ControlResult.fail("MI_ERROR",
                    error.getClass().getSimpleName()
                            + (error.getMessage() == null ? "" : ": " + error.getMessage()));
        }
        return ControlResult.fail(ControlCodes.UNSUPPORTED_CONTROL,
                "Unknown Modern Industrialization control '" + controlId + "'");
    }

    private ControlResult invokeSlot(MachineBlockEntity machine, String controlId,
                                     Map<String, Object> args) {
        int slot;
        try {
            slot = Integer.parseInt(controlId.substring(SLOT_PREFIX.length()));
        } catch (NumberFormatException error) {
            return ControlResult.fail(ControlCodes.INVALID_ARGS,
                    "Malformed item slot control '" + controlId + "'");
        }
        MIInventory inventory = machine.getInventory();
        if (inventory == null || slot < 0 || slot >= inventory.getItemStacks().size()) {
            return ControlResult.fail("NO_SUCH_SLOT", "Item slot " + slot + " does not exist");
        }
        ConfigurableItemStack stack = inventory.getItemStacks().get(slot);
        String operation = firstString(args, "action", "operation", "op");
        String text = firstString(args, "value", "text", "item", "id");
        boolean clear = operation != null
                ? "clear".equalsIgnoreCase(operation.trim())
                        || "remove".equalsIgnoreCase(operation.trim())
                : text == null || text.isBlank();
        if (clear) {
            stack.empty();
            machine.setChanged();
            machine.sync();
            return ControlResult.ok("item slot " + slot + " cleared",
                    Map.of("control", controlId, "index", slot, "value", ""));
        }
        ParsedItem parsed = parseItem(text, intArg(args, 1, "amount", "count"));
        if (parsed.error() != null) {
            return ControlResult.fail(ControlCodes.INVALID_ARGS, parsed.error());
        }
        ItemStack itemStack = parsed.stack();
        long capacity = stack.getRemainingCapacityFor(ItemVariant.of(itemStack));
        long amount = Math.min(itemStack.getCount(), Math.max(0, capacity));
        if (amount <= 0 && !itemStack.isEmpty()) {
            return ControlResult.fail("MI_SLOT_REJECTED",
                    "Item '" + text + "' does not fit this machine slot");
        }
        stack.setKey(ItemVariant.of(itemStack));
        stack.setAmount(amount);
        machine.setChanged();
        machine.sync();
        Map<String, Object> data = new LinkedHashMap<>();
        data.put("control", controlId);
        data.put("index", slot);
        data.put("value", BuiltInRegistries.ITEM.getKey(itemStack.getItem()).toString());
        data.put("amount", amount);
        return ControlResult.ok("item slot " + slot + " -> " + data.get("value")
                + " x" + amount, data);
    }

    private static EnergyAccess energy(MachineBlockEntity machine) {
        if (machine instanceof EnergyComponentHolder holder) {
            return holder.getEnergyComponent();
        }
        if (machine instanceof EnergyListComponentHolder holder) {
            List<? extends EnergyAccess> components = holder.getEnergyComponents();
            if (components != null && !components.isEmpty()) {
                return new AggregatedEnergy(components);
            }
        }
        return null;
    }

    private static CrafterAccess crafter(MachineBlockEntity machine) {
        return machine instanceof CrafterComponentHolder holder
                ? holder.getCrafterComponent() : null;
    }

    private static ControlDescriptor unsupportedTransfer(String id, String label, String reason) {
        Map<String, String> metadata = new LinkedHashMap<>();
        metadata.put("value", "");
        metadata.put("placeholder", "amount");
        metadata.put("reason", reason);
        metadata.put("tooltip", "Fabric has no standard energy/fluid capability");
        return new ControlDescriptor(id, label + " (unsupported)", ControlKind.TEXT_FIELD,
                VALUE_ACTIONS, true, false, metadata);
    }

    private static ParsedItem parseItem(String text, int amount) {
        if (text == null || text.isBlank()) {
            return new ParsedItem(ItemStack.EMPTY, "An item id is required");
        }
        ResourceLocation id = ResourceLocation.tryParse(text.trim());
        if (id == null) {
            return new ParsedItem(ItemStack.EMPTY, "Invalid item id '" + text + "'");
        }
        Item item = BuiltInRegistries.ITEM.get(id);
        if (item == null || item == Items.AIR) {
            return new ParsedItem(ItemStack.EMPTY, "Unknown item id '" + text + "'");
        }
        return new ParsedItem(new ItemStack(item, Math.max(1, Math.min(amount, 64))), null);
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

    private static int intArg(Map<String, Object> args, int fallback, String... keys) {
        for (String key : keys) {
            Object raw = args.get(key);
            if (raw instanceof Number number) {
                return number.intValue();
            }
            if (raw != null) {
                try {
                    return Integer.parseInt(String.valueOf(raw).trim());
                } catch (NumberFormatException ignored) {
                    return fallback;
                }
            }
        }
        return fallback;
    }

    private record ParsedItem(ItemStack stack, String error) {
    }

    /** Sums the EU buffers of a multi-component machine. */
    private record AggregatedEnergy(List<? extends EnergyAccess> components)
            implements EnergyAccess {
        @Override
        public long getEu() {
            long total = 0;
            for (EnergyAccess component : components) {
                total += component.getEu();
            }
            return total;
        }

        @Override
        public long getCapacity() {
            long total = 0;
            for (EnergyAccess component : components) {
                total += component.getCapacity();
            }
            return total;
        }
    }
}
