package com.tandem.compat.functionalstorage.neoforge.mc1_21_1;

import com.buuz135.functionalstorage.block.tile.ControllableDrawerTile;
import com.buuz135.functionalstorage.block.tile.ItemControllableDrawerTile;
import com.buuz135.functionalstorage.block.tile.StorageControllerTile;
import com.buuz135.functionalstorage.inventory.BigInventoryHandler;
import com.buuz135.functionalstorage.item.ConfigurationToolItem.ConfigurationAction;
import com.buuz135.functionalstorage.util.ConnectedDrawers;
import com.hrznstudio.titanium.component.inventory.InventoryComponent;
import com.tandem.api.ControlAction;
import com.tandem.api.ControlDescriptor;
import com.tandem.api.ControlKind;
import com.tandem.api.ControlResult;
import com.tandem.api.MachineContext;
import com.tandem.api.MachineControlProvider;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.world.item.ItemStack;
import net.neoforged.neoforge.items.IItemHandler;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;

/**
 * Tandem controls for Functional Storage (1.5.x, NeoForge 1.21.1).
 *
 * <p>Only public server-side APIs are used:</p>
 * <ul>
 *   <li>{@link ControllableDrawerTile} &mdash; lock, drawer options, storage multiplier and the
 *       storage/utility upgrade inventories;</li>
 *   <li>{@link IItemHandler} from {@code getStorage()} &mdash; drawer contents and slot limits;</li>
 *   <li>{@link StorageControllerTile#getConnectedDrawers()} &mdash; controller link graph,
 *       extension count and per-position slot totals.</li>
 * </ul>
 *
 * <p>Functional Storage 1.5.5 exposes no public storage priority setting, so no synthetic
 * {@code priority} control is published. Contents and upgrade slots are read-only; moving items
 * stays on the normal menu path.</p>
 */
final class FunctionalStorageControlProvider implements MachineControlProvider {
    private static final String PREFIX = "functionalstorage.";
    private static final String STORAGE_PREFIX = PREFIX + "storage.";
    private static final String CONTROLLER_PREFIX = PREFIX + "controller.";
    private static final String UPGRADE_PREFIX = PREFIX + "upgrade.";
    private static final String OPTION_PREFIX = PREFIX + "option.";

    private static final Set<ControlAction> TOGGLE_ACTIONS =
            Set.of(ControlAction.CLICK, ControlAction.SET_VALUE, ControlAction.SELECT);
    private static final Set<ControlAction> NUMBER_ACTIONS =
            Set.of(ControlAction.SET_VALUE, ControlAction.INCREMENT, ControlAction.DECREMENT);

    /** Drawer options worth exposing as controls; LOCKING is represented by {@code .lock}. */
    private static final ConfigurationAction[] EXPOSED_OPTIONS = {
            ConfigurationAction.TOGGLE_NUMBERS,
            ConfigurationAction.TOGGLE_RENDER,
            ConfigurationAction.TOGGLE_UPGRADES,
            ConfigurationAction.INDICATOR
    };

    /** Hard cap so a huge controller cannot flood the control list. */
    private static final int MAX_STORAGE_SLOTS = 64;
    private static final int MAX_CONTROLLER_POSITIONS = 64;

    private final String providerId;
    private final String targetModId;
    private final String adapterVersion;
    private final String compiledApiVersion;

    FunctionalStorageControlProvider(String providerId, String targetModId,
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
        return context.blockEntity(net.minecraft.world.level.block.entity.BlockEntity.class)
                instanceof ControllableDrawerTile<?>;
    }

    @Override
    public List<ControlDescriptor> describe(MachineContext context) {
        if (context == null) {
            return List.of();
        }
        ControllableDrawerTile<?> drawer =
                context.blockEntity(ControllableDrawerTile.class);
        if (drawer == null) {
            return List.of();
        }
        List<ControlDescriptor> controls = new ArrayList<>();
        controls.add(lockControl(drawer));
        addOptionControls(controls, drawer);
        addIndicators(controls, drawer);
        if (drawer instanceof ItemControllableDrawerTile<?> itemDrawer) {
            addStorageControls(controls, itemDrawer.getStorage(), STORAGE_PREFIX);
        }
        addUpgradeControls(controls, drawer);
        if (drawer instanceof StorageControllerTile<?> controller) {
            addControllerControls(controls, controller);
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
        ControllableDrawerTile<?> drawer = context.blockEntity(ControllableDrawerTile.class);
        if (drawer == null) {
            return ControlResult.fail("FS_NO_DRAWER",
                    "Block entity is not a Functional Storage drawer or controller");
        }
        Map<String, Object> args = arguments == null ? Map.of() : arguments;
        try {
            if ((PREFIX + "lock").equals(controlId)) {
                return invokeLock(drawer, args);
            }
            if (controlId.startsWith(OPTION_PREFIX)) {
                return invokeOption(drawer, controlId, args);
            }
            if (controlId.startsWith(STORAGE_PREFIX)
                    || controlId.startsWith(CONTROLLER_PREFIX)
                    || controlId.startsWith(UPGRADE_PREFIX)) {
                return ControlResult.fail("READ_ONLY",
                        "Functional Storage contents, controller links and upgrade slots are"
                                + " read-only in this adapter");
            }
        } catch (RuntimeException error) {
            return ControlResult.fail("FS_ERROR", describeError(error));
        }
        return ControlResult.fail("UNKNOWN_CONTROL",
                "Unknown Functional Storage control '" + controlId + "'");
    }

    // ------------------------------------------------------------------ describe

    private static ControlDescriptor lockControl(ControllableDrawerTile<?> drawer) {
        Map<String, String> metadata = new LinkedHashMap<>();
        metadata.put("value", Boolean.toString(drawer.isLocked()));
        metadata.put("options", "true,false");
        return new ControlDescriptor(PREFIX + "lock", "Lock drawer contents",
                ControlKind.TOGGLE, TOGGLE_ACTIONS, true, false, metadata);
    }

    private static void addOptionControls(List<ControlDescriptor> controls,
                                          ControllableDrawerTile<?> drawer) {
        ControllableDrawerTile.DrawerOptions options = drawer.getDrawerOptions();
        if (options == null) {
            return;
        }
        for (ConfigurationAction option : EXPOSED_OPTIONS) {
            String name = option.getSerializedName();
            Map<String, String> metadata = new LinkedHashMap<>();
            metadata.put("option", name);
            if (option == ConfigurationAction.INDICATOR) {
                metadata.put("value", Integer.toString(options.getAdvancedValue(option)));
                metadata.put("max", Integer.toString(Math.max(0, option.getMax())));
                metadata.put("options", "0.." + Math.max(0, option.getMax()));
                controls.add(new ControlDescriptor(OPTION_PREFIX + name,
                        "Drawer indicator mode", ControlKind.SLIDER, NUMBER_ACTIONS,
                        true, false, metadata));
            } else {
                metadata.put("value", Boolean.toString(options.isActive(option)));
                metadata.put("options", "true,false");
                controls.add(new ControlDescriptor(OPTION_PREFIX + name,
                        "Drawer " + name.replace('_', ' '), ControlKind.TOGGLE,
                        TOGGLE_ACTIONS, true, false, metadata));
            }
        }
    }

    private static void addIndicators(List<ControlDescriptor> controls,
                                      ControllableDrawerTile<?> drawer) {
        addNumberIndicator(controls, PREFIX + "storage.slots", "Drawer storage slots",
                drawer.getStorageSlotAmount());
        addNumberIndicator(controls, PREFIX + "multiplier", "Storage multiplier",
                Math.round(drawer.getStorageMultiplier()));
        addBooleanIndicator(controls, PREFIX + "void", "Void upgrade installed", drawer.isVoid());
        addBooleanIndicator(controls, PREFIX + "creative", "Creative upgrade installed",
                drawer.isCreative());
    }

    private static void addStorageControls(List<ControlDescriptor> controls,
                                           IItemHandler handler, String prefix) {
        if (handler == null) {
            return;
        }
        int slots;
        try {
            slots = Math.max(0, handler.getSlots());
        } catch (RuntimeException error) {
            return;
        }
        int shown = Math.min(slots, MAX_STORAGE_SLOTS);
        int nonEmpty = 0;
        long total = 0L;
        List<BigInventoryHandler.BigStack> bigStacks = handler instanceof BigInventoryHandler big
                ? big.getStoredStacks() : null;
        for (int index = 0; index < shown; index++) {
            ItemStack stack;
            int amount;
            try {
                stack = handler.getStackInSlot(index);
                amount = stack == null ? 0 : stack.getCount();
                if (bigStacks != null && index < bigStacks.size()) {
                    BigInventoryHandler.BigStack bigStack = bigStacks.get(index);
                    if (bigStack != null) {
                        amount = bigStack.getAmount();
                        if (bigStack.getStack() != null) {
                            stack = bigStack.getStack();
                        }
                    }
                }
            } catch (RuntimeException ignored) {
                continue;
            }
            String value = stack == null || stack.isEmpty()
                    ? "" : BuiltInRegistries.ITEM.getKey(stack.getItem()).toString();
            if (!value.isEmpty()) {
                nonEmpty++;
                total += Math.max(0, amount);
            }
            int limit;
            try {
                limit = handler.getSlotLimit(index);
            } catch (RuntimeException ignored) {
                limit = -1;
            }
            Map<String, String> metadata = new LinkedHashMap<>();
            metadata.put("value", value);
            metadata.put("amount", Integer.toString(Math.max(0, amount)));
            metadata.put("limit", Integer.toString(limit));
            metadata.put("index", Integer.toString(index));
            metadata.put("size", Integer.toString(slots));
            controls.add(new ControlDescriptor(prefix + index, "Storage slot " + index,
                    ControlKind.INDICATOR, Set.of(), true, false, metadata));
        }
        Map<String, String> itemsMetadata = new LinkedHashMap<>();
        itemsMetadata.put("value", Integer.toString(nonEmpty));
        itemsMetadata.put("size", Integer.toString(slots));
        controls.add(new ControlDescriptor(prefix + "items", "Stored item types",
                ControlKind.INDICATOR, Set.of(), true, false, itemsMetadata));

        Map<String, String> totalMetadata = new LinkedHashMap<>();
        totalMetadata.put("value", Long.toString(total));
        totalMetadata.put("truncated", Boolean.toString(slots > shown));
        controls.add(new ControlDescriptor(prefix + "total", "Stored item total",
                ControlKind.INDICATOR, Set.of(), true, false, totalMetadata));
    }

    private static void addUpgradeControls(List<ControlDescriptor> controls,
                                           ControllableDrawerTile<?> drawer) {
        addUpgradeGroup(controls, "storage", drawer.getStorageUpgrades());
        addUpgradeGroup(controls, "utility", drawer.getUtilityUpgrades());
    }

    private static void addUpgradeGroup(List<ControlDescriptor> controls, String group,
                                        InventoryComponent<?> inventory) {
        if (inventory == null) {
            return;
        }
        int slots;
        try {
            slots = inventory.getSlots();
        } catch (RuntimeException error) {
            return;
        }
        Map<String, String> countMetadata = new LinkedHashMap<>();
        countMetadata.put("value", Integer.toString(slots));
        countMetadata.put("group", group);
        controls.add(new ControlDescriptor(UPGRADE_PREFIX + group + ".count",
                "Upgrade slots (" + group + ")", ControlKind.INDICATOR, Set.of(),
                true, false, countMetadata));
        int shown = Math.min(slots, MAX_STORAGE_SLOTS);
        for (int slot = 0; slot < shown; slot++) {
            ItemStack stack;
            try {
                stack = inventory.getStackInSlot(slot);
            } catch (RuntimeException ignored) {
                continue;
            }
            String value = stack == null || stack.isEmpty()
                    ? "" : BuiltInRegistries.ITEM.getKey(stack.getItem()).toString();
            Map<String, String> metadata = new LinkedHashMap<>();
            metadata.put("value", value);
            metadata.put("amount", stack == null ? "0" : Integer.toString(stack.getCount()));
            metadata.put("slot", Integer.toString(slot));
            metadata.put("group", group);
            controls.add(new ControlDescriptor(UPGRADE_PREFIX + group + "." + slot,
                    "Upgrade " + group + " " + slot, ControlKind.INDICATOR, Set.of(),
                    true, false, metadata));
        }
    }

    private static void addControllerControls(List<ControlDescriptor> controls,
                                              StorageControllerTile<?> controller) {
        ConnectedDrawers connected = controller.getConnectedDrawers();
        List<Long> positions = connected == null ? null : connected.getConnectedDrawers();
        int count = positions == null ? 0 : positions.size();

        addNumberIndicator(controls, CONTROLLER_PREFIX + "connected",
                "Connected drawers", count);
        addNumberIndicator(controls, CONTROLLER_PREFIX + "extensions",
                "Controller extensions", connected == null ? 0 : connected.getExtensions());
        addNumberIndicator(controls, CONTROLLER_PREFIX + "handlers",
                "Controller storage handlers",
                connected == null || connected.getItemHandlers() == null
                        ? 0 : connected.getItemHandlers().size());
        addNumberIndicator(controls, CONTROLLER_PREFIX + "slots",
                "Controller storage slots", controller.getStorageSlotAmount());

        if (positions == null) {
            return;
        }
        int shown = Math.min(positions.size(), MAX_CONTROLLER_POSITIONS);
        for (int index = 0; index < shown; index++) {
            Long packed = positions.get(index);
            if (packed == null) {
                continue;
            }
            BlockPos pos = BlockPos.of(packed);
            Map<String, String> metadata = new LinkedHashMap<>();
            metadata.put("value", pos.getX() + "," + pos.getY() + "," + pos.getZ());
            metadata.put("index", Integer.toString(index));
            metadata.put("pos", pos.getX() + "," + pos.getY() + "," + pos.getZ());
            controls.add(new ControlDescriptor(CONTROLLER_PREFIX + "storage." + index,
                    "Connected storage " + index, ControlKind.INDICATOR, Set.of(),
                    true, false, metadata));
        }
        if (positions.size() > shown) {
            Map<String, String> more = new LinkedHashMap<>();
            more.put("value", Integer.toString(positions.size() - shown));
            more.put("truncated", "true");
            controls.add(new ControlDescriptor(CONTROLLER_PREFIX + "storage.more",
                    "Connected storage (truncated)", ControlKind.INDICATOR, Set.of(),
                    true, false, more));
        }
    }

    private static void addNumberIndicator(List<ControlDescriptor> controls, String id,
                                           String label, long value) {
        Map<String, String> metadata = new LinkedHashMap<>();
        metadata.put("value", Long.toString(value));
        controls.add(new ControlDescriptor(id, label, ControlKind.INDICATOR, Set.of(),
                true, false, metadata));
    }

    private static void addBooleanIndicator(List<ControlDescriptor> controls, String id,
                                            String label, boolean value) {
        Map<String, String> metadata = new LinkedHashMap<>();
        metadata.put("value", Boolean.toString(value));
        metadata.put("options", "true,false");
        controls.add(new ControlDescriptor(id, label, ControlKind.INDICATOR, Set.of(),
                true, false, metadata));
    }

    // ------------------------------------------------------------------ invoke

    private static ControlResult invokeLock(ControllableDrawerTile<?> drawer,
                                            Map<String, Object> args) {
        boolean current = drawer.isLocked();
        Boolean desired = desiredBoolean(args, current);
        if (desired == null) {
            return ControlResult.fail("BAD_VALUE", "Expected true/false for the drawer lock");
        }
        if (desired != current) {
            drawer.setLocked(desired);
        }
        drawer.setChanged();
        Map<String, Object> data = new LinkedHashMap<>();
        data.put("control", PREFIX + "lock");
        data.put("value", desired);
        return ControlResult.ok("drawer lock -> " + desired, data);
    }

    private static ControlResult invokeOption(ControllableDrawerTile<?> drawer,
                                              String controlId, Map<String, Object> args) {
        String name = controlId.substring(OPTION_PREFIX.length());
        ConfigurationAction option = null;
        for (ConfigurationAction candidate : EXPOSED_OPTIONS) {
            if (candidate.getSerializedName().equalsIgnoreCase(name)) {
                option = candidate;
                break;
            }
        }
        if (option == null) {
            return ControlResult.fail("UNKNOWN_CONTROL",
                    "Unknown Functional Storage option '" + name + "'");
        }
        ControllableDrawerTile.DrawerOptions options = drawer.getDrawerOptions();
        if (options == null) {
            return ControlResult.fail("FS_NO_OPTIONS", "Drawer options are unavailable");
        }
        if (option == ConfigurationAction.INDICATOR) {
            Integer requested = intObject(args, "value", "amount", "level");
            if (requested == null) {
                return ControlResult.fail("BAD_VALUE",
                        "Expected a numeric indicator mode (0.." + option.getMax() + ")");
            }
            int clamped = Math.max(0, Math.min(requested, Math.max(0, option.getMax())));
            options.setAdvancedValue(option, clamped);
            drawer.setChanged();
            Map<String, Object> data = new LinkedHashMap<>();
            data.put("control", controlId);
            data.put("option", option.getSerializedName());
            data.put("value", clamped);
            return ControlResult.ok("drawer indicator -> " + clamped, data);
        }

        Boolean desired = desiredBoolean(args, options.isActive(option));
        if (desired == null) {
            return ControlResult.fail("BAD_VALUE", "Expected true/false for the drawer option");
        }
        options.setActive(option, desired);
        drawer.setChanged();
        Map<String, Object> data = new LinkedHashMap<>();
        data.put("control", controlId);
        data.put("option", option.getSerializedName());
        data.put("value", desired);
        return ControlResult.ok("drawer " + option.getSerializedName() + " -> " + desired, data);
    }

    // ------------------------------------------------------------------ helpers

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

    private static String firstString(Map<String, Object> args, String... keys) {
        for (String key : keys) {
            Object value = args.get(key);
            if (value != null) {
                return String.valueOf(value);
            }
        }
        return null;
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

    private static String describeError(RuntimeException error) {
        return error.getClass().getSimpleName()
                + (error.getMessage() == null ? "" : ": " + error.getMessage());
    }
}
