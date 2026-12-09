package com.tandem.compat.ae2.neoforge.mc1_20_1;

import appeng.api.config.Setting;
import appeng.api.implementations.blockentities.IChestOrDrive;
import appeng.api.parts.IPart;
import appeng.api.parts.IPartHost;
import appeng.api.stacks.GenericStack;
import appeng.api.storage.cells.CellState;
import appeng.api.util.IConfigManager;
import appeng.api.util.IConfigurableObject;
import appeng.blockentity.misc.InterfaceBlockEntity;
import appeng.helpers.IConfigInvHost;
import appeng.helpers.InterfaceLogicHost;
import appeng.helpers.externalstorage.GenericStackInv;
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
import net.minecraft.world.level.block.entity.BlockEntity;

import java.util.ArrayList;
import java.util.Collections;
import java.util.Comparator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;

/**
 * Tandem controls for Applied Energistics 2 parts (15.3.x, NeoForge 1.20.1).
 *
 * <p>Targets the parts the P0 research calls out: import bus, export bus, storage bus and
 * interface. A cable bus block entity is an {@link IPartHost}; each side may hold an
 * {@link IPart}. Two public capabilities are used:</p>
 * <ul>
 *   <li>{@link IConfigInvHost#getConfig()} &mdash; {@link GenericStackInv} filter inventory
 *       (import/export/storage bus);</li>
 *   <li>{@link IConfigurableObject#getConfigManager()} &mdash; {@link IConfigManager} enum
 *       settings (redstone mode, fuzzy mode, access, ...).</li>
 * </ul>
 *
 * <p>Control ids describe intent, not GUI pixels:</p>
 * <ul>
 *   <li>{@code ae2.filter.<n>} &mdash; flat filter slot index across all parts; text value is an
 *       item id and arguments accept {@code action=add|clear};</li>
 *   <li>{@code ae2.setting.<name>} &mdash; one enum setting of the part, for example
 *       {@code ae2.setting.redstone_controlled};</li>
 *   <li>{@code ae2.setting.<side>.<name>} &mdash; disambiguated form used only when two parts on
 *       the same cable bus expose the same setting name.</li>
 * </ul>
 *
 * <p>No NBT is written, no client packet is forged and no GUI is clicked.</p>
 */
final class Ae2ControlProvider implements MachineControlProvider {
    private static final String FILTER_PREFIX = "ae2.filter.";
    private static final String SETTING_PREFIX = "ae2.setting.";
    private static final String INTERFACE_FILTER = "ae2.interface.filter.";
    private static final String INTERFACE_SETTING = "ae2.interface.setting.";
    private static final String INTERFACE_PRIORITY = "ae2.interface.priority";
    private static final String DRIVE_STATUS = "ae2.drive.status";
    private static final String DRIVE_CELL = "ae2.drive.cell.";

    private static final Set<ControlAction> FILTER_ACTIONS =
            Set.of(ControlAction.SET_VALUE, ControlAction.SUBMIT, ControlAction.CUSTOM);
    private static final Set<ControlAction> SETTING_ACTIONS =
            Set.of(ControlAction.SELECT, ControlAction.SET_VALUE);
    private static final Set<ControlAction> SLIDER_ACTIONS =
            Set.of(ControlAction.SET_VALUE, ControlAction.INCREMENT, ControlAction.DECREMENT);
    private static final Set<ControlAction> READ_ONLY_ACTIONS =
            Set.of(ControlAction.CLICK, ControlAction.SET_VALUE);

    private final String providerId;
    private final String targetModId;
    private final String adapterVersion;
    private final String compiledApiVersion;

    Ae2ControlProvider(String providerId, String targetModId, String adapterVersion,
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
        if (blockEntity instanceof InterfaceLogicHost || blockEntity instanceof IChestOrDrive) {
            return true;
        }
        IPartHost host = context.blockEntity(IPartHost.class);
        if (host == null) {
            return false;
        }
        for (Direction direction : Direction.values()) {
            IPart part = host.getPart(direction);
            if (part instanceof IConfigurableObject || part instanceof IConfigInvHost) {
                return true;
            }
        }
        return false;
    }

    @Override
    public List<ControlDescriptor> describe(MachineContext context) {
        BlockEntity blockEntity = context.blockEntity(BlockEntity.class);
        if (blockEntity instanceof InterfaceLogicHost iface) {
            return describeInterface(iface);
        }
        if (blockEntity instanceof IChestOrDrive drive) {
            return describeDrive(drive);
        }
        IPartHost host = context.blockEntity(IPartHost.class);
        if (host == null) {
            return List.of();
        }
        Snapshot snapshot = snapshot(host);
        List<ControlDescriptor> controls = new ArrayList<>();
        for (FilterSlot slot : snapshot.filters()) {
            controls.add(filterControl(slot));
        }
        for (Map.Entry<String, SettingRef> entry : snapshot.settings().entrySet()) {
            controls.add(settingControl(entry.getKey(), entry.getValue()));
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
        BlockEntity blockEntity = context.blockEntity(BlockEntity.class);
        if (blockEntity instanceof InterfaceLogicHost iface) {
            return invokeInterface(iface, controlId, args);
        }
        if (blockEntity instanceof IChestOrDrive) {
            return ControlResult.fail("READ_ONLY", "AE2 drive/cell state is read-only");
        }
        IPartHost host = context.blockEntity(IPartHost.class);
        if (host == null) {
            return ControlResult.fail("AE2_NOT_PART_HOST",
                    "Block entity is not an AE2 cable bus / part host");
        }

        try {
            if (controlId.startsWith(FILTER_PREFIX)) {
                return invokeFilter(host, controlId, action, args);
            }
            if (controlId.startsWith(SETTING_PREFIX)) {
                return invokeSetting(host, controlId, args);
            }
        } catch (RuntimeException error) {
            return ControlResult.fail("AE2_ERROR",
                    error.getClass().getSimpleName()
                            + (error.getMessage() == null ? "" : ": " + error.getMessage()));
        }
        return ControlResult.fail("UNKNOWN_CONTROL", "Unknown AE2 control '" + controlId + "'");
    }

    private ControlResult invokeFilter(IPartHost host, String controlId, ControlAction action,
                                       Map<String, Object> args) {
        int index;
        try {
            index = Integer.parseInt(controlId.substring(FILTER_PREFIX.length()));
        } catch (NumberFormatException error) {
            return ControlResult.fail("UNKNOWN_CONTROL",
                    "Malformed AE2 filter control '" + controlId + "'");
        }
        Snapshot snapshot = snapshot(host);
        if (index < 0 || index >= snapshot.filters().size()) {
            return ControlResult.fail("NO_SUCH_FILTER",
                    "Filter slot " + index + " does not exist (size "
                            + snapshot.filters().size() + ")");
        }
        FilterSlot slot = snapshot.filters().get(index);
        String operation = firstString(args, "action", "operation", "op");
        String text = firstString(args, "text", "value", "item", "id", "filter");
        if (action == ControlAction.CUSTOM && operation == null) {
            return ControlResult.fail("BAD_ACTION",
                    "CUSTOM filter actions require action=add or action=clear");
        }

        boolean clear;
        if (operation != null) {
            String op = operation.trim().toLowerCase(Locale.ROOT);
            if ("clear".equals(op) || "remove".equals(op) || "reset".equals(op)
                    || "empty".equals(op) || "delete".equals(op)) {
                clear = true;
            } else if ("add".equals(op) || "set".equals(op) || "put".equals(op)) {
                clear = false;
            } else {
                return ControlResult.fail("BAD_ACTION",
                        "Unknown filter action '" + operation + "' (use add or clear)");
            }
        } else if (text == null || text.isBlank()) {
            clear = true;
        } else {
            clear = false;
        }

        if (clear) {
            slot.inventory().setStack(slot.slot(), null);
            host.markForSave();
            Map<String, Object> data = new LinkedHashMap<>();
            data.put("control", controlId);
            data.put("index", index);
            data.put("slot", slot.slot());
            data.put("part_side", slot.side().getName());
            data.put("value", "");
            return ControlResult.ok("filter " + index + " cleared", data);
        }

        if (text == null || text.isBlank()) {
            return ControlResult.fail("BAD_VALUE", "An item id is required to add a filter");
        }
        FilterItem filterItem = parseItem(text, intArgument(args, 1, "amount", "count"));
        if (filterItem.error() != null) {
            return ControlResult.fail("BAD_VALUE", filterItem.error());
        }
        GenericStack stack = GenericStack.fromItemStack(filterItem.stack());
        if (stack == null) {
            return ControlResult.fail("BAD_VALUE",
                    "Item '" + text + "' cannot be represented as an AE2 filter entry");
        }
        slot.inventory().setStack(slot.slot(), stack);
        host.markForSave();

        Map<String, Object> data = new LinkedHashMap<>();
        data.put("control", controlId);
        data.put("index", index);
        data.put("slot", slot.slot());
        data.put("part_side", slot.side().getName());
        data.put("value", BuiltInRegistries.ITEM.getKey(filterItem.stack().getItem()).toString());
        data.put("amount", filterItem.stack().getCount());
        return ControlResult.ok("filter " + index + " -> "
                + data.get("value") + " x" + filterItem.stack().getCount(), data);
    }

    private ControlResult invokeSetting(IPartHost host, String controlId, Map<String, Object> args) {
        Snapshot snapshot = snapshot(host);
        SettingRef ref = snapshot.settings().get(controlId);
        if (ref == null) {
            return ControlResult.fail("NO_SUCH_SETTING",
                    "Unknown or unavailable AE2 setting '" + controlId + "'");
        }
        IConfigManager manager = ref.manager();
        Setting<?> setting = ref.setting();
        if (!manager.hasSetting(setting)) {
            return ControlResult.fail("NO_SUCH_SETTING",
                    "Part " + ref.side().getName() + " no longer exposes "
                            + setting.getName());
        }

        String text = firstString(args, "value", "text", "mode");
        Integer optionIndex = intObject(args, "index");
        Enum<?> value = matchValue(setting, text, optionIndex);
        if (value == null) {
            return ControlResult.fail("BAD_VALUE",
                    "Expected one of " + optionNames(setting) + " for " + setting.getName());
        }
        putSetting(manager, setting, value);
        host.markForSave();

        Map<String, Object> data = new LinkedHashMap<>();
        data.put("control", controlId);
        data.put("setting", setting.getName());
        data.put("value", value.name());
        data.put("part_side", ref.side().getName());
        data.put("part_class", ref.part().getClass().getSimpleName());
        return ControlResult.ok(setting.getName() + " -> " + value.name(), data);
    }

    // ---------------------------------------------------------------- interface / drive

    private static List<ControlDescriptor> describeInterface(InterfaceLogicHost iface) {
        List<ControlDescriptor> controls = new ArrayList<>();
        GenericStackInv config = iface.getConfig();
        if (config != null) {
            int size = Math.max(0, Math.min(config.size(), 64));
            for (int slot = 0; slot < size; slot++) {
                controls.add(filterControl(INTERFACE_FILTER + slot,
                        "Interface filter " + slot, config, slot));
            }
        }
        IConfigManager manager = iface.getConfigManager();
        if (manager != null) {
            List<Setting<?>> settings = new ArrayList<>(manager.getSettings());
            settings.sort(Comparator.comparing(Setting::getName));
            for (Setting<?> setting : settings) {
                controls.add(settingControl(INTERFACE_SETTING + setting.getName(),
                        "AE2 interface " + setting.getName().replace('_', ' '), manager, setting));
            }
        }
        Map<String, String> priority = new LinkedHashMap<>();
        priority.put("value", Integer.toString(iface.getPriority()));
        priority.put("min", "-1000");
        priority.put("max", "1000");
        priority.put("step", "1");
        controls.add(new ControlDescriptor(INTERFACE_PRIORITY, "Interface priority",
                ControlKind.SLIDER, SLIDER_ACTIONS, true, false, priority));
        return List.copyOf(controls);
    }

    private ControlResult invokeInterface(InterfaceLogicHost iface, String controlId,
                                          Map<String, Object> args) {
        try {
            if (INTERFACE_PRIORITY.equals(controlId)) {
                Integer value = intObject(args, "value", "text", "priority");
                if (value == null) {
                    return ControlResult.fail("BAD_VALUE", "An integer priority is required");
                }
                iface.setPriority(value);
                iface.saveChanges();
                return ControlResult.ok("interface priority -> " + value,
                        Map.of("control", controlId, "value", value));
            }
            if (controlId.startsWith(INTERFACE_FILTER)) {
                GenericStackInv config = iface.getConfig();
                if (config == null) {
                    return ControlResult.fail("AE2_NO_CONFIG",
                            "This interface exposes no config inventory");
                }
                int index;
                try {
                    index = Integer.parseInt(controlId.substring(INTERFACE_FILTER.length()));
                } catch (NumberFormatException error) {
                    return ControlResult.fail("UNKNOWN_CONTROL",
                            "Malformed AE2 interface filter control");
                }
                if (index < 0 || index >= config.size()) {
                    return ControlResult.fail("NO_SUCH_FILTER",
                            "Filter slot " + index + " does not exist");
                }
                String operation = firstString(args, "action", "operation", "op");
                String text = firstString(args, "value", "text", "item", "id", "filter");
                boolean clear = operation != null
                        ? "clear".equalsIgnoreCase(operation.trim())
                        || "remove".equalsIgnoreCase(operation.trim())
                        || "reset".equalsIgnoreCase(operation.trim())
                        : text == null || text.isBlank();
                if (clear) {
                    config.setStack(index, null);
                    iface.saveChanges();
                    return ControlResult.ok("interface filter " + index + " cleared",
                            Map.of("control", controlId, "index", index, "value", ""));
                }
                FilterItem parsed = parseItem(text, intArgument(args, 1, "amount", "count"));
                if (parsed.error() != null) {
                    return ControlResult.fail("BAD_VALUE", parsed.error());
                }
                GenericStack stack = GenericStack.fromItemStack(parsed.stack());
                if (stack == null) {
                    return ControlResult.fail("BAD_VALUE",
                            "Item cannot be represented as an AE2 filter entry");
                }
                config.setStack(index, stack);
                iface.saveChanges();
                return ControlResult.ok("interface filter " + index + " -> "
                                + BuiltInRegistries.ITEM.getKey(parsed.stack().getItem()),
                        Map.of("control", controlId, "index", index,
                                "value", BuiltInRegistries.ITEM
                                        .getKey(parsed.stack().getItem()).toString()));
            }
            if (controlId.startsWith(INTERFACE_SETTING)) {
                IConfigManager manager = iface.getConfigManager();
                if (manager == null) {
                    return ControlResult.fail("AE2_NO_SETTINGS",
                            "This interface exposes no settings");
                }
                String name = controlId.substring(INTERFACE_SETTING.length());
                Setting<?> setting = manager.getSettings().stream()
                        .filter(candidate -> candidate.getName().equals(name))
                        .findFirst().orElse(null);
                if (setting == null) {
                    return ControlResult.fail("NO_SUCH_SETTING",
                            "Unknown interface setting '" + name + "'");
                }
                Enum<?> value = matchValue(setting,
                        firstString(args, "value", "text", "mode"),
                        intObject(args, "index"));
                if (value == null) {
                    return ControlResult.fail("BAD_VALUE", "Expected one of "
                            + optionNames(setting) + " for " + name);
                }
                putSetting(manager, setting, value);
                iface.saveChanges();
                return ControlResult.ok(name + " -> " + value.name(),
                        Map.of("control", controlId, "value", value.name()));
            }
        } catch (RuntimeException error) {
            return ControlResult.fail("AE2_ERROR",
                    error.getClass().getSimpleName()
                            + (error.getMessage() == null ? "" : ": " + error.getMessage()));
        }
        return ControlResult.fail("UNKNOWN_CONTROL",
                "Unknown AE2 interface control '" + controlId + "'");
    }

    private static List<ControlDescriptor> describeDrive(IChestOrDrive drive) {
        List<ControlDescriptor> controls = new ArrayList<>();
        int cells = Math.max(0, Math.min(drive.getCellCount(), 10));
        Map<String, String> status = new LinkedHashMap<>();
        status.put("value", Integer.toString(cells));
        status.put("cells", Integer.toString(cells));
        status.put("powered", Boolean.toString(drive.isPowered()));
        controls.add(new ControlDescriptor(DRIVE_STATUS, "AE2 drive status",
                ControlKind.INDICATOR, READ_ONLY_ACTIONS, true, false, status));
        for (int slot = 0; slot < cells; slot++) {
            Item item = drive.getCellItem(slot);
            CellState state = drive.getCellStatus(slot);
            Map<String, String> metadata = new LinkedHashMap<>();
            metadata.put("value", item == null ? "" : BuiltInRegistries.ITEM.getKey(item).toString());
            metadata.put("state", state == null ? "" : state.name());
            metadata.put("slot", Integer.toString(slot));
            controls.add(new ControlDescriptor(DRIVE_CELL + slot, "Drive cell " + slot,
                    ControlKind.INDICATOR, Set.of(), false, false, metadata));
        }
        return List.copyOf(controls);
    }

    private static ControlDescriptor filterControl(String id, String label,
                                                   GenericStackInv inventory, int slot) {
        GenericStack current = inventory.getStack(slot);
        String value = current == null ? "" : current.what().getId().toString();
        Map<String, String> metadata = new LinkedHashMap<>();
        metadata.put("value", value);
        metadata.put("amount", current == null ? "0" : Long.toString(current.amount()));
        metadata.put("options", "item_id");
        metadata.put("action", "add|clear");
        metadata.put("index", Integer.toString(slot));
        metadata.put("size", Integer.toString(inventory.size()));
        return new ControlDescriptor(id, label, ControlKind.TEXT_FIELD, FILTER_ACTIONS,
                true, false, metadata);
    }

    private static ControlDescriptor settingControl(String id, String label,
                                                    IConfigManager manager,
                                                    Setting<?> setting) {
        String value = "";
        String options = "";
        try {
            if (manager.hasSetting(setting)) {
                Enum<?> current = manager.getSetting(setting);
                value = current == null ? "" : current.name();
            }
            options = optionNames(setting);
        } catch (RuntimeException ignored) {
            // One broken setting must not hide the rest.
        }
        Map<String, String> metadata = new LinkedHashMap<>();
        metadata.put("value", value);
        metadata.put("options", options);
        metadata.put("setting", setting.getName());
        return new ControlDescriptor(id, label, ControlKind.DROPDOWN,
                SETTING_ACTIONS, true, false, metadata);
    }

    private static Snapshot snapshot(IPartHost host) {
        List<FilterSlot> filters = new ArrayList<>();
        Map<String, SettingRef> settings = new LinkedHashMap<>();
        for (Direction direction : Direction.values()) {
            IPart part = host.getPart(direction);
            if (part == null) {
                continue;
            }
            if (part instanceof IConfigInvHost configHost) {
                GenericStackInv inventory = configHost.getConfig();
                if (inventory != null) {
                    int size = Math.max(0, inventory.size());
                    for (int slot = 0; slot < size; slot++) {
                        filters.add(new FilterSlot(filters.size(), direction, part, inventory, slot));
                    }
                }
            }
            if (part instanceof IConfigurableObject configurable) {
                IConfigManager manager = configurable.getConfigManager();
                if (manager == null) {
                    continue;
                }
                List<Setting<?>> partSettings = new ArrayList<>(manager.getSettings());
                partSettings.sort(Comparator.comparing(setting -> setting.getName()));
                for (Setting<?> setting : partSettings) {
                    String name = setting.getName();
                    String id = SETTING_PREFIX + name;
                    // A cable bus can host several parts; keep the plain id for the first part and
                    // qualify later duplicates so ids stay unique and deterministic.
                    if (settings.containsKey(id)) {
                        id = SETTING_PREFIX + direction.getName() + "." + name;
                    }
                    if (!settings.containsKey(id)) {
                        settings.put(id, new SettingRef(direction, part, manager, setting));
                    }
                }
            }
        }
        return new Snapshot(List.copyOf(filters),
                Collections.unmodifiableMap(new LinkedHashMap<>(settings)));
    }

    private static ControlDescriptor filterControl(FilterSlot slot) {
        GenericStack current = slot.inventory().getStack(slot.slot());
        String value = current == null ? "" : current.what().getId().toString();
        Map<String, String> metadata = new LinkedHashMap<>();
        metadata.put("value", value);
        metadata.put("amount", current == null ? "0" : Long.toString(current.amount()));
        metadata.put("options", "item_id");
        metadata.put("action", "add|clear");
        metadata.put("index", Integer.toString(slot.flatIndex()));
        metadata.put("slot", Integer.toString(slot.slot()));
        metadata.put("size", Integer.toString(slot.inventory().size()));
        metadata.put("part_side", slot.side().getName());
        metadata.put("part_class", slot.part().getClass().getSimpleName());
        return new ControlDescriptor(FILTER_PREFIX + slot.flatIndex(),
                "Filter " + slot.flatIndex() + " (" + slot.side().getName() + ")",
                ControlKind.TEXT_FIELD, FILTER_ACTIONS, true, false, metadata);
    }

    private static ControlDescriptor settingControl(String id, SettingRef ref) {
        IConfigManager manager = ref.manager();
        Setting<?> setting = ref.setting();
        String value = "";
        String options = "";
        try {
            if (manager.hasSetting(setting)) {
                Enum<?> current = manager.getSetting(setting);
                value = current == null ? "" : current.name();
            }
            options = optionNames(setting);
        } catch (RuntimeException ignored) {
            // A single broken setting must not hide the rest of the part's controls.
        }
        Map<String, String> metadata = new LinkedHashMap<>();
        metadata.put("value", value);
        metadata.put("options", options);
        metadata.put("setting", setting.getName());
        metadata.put("part_side", ref.side().getName());
        metadata.put("part_class", ref.part().getClass().getSimpleName());
        return new ControlDescriptor(id, "AE2 " + setting.getName().replace('_', ' '),
                ControlKind.DROPDOWN, SETTING_ACTIONS, true, false, metadata);
    }

    private static String optionNames(Setting<?> setting) {
        List<String> names = new ArrayList<>();
        for (Enum<?> value : setting.getValues()) {
            names.add(value.name());
        }
        return String.join(",", names);
    }

    @SuppressWarnings({"rawtypes", "unchecked"})
    private static Enum<?> matchValue(Setting<?> setting, String text, Integer index) {
        List values = new ArrayList(setting.getValues());
        if (index != null) {
            if (index < 0 || index >= values.size()) {
                return null;
            }
            return (Enum<?>) values.get(index);
        }
        if (text == null) {
            return null;
        }
        String wanted = text.trim();
        for (Object candidate : values) {
            Enum<?> value = (Enum<?>) candidate;
            if (value.name().equalsIgnoreCase(wanted)
                    || value.toString().equalsIgnoreCase(wanted)) {
                return value;
            }
        }
        return null;
    }

    @SuppressWarnings({"rawtypes", "unchecked"})
    private static void putSetting(IConfigManager manager, Setting<?> setting, Enum<?> value) {
        manager.putSetting((Setting) setting, (Enum) value);
    }

    private static FilterItem parseItem(String text, int amount) {
        ResourceLocation id = ResourceLocation.tryParse(text.trim());
        if (id == null) {
            return new FilterItem(ItemStack.EMPTY, "Invalid item id '" + text + "'");
        }
        Item item = BuiltInRegistries.ITEM.get(id);
        if (item == null || item == net.minecraft.world.item.Items.AIR) {
            return new FilterItem(ItemStack.EMPTY, "Unknown item id '" + text + "'");
        }
        int count = Math.max(1, Math.min(amount, 1_000_000));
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
        Integer value = intObject(args, keys);
        return value == null ? fallback : value;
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

    private record FilterSlot(int flatIndex, Direction side, IPart part, GenericStackInv inventory,
                              int slot) {
    }

    private record SettingRef(Direction side, IPart part, IConfigManager manager,
                              Setting<?> setting) {
    }

    private record FilterItem(ItemStack stack, String error) {
    }

    private record Snapshot(List<FilterSlot> filters, Map<String, SettingRef> settings) {
    }
}
