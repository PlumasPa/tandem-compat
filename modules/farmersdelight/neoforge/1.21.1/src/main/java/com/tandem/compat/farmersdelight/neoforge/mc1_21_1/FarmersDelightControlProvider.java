package com.tandem.compat.farmersdelight.neoforge.mc1_21_1;

import com.tandem.api.ControlAction;
import com.tandem.api.ControlCodes;
import com.tandem.api.ControlDescriptor;
import com.tandem.api.ControlKind;
import com.tandem.api.ControlResult;
import com.tandem.api.MachineContext;
import com.tandem.api.MachineControlProvider;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.neoforged.neoforge.items.ItemStackHandler;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import vectorwing.farmersdelight.common.block.entity.BasketBlockEntity;
import vectorwing.farmersdelight.common.block.entity.CookingPotBlockEntity;
import vectorwing.farmersdelight.common.block.entity.CuttingBoardBlockEntity;
import vectorwing.farmersdelight.common.block.entity.SkilletBlockEntity;
import vectorwing.farmersdelight.common.block.entity.StoveBlockEntity;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;

/**
 * Tandem controls for Farmer's Delight 1.2.x (NeoForge 1.21.1).
 *
 * <p>Farmer's Delight cooking blocks expose their state through public block-entity getters but
 * start cooking automatically when heated. This adapter therefore provides read-only status and
 * slot snapshots for the cooking pot, skillet, stove, cutting board and basket. It never clicks a
 * GUI and never writes NBT.</p>
 *
 * <p>There is no public server API to start a cooking operation or move items in these menus, so
 * those requests return {@code GUI_UNSUPPORTED}.</p>
 */
final class FarmersDelightControlProvider implements MachineControlProvider {
    private static final Logger LOG = LoggerFactory.getLogger("tandem-compat/farmersdelight");
    private static final String MOD_ID = "farmersdelight";
    private static final String PREFIX = MOD_ID + ".";
    private static final String POT_STATUS = PREFIX + "cooking_pot.status";
    private static final String POT_SLOT_PREFIX = PREFIX + "cooking_pot.slot.";
    private static final String SKILLET_STATUS = PREFIX + "skillet.status";
    private static final String SKILLET_ITEM = PREFIX + "skillet.item";
    private static final String STOVE_STATUS = PREFIX + "stove.status";
    private static final String STOVE_SLOT_PREFIX = PREFIX + "stove.slot.";
    private static final String BOARD_STATUS = PREFIX + "cutting_board.status";
    private static final String BOARD_ITEM = PREFIX + "cutting_board.item";
    private static final String BASKET_STATUS = PREFIX + "basket.status";
    private static final String BASKET_SLOT_PREFIX = PREFIX + "basket.slot.";
    private static final int MAX_SLOTS = 24;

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
        if (context == null) {
            return false;
        }
        try {
            BlockEntity blockEntity = context.blockEntity(BlockEntity.class);
            return blockEntity instanceof CookingPotBlockEntity
                    || blockEntity instanceof SkilletBlockEntity
                    || blockEntity instanceof StoveBlockEntity
                    || blockEntity instanceof CuttingBoardBlockEntity
                    || blockEntity instanceof BasketBlockEntity;
        } catch (Throwable t) {
            LOG.debug("supports() failed for {}", context.posString(), t);
            return false;
        }
    }

    @Override
    public List<ControlDescriptor> describe(MachineContext context) {
        if (context == null) {
            return List.of();
        }
        try {
            List<ControlDescriptor> controls = new ArrayList<>();
            BlockEntity blockEntity = context.blockEntity(BlockEntity.class);
            if (blockEntity instanceof CookingPotBlockEntity pot) {
                describeCookingPot(controls, pot);
            } else if (blockEntity instanceof SkilletBlockEntity skillet) {
                describeSkillet(controls, skillet);
            } else if (blockEntity instanceof StoveBlockEntity stove) {
                describeStove(controls, stove);
            } else if (blockEntity instanceof CuttingBoardBlockEntity board) {
                describeCuttingBoard(controls, board);
            } else if (blockEntity instanceof BasketBlockEntity basket) {
                describeBasket(controls, basket);
            }
            return List.copyOf(controls);
        } catch (Throwable t) {
            LOG.warn("describe() failed for {}; returning no controls", context.posString(), t);
            return List.of();
        }
    }

    @Override
    public ControlResult invoke(MachineContext context, String controlId, ControlAction action,
                                Map<String, Object> arguments) {
        return ControlRunner.run(providerId, context, controlId, action, () -> {
            if (context == null || controlId == null) {
                return ControlResult.fail(ControlCodes.INVALID_ARGS,
                        "A context and control id are required");
            }
            if (isIndicator(controlId)) {
                return ControlResult.fail(ControlCodes.READ_ONLY,
                        "Control '" + controlId + "' is read-only");
            }
            if (controlId.startsWith(PREFIX)) {
                return ControlResult.fail("GUI_UNSUPPORTED",
                        "Control '" + controlId + "' has no public server-side API in Farmer's"
                                + " Delight 1.2.x; cooking is automatic and item movement is"
                                + " menu-only");
            }
            return ControlResult.fail(ControlCodes.CONTROL_NOT_FOUND,
                    "Unknown Farmer's Delight control '" + controlId + "'");
        });
    }

    private void describeCookingPot(List<ControlDescriptor> controls, CookingPotBlockEntity pot) {
        ItemStackHandler inventory = pot.getInventory();
        ItemStack meal = pot.getMeal();
        ItemStack container = pot.getContainer();
        controls.add(indicator(POT_STATUS, "Cooking pot", meta(
                "machine", "cooking_pot",
                "heated", pot.isHeated(),
                "has_meal", meal != null && !meal.isEmpty(),
                "meal", itemId(meal),
                "meal_count", meal == null ? 0 : meal.getCount(),
                "container", itemId(container),
                "slots", inventory == null ? 0 : inventory.getSlots())));
        describeInventory(controls, POT_SLOT_PREFIX, inventory, "cooking_pot", true);
    }

    private void describeSkillet(List<ControlDescriptor> controls, SkilletBlockEntity skillet) {
        ItemStack stored = skillet.getStoredStack();
        controls.add(indicator(SKILLET_STATUS, "Skillet", meta(
                "machine", "skillet",
                "cooking", skillet.isCooking(),
                "heated", skillet.isHeated(),
                "has_item", skillet.hasStoredStack(),
                "item", itemId(stored),
                "count", stored == null ? 0 : stored.getCount())));
        controls.add(indicator(SKILLET_ITEM, "Skillet item", itemMeta(stored)));
    }

    private void describeStove(List<ControlDescriptor> controls, StoveBlockEntity stove) {
        ItemStackHandler inventory = stove.getInventory();
        controls.add(indicator(STOVE_STATUS, "Stove", meta(
                "machine", "stove",
                "blocked_above", stove.isStoveBlockedAbove(),
                "next_empty_slot", stove.getNextEmptySlot(),
                "slots", inventory == null ? 0 : inventory.getSlots())));
        describeInventory(controls, STOVE_SLOT_PREFIX, inventory, "stove", false);
    }

    private void describeCuttingBoard(List<ControlDescriptor> controls,
                                      CuttingBoardBlockEntity board) {
        ItemStack stored = board.getStoredItem();
        controls.add(indicator(BOARD_STATUS, "Cutting board", meta(
                "machine", "cutting_board",
                "empty", board.isEmpty(),
                "carving", board.isItemCarvingBoard(),
                "item", itemId(stored),
                "count", stored == null ? 0 : stored.getCount())));
        controls.add(indicator(BOARD_ITEM, "Cutting board item", itemMeta(stored)));
    }

    private void describeBasket(List<ControlDescriptor> controls, BasketBlockEntity basket) {
        controls.add(indicator(BASKET_STATUS, "Basket", meta(
                "machine", "basket",
                "slots", basket.getContainerSize(),
                "on_cooldown", basket.isOnCooldown(),
                "custom_cooldown", basket.isOnCustomCooldown())));
        for (int slot = 0; slot < Math.min(basket.getContainerSize(), MAX_SLOTS); slot++) {
            ItemStack stack = basket.getItem(slot);
            controls.add(indicator(BASKET_SLOT_PREFIX + slot, "Basket slot " + slot,
                    slotMeta(slot, "storage", stack)));
        }
    }

    private void describeInventory(List<ControlDescriptor> controls, String prefix,
                                   ItemStackHandler inventory, String machine,
                                   boolean cookingPot) {
        if (inventory == null) {
            return;
        }
        int slots = Math.min(inventory.getSlots(), MAX_SLOTS);
        for (int slot = 0; slot < slots; slot++) {
            ItemStack stack = inventory.getStackInSlot(slot);
            controls.add(indicator(prefix + slot, title(machine) + " slot " + slot,
                    slotMeta(slot, cookingPot ? role(slot) : "cooking", stack)));
        }
    }

    private static String role(int slot) {
        if (slot == CookingPotBlockEntity.MEAL_DISPLAY_SLOT) {
            return "meal_display";
        }
        if (slot == CookingPotBlockEntity.CONTAINER_SLOT) {
            return "container";
        }
        if (slot == CookingPotBlockEntity.OUTPUT_SLOT) {
            return "output";
        }
        return "ingredient";
    }

    private static boolean isIndicator(String controlId) {
        return POT_STATUS.equals(controlId) || SKILLET_STATUS.equals(controlId)
                || SKILLET_ITEM.equals(controlId) || STOVE_STATUS.equals(controlId)
                || BOARD_STATUS.equals(controlId) || BOARD_ITEM.equals(controlId)
                || BASKET_STATUS.equals(controlId) || controlId.endsWith(".status")
                || controlId.endsWith(".item") || controlId.contains(".slot.");
    }

    private static ControlDescriptor indicator(String id, String label,
                                               Map<String, String> metadata) {
        return new ControlDescriptor(id, label, ControlKind.INDICATOR, Set.of(),
                true, false, metadata);
    }

    private static Map<String, String> itemMeta(ItemStack stack) {
        return meta(
                "item", itemId(stack),
                "count", stack == null ? 0 : stack.getCount(),
                "empty", stack == null || stack.isEmpty());
    }

    private static Map<String, String> slotMeta(int slot, String role, ItemStack stack) {
        return meta(
                "slot", slot,
                "role", role,
                "item", itemId(stack),
                "count", stack == null ? 0 : stack.getCount(),
                "empty", stack == null || stack.isEmpty());
    }

    private static Map<String, String> meta(Object... values) {
        Map<String, String> metadata = new LinkedHashMap<>();
        for (int i = 0; i + 1 < values.length; i += 2) {
            metadata.put(String.valueOf(values[i]), String.valueOf(values[i + 1]));
        }
        return metadata;
    }

    private static String itemId(ItemStack stack) {
        return stack == null || stack.isEmpty() ? "empty"
                : BuiltInRegistries.ITEM.getKey(stack.getItem()).toString();
    }

    private static String blockId(Block block) {
        return block == null ? "unknown" : BuiltInRegistries.BLOCK.getKey(block).toString();
    }

    private static String title(String machine) {
        String[] parts = machine.split("_");
        StringBuilder title = new StringBuilder();
        for (String part : parts) {
            if (!title.isEmpty()) {
                title.append(' ');
            }
            title.append(part.substring(0, 1).toUpperCase()).append(part.substring(1));
        }
        return title.toString();
    }
}
