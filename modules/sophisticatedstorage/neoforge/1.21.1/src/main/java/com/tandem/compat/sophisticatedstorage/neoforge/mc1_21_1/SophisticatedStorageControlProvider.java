package com.tandem.compat.sophisticatedstorage.neoforge.mc1_21_1;

import com.tandem.api.ControlAction;
import com.tandem.api.ControlDescriptor;
import com.tandem.api.ControlKind;
import com.tandem.api.ControlResult;
import com.tandem.api.MachineContext;
import com.tandem.api.MachineControlProvider;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.p3pp3rf1y.sophisticatedcore.api.IStorageWrapper;
import net.p3pp3rf1y.sophisticatedcore.upgrades.FilterLogic;
import net.p3pp3rf1y.sophisticatedcore.upgrades.IContentsFilteredUpgrade;
import net.p3pp3rf1y.sophisticatedcore.upgrades.IUpgradeWrapper;
import net.p3pp3rf1y.sophisticatedcore.upgrades.UpgradeHandler;
import net.p3pp3rf1y.sophisticatedstorage.block.ControllerBlockEntity;
import net.p3pp3rf1y.sophisticatedstorage.block.ILockable;
import net.p3pp3rf1y.sophisticatedstorage.block.StorageBlockEntity;
import net.p3pp3rf1y.sophisticatedstorage.upgrades.hopper.HopperUpgradeWrapper;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;

/**
 * Tandem controls for Sophisticated Storage (1.5.x, NeoForge 1.21.1).
 *
 * <p>The adapter works on the public server-side storage API only:</p>
 * <ul>
 *   <li>{@link StorageBlockEntity#getStorageWrapper()} &mdash; upgrade slots and filterable
 *       upgrade settings;</li>
 *   <li>{@link ILockable} &mdash; the storage lock (chest/barrel/shulker and controller);</li>
 *   <li>{@link ControllerBlockEntity} &mdash; link/storage counts;</li>
 *   <li>{@link HopperUpgradeWrapper} &mdash; per-side pull/push settings and input/output
 *       filters.</li>
 * </ul>
 *
 * <p>The intent is named by control id, not by GUI pixels:</p>
 * <ul>
 *   <li>{@code sophisticatedstorage.lock} &mdash; storage/controller contents lock;</li>
 *   <li>{@code sophisticatedstorage.controller.storages} &mdash; read-only controller summary;</li>
 *   <li>{@code sophisticatedstorage.controller.linked} &mdash; read-only linked-block count;</li>
 *   <li>{@code sophisticatedstorage.controller.slots} &mdash; read-only controller slot total;</li>
 *   <li>{@code sophisticatedstorage.controller.storage.<n>} &mdash; read-only per-storage
 *       position/slot summary;</li>
 *   <li>{@code sophisticatedstorage.upgrade.<slot>.enabled} &mdash; upgrade toggle;</li>
 *   <li>{@code sophisticatedstorage.upgrade.<slot>.filter.<n>} &mdash; contents filter slot;</li>
 *   <li>{@code sophisticatedstorage.hopper.<slot>.pull.<side>} /
 *       {@code ...push.<side>} &mdash; per-side hopper input/output;</li>
 *   <li>{@code sophisticatedstorage.hopper.<slot>.input_filter.<n>} /
 *       {@code ...output_filter.<n>} &mdash; hopper-side filters.</li>
 * </ul>
 *
 * <p>Sophisticated Storage 1.5.16 exposes no public priority setting for storage blocks or the
 * controller, so this adapter deliberately exposes no synthetic priority control. No NBT is
 * written, no packet is forged and no {@code Screen} is clicked.</p>
 */
final class SophisticatedStorageControlProvider implements MachineControlProvider {
    private static final String PREFIX = "sophisticatedstorage.";
    private static final String LOCK = PREFIX + "lock";
    private static final String CONTROLLER_PREFIX = PREFIX + "controller.";
    private static final String UPGRADE_PREFIX = PREFIX + "upgrade.";
    private static final String HOPPER_PREFIX = PREFIX + "hopper.";

    private static final Set<ControlAction> TOGGLE_ACTIONS =
            Set.of(ControlAction.CLICK, ControlAction.SET_VALUE, ControlAction.SELECT);
    private static final Set<ControlAction> FILTER_ACTIONS =
            Set.of(ControlAction.SET_VALUE, ControlAction.SUBMIT, ControlAction.CUSTOM);

    private final String providerId;
    private final String targetModId;
    private final String adapterVersion;
    private final String compiledApiVersion;

    SophisticatedStorageControlProvider(String providerId, String targetModId,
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
        BlockEntity blockEntity = context.blockEntity(BlockEntity.class);
        return blockEntity instanceof StorageBlockEntity
                || blockEntity instanceof ControllerBlockEntity;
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
        IStorageWrapper wrapper = wrapper(blockEntity);
        if (wrapper != null) {
            addUpgradeControls(controls, wrapper);
        }
        if (blockEntity instanceof ControllerBlockEntity controller) {
            addControllerControls(controls, controller);
        }
        if (blockEntity instanceof ILockable lockable) {
            controls.add(lockControl(lockable));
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
            return ControlResult.fail("SS_NO_BLOCK_ENTITY",
                    "Block entity is not a Sophisticated Storage block");
        }
        Map<String, Object> args = arguments == null ? Map.of() : arguments;
        try {
            if (LOCK.equals(controlId)) {
                return invokeLock(blockEntity, args);
            }
            if (controlId.startsWith(CONTROLLER_PREFIX)) {
                return ControlResult.fail("READ_ONLY",
                        "Controller storage/link counts are read-only");
            }
            if (controlId.startsWith(UPGRADE_PREFIX)) {
                return invokeUpgrade(blockEntity, controlId, args);
            }
            if (controlId.startsWith(HOPPER_PREFIX)) {
                return invokeHopper(blockEntity, controlId, args);
            }
        } catch (RuntimeException error) {
            return ControlResult.fail("SS_ERROR", describeError(error));
        }
        return ControlResult.fail("UNKNOWN_CONTROL",
                "Unknown Sophisticated Storage control '" + controlId + "'");
    }

    // ------------------------------------------------------------------ describe

    private static void addUpgradeControls(List<ControlDescriptor> controls,
                                           IStorageWrapper wrapper) {
        UpgradeHandler handler = wrapper.getUpgradeHandler();
        if (handler == null) {
            return;
        }
        Map<Integer, IUpgradeWrapper> wrappers = handler.getSlotWrappers();
        if (wrappers == null || wrappers.isEmpty()) {
            return;
        }
        List<Integer> slots = new ArrayList<>(wrappers.keySet());
        slots.sort(Integer::compareTo);
        for (Integer slot : slots) {
            IUpgradeWrapper upgrade = wrappers.get(slot);
            if (upgrade == null) {
                continue;
            }
            ItemStack stack = upgrade.getUpgradeStack();
            if (stack == null || stack.isEmpty()) {
                continue;
            }
            String itemId = BuiltInRegistries.ITEM.getKey(stack.getItem()).toString();
            if (upgrade.canBeDisabled()) {
                controls.add(upgradeEnabledControl(slot, upgrade, itemId));
            }
            if (upgrade instanceof IContentsFilteredUpgrade filtered) {
                FilterLogic logic = filtered.getFilterLogic();
                if (logic != null) {
                    addFilterControls(controls, UPGRADE_PREFIX + slot + ".filter.", logic,
                            "upgrade", slot, itemId);
                }
            }
            if (upgrade instanceof HopperUpgradeWrapper hopper) {
                addHopperControls(controls, slot, hopper, itemId);
            }
        }
    }

    private static void addHopperControls(List<ControlDescriptor> controls, int slot,
                                          HopperUpgradeWrapper hopper, String itemId) {
        for (Direction side : Direction.values()) {
            String sideName = side.getName();
            Map<String, String> pullMetadata = new LinkedHashMap<>();
            pullMetadata.put("value", Boolean.toString(hopper.isPullingFrom(side)));
            pullMetadata.put("options", "true,false");
            pullMetadata.put("side", sideName);
            pullMetadata.put("slot", Integer.toString(slot));
            pullMetadata.put("upgrade", itemId);
            controls.add(new ControlDescriptor(HOPPER_PREFIX + slot + ".pull." + sideName,
                    "Hopper " + slot + " pull from " + sideName, ControlKind.TOGGLE,
                    TOGGLE_ACTIONS, true, false, pullMetadata));

            Map<String, String> pushMetadata = new LinkedHashMap<>();
            pushMetadata.put("value", Boolean.toString(hopper.isPushingTo(side)));
            pushMetadata.put("options", "true,false");
            pushMetadata.put("side", sideName);
            pushMetadata.put("slot", Integer.toString(slot));
            pushMetadata.put("upgrade", itemId);
            controls.add(new ControlDescriptor(HOPPER_PREFIX + slot + ".push." + sideName,
                    "Hopper " + slot + " push to " + sideName, ControlKind.TOGGLE,
                    TOGGLE_ACTIONS, true, false, pushMetadata));
        }
        addFilterControls(controls, HOPPER_PREFIX + slot + ".input_filter.",
                hopper.getInputFilterLogic(), "hopper_input", slot, itemId);
        addFilterControls(controls, HOPPER_PREFIX + slot + ".output_filter.",
                hopper.getOutputFilterLogic(), "hopper_output", slot, itemId);
    }

    private static void addFilterControls(List<ControlDescriptor> controls, String prefix,
                                          FilterLogic logic, String source, int slot,
                                          String upgradeId) {
        if (logic == null) {
            return;
        }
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
            metadata.put("source", source);
            metadata.put("slot", Integer.toString(slot));
            metadata.put("upgrade", upgradeId);
            String label = switch (source) {
                case "hopper_input" -> "Input filter " + index;
                case "hopper_output" -> "Output filter " + index;
                default -> "Upgrade filter " + index;
            };
            controls.add(new ControlDescriptor(prefix + index, label,
                    ControlKind.TEXT_FIELD, FILTER_ACTIONS, true, false, metadata));
        }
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

    private static ControlDescriptor lockControl(ILockable lockable) {
        Map<String, String> metadata = new LinkedHashMap<>();
        metadata.put("value", Boolean.toString(lockable.isLocked()));
        metadata.put("options", "true,false");
        return new ControlDescriptor(LOCK, "Lock contents", ControlKind.TOGGLE,
                TOGGLE_ACTIONS, true, false, metadata);
    }

    private static void addControllerControls(List<ControlDescriptor> controls,
                                              ControllerBlockEntity controller) {
        List<BlockPos> storages = controller.getStoragePositions();
        int storageCount = storages == null ? 0 : storages.size();
        Map<String, String> storageMetadata = new LinkedHashMap<>();
        storageMetadata.put("value", Integer.toString(storageCount));
        storageMetadata.put("scope", "global");
        storageMetadata.put("positions", joinPositions(storages));
        controls.add(new ControlDescriptor(CONTROLLER_PREFIX + "storages",
                "Connected storages", ControlKind.INDICATOR, Set.of(),
                true, false, storageMetadata));

        Set<BlockPos> linked = controller.getLinkedBlocks();
        int linkedCount = linked == null ? 0 : linked.size();
        Map<String, String> linkedMetadata = new LinkedHashMap<>();
        linkedMetadata.put("value", Integer.toString(linkedCount));
        linkedMetadata.put("scope", "global");
        linkedMetadata.put("positions", joinPositions(linked == null ? List.of()
                : new ArrayList<>(linked)));
        controls.add(new ControlDescriptor(CONTROLLER_PREFIX + "linked",
                "Linked blocks", ControlKind.INDICATOR, Set.of(),
                true, false, linkedMetadata));

        Map<String, String> slotsMetadata = new LinkedHashMap<>();
        int totalSlots;
        try {
            totalSlots = controller.getSlots();
        } catch (RuntimeException error) {
            totalSlots = -1;
            slotsMetadata.put("reason", "controller slots unavailable: "
                    + error.getClass().getSimpleName());
        }
        slotsMetadata.put("value", Integer.toString(totalSlots));
        slotsMetadata.put("scope", "global");
        controls.add(new ControlDescriptor(CONTROLLER_PREFIX + "slots",
                "Controller storage slots", ControlKind.INDICATOR, Set.of(),
                true, false, slotsMetadata));

        if (storages == null) {
            return;
        }
        for (int index = 0; index < storages.size(); index++) {
            BlockPos position = storages.get(index);
            if (position == null) {
                continue;
            }
            Map<String, String> metadata = new LinkedHashMap<>();
            metadata.put("value", position.getX() + "," + position.getY() + "," + position.getZ());
            metadata.put("index", Integer.toString(index));
            metadata.put("pos", position.getX() + "," + position.getY() + "," + position.getZ());
            try {
                metadata.put("slots", Integer.toString(controller.getSlots(index)));
            } catch (RuntimeException ignored) {
                // A storage that is still loading has no index yet; the position is still useful.
            }
            controls.add(new ControlDescriptor(CONTROLLER_PREFIX + "storage." + index,
                    "Storage " + index, ControlKind.INDICATOR, Set.of(),
                    true, false, metadata));
        }
    }

    private static String joinPositions(List<BlockPos> positions) {
        if (positions == null || positions.isEmpty()) {
            return "";
        }
        StringBuilder joined = new StringBuilder();
        int limit = Math.min(positions.size(), 32);
        for (int i = 0; i < limit; i++) {
            BlockPos pos = positions.get(i);
            if (pos == null) {
                continue;
            }
            if (joined.length() > 0) {
                joined.append(';');
            }
            joined.append(pos.getX()).append(',').append(pos.getY()).append(',').append(pos.getZ());
        }
        if (positions.size() > limit) {
            joined.append(";...");
        }
        return joined.toString();
    }

    // ------------------------------------------------------------------ invoke

    private static ControlResult invokeLock(BlockEntity blockEntity, Map<String, Object> args) {
        if (!(blockEntity instanceof ILockable lockable)) {
            return ControlResult.fail("SS_NOT_LOCKABLE",
                    "This Sophisticated Storage block has no lock");
        }
        boolean current = lockable.isLocked();
        Boolean desired = desiredBoolean(args, current);
        if (desired == null) {
            return ControlResult.fail("BAD_VALUE", "Expected true/false for the storage lock");
        }
        if (desired != current) {
            lockable.toggleLock();
        }
        blockEntity.setChanged();
        Map<String, Object> data = new LinkedHashMap<>();
        data.put("control", LOCK);
        data.put("value", desired);
        return ControlResult.ok("storage lock -> " + desired, data);
    }

    private ControlResult invokeUpgrade(BlockEntity blockEntity, String controlId,
                                        Map<String, Object> args) {
        IStorageWrapper wrapper = wrapper(blockEntity);
        if (wrapper == null) {
            return ControlResult.fail("SS_NO_STORAGE_WRAPPER",
                    "This block has no Sophisticated Storage upgrade inventory");
        }
        String remainder = controlId.substring(UPGRADE_PREFIX.length());
        String[] parts = remainder.split("\\.");
        if (parts.length < 2) {
            return ControlResult.fail("UNKNOWN_CONTROL",
                    "Malformed Sophisticated Storage upgrade control");
        }
        int slot;
        try {
            slot = Integer.parseInt(parts[0]);
        } catch (NumberFormatException error) {
            return ControlResult.fail("UNKNOWN_CONTROL", "Malformed upgrade slot");
        }
        UpgradeHandler handler = wrapper.getUpgradeHandler();
        IUpgradeWrapper upgrade = handler == null ? null : handler.getSlotWrappers().get(slot);
        if (upgrade == null) {
            return ControlResult.fail("NO_SUCH_UPGRADE",
                    "Upgrade slot " + slot + " is empty or not runnable");
        }
        if ("enabled".equals(parts[1]) && parts.length == 2) {
            return invokeUpgradeEnabled(blockEntity, slot, upgrade, args);
        }
        if ("filter".equals(parts[1]) && parts.length == 3) {
            if (!(upgrade instanceof IContentsFilteredUpgrade filtered)) {
                return ControlResult.fail("SS_NOT_FILTERED_UPGRADE",
                        "Upgrade " + slot + " has no contents filter");
            }
            int index = parseIndex(parts[2]);
            if (index < 0) {
                return ControlResult.fail("UNKNOWN_CONTROL", "Malformed filter index");
            }
            return invokeFilter(blockEntity, UPGRADE_PREFIX + slot + ".filter.", index,
                    filtered.getFilterLogic(), args);
        }
        return ControlResult.fail("UNKNOWN_CONTROL",
                "Unknown Sophisticated Storage upgrade control '" + controlId + "'");
    }

    private static ControlResult invokeUpgradeEnabled(BlockEntity blockEntity, int slot,
                                                      IUpgradeWrapper upgrade,
                                                      Map<String, Object> args) {
        if (!upgrade.canBeDisabled()) {
            return ControlResult.fail("SS_UPGRADE_FIXED",
                    "Upgrade " + slot + " cannot be disabled");
        }
        Boolean desired = desiredBoolean(args, upgrade.isEnabled());
        if (desired == null) {
            return ControlResult.fail("BAD_VALUE", "Expected true/false for the upgrade");
        }
        upgrade.setEnabled(desired);
        blockEntity.setChanged();
        Map<String, Object> data = new LinkedHashMap<>();
        data.put("control", UPGRADE_PREFIX + slot + ".enabled");
        data.put("slot", slot);
        data.put("value", desired);
        return ControlResult.ok("upgrade " + slot + " enabled -> " + desired, data);
    }

    private ControlResult invokeHopper(BlockEntity blockEntity, String controlId,
                                       Map<String, Object> args) {
        IStorageWrapper wrapper = wrapper(blockEntity);
        if (wrapper == null) {
            return ControlResult.fail("SS_NO_STORAGE_WRAPPER",
                    "This block has no Sophisticated Storage upgrade inventory");
        }
        String remainder = controlId.substring(HOPPER_PREFIX.length());
        String[] parts = remainder.split("\\.");
        if (parts.length < 2) {
            return ControlResult.fail("UNKNOWN_CONTROL",
                    "Malformed Sophisticated Storage hopper control");
        }
        int slot;
        try {
            slot = Integer.parseInt(parts[0]);
        } catch (NumberFormatException error) {
            return ControlResult.fail("UNKNOWN_CONTROL", "Malformed hopper upgrade slot");
        }
        UpgradeHandler handler = wrapper.getUpgradeHandler();
        IUpgradeWrapper upgrade = handler == null ? null : handler.getSlotWrappers().get(slot);
        if (!(upgrade instanceof HopperUpgradeWrapper hopper)) {
            return ControlResult.fail("NO_SUCH_HOPPER",
                    "Upgrade slot " + slot + " is not a hopper upgrade");
        }

        if ("pull".equals(parts[1]) && parts.length == 3) {
            Direction side = Direction.byName(parts[2]);
            if (side == null) {
                return ControlResult.fail("UNKNOWN_SIDE", "Unknown side '" + parts[2] + "'");
            }
            Boolean desired = desiredBoolean(args, hopper.isPullingFrom(side));
            if (desired == null) {
                return ControlResult.fail("BAD_VALUE", "Expected true/false for pull");
            }
            hopper.setPullingFrom(side, desired);
            blockEntity.setChanged();
            Map<String, Object> data = new LinkedHashMap<>();
            data.put("control", controlId);
            data.put("slot", slot);
            data.put("side", side.getName());
            data.put("value", desired);
            return ControlResult.ok("hopper pull " + side.getName() + " -> " + desired, data);
        }
        if ("push".equals(parts[1]) && parts.length == 3) {
            Direction side = Direction.byName(parts[2]);
            if (side == null) {
                return ControlResult.fail("UNKNOWN_SIDE", "Unknown side '" + parts[2] + "'");
            }
            Boolean desired = desiredBoolean(args, hopper.isPushingTo(side));
            if (desired == null) {
                return ControlResult.fail("BAD_VALUE", "Expected true/false for push");
            }
            hopper.setPushingTo(side, desired);
            blockEntity.setChanged();
            Map<String, Object> data = new LinkedHashMap<>();
            data.put("control", controlId);
            data.put("slot", slot);
            data.put("side", side.getName());
            data.put("value", desired);
            return ControlResult.ok("hopper push " + side.getName() + " -> " + desired, data);
        }
        if (("input_filter".equals(parts[1]) || "output_filter".equals(parts[1]))
                && parts.length == 3) {
            int index = parseIndex(parts[2]);
            if (index < 0) {
                return ControlResult.fail("UNKNOWN_CONTROL", "Malformed filter index");
            }
            FilterLogic logic = "input_filter".equals(parts[1])
                    ? hopper.getInputFilterLogic() : hopper.getOutputFilterLogic();
            String prefix = HOPPER_PREFIX + slot + "." + parts[1] + ".";
            return invokeFilter(blockEntity, prefix, index, logic, args);
        }
        return ControlResult.fail("UNKNOWN_CONTROL",
                "Unknown Sophisticated Storage hopper control '" + controlId + "'");
    }

    private static ControlResult invokeFilter(BlockEntity blockEntity, String prefix, int index,
                                              FilterLogic logic, Map<String, Object> args) {
        if (logic == null) {
            return ControlResult.fail("SS_NO_FILTER", "This upgrade has no filter");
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
            blockEntity.setChanged();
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
        blockEntity.setChanged();
        Map<String, Object> data = new LinkedHashMap<>();
        data.put("control", prefix + index);
        data.put("index", index);
        data.put("value", BuiltInRegistries.ITEM.getKey(parsed.stack().getItem()).toString());
        data.put("amount", parsed.stack().getCount());
        return ControlResult.ok("filter " + index + " -> " + data.get("value")
                + " x" + parsed.stack().getCount(), data);
    }

    // ------------------------------------------------------------------ helpers

    private static IStorageWrapper wrapper(BlockEntity blockEntity) {
        if (blockEntity instanceof StorageBlockEntity storage) {
            return storage.getStorageWrapper();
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
