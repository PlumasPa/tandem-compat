package com.tandem.compat.industrialforegoing.neoforge.mc1_21_1;

import com.buuz135.industrial.block.tile.IndustrialMachineTile;
import com.hrznstudio.titanium.api.filter.FilterSlot;
import com.hrznstudio.titanium.api.filter.IFilter;
import com.hrznstudio.titanium.block.redstone.RedstoneAction;
import com.hrznstudio.titanium.block.redstone.RedstoneManager;
import com.hrznstudio.titanium.component.energy.EnergyStorageComponent;
import com.hrznstudio.titanium.component.filter.MultiFilterComponent;
import com.hrznstudio.titanium.component.fluid.MultiTankComponent;
import com.hrznstudio.titanium.component.inventory.MultiInventoryComponent;
import com.hrznstudio.titanium.component.sideness.IFacingComponent;
import com.hrznstudio.titanium.component.sideness.IFacingComponent.FaceMode;
import com.hrznstudio.titanium.util.FacingUtil;
import com.hrznstudio.titanium.util.FacingUtil.Sideness;
import com.tandem.api.ControlAction;
import com.tandem.api.ControlDescriptor;
import com.tandem.api.ControlKind;
import com.tandem.api.ControlResult;
import com.tandem.api.MachineContext;
import com.tandem.api.MachineControlProvider;
import net.minecraft.core.Direction;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;

/**
 * Tandem controls for Industrial Foregoing machines (1.21.1, NeoForge).
 *
 * <p>Everything is driven by the public Titanium component API that Industrial Foregoing machines
 * expose through {@link IndustrialMachineTile}: {@link IFacingComponent} side modes for every
 * sided inventory/tank, the {@link RedstoneManager} action, the multi-filter slot list, the
 * augment inventory and the machine energy buffer. No NBT is read or written and no GUI packet
 * is forged.</p>
 *
 * <p>Control ids describe intent, not GUI pixels:</p>
 * <ul>
 *   <li>{@code industrialforegoing.side.<handler>.<side>} &mdash; side mode
 *       ({@code none/enabled/push/pull}) of a named inventory or tank;</li>
 *   <li>{@code industrialforegoing.redstone} &mdash; redstone action
 *       ({@code ignore/no_redstone/with_redstone/once});</li>
 *   <li>{@code industrialforegoing.filter.<name>.mode} and
 *       {@code industrialforegoing.filter.<name>.<slot>} &mdash; filter list mode and ghost
 *       item;</li>
 *   <li>{@code industrialforegoing.energy}/{@code .status}/{@code .augments} &mdash; read-only
 *       status.</li>
 * </ul>
 *
 * <p>Sides are absolute ({@code north/east/south/west/up/down}) and are translated to Titanium's
 * relative {@link Sideness} with the machine facing, exactly like the machine GUI does.</p>
 */
final class IndustrialForegoingControlProvider implements MachineControlProvider {
    private static final String PREFIX = "industrialforegoing.";
    private static final String SIDE_PREFIX = PREFIX + "side.";
    private static final String FILTER_PREFIX = PREFIX + "filter.";
    private static final String REDSTONE = PREFIX + "redstone";
    private static final String ENERGY = PREFIX + "energy";
    private static final String STATUS = PREFIX + "status";
    private static final String AUGMENTS = PREFIX + "augments";

    private static final Set<ControlAction> SELECT_ACTIONS =
            Set.of(ControlAction.SELECT, ControlAction.SET_VALUE);
    private static final Set<ControlAction> TOGGLE_ACTIONS =
            Set.of(ControlAction.CLICK, ControlAction.SET_VALUE, ControlAction.SELECT);
    private static final Set<ControlAction> TEXT_ACTIONS = Set.of(ControlAction.SET_VALUE);

    private final String providerId;
    private final String targetModId;
    private final String adapterVersion;
    private final String compiledApiVersion;

    IndustrialForegoingControlProvider(String providerId, String targetModId,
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
        return context != null && context.blockEntity(IndustrialMachineTile.class) != null;
    }

    @Override
    public List<ControlDescriptor> describe(MachineContext context) {
        IndustrialMachineTile<?> machine = context == null ? null
                : context.blockEntity(IndustrialMachineTile.class);
        if (machine == null) {
            return List.of();
        }
        List<ControlDescriptor> controls = new ArrayList<>();
        controls.add(statusControl(machine));
        controls.add(energyControl(machine));

        RedstoneManager<RedstoneAction> redstone = machine.getRedstoneManager();
        if (redstone != null) {
            controls.add(redstoneControl(redstone));
        }

        List<IFacingComponent> handlers = facingHandlers(machine);
        for (IFacingComponent handler : handlers) {
            String name = sanitize(handler.getName());
            FaceMode[] modes = handler.getValidFacingModes();
            for (Direction side : Direction.values()) {
                Sideness sideness = sideness(machine, side);
                FaceMode current = handler.getFacingModes().get(sideness);
                controls.add(sideControl(SIDE_PREFIX + name + "." + sideName(side), handler,
                        side, sideness, current, modes));
            }
        }

        MultiFilterComponent filters = machine.getMultiFilterComponent();
        if (filters != null && filters.getFilters() != null) {
            for (IFilter<?> filter : filters.getFilters()) {
                if (filter == null) {
                    continue;
                }
                String name = sanitize(filter.getName());
                controls.add(filterModeControl(FILTER_PREFIX + name + ".mode", filter));
                FilterSlot<?>[] slots = filter.getFilterSlots();
                if (slots != null) {
                    for (int i = 0; i < slots.length; i++) {
                        controls.add(filterSlotControl(FILTER_PREFIX + name + "." + i, filter, i));
                    }
                }
            }
        }

        controls.add(augmentsControl(machine));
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
            return ControlResult.fail("INDUSTRIALFOREGOING_NOT_A_MACHINE",
                    "Block entity is not an Industrial Foregoing machine");
        }
        Map<String, Object> args = arguments == null ? Map.of() : arguments;
        try {
            if (STATUS.equals(controlId) || ENERGY.equals(controlId) || AUGMENTS.equals(controlId)) {
                return ControlResult.fail("READ_ONLY", "Control '" + controlId + "' is read-only");
            }
            if (REDSTONE.equals(controlId)) {
                return invokeRedstone(machine, args);
            }
            if (controlId.startsWith(SIDE_PREFIX)) {
                return invokeSide(machine, controlId, args);
            }
            if (controlId.startsWith(FILTER_PREFIX)) {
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

    private ControlResult invokeRedstone(IndustrialMachineTile<?> machine, Map<String, Object> args) {
        RedstoneManager<RedstoneAction> manager = machine.getRedstoneManager();
        if (manager == null) {
            return ControlResult.fail("INDUSTRIALFOREGOING_NO_REDSTONE",
                    "Machine has no redstone manager");
        }
        String text = firstString(args, "value", "text", "mode", "action");
        RedstoneAction desired = parseRedstoneAction(text);
        if (desired == null) {
            return ControlResult.fail("BAD_VALUE",
                    "Expected one of ignore/no_redstone/with_redstone/once");
        }
        manager.setAction(desired);
        machine.setChanged();
        machine.markForUpdate();
        Map<String, Object> data = new LinkedHashMap<>();
        data.put("control", REDSTONE);
        data.put("value", redstoneName(desired));
        return ControlResult.ok("redstone -> " + redstoneName(desired), data);
    }

    private ControlResult invokeSide(IndustrialMachineTile<?> machine, String controlId,
                                     Map<String, Object> args) {
        String remainder = controlId.substring(SIDE_PREFIX.length());
        int dot = remainder.lastIndexOf('.');
        if (dot <= 0) {
            return ControlResult.fail("UNKNOWN_CONTROL", "Malformed side control '" + controlId + "'");
        }
        String handlerName = remainder.substring(0, dot);
        Direction side = Direction.byName(remainder.substring(dot + 1));
        if (side == null) {
            return ControlResult.fail("UNKNOWN_SIDE", "Unknown side in '" + controlId + "'");
        }
        IFacingComponent handler = findHandler(machine, handlerName);
        if (handler == null) {
            return ControlResult.fail("UNKNOWN_HANDLER",
                    "No sided inventory/tank named '" + handlerName + "'");
        }
        String text = firstString(args, "value", "text", "mode");
        FaceMode desired = parseFaceMode(text);
        if (desired == null) {
            return ControlResult.fail("BAD_VALUE", "Expected one of none/enabled/push/pull");
        }
        FaceMode[] modes = handler.getValidFacingModes();
        int index = indexOf(modes, desired);
        if (index < 0) {
            return ControlResult.fail("UNSUPPORTED_VALUE",
                    "Mode '" + faceModeName(desired) + "' is not valid for '" + handlerName + "'");
        }
        Sideness sideness = sideness(machine, side);
        boolean changed;
        if (isInventoryHandler(machine, handler)) {
            changed = machine.getMultiInventoryComponent()
                    .handleFacingChange(handler.getName(), sideness, index);
        } else {
            changed = machine.getMultiTankComponent()
                    .handleFacingChange(handler.getName(), sideness, index);
        }
        if (changed) {
            machine.setChanged();
            machine.markForUpdate();
        }
        Map<String, Object> data = new LinkedHashMap<>();
        data.put("control", controlId);
        data.put("handler", handler.getName());
        data.put("side", sideName(side));
        data.put("relative_side", sideness.name().toLowerCase(Locale.ROOT));
        data.put("value", faceModeName(desired));
        data.put("changed", changed);
        return ControlResult.ok("side " + sideName(side) + " of " + handler.getName()
                + " -> " + faceModeName(desired), data);
    }

    private ControlResult invokeFilter(IndustrialMachineTile<?> machine, String controlId,
                                       Map<String, Object> args) {
        MultiFilterComponent filters = machine.getMultiFilterComponent();
        if (filters == null || filters.getFilters() == null) {
            return ControlResult.fail("INDUSTRIALFOREGOING_NO_FILTER",
                    "Machine has no filters");
        }
        String remainder = controlId.substring(FILTER_PREFIX.length());
        int dot = remainder.lastIndexOf('.');
        if (dot <= 0) {
            return ControlResult.fail("UNKNOWN_CONTROL", "Malformed filter control '" + controlId + "'");
        }
        String filterName = remainder.substring(0, dot);
        String slotPart = remainder.substring(dot + 1);
        IFilter<?> filter = findFilter(filters, filterName);
        if (filter == null) {
            return ControlResult.fail("UNKNOWN_FILTER", "No filter named '" + filterName + "'");
        }
        if ("mode".equals(slotPart)) {
            String text = firstString(args, "value", "text", "mode");
            Boolean whitelist = parseWhitelist(text);
            if (whitelist == null) {
                return ControlResult.fail("BAD_VALUE", "Expected whitelist or blacklist");
            }
            boolean current = isWhitelist(filter);
            if (current != whitelist) {
                filter.toggleFilterMode();
            }
            machine.setChanged();
            machine.markForUpdate();
            Map<String, Object> data = new LinkedHashMap<>();
            data.put("control", controlId);
            data.put("value", whitelist ? "whitelist" : "blacklist");
            return ControlResult.ok("filter " + filter.getName() + " -> "
                    + (whitelist ? "whitelist" : "blacklist"), data);
        }

        int slot;
        try {
            slot = Integer.parseInt(slotPart);
        } catch (NumberFormatException error) {
            return ControlResult.fail("UNKNOWN_CONTROL", "Malformed filter slot '" + slotPart + "'");
        }
        FilterSlot<?>[] slots = filter.getFilterSlots();
        if (slots == null || slot < 0 || slot >= slots.length) {
            return ControlResult.fail("OUT_OF_RANGE",
                    "Filter slot " + slot + " is outside 0.." + (slots == null ? 0 : slots.length - 1));
        }
        String text = firstString(args, "item", "value", "text", "id");
        ItemStack stack = parseStack(text);
        if (stack == null) {
            return ControlResult.fail("BAD_VALUE", "Unknown item id '" + text + "'");
        }
        filter.setFilter(slot, stack);
        machine.setChanged();
        machine.markForUpdate();
        Map<String, Object> data = new LinkedHashMap<>();
        data.put("control", controlId);
        data.put("slot", slot);
        data.put("value", stack.isEmpty() ? "" : BuiltInRegistries.ITEM.getKey(stack.getItem()).toString());
        return ControlResult.ok("filter " + filter.getName() + " slot " + slot + " -> "
                + (stack.isEmpty() ? "empty" : data.get("value")), data);
    }

    private static ControlDescriptor statusControl(IndustrialMachineTile<?> machine) {
        Map<String, String> metadata = new LinkedHashMap<>();
        metadata.put("active", Boolean.toString(machine.isActive()));
        metadata.put("paused", Boolean.toString(machine.isPaused()));
        metadata.put("facing", sideName(machine.getFacingDirection()));
        RedstoneManager<RedstoneAction> redstone = machine.getRedstoneManager();
        metadata.put("redstone", redstone == null ? "none" : redstoneName(redstone.getAction()));
        EnergyStorageComponent<?> energy = machine.getEnergyStorage();
        metadata.put("energy", Integer.toString(energy == null ? 0 : energy.getEnergyStored()));
        metadata.put("energy_capacity", Integer.toString(energy == null ? 0 : energy.getMaxEnergyStored()));
        metadata.put("augments", Integer.toString(machine.getInstalledAugments().size()));
        return new ControlDescriptor(STATUS, "Machine status", ControlKind.INDICATOR,
                Set.of(), true, false, metadata);
    }

    private static ControlDescriptor energyControl(IndustrialMachineTile<?> machine) {
        EnergyStorageComponent<?> energy = machine.getEnergyStorage();
        Map<String, String> metadata = new LinkedHashMap<>();
        metadata.put("value", Integer.toString(energy == null ? 0 : energy.getEnergyStored()));
        metadata.put("capacity", Integer.toString(energy == null ? 0 : energy.getMaxEnergyStored()));
        metadata.put("unit", "FE");
        return new ControlDescriptor(ENERGY, "Energy buffer", ControlKind.INDICATOR,
                Set.of(), energy != null, false, metadata);
    }

    private static ControlDescriptor augmentsControl(IndustrialMachineTile<?> machine) {
        List<String> names = new ArrayList<>();
        for (ItemStack stack : machine.getInstalledAugments()) {
            if (!stack.isEmpty()) {
                names.add(BuiltInRegistries.ITEM.getKey(stack.getItem()).toString());
            }
        }
        Map<String, String> metadata = new LinkedHashMap<>();
        metadata.put("count", Integer.toString(names.size()));
        metadata.put("items", String.join(",", names));
        return new ControlDescriptor(AUGMENTS, "Installed augments", ControlKind.INDICATOR,
                Set.of(), true, false, metadata);
    }

    private static ControlDescriptor redstoneControl(RedstoneManager<RedstoneAction> manager) {
        Map<String, String> metadata = new LinkedHashMap<>();
        metadata.put("value", redstoneName(manager.getAction()));
        metadata.put("options", "ignore,no_redstone,with_redstone,once");
        return new ControlDescriptor(REDSTONE, "Redstone control", ControlKind.DROPDOWN,
                SELECT_ACTIONS, true, false, metadata);
    }

    private static ControlDescriptor sideControl(String id, IFacingComponent handler, Direction side,
                                                 Sideness sideness, FaceMode current,
                                                 FaceMode[] modes) {
        Map<String, String> metadata = new LinkedHashMap<>();
        metadata.put("value", faceModeName(current));
        metadata.put("options", faceModeOptions(modes));
        metadata.put("handler", handler.getName());
        metadata.put("side", sideName(side));
        metadata.put("relative_side", sideness.name().toLowerCase(Locale.ROOT));
        metadata.put("scope", "side");
        return new ControlDescriptor(id, handler.getName() + " " + sideName(side),
                ControlKind.DROPDOWN, SELECT_ACTIONS, modes != null && modes.length > 0, false,
                metadata);
    }

    private static ControlDescriptor filterModeControl(String id, IFilter<?> filter) {
        Map<String, String> metadata = new LinkedHashMap<>();
        metadata.put("value", isWhitelist(filter) ? "whitelist" : "blacklist");
        metadata.put("options", "whitelist,blacklist");
        metadata.put("filter", filter.getName());
        return new ControlDescriptor(id, filter.getName() + " mode", ControlKind.DROPDOWN,
                SELECT_ACTIONS, true, false, metadata);
    }

    private static ControlDescriptor filterSlotControl(String id, IFilter<?> filter, int slot) {
        FilterSlot<?>[] slots = filter.getFilterSlots();
        Object value = slots != null && slot < slots.length ? slots[slot].getFilter() : null;
        String current = "";
        if (value instanceof ItemStack stack && !stack.isEmpty()) {
            current = BuiltInRegistries.ITEM.getKey(stack.getItem()).toString();
        }
        Map<String, String> metadata = new LinkedHashMap<>();
        metadata.put("value", current);
        metadata.put("filter", filter.getName());
        metadata.put("slot", Integer.toString(slot));
        metadata.put("accepts", "item id, or empty to clear");
        return new ControlDescriptor(id, filter.getName() + " slot " + slot,
                ControlKind.TEXT_FIELD, TEXT_ACTIONS, true, false, metadata);
    }

    private static List<IFacingComponent> facingHandlers(IndustrialMachineTile<?> machine) {
        List<IFacingComponent> handlers = new ArrayList<>();
        MultiInventoryComponent<?> inventories = machine.getMultiInventoryComponent();
        if (inventories != null) {
            for (Object candidate : inventories.getInventoryHandlers()) {
                if (candidate instanceof IFacingComponent facing && hasModes(facing)) {
                    handlers.add(facing);
                }
            }
        }
        MultiTankComponent<?> tanks = machine.getMultiTankComponent();
        if (tanks != null) {
            for (Object candidate : tanks.getTanks()) {
                if (candidate instanceof IFacingComponent facing && hasModes(facing)) {
                    handlers.add(facing);
                }
            }
        }
        return handlers;
    }

    private static boolean hasModes(IFacingComponent handler) {
        FaceMode[] modes = handler.getValidFacingModes();
        return modes != null && modes.length > 0;
    }

    private static IFacingComponent findHandler(IndustrialMachineTile<?> machine, String sanitizedName) {
        for (IFacingComponent handler : facingHandlers(machine)) {
            if (sanitize(handler.getName()).equals(sanitizedName)) {
                return handler;
            }
        }
        return null;
    }

    private static boolean isInventoryHandler(IndustrialMachineTile<?> machine, IFacingComponent handler) {
        MultiInventoryComponent<?> inventories = machine.getMultiInventoryComponent();
        if (inventories == null) {
            return false;
        }
        for (Object candidate : inventories.getInventoryHandlers()) {
            if (candidate == handler) {
                return true;
            }
        }
        return false;
    }

    private static IFilter<?> findFilter(MultiFilterComponent filters, String sanitizedName) {
        for (IFilter<?> filter : filters.getFilters()) {
            if (filter != null && sanitize(filter.getName()).equals(sanitizedName)) {
                return filter;
            }
        }
        return null;
    }

    private static boolean isWhitelist(IFilter<?> filter) {
        return filter.getType() == IFilter.Type.WHITELIST;
    }

    private static Boolean parseWhitelist(String text) {
        if (text == null) {
            return null;
        }
        return switch (text.trim().toLowerCase(Locale.ROOT)) {
            case "whitelist", "white", "allow", "allowlist", "true" -> Boolean.TRUE;
            case "blacklist", "black", "deny", "false" -> Boolean.FALSE;
            default -> null;
        };
    }

    private static RedstoneAction parseRedstoneAction(String text) {
        if (text == null) {
            return null;
        }
        String wanted = text.trim();
        for (RedstoneAction action : RedstoneAction.values()) {
            if (action.name().equalsIgnoreCase(wanted)
                    || redstoneName(action).equalsIgnoreCase(wanted)
                    || action.getName().equalsIgnoreCase(wanted)) {
                return action;
            }
        }
        return null;
    }

    private static String redstoneName(RedstoneAction action) {
        return action == null ? "ignore" : action.name().toLowerCase(Locale.ROOT);
    }

    private static FaceMode parseFaceMode(String text) {
        if (text == null) {
            return null;
        }
        for (FaceMode mode : FaceMode.values()) {
            if (mode.name().equalsIgnoreCase(text.trim())) {
                return mode;
            }
        }
        return null;
    }

    private static String faceModeName(FaceMode mode) {
        return mode == null ? "none" : mode.name().toLowerCase(Locale.ROOT);
    }

    private static String faceModeOptions(FaceMode[] modes) {
        if (modes == null || modes.length == 0) {
            return "none";
        }
        List<String> names = new ArrayList<>();
        for (FaceMode mode : modes) {
            names.add(faceModeName(mode));
        }
        return String.join(",", names);
    }

    private static int indexOf(FaceMode[] modes, FaceMode desired) {
        if (modes == null) {
            return -1;
        }
        for (int i = 0; i < modes.length; i++) {
            if (modes[i] == desired) {
                return i;
            }
        }
        return -1;
    }

    private static Sideness sideness(IndustrialMachineTile<?> machine, Direction side) {
        Direction facing = machine.getFacingDirection();
        return FacingUtil.getFacingRelative(facing == null ? Direction.NORTH : facing, side);
    }

    private static ItemStack parseStack(String text) {
        if (text == null) {
            return null;
        }
        String value = text.trim();
        if (value.isEmpty() || "empty".equalsIgnoreCase(value) || "none".equalsIgnoreCase(value)
                || "air".equalsIgnoreCase(value)) {
            return ItemStack.EMPTY;
        }
        ResourceLocation id = ResourceLocation.tryParse(value);
        if (id == null) {
            return null;
        }
        Item item = BuiltInRegistries.ITEM.get(id);
        if (item == null || item == net.minecraft.world.item.Items.AIR) {
            return null;
        }
        return new ItemStack(item);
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

    private static String sanitize(String name) {
        if (name == null || name.isBlank()) {
            return "unnamed";
        }
        return name.trim().toLowerCase(Locale.ROOT).replaceAll("[^a-z0-9_]+", "_");
    }

    private static String sideName(Direction direction) {
        return direction == null ? "unknown" : direction.getName();
    }
}
