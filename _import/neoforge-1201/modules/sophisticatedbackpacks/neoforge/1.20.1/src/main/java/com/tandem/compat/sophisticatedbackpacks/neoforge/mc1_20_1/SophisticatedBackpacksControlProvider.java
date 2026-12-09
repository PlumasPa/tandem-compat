package com.tandem.compat.sophisticatedbackpacks.neoforge.mc1_20_1;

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
import net.p3pp3rf1y.sophisticatedbackpacks.backpack.BackpackBlockEntity;
import net.p3pp3rf1y.sophisticatedbackpacks.backpack.wrapper.IBackpackWrapper;
import net.p3pp3rf1y.sophisticatedbackpacks.common.gui.BackpackContainer;
import net.p3pp3rf1y.sophisticatedcore.upgrades.FilterLogic;
import net.p3pp3rf1y.sophisticatedcore.upgrades.IContentsFilteredUpgrade;
import net.p3pp3rf1y.sophisticatedcore.upgrades.IUpgradeWrapper;
import net.p3pp3rf1y.sophisticatedcore.upgrades.UpgradeHandler;
import net.p3pp3rf1y.sophisticatedcore.upgrades.battery.BatteryUpgradeWrapper;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;

/**
 * Tandem controls for Sophisticated Backpacks (3.26.x, NeoForge 1.20.1).
 *
 * <p>A backpack can be addressed in two ways:</p>
 * <ul>
 *   <li>a placed {@link BackpackBlockEntity} in the world, or</li>
 *   <li>the player's open {@link BackpackContainer} menu for an item backpack.</li>
 * </ul>
 *
 * <p>The public {@link IBackpackWrapper} API (upgrade handler, contents filters and battery
 * handle) is used in both cases. Controls express intent, not GUI clicks:</p>
 * <ul>
 *   <li>{@code sophisticatedbackpacks.upgrades.state} &mdash; read-only upgrade capacity and
 *       initialization state (always present for a backpack, even when empty);</li>
 *   <li>{@code sophisticatedbackpacks.upgrade.<slot>.item} &mdash; read-only item in every
 *       upgrade slot, including empty slots;</li>
 *   <li>{@code sophisticatedbackpacks.upgrade.<slot>.enabled} &mdash; upgrade/pickup toggle;</li>
 *   <li>{@code sophisticatedbackpacks.upgrade.<slot>.filter.<n>} &mdash; pickup/deposit/etc.
 *       contents filter slot;</li>
 *   <li>{@code sophisticatedbackpacks.battery.<slot>.energy} &mdash; read-only battery charge.</li>
 * </ul>
 *
 * <p>The upgrade inventory is read through the public {@link UpgradeHandler}
 * ({@code getSlots}, {@code getStackInSlot}, {@code getSlotWrappers}). It is populated only when
 * the backpack stack has contents data; a block placed with {@code /setblock} has no contents UUID
 * and the handler legitimately reports zero slots. That case is surfaced as
 * {@code GUI_UNSUPPORTED} instead of fabricating slots or writing NBT.</p>
 *
 * <p>No NBT is written directly and no {@code Screen} is clicked. Charging is performed by the
 * backpack's own battery upgrade tick; this adapter exposes the toggle and the live charge level
 * rather than inventing energy.</p>
 */
final class SophisticatedBackpacksControlProvider implements MachineControlProvider {
    private static final String PREFIX = "sophisticatedbackpacks.";
    private static final String UPGRADE_PREFIX = PREFIX + "upgrade.";
    private static final String BATTERY_PREFIX = PREFIX + "battery.";
    private static final String UPGRADES_STATE = PREFIX + "upgrades.state";

    private static final Set<ControlAction> TOGGLE_ACTIONS =
            Set.of(ControlAction.CLICK, ControlAction.SET_VALUE, ControlAction.SELECT);
    private static final Set<ControlAction> FILTER_ACTIONS =
            Set.of(ControlAction.SET_VALUE, ControlAction.SUBMIT, ControlAction.CUSTOM);

    private final String providerId;
    private final String targetModId;
    private final String adapterVersion;
    private final String compiledApiVersion;

    SophisticatedBackpacksControlProvider(String providerId, String targetModId,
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
        if (context.menu(BackpackContainer.class) != null) {
            return true;
        }
        return context.blockEntity(BlockEntity.class) instanceof BackpackBlockEntity;
    }

    @Override
    public List<ControlDescriptor> describe(MachineContext context) {
        if (context == null) {
            return List.of();
        }
        BackpackContainer menu = context.menu(BackpackContainer.class);
        int menuUpgradeSlots = -1;
        try {
            if (menu != null) {
                menuUpgradeSlots = menu.getNumberOfUpgradeSlots();
            }
        } catch (RuntimeException ignored) {
            // An uninitialized or closing menu must not hide the block-entity view.
        }
        IBackpackWrapper wrapper = wrapper(context);
        List<ControlDescriptor> controls = new ArrayList<>();
        if (wrapper == null) {
            controls.add(upgradeStateControl("GUI_UNSUPPORTED", 0, 0, menuUpgradeSlots,
                    "backpack block entity has no initialized backpack wrapper"));
            return List.copyOf(controls);
        }
        UpgradeHandler handler = wrapper.getUpgradeHandler();
        if (handler == null) {
            controls.add(upgradeStateControl("GUI_UNSUPPORTED", 0, 0, menuUpgradeSlots,
                    "backpack wrapper has no upgrade handler"));
            return List.copyOf(controls);
        }
        int capacity;
        try {
            capacity = Math.max(0, handler.getSlots());
        } catch (RuntimeException error) {
            controls.add(upgradeStateControl("GUI_UNSUPPORTED", 0, 0, menuUpgradeSlots,
                    "upgrade handler could not report slots: " + error.getClass().getSimpleName()));
            return List.copyOf(controls);
        }
        Map<Integer, IUpgradeWrapper> wrappers = handler.getSlotWrappers();
        if (wrappers == null) {
            wrappers = Map.of();
        }
        int installed = 0;
        for (int slot = 0; slot < capacity; slot++) {
            IUpgradeWrapper upgrade = wrappers.get(slot);
            ItemStack stack = upgrade == null ? handler.getStackInSlot(slot)
                    : upgrade.getUpgradeStack();
            if (stack != null && !stack.isEmpty()) {
                installed++;
            }
        }
        String status = capacity > 0 ? "OK" : "GUI_UNSUPPORTED";
        String reason = capacity > 0 ? ""
                : "upgrade handler reports 0 slots; the backpack has no contents data "
                        + "(place a real backpack item instead of /setblock)";
        controls.add(upgradeStateControl(status, capacity, installed, menuUpgradeSlots, reason));

        for (int slot = 0; slot < capacity; slot++) {
            IUpgradeWrapper upgrade = wrappers.get(slot);
            ItemStack stack;
            try {
                stack = upgrade == null ? handler.getStackInSlot(slot) : upgrade.getUpgradeStack();
            } catch (RuntimeException ignored) {
                continue;
            }
            String itemId = stack == null || stack.isEmpty()
                    ? "" : BuiltInRegistries.ITEM.getKey(stack.getItem()).toString();
            controls.add(upgradeItemControl(slot, stack, itemId));
            if (upgrade == null) {
                continue;
            }
            if (upgrade.canBeDisabled()) {
                controls.add(upgradeEnabledControl(slot, upgrade, itemId));
            }
            if (upgrade instanceof IContentsFilteredUpgrade filtered) {
                FilterLogic logic = filtered.getFilterLogic();
                if (logic != null) {
                    addFilterControls(controls, UPGRADE_PREFIX + slot + ".filter.", logic,
                            slot, itemId);
                }
            }
            if (upgrade instanceof BatteryUpgradeWrapper battery) {
                controls.add(batteryControl(slot, battery, itemId));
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
        Map<String, Object> args = arguments == null ? Map.of() : arguments;
        try {
            if (UPGRADES_STATE.equals(controlId)) {
                return ControlResult.fail("READ_ONLY",
                        "Upgrade capacity/state is reported by the backpack and cannot be set");
            }
            if (controlId.startsWith(UPGRADE_PREFIX)) {
                if (controlId.endsWith(".item")) {
                    return ControlResult.fail("READ_ONLY",
                            "Upgrade slot contents are read-only; use the backpack menu to move "
                                    + "upgrade items");
                }
                return invokeUpgrade(context, controlId, args);
            }
            if (controlId.startsWith(BATTERY_PREFIX)) {
                return ControlResult.fail("READ_ONLY",
                        "Battery charge is reported by the backpack and cannot be set");
            }
        } catch (RuntimeException error) {
            return ControlResult.fail("SB_ERROR", describeError(error));
        }
        return ControlResult.fail("UNKNOWN_CONTROL",
                "Unknown Sophisticated Backpacks control '" + controlId + "'");
    }

    // ------------------------------------------------------------------ describe

    private static void addFilterControls(List<ControlDescriptor> controls, String prefix,
                                          FilterLogic logic, int slot, String upgradeId) {
        var filterHandler = logic.getFilterHandler();
        if (filterHandler == null) {
            return;
        }
        int size = Math.max(0, filterHandler.getSlots());
        for (int index = 0; index < size; index++) {
            ItemStack current = filterHandler.getStackInSlot(index);
            String value = current == null || current.isEmpty()
                    ? "" : BuiltInRegistries.ITEM.getKey(current.getItem()).toString();
            Map<String, String> metadata = new LinkedHashMap<>();
            metadata.put("value", value);
            metadata.put("amount", current == null || current.isEmpty()
                    ? "0" : Integer.toString(current.getCount()));
            metadata.put("options", "item_id");
            metadata.put("action", "add|clear");
            metadata.put("index", Integer.toString(index));
            metadata.put("size", Integer.toString(size));
            metadata.put("source", "upgrade_filter");
            metadata.put("slot", Integer.toString(slot));
            metadata.put("upgrade", upgradeId);
            controls.add(new ControlDescriptor(prefix + index, "Upgrade filter " + index,
                    ControlKind.TEXT_FIELD, FILTER_ACTIONS, true, false, metadata));
        }
    }

    private static ControlDescriptor upgradeStateControl(String status, int capacity, int installed,
                                                         int menuUpgradeSlots, String reason) {
        Map<String, String> metadata = new LinkedHashMap<>();
        metadata.put("value", status);
        metadata.put("status", status);
        if ("GUI_UNSUPPORTED".equals(status)) {
            metadata.put("code", "GUI_UNSUPPORTED");
        }
        metadata.put("capacity", Integer.toString(capacity));
        metadata.put("installed", Integer.toString(installed));
        metadata.put("empty", Integer.toString(Math.max(0, capacity - installed)));
        metadata.put("menu_upgrade_slots", Integer.toString(menuUpgradeSlots));
        metadata.put("read_only", "true");
        if (reason != null && !reason.isBlank()) {
            metadata.put("reason", reason);
        }
        return new ControlDescriptor(UPGRADES_STATE, "Upgrade slots", ControlKind.INDICATOR,
                Set.of(ControlAction.CLICK), true, false, metadata);
    }

    private static ControlDescriptor upgradeItemControl(int slot, ItemStack stack, String itemId) {
        boolean empty = stack == null || stack.isEmpty();
        Map<String, String> metadata = new LinkedHashMap<>();
        metadata.put("value", itemId);
        metadata.put("empty", Boolean.toString(empty));
        metadata.put("slot", Integer.toString(slot));
        metadata.put("read_only", "true");
        if (!empty) {
            metadata.put("amount", Integer.toString(stack.getCount()));
            metadata.put("upgrade", itemId);
        }
        return new ControlDescriptor(UPGRADE_PREFIX + slot + ".item",
                "Upgrade slot " + slot, ControlKind.INDICATOR, Set.of(), true, false, metadata);
    }

    private static ControlDescriptor upgradeEnabledControl(int slot, IUpgradeWrapper upgrade,
                                                            String itemId) {
        Map<String, String> metadata = new LinkedHashMap<>();
        metadata.put("value", Boolean.toString(upgrade.isEnabled()));
        metadata.put("options", "true,false");
        metadata.put("slot", Integer.toString(slot));
        metadata.put("upgrade", itemId);
        return new ControlDescriptor(UPGRADE_PREFIX + slot + ".enabled",
                "Upgrade " + slot + " enabled", ControlKind.TOGGLE, TOGGLE_ACTIONS,
                true, false, metadata);
    }

    private static ControlDescriptor batteryControl(int slot, BatteryUpgradeWrapper battery,
                                                    String itemId) {
        int stored = battery.getEnergyStored();
        int max = battery.getMaxEnergyStored();
        Map<String, String> metadata = new LinkedHashMap<>();
        metadata.put("value", Integer.toString(stored));
        metadata.put("max", Integer.toString(max));
        metadata.put("unit", "FE");
        metadata.put("slot", Integer.toString(slot));
        metadata.put("upgrade", itemId);
        return new ControlDescriptor(BATTERY_PREFIX + slot + ".energy",
                "Battery " + slot + " charge", ControlKind.INDICATOR, Set.of(),
                true, false, metadata);
    }

    // ------------------------------------------------------------------ invoke

    private ControlResult invokeUpgrade(MachineContext context, String controlId,
                                        Map<String, Object> args) {
        IBackpackWrapper wrapper = wrapper(context);
        if (wrapper == null) {
            return ControlResult.fail("SB_NO_WRAPPER",
                    "No Sophisticated Backpack is available in this context");
        }
        UpgradeHandler handler = wrapper.getUpgradeHandler();
        if (handler == null) {
            return ControlResult.fail("SB_NO_UPGRADES",
                    "Backpack has no upgrade inventory");
        }
        String remainder = controlId.substring(UPGRADE_PREFIX.length());
        String[] parts = remainder.split("\\.");
        if (parts.length < 2) {
            return ControlResult.fail("UNKNOWN_CONTROL",
                    "Malformed Sophisticated Backpacks upgrade control");
        }
        int slot;
        try {
            slot = Integer.parseInt(parts[0]);
        } catch (NumberFormatException error) {
            return ControlResult.fail("UNKNOWN_CONTROL", "Malformed upgrade slot");
        }
        IUpgradeWrapper upgrade = handler.getSlotWrappers().get(slot);
        if (upgrade == null) {
            return ControlResult.fail("NO_SUCH_UPGRADE",
                    "Upgrade slot " + slot + " is empty or not runnable");
        }

        if ("enabled".equals(parts[1]) && parts.length == 2) {
            return invokeUpgradeEnabled(context, slot, upgrade, args);
        }
        if ("filter".equals(parts[1]) && parts.length == 3) {
            if (!(upgrade instanceof IContentsFilteredUpgrade filtered)) {
                return ControlResult.fail("SB_NOT_FILTERED_UPGRADE",
                        "Upgrade " + slot + " has no contents filter");
            }
            int index = parseIndex(parts[2]);
            if (index < 0) {
                return ControlResult.fail("UNKNOWN_CONTROL", "Malformed filter index");
            }
            return invokeFilter(context, UPGRADE_PREFIX + slot + ".filter.", index,
                    filtered.getFilterLogic(), args);
        }
        return ControlResult.fail("UNKNOWN_CONTROL",
                "Unknown Sophisticated Backpacks upgrade control '" + controlId + "'");
    }

    private ControlResult invokeUpgradeEnabled(MachineContext context, int slot,
                                               IUpgradeWrapper upgrade,
                                               Map<String, Object> args) {
        if (!upgrade.canBeDisabled()) {
            return ControlResult.fail("SB_UPGRADE_FIXED",
                    "Upgrade " + slot + " cannot be disabled");
        }
        Boolean desired = desiredBoolean(args, upgrade.isEnabled());
        if (desired == null) {
            return ControlResult.fail("BAD_VALUE", "Expected true/false for the upgrade");
        }
        upgrade.setEnabled(desired);
        markChanged(context);
        Map<String, Object> data = new LinkedHashMap<>();
        data.put("control", UPGRADE_PREFIX + slot + ".enabled");
        data.put("slot", slot);
        data.put("value", desired);
        return ControlResult.ok("upgrade " + slot + " enabled -> " + desired, data);
    }

    private ControlResult invokeFilter(MachineContext context, String prefix, int index,
                                       FilterLogic logic, Map<String, Object> args) {
        if (logic == null) {
            return ControlResult.fail("SB_NO_FILTER", "This upgrade has no filter");
        }
        var filterHandler = logic.getFilterHandler();
        if (filterHandler == null || index < 0 || index >= filterHandler.getSlots()) {
            return ControlResult.fail("NO_SUCH_FILTER", "Filter slot " + index
                    + " does not exist");
        }
        String operation = firstString(args, "action", "operation", "op");
        String text = firstString(args, "value", "text", "item", "id", "filter");
        boolean clear = isClear(operation, text);
        if (clear) {
            filterHandler.setStackInSlot(index, ItemStack.EMPTY);
            markChanged(context);
            Map<String, Object> data = new LinkedHashMap<>();
            data.put("control", prefix + index);
            data.put("index", index);
            data.put("value", "");
            return ControlResult.ok("filter " + index + " cleared", data);
        }
        FilterItem parsed = parseItem(text, intArgument(args, 1, "amount", "count"));
        if (parsed.error() != null) {
            return ControlResult.fail("BAD_VALUE", parsed.error());
        }
        filterHandler.setStackInSlot(index, parsed.stack());
        markChanged(context);
        Map<String, Object> data = new LinkedHashMap<>();
        data.put("control", prefix + index);
        data.put("index", index);
        data.put("value", BuiltInRegistries.ITEM.getKey(parsed.stack().getItem()).toString());
        data.put("amount", parsed.stack().getCount());
        return ControlResult.ok("filter " + index + " -> " + data.get("value")
                + " x" + parsed.stack().getCount(), data);
    }

    // ------------------------------------------------------------------ helpers

    private static IBackpackWrapper wrapper(MachineContext context) {
        BackpackContainer menu = context.menu(BackpackContainer.class);
        if (menu != null) {
            IBackpackWrapper fromMenu = menu.getStorageWrapper();
            if (fromMenu != null) {
                return fromMenu;
            }
        }
        BlockEntity blockEntity = context.blockEntity(BlockEntity.class);
        if (blockEntity instanceof BackpackBlockEntity backpack) {
            return backpack.getBackpackWrapper();
        }
        return null;
    }

    private static void markChanged(MachineContext context) {
        BlockEntity blockEntity = context.blockEntity(BlockEntity.class);
        if (blockEntity != null) {
            blockEntity.setChanged();
        }
    }

    private static int parseIndex(String raw) {
        try {
            return Integer.parseInt(raw);
        } catch (NumberFormatException error) {
            return -1;
        }
    }

    private static boolean isClear(String operation, String text) {
        if (operation != null) {
            String op = operation.trim().toLowerCase(Locale.ROOT);
            return "clear".equals(op) || "remove".equals(op) || "reset".equals(op)
                    || "empty".equals(op) || "delete".equals(op);
        }
        return text == null || text.isBlank();
    }

    private static FilterItem parseItem(String text, int amount) {
        if (text == null || text.isBlank()) {
            return new FilterItem(ItemStack.EMPTY, "An item id is required");
        }
        ResourceLocation id = ResourceLocation.tryParse(text.trim());
        if (id == null) {
            return new FilterItem(ItemStack.EMPTY, "Invalid item id '" + text + "'");
        }
        Item item = BuiltInRegistries.ITEM.get(id);
        if (item == null || item == Items.AIR) {
            return new FilterItem(ItemStack.EMPTY, "Unknown item id '" + text + "'");
        }
        int count = Math.max(1, Math.min(amount, 64));
        return new FilterItem(new ItemStack(item, count), null);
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

    private static Boolean desiredBoolean(Map<String, Object> args, boolean current) {
        String text = firstString(args, "value", "text", "enabled", "state");
        if (text == null || text.isBlank()) {
            return !current;
        }
        String value = text.trim().toLowerCase(Locale.ROOT);
        if ("true".equals(value) || "on".equals(value) || "yes".equals(value)
                || "1".equals(value) || "enabled".equals(value)) {
            return Boolean.TRUE;
        }
        if ("false".equals(value) || "off".equals(value) || "no".equals(value)
                || "0".equals(value) || "disabled".equals(value)) {
            return Boolean.FALSE;
        }
        return null;
    }

    private static String describeError(RuntimeException error) {
        return error.getClass().getSimpleName()
                + (error.getMessage() == null ? "" : ": " + error.getMessage());
    }

    private record FilterItem(ItemStack stack, String error) {
    }
}
