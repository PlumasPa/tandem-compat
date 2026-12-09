package com.tandem.compat.refinedstorage.neoforge.mc1_20_1;

import com.refinedmods.refinedstorage.api.network.INetwork;
import com.refinedmods.refinedstorage.api.network.grid.IGrid;
import com.refinedmods.refinedstorage.api.storage.AccessType;
import com.refinedmods.refinedstorage.apiimpl.network.node.ExporterNetworkNode;
import com.refinedmods.refinedstorage.apiimpl.network.node.ExternalStorageNetworkNode;
import com.refinedmods.refinedstorage.apiimpl.network.node.GridNetworkNode;
import com.refinedmods.refinedstorage.apiimpl.network.node.ImporterNetworkNode;
import com.refinedmods.refinedstorage.apiimpl.network.node.InterfaceNetworkNode;
import com.refinedmods.refinedstorage.apiimpl.network.node.NetworkNode;
import com.refinedmods.refinedstorage.apiimpl.network.node.storage.StorageNetworkNode;
import com.refinedmods.refinedstorage.blockentity.NetworkNodeBlockEntity;
import com.refinedmods.refinedstorage.blockentity.config.IAccessType;
import com.refinedmods.refinedstorage.blockentity.config.IComparable;
import com.refinedmods.refinedstorage.blockentity.config.IPrioritizable;
import com.refinedmods.refinedstorage.blockentity.config.IType;
import com.refinedmods.refinedstorage.blockentity.config.IWhitelistBlacklist;
import com.refinedmods.refinedstorage.blockentity.config.RedstoneMode;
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
import net.minecraftforge.items.IItemHandler;
import net.minecraftforge.items.IItemHandlerModifiable;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;

/**
 * Tandem controls for Refined Storage 1.12.x (NeoForge 1.20.1).
 *
 * <p>Uses the public server-side network-node API. The 1.x line exposes node state directly on
 * the node, so no menu has to be open and no client packet is forged:</p>
 * <ul>
 *   <li>{@link NetworkNode} &mdash; active state, redstone policy and energy usage;</li>
 *   <li>{@link GridNetworkNode} &mdash; grid view, sorting, search-box mode and resource type;</li>
 *   <li>{@link StorageNetworkNode} / {@link ExternalStorageNetworkNode} &mdash; priority, compare,
 *       access mode, whitelist/blacklist and stored capacity;</li>
 *   <li>{@link ImporterNetworkNode} / {@link ExporterNetworkNode} / {@link InterfaceNetworkNode}
 *       &mdash; the node's own item filter handler.</li>
 * </ul>
 *
 * <p>There is no public API to start an autocrafting task for an arbitrary item in 1.12.x
 * ({@code ICraftingManager} only tracks existing tasks), so crafting remains
 * {@code GUI_UNSUPPORTED}. No NBT is written.</p>
 */
final class RefinedStorageControlProvider implements MachineControlProvider {
    private static final String PREFIX = "refinedstorage.";
    private static final String GRID_PREFIX = PREFIX + "grid.";
    private static final String STORAGE_PREFIX = PREFIX + "storage.";
    private static final String FILTER_PREFIX = PREFIX + "filter.";
    private static final String INTERFACE_IMPORT = PREFIX + "interface.import.";
    private static final String INTERFACE_EXPORT = PREFIX + "interface.export.";

    private static final Set<ControlAction> TOGGLE_ACTIONS =
            Set.of(ControlAction.CLICK, ControlAction.SET_VALUE, ControlAction.SELECT);
    private static final Set<ControlAction> DROPDOWN_ACTIONS =
            Set.of(ControlAction.SELECT, ControlAction.SET_VALUE);
    private static final Set<ControlAction> FILTER_ACTIONS =
            Set.of(ControlAction.SET_VALUE, ControlAction.SUBMIT, ControlAction.CUSTOM);
    private static final Set<ControlAction> SLIDER_ACTIONS =
            Set.of(ControlAction.SET_VALUE, ControlAction.INCREMENT, ControlAction.DECREMENT);

    private final String providerId;
    private final String targetModId;
    private final String adapterVersion;
    private final String compiledApiVersion;

    RefinedStorageControlProvider(String providerId, String targetModId, String adapterVersion,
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
        return node(context) != null;
    }

    @Override
    public List<ControlDescriptor> describe(MachineContext context) {
        NetworkNode node = node(context);
        if (node == null) {
            return List.of();
        }
        List<ControlDescriptor> controls = new ArrayList<>();
        try {
            controls.add(indicator(PREFIX + "node.active", "Network node active",
                    Boolean.toString(node.isActive()), Map.of()));
            INetwork network = node.getNetwork();
            if (network != null) {
                controls.add(indicator(PREFIX + "node.energy_usage", "Network energy usage",
                        Integer.toString(node.getEnergyUsage()), Map.of("unit", "FE/t")));
            }
            Map<String, String> redstone = new LinkedHashMap<>();
            RedstoneMode mode = node.getRedstoneMode();
            redstone.put("value", mode == null ? "" : mode.name());
            redstone.put("options", optionNames(RedstoneMode.values()));
            controls.add(new ControlDescriptor(PREFIX + "redstone", "Redstone mode",
                    ControlKind.DROPDOWN, DROPDOWN_ACTIONS, true, false, redstone));

            if (node instanceof GridNetworkNode grid) {
                addGridControls(controls, grid);
            }
            if (node instanceof StorageNetworkNode storage) {
                addStorageControls(controls, storage, storage.getStored(), storage.getCapacity());
            }
            if (node instanceof ExternalStorageNetworkNode external) {
                addStorageControls(controls, external, external.getStored(), external.getCapacity());
            }
            if (node instanceof ImporterNetworkNode importer) {
                addFilterControls(controls, FILTER_PREFIX, importer.getItemFilters(),
                        "import_filter");
            }
            if (node instanceof ExporterNetworkNode exporter) {
                addFilterControls(controls, FILTER_PREFIX, exporter.getItemFilters(),
                        "export_filter");
            }
            if (node instanceof InterfaceNetworkNode iface) {
                addFilterControls(controls, INTERFACE_IMPORT, iface.getImportItems(),
                        "interface_import");
                addFilterControls(controls, INTERFACE_EXPORT, iface.getExportFilterItems(),
                        "interface_export");
            }
            if (node instanceof IComparable comparable) {
                controls.add(integerControl(PREFIX + "compare", "NBT compare mode",
                        comparable.getCompare(), "compare", 0, 2));
            }
            if (node instanceof IWhitelistBlacklist filterMode) {
                Map<String, String> metadata = new LinkedHashMap<>();
                metadata.put("value", filterMode.getWhitelistBlacklistMode()
                        == IWhitelistBlacklist.WHITELIST ? "WHITELIST" : "BLACKLIST");
                metadata.put("options", "WHITELIST,BLACKLIST");
                controls.add(new ControlDescriptor(PREFIX + "filter_mode", "Filter mode",
                        ControlKind.DROPDOWN, DROPDOWN_ACTIONS, true, false, metadata));
            }
            if (node instanceof IType type) {
                Map<String, String> metadata = new LinkedHashMap<>();
                metadata.put("value", type.getType() == IType.FLUIDS ? "fluids" : "items");
                metadata.put("options", "items,fluids");
                controls.add(new ControlDescriptor(PREFIX + "resource_type",
                        "Filtered resource type", ControlKind.DROPDOWN, DROPDOWN_ACTIONS,
                        true, false, metadata));
            }
        } catch (RuntimeException ignored) {
            // A single broken node must not hide the rest of the controls.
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
        NetworkNode node = node(context);
        if (node == null) {
            return ControlResult.fail("RS_NO_NODE",
                    "Block entity is not a Refined Storage network node");
        }
        Map<String, Object> args = arguments == null ? Map.of() : arguments;
        try {
            if ((PREFIX + "node.active").equals(controlId)
                    || (PREFIX + "node.energy_usage").equals(controlId)) {
                return ControlResult.fail("READ_ONLY", "Network state is read-only");
            }
            if ((PREFIX + "redstone").equals(controlId)) {
                return invokeRedstone(node, args);
            }
            if (controlId.startsWith(GRID_PREFIX)) {
                return invokeGrid(node, controlId, args);
            }
            if (controlId.startsWith(STORAGE_PREFIX)) {
                return invokeStorage(node, controlId, args);
            }
            if (controlId.startsWith(FILTER_PREFIX)) {
                return invokeFilter(node, controlId, FILTER_PREFIX, args);
            }
            if (controlId.startsWith(INTERFACE_IMPORT)) {
                return invokeFilter(node, controlId, INTERFACE_IMPORT, args);
            }
            if (controlId.startsWith(INTERFACE_EXPORT)) {
                return invokeFilter(node, controlId, INTERFACE_EXPORT, args);
            }
            if ((PREFIX + "compare").equals(controlId)) {
                return invokeCompare(node, args);
            }
            if ((PREFIX + "filter_mode").equals(controlId)) {
                return invokeFilterMode(node, args);
            }
            if ((PREFIX + "resource_type").equals(controlId)) {
                return invokeResourceType(node, args);
            }
        } catch (RuntimeException error) {
            return ControlResult.fail("RS_ERROR", describeError(error));
        }
        return ControlResult.fail("UNKNOWN_CONTROL",
                "Unknown Refined Storage control '" + controlId + "'");
    }

    // ------------------------------------------------------------------ grid

    private static void addGridControls(List<ControlDescriptor> controls, GridNetworkNode grid) {
        controls.add(indicator(GRID_PREFIX + "active", "Grid active",
                Boolean.toString(grid.isGridActive()),
                Map.of("grid_type", grid.getGridType().toString())));
        Map<String, String> sortType = new LinkedHashMap<>();
        sortType.put("value", sortingTypeName(grid.getSortingType()));
        sortType.put("options", "QUANTITY,NAME,ID,INVENTORYTWEAKS,LAST_MODIFIED");
        controls.add(new ControlDescriptor(GRID_PREFIX + "sort_type", "Grid sort type",
                ControlKind.DROPDOWN, DROPDOWN_ACTIONS, true, false, sortType));
        Map<String, String> sortDir = new LinkedHashMap<>();
        sortDir.put("value", grid.getSortingDirection() == IGrid.SORTING_DIRECTION_ASCENDING
                ? "ASCENDING" : "DESCENDING");
        sortDir.put("options", "ASCENDING,DESCENDING");
        controls.add(new ControlDescriptor(GRID_PREFIX + "sort_direction",
                "Grid sort direction", ControlKind.DROPDOWN, DROPDOWN_ACTIONS,
                true, false, sortDir));
        Map<String, String> view = new LinkedHashMap<>();
        view.put("value", viewTypeName(grid.getViewType()));
        view.put("options", "NORMAL,NON_CRAFTABLES,CRAFTABLES");
        controls.add(new ControlDescriptor(GRID_PREFIX + "view_type", "Grid view",
                ControlKind.DROPDOWN, DROPDOWN_ACTIONS, true, false, view));
        Map<String, String> search = new LinkedHashMap<>();
        search.put("value", searchBoxModeName(grid.getSearchBoxMode()));
        search.put("options", "NORMAL,NORMAL_AUTOSELECTED,JEI_SYNCHRONIZED,"
                + "JEI_SYNCHRONIZED_AUTOSELECTED,JEI_SYNCHRONIZED_2WAY,"
                + "JEI_SYNCHRONIZED_2WAY_AUTOSELECTED");
        controls.add(new ControlDescriptor(GRID_PREFIX + "search_box_mode",
                "Grid search box mode", ControlKind.DROPDOWN, DROPDOWN_ACTIONS,
                true, false, search));
        Map<String, String> size = new LinkedHashMap<>();
        size.put("value", Integer.toString(grid.getSize()));
        size.put("options", "STRETCH,SMALL,MEDIUM,LARGE");
        controls.add(new ControlDescriptor(GRID_PREFIX + "size", "Grid size",
                ControlKind.DROPDOWN, DROPDOWN_ACTIONS, true, false, size));
    }

    private ControlResult invokeGrid(NetworkNode node, String controlId, Map<String, Object> args) {
        if (!(node instanceof GridNetworkNode grid)) {
            return ControlResult.fail("RS_NOT_GRID",
                    "This block entity is not a Refined Storage grid");
        }
        String suffix = controlId.substring(GRID_PREFIX.length());
        if ("active".equals(suffix)) {
            return ControlResult.fail("READ_ONLY", "Grid active state is read-only");
        }
        String text = firstString(args, "value", "text", "mode", "type");
        Integer index = intObject(args, "index", "value_index");
        switch (suffix) {
            case "sort_type" -> {
                Integer value = sortingType(text, index);
                if (value == null) {
                    return ControlResult.fail("BAD_VALUE",
                            "Expected QUANTITY, NAME, ID, INVENTORYTWEAKS or LAST_MODIFIED");
                }
                grid.setSortingType(value);
                return ok(controlId, "sort_type", sortingTypeName(value));
            }
            case "sort_direction" -> {
                Integer value = sortDirection(text, index);
                if (value == null) {
                    return ControlResult.fail("BAD_VALUE", "Expected ASCENDING or DESCENDING");
                }
                grid.setSortingDirection(value);
                return ok(controlId, "sort_direction",
                        value == IGrid.SORTING_DIRECTION_ASCENDING ? "ASCENDING" : "DESCENDING");
            }
            case "view_type" -> {
                Integer value = viewType(text, index);
                if (value == null) {
                    return ControlResult.fail("BAD_VALUE",
                            "Expected NORMAL, NON_CRAFTABLES or CRAFTABLES");
                }
                grid.setViewType(value);
                return ok(controlId, "view_type", viewTypeName(value));
            }
            case "search_box_mode" -> {
                Integer value = searchBoxMode(text, index);
                if (value == null) {
                    return ControlResult.fail("BAD_VALUE",
                            "Unknown Refined Storage search box mode '" + text + "'");
                }
                grid.setSearchBoxMode(value);
                return ok(controlId, "search_box_mode", searchBoxModeName(value));
            }
            case "size" -> {
                Integer value = gridSize(text, index);
                if (value == null) {
                    return ControlResult.fail("BAD_VALUE",
                            "Expected STRETCH, SMALL, MEDIUM or LARGE");
                }
                grid.setSize(value);
                return ok(controlId, "size", Integer.toString(value));
            }
            default -> {
                return ControlResult.fail("UNKNOWN_CONTROL",
                        "Unknown Refined Storage grid control '" + controlId + "'");
            }
        }
    }

    // ------------------------------------------------------------------ storage

    private static void addStorageControls(List<ControlDescriptor> controls, NetworkNode node,
                                           long stored, long capacity) {
        if (node instanceof IPrioritizable prioritizable) {
            controls.add(integerControl(STORAGE_PREFIX + "priority", "Storage priority",
                    prioritizable.getPriority(), "priority", -1000, 1000));
        }
        Map<String, String> storedMeta = new LinkedHashMap<>();
        storedMeta.put("value", Long.toString(stored));
        storedMeta.put("capacity", Long.toString(capacity));
        storedMeta.put("unit", "items");
        controls.add(new ControlDescriptor(STORAGE_PREFIX + "stored", "Stored",
                ControlKind.INDICATOR, Set.of(), true, false, storedMeta));
        if (node instanceof IAccessType access) {
            Map<String, String> metadata = new LinkedHashMap<>();
            AccessType current = access.getAccessType();
            metadata.put("value", current == null ? "" : current.name());
            metadata.put("options", optionNames(AccessType.values()));
            controls.add(new ControlDescriptor(STORAGE_PREFIX + "access_type",
                    "Storage access type", ControlKind.DROPDOWN, DROPDOWN_ACTIONS,
                    true, false, metadata));
        }
        if (node instanceof IType type) {
            addFilterControls(controls, STORAGE_PREFIX + "filter.", type.getItemFilters(),
                    "storage_filter");
        }
        if (node instanceof IWhitelistBlacklist whitelist) {
            Map<String, String> metadata = new LinkedHashMap<>();
            metadata.put("value", whitelist.getWhitelistBlacklistMode()
                    == IWhitelistBlacklist.WHITELIST ? "WHITELIST" : "BLACKLIST");
            metadata.put("options", "WHITELIST,BLACKLIST");
            controls.add(new ControlDescriptor(STORAGE_PREFIX + "filter_mode",
                    "Storage filter mode", ControlKind.DROPDOWN, DROPDOWN_ACTIONS,
                    true, false, metadata));
        }
    }

    private ControlResult invokeStorage(NetworkNode node, String controlId,
                                        Map<String, Object> args) {
        String suffix = controlId.substring(STORAGE_PREFIX.length());
        if ("stored".equals(suffix)) {
            return ControlResult.fail("READ_ONLY", "Stored amount is read-only");
        }
        if (suffix.startsWith("filter.")) {
            return invokeFilter(node, controlId, STORAGE_PREFIX + "filter.", args);
        }
        switch (suffix) {
            case "priority" -> {
                if (!(node instanceof IPrioritizable prioritizable)) {
                    return ControlResult.fail("RS_NO_PRIORITY",
                            "This block has no storage priority");
                }
                Integer value = intObject(args, "value", "text", "priority");
                if (value == null) {
                    return ControlResult.fail("BAD_VALUE", "Expected an integer priority");
                }
                prioritizable.setPriority(value);
                node.markDirty();
                return ok(controlId, "priority", Integer.toString(value));
            }
            case "access_type" -> {
                if (!(node instanceof IAccessType access)) {
                    return ControlResult.fail("RS_NO_ACCESS_TYPE",
                            "This block has no access type");
                }
                AccessType value = parseEnum(AccessType.values(),
                        firstString(args, "value", "text", "mode"));
                if (value == null) {
                    return ControlResult.fail("BAD_VALUE", "Expected one of "
                            + optionNames(AccessType.values()));
                }
                access.setAccessType(value);
                node.markDirty();
                return ok(controlId, "access_type", value.name());
            }
            case "filter_mode" -> {
                if (!(node instanceof IWhitelistBlacklist whitelist)) {
                    return ControlResult.fail("RS_NO_FILTER_MODE",
                            "This block has no whitelist/blacklist mode");
                }
                String text = firstString(args, "value", "text", "mode");
                if (text == null) {
                    return ControlResult.fail("BAD_VALUE", "Expected WHITELIST or BLACKLIST");
                }
                int mode = "BLACKLIST".equalsIgnoreCase(text.trim())
                        ? IWhitelistBlacklist.BLACKLIST : IWhitelistBlacklist.WHITELIST;
                whitelist.setWhitelistBlacklistMode(mode);
                node.markDirty();
                return ok(controlId, "filter_mode",
                        mode == IWhitelistBlacklist.WHITELIST ? "WHITELIST" : "BLACKLIST");
            }
            default -> {
                return ControlResult.fail("UNKNOWN_CONTROL",
                        "Unknown Refined Storage storage control '" + controlId + "'");
            }
        }
    }

    // ------------------------------------------------------------------ filters

    private static void addFilterControls(List<ControlDescriptor> controls, String prefix,
                                          IItemHandler handler, String source) {
        if (handler == null) {
            return;
        }
        int size = Math.max(0, Math.min(handler.getSlots(), 64));
        for (int index = 0; index < size; index++) {
            ItemStack current = handler.getStackInSlot(index);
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
            metadata.put("source", source);
            controls.add(new ControlDescriptor(prefix + index, "Filter " + index,
                    ControlKind.TEXT_FIELD, FILTER_ACTIONS, true, false, metadata));
        }
    }

    private ControlResult invokeFilter(NetworkNode node, String controlId, String prefix,
                                       Map<String, Object> args) {
        IItemHandler handler = filterHandler(node, prefix);
        if (handler == null) {
            return ControlResult.fail("RS_NO_FILTER", "This block has no item filter");
        }
        int index = parseIndex(controlId.substring(prefix.length()));
        if (index < 0 || index >= handler.getSlots()) {
            return ControlResult.fail("NO_SUCH_FILTER", "Filter slot " + index
                    + " does not exist");
        }
        String operation = firstString(args, "action", "operation", "op");
        String text = firstString(args, "value", "text", "item", "id", "filter");
        if (isClear(operation, text)) {
            setFilter(handler, index, ItemStack.EMPTY);
            node.markDirty();
            Map<String, Object> data = new LinkedHashMap<>();
            data.put("control", controlId);
            data.put("index", index);
            data.put("value", "");
            return ControlResult.ok("filter " + index + " cleared", data);
        }
        FilterItem parsed = parseItem(text, intArgument(args, 1, "amount", "count"));
        if (parsed.error() != null) {
            return ControlResult.fail("BAD_VALUE", parsed.error());
        }
        setFilter(handler, index, parsed.stack());
        node.markDirty();
        Map<String, Object> data = new LinkedHashMap<>();
        data.put("control", controlId);
        data.put("index", index);
        data.put("value", BuiltInRegistries.ITEM.getKey(parsed.stack().getItem()).toString());
        data.put("amount", parsed.stack().getCount());
        return ControlResult.ok("filter " + index + " -> " + data.get("value")
                + " x" + parsed.stack().getCount(), data);
    }

    private static IItemHandler filterHandler(NetworkNode node, String prefix) {
        if (prefix.startsWith(INTERFACE_IMPORT) && node instanceof InterfaceNetworkNode iface) {
            return iface.getImportItems();
        }
        if (prefix.startsWith(INTERFACE_EXPORT) && node instanceof InterfaceNetworkNode iface) {
            return iface.getExportFilterItems();
        }
        if (prefix.startsWith(STORAGE_PREFIX) && node instanceof IType type) {
            return type.getItemFilters();
        }
        if (prefix.equals(FILTER_PREFIX) && node instanceof IType type) {
            return type.getItemFilters();
        }
        return null;
    }

    private static void setFilter(IItemHandler handler, int index, ItemStack stack) {
        if (handler instanceof IItemHandlerModifiable modifiable) {
            modifiable.setStackInSlot(index, stack);
        }
    }

    // ------------------------------------------------------------------ misc invoke

    private ControlResult invokeRedstone(NetworkNode node, Map<String, Object> args) {
        RedstoneMode mode = parseEnum(RedstoneMode.values(),
                firstString(args, "value", "text", "mode"));
        if (mode == null) {
            return ControlResult.fail("BAD_VALUE",
                    "Expected one of " + optionNames(RedstoneMode.values()));
        }
        node.setRedstoneMode(mode);
        node.markDirty();
        return ok(PREFIX + "redstone", "value", mode.name());
    }

    private ControlResult invokeCompare(NetworkNode node, Map<String, Object> args) {
        if (!(node instanceof IComparable comparable)) {
            return ControlResult.fail("RS_NO_COMPARE", "This block has no compare mode");
        }
        Integer value = intObject(args, "value", "text", "compare");
        if (value == null || value < 0 || value > 2) {
            return ControlResult.fail("BAD_VALUE", "Expected compare mode 0..2");
        }
        comparable.setCompare(value);
        node.markDirty();
        return ok(PREFIX + "compare", "compare", Integer.toString(value));
    }

    private ControlResult invokeFilterMode(NetworkNode node, Map<String, Object> args) {
        if (!(node instanceof IWhitelistBlacklist whitelist)) {
            return ControlResult.fail("RS_NO_FILTER_MODE",
                    "This block has no whitelist/blacklist mode");
        }
        String text = firstString(args, "value", "text", "mode");
        if (text == null) {
            return ControlResult.fail("BAD_VALUE", "Expected WHITELIST or BLACKLIST");
        }
        int mode = "BLACKLIST".equalsIgnoreCase(text.trim())
                ? IWhitelistBlacklist.BLACKLIST : IWhitelistBlacklist.WHITELIST;
        whitelist.setWhitelistBlacklistMode(mode);
        node.markDirty();
        return ok(PREFIX + "filter_mode", "filter_mode",
                mode == IWhitelistBlacklist.WHITELIST ? "WHITELIST" : "BLACKLIST");
    }

    private ControlResult invokeResourceType(NetworkNode node, Map<String, Object> args) {
        if (!(node instanceof IType type)) {
            return ControlResult.fail("RS_NO_TYPE", "This block has no resource type");
        }
        String text = firstString(args, "value", "text", "type");
        if (text == null) {
            return ControlResult.fail("BAD_VALUE", "Expected items or fluids");
        }
        String value = text.trim().toLowerCase(Locale.ROOT);
        int typeValue;
        if ("fluids".equals(value) || "fluid".equals(value)) {
            typeValue = IType.FLUIDS;
        } else if ("items".equals(value) || "item".equals(value)) {
            typeValue = IType.ITEMS;
        } else {
            return ControlResult.fail("BAD_VALUE", "Expected items or fluids");
        }
        type.setType(typeValue);
        node.markDirty();
        return ok(PREFIX + "resource_type", "resource_type",
                typeValue == IType.FLUIDS ? "fluids" : "items");
    }

    // ------------------------------------------------------------------ helpers

    private static NetworkNode node(MachineContext context) {
        BlockEntity blockEntity = context.blockEntity(BlockEntity.class);
        if (blockEntity instanceof NetworkNodeBlockEntity<?> nodeBlock) {
            return nodeBlock.getNode();
        }
        return null;
    }

    private static ControlDescriptor indicator(String id, String label, String value,
                                               Map<String, String> extra) {
        Map<String, String> metadata = new LinkedHashMap<>(extra);
        metadata.put("value", value);
        return new ControlDescriptor(id, label, ControlKind.INDICATOR, Set.of(),
                true, false, metadata);
    }

    private static ControlDescriptor integerControl(String id, String label, int value,
                                                    String group, int min, int max) {
        Map<String, String> metadata = new LinkedHashMap<>();
        metadata.put("value", Integer.toString(value));
        metadata.put("min", Integer.toString(min));
        metadata.put("max", Integer.toString(max));
        metadata.put("step", "1");
        metadata.put("group", group);
        return new ControlDescriptor(id, label, ControlKind.SLIDER, SLIDER_ACTIONS,
                true, false, metadata);
    }

    private static ControlResult ok(String controlId, String field, String value) {
        Map<String, Object> data = new LinkedHashMap<>();
        data.put("control", controlId);
        data.put(field, value);
        return ControlResult.ok(controlId + " -> " + value, data);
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

    private static <E extends Enum<E>> E parseEnum(E[] values, String text) {
        if (text == null) {
            return null;
        }
        String wanted = text.trim().toUpperCase(Locale.ROOT).replace('-', '_');
        for (E value : values) {
            if (value.name().equals(wanted)) {
                return value;
            }
        }
        return null;
    }

    private static String sortingTypeName(int value) {
        return switch (value) {
            case IGrid.SORTING_TYPE_QUANTITY -> "QUANTITY";
            case IGrid.SORTING_TYPE_NAME -> "NAME";
            case IGrid.SORTING_TYPE_ID -> "ID";
            case IGrid.SORTING_TYPE_INVENTORYTWEAKS -> "INVENTORYTWEAKS";
            case IGrid.SORTING_TYPE_LAST_MODIFIED -> "LAST_MODIFIED";
            default -> "UNKNOWN";
        };
    }

    private static Integer sortingType(String text, Integer index) {
        if (index != null) {
            int[] values = {IGrid.SORTING_TYPE_QUANTITY, IGrid.SORTING_TYPE_NAME,
                    IGrid.SORTING_TYPE_ID, IGrid.SORTING_TYPE_INVENTORYTWEAKS,
                    IGrid.SORTING_TYPE_LAST_MODIFIED};
            return index >= 0 && index < values.length ? values[index] : null;
        }
        if (text == null) {
            return null;
        }
        return switch (text.trim().toUpperCase(Locale.ROOT)) {
            case "QUANTITY", "COUNT" -> IGrid.SORTING_TYPE_QUANTITY;
            case "NAME" -> IGrid.SORTING_TYPE_NAME;
            case "ID" -> IGrid.SORTING_TYPE_ID;
            case "INVENTORYTWEAKS", "INVENTORY_TWEAKS" -> IGrid.SORTING_TYPE_INVENTORYTWEAKS;
            case "LAST_MODIFIED", "LASTMODIFIED" -> IGrid.SORTING_TYPE_LAST_MODIFIED;
            default -> null;
        };
    }

    private static Integer sortDirection(String text, Integer index) {
        if (index != null) {
            return index == 0 ? IGrid.SORTING_DIRECTION_ASCENDING : IGrid.SORTING_DIRECTION_DESCENDING;
        }
        if (text == null) {
            return null;
        }
        return switch (text.trim().toUpperCase(Locale.ROOT)) {
            case "ASCENDING", "ASC" -> IGrid.SORTING_DIRECTION_ASCENDING;
            case "DESCENDING", "DESC" -> IGrid.SORTING_DIRECTION_DESCENDING;
            default -> null;
        };
    }

    private static String viewTypeName(int value) {
        return switch (value) {
            case IGrid.VIEW_TYPE_NORMAL -> "NORMAL";
            case IGrid.VIEW_TYPE_NON_CRAFTABLES -> "NON_CRAFTABLES";
            case IGrid.VIEW_TYPE_CRAFTABLES -> "CRAFTABLES";
            default -> "UNKNOWN";
        };
    }

    private static Integer viewType(String text, Integer index) {
        if (index != null) {
            int[] values = {IGrid.VIEW_TYPE_NORMAL, IGrid.VIEW_TYPE_NON_CRAFTABLES,
                    IGrid.VIEW_TYPE_CRAFTABLES};
            return index >= 0 && index < values.length ? values[index] : null;
        }
        if (text == null) {
            return null;
        }
        return switch (text.trim().toUpperCase(Locale.ROOT)) {
            case "NORMAL", "ALL" -> IGrid.VIEW_TYPE_NORMAL;
            case "NON_CRAFTABLES", "NONCRAFTABLES" -> IGrid.VIEW_TYPE_NON_CRAFTABLES;
            case "CRAFTABLES" -> IGrid.VIEW_TYPE_CRAFTABLES;
            default -> null;
        };
    }

    private static String searchBoxModeName(int value) {
        return switch (value) {
            case IGrid.SEARCH_BOX_MODE_NORMAL -> "NORMAL";
            case IGrid.SEARCH_BOX_MODE_NORMAL_AUTOSELECTED -> "NORMAL_AUTOSELECTED";
            case IGrid.SEARCH_BOX_MODE_JEI_SYNCHRONIZED -> "JEI_SYNCHRONIZED";
            case IGrid.SEARCH_BOX_MODE_JEI_SYNCHRONIZED_AUTOSELECTED ->
                    "JEI_SYNCHRONIZED_AUTOSELECTED";
            case IGrid.SEARCH_BOX_MODE_JEI_SYNCHRONIZED_2WAY -> "JEI_SYNCHRONIZED_2WAY";
            case IGrid.SEARCH_BOX_MODE_JEI_SYNCHRONIZED_2WAY_AUTOSELECTED ->
                    "JEI_SYNCHRONIZED_2WAY_AUTOSELECTED";
            default -> "UNKNOWN";
        };
    }

    private static Integer searchBoxMode(String text, Integer index) {
        if (index != null) {
            int[] values = {IGrid.SEARCH_BOX_MODE_NORMAL,
                    IGrid.SEARCH_BOX_MODE_NORMAL_AUTOSELECTED,
                    IGrid.SEARCH_BOX_MODE_JEI_SYNCHRONIZED,
                    IGrid.SEARCH_BOX_MODE_JEI_SYNCHRONIZED_AUTOSELECTED,
                    IGrid.SEARCH_BOX_MODE_JEI_SYNCHRONIZED_2WAY,
                    IGrid.SEARCH_BOX_MODE_JEI_SYNCHRONIZED_2WAY_AUTOSELECTED};
            return index >= 0 && index < values.length ? values[index] : null;
        }
        if (text == null) {
            return null;
        }
        return switch (text.trim().toUpperCase(Locale.ROOT).replace('-', '_')) {
            case "NORMAL" -> IGrid.SEARCH_BOX_MODE_NORMAL;
            case "NORMAL_AUTOSELECTED" -> IGrid.SEARCH_BOX_MODE_NORMAL_AUTOSELECTED;
            case "JEI_SYNCHRONIZED" -> IGrid.SEARCH_BOX_MODE_JEI_SYNCHRONIZED;
            case "JEI_SYNCHRONIZED_AUTOSELECTED" ->
                    IGrid.SEARCH_BOX_MODE_JEI_SYNCHRONIZED_AUTOSELECTED;
            case "JEI_SYNCHRONIZED_2WAY" -> IGrid.SEARCH_BOX_MODE_JEI_SYNCHRONIZED_2WAY;
            case "JEI_SYNCHRONIZED_2WAY_AUTOSELECTED" ->
                    IGrid.SEARCH_BOX_MODE_JEI_SYNCHRONIZED_2WAY_AUTOSELECTED;
            default -> null;
        };
    }

    private static Integer gridSize(String text, Integer index) {
        if (index != null) {
            int[] values = {IGrid.SIZE_STRETCH, IGrid.SIZE_SMALL, IGrid.SIZE_MEDIUM,
                    IGrid.SIZE_LARGE};
            return index >= 0 && index < values.length ? values[index] : null;
        }
        if (text == null) {
            return null;
        }
        return switch (text.trim().toUpperCase(Locale.ROOT)) {
            case "STRETCH" -> IGrid.SIZE_STRETCH;
            case "SMALL" -> IGrid.SIZE_SMALL;
            case "MEDIUM" -> IGrid.SIZE_MEDIUM;
            case "LARGE" -> IGrid.SIZE_LARGE;
            default -> null;
        };
    }

    private static int parseIndex(String raw) {
        try {
            return Integer.parseInt(raw.trim());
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

    private static String describeError(RuntimeException error) {
        return error.getClass().getSimpleName()
                + (error.getMessage() == null ? "" : ": " + error.getMessage());
    }

    private record FilterItem(ItemStack stack, String error) {
    }
}
