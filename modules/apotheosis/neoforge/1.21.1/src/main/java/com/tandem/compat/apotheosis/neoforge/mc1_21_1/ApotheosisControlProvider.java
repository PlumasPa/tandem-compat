package com.tandem.compat.apotheosis.neoforge.mc1_21_1;

import com.tandem.api.ControlAction;
import com.tandem.api.ControlDescriptor;
import com.tandem.api.ControlKind;
import com.tandem.api.ControlResult;
import com.tandem.api.MachineContext;
import com.tandem.api.MachineControlProvider;
import dev.shadowsoffire.apotheosis.affix.augmenting.AugmentingMenu;
import dev.shadowsoffire.apotheosis.affix.augmenting.AugmentingTableTile;
import dev.shadowsoffire.apotheosis.affix.reforging.ReforgingMenu;
import dev.shadowsoffire.apotheosis.affix.reforging.ReforgingTableTile;
import dev.shadowsoffire.apotheosis.affix.salvaging.SalvagingMenu;
import dev.shadowsoffire.apotheosis.affix.salvaging.SalvagingTableTile;
import dev.shadowsoffire.apotheosis.socket.gem.cutting.GemCuttingMenu;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.item.ItemStack;
import net.neoforged.neoforge.items.IItemHandler;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;

/**
 * Tandem controls for Apotheosis equipment tables (8.4.x, NeoForge 1.21.1).
 *
 * <p>Apotheosis exposes block-entity inventories through {@code IItemHandler} and performs the
 * actual table action through {@link net.minecraft.world.inventory.AbstractContainerMenu#clickMenuButton}.
 * Both are public server-side APIs. The adapter never clicks a {@code Screen}, reads/writes NBT or
 * forges a client packet.</p>
 *
 * <p>Controls:</p>
 * <ul>
 *   <li>{@code apotheosis.augmenting.slot.<n>} &mdash; read-only augmenting table inventory;</li>
 *   <li>{@code apotheosis.augmenting.upgrade.<i>} / {@code .reroll.<i>} &mdash; upgrade or reroll
 *       affix {@code i} (menu required);</li>
 *   <li>{@code apotheosis.reforging.slot.<n>} and {@code .rarity} / {@code .materials} /
 *       {@code .sigils} &mdash; read-only reforging state;</li>
 *   <li>{@code apotheosis.salvaging.slot.<n>} &mdash; read-only salvaging inventory;</li>
 *   <li>{@code apotheosis.salvaging.salvage_all} &mdash; salvage every input (menu required);</li>
 *   <li>{@code apotheosis.gemcutting.ready} / {@code .cut} &mdash; gem cutting readiness and
 *       execution (menu required).</li>
 * </ul>
 *
 * <p>Reforging itself is triggered by taking the result slot, which is a vanilla slot interaction,
 * not a menu button; the adapter exposes the live state and leaves the result-slot click to the
 * normal menu path.</p>
 */
final class ApotheosisControlProvider implements MachineControlProvider {
    private static final Logger LOG = LoggerFactory.getLogger("tandem-compat/apotheosis");
    private static final String PREFIX = "apotheosis.";
    private static final String AUGMENTING = PREFIX + "augmenting.";
    private static final String REFORGING = PREFIX + "reforging.";
    private static final String SALVAGING = PREFIX + "salvaging.";
    private static final String GEMCUTTING = PREFIX + "gemcutting.";

    private static final int MAX_SLOTS = 32;
    private static final Set<ControlAction> BUTTON_ACTIONS =
            Set.of(ControlAction.CLICK, ControlAction.SUBMIT, ControlAction.CUSTOM);

    private final String providerId;
    private final String targetModId;
    private final String adapterVersion;
    private final String compiledApiVersion;

    ApotheosisControlProvider(String providerId, String targetModId, String adapterVersion,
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
        if (context.blockEntity(AugmentingTableTile.class) != null
                || context.blockEntity(ReforgingTableTile.class) != null
                || context.blockEntity(SalvagingTableTile.class) != null) {
            return true;
        }
        // Gem cutting is menu-only: the table has no meaningful block entity state.
        return context.menu(GemCuttingMenu.class) != null;
    }

    @Override
    public List<ControlDescriptor> describe(MachineContext context) {
        if (context == null) {
            return List.of();
        }
        List<ControlDescriptor> controls = new ArrayList<>();
        try {
            AugmentingTableTile augmenting = context.blockEntity(AugmentingTableTile.class);
            if (augmenting != null) {
                addInventoryControls(controls, AUGMENTING, augmenting.getInventory());
                addAugmentingMenuControls(controls, context.menu(AugmentingMenu.class));
            }
            ReforgingTableTile reforging = context.blockEntity(ReforgingTableTile.class);
            if (reforging != null) {
                addInventoryControls(controls, REFORGING, reforging.getInventory());
                addReforgingMenuControls(controls, context.menu(ReforgingMenu.class));
            }
            SalvagingTableTile salvaging = context.blockEntity(SalvagingTableTile.class);
            if (salvaging != null) {
                addInventoryControls(controls, SALVAGING, salvaging.getItemHandler());
                addSalvagingMenuControls(controls, context.menu(SalvagingMenu.class));
            }
            GemCuttingMenu gemCutting = context.menu(GemCuttingMenu.class);
            if (gemCutting != null) {
                addGemCuttingMenuControls(controls, gemCutting);
            }
        } catch (RuntimeException error) {
            LOG.debug("Apotheosis describe skipped a broken table", error);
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
        ServerPlayer player = ServerGuard.actor(context, context.level(net.minecraft.server.level.ServerLevel.class));
        if (player == null) {
            return ControlResult.fail("NO_ACTOR", "AI player is not online");
        }
        try {
            if (controlId.startsWith(AUGMENTING)) {
                return invokeAugmenting(context, player, controlId);
            }
            if (controlId.startsWith(REFORGING)) {
                return ControlResult.fail("READ_ONLY",
                        "Reforging state is read-only; take the result slot to reforge");
            }
            if (controlId.startsWith(SALVAGING)) {
                return invokeSalvaging(context, player, controlId);
            }
            if (controlId.startsWith(GEMCUTTING)) {
                return invokeGemCutting(context, player, controlId);
            }
        } catch (RuntimeException error) {
            return ControlResult.fail("APOTHEOSIS_ERROR", describeError(error));
        }
        return ControlResult.fail("UNKNOWN_CONTROL",
                "Unknown Apotheosis control '" + controlId + "'");
    }

    // ------------------------------------------------------------------ describe

    private static void addInventoryControls(List<ControlDescriptor> controls, String prefix,
                                             IItemHandler inventory) {
        if (inventory == null) {
            return;
        }
        int slots = Math.min(MAX_SLOTS, inventory.getSlots());
        for (int index = 0; index < slots; index++) {
            ItemStack stack = inventory.getStackInSlot(index);
            Map<String, String> metadata = new LinkedHashMap<>();
            metadata.put("value", stack.isEmpty() ? ""
                    : BuiltInRegistries.ITEM.getKey(stack.getItem()).toString());
            metadata.put("amount", Integer.toString(stack.getCount()));
            metadata.put("index", Integer.toString(index));
            metadata.put("size", Integer.toString(inventory.getSlots()));
            controls.add(new ControlDescriptor(prefix + "slot." + index,
                    "Slot " + index, ControlKind.INDICATOR, Set.of(), true, false, metadata));
        }
    }

    private static void addAugmentingMenuControls(List<ControlDescriptor> controls,
                                                  AugmentingMenu menu) {
        if (menu == null) {
            return;
        }
        ItemStack main = menu.getMainItem();
        int affixes;
        try {
            affixes = AugmentingMenu.computeItemAffixes(main).size();
        } catch (RuntimeException ignored) {
            affixes = 0;
        }
        Map<String, String> mainMetadata = new LinkedHashMap<>();
        mainMetadata.put("value", main.isEmpty() ? ""
                : BuiltInRegistries.ITEM.getKey(main.getItem()).toString());
        mainMetadata.put("affixes", Integer.toString(affixes));
        controls.add(new ControlDescriptor(AUGMENTING + "main", "Augmenting item",
                ControlKind.INDICATOR, Set.of(), true, false, mainMetadata));
        for (int index = 0; index < affixes; index++) {
            Map<String, String> upgrade = new LinkedHashMap<>();
            upgrade.put("value", "");
            upgrade.put("index", Integer.toString(index));
            upgrade.put("cost", "sigils + levels");
            controls.add(new ControlDescriptor(AUGMENTING + "upgrade." + index,
                    "Upgrade affix " + index, ControlKind.BUTTON, BUTTON_ACTIONS, true, true,
                    upgrade));
            controls.add(new ControlDescriptor(AUGMENTING + "reroll." + index,
                    "Reroll affix " + index, ControlKind.BUTTON, BUTTON_ACTIONS, true, true,
                    new LinkedHashMap<>(upgrade)));
        }
    }

    private static void addReforgingMenuControls(List<ControlDescriptor> controls,
                                                  ReforgingMenu menu) {
        if (menu == null) {
            return;
        }
        controls.add(indicator(REFORGING + "rarity", "Selected rarity",
                menu.getRarity() == null ? "" : String.valueOf(menu.getRarity())));
        controls.add(indicator(REFORGING + "materials", "Material count",
                Integer.toString(menu.getMatCount())));
        controls.add(indicator(REFORGING + "sigils", "Sigil count",
                Integer.toString(menu.getSigilCount())));
    }

    private static void addSalvagingMenuControls(List<ControlDescriptor> controls,
                                                  SalvagingMenu menu) {
        if (menu == null) {
            return;
        }
        Map<String, String> metadata = new LinkedHashMap<>();
        metadata.put("value", "");
        metadata.put("action", "salvage all input slots");
        controls.add(new ControlDescriptor(SALVAGING + "salvage_all", "Salvage all",
                ControlKind.BUTTON, BUTTON_ACTIONS, true, true, metadata));
    }

    private static void addGemCuttingMenuControls(List<ControlDescriptor> controls,
                                                   GemCuttingMenu menu) {
        boolean ready = isValid(menu, GemCuttingMenu.BASE_SLOT, GemCuttingMenu.TOP_SLOT,
                GemCuttingMenu.LEFT_SLOT, GemCuttingMenu.RIGHT_SLOT);
        controls.add(indicator(GEMCUTTING + "ready", "Gem cutting ready",
                Boolean.toString(ready)));
        Map<String, String> metadata = new LinkedHashMap<>();
        metadata.put("value", "");
        controls.add(new ControlDescriptor(GEMCUTTING + "cut", "Cut gem",
                ControlKind.BUTTON, BUTTON_ACTIONS, ready, true, metadata));
    }

    // ------------------------------------------------------------------ invoke

    private static ControlResult invokeAugmenting(MachineContext context, ServerPlayer player,
                                                  String controlId) {
        if ((AUGMENTING + "main").equals(controlId)
                || controlId.startsWith(AUGMENTING + "slot.")) {
            return ControlResult.fail("READ_ONLY", "Augmenting table contents are read-only");
        }
        AugmentingMenu menu = context.menu(AugmentingMenu.class);
        if (menu == null) {
            return ControlResult.fail("MENU_NOT_OPEN",
                    "Open the augmenting table menu to upgrade or reroll affixes");
        }
        String suffix = controlId.substring(AUGMENTING.length());
        boolean reroll;
        int index;
        if (suffix.startsWith("upgrade.")) {
            reroll = false;
            index = parseIndex(suffix.substring("upgrade.".length()));
        } else if (suffix.startsWith("reroll.")) {
            reroll = true;
            index = parseIndex(suffix.substring("reroll.".length()));
        } else {
            return ControlResult.fail("UNKNOWN_CONTROL",
                    "Unknown Apotheosis augmenting control '" + controlId + "'");
        }
        if (index < 0) {
            return ControlResult.fail("BAD_VALUE", "Expected an affix index");
        }
        int button = (index << 1) | (reroll ? AugmentingMenu.REROLL : AugmentingMenu.UPGRADE);
        boolean applied = menu.clickMenuButton(player, button);
        if (!applied) {
            return ControlResult.fail("ACTION_REJECTED",
                    "Apotheosis rejected the " + (reroll ? "reroll" : "upgrade")
                            + " (missing item, sigils or levels?)");
        }
        Map<String, Object> data = new LinkedHashMap<>();
        data.put("control", controlId);
        data.put("index", index);
        data.put("action", reroll ? "reroll" : "upgrade");
        return ControlResult.ok((reroll ? "rerolled" : "upgraded") + " affix " + index, data);
    }

    private static ControlResult invokeSalvaging(MachineContext context, ServerPlayer player,
                                                 String controlId) {
        if (controlId.startsWith(SALVAGING + "slot.")) {
            return ControlResult.fail("READ_ONLY", "Salvaging table contents are read-only");
        }
        if (!(SALVAGING + "salvage_all").equals(controlId)) {
            return ControlResult.fail("UNKNOWN_CONTROL",
                    "Unknown Apotheosis salvaging control '" + controlId + "'");
        }
        SalvagingMenu menu = context.menu(SalvagingMenu.class);
        if (menu == null) {
            return ControlResult.fail("MENU_NOT_OPEN",
                    "Open the salvaging table menu to salvage items");
        }
        boolean applied = menu.clickMenuButton(player, 0);
        if (!applied) {
            return ControlResult.fail("ACTION_REJECTED",
                    "Apotheosis rejected the salvage action");
        }
        Map<String, Object> data = new LinkedHashMap<>();
        data.put("control", controlId);
        return ControlResult.ok("salvaged all valid inputs", data);
    }

    private static ControlResult invokeGemCutting(MachineContext context, ServerPlayer player,
                                                   String controlId) {
        if ((GEMCUTTING + "ready").equals(controlId)) {
            return ControlResult.fail("READ_ONLY", "Gem cutting readiness is read-only");
        }
        if (!(GEMCUTTING + "cut").equals(controlId)) {
            return ControlResult.fail("UNKNOWN_CONTROL",
                    "Unknown Apotheosis gem cutting control '" + controlId + "'");
        }
        GemCuttingMenu menu = context.menu(GemCuttingMenu.class);
        if (menu == null) {
            return ControlResult.fail("MENU_NOT_OPEN",
                    "Open the gem cutting menu to cut a gem");
        }
        boolean applied = menu.clickMenuButton(player, 0);
        if (!applied) {
            return ControlResult.fail("ACTION_REJECTED",
                    "Apotheosis rejected the cut (missing base, top, sides or dust?)");
        }
        Map<String, Object> data = new LinkedHashMap<>();
        data.put("control", controlId);
        return ControlResult.ok("gem cut", data);
    }

    // ------------------------------------------------------------------ helpers

    private static boolean isValid(GemCuttingMenu menu, int... slots) {
        try {
            for (int slot : slots) {
                if (slot < 0 || slot >= menu.slots.size()) {
                    return false;
                }
            }
            return menu.isValidBase(menu.getSlot(GemCuttingMenu.BASE_SLOT).getItem())
                    && menu.isValidTop(menu.getSlot(GemCuttingMenu.TOP_SLOT).getItem())
                    && menu.isValidLeft(menu.getSlot(GemCuttingMenu.LEFT_SLOT).getItem())
                    && menu.isValidRight(menu.getSlot(GemCuttingMenu.RIGHT_SLOT).getItem());
        } catch (RuntimeException ignored) {
            return false;
        }
    }

    private static ControlDescriptor indicator(String id, String label, String value) {
        Map<String, String> metadata = new LinkedHashMap<>();
        metadata.put("value", value);
        return new ControlDescriptor(id, label, ControlKind.INDICATOR, Set.of(), true, false,
                metadata);
    }

    private static int parseIndex(String raw) {
        try {
            return Integer.parseInt(raw.trim());
        } catch (NumberFormatException error) {
            return -1;
        }
    }

    private static String describeError(RuntimeException error) {
        return error.getClass().getSimpleName()
                + (error.getMessage() == null ? "" : ": " + error.getMessage());
    }
}
