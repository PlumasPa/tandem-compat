package com.tandem.compat.farmersdelight.fabric.mc1_20_1;

import com.tandem.api.ControlAction;
import com.tandem.api.ControlCodes;
import com.tandem.api.ControlDescriptor;
import com.tandem.api.ControlKind;
import com.tandem.api.ControlResult;
import com.tandem.api.MachineContext;
import com.tandem.api.MachineControlProvider;
import io.github.fabricators_of_create.porting_lib.transfer.item.ItemStackHandlerContainer;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.Container;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.entity.BlockEntity;
import vectorwing.farmersdelight.common.block.entity.CookingPotBlockEntity;
import vectorwing.farmersdelight.common.block.entity.CuttingBoardBlockEntity;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;

/**
 * Tandem controls for Farmer's Delight Refabricated on Fabric 1.20.1.
 *
 * <p>Uses only the mod's public server-side block-entity API. Cooking pots are vanilla
 * {@link Container}s and also expose heat/meal state; cutting boards expose add/remove of the
 * stored item; cabinets and baskets are ordinary vanilla containers. No NBT is written and no
 * GUI packet is forged.</p>
 */
final class FarmersDelightControlProvider implements MachineControlProvider {
    private static final String PREFIX = "farmersdelight.";
    private static final String COOKING_PREFIX = PREFIX + "cooking_pot.";
    private static final String CUTTING_PREFIX = PREFIX + "cutting_board.";
    private static final String CONTAINER_PREFIX = PREFIX + "container.";

    private static final Set<ControlAction> VALUE_ACTIONS =
            Set.of(ControlAction.SET_VALUE, ControlAction.SUBMIT, ControlAction.CUSTOM);

    private final String providerId;
    private final String targetModId;
    private final String adapterVersion;
    private final String compiledApiVersion;

    FarmersDelightControlProvider(String providerId, String targetModId, String adapterVersion,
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
        if (context == null || !context.blockId().startsWith("farmersdelight:")) {
            return false;
        }
        BlockEntity blockEntity = context.blockEntity(BlockEntity.class);
        return blockEntity instanceof CookingPotBlockEntity
                || blockEntity instanceof CuttingBoardBlockEntity
                || blockEntity instanceof Container;
    }

    @Override
    public List<ControlDescriptor> describe(MachineContext context) {
        BlockEntity blockEntity = context.blockEntity(BlockEntity.class);
        if (blockEntity == null) {
            return List.of();
        }
        try {
            if (blockEntity instanceof CookingPotBlockEntity pot) {
                return describeCookingPot(pot);
            }
            if (blockEntity instanceof CuttingBoardBlockEntity board) {
                return describeCuttingBoard(board);
            }
            if (blockEntity instanceof Container container) {
                return describeContainer(container);
            }
        } catch (RuntimeException ignored) {
            // A single broken block entity must not hide other providers.
        }
        return List.of();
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
            return ControlResult.fail("FD_NO_BLOCK_ENTITY",
                    "Block position has no Farmer's Delight block entity");
        }
        try {
            if (blockEntity instanceof CookingPotBlockEntity pot) {
                return invokeCookingPot(pot, controlId, args);
            }
            if (blockEntity instanceof CuttingBoardBlockEntity board
                    && controlId.startsWith(CUTTING_PREFIX)) {
                return invokeCuttingBoard(board, controlId, args);
            }
            if (blockEntity instanceof Container container
                    && controlId.startsWith(CONTAINER_PREFIX)) {
                return invokeContainer(container, blockEntity, controlId, args);
            }
        } catch (RuntimeException error) {
            return ControlResult.fail("FD_ERROR",
                    error.getClass().getSimpleName()
                            + (error.getMessage() == null ? "" : ": " + error.getMessage()));
        }
        return ControlResult.fail(ControlCodes.UNSUPPORTED_CONTROL,
                "Unknown Farmer's Delight control '" + controlId + "'");
    }

    // ------------------------------------------------------------ cooking pot

    private static List<ControlDescriptor> describeCookingPot(CookingPotBlockEntity pot) {
        List<ControlDescriptor> controls = new ArrayList<>();
        controls.add(indicator(COOKING_PREFIX + "heated", "Cooking pot heated",
                Boolean.toString(pot.isHeated())));
        ItemStack meal = pot.getMeal();
        Map<String, String> mealMetadata = new LinkedHashMap<>();
        mealMetadata.put("value", meal == null || meal.isEmpty() ? ""
                : BuiltInRegistries.ITEM.getKey(meal.getItem()).toString());
        mealMetadata.put("amount", meal == null ? "0" : Integer.toString(meal.getCount()));
        controls.add(new ControlDescriptor(COOKING_PREFIX + "meal", "Plated meal",
                ControlKind.INDICATOR, Set.of(), true, false, mealMetadata));

        ItemStackHandlerContainer inventory = pot.getInventory();
        int size = Math.max(0, Math.min(inventory.getSlotCount(), 16));
        for (int slot = 0; slot < size; slot++) {
            controls.add(slotControl(COOKING_PREFIX + "slot." + slot,
                    "Cooking pot slot " + slot, inventory.getStackInSlot(slot), slot, size));
        }
        return List.copyOf(controls);
    }

    private ControlResult invokeCookingPot(CookingPotBlockEntity pot, String controlId,
                                           Map<String, Object> args) {
        if ((COOKING_PREFIX + "heated").equals(controlId)
                || (COOKING_PREFIX + "meal").equals(controlId)) {
            return ControlResult.fail(ControlCodes.READ_ONLY,
                    "Cooking pot heat and meal state are read-only");
        }
        ItemStackHandlerContainer inventory = pot.getInventory();
        int slot = indexAfter(controlId, COOKING_PREFIX + "slot.");
        if (slot < 0 || slot >= inventory.getSlotCount()) {
            return ControlResult.fail("NO_SUCH_SLOT",
                    "Cooking pot slot '" + controlId + "' does not exist");
        }
        SlotWrite write = writeSlot(args);
        if (write.error() != null) {
            return ControlResult.fail(ControlCodes.INVALID_ARGS, write.error());
        }
        inventory.setStackInSlot(slot, write.stack());
        pot.setChanged();
        return slotResult(controlId, slot, write.stack());
    }

    // ------------------------------------------------------------ cutting board

    private static List<ControlDescriptor> describeCuttingBoard(CuttingBoardBlockEntity board) {
        List<ControlDescriptor> controls = new ArrayList<>();
        ItemStack stored = board.getStoredItem();
        Map<String, String> metadata = new LinkedHashMap<>();
        metadata.put("value", stored == null || stored.isEmpty() ? ""
                : BuiltInRegistries.ITEM.getKey(stored.getItem()).toString());
        metadata.put("amount", stored == null ? "0" : Integer.toString(stored.getCount()));
        metadata.put("carving", Boolean.toString(board.isItemCarvingBoard()));
        metadata.put("action", "add|clear");
        controls.add(new ControlDescriptor(CUTTING_PREFIX + "item", "Cutting board item",
                ControlKind.TEXT_FIELD, VALUE_ACTIONS, true, false, metadata));
        controls.add(indicator(CUTTING_PREFIX + "empty", "Cutting board empty",
                Boolean.toString(board.isEmpty())));
        return List.copyOf(controls);
    }

    private ControlResult invokeCuttingBoard(CuttingBoardBlockEntity board, String controlId,
                                             Map<String, Object> args) {
        if ((CUTTING_PREFIX + "empty").equals(controlId)) {
            return ControlResult.fail(ControlCodes.READ_ONLY,
                    "Cutting board empty state is read-only");
        }
        if (!(CUTTING_PREFIX + "item").equals(controlId)) {
            return ControlResult.fail(ControlCodes.UNSUPPORTED_CONTROL,
                    "Unknown cutting board control '" + controlId + "'");
        }
        String operation = firstString(args, "action", "operation", "op");
        String text = firstString(args, "value", "text", "item", "id");
        if (isClear(operation, text)) {
            ItemStack removed = board.removeItem();
            board.setChanged();
            Map<String, Object> data = new LinkedHashMap<>();
            data.put("control", controlId);
            data.put("value", "");
            data.put("removed", removed == null || removed.isEmpty() ? ""
                    : BuiltInRegistries.ITEM.getKey(removed.getItem()).toString());
            return ControlResult.ok("cutting board cleared", data);
        }
        ParsedItem parsed = parseItem(text, intArg(args, 1, "amount", "count"));
        if (parsed.error() != null) {
            return ControlResult.fail(ControlCodes.INVALID_ARGS, parsed.error());
        }
        if (!board.addItem(parsed.stack())) {
            return ControlResult.fail("FD_BOARD_REJECTED",
                    "Cutting board rejected item '" + text + "'");
        }
        board.setChanged();
        Map<String, Object> data = new LinkedHashMap<>();
        data.put("control", controlId);
        data.put("value", BuiltInRegistries.ITEM.getKey(parsed.stack().getItem()).toString());
        data.put("amount", parsed.stack().getCount());
        return ControlResult.ok("cutting board -> " + data.get("value"), data);
    }

    // ------------------------------------------------------------ cabinets / baskets

    private static List<ControlDescriptor> describeContainer(Container container) {
        List<ControlDescriptor> controls = new ArrayList<>();
        int size = Math.max(0, Math.min(container.getContainerSize(), 64));
        for (int slot = 0; slot < size; slot++) {
            controls.add(slotControl(CONTAINER_PREFIX + "slot." + slot,
                    "Container slot " + slot, container.getItem(slot), slot, size));
        }
        return List.copyOf(controls);
    }

    private ControlResult invokeContainer(Container container, BlockEntity blockEntity,
                                          String controlId, Map<String, Object> args) {
        int slot = indexAfter(controlId, CONTAINER_PREFIX + "slot.");
        if (slot < 0 || slot >= container.getContainerSize()) {
            return ControlResult.fail("NO_SUCH_SLOT",
                    "Container slot '" + controlId + "' does not exist");
        }
        SlotWrite write = writeSlot(args);
        if (write.error() != null) {
            return ControlResult.fail(ControlCodes.INVALID_ARGS, write.error());
        }
        container.setItem(slot, write.stack());
        container.setChanged();
        blockEntity.setChanged();
        return slotResult(controlId, slot, write.stack());
    }

    // ------------------------------------------------------------ helpers

    private static ControlDescriptor slotControl(String id, String label, ItemStack current,
                                                      int slot, int size) {
        Map<String, String> metadata = new LinkedHashMap<>();
        metadata.put("value", current == null || current.isEmpty() ? ""
                : BuiltInRegistries.ITEM.getKey(current.getItem()).toString());
        metadata.put("amount", current == null ? "0" : Integer.toString(current.getCount()));
        metadata.put("placeholder", "minecraft:item_id");
        metadata.put("action", "set|clear");
        metadata.put("index", Integer.toString(slot));
        metadata.put("size", Integer.toString(size));
        return new ControlDescriptor(id, label, ControlKind.TEXT_FIELD, VALUE_ACTIONS,
                true, false, metadata);
    }

    private static ControlDescriptor indicator(String id, String label, String value) {
        Map<String, String> metadata = new LinkedHashMap<>();
        metadata.put("value", value);
        return new ControlDescriptor(id, label, ControlKind.INDICATOR, Set.of(),
                true, false, metadata);
    }

    private static ControlResult slotResult(String controlId, int slot, ItemStack stack) {
        Map<String, Object> data = new LinkedHashMap<>();
        data.put("control", controlId);
        data.put("index", slot);
        data.put("value", stack.isEmpty() ? ""
                : BuiltInRegistries.ITEM.getKey(stack.getItem()).toString());
        data.put("amount", stack.getCount());
        return ControlResult.ok("slot " + slot + " -> " + data.get("value")
                + " x" + stack.getCount(), data);
    }

    private static SlotWrite writeSlot(Map<String, Object> args) {
        String operation = firstString(args, "action", "operation", "op");
        String text = firstString(args, "value", "text", "item", "id");
        if (isClear(operation, text)) {
            return new SlotWrite(ItemStack.EMPTY, null);
        }
        ParsedItem parsed = parseItem(text, intArg(args, 1, "amount", "count"));
        if (parsed.error() != null) {
            return new SlotWrite(ItemStack.EMPTY, parsed.error());
        }
        return new SlotWrite(parsed.stack(), null);
    }

    private static boolean isClear(String operation, String text) {
        if (operation != null) {
            String op = operation.trim().toLowerCase(Locale.ROOT);
            return "clear".equals(op) || "remove".equals(op) || "reset".equals(op)
                    || "empty".equals(op) || "delete".equals(op);
        }
        return text == null || text.isBlank();
    }

    private static ParsedItem parseItem(String text, int amount) {
        if (text == null || text.isBlank()) {
            return new ParsedItem(ItemStack.EMPTY, "An item id is required");
        }
        ResourceLocation id = ResourceLocation.tryParse(text.trim());
        if (id == null) {
            return new ParsedItem(ItemStack.EMPTY, "Invalid item id '" + text + "'");
        }
        Item item = BuiltInRegistries.ITEM.get(id);
        if (item == null || item == Items.AIR) {
            return new ParsedItem(ItemStack.EMPTY, "Unknown item id '" + text + "'");
        }
        return new ParsedItem(new ItemStack(item, Math.max(1, Math.min(amount, 64))), null);
    }

    private static int indexAfter(String controlId, String prefix) {
        if (!controlId.startsWith(prefix)) {
            return -1;
        }
        try {
            return Integer.parseInt(controlId.substring(prefix.length()).trim());
        } catch (NumberFormatException error) {
            return -1;
        }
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

    private static int intArg(Map<String, Object> args, int fallback, String... keys) {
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

    private record SlotWrite(ItemStack stack, String error) {
    }

    private record ParsedItem(ItemStack stack, String error) {
    }
}
