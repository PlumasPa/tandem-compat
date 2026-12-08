package com.tandem.compat.advanced_ae.neoforge.mc1_21_1;

import appeng.api.config.Setting;
import appeng.api.implementations.blockentities.IChestOrDrive;
import appeng.api.parts.IPart;
import appeng.api.parts.IPartHost;
import appeng.api.stacks.GenericStack;
import appeng.api.storage.cells.CellState;
import appeng.api.util.IConfigManager;
import appeng.api.util.IConfigurableObject;
import appeng.helpers.IConfigInvHost;
import appeng.helpers.InterfaceLogicHost;
import appeng.helpers.IPriorityHost;
import appeng.helpers.externalstorage.GenericStackInv;
import appeng.helpers.patternprovider.PatternProviderLogic;
import appeng.helpers.patternprovider.PatternProviderLogicHost;
import appeng.menu.AEBaseMenu;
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
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.material.Fluid;
import net.neoforged.neoforge.fluids.FluidStack;

import java.util.ArrayList;
import java.util.Collections;
import java.util.Comparator;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;

/**
 * Shared AE2 public-API control surface used by the addon adapters.
 *
 * <p>It only touches documented AE2 interfaces: {@link IConfigInvHost} for config inventories,
 * {@link IConfigurableObject} for enum settings, {@link IPriorityHost} for priority,
 * {@link PatternProviderLogicHost} for pattern providers, {@link InterfaceLogicHost} for
 * interfaces, and {@link IChestOrDrive} for drive / cell-dock status. Addon providers subclass this
 * class and add their own public controls on top.</p>
 *
 * <p>Control ids are {@code <prefix>[<side>.]filter.<n>}, {@code <prefix>[<side>.]setting.<name>},
 * {@code <prefix>[<side>.]priority}, {@code <prefix>[<side>.]pattern_priority},
 * {@code <prefix>[<side>.]pattern_count}, {@code <prefix>[<side>.]pattern_slots},
 * {@code <prefix>[<side>.]cell.count} and {@code <prefix>[<side>.]cell.<n>.(status|item)}.</p>
 */
class Ae2PartControlProvider implements MachineControlProvider {
    protected static final Set<ControlAction> TEXT_ACTIONS =
            Set.of(ControlAction.SET_VALUE, ControlAction.SUBMIT, ControlAction.CUSTOM);
    protected static final Set<ControlAction> NUMBER_ACTIONS =
            Set.of(ControlAction.SET_VALUE, ControlAction.INCREMENT, ControlAction.DECREMENT);
    protected static final Set<ControlAction> SELECT_ACTIONS =
            Set.of(ControlAction.SELECT, ControlAction.SET_VALUE);
    protected static final int MAX_FILTER_AMOUNT = 1_000_000;

    protected final String providerId;
    protected final String targetModId;
    protected final String adapterVersion;
    protected final String compiledApiVersion;
    protected final String prefix;

    protected Ae2PartControlProvider(String providerId, String targetModId, String adapterVersion,
                                     String compiledApiVersion, String prefix) {
        this.providerId = providerId;
        this.targetModId = targetModId;
        this.adapterVersion = adapterVersion;
        this.compiledApiVersion = compiledApiVersion;
        this.prefix = prefix;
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
        for (Target target : targets(context)) {
            if (isSupportedTarget(target.object())) {
                return true;
            }
        }
        return false;
    }

    @Override
    public List<ControlDescriptor> describe(MachineContext context) {
        if (context == null) {
            return List.of();
        }
        List<ControlDescriptor> controls = new ArrayList<>();
        for (Target target : targets(context)) {
            describeTarget(controls, target);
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
            return dispatch(context, controlId, action, args);
        } catch (RuntimeException error) {
            ControlResult result = ControlResult.fail(
                    prefix.toUpperCase(Locale.ROOT).replace('.', '_') + "ERROR",
                    error.getClass().getSimpleName()
                            + (error.getMessage() == null ? "" : ": " + error.getMessage()));
            Audit.failure(providerId, controlId, action, result);
            return result;
        }
    }

    protected ControlResult dispatch(MachineContext context, String controlId, ControlAction action,
                                     Map<String, Object> args) {
        if (controlId == null || !controlId.startsWith(prefix)) {
            return ControlResult.fail("UNKNOWN_CONTROL", "Unknown control '" + controlId + "'");
        }
        Parsed parsed = parse(context, controlId.substring(prefix.length()));
        if (parsed == null) {
            return ControlResult.fail("UNKNOWN_CONTROL", "Unknown control '" + controlId + "'");
        }
        String rest = parsed.remaining();
        if (rest.startsWith("filter.")) {
            return invokeFilter(context, parsed, rest.substring("filter.".length()), action, args);
        }
        if (rest.startsWith("setting.")) {
            return invokeSetting(context, parsed, rest.substring("setting.".length()), args);
        }
        if (rest.equals("priority")) {
            return invokePriority(context, parsed, args);
        }
        if (rest.equals("pattern_priority")) {
            return invokePatternPriority(context, parsed, args);
        }
        if (rest.startsWith("cell.") || rest.equals("pattern_count") || rest.equals("pattern_slots")
                || rest.equals("cell.count")) {
            return ControlResult.fail("READ_ONLY", "This AE2 status control is read-only");
        }
        return ControlResult.fail("UNKNOWN_CONTROL", "Unknown control '" + controlId + "'");
    }

    /** Parses the optional side segment and returns the remaining suffix. */
    protected Parsed parse(MachineContext context, String remainder) {
        for (Direction direction : Direction.values()) {
            String sidePrefix = direction.getName() + ".";
            if (remainder.startsWith(sidePrefix)) {
                Target target = findTarget(context, direction, remainder.substring(sidePrefix.length()));
                if (target == null) {
                    return null;
                }
                return new Parsed(direction, remainder.substring(sidePrefix.length()), target);
            }
        }
        Target target = findTarget(context, null, remainder);
        if (target == null) {
            return null;
        }
        return new Parsed(null, remainder, target);
    }

    protected Target findTarget(MachineContext context, Direction side, String suffix) {
        for (Target target : targets(context)) {
            if (side != null && target.side() != side) {
                continue;
            }
            if (acceptsSuffix(target.object(), suffix)) {
                return target;
            }
        }
        return null;
    }

    protected boolean acceptsSuffix(Object object, String suffix) {
        if (suffix.startsWith("filter.")) {
            return configInventory(object) != null;
        }
        if (suffix.startsWith("setting.")) {
            IConfigManager manager = configManager(object);
            if (manager == null) {
                return false;
            }
            String name = suffix.substring("setting.".length());
            for (Setting<?> setting : manager.getSettings()) {
                if (setting.getName().equals(name)) {
                    return true;
                }
            }
            return false;
        }
        if (suffix.equals("priority")) {
            return object instanceof IPriorityHost;
        }
        if (suffix.startsWith("pattern_")) {
            return object instanceof PatternProviderLogicHost;
        }
        if (suffix.startsWith("cell.")) {
            return object instanceof IChestOrDrive;
        }
        return false;
    }

    protected boolean isSupportedTarget(Object object) {
        return configInventory(object) != null
                || configManager(object) != null
                || object instanceof IPriorityHost
                || object instanceof PatternProviderLogicHost
                || object instanceof IChestOrDrive;
    }

    protected List<Target> targets(MachineContext context) {
        List<Target> targets = new ArrayList<>();
        IPartHost partHost = context.blockEntity(IPartHost.class);
        if (partHost != null) {
            for (Direction direction : Direction.values()) {
                try {
                    IPart part = partHost.getPart(direction);
                    if (part != null) {
                        addTarget(targets, new Target(direction, part));
                    }
                } catch (RuntimeException ignored) {
                    // A broken part must not hide the remaining sides of the cable bus.
                }
            }
        } else {
            Object blockEntity = context.blockEntity(Object.class);
            if (blockEntity != null) {
                addTarget(targets, new Target(null, blockEntity));
            }
        }
        try {
            AEBaseMenu menu = context.menu(AEBaseMenu.class);
            if (menu != null) {
                Object menuTarget = menu.getTarget();
                if (menuTarget != null) {
                    addTarget(targets, new Target(null, menuTarget));
                }
            }
        } catch (RuntimeException ignored) {
            // A closing menu must not hide the block-entity view.
        }
        return targets;
    }

    private static void addTarget(List<Target> targets, Target candidate) {
        for (Target existing : targets) {
            if (existing.object() == candidate.object() && existing.side() == candidate.side()) {
                return;
            }
        }
        targets.add(candidate);
    }

    protected void describeTarget(List<ControlDescriptor> controls, Target target) {
        Object object = target.object();
        String base = baseId(target);
        GenericStackInv config = configInventory(object);
        if (config != null) {
            int size;
            try {
                size = Math.max(0, config.size());
            } catch (RuntimeException error) {
                size = 0;
            }
            for (int slot = 0; slot < size; slot++) {
                controls.add(filterControl(base, target, slot, config));
            }
        }
        IConfigManager manager = configManager(object);
        if (manager != null) {
            describeSettings(controls, base, target, manager);
        }
        if (object instanceof PatternProviderLogicHost patternHost) {
            describePatternProvider(controls, base, target, patternHost);
        } else if (object instanceof IPriorityHost priorityHost) {
            controls.add(priorityControl(base, target, priorityHost));
        }
        if (object instanceof IChestOrDrive drive) {
            describeDrive(controls, base, target, drive);
        }
    }

    protected void describeSettings(List<ControlDescriptor> controls, String base, Target target,
                                    IConfigManager manager) {
        List<Setting<?>> settings = new ArrayList<>();
        try {
            settings.addAll(manager.getSettings());
        } catch (RuntimeException ignored) {
            return;
        }
        settings.sort(Comparator.comparing(Setting::getName));
        Set<String> seen = new LinkedHashSet<>();
        for (Setting<?> setting : settings) {
            if (!seen.add(setting.getName())) {
                continue;
            }
            try {
                controls.add(settingControl(base + "setting." + setting.getName(), target, manager,
                        setting));
            } catch (RuntimeException ignored) {
                // One broken setting must not hide the rest of the target's controls.
            }
        }
    }

    protected void describePatternProvider(List<ControlDescriptor> controls, String base,
                                           Target target, PatternProviderLogicHost host) {
        PatternProviderLogic logic = host.getLogic();
        int priority = 0;
        int count = 0;
        int slots = 0;
        try {
            priority = logic.getPriority();
            count = logic.getAvailablePatterns().size();
            slots = logic.getPatternInv().size();
        } catch (RuntimeException ignored) {
        }
        Map<String, String> priorityMeta = targetMeta(target);
        priorityMeta.put("value", Integer.toString(priority));
        controls.add(new ControlDescriptor(base + "pattern_priority",
                "Pattern priority" + sideSuffix(target), ControlKind.TEXT_FIELD, NUMBER_ACTIONS,
                true, false, priorityMeta));
        Map<String, String> countMeta = targetMeta(target);
        countMeta.put("value", Integer.toString(count));
        controls.add(new ControlDescriptor(base + "pattern_count",
                "Patterns" + sideSuffix(target), ControlKind.INDICATOR, Set.of(), false, false,
                countMeta));
        Map<String, String> slotMeta = targetMeta(target);
        slotMeta.put("value", Integer.toString(slots));
        controls.add(new ControlDescriptor(base + "pattern_slots",
                "Pattern slots" + sideSuffix(target), ControlKind.INDICATOR, Set.of(), false, false,
                slotMeta));
    }

    protected void describeDrive(List<ControlDescriptor> controls, String base, Target target,
                                 IChestOrDrive drive) {
        int count = 0;
        boolean powered = false;
        try {
            count = Math.max(0, drive.getCellCount());
            powered = drive.isPowered();
        } catch (RuntimeException ignored) {
        }
        Map<String, String> meta = targetMeta(target);
        meta.put("value", Integer.toString(count));
        meta.put("powered", Boolean.toString(powered));
        controls.add(new ControlDescriptor(base + "cell.count", "Cells" + sideSuffix(target),
                ControlKind.INDICATOR, Set.of(), false, false, meta));
        for (int slot = 0; slot < count; slot++) {
            CellState state = null;
            Item item = null;
            try {
                state = drive.getCellStatus(slot);
                item = drive.getCellItem(slot);
            } catch (RuntimeException ignored) {
            }
            Map<String, String> statusMeta = targetMeta(target);
            statusMeta.put("slot", Integer.toString(slot));
            statusMeta.put("value", state == null ? "" : state.name());
            controls.add(new ControlDescriptor(base + "cell." + slot + ".status",
                    "Cell " + slot + " status" + sideSuffix(target), ControlKind.INDICATOR,
                    Set.of(), false, false, statusMeta));
            Map<String, String> itemMeta = targetMeta(target);
            itemMeta.put("slot", Integer.toString(slot));
            itemMeta.put("value", itemId(item));
            controls.add(new ControlDescriptor(base + "cell." + slot + ".item",
                    "Cell " + slot + sideSuffix(target), ControlKind.INDICATOR, Set.of(), false,
                    false, itemMeta));
        }
    }

    protected ControlDescriptor filterControl(String base, Target target, int slot,
                                              GenericStackInv inventory) {
        GenericStack current = null;
        try {
            current = inventory.getStack(slot);
        } catch (RuntimeException ignored) {
        }
        Map<String, String> meta = targetMeta(target);
        meta.put("value", current == null ? "" : current.what().getId().toString());
        meta.put("amount", current == null ? "0" : Long.toString(current.amount()));
        meta.put("options", "item_id|fluid:<id>");
        meta.put("action", "add|clear");
        meta.put("index", Integer.toString(slot));
        meta.put("slot", Integer.toString(slot));
        meta.put("size", Integer.toString(inventory.size()));
        return new ControlDescriptor(base + "filter." + slot,
                "Filter " + slot + sideSuffix(target), ControlKind.TEXT_FIELD, TEXT_ACTIONS, true,
                false, meta);
    }

    protected ControlDescriptor settingControl(String id, Target target, IConfigManager manager,
                                               Setting<?> setting) {
        String value = "";
        String options = optionNames(setting);
        try {
            if (manager.hasSetting(setting)) {
                Enum<?> current = manager.getSetting(setting);
                value = current == null ? "" : current.name();
            }
        } catch (RuntimeException ignored) {
        }
        Map<String, String> meta = targetMeta(target);
        meta.put("value", value);
        meta.put("options", options);
        meta.put("setting", setting.getName());
        return new ControlDescriptor(id, "AE2 " + setting.getName().replace('_', ' ')
                + sideSuffix(target), ControlKind.DROPDOWN, SELECT_ACTIONS, true, false, meta);
    }

    protected ControlDescriptor priorityControl(String base, Target target, IPriorityHost host) {
        int priority = 0;
        try {
            priority = host.getPriority();
        } catch (RuntimeException ignored) {
        }
        Map<String, String> meta = targetMeta(target);
        meta.put("value", Integer.toString(priority));
        meta.put("min", Integer.toString(Integer.MIN_VALUE));
        meta.put("max", Integer.toString(Integer.MAX_VALUE));
        meta.put("unit", "priority");
        return new ControlDescriptor(base + "priority", "Priority" + sideSuffix(target),
                ControlKind.TEXT_FIELD, NUMBER_ACTIONS, true, false, meta);
    }

    protected ControlResult invokeFilter(MachineContext context, Parsed parsed, String indexText,
                                         ControlAction action, Map<String, Object> args) {
        int index;
        try {
            index = Integer.parseInt(indexText);
        } catch (NumberFormatException error) {
            return ControlResult.fail("UNKNOWN_CONTROL", "Malformed filter control");
        }
        GenericStackInv inventory = configInventory(parsed.target().object());
        if (inventory == null) {
            return ControlResult.fail("NO_SUCH_FILTER", "This target has no config inventory");
        }
        int size = Math.max(0, inventory.size());
        if (index < 0 || index >= size) {
            return ControlResult.fail("NO_SUCH_FILTER",
                    "Filter slot " + index + " does not exist (size " + size + ")");
        }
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
        } else {
            clear = text == null || text.isBlank();
        }
        if (clear) {
            inventory.setStack(index, null);
            markDirty(context, parsed.target());
            Map<String, Object> data = filterData(parsed, index, "", 0);
            ControlResult result = ControlResult.ok("filter " + index + " cleared", data);
            Audit.success(providerId, prefix + "filter." + index, action, result);
            return result;
        }
        ParsedStack parsedStack = parseStack(text, intArgument(args, 1, "amount", "count"));
        if (parsedStack.error() != null) {
            return ControlResult.fail("BAD_VALUE", parsedStack.error());
        }
        inventory.setStack(index, parsedStack.stack());
        markDirty(context, parsed.target());
        Map<String, Object> data = filterData(parsed, index, parsedStack.id(),
                parsedStack.stack().amount());
        ControlResult result = ControlResult.ok("filter " + index + " -> " + parsedStack.id()
                + " x" + parsedStack.stack().amount(), data);
        Audit.success(providerId, prefix + "filter." + index, action, result);
        return result;
    }

    protected ControlResult invokeSetting(MachineContext context, Parsed parsed, String name,
                                          Map<String, Object> args) {
        Object object = parsed.target().object();
        IConfigManager manager = configManager(object);
        if (manager == null) {
            return ControlResult.fail("NO_SUCH_SETTING", "This target has no AE2 settings");
        }
        Setting<?> setting = null;
        for (Setting<?> candidate : manager.getSettings()) {
            if (candidate.getName().equals(name)) {
                setting = candidate;
                break;
            }
        }
        if (setting == null) {
            return ControlResult.fail("NO_SUCH_SETTING", "Unknown AE2 setting '" + name + "'");
        }
        String text = firstString(args, "value", "text", "mode");
        Integer optionIndex = intObject(args, "index");
        Enum<?> value = matchValue(setting, text, optionIndex);
        if (value == null) {
            return ControlResult.fail("BAD_VALUE",
                    "Expected one of " + optionNames(setting) + " for " + setting.getName());
        }
        putSetting(manager, setting, value);
        markDirty(context, parsed.target());
        Map<String, Object> data = targetData(parsed.target());
        data.put("setting", setting.getName());
        data.put("value", value.name());
        ControlResult result = ControlResult.ok(setting.getName() + " -> " + value.name(), data);
        Audit.success(providerId, prefix + "setting." + name, ControlAction.SET_VALUE, result);
        return result;
    }

    protected ControlResult invokePriority(MachineContext context, Parsed parsed,
                                           Map<String, Object> args) {
        Object object = parsed.target().object();
        if (!(object instanceof IPriorityHost host)) {
            return ControlResult.fail("NO_SUCH_CONTROL", "This target has no priority");
        }
        Integer value = intObject(args, "value", "amount", "priority");
        if (value == null) {
            return ControlResult.fail("BAD_VALUE", "An integer priority is required");
        }
        host.setPriority(value);
        markDirty(context, parsed.target());
        Map<String, Object> data = targetData(parsed.target());
        data.put("value", value);
        ControlResult result = ControlResult.ok("priority -> " + value, data);
        Audit.success(providerId, prefix + "priority", ControlAction.SET_VALUE, result);
        return result;
    }

    protected ControlResult invokePatternPriority(MachineContext context, Parsed parsed,
                                                  Map<String, Object> args) {
        Object object = parsed.target().object();
        if (!(object instanceof PatternProviderLogicHost host)) {
            return ControlResult.fail("NO_SUCH_CONTROL", "This target is not a pattern provider");
        }
        Integer value = intObject(args, "value", "amount", "priority");
        if (value == null) {
            return ControlResult.fail("BAD_VALUE", "An integer priority is required");
        }
        host.getLogic().setPriority(value);
        host.saveChanges();
        markDirty(context, parsed.target());
        Map<String, Object> data = targetData(parsed.target());
        data.put("value", value);
        ControlResult result = ControlResult.ok("pattern priority -> " + value, data);
        Audit.success(providerId, prefix + "pattern_priority", ControlAction.SET_VALUE, result);
        return result;
    }

    protected GenericStackInv configInventory(Object object) {
        if (object instanceof IConfigInvHost configHost) {
            try {
                return configHost.getConfig();
            } catch (RuntimeException ignored) {
                return null;
            }
        }
        return null;
    }

    protected IConfigManager configManager(Object object) {
        if (object instanceof IConfigurableObject configurable) {
            try {
                return configurable.getConfigManager();
            } catch (RuntimeException ignored) {
                return null;
            }
        }
        return null;
    }

    protected void markDirty(MachineContext context, Target target) {
        if (target.object() instanceof PatternProviderLogicHost host) {
            try {
                host.saveChanges();
            } catch (RuntimeException ignored) {
            }
        }
        try {
            IPartHost partHost = context.blockEntity(IPartHost.class);
            if (partHost != null) {
                partHost.markForSave();
            }
        } catch (RuntimeException ignored) {
        }
        try {
            Object blockEntity = context.blockEntity(Object.class);
            if (blockEntity instanceof BlockEntity be) {
                be.setChanged();
            }
        } catch (RuntimeException ignored) {
        }
    }

    protected String baseId(Target target) {
        return target.side() == null ? prefix : prefix + target.side().getName() + ".";
    }

    protected String sideSuffix(Target target) {
        return target.side() == null ? "" : " (" + target.side().getName() + ")";
    }

    protected Map<String, String> targetMeta(Target target) {
        Map<String, String> meta = new LinkedHashMap<>();
        meta.put("target", target.object().getClass().getSimpleName());
        if (target.side() != null) {
            meta.put("side", target.side().getName());
        }
        return meta;
    }

    protected Map<String, Object> targetData(Target target) {
        Map<String, Object> data = new LinkedHashMap<>();
        data.put("target", target.object().getClass().getSimpleName());
        if (target.side() != null) {
            data.put("side", target.side().getName());
        }
        return data;
    }

    private Map<String, Object> filterData(Parsed parsed, int index, String value, long amount) {
        Map<String, Object> data = targetData(parsed.target());
        data.put("index", index);
        data.put("value", value);
        data.put("amount", amount);
        return data;
    }

    protected static String optionNames(Setting<?> setting) {
        List<String> names = new ArrayList<>();
        for (Enum<?> value : setting.getValues()) {
            names.add(value.name());
        }
        return String.join(",", names);
    }

    @SuppressWarnings({"rawtypes", "unchecked"})
    protected static Enum<?> matchValue(Setting<?> setting, String text, Integer index) {
        List values = new ArrayList(setting.getValues());
        if (index != null) {
            return index < 0 || index >= values.size() ? null : (Enum<?>) values.get(index);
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
    protected static void putSetting(IConfigManager manager, Setting<?> setting, Enum<?> value) {
        manager.putSetting((Setting) setting, (Enum) value);
    }

    protected static ParsedStack parseStack(String text, int amount) {
        if (text == null || text.isBlank()) {
            return new ParsedStack(null, "", "An item or fluid id is required");
        }
        String value = text.trim();
        int count = Math.max(1, Math.min(amount, MAX_FILTER_AMOUNT));
        if (value.startsWith("fluid:")) {
            ResourceLocation id = ResourceLocation.tryParse(value.substring("fluid:".length()).trim());
            if (id == null) {
                return new ParsedStack(null, "", "Invalid fluid id '" + value + "'");
            }
            Fluid fluid = BuiltInRegistries.FLUID.get(id);
            if (fluid == null || fluid == net.minecraft.world.level.material.Fluids.EMPTY) {
                return new ParsedStack(null, "", "Unknown fluid id '" + value + "'");
            }
            return new ParsedStack(GenericStack.fromFluidStack(new FluidStack(fluid, count)),
                    id.toString(), null);
        }
        ResourceLocation id = ResourceLocation.tryParse(value);
        if (id == null) {
            return new ParsedStack(null, "", "Invalid item id '" + value + "'");
        }
        Item item = BuiltInRegistries.ITEM.get(id);
        if (item == null || item == Items.AIR) {
            return new ParsedStack(null, "", "Unknown item id '" + value
                    + "' (use fluid:<id> for fluids)");
        }
        GenericStack stack = GenericStack.fromItemStack(new ItemStack(item, count));
        if (stack == null) {
            return new ParsedStack(null, "", "Item '" + value
                    + "' cannot be represented as an AE2 key");
        }
        return new ParsedStack(stack, id.toString(), null);
    }

    protected static String itemId(Item item) {
        if (item == null || item == Items.AIR) {
            return "";
        }
        return BuiltInRegistries.ITEM.getKey(item).toString();
    }

    protected static String firstString(Map<String, Object> args, String... keys) {
        for (String key : keys) {
            Object value = args.get(key);
            if (value != null) {
                return String.valueOf(value);
            }
        }
        return null;
    }

    protected static int intArgument(Map<String, Object> args, int fallback, String... keys) {
        Integer value = intObject(args, keys);
        return value == null ? fallback : value;
    }

    protected static Integer intObject(Map<String, Object> args, String... keys) {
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

    protected record Target(Direction side, Object object) {
    }

    protected record Parsed(Direction side, String remaining, Target target) {
    }

    protected record ParsedStack(GenericStack stack, String id, String error) {
    }
}

