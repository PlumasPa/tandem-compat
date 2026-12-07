package com.tandem.compat.refinedstorage.neoforge.mc1_21_1;

import com.refinedmods.refinedstorage.api.autocrafting.calculation.CancellationToken;
import com.refinedmods.refinedstorage.api.network.impl.node.externalstorage.ExternalStorageNetworkNode;
import com.refinedmods.refinedstorage.api.network.impl.node.storage.StorageNetworkNode;
import com.refinedmods.refinedstorage.api.network.impl.storage.StorageConfiguration;
import com.refinedmods.refinedstorage.api.network.node.NetworkNode;
import com.refinedmods.refinedstorage.api.resource.ResourceAmount;
import com.refinedmods.refinedstorage.api.resource.filter.FilterMode;
import com.refinedmods.refinedstorage.api.resource.repository.SortingDirection;
import com.refinedmods.refinedstorage.api.storage.AccessMode;
import com.refinedmods.refinedstorage.api.storage.Actor;
import com.refinedmods.refinedstorage.api.storage.TrackedResourceAmount;
import com.refinedmods.refinedstorage.common.api.grid.Grid;
import com.refinedmods.refinedstorage.common.api.grid.GridSynchronizer;
import com.refinedmods.refinedstorage.common.api.storage.PlayerActor;
import com.refinedmods.refinedstorage.common.api.support.network.AbstractNetworkNodeContainerBlockEntity;
import com.refinedmods.refinedstorage.common.api.support.network.InWorldNetworkNodeContainer;
import com.refinedmods.refinedstorage.common.api.support.resource.PlatformResourceKey;
import com.refinedmods.refinedstorage.common.api.support.resource.ResourceType;
import com.refinedmods.refinedstorage.common.exporter.AbstractExporterBlockEntity;
import com.refinedmods.refinedstorage.common.exporter.ExporterContainerMenu;
import com.refinedmods.refinedstorage.common.grid.AbstractGridBlockEntity;
import com.refinedmods.refinedstorage.common.grid.AbstractGridContainerMenu;
import com.refinedmods.refinedstorage.common.grid.GridSortingTypes;
import com.refinedmods.refinedstorage.common.grid.GridViewType;
import com.refinedmods.refinedstorage.common.grid.NoopGridSynchronizer;
import com.refinedmods.refinedstorage.common.iface.InterfaceBlockEntity;
import com.refinedmods.refinedstorage.common.iface.InterfaceContainerMenu;
import com.refinedmods.refinedstorage.common.importer.AbstractImporterBlockEntity;
import com.refinedmods.refinedstorage.common.importer.ImporterContainerMenu;
import com.refinedmods.refinedstorage.common.storage.externalstorage.AbstractExternalStorageBlockEntity;
import com.refinedmods.refinedstorage.common.storage.externalstorage.ExternalStorageContainerMenu;
import com.refinedmods.refinedstorage.common.storage.storageblock.StorageBlockBlockEntity;
import com.refinedmods.refinedstorage.common.storage.storageblock.StorageBlockContainerMenu;
import com.refinedmods.refinedstorage.common.support.containermenu.AbstractResourceContainerMenu;
import com.refinedmods.refinedstorage.common.support.containermenu.ResourceSlot;
import com.refinedmods.refinedstorage.common.support.resource.FluidResource;
import com.refinedmods.refinedstorage.common.support.resource.ItemResource;
import com.refinedmods.refinedstorage.common.support.resource.ResourceTypes;

import com.tandem.api.ControlAction;
import com.tandem.api.ControlDescriptor;
import com.tandem.api.ControlKind;
import com.tandem.api.ControlResult;
import com.tandem.api.MachineContext;
import com.tandem.api.MachineControlProvider;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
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
 * Tandem controls for Refined Storage v2 (2.0.x, NeoForge 1.21.1).
 *
 * <p>The adapter uses the public server-side RS API. It never clicks a {@code Screen} and never
 * reads or writes NBT:</p>
 * <ul>
 *   <li>grid block entities implement {@link Grid}; the open grid menu adds sorting/view settings;</li>
 *   <li>storage blocks and external storage expose a {@link StorageConfiguration} through their
 *       network node, so insert/extract priority, access mode and filter mode are live values;</li>
 *   <li>filters are the menu's {@link ResourceSlot} list, which is the server-side counterpart of
 *       the resource-list widgets.</li>
 * </ul>
 *
 * <p>Control ids describe intent, not GUI pixels:</p>
 * <ul>
 *   <li>{@code refinedstorage.grid.active}, {@code .resources}, {@code .autocraftable} &mdash;
 *       read-only network state;</li>
 *   <li>{@code refinedstorage.grid.sort_type}, {@code .sort_direction}, {@code .view_type},
 *       {@code .synchronize}, {@code .resource_type} &mdash; grid display settings;</li>
 *   <li>{@code refinedstorage.grid.craft} &mdash; start an autocrafting task with
 *       {@code item=<id>, amount=<n>};</li>
 *   <li>{@code refinedstorage.storage.insert_priority}, {@code .extract_priority},
 *       {@code .access_mode}, {@code .filter_mode}, {@code .void_excess} &mdash; storage
 *       node configuration;</li>
 *   <li>{@code refinedstorage.storage.stored}, {@code .capacity} &mdash; read-only capacity;</li>
 *   <li>{@code refinedstorage.storage.filter.<n>},
 *       {@code refinedstorage.importer.filter.<n>},
 *       {@code refinedstorage.exporter.filter.<n>},
 *       {@code refinedstorage.interface.filter.<n>} &mdash; menu filter slots.</li>
 * </ul>
 *
 * <p>Refined Storage's autocrafter priority setter is package-private, so this first adapter
 * version does not expose autocrafter priority; storage priority is fully supported. Filters
 * require the matching RS menu to be open because the public block entity API does not expose a
 * filter reader. Such calls return {@code MENU_NOT_OPEN} rather than guessing.</p>
 */
final class RefinedStorageControlProvider implements MachineControlProvider {
    private static final String PREFIX = "refinedstorage.";
    private static final String GRID_PREFIX = PREFIX + "grid.";
    private static final String STORAGE_PREFIX = PREFIX + "storage.";
    private static final String IMPORTER_PREFIX = PREFIX + "importer.";
    private static final String EXPORTER_PREFIX = PREFIX + "exporter.";
    private static final String INTERFACE_PREFIX = PREFIX + "interface.";

    private static final Set<ControlAction> TOGGLE_ACTIONS =
            Set.of(ControlAction.CLICK, ControlAction.SET_VALUE, ControlAction.SELECT);
    private static final Set<ControlAction> DROPDOWN_ACTIONS =
            Set.of(ControlAction.SELECT, ControlAction.SET_VALUE);
    private static final Set<ControlAction> FILTER_ACTIONS =
            Set.of(ControlAction.SET_VALUE, ControlAction.SUBMIT, ControlAction.CUSTOM);
    private static final Set<ControlAction> CRAFT_ACTIONS =
            Set.of(ControlAction.SUBMIT, ControlAction.SET_VALUE, ControlAction.CUSTOM);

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
        BlockEntity blockEntity = context.blockEntity(BlockEntity.class);
        return blockEntity instanceof AbstractGridBlockEntity
                || blockEntity instanceof StorageBlockBlockEntity
                || blockEntity instanceof AbstractExternalStorageBlockEntity
                || blockEntity instanceof AbstractImporterBlockEntity
                || blockEntity instanceof AbstractExporterBlockEntity
                || blockEntity instanceof InterfaceBlockEntity;
    }

    @Override
    public List<ControlDescriptor> describe(MachineContext context) {
        if (context == null) {
            return List.of();
        }
        BlockEntity blockEntity = context.blockEntity(BlockEntity.class);
        if (blockEntity == null) {
            return List.of();
        }
        List<ControlDescriptor> controls = new ArrayList<>();
        try {
            if (blockEntity instanceof AbstractGridBlockEntity grid) {
                addGridControls(controls, context, grid);
            } else if (blockEntity instanceof StorageBlockBlockEntity
                    || blockEntity instanceof AbstractExternalStorageBlockEntity) {
                addStorageControls(controls, context, blockEntity);
            } else if (blockEntity instanceof AbstractImporterBlockEntity) {
                addFilterControls(controls, context, blockEntity, IMPORTER_PREFIX);
            } else if (blockEntity instanceof AbstractExporterBlockEntity) {
                addFilterControls(controls, context, blockEntity, EXPORTER_PREFIX);
            } else if (blockEntity instanceof InterfaceBlockEntity) {
                addFilterControls(controls, context, blockEntity, INTERFACE_PREFIX);
            }
        } catch (RuntimeException ignored) {
            // A single broken node/menu must not hide the rest of the controls.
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
        BlockEntity blockEntity = context.blockEntity(BlockEntity.class);
        if (blockEntity == null) {
            return ControlResult.fail("RS_NO_BLOCK_ENTITY",
                    "Block entity is not a Refined Storage block");
        }
        Map<String, Object> args = arguments == null ? Map.of() : arguments;
        try {
            if (controlId.startsWith(GRID_PREFIX)) {
                return invokeGrid(context, blockEntity, controlId, args);
            }
            if (controlId.startsWith(STORAGE_PREFIX)) {
                return invokeStorage(context, blockEntity, controlId, args);
            }
            if (controlId.startsWith(IMPORTER_PREFIX)) {
                return invokeFilter(context, blockEntity, IMPORTER_PREFIX, controlId, args);
            }
            if (controlId.startsWith(EXPORTER_PREFIX)) {
                return invokeFilter(context, blockEntity, EXPORTER_PREFIX, controlId, args);
            }
            if (controlId.startsWith(INTERFACE_PREFIX)) {
                return invokeFilter(context, blockEntity, INTERFACE_PREFIX, controlId, args);
            }
        } catch (RuntimeException error) {
            return ControlResult.fail("RS_ERROR", describeError(error));
        }
        return ControlResult.fail("UNKNOWN_CONTROL",
                "Unknown Refined Storage control '" + controlId + "'");
    }

    // ------------------------------------------------------------------ grid describe

    private static void addGridControls(List<ControlDescriptor> controls, MachineContext context,
                                        AbstractGridBlockEntity grid) {
        Map<String, String> activeMetadata = new LinkedHashMap<>();
        activeMetadata.put("value", Boolean.toString(grid.isGridActive()));
        controls.add(new ControlDescriptor(GRID_PREFIX + "active", "Grid active",
                ControlKind.INDICATOR, Set.of(), true, false, activeMetadata));

        List<ResourceAmount> resources = gridResources(grid);
        long total = 0L;
        for (ResourceAmount amount : resources) {
            total += amount.amount();
        }
        Map<String, String> resourceMetadata = new LinkedHashMap<>();
        resourceMetadata.put("value", Integer.toString(resources.size()));
        resourceMetadata.put("total", Long.toString(total));
        resourceMetadata.put("unit", "resources");
        controls.add(new ControlDescriptor(GRID_PREFIX + "resources", "Stored resource types",
                ControlKind.INDICATOR, Set.of(), true, false, resourceMetadata));

        int autocraftable = 0;
        try {
            Set<PlatformResourceKey> outputs = grid.getAutocraftableResources();
            autocraftable = outputs == null ? 0 : outputs.size();
        } catch (RuntimeException ignored) {
            // Offline grid or no autocrafting component.
        }
        Map<String, String> craftableMetadata = new LinkedHashMap<>();
        craftableMetadata.put("value", Integer.toString(autocraftable));
        controls.add(new ControlDescriptor(GRID_PREFIX + "autocraftable",
                "Autocraftable resource types", ControlKind.INDICATOR, Set.of(),
                true, false, craftableMetadata));

        Map<String, String> craftMetadata = new LinkedHashMap<>();
        craftMetadata.put("value", "");
        craftMetadata.put("options", "item_id");
        craftMetadata.put("action", "craft");
        craftMetadata.put("amount", "1");
        controls.add(new ControlDescriptor(GRID_PREFIX + "craft", "Craft item",
                ControlKind.TEXT_FIELD, CRAFT_ACTIONS, true, true, craftMetadata));

        AbstractGridContainerMenu menu = context.menu(AbstractGridContainerMenu.class);
        if (menu == null) {
            return;
        }

        GridSortingTypes sortingType = menu.getSortingType();
        Map<String, String> sortTypeMetadata = new LinkedHashMap<>();
        sortTypeMetadata.put("value", sortingType == null ? "" : sortingType.name());
        sortTypeMetadata.put("options", optionNames(GridSortingTypes.values()));
        sortTypeMetadata.put("menu", "grid");
        controls.add(new ControlDescriptor(GRID_PREFIX + "sort_type", "Grid sort type",
                ControlKind.DROPDOWN, DROPDOWN_ACTIONS, true, false, sortTypeMetadata));

        SortingDirection sortingDirection = menu.getSortingDirection();
        Map<String, String> sortDirectionMetadata = new LinkedHashMap<>();
        sortDirectionMetadata.put("value",
                sortingDirection == null ? "" : sortingDirection.name());
        sortDirectionMetadata.put("options", optionNames(SortingDirection.values()));
        sortDirectionMetadata.put("menu", "grid");
        controls.add(new ControlDescriptor(GRID_PREFIX + "sort_direction",
                "Grid sort direction", ControlKind.DROPDOWN, DROPDOWN_ACTIONS,
                true, false, sortDirectionMetadata));

        GridViewType viewType = menu.getViewType();
        Map<String, String> viewMetadata = new LinkedHashMap<>();
        viewMetadata.put("value", viewType == null ? "" : viewType.name());
        viewMetadata.put("options", optionNames(GridViewType.values()));
        viewMetadata.put("menu", "grid");
        controls.add(new ControlDescriptor(GRID_PREFIX + "view_type", "Grid view",
                ControlKind.DROPDOWN, DROPDOWN_ACTIONS, true, false, viewMetadata));

        GridSynchronizer synchronizer = menu.getSynchronizer();
        Map<String, String> syncMetadata = new LinkedHashMap<>();
        syncMetadata.put("value", Boolean.toString(synchronizer != null
                && synchronizer != NoopGridSynchronizer.INSTANCE));
        syncMetadata.put("options", "true,false");
        syncMetadata.put("menu", "grid");
        controls.add(new ControlDescriptor(GRID_PREFIX + "synchronize",
                "Search synchronisation", ControlKind.TOGGLE, TOGGLE_ACTIONS,
                true, false, syncMetadata));

        ResourceType resourceType = menu.getResourceType();
        Map<String, String> typeMetadata = new LinkedHashMap<>();
        typeMetadata.put("value", resourceType == ResourceTypes.FLUID ? "fluid" : "item");
        typeMetadata.put("options", "item,fluid");
        typeMetadata.put("menu", "grid");
        controls.add(new ControlDescriptor(GRID_PREFIX + "resource_type",
                "Grid resource type", ControlKind.DROPDOWN, DROPDOWN_ACTIONS,
                true, false, typeMetadata));
    }

    // ------------------------------------------------------------------ storage describe

    private static void addStorageControls(List<ControlDescriptor> controls,
                                           MachineContext context, BlockEntity blockEntity) {
        StorageConfiguration config = configOf(blockEntity);
        if (config != null) {
            controls.add(integerControl(STORAGE_PREFIX + "insert_priority",
                    "Insert priority", config.getInsertPriority(), "priority"));
            controls.add(integerControl(STORAGE_PREFIX + "extract_priority",
                    "Extract priority", config.getExtractPriority(), "priority"));

            Map<String, String> accessMetadata = new LinkedHashMap<>();
            accessMetadata.put("value", config.getAccessMode() == null
                    ? "" : config.getAccessMode().name());
            accessMetadata.put("options", optionNames(AccessMode.values()));
            controls.add(new ControlDescriptor(STORAGE_PREFIX + "access_mode",
                    "Storage access mode", ControlKind.DROPDOWN, DROPDOWN_ACTIONS,
                    true, false, accessMetadata));

            Map<String, String> filterModeMetadata = new LinkedHashMap<>();
            filterModeMetadata.put("value", config.getFilterMode() == null
                    ? "" : config.getFilterMode().name());
            filterModeMetadata.put("options", optionNames(FilterMode.values()));
            controls.add(new ControlDescriptor(STORAGE_PREFIX + "filter_mode",
                    "Storage filter mode", ControlKind.DROPDOWN, DROPDOWN_ACTIONS,
                    true, false, filterModeMetadata));

            Map<String, String> voidMetadata = new LinkedHashMap<>();
            voidMetadata.put("value", Boolean.toString(config.isVoidExcess()));
            voidMetadata.put("options", "true,false");
            controls.add(new ControlDescriptor(STORAGE_PREFIX + "void_excess",
                    "Void excess", ControlKind.TOGGLE, TOGGLE_ACTIONS,
                    true, false, voidMetadata));
        }

        StorageNetworkNode storageNode = storageNode(blockEntity);
        if (storageNode != null) {
            Map<String, String> storedMetadata = new LinkedHashMap<>();
            storedMetadata.put("value", Long.toString(storageNode.getStored()));
            controls.add(new ControlDescriptor(STORAGE_PREFIX + "stored",
                    "Stored", ControlKind.INDICATOR, Set.of(), true, false, storedMetadata));
            Map<String, String> capacityMetadata = new LinkedHashMap<>();
            capacityMetadata.put("value", Long.toString(storageNode.getCapacity()));
            controls.add(new ControlDescriptor(STORAGE_PREFIX + "capacity",
                    "Capacity", ControlKind.INDICATOR, Set.of(), true, false,
                    capacityMetadata));
        } else {
            ExternalStorageNetworkNode external = externalNode(blockEntity);
            if (external != null && external.getStorage() != null) {
                Map<String, String> storedMetadata = new LinkedHashMap<>();
                storedMetadata.put("value", Long.toString(external.getStorage().getStored()));
                storedMetadata.put("scope", "external");
                controls.add(new ControlDescriptor(STORAGE_PREFIX + "stored",
                        "Stored", ControlKind.INDICATOR, Set.of(), true, false,
                        storedMetadata));
            }
        }

        addFilterControls(controls, context, blockEntity, STORAGE_PREFIX);
    }

    private static ControlDescriptor integerControl(String id, String label, int value,
                                                     String group) {
        Map<String, String> metadata = new LinkedHashMap<>();
        metadata.put("value", Integer.toString(value));
        metadata.put("min", "-1000");
        metadata.put("max", "1000");
        metadata.put("step", "1");
        metadata.put("group", group);
        return new ControlDescriptor(id, label, ControlKind.TEXT_FIELD, DROPDOWN_ACTIONS,
                true, false, metadata);
    }

    private static void addFilterControls(List<ControlDescriptor> controls,
                                          MachineContext context, BlockEntity blockEntity,
                                          String prefix) {
        AbstractResourceContainerMenu menu = context.menu(AbstractResourceContainerMenu.class);
        if (menu == null || !menuMatches(blockEntity, menu)) {
            return;
        }
        List<ResourceSlot> slots = filterSlots(menu);
        for (int index = 0; index < slots.size(); index++) {
            ResourceSlot slot = slots.get(index);
            PlatformResourceKey key = slot.getResource();
            String value = key == null ? "" : resourceId(key);
            Map<String, String> metadata = new LinkedHashMap<>();
            metadata.put("value", value);
            metadata.put("amount", Long.toString(slot.getAmount()));
            metadata.put("options", "item_id");
            metadata.put("action", "add|clear");
            metadata.put("index", Integer.toString(index));
            metadata.put("size", Integer.toString(slots.size()));
            metadata.put("menu", "filter");
            controls.add(new ControlDescriptor(prefix + "filter." + index,
                    "Filter " + index, ControlKind.TEXT_FIELD, FILTER_ACTIONS,
                    true, false, metadata));
        }
    }

    // ------------------------------------------------------------------ grid invoke

    private ControlResult invokeGrid(MachineContext context, BlockEntity blockEntity,
                                     String controlId, Map<String, Object> args) {
        if (!(blockEntity instanceof AbstractGridBlockEntity grid)) {
            return ControlResult.fail("RS_NOT_GRID",
                    "This block entity is not a Refined Storage grid");
        }
        if ((GRID_PREFIX + "active").equals(controlId)
                || (GRID_PREFIX + "resources").equals(controlId)
                || (GRID_PREFIX + "autocraftable").equals(controlId)) {
            return ControlResult.fail("READ_ONLY", "Network state is read-only");
        }
        if ((GRID_PREFIX + "craft").equals(controlId)) {
            return invokeCraft(context, grid, args);
        }

        AbstractGridContainerMenu menu = context.menu(AbstractGridContainerMenu.class);
        if (menu == null) {
            return ControlResult.fail("MENU_NOT_OPEN",
                    "Open the Refined Storage grid menu to change display settings");
        }
        String suffix = controlId.substring(GRID_PREFIX.length());
        switch (suffix) {
            case "sort_type" -> {
                GridSortingTypes value = parseSortingType(firstString(args,
                        "value", "text", "type", "sort"));
                if (value == null) {
                    return ControlResult.fail("BAD_VALUE", "Expected one of "
                            + optionNames(GridSortingTypes.values()));
                }
                menu.setSortingType(value);
                return ok(controlId, "sort_type", value.name(), "grid sort type");
            }
            case "sort_direction" -> {
                SortingDirection value = parseSortingDirection(firstString(args,
                        "value", "text", "direction"));
                if (value == null) {
                    return ControlResult.fail("BAD_VALUE", "Expected ASCENDING or DESCENDING");
                }
                menu.setSortingDirection(value);
                return ok(controlId, "sort_direction", value.name(), "grid sort direction");
            }
            case "view_type" -> {
                GridViewType value = parseViewType(firstString(args,
                        "value", "text", "view"));
                if (value == null) {
                    return ControlResult.fail("BAD_VALUE", "Expected one of "
                            + optionNames(GridViewType.values()));
                }
                menu.setViewType(value);
                return ok(controlId, "view_type", value.name(), "grid view");
            }
            case "synchronize" -> {
                boolean current = menu.getSynchronizer() != null
                        && menu.getSynchronizer() != NoopGridSynchronizer.INSTANCE;
                Boolean desired = desiredBoolean(args, current);
                if (desired == null) {
                    return ControlResult.fail("BAD_VALUE", "Expected true/false");
                }
                if (desired != current) {
                    menu.toggleSynchronizer();
                }
                return ok(controlId, "synchronize", Boolean.toString(desired),
                        "grid synchronisation");
            }
            case "resource_type" -> {
                String text = firstString(args, "value", "text", "type");
                Boolean wantItem = parseResourceType(text);
                ResourceType current = menu.getResourceType();
                boolean currentItem = current != ResourceTypes.FLUID;
                if (wantItem == null) {
                    return ControlResult.fail("BAD_VALUE", "Expected item or fluid");
                }
                if (wantItem != currentItem) {
                    menu.toggleResourceType();
                }
                return ok(controlId, "resource_type", wantItem ? "item" : "fluid",
                        "grid resource type");
            }
            default -> {
                return ControlResult.fail("UNKNOWN_CONTROL",
                        "Unknown Refined Storage grid control '" + controlId + "'");
            }
        }
    }

    private ControlResult invokeCraft(MachineContext context, Grid grid,
                                      Map<String, Object> args) {
        if (!grid.isGridActive()) {
            return ControlResult.fail("GRID_INACTIVE",
                    "Refined Storage grid is not active (network/energy missing)");
        }
        String text = firstString(args, "value", "text", "item", "id", "resource");
        int amount = intArgument(args, 1, "amount", "count");
        FilterItem parsed = parseItem(text, 1);
        if (parsed.error() != null) {
            return ControlResult.fail("BAD_VALUE", parsed.error());
        }
        long requested = Math.max(1L, amount);
        ServerLevel level = context.level(ServerLevel.class);
        ServerPlayer player = ServerGuard.actor(context, level);
        if (player == null) {
            return ControlResult.fail("NO_ACTOR", "AI player is not online");
        }
        PlatformResourceKey key = ItemResource.ofItemStack(parsed.stack());
        var task = grid.startTask(key, requested, new PlayerActor(player), true,
                CancellationToken.NONE);
        if (task == null || task.isEmpty()) {
            return ControlResult.fail("NOT_CRAFTABLE",
                    "Refined Storage could not start a task for "
                            + BuiltInRegistries.ITEM.getKey(parsed.stack().getItem()));
        }
        Map<String, Object> data = new LinkedHashMap<>();
        data.put("control", GRID_PREFIX + "craft");
        data.put("item", BuiltInRegistries.ITEM.getKey(parsed.stack().getItem()).toString());
        data.put("amount", requested);
        data.put("task", task.get().toString());
        return ControlResult.ok("craft task started for " + data.get("item") + " x" + requested,
                data);
    }

    // ------------------------------------------------------------------ storage invoke

    private ControlResult invokeStorage(MachineContext context, BlockEntity blockEntity,
                                        String controlId, Map<String, Object> args) {
        String suffix = controlId.substring(STORAGE_PREFIX.length());
        if ("stored".equals(suffix) || "capacity".equals(suffix)) {
            return ControlResult.fail("READ_ONLY", "Storage amounts are read-only");
        }
        StorageConfiguration config = configOf(blockEntity);
        if (config == null) {
            return ControlResult.fail("RS_NO_STORAGE_CONFIG",
                    "This block has no Refined Storage storage configuration");
        }
        switch (suffix) {
            case "insert_priority" -> {
                Integer value = intObject(args, "value", "text", "priority");
                if (value == null) {
                    return ControlResult.fail("BAD_VALUE", "Expected an integer priority");
                }
                config.setInsertPriority(value);
                markChanged(blockEntity);
                return ok(controlId, "insert_priority", Integer.toString(value),
                        "insert priority");
            }
            case "extract_priority" -> {
                Integer value = intObject(args, "value", "text", "priority");
                if (value == null) {
                    return ControlResult.fail("BAD_VALUE", "Expected an integer priority");
                }
                config.setExtractPriority(value);
                markChanged(blockEntity);
                return ok(controlId, "extract_priority", Integer.toString(value),
                        "extract priority");
            }
            case "access_mode" -> {
                AccessMode value = parseAccessMode(firstString(args, "value", "text", "mode"));
                if (value == null) {
                    return ControlResult.fail("BAD_VALUE", "Expected one of "
                            + optionNames(AccessMode.values()));
                }
                config.setAccessMode(value);
                markChanged(blockEntity);
                return ok(controlId, "access_mode", value.name(), "access mode");
            }
            case "filter_mode" -> {
                FilterMode value = parseFilterMode(firstString(args, "value", "text", "mode"));
                if (value == null) {
                    return ControlResult.fail("BAD_VALUE", "Expected ALLOW or BLOCK");
                }
                config.setFilterMode(value);
                markChanged(blockEntity);
                return ok(controlId, "filter_mode", value.name(), "filter mode");
            }
            case "void_excess" -> {
                Boolean desired = desiredBoolean(args, config.isVoidExcess());
                if (desired == null) {
                    return ControlResult.fail("BAD_VALUE", "Expected true/false");
                }
                config.setVoidExcess(desired);
                markChanged(blockEntity);
                return ok(controlId, "void_excess", Boolean.toString(desired), "void excess");
            }
            default -> {
                if (suffix.startsWith("filter.")) {
                    return invokeFilter(context, blockEntity, STORAGE_PREFIX, controlId, args);
                }
                return ControlResult.fail("UNKNOWN_CONTROL",
                        "Unknown Refined Storage storage control '" + controlId + "'");
            }
        }
    }

    // ------------------------------------------------------------------ filters

    private ControlResult invokeFilter(MachineContext context, BlockEntity blockEntity,
                                       String prefix, String controlId,
                                       Map<String, Object> args) {
        String suffix = controlId.substring(prefix.length());
        if (!suffix.startsWith("filter.")) {
            return ControlResult.fail("UNKNOWN_CONTROL",
                    "Unknown Refined Storage control '" + controlId + "'");
        }
        AbstractResourceContainerMenu menu = context.menu(AbstractResourceContainerMenu.class);
        if (menu == null) {
            return ControlResult.fail("MENU_NOT_OPEN",
                    "Open the matching Refined Storage menu to edit filters");
        }
        if (!menuMatches(blockEntity, menu)) {
            return ControlResult.fail("MENU_MISMATCH",
                    "The open Refined Storage menu does not belong to this block");
        }
        int index = parseIndex(suffix.substring("filter.".length()));
        List<ResourceSlot> slots = filterSlots(menu);
        if (index < 0 || index >= slots.size()) {
            return ControlResult.fail("NO_SUCH_FILTER",
                    "Filter slot " + index + " does not exist (size " + slots.size() + ")");
        }
        ResourceSlot slot = slots.get(index);
        String operation = firstString(args, "action", "operation", "op");
        String text = firstString(args, "value", "text", "item", "id", "filter");
        boolean clear = isClear(operation, text);
        if (clear) {
            slot.change(ItemStack.EMPTY, false);
            menu.broadcastChanges();
            Map<String, Object> data = new LinkedHashMap<>();
            data.put("control", controlId);
            data.put("index", index);
            data.put("value", "");
            return ControlResult.ok("filter " + index + " cleared", data);
        }
        FilterItem parsed = parseItem(text, 1);
        if (parsed.error() != null) {
            return ControlResult.fail("BAD_VALUE", parsed.error());
        }
        PlatformResourceKey key = ItemResource.ofItemStack(parsed.stack());
        if (!slot.isValid(key)) {
            return ControlResult.fail("BAD_VALUE",
                    "Filter slot " + index + " does not accept item filters");
        }
        slot.change(parsed.stack(), false);
        menu.broadcastChanges();
        Map<String, Object> data = new LinkedHashMap<>();
        data.put("control", controlId);
        data.put("index", index);
        data.put("value", BuiltInRegistries.ITEM.getKey(parsed.stack().getItem()).toString());
        return ControlResult.ok("filter " + index + " -> " + data.get("value"), data);
    }

    // ------------------------------------------------------------------ helpers

    /**
     * Filters are menu-backed; make sure the player's open menu is the one for this block
     * family before reading or writing {@link ResourceSlot}s.
     */
    private static boolean menuMatches(BlockEntity blockEntity, AbstractResourceContainerMenu menu) {
        if (blockEntity instanceof StorageBlockBlockEntity) {
            return menu instanceof StorageBlockContainerMenu;
        }
        if (blockEntity instanceof AbstractExternalStorageBlockEntity) {
            return menu instanceof ExternalStorageContainerMenu;
        }
        if (blockEntity instanceof AbstractImporterBlockEntity) {
            return menu instanceof ImporterContainerMenu;
        }
        if (blockEntity instanceof AbstractExporterBlockEntity) {
            return menu instanceof ExporterContainerMenu;
        }
        if (blockEntity instanceof InterfaceBlockEntity) {
            return menu instanceof InterfaceContainerMenu;
        }
        return false;
    }

    private static List<ResourceSlot> filterSlots(AbstractResourceContainerMenu menu) {
        List<ResourceSlot> filters = new ArrayList<>();
        for (ResourceSlot slot : menu.getResourceSlots()) {
            if (slot != null && slot.isFilter()) {
                filters.add(slot);
            }
        }
        return filters;
    }

    private static StorageConfiguration configOf(BlockEntity blockEntity) {
        if (!(blockEntity instanceof AbstractNetworkNodeContainerBlockEntity<?> nodeBlock)) {
            return null;
        }
        var provider = nodeBlock.getContainerProvider();
        if (provider == null) {
            return null;
        }
        for (InWorldNetworkNodeContainer container : provider.getContainers()) {
            NetworkNode node = container.getNode();
            if (node instanceof StorageNetworkNode storage) {
                return storage.getStorageConfiguration();
            }
            if (node instanceof ExternalStorageNetworkNode external) {
                return external.getStorageConfiguration();
            }
        }
        return null;
    }

    private static StorageNetworkNode storageNode(BlockEntity blockEntity) {
        if (!(blockEntity instanceof AbstractNetworkNodeContainerBlockEntity<?> nodeBlock)) {
            return null;
        }
        var provider = nodeBlock.getContainerProvider();
        if (provider == null) {
            return null;
        }
        for (InWorldNetworkNodeContainer container : provider.getContainers()) {
            if (container.getNode() instanceof StorageNetworkNode storage) {
                return storage;
            }
        }
        return null;
    }

    private static ExternalStorageNetworkNode externalNode(BlockEntity blockEntity) {
        if (!(blockEntity instanceof AbstractNetworkNodeContainerBlockEntity<?> nodeBlock)) {
            return null;
        }
        var provider = nodeBlock.getContainerProvider();
        if (provider == null) {
            return null;
        }
        for (InWorldNetworkNodeContainer container : provider.getContainers()) {
            if (container.getNode() instanceof ExternalStorageNetworkNode external) {
                return external;
            }
        }
        return null;
    }

    private static List<ResourceAmount> gridResources(AbstractGridBlockEntity grid) {
        try {
            List<TrackedResourceAmount> tracked = grid.getResources(Actor.class);
            List<ResourceAmount> result = new ArrayList<>();
            if (tracked != null) {
                for (TrackedResourceAmount amount : tracked) {
                    if (amount != null && amount.resourceAmount() != null) {
                        result.add(amount.resourceAmount());
                    }
                }
            }
            return result;
        } catch (RuntimeException ignored) {
            return List.of();
        }
    }

    private static String resourceId(PlatformResourceKey key) {
        if (key instanceof ItemResource item) {
            return BuiltInRegistries.ITEM.getKey(item.item()).toString();
        }
        if (key instanceof FluidResource fluid) {
            return BuiltInRegistries.FLUID.getKey(fluid.fluid()).toString();
        }
        return key.toString();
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

    private static GridSortingTypes parseSortingType(String text) {
        if (text == null) {
            return null;
        }
        String value = text.trim().toUpperCase(Locale.ROOT);
        try {
            return GridSortingTypes.valueOf(value);
        } catch (IllegalArgumentException ignored) {
            return null;
        }
    }

    private static SortingDirection parseSortingDirection(String text) {
        if (text == null) {
            return null;
        }
        String value = text.trim().toUpperCase(Locale.ROOT);
        try {
            return SortingDirection.valueOf(value);
        } catch (IllegalArgumentException ignored) {
            return null;
        }
    }

    private static GridViewType parseViewType(String text) {
        if (text == null) {
            return null;
        }
        String value = text.trim().toUpperCase(Locale.ROOT);
        try {
            return GridViewType.valueOf(value);
        } catch (IllegalArgumentException ignored) {
            return null;
        }
    }

    private static AccessMode parseAccessMode(String text) {
        if (text == null) {
            return null;
        }
        String value = text.trim().toUpperCase(Locale.ROOT);
        try {
            return AccessMode.valueOf(value);
        } catch (IllegalArgumentException ignored) {
            return null;
        }
    }

    private static FilterMode parseFilterMode(String text) {
        if (text == null) {
            return null;
        }
        String value = text.trim().toUpperCase(Locale.ROOT);
        try {
            return FilterMode.valueOf(value);
        } catch (IllegalArgumentException ignored) {
            return null;
        }
    }

    private static Boolean parseResourceType(String text) {
        if (text == null) {
            return null;
        }
        String value = text.trim().toLowerCase(Locale.ROOT);
        if ("item".equals(value) || "items".equals(value)) {
            return Boolean.TRUE;
        }
        if ("fluid".equals(value) || "fluids".equals(value)) {
            return Boolean.FALSE;
        }
        return null;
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

    private static int intArgument(Map<String, Object> args, int fallback, String... keys) {
        Integer value = intObject(args, keys);
        return value == null ? fallback : value;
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
