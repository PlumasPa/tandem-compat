package com.tandem.compat.industrialforegoing.neoforge.mc1_21_1;

import com.buuz135.industrial.block.tile.IndustrialMachineTile;
import com.buuz135.industrial.block.tile.IndustrialProcessingTile;
import com.hrznstudio.titanium.api.filter.FilterSlot;
import com.hrznstudio.titanium.api.filter.IFilter;
import com.hrznstudio.titanium.block.redstone.RedstoneAction;
import com.hrznstudio.titanium.component.energy.EnergyStorageComponent;
import com.hrznstudio.titanium.component.fluid.FluidTankComponent;
import com.hrznstudio.titanium.component.progress.ProgressBarComponent;
import com.tandem.api.ControlAction;
import com.tandem.api.ControlDescriptor;
import com.tandem.api.ControlKind;
import com.tandem.api.ControlResult;
import com.tandem.api.MachineContext;
import com.tandem.api.MachineControlProvider;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.neoforged.neoforge.fluids.FluidStack;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;

/**
 * Tandem controls for Industrial Foregoing machines (3.6.x, NeoForge 1.21.1).
 *
 * <p>Titanium's {@code ActiveTile}/{@code PoweredTile} API is public: every Industrial Foregoing
 * machine exposes an {@link EnergyStorageComponent}, a redstone {@code RedstoneManager}, optional
 * progress bars, augment inventory, fluid tanks and a {@code MultiFilterComponent}. The adapter
 * drives those values directly; no NBT is written, no {@code Screen} is clicked and no client
 * packet is forged.</p>
 *
 * <p>Controls use an {@code industrialforegoing.} prefix:</p>
 * <ul>
 *   <li>{@code .energy.stored} / {@code .energy.capacity} &mdash; FE storage;</li>
 *   <li>{@code .active} / {@code .paused} &mdash; machine state;</li>
 *   <li>{@code .redstone} &mdash; redstone action ({@code IGNORE}, {@code NO_REDSTONE},
 *       {@code WITH_REDSTONE}, {@code ONCE});</li>
 *   <li>{@code .progress} &mdash; progress / max for processing machines;</li>
 *   <li>{@code .augment.<n>} &mdash; installed augment items (read-only);</li>
 *   <li>{@code .tank.<n>.fluid|amount|capacity} &mdash; machine tanks (read-only);</li>
 *   <li>{@code .filter.<f>.mode} &mdash; whitelist/blacklist toggle;</li>
 *   <li>{@code .filter.<f>.slot.<s>} &mdash; item filter slot, accepts {@code item=<id>} or
 *       {@code action=clear}.</li>
 * </ul>
 */
final class IndustrialForegoingControlProvider implements MachineControlProvider {
    private static final String PREFIX = "industrialforegoing.";
    private static final Set<ControlAction> TOGGLE_ACTIONS =
            Set.of(ControlAction.CLICK, ControlAction.SET_VALUE, ControlAction.SELECT);
    private static final Set<ControlAction> SELECT_ACTIONS =
            Set.of(ControlAction.SELECT, ControlAction.SET_VALUE);
    private static final Set<ControlAction> FILTER_ACTIONS =
            Set.of(ControlAction.SET_VALUE, ControlAction.SUBMIT, ControlAction.CUSTOM);

    private final String providerId;
    private final String targetModId;
    private final String adapterVersion;
    private final String compiledApiVersion;

    IndustrialForegoingControlProvider(String providerId, String targetModId, String adapterVersion,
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
        return context.blockEntity(IndustrialMachineTile.class) instanceof IndustrialMachineTile<?>;
    }

    @Override
    public List<ControlDescriptor> describe(MachineContext context) {
        IndustrialMachineTile<?> machine = context == null
                ? null : context.blockEntity(IndustrialMachineTile.class);
        if (machine == null) {
            return List.of();
        }
        List<ControlDescriptor> controls = new ArrayList<>();
        try {
            addEnergy(controls, machine);
            controls.add(indicator(PREFIX + "active", "Machine active",
                    Boolean.toString(machine.isActive())));
            controls.add(indicator(PREFIX + "paused", "Machine paused",
                    Boolean.toString(machine.isPaused())));
            addRedstone(controls, machine);
            addProgress(controls, machine);
            addAugments(controls, machine);
            addTanks(controls, machine);
            addFilters(controls, machine);
        } catch (RuntimeException ignored) {
            // A single broken component must not hide the rest of the machine.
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
        IndustrialMachineTile<?> machine = context.blockEntity(IndustrialMachineTile.class);
        if (machine == null) {
            return ControlResult.fail("IF_NO_MACHINE",
                    "Block entity is not an Industrial Foregoing machine");
        }
        Map<String, Object> args = arguments == null ? Map.of() : arguments;
        try {
            if ((PREFIX + "active").equals(controlId) || (PREFIX + "paused").equals(controlId)
                    || controlId.startsWith(PREFIX + "energy.")
                    || controlId.startsWith(PREFIX + "progress")
                    || controlId.startsWith(PREFIX + "augment.")
                    || controlId.startsWith(PREFIX + "tank.")) {
                return ControlResult.fail("READ_ONLY",
                        "Energy, progress, augment and tank state is read-only");
            }
            if ((PREFIX + "redstone").equals(controlId)) {
                return invokeRedstone(machine, controlId, args);
            }
            if (controlId.startsWith(PREFIX + "filter.")) {
                return invokeFilter(machine, controlId, args);
            }
        } catch (RuntimeException error) {
            return ControlResult.fail("INDUSTRIALFOREGOING_ERROR",
                    error.getClass().getSimpleName()
                            + (error.getMessage() == null ? "" : ": " + error.getMessage()));
        }
        return ControlResult.fail("UNKNOWN_CONTROL",
                "Unknown Industrial Foregoing control '" + controlId + "'");
    }

    // ------------------------------------------------------------------ describe

    private static void addEnergy(List<ControlDescriptor> controls,
                                  IndustrialMachineTile<?> machine) {
        EnergyStorageComponent<?> energy = machine.getEnergyStorage();
        if (energy == null) {
            return;
        }
        controls.add(indicator(PREFIX + "energy.stored", "Stored energy",
                Integer.toString(energy.getEnergyStored())));
        controls.add(indicator(PREFIX + "energy.capacity", "Energy capacity",
                Integer.toString(energy.getMaxEnergyStored())));
    }

    private static void addRedstone(List<ControlDescriptor> controls,
                                    IndustrialMachineTile<?> machine) {
        if (machine.getRedstoneManager() == null) {
            return;
        }
        RedstoneAction action = machine.getRedstoneManager().getAction();
        Map<String, String> metadata = new LinkedHashMap<>();
        metadata.put("value", action == null ? "" : action.name());
        metadata.put("options", optionNames(RedstoneAction.values()));
        controls.add(new ControlDescriptor(PREFIX + "redstone", "Redstone action",
                ControlKind.DROPDOWN, SELECT_ACTIONS, true, false, metadata));
    }

    private static void addProgress(List<ControlDescriptor> controls,
                                    IndustrialMachineTile<?> machine) {
        if (!(machine instanceof IndustrialProcessingTile<?> processing)) {
            return;
        }
        ProgressBarComponent<?> bar = processing.getProgressBar();
        if (bar == null) {
            return;
        }
        Map<String, String> metadata = new LinkedHashMap<>();
        metadata.put("value", Integer.toString(bar.getProgress()));
        metadata.put("max", Integer.toString(bar.getMaxProgress()));
        controls.add(new ControlDescriptor(PREFIX + "progress", "Progress",
                ControlKind.INDICATOR, Set.of(), true, false, metadata));
    }

    private static void addAugments(List<ControlDescriptor> controls,
                                    IndustrialMachineTile<?> machine) {
        List<ItemStack> augments = machine.getInstalledAugments();
        if (augments == null) {
            return;
        }
        controls.add(indicator(PREFIX + "augments", "Installed augments",
                Integer.toString(augments.size())));
        for (int index = 0; index < augments.size() && index < 16; index++) {
            ItemStack stack = augments.get(index);
            Map<String, String> metadata = new LinkedHashMap<>();
            metadata.put("value", stack.isEmpty() ? ""
                    : BuiltInRegistries.ITEM.getKey(stack.getItem()).toString());
            metadata.put("index", Integer.toString(index));
            controls.add(new ControlDescriptor(PREFIX + "augment." + index,
                    "Augment " + index, ControlKind.INDICATOR, Set.of(), true, false, metadata));
        }
    }

    private static void addTanks(List<ControlDescriptor> controls,
                                 IndustrialMachineTile<?> machine) {
        if (machine.getMultiTankComponent() == null) {
            return;
        }
        int index = 0;
        for (FluidTankComponent<?> tank : machine.getMultiTankComponent().getTanks()) {
            FluidStack fluid = tank.getFluid();
            String fluidId = fluid.isEmpty() ? ""
                    : BuiltInRegistries.FLUID.getKey(fluid.getFluid()).toString();
            controls.add(indicator(PREFIX + "tank." + index + ".fluid", "Tank " + index + " fluid",
                    fluidId));
            controls.add(indicator(PREFIX + "tank." + index + ".amount", "Tank " + index + " amount",
                    Integer.toString(tank.getFluidAmount())));
            controls.add(indicator(PREFIX + "tank." + index + ".capacity",
                    "Tank " + index + " capacity", Integer.toString(tank.getCapacity())));
            index++;
        }
    }

    private static void addFilters(List<ControlDescriptor> controls,
                                   IndustrialMachineTile<?> machine) {
        if (machine.getMultiFilterComponent() == null) {
            return;
        }
        List<IFilter> filters = machine.getMultiFilterComponent().getFilters();
        if (filters == null) {
            return;
        }
        for (int filterIndex = 0; filterIndex < filters.size(); filterIndex++) {
            IFilter<?> filter = filters.get(filterIndex);
            IFilter.Type type = filter.getType();
            Map<String, String> mode = new LinkedHashMap<>();
            mode.put("value", type == null ? "" : type.name());
            mode.put("options", optionNames(IFilter.Type.values()));
            controls.add(new ControlDescriptor(PREFIX + "filter." + filterIndex + ".mode",
                    "Filter " + filterIndex + " mode", ControlKind.TOGGLE, TOGGLE_ACTIONS,
                    true, false, mode));
            FilterSlot<?>[] slots = filter.getFilterSlots();
            if (slots == null) {
                continue;
            }
            for (int slotIndex = 0; slotIndex < slots.length; slotIndex++) {
                FilterSlot<?> slot = slots[slotIndex];
                Object current = slot == null ? null : slot.getFilter();
                if (current != null && !(current instanceof ItemStack)) {
                    continue; // Fluid/special filter: no item representation.
                }
                ItemStack stack = current instanceof ItemStack item ? item : ItemStack.EMPTY;
                Map<String, String> metadata = new LinkedHashMap<>();
                metadata.put("value", stack.isEmpty() ? ""
                        : BuiltInRegistries.ITEM.getKey(stack.getItem()).toString());
                metadata.put("amount", Integer.toString(stack.getCount()));
                metadata.put("index", Integer.toString(slotIndex));
                metadata.put("filter", Integer.toString(filterIndex));
                metadata.put("options", "item_id");
                metadata.put("action", "set|clear");
                controls.add(new ControlDescriptor(
                        PREFIX + "filter." + filterIndex + ".slot." + slotIndex,
                        "Filter " + filterIndex + " slot " + slotIndex,
                        ControlKind.TEXT_FIELD, FILTER_ACTIONS, true, false, metadata));
            }
        }
    }

    // ------------------------------------------------------------------ invoke

    private static ControlResult invokeRedstone(IndustrialMachineTile<?> machine, String controlId,
                                                Map<String, Object> args) {
        if (machine.getRedstoneManager() == null) {
            return ControlResult.fail("IF_NO_REDSTONE",
                    "Machine has no redstone manager");
        }
        String text = firstString(args, "value", "text", "mode");
        RedstoneAction action = parseEnum(RedstoneAction.class, text);
        if (action == null) {
            return ControlResult.fail("BAD_VALUE",
                    "Expected one of " + optionNames(RedstoneAction.values()));
        }
        machine.getRedstoneManager().setAction(action);
        markChanged(machine);
        return ok(controlId, "value", action.name(), "redstone action");
    }

    @SuppressWarnings({"rawtypes", "unchecked"})
    private static ControlResult invokeFilter(IndustrialMachineTile<?> machine, String controlId,
                                              Map<String, Object> args) {
        if (machine.getMultiFilterComponent() == null) {
            return ControlResult.fail("IF_NO_FILTER", "Machine has no filter component");
        }
        String remainder = controlId.substring((PREFIX + "filter.").length());
        String[] parts = remainder.split("\\.");
        if (parts.length == 2 && "mode".equals(parts[1])) {
            int filterIndex = parseIndex(parts[0]);
            List<IFilter> filters = machine.getMultiFilterComponent().getFilters();
            if (filterIndex < 0 || filterIndex >= filters.size()) {
                return ControlResult.fail("NO_SUCH_FILTER",
                        "Filter " + filterIndex + " does not exist");
            }
            IFilter filter = filters.get(filterIndex);
            filter.toggleFilterMode();
            markChanged(machine);
            return ok(controlId, "value",
                    filter.getType() == null ? "" : filter.getType().name(), "filter mode");
        }
        if (parts.length != 3 || !"slot".equals(parts[1])) {
            return ControlResult.fail("UNKNOWN_CONTROL",
                    "Malformed Industrial Foregoing filter control '" + controlId + "'");
        }
        int filterIndex = parseIndex(parts[0]);
        int slotIndex = parseIndex(parts[2]);
        List<IFilter> filters = machine.getMultiFilterComponent().getFilters();
        if (filterIndex < 0 || filterIndex >= filters.size()) {
            return ControlResult.fail("NO_SUCH_FILTER",
                    "Filter " + filterIndex + " does not exist");
        }
        IFilter filter = filters.get(filterIndex);
        FilterSlot<?>[] slots = filter.getFilterSlots();
        if (slots == null || slotIndex < 0 || slotIndex >= slots.length) {
            return ControlResult.fail("NO_SUCH_FILTER_SLOT",
                    "Filter slot " + slotIndex + " does not exist");
        }
        String operation = firstString(args, "action", "operation", "op");
        String text = firstString(args, "value", "text", "item", "id");
        if (isClear(operation, text)) {
            filter.setFilter(slotIndex, ItemStack.EMPTY);
            markChanged(machine);
            Map<String, Object> data = new LinkedHashMap<>();
            data.put("control", controlId);
            data.put("filter", filterIndex);
            data.put("slot", slotIndex);
            data.put("value", "");
            return ControlResult.ok("filter " + filterIndex + " slot " + slotIndex + " cleared",
                    data);
        }
        ItemStack parsed = parseItem(text);
        if (parsed.isEmpty()) {
            return ControlResult.fail("BAD_VALUE", "Unknown or missing item id '" + text + "'");
        }
        filter.setFilter(slotIndex, parsed);
        markChanged(machine);
        Map<String, Object> data = new LinkedHashMap<>();
        data.put("control", controlId);
        data.put("filter", filterIndex);
        data.put("slot", slotIndex);
        data.put("value", BuiltInRegistries.ITEM.getKey(parsed.getItem()).toString());
        return ControlResult.ok("filter " + filterIndex + " slot " + slotIndex + " -> "
                + data.get("value"), data);
    }

    // ------------------------------------------------------------------ helpers

    private static ControlDescriptor indicator(String id, String label, String value) {
        Map<String, String> metadata = new LinkedHashMap<>();
        metadata.put("value", value);
        return new ControlDescriptor(id, label, ControlKind.INDICATOR, Set.of(), true, false,
                metadata);
    }

    private static ControlResult ok(String controlId, String field, String value, String what) {
        Map<String, Object> data = new LinkedHashMap<>();
        data.put("control", controlId);
        data.put(field, value);
        return ControlResult.ok(what + " -> " + value, data);
    }

    private static void markChanged(BlockEntity blockEntity) {
        blockEntity.setChanged();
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

    private static boolean isClear(String operation, String text) {
        if (operation != null) {
            String op = operation.trim().toLowerCase(Locale.ROOT);
            return "clear".equals(op) || "remove".equals(op) || "reset".equals(op)
                    || "empty".equals(op) || "delete".equals(op);
        }
        return text == null || text.isBlank();
    }

    private static ItemStack parseItem(String text) {
        if (text == null || text.isBlank()) {
            return ItemStack.EMPTY;
        }
        ResourceLocation id = ResourceLocation.tryParse(text.trim());
        if (id == null) {
            return ItemStack.EMPTY;
        }
        Item item = BuiltInRegistries.ITEM.get(id);
        if (item == null || item == Items.AIR) {
            return ItemStack.EMPTY;
        }
        return new ItemStack(item);
    }

    private static int parseIndex(String raw) {
        try {
            return Integer.parseInt(raw.trim());
        } catch (NumberFormatException error) {
            return -1;
        }
    }

    private static <E extends Enum<E>> E parseEnum(Class<E> type, String text) {
        if (text == null) {
            return null;
        }
        String wanted = text.trim();
        for (E value : type.getEnumConstants()) {
            if (value.name().equalsIgnoreCase(wanted)) {
                return value;
            }
        }
        return null;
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
}
