package com.tandem.compat.rftoolsstorage.neoforge.mc1_21_1;

import com.tandem.api.ControlAction;
import com.tandem.api.ControlDescriptor;
import com.tandem.api.ControlKind;
import com.tandem.api.ControlResult;
import com.tandem.api.MachineContext;
import com.tandem.api.MachineControlProvider;
import mcjty.lib.tileentity.GenericEnergyStorage;
import mcjty.lib.tileentity.GenericTileEntity;
import mcjty.lib.varia.RedstoneMode;
import mcjty.rftoolsstorage.modules.modularstorage.blocks.ModularStorageTileEntity;
import mcjty.rftoolsstorage.modules.scanner.blocks.StorageScannerTileEntity;
import mcjty.rftoolsstorage.modules.scanner.tools.SortingMode;
import mcjty.rftoolsstorage.storage.StorageInfo;
import net.minecraft.core.BlockPos;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;

/**
 * Tandem controls for RFTools Storage (6.0.x, NeoForge 1.21.1).
 *
 * <p>Two machine families are covered through their public block-entity API:
 * {@link StorageScannerTileEntity} (radius, wide view, export-to-current, sorting, routing of
 * every discovered inventory) and {@link ModularStorageTileEntity} (lock, group mode, name
 * filter, sort/view mode, storage size). Both inherit the public McJty
 * {@link GenericTileEntity} redstone mode. No GUI packet is forged and no NBT is written.</p>
 *
 * <p>The scanner's per-inventory access flags ({@code InventoryAccessSettings}) have no public
 * getter in 6.0.x, so only the public routing toggle is exposed; filter flags are reported as
 * unavailable instead of being guessed.</p>
 */
final class RFToolsStorageControlProvider implements MachineControlProvider {
    private static final String PREFIX = "rftoolsstorage.";
    private static final String SCANNER = PREFIX + "scanner.";
    private static final String MODULAR = PREFIX + "modular.";
    private static final String REDSTONE = PREFIX + "redstone";

    private static final Set<ControlAction> SET_ACTIONS =
            Set.of(ControlAction.SET_VALUE, ControlAction.SELECT);
    private static final Set<ControlAction> TOGGLE_ACTIONS =
            Set.of(ControlAction.CLICK, ControlAction.SET_VALUE, ControlAction.SELECT);
    private static final Set<ControlAction> TEXT_ACTIONS = Set.of(ControlAction.SET_VALUE);

    private static final int MIN_RADIUS = 0;
    private static final int MAX_RADIUS = 20;

    private final String providerId;
    private final String targetModId;
    private final String adapterVersion;
    private final String compiledApiVersion;

    RFToolsStorageControlProvider(String providerId, String targetModId, String adapterVersion,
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
        return context.blockEntity(StorageScannerTileEntity.class) != null
                || context.blockEntity(ModularStorageTileEntity.class) != null;
    }

    @Override
    public List<ControlDescriptor> describe(MachineContext context) {
        if (context == null) {
            return List.of();
        }
        List<ControlDescriptor> controls = new ArrayList<>();
        StorageScannerTileEntity scanner = context.blockEntity(StorageScannerTileEntity.class);
        if (scanner != null) {
            controls.addAll(describeScanner(scanner));
        }
        ModularStorageTileEntity modular = context.blockEntity(ModularStorageTileEntity.class);
        if (modular != null) {
            controls.addAll(describeModular(modular));
        }
        GenericTileEntity tile = scanner != null ? scanner : modular;
        if (tile != null) {
            controls.add(redstoneControl(tile));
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
            if (REDSTONE.equals(controlId)) {
                GenericTileEntity tile = context.blockEntity(StorageScannerTileEntity.class);
                if (tile == null) {
                    tile = context.blockEntity(ModularStorageTileEntity.class);
                }
                return invokeRedstone(tile, args);
            }
            if (controlId.startsWith(SCANNER)) {
                StorageScannerTileEntity scanner = context.blockEntity(StorageScannerTileEntity.class);
                return scanner == null
                        ? ControlResult.fail("RFTOOLSSTORAGE_NOT_SCANNER",
                                "Block entity is not a storage scanner")
                        : invokeScanner(scanner, controlId, args);
            }
            if (controlId.startsWith(MODULAR)) {
                ModularStorageTileEntity modular =
                        context.blockEntity(ModularStorageTileEntity.class);
                return modular == null
                        ? ControlResult.fail("RFTOOLSSTORAGE_NOT_MODULAR",
                                "Block entity is not a modular storage")
                        : invokeModular(modular, controlId, args);
            }
        } catch (RuntimeException error) {
            return ControlResult.fail("RFTOOLSSTORAGE_ERROR",
                    error.getClass().getSimpleName()
                            + (error.getMessage() == null ? "" : ": " + error.getMessage()));
        }
        return ControlResult.fail("UNKNOWN_CONTROL",
                "Unknown RFTools Storage control '" + controlId + "'");
    }

    private List<ControlDescriptor> describeScanner(StorageScannerTileEntity scanner) {
        List<ControlDescriptor> controls = new ArrayList<>();
        List<BlockPos> inventories = scannerPositions(scanner);
        Map<String, String> status = new LinkedHashMap<>();
        status.put("radius", Integer.toString(scanner.getRadius()));
        status.put("wide_view", Boolean.toString(scanner.isOpenWideView()));
        status.put("export_current", Boolean.toString(scanner.isExportToCurrent()));
        status.put("sort", sortName(scanner.getSortMode()));
        status.put("inventories", Integer.toString(inventories.size()));
        GenericEnergyStorage energy = scanner.getEnergyStorage();
        status.put("energy", Long.toString(energy == null ? 0L : energy.getEnergy()));
        status.put("energy_capacity", Long.toString(energy == null ? 0L : energy.getCapacity()));
        controls.add(new ControlDescriptor(SCANNER + "status", "Scanner status",
                ControlKind.INDICATOR, Set.of(), true, false, status));

        Map<String, String> radius = new LinkedHashMap<>();
        radius.put("value", Integer.toString(scanner.getRadius()));
        radius.put("min", Integer.toString(MIN_RADIUS));
        radius.put("max", Integer.toString(MAX_RADIUS));
        radius.put("unit", "blocks");
        controls.add(new ControlDescriptor(SCANNER + "radius", "Scanner radius",
                ControlKind.SLIDER, SET_ACTIONS, true, false, radius));

        controls.add(toggleControl(SCANNER + "wide_view", "Wide view",
                scanner.isOpenWideView()));
        controls.add(toggleControl(SCANNER + "export_current", "Export to current inventory",
                scanner.isExportToCurrent()));

        Map<String, String> sort = new LinkedHashMap<>();
        sort.put("value", sortName(scanner.getSortMode()));
        sort.put("options", sortOptions());
        controls.add(new ControlDescriptor(SCANNER + "sort", "Scanner sorting",
                ControlKind.DROPDOWN, SET_ACTIONS, true, false, sort));

        Map<String, String> energyMeta = new LinkedHashMap<>();
        energyMeta.put("value", Long.toString(energy == null ? 0L : energy.getEnergy()));
        energyMeta.put("capacity", Long.toString(energy == null ? 0L : energy.getCapacity()));
        energyMeta.put("unit", "FE");
        controls.add(new ControlDescriptor(SCANNER + "energy", "Scanner energy",
                ControlKind.INDICATOR, Set.of(), energy != null, false, energyMeta));

        for (int i = 0; i < inventories.size(); i++) {
            BlockPos pos = inventories.get(i);
            Map<String, String> metadata = new LinkedHashMap<>();
            metadata.put("x", Integer.toString(pos.getX()));
            metadata.put("y", Integer.toString(pos.getY()));
            metadata.put("z", Integer.toString(pos.getZ()));
            metadata.put("routable", Boolean.toString(scanner.isRoutable(pos)));
            metadata.put("index", Integer.toString(i));
            controls.add(new ControlDescriptor(SCANNER + "inventory." + i,
                    "Inventory " + i, ControlKind.INDICATOR, Set.of(), true, false, metadata));
            controls.add(toggleControl(SCANNER + "inventory." + i + ".routable",
                    "Route inventory " + i, scanner.isRoutable(pos)));
        }
        return controls;
    }

    private List<ControlDescriptor> describeModular(ModularStorageTileEntity modular) {
        List<ControlDescriptor> controls = new ArrayList<>();
        StorageInfo info = modular.getStorageInfo();
        Map<String, String> status = new LinkedHashMap<>();
        status.put("locked", Boolean.toString(modular.isLocked()));
        status.put("group", Boolean.toString(modular.isGroupMode()));
        status.put("sort", nullToEmpty(modular.getSortMode()));
        status.put("view", nullToEmpty(modular.getViewMode()));
        status.put("filter", nullToEmpty(modular.getFilter()));
        status.put("stacks", Integer.toString(modular.getNumStacks()));
        status.put("max_size", Integer.toString(modular.getMaxSize()));
        status.put("version", Integer.toString(modular.getVersion()));
        status.put("storage", info == null || info.isEmpty() ? "none" : info.uuid().toString());
        controls.add(new ControlDescriptor(MODULAR + "status", "Modular storage status",
                ControlKind.INDICATOR, Set.of(), true, false, status));

        controls.add(toggleControl(MODULAR + "locked", "Storage locked", modular.isLocked()));
        controls.add(toggleControl(MODULAR + "group", "Group equal stacks",
                modular.isGroupMode()));

        Map<String, String> filter = new LinkedHashMap<>();
        filter.put("value", nullToEmpty(modular.getFilter()));
        filter.put("accepts", "name filter, empty to clear");
        controls.add(new ControlDescriptor(MODULAR + "filter", "Name filter",
                ControlKind.TEXT_FIELD, TEXT_ACTIONS, true, false, filter));

        Map<String, String> sort = new LinkedHashMap<>();
        sort.put("value", nullToEmpty(modular.getSortMode()));
        sort.put("accepts", "type-module sorter name (Amount/Name/Mod/...)");
        controls.add(new ControlDescriptor(MODULAR + "sort", "Sort mode",
                ControlKind.TEXT_FIELD, TEXT_ACTIONS, true, false, sort));

        Map<String, String> view = new LinkedHashMap<>();
        view.put("value", nullToEmpty(modular.getViewMode()));
        view.put("options", "list,columns,icons");
        controls.add(new ControlDescriptor(MODULAR + "view", "View mode",
                ControlKind.DROPDOWN, SET_ACTIONS, true, false, view));

        Map<String, String> stacks = new LinkedHashMap<>();
        stacks.put("value", Integer.toString(modular.getNumStacks()));
        stacks.put("capacity", Integer.toString(modular.getMaxSize()));
        controls.add(new ControlDescriptor(MODULAR + "stacks", "Stored stacks",
                ControlKind.INDICATOR, Set.of(), true, false, stacks));
        return controls;
    }

    private static ControlDescriptor toggleControl(String id, String label, boolean value) {
        Map<String, String> metadata = new LinkedHashMap<>();
        metadata.put("value", Boolean.toString(value));
        metadata.put("options", "true,false");
        return new ControlDescriptor(id, label, ControlKind.TOGGLE, TOGGLE_ACTIONS, true, false,
                metadata);
    }

    private static ControlDescriptor redstoneControl(GenericTileEntity tile) {
        Map<String, String> metadata = new LinkedHashMap<>();
        RedstoneMode mode = tile.getRSMode();
        metadata.put("value", redstoneName(mode));
        metadata.put("options", "ignored,off_required,on_required");
        return new ControlDescriptor(REDSTONE, "Redstone mode", ControlKind.DROPDOWN,
                SET_ACTIONS, true, false, metadata);
    }

    private ControlResult invokeRedstone(GenericTileEntity tile, Map<String, Object> args) {
        if (tile == null) {
            return ControlResult.fail("RFTOOLSSTORAGE_NOT_MACHINE",
                    "Block entity is not an RFTools Storage machine");
        }
        String text = firstString(args, "value", "text", "mode");
        RedstoneMode desired = parseRedstoneMode(text);
        if (desired == null) {
            return ControlResult.fail("BAD_VALUE", "Expected ignored/off_required/on_required");
        }
        tile.setRSMode(desired);
        tile.markDirtyClient();
        Map<String, Object> data = new LinkedHashMap<>();
        data.put("control", REDSTONE);
        data.put("value", redstoneName(desired));
        return ControlResult.ok("redstone -> " + redstoneName(desired), data);
    }

    private ControlResult invokeScanner(StorageScannerTileEntity scanner, String controlId,
                                        Map<String, Object> args) {
        String field = controlId.substring(SCANNER.length());
        if ("status".equals(field) || "energy".equals(field)) {
            return ControlResult.fail("READ_ONLY", "Control '" + controlId + "' is read-only");
        }
        switch (field) {
            case "radius" -> {
                Integer value = intArg(args);
                if (value == null) {
                    return ControlResult.fail("BAD_VALUE", "Expected an integer radius");
                }
                int clamped = Math.max(MIN_RADIUS, Math.min(MAX_RADIUS, value));
                scanner.setRadius(clamped);
                Map<String, Object> data = new LinkedHashMap<>();
                data.put("control", controlId);
                data.put("value", clamped);
                return ControlResult.ok("scanner radius -> " + clamped, data);
            }
            case "wide_view" -> {
                Boolean desired = desiredBoolean(args, scanner.isOpenWideView());
                if (desired == null) {
                    return ControlResult.fail("BAD_VALUE", "Expected true/false");
                }
                scanner.setOpenWideView(desired);
                return ok(controlId, "wide view", desired);
            }
            case "export_current" -> {
                Boolean desired = desiredBoolean(args, scanner.isExportToCurrent());
                if (desired == null) {
                    return ControlResult.fail("BAD_VALUE", "Expected true/false");
                }
                scanner.setExportToCurrent(desired);
                return ok(controlId, "export to current", desired);
            }
            case "sort" -> {
                String text = firstString(args, "value", "text", "mode");
                SortingMode desired = parseSortingMode(text);
                if (desired == null) {
                    return ControlResult.fail("BAD_VALUE", "Unknown sorting mode '" + text + "'");
                }
                scanner.setSortMode(desired);
                Map<String, Object> data = new LinkedHashMap<>();
                data.put("control", controlId);
                data.put("value", sortName(desired));
                return ControlResult.ok("scanner sort -> " + sortName(desired), data);
            }
            default -> {
                // fall through to inventory controls below
            }
        }
        if (field.startsWith("inventory.")) {
            String remainder = field.substring("inventory.".length());
            boolean routable = remainder.endsWith(".routable");
            String indexPart = routable
                    ? remainder.substring(0, remainder.length() - ".routable".length())
                    : remainder;
            int index;
            try {
                index = Integer.parseInt(indexPart);
            } catch (NumberFormatException error) {
                return ControlResult.fail("UNKNOWN_CONTROL", "Malformed inventory index");
            }
            List<BlockPos> inventories = scannerPositions(scanner);
            if (index < 0 || index >= inventories.size()) {
                return ControlResult.fail("OUT_OF_RANGE",
                        "Inventory " + index + " is outside 0.." + (inventories.size() - 1));
            }
            if (!routable) {
                return ControlResult.fail("READ_ONLY", "Control '" + controlId + "' is read-only");
            }
            BlockPos pos = inventories.get(index);
            scanner.toggleRoutable(pos);
            Map<String, Object> data = new LinkedHashMap<>();
            data.put("control", controlId);
            data.put("index", index);
            data.put("routable", scanner.isRoutable(pos));
            return ControlResult.ok("inventory " + index + " routable -> "
                    + scanner.isRoutable(pos), data);
        }
        return ControlResult.fail("UNKNOWN_CONTROL",
                "Unknown scanner control '" + controlId + "'");
    }

    private ControlResult invokeModular(ModularStorageTileEntity modular, String controlId,
                                        Map<String, Object> args) {
        String field = controlId.substring(MODULAR.length());
        if ("status".equals(field) || "stacks".equals(field)) {
            return ControlResult.fail("READ_ONLY", "Control '" + controlId + "' is read-only");
        }
        switch (field) {
            case "locked" -> {
                Boolean desired = desiredBoolean(args, modular.isLocked());
                if (desired == null) {
                    return ControlResult.fail("BAD_VALUE", "Expected true/false");
                }
                modular.setLocked(desired);
                return ok(controlId, "locked", desired);
            }
            case "group" -> {
                Boolean desired = desiredBoolean(args, modular.isGroupMode());
                if (desired == null) {
                    return ControlResult.fail("BAD_VALUE", "Expected true/false");
                }
                modular.setGroupMode(desired);
                modular.markDirtyClient();
                return ok(controlId, "group mode", desired);
            }
            case "filter" -> {
                String text = firstString(args, "value", "text", "filter");
                if (text == null) {
                    return ControlResult.fail("BAD_VALUE", "A filter string is required");
                }
                modular.setFilter(text.trim());
                modular.markDirtyClient();
                Map<String, Object> data = new LinkedHashMap<>();
                data.put("control", controlId);
                data.put("value", text.trim());
                return ControlResult.ok("name filter updated", data);
            }
            case "sort" -> {
                String text = firstString(args, "value", "text", "mode");
                if (text == null || text.isBlank()) {
                    return ControlResult.fail("BAD_VALUE", "A sort mode is required");
                }
                modular.setSortMode(text.trim());
                modular.markDirtyClient();
                Map<String, Object> data = new LinkedHashMap<>();
                data.put("control", controlId);
                data.put("value", text.trim());
                return ControlResult.ok("sort mode -> " + text.trim(), data);
            }
            case "view" -> {
                String text = firstString(args, "value", "text", "mode");
                if (text == null) {
                    return ControlResult.fail("BAD_VALUE", "Expected list/columns/icons");
                }
                String value = text.trim().toLowerCase(Locale.ROOT);
                if (!value.equals("list") && !value.equals("columns") && !value.equals("icons")) {
                    return ControlResult.fail("BAD_VALUE", "Expected list/columns/icons");
                }
                modular.setViewMode(value);
                modular.markDirtyClient();
                Map<String, Object> data = new LinkedHashMap<>();
                data.put("control", controlId);
                data.put("value", value);
                return ControlResult.ok("view mode -> " + value, data);
            }
            default -> {
                return ControlResult.fail("UNKNOWN_CONTROL",
                        "Unknown modular storage control '" + controlId + "'");
            }
        }
    }

    private static ControlResult ok(String controlId, String label, boolean value) {
        Map<String, Object> data = new LinkedHashMap<>();
        data.put("control", controlId);
        data.put("value", value);
        return ControlResult.ok(label + " -> " + value, data);
    }

    private static List<BlockPos> scannerPositions(StorageScannerTileEntity scanner) {
        List<BlockPos> positions = new ArrayList<>();
        scanner.getAllInventories().forEach(positions::add);
        positions.sort(Comparator.<BlockPos>comparingInt(BlockPos::getX)
                .thenComparingInt(BlockPos::getY)
                .thenComparingInt(BlockPos::getZ));
        return positions;
    }

    private static SortingMode parseSortingMode(String text) {
        if (text == null) {
            return null;
        }
        String wanted = text.trim();
        for (SortingMode mode : SortingMode.values()) {
            if (mode.name().equalsIgnoreCase(wanted)
                    || mode.getSerializedName().equalsIgnoreCase(wanted)
                    || sortName(mode).equalsIgnoreCase(wanted)) {
                return mode;
            }
        }
        return null;
    }

    private static String sortName(SortingMode mode) {
        return mode == null ? "amount_ascending" : mode.name().toLowerCase(Locale.ROOT);
    }

    private static String sortOptions() {
        List<String> names = new ArrayList<>();
        for (SortingMode mode : SortingMode.values()) {
            names.add(sortName(mode));
        }
        return String.join(",", names);
    }

    private static RedstoneMode parseRedstoneMode(String text) {
        if (text == null) {
            return null;
        }
        String wanted = text.trim();
        for (RedstoneMode mode : RedstoneMode.values()) {
            if (mode.name().equalsIgnoreCase(wanted)
                    || mode.getSerializedName().equalsIgnoreCase(wanted)
                    || redstoneName(mode).equalsIgnoreCase(wanted)) {
                return mode;
            }
        }
        return null;
    }

    private static String redstoneName(RedstoneMode mode) {
        if (mode == null) {
            return "ignored";
        }
        return switch (mode) {
            case REDSTONE_IGNORED -> "ignored";
            case REDSTONE_OFFREQUIRED -> "off_required";
            case REDSTONE_ONREQUIRED -> "on_required";
        };
    }

    private static Integer intArg(Map<String, Object> args) {
        for (String key : List.of("value", "radius", "number")) {
            Object raw = args.get(key);
            if (raw instanceof Number number) {
                return number.intValue();
            }
            if (raw != null) {
                try {
                    return (int) Math.round(Double.parseDouble(String.valueOf(raw).trim()));
                } catch (NumberFormatException ignored) {
                    // try the next key
                }
            }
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

    private static String nullToEmpty(String value) {
        return value == null ? "" : value;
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
        if ("true".equals(text) || "on".equals(text) || "yes".equals(text) || "1".equals(text)
                || "enable".equals(text) || "enabled".equals(text)) {
            return true;
        }
        if ("false".equals(text) || "off".equals(text) || "no".equals(text) || "0".equals(text)
                || "disable".equals(text) || "disabled".equals(text)) {
            return false;
        }
        return null;
    }
}
