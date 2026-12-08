package com.tandem.compat.farmersdelight.neoforge.mc1_21_1;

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
import net.minecraft.world.item.crafting.RecipeHolder;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.neoforged.neoforge.items.IItemHandler;
import vectorwing.farmersdelight.common.block.entity.CookingPotBlockEntity;
import vectorwing.farmersdelight.common.block.entity.CuttingBoardBlockEntity;
import vectorwing.farmersdelight.common.block.entity.container.CookingPotMenu;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;

/**
 * Tandem controls for Farmer's Delight (1.2.x, NeoForge 1.21.1).
 *
 * <p>The cooking pot is a real {@link CookingPotMenu} backed by a
 * {@link CookingPotBlockEntity}; the cutting board is a menu-less block entity. Both expose
 * public server-side inventories, so slot reads and cutting-board actions never touch a
 * client {@code Screen} and never write NBT directly.</p>
 *
 * <p>Controls:</p>
 * <ul>
 *   <li>{@code farmersdelight.cookingpot.slot.<n>} &mdash; read-only inventory with a role label
 *       ({@code input}, {@code meal}, {@code container}, {@code output});</li>
 *   <li>{@code farmersdelight.cookingpot.heated}, {@code .progress} (menu only),
 *       {@code .recipe}, {@code .meal}, {@code .container} &mdash; read-only state;</li>
 *   <li>{@code farmersdelight.cuttingboard.stored}, {@code .empty}, {@code .carving} &mdash;
 *       read-only board state;</li>
 *   <li>{@code farmersdelight.cuttingboard.put} ({@code item=<id>}),
 *       {@code .take}, {@code .cut} &mdash; move a real item from the AI player's inventory to the
 *       board, take the stored item back, or use the held tool through the public
 *       {@link CuttingBoardBlockEntity#processStoredItemUsingTool(ItemStack, net.minecraft.world.entity.player.Player)}
 *       path. The world recipe is executed by Farmer's Delight itself.</li>
 * </ul>
 */
final class FarmersDelightControlProvider implements MachineControlProvider {
    private static final String PREFIX = "farmersdelight.";
    private static final String POT = PREFIX + "cookingpot.";
    private static final String BOARD = PREFIX + "cuttingboard.";

    private static final Set<ControlAction> BUTTON_ACTIONS =
            Set.of(ControlAction.CLICK, ControlAction.SUBMIT, ControlAction.CUSTOM);
    private static final Set<ControlAction> TEXT_ACTIONS =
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
        if (context == null) {
            return false;
        }
        BlockEntity blockEntity = context.blockEntity(BlockEntity.class);
        return blockEntity instanceof CookingPotBlockEntity
                || blockEntity instanceof CuttingBoardBlockEntity;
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
            if (blockEntity instanceof CookingPotBlockEntity pot) {
                addCookingPot(controls, context, pot);
            } else if (blockEntity instanceof CuttingBoardBlockEntity board) {
                addCuttingBoard(controls, board);
            }
        } catch (RuntimeException ignored) {
            // A single broken component must not hide the rest of the block.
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
            return ControlResult.fail("FARMERSDELIGHT_NO_BLOCK_ENTITY",
                    "Block entity is not a Farmer's Delight cooking pot or cutting board");
        }
        Map<String, Object> args = arguments == null ? Map.of() : arguments;
        try {
            if (controlId.startsWith(POT)) {
                return ControlResult.fail("READ_ONLY",
                        "Cooking pot contents and progress are read-only; use the normal "
                                + "container slot actions to move items");
            }
            if (controlId.startsWith(BOARD)) {
                if (!(blockEntity instanceof CuttingBoardBlockEntity board)) {
                    return ControlResult.fail("FARMERSDELIGHT_NOT_CUTTING_BOARD",
                            "This block entity is not a Farmer's Delight cutting board");
                }
                return invokeCuttingBoard(context, board, controlId, args);
            }
        } catch (RuntimeException error) {
            return ControlResult.fail("FARMERSDELIGHT_ERROR",
                    error.getClass().getSimpleName()
                            + (error.getMessage() == null ? "" : ": " + error.getMessage()));
        }
        return ControlResult.fail("UNKNOWN_CONTROL",
                "Unknown Farmer's Delight control '" + controlId + "'");
    }

    // ------------------------------------------------------------------ cooking pot

    private static void addCookingPot(List<ControlDescriptor> controls, MachineContext context,
                                      CookingPotBlockEntity pot) {
        IItemHandler inventory = pot.getInventory();
        if (inventory != null) {
            int slots = inventory.getSlots();
            for (int index = 0; index < slots; index++) {
                ItemStack stack = inventory.getStackInSlot(index);
                Map<String, String> metadata = new LinkedHashMap<>();
                metadata.put("value", stack.isEmpty() ? ""
                        : BuiltInRegistries.ITEM.getKey(stack.getItem()).toString());
                metadata.put("amount", Integer.toString(stack.getCount()));
                metadata.put("index", Integer.toString(index));
                metadata.put("size", Integer.toString(slots));
                metadata.put("role", role(index));
                controls.add(new ControlDescriptor(POT + "slot." + index,
                        "Cooking pot slot " + index + " (" + role(index) + ")",
                        ControlKind.INDICATOR, Set.of(), true, false, metadata));
            }
        }

        Map<String, String> heated = new LinkedHashMap<>();
        heated.put("value", Boolean.toString(pot.isHeated()));
        heated.put("options", "true,false");
        controls.add(new ControlDescriptor(POT + "heated", "Cooking pot heated",
                ControlKind.INDICATOR, Set.of(), true, false, heated));

        CookingPotMenu menu = context.menu(CookingPotMenu.class);
        if (menu != null) {
            Map<String, String> progress = new LinkedHashMap<>();
            progress.put("value", Integer.toString(menu.getCookProgressionScaled()));
            progress.put("min", "0");
            progress.put("max", "100");
            progress.put("unit", "%");
            controls.add(new ControlDescriptor(POT + "progress", "Cooking progress",
                    ControlKind.INDICATOR, Set.of(), true, false, progress));
        }

        controls.add(stackIndicator(POT + "meal", "Cooking pot meal", pot.getMeal()));
        controls.add(stackIndicator(POT + "container", "Cooking pot container",
                pot.getContainer()));

        RecipeHolder<?> used = pot.getRecipeUsed();
        Map<String, String> recipe = new LinkedHashMap<>();
        recipe.put("value", used == null ? "" : used.id().toString());
        controls.add(new ControlDescriptor(POT + "recipe", "Last cooking recipe",
                ControlKind.INDICATOR, Set.of(), true, false, recipe));
    }

    private static String role(int index) {
        if (index == CookingPotBlockEntity.MEAL_DISPLAY_SLOT) {
            return "meal";
        }
        if (index == CookingPotBlockEntity.CONTAINER_SLOT) {
            return "container";
        }
        if (index == CookingPotBlockEntity.OUTPUT_SLOT) {
            return "output";
        }
        return "input";
    }

    private static ControlDescriptor stackIndicator(String id, String label, ItemStack stack) {
        Map<String, String> metadata = new LinkedHashMap<>();
        metadata.put("value", stack == null || stack.isEmpty() ? ""
                : BuiltInRegistries.ITEM.getKey(stack.getItem()).toString());
        metadata.put("amount", Integer.toString(stack == null ? 0 : stack.getCount()));
        return new ControlDescriptor(id, label, ControlKind.INDICATOR, Set.of(), true, false,
                metadata);
    }

    // ------------------------------------------------------------------ cutting board

    private static void addCuttingBoard(List<ControlDescriptor> controls,
                                        CuttingBoardBlockEntity board) {
        boolean empty = board.isEmpty();
        ItemStack stored = board.getStoredItem();
        controls.add(stackIndicator(BOARD + "stored", "Cutting board item", stored));

        Map<String, String> emptyMetadata = new LinkedHashMap<>();
        emptyMetadata.put("value", Boolean.toString(empty));
        emptyMetadata.put("options", "true,false");
        controls.add(new ControlDescriptor(BOARD + "empty", "Cutting board empty",
                ControlKind.INDICATOR, Set.of(), true, false, emptyMetadata));

        Map<String, String> carving = new LinkedHashMap<>();
        carving.put("value", Boolean.toString(board.isItemCarvingBoard()));
        carving.put("options", "true,false");
        controls.add(new ControlDescriptor(BOARD + "carving", "Tool carving in progress",
                ControlKind.INDICATOR, Set.of(), true, false, carving));

        Map<String, String> put = new LinkedHashMap<>();
        put.put("value", "");
        put.put("options", "item_id");
        put.put("action", "put");
        controls.add(new ControlDescriptor(BOARD + "put", "Place one item on the board",
                ControlKind.TEXT_FIELD, TEXT_ACTIONS, empty, false, put));

        Map<String, String> take = new LinkedHashMap<>();
        take.put("value", "");
        take.put("action", "take");
        controls.add(new ControlDescriptor(BOARD + "take", "Take the board item",
                ControlKind.BUTTON, BUTTON_ACTIONS, !empty, false, take));

        Map<String, String> cut = new LinkedHashMap<>();
        cut.put("value", "");
        cut.put("action", "use held tool");
        controls.add(new ControlDescriptor(BOARD + "cut", "Cut with the held tool",
                ControlKind.BUTTON, BUTTON_ACTIONS, !empty && !board.isItemCarvingBoard(),
                true, cut));
    }

    private ControlResult invokeCuttingBoard(MachineContext context, CuttingBoardBlockEntity board,
                                             String controlId, Map<String, Object> args) {
        ServerLevel level = context.level(ServerLevel.class);
        ServerPlayer player = ServerGuard.actor(context, level);
        if (player == null) {
            return ControlResult.fail("NO_ACTOR", "AI player is not online");
        }
        String suffix = controlId.substring(BOARD.length());
        switch (suffix) {
            case "stored", "empty", "carving" -> {
                return ControlResult.fail("READ_ONLY", "Cutting board state is read-only");
            }
            case "put" -> {
                if (!board.isEmpty()) {
                    return ControlResult.fail("BOARD_OCCUPIED",
                            "The cutting board already holds an item");
                }
                String text = firstString(args, "value", "text", "item", "id");
                ResourceLocation id = text == null ? null : ResourceLocation.tryParse(text.trim());
                if (id == null) {
                    return ControlResult.fail("BAD_VALUE", "An item id is required");
                }
                ItemStack found = takeOneFromInventory(player, id);
                if (found.isEmpty()) {
                    return ControlResult.fail("ITEM_NOT_FOUND",
                            "The AI player has no " + id + " to place");
                }
                if (!board.addItem(found)) {
                    giveBack(player, found);
                    return ControlResult.fail("ACTION_REJECTED",
                            "Farmer's Delight rejected the item on this board");
                }
                board.setChanged();
                Map<String, Object> data = new LinkedHashMap<>();
                data.put("control", controlId);
                data.put("item", id.toString());
                return ControlResult.ok("placed " + id + " on the cutting board", data);
            }
            case "take" -> {
                ItemStack taken = board.removeItem();
                if (taken.isEmpty()) {
                    return ControlResult.fail("BOARD_EMPTY", "The cutting board is empty");
                }
                giveBack(player, taken);
                board.setChanged();
                Map<String, Object> data = new LinkedHashMap<>();
                data.put("control", controlId);
                data.put("item", BuiltInRegistries.ITEM.getKey(taken.getItem()).toString());
                return ControlResult.ok("took the cutting board item", data);
            }
            case "cut" -> {
                if (board.isEmpty()) {
                    return ControlResult.fail("BOARD_EMPTY", "The cutting board is empty");
                }
                ItemStack tool = player.getMainHandItem();
                if (tool.isEmpty()) {
                    return ControlResult.fail("NO_TOOL",
                            "The AI player must hold a tool to cut board contents");
                }
                boolean processed = board.processStoredItemUsingTool(tool, player);
                if (!processed) {
                    return ControlResult.fail("ACTION_REJECTED",
                            "Farmer's Delight rejected the cut (wrong tool or no matching "
                                    + "cutting recipe)");
                }
                board.setChanged();
                Map<String, Object> data = new LinkedHashMap<>();
                data.put("control", controlId);
                data.put("tool", BuiltInRegistries.ITEM.getKey(tool.getItem()).toString());
                data.put("recipe", "farmer's delight cutting board");
                return ControlResult.ok("cut the board item with the held tool", data);
            }
            default -> {
                return ControlResult.fail("UNKNOWN_CONTROL",
                        "Unknown Farmer's Delight cutting board control '" + controlId + "'");
            }
        }
    }

    private static ItemStack takeOneFromInventory(ServerPlayer player, ResourceLocation id) {
        for (ItemStack stack : player.getInventory().items) {
            if (!stack.isEmpty() && id.equals(BuiltInRegistries.ITEM.getKey(stack.getItem()))) {
                ItemStack one = stack.copyWithCount(1);
                stack.shrink(1);
                return one;
            }
        }
        return ItemStack.EMPTY;
    }

    private static void giveBack(ServerPlayer player, ItemStack stack) {
        if (stack.isEmpty()) {
            return;
        }
        if (!player.getInventory().add(stack)) {
            player.drop(stack, false);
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
}
