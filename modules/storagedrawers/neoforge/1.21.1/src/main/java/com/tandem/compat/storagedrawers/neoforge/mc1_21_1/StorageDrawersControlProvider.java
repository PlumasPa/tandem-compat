package com.tandem.compat.storagedrawers.neoforge.mc1_21_1;

import com.jaquadro.minecraft.storagedrawers.api.capabilities.IItemRepository;
import com.jaquadro.minecraft.storagedrawers.api.storage.Drawers;
import com.jaquadro.minecraft.storagedrawers.api.storage.IControlGroup;
import com.jaquadro.minecraft.storagedrawers.api.storage.IDrawer;
import com.jaquadro.minecraft.storagedrawers.api.storage.IDrawerAttributes;
import com.jaquadro.minecraft.storagedrawers.api.storage.IDrawerAttributesGroupControl;
import com.jaquadro.minecraft.storagedrawers.api.storage.IDrawerAttributesModifiable;
import com.jaquadro.minecraft.storagedrawers.api.storage.IDrawerGroup;
import com.jaquadro.minecraft.storagedrawers.api.storage.attribute.LockAttribute;
import com.jaquadro.minecraft.storagedrawers.block.tile.BlockEntityController;
import com.jaquadro.minecraft.storagedrawers.block.tile.BlockEntityControllerIO;
import com.jaquadro.minecraft.storagedrawers.block.tile.BlockEntityDrawers;
import com.jaquadro.minecraft.storagedrawers.block.tile.tiledata.UpgradeData;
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
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.entity.BlockEntity;

import java.util.ArrayList;
import java.util.EnumSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;

/**
 * Tandem controls for Storage Drawers 13.11.x on NeoForge 1.21.1.
 *
 * <p>Uses only the public Storage Drawers API: {@link IDrawerAttributesModifiable} for
 * lock/priority/void/seal/conceal/show-quantity, {@link IDrawerAttributesGroupControl} for
 * controller-wide lock toggles, {@link UpgradeData} for upgrade slots, and
 * {@link IItemRepository} for extraction. No GUI packets and no direct NBT access.</p>
 */
final class StorageDrawersControlProvider implements MachineControlProvider {
    private static final String PREFIX = "storagedrawers.";
    private static final String LOCK_EMPTY = PREFIX + "lock.empty";
    private static final String LOCK_POPULATED = PREFIX + "lock.populated";
    private static final String PRIORITY = PREFIX + "priority";
    private static final String VOID = PREFIX + "void";
    private static final String SEAL = PREFIX + "seal";
    private static final String CONCEAL = PREFIX + "conceal";
    private static final String SHOW_QUANTITY = PREFIX + "show_quantity";
    private static final String UPGRADE_ADD = PREFIX + "upgrade.add";
    private static final String UPGRADE_REMOVE = PREFIX + "upgrade.remove";
    private static final String EXTRACT = PREFIX + "extract";

    private static final EnumSet<LockAttribute> ALL_LOCKS = EnumSet.allOf(LockAttribute.class);
    private static final Set<ControlAction> TOGGLE_ACTIONS =
            Set.of(ControlAction.CLICK, ControlAction.SET_VALUE, ControlAction.SELECT);
    private static final Set<ControlAction> VALUE_ACTIONS =
            Set.of(ControlAction.SET_VALUE, ControlAction.SUBMIT, ControlAction.SELECT);

    private final String providerId;
    private final String targetModId;
    private final String adapterVersion;
    private final String compiledApiVersion;

    StorageDrawersControlProvider(String providerId, String targetModId, String adapterVersion,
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
        return blockEntity instanceof BlockEntityDrawers
                || blockEntity instanceof IControlGroup
                || blockEntity instanceof BlockEntityControllerIO;
    }

    @Override
    public List<ControlDescriptor> describe(MachineContext context) {
        BlockEntity blockEntity = context.blockEntity(BlockEntity.class);
        if (blockEntity == null) {
            return List.of();
        }
        List<IDrawer> drawers = drawers(blockEntity);
        IDrawerAttributes attributes = firstAttributes(drawers);
        UpgradeData upgrades = upgrades(blockEntity);
        IItemRepository repository = repository(blockEntity);

        List<ControlDescriptor> controls = new ArrayList<>();
        controls.add(toggle(LOCK_EMPTY, "Lock empty drawers",
                attributes != null && attributes.isItemLocked(LockAttribute.LOCK_EMPTY), attributes != null));
        controls.add(toggle(LOCK_POPULATED, "Lock populated drawers",
                attributes != null && attributes.isItemLocked(LockAttribute.LOCK_POPULATED), attributes != null));

        Map<String, String> priority = new LinkedHashMap<>();
        priority.put("value", Integer.toString(attributes == null ? 0 : attributes.getPriority()));
        priority.put("min", "-8");
        priority.put("max", "8");
        priority.put("scope", "all_drawers");
        controls.add(new ControlDescriptor(PRIORITY, "Insertion priority", ControlKind.SLIDER,
                VALUE_ACTIONS, attributes != null, false, priority));

        controls.add(toggle(VOID, "Void excess", attributes != null && attributes.isVoid(),
                attributes != null));
        controls.add(toggle(SEAL, "Seal drawer", attributes != null && attributes.isSealed(),
                attributes != null));
        controls.add(toggle(CONCEAL, "Conceal drawer", attributes != null && attributes.isConcealed(),
                attributes != null));
        controls.add(toggle(SHOW_QUANTITY, "Show quantity",
                attributes != null && attributes.isShowingQuantity(), attributes != null));

        Map<String, String> upgradeAdd = new LinkedHashMap<>();
        upgradeAdd.put("value", "");
        upgradeAdd.put("placeholder", "minecraft:item_id");
        upgradeAdd.put("slots", upgrades == null ? "0" : Integer.toString(upgrades.getSlotCount()));
        controls.add(new ControlDescriptor(UPGRADE_ADD, "Insert upgrade item",
                ControlKind.TEXT_FIELD, VALUE_ACTIONS,
                upgrades != null && upgrades.hasEmptySlot(), false, upgradeAdd));

        Map<String, String> upgradeRemove = new LinkedHashMap<>();
        upgradeRemove.put("value", "0");
        upgradeRemove.put("min", "0");
        upgradeRemove.put("max", upgrades == null ? "0"
                : Integer.toString(Math.max(0, upgrades.getSlotCount() - 1)));
        upgradeRemove.put("slots", upgrades == null ? "0"
                : Integer.toString(upgrades.getSlotCount()));
        controls.add(new ControlDescriptor(UPGRADE_REMOVE, "Remove upgrade slot",
                ControlKind.SLIDER, VALUE_ACTIONS, upgrades != null, true, upgradeRemove));

        Map<String, String> extract = new LinkedHashMap<>();
        extract.put("value", "");
        extract.put("placeholder", "minecraft:item_id");
        extract.put("count", "64");
        extract.put("scope", repository != null ? "repository" : "drawers");
        controls.add(new ControlDescriptor(EXTRACT, "Extract stored item",
                ControlKind.TEXT_FIELD, VALUE_ACTIONS,
                repository != null || !drawers.isEmpty(), true, extract));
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
        if (blockEntity == null) {
            return ControlResult.fail("STORAGEDRAWERS_NO_BLOCK_ENTITY",
                    "Block position has no Storage Drawers block entity");
        }
        List<IDrawer> drawers = drawers(blockEntity);
        IDrawerAttributesGroupControl groupControl = groupControl(context, blockEntity);

        try {
            if (LOCK_EMPTY.equals(controlId) || LOCK_POPULATED.equals(controlId)) {
                LockAttribute lock = LOCK_EMPTY.equals(controlId)
                        ? LockAttribute.LOCK_EMPTY : LockAttribute.LOCK_POPULATED;
                return invokeLock(blockEntity, drawers, groupControl, lock, args);
            }
            if (PRIORITY.equals(controlId)) {
                return invokePriority(blockEntity, drawers, args);
            }
            if (VOID.equals(controlId) || SEAL.equals(controlId) || CONCEAL.equals(controlId)
                    || SHOW_QUANTITY.equals(controlId)) {
                return invokeToggle(blockEntity, drawers, controlId, args);
            }
            if (UPGRADE_ADD.equals(controlId)) {
                return invokeUpgradeAdd(blockEntity, args);
            }
            if (UPGRADE_REMOVE.equals(controlId)) {
                return invokeUpgradeRemove(blockEntity, args);
            }
            if (EXTRACT.equals(controlId)) {
                return invokeExtract(blockEntity, drawers, args);
            }
        } catch (RuntimeException error) {
            return ControlResult.fail("STORAGEDRAWERS_ERROR",
                    error.getClass().getSimpleName()
                            + (error.getMessage() == null ? "" : ": " + error.getMessage()));
        }
        return ControlResult.fail("UNKNOWN_CONTROL",
                "Unknown Storage Drawers control '" + controlId + "'");
    }

    private ControlResult invokeLock(BlockEntity blockEntity, List<IDrawer> drawers,
                                     IDrawerAttributesGroupControl groupControl,
                                     LockAttribute lock, Map<String, Object> args) {
        IDrawerAttributes first = firstAttributes(drawers);
        Boolean desired = desiredBoolean(args, first != null && first.isItemLocked(lock));
        if (desired == null) {
            return ControlResult.fail("BAD_VALUE", "Expected true/false for " + lock.name());
        }
        boolean changed = false;
        if (groupControl != null) {
            changed = groupControl.setItemLocked(ALL_LOCKS, lock, desired);
        } else {
            for (IDrawer drawer : drawers) {
                IDrawerAttributesModifiable modifiable = modifiable(drawer);
                if (modifiable != null) {
                    changed |= modifiable.setItemLocked(lock, desired);
                }
            }
        }
        blockEntity.setChanged();
        Map<String, Object> data = new LinkedHashMap<>();
        data.put("control", lock == LockAttribute.LOCK_EMPTY ? "lock.empty" : "lock.populated");
        data.put("value", desired);
        data.put("changed", changed);
        return ControlResult.ok(lock.name().toLowerCase(Locale.ROOT) + " -> " + desired, data);
    }

    private ControlResult invokePriority(BlockEntity blockEntity, List<IDrawer> drawers,
                                         Map<String, Object> args) {
        Integer value = intArg(args, "value", "priority", "level");
        if (value == null) {
            return ControlResult.fail("BAD_VALUE", "An integer priority is required");
        }
        int applied = 0;
        for (IDrawer drawer : drawers) {
            IDrawerAttributesModifiable modifiable = modifiable(drawer);
            if (modifiable != null) {
                modifiable.setPriority(value);
                applied++;
            }
        }
        if (applied == 0) {
            return ControlResult.fail("STORAGEDRAWERS_NO_DRAWERS",
                    "No drawer with modifiable attributes is attached");
        }
        blockEntity.setChanged();
        return ControlResult.ok("priority -> " + value,
                Map.of("value", value, "drawers", applied));
    }

    private ControlResult invokeToggle(BlockEntity blockEntity, List<IDrawer> drawers,
                                       String controlId, Map<String, Object> args) {
        IDrawerAttributes first = firstAttributes(drawers);
        boolean current = false;
        if (first != null) {
            current = switch (controlId) {
                case VOID -> first.isVoid();
                case SEAL -> first.isSealed();
                case CONCEAL -> first.isConcealed();
                default -> first.isShowingQuantity();
            };
        }
        Boolean desired = desiredBoolean(args, current);
        if (desired == null) {
            return ControlResult.fail("BAD_VALUE", "Expected true/false for " + controlId);
        }
        int applied = 0;
        for (IDrawer drawer : drawers) {
            IDrawerAttributesModifiable modifiable = modifiable(drawer);
            if (modifiable == null) {
                continue;
            }
            switch (controlId) {
                case VOID -> modifiable.setIsVoid(desired);
                case SEAL -> modifiable.setIsSealed(desired);
                case CONCEAL -> modifiable.setIsConcealed(desired);
                default -> modifiable.setIsShowingQuantity(desired);
            }
            applied++;
        }
        if (applied == 0) {
            return ControlResult.fail("STORAGEDRAWERS_NO_DRAWERS",
                    "No drawer with modifiable attributes is attached");
        }
        blockEntity.setChanged();
        Map<String, Object> data = new LinkedHashMap<>();
        data.put("control", controlId.substring(PREFIX.length()));
        data.put("value", desired);
        data.put("drawers", applied);
        return ControlResult.ok(controlId.substring(PREFIX.length()) + " -> " + desired, data);
    }

    private ControlResult invokeUpgradeAdd(BlockEntity blockEntity, Map<String, Object> args) {
        UpgradeData upgrades = upgrades(blockEntity);
        if (upgrades == null) {
            return ControlResult.fail("STORAGEDRAWERS_NO_UPGRADES",
                    "Block entity does not expose upgrade slots");
        }
        String itemId = firstString(args, "value", "item", "id", "text");
        ItemStack stack = parseItem(itemId);
        if (stack.isEmpty()) {
            return ControlResult.fail("BAD_VALUE", "Unknown or air item id '" + itemId + "'");
        }
        if (!upgrades.canAddUpgrade(stack)) {
            return ControlResult.fail("STORAGEDRAWERS_UPGRADE_REJECTED",
                    "Item '" + itemId + "' is not a valid upgrade for this drawer");
        }
        if (!upgrades.addUpgrade(stack)) {
            return ControlResult.fail("STORAGEDRAWERS_NO_FREE_SLOT",
                    "All upgrade slots are occupied");
        }
        blockEntity.setChanged();
        return ControlResult.ok("upgrade " + itemId + " inserted",
                Map.of("item", itemId, "slots", upgrades.getSlotCount()));
    }

    private ControlResult invokeUpgradeRemove(BlockEntity blockEntity, Map<String, Object> args) {
        UpgradeData upgrades = upgrades(blockEntity);
        if (upgrades == null) {
            return ControlResult.fail("STORAGEDRAWERS_NO_UPGRADES",
                    "Block entity does not expose upgrade slots");
        }
        Integer slot = intArg(args, "value", "slot", "index");
        if (slot == null || slot < 0 || slot >= upgrades.getSlotCount()) {
            return ControlResult.fail("BAD_VALUE",
                    "Upgrade slot must be in [0," + upgrades.getSlotCount() + ")");
        }
        ItemStack removed = upgrades.getUpgrade(slot);
        if (removed == null || removed.isEmpty()) {
            return ControlResult.fail("STORAGEDRAWERS_EMPTY_SLOT",
                    "Upgrade slot " + slot + " is empty");
        }
        if (!upgrades.canRemoveUpgrade(slot)) {
            return ControlResult.fail("STORAGEDRAWERS_UPGRADE_LOCKED",
                    "Upgrade slot " + slot + " cannot be removed");
        }
        upgrades.setUpgrade(slot, ItemStack.EMPTY);
        blockEntity.setChanged();
        Map<String, Object> data = new LinkedHashMap<>();
        data.put("slot", slot);
        data.put("item", BuiltInRegistries.ITEM.getKey(removed.getItem()).toString());
        return ControlResult.ok("upgrade slot " + slot + " cleared", data);
    }

    private ControlResult invokeExtract(BlockEntity blockEntity, List<IDrawer> drawers,
                                        Map<String, Object> args) {
        String itemId = firstString(args, "value", "item", "id", "text");
        ItemStack request = parseItem(itemId);
        if (request.isEmpty()) {
            return ControlResult.fail("BAD_VALUE", "Unknown or air item id '" + itemId + "'");
        }
        Integer countArg = intArg(args, "count", "amount");
        int count = countArg == null ? request.getMaxStackSize() : Math.max(1, countArg);
        request.setCount(count);

        IItemRepository repository = repository(blockEntity);
        if (repository != null) {
            ItemStack extracted = repository.extractItem(request, count, false);
            blockEntity.setChanged();
            return ControlResult.ok("extracted " + extracted.getCount() + " x " + itemId,
                    Map.of("requested", itemId, "count", count,
                            "extracted", extracted.getCount()));
        }

        int remaining = count;
        for (IDrawer drawer : drawers) {
            if (remaining <= 0) {
                break;
            }
            if (drawer.isEmpty() || !ItemStack.isSameItemSameComponents(
                    drawer.getStoredItemPrototype(), request)) {
                continue;
            }
            int stored = drawer.getStoredItemCount();
            int take = Math.min(stored, remaining);
            drawer.setStoredItemCount(stored - take);
            remaining -= take;
        }
        if (remaining == count) {
            return ControlResult.fail("STORAGEDRAWERS_ITEM_NOT_FOUND",
                    "No attached drawer stores '" + itemId + "'");
        }
        blockEntity.setChanged();
        return ControlResult.ok("extracted " + (count - remaining) + " x " + itemId,
                Map.of("requested", itemId, "count", count, "extracted", count - remaining));
    }

    private static ControlDescriptor toggle(String id, String label, boolean value,
                                             boolean enabled) {
        Map<String, String> metadata = new LinkedHashMap<>();
        metadata.put("value", Boolean.toString(value));
        metadata.put("options", "true,false");
        metadata.put("scope", "all_drawers");
        return new ControlDescriptor(id, label, ControlKind.TOGGLE, TOGGLE_ACTIONS,
                enabled, false, metadata);
    }

    private static List<IDrawer> drawers(BlockEntity blockEntity) {
        if (blockEntity instanceof BlockEntityDrawers drawers) {
            return collect(drawers.getGroup());
        }
        if (blockEntity instanceof IControlGroup controlGroup) {
            return collect(controlGroup.getDrawerGroup());
        }
        return List.of();
    }

    private static List<IDrawer> collect(IDrawerGroup group) {
        if (group == null) {
            return List.of();
        }
        List<IDrawer> result = new ArrayList<>();
        int[] slots = group.getAccessibleDrawerSlots();
        if (slots != null) {
            for (int slot : slots) {
                IDrawer drawer = group.getDrawer(slot);
                if (drawer != null && drawer != Drawers.DISABLED) {
                    result.add(drawer);
                }
            }
        }
        return result;
    }

    private static IDrawerAttributes firstAttributes(List<IDrawer> drawers) {
        for (IDrawer drawer : drawers) {
            IDrawerAttributes attributes = drawer.getAttributes();
            if (attributes != null) {
                return attributes;
            }
        }
        return null;
    }

    private static IDrawerAttributesModifiable modifiable(IDrawer drawer) {
        IDrawerAttributes attributes = drawer == null ? null : drawer.getAttributes();
        return attributes instanceof IDrawerAttributesModifiable modifiable ? modifiable : null;
    }

    private static IDrawerAttributesGroupControl groupControl(MachineContext context,
                                                              BlockEntity blockEntity) {
        if (!(blockEntity instanceof IControlGroup controlGroup)) {
            return null;
        }
        ServerLevel level = context.level(ServerLevel.class);
        ServerPlayer player = level == null ? null : ServerGuard.actor(context, level);
        return controlGroup.getGroupControllableAttributes(player);
    }

    private static UpgradeData upgrades(BlockEntity blockEntity) {
        return blockEntity instanceof BlockEntityDrawers drawers ? drawers.upgrades() : null;
    }

    private static IItemRepository repository(BlockEntity blockEntity) {
        if (blockEntity instanceof BlockEntityController controller) {
            return controller.getItemRepository();
        }
        if (blockEntity instanceof BlockEntityControllerIO controllerIO) {
            return controllerIO.getItemRepository();
        }
        return null;
    }

    private static ItemStack parseItem(String itemId) {
        if (itemId == null || itemId.isBlank()) {
            return ItemStack.EMPTY;
        }
        ResourceLocation id = ResourceLocation.tryParse(itemId.trim());
        if (id == null) {
            return ItemStack.EMPTY;
        }
        return BuiltInRegistries.ITEM.getOptional(id).map(ItemStack::new).orElse(ItemStack.EMPTY);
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

    private static Integer intArg(Map<String, Object> args, String... keys) {
        for (String key : keys) {
            Object raw = args.get(key);
            if (raw instanceof Number number) {
                return number.intValue();
            }
            if (raw != null) {
                try {
                    return Integer.parseInt(String.valueOf(raw).trim());
                } catch (NumberFormatException ignored) {
                    // Try the next key.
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
}
