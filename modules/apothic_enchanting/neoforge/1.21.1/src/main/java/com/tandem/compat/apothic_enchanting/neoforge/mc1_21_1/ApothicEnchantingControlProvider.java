package com.tandem.compat.apothic_enchanting.neoforge.mc1_21_1;

import com.tandem.api.ControlAction;
import com.tandem.api.ControlDescriptor;
import com.tandem.api.ControlKind;
import com.tandem.api.ControlResult;
import com.tandem.api.MachineContext;
import com.tandem.api.MachineControlProvider;
import dev.shadowsoffire.apothic_enchanting.library.EnchLibraryTile;
import dev.shadowsoffire.apothic_enchanting.objects.FilteringShelfBlock;
import dev.shadowsoffire.apothic_enchanting.table.ApothEnchantmentMenu;
import dev.shadowsoffire.apothic_enchanting.table.EnchantmentTableStats;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Holder;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.enchantment.Enchantment;
import net.minecraft.world.level.block.entity.BlockEntity;
import it.unimi.dsi.fastutil.objects.Object2IntMap;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;

/**
 * Tandem controls for Apothic Enchanting (1.5.x, NeoForge 1.21.1).
 *
 * <p>The enchanting table is menu-backed: vanilla's enchanting-table block has no block entity,
 * so statistics are gathered with the public {@link EnchantmentTableStats} API and enchanting is
 * performed with {@link ApothEnchantmentMenu#clickMenuButton}. Enchantment libraries expose their
 * stored points through the public tile API, and the filtering shelf exposes its books through
 * {@code getBooks()}.</p>
 *
 * <p>Controls:</p>
 * <ul>
 *   <li>{@code apothic_enchanting.table.eterna|quanta|arcana|clues|stable|treasure} &mdash;
 *       read-only enchanting stats at the table position;</li>
 *   <li>{@code apothic_enchanting.table.enchant.<0..2>} &mdash; apply an enchantment offer
 *       (menu required);</li>
 *   <li>{@code apothic_enchanting.library.enchants} and
 *       {@code apothic_enchanting.library.points.<enchantment>} &mdash; stored enchantment
 *       points;</li>
 *   <li>{@code apothic_enchanting.shelf.book.<n>} &mdash; filtering shelf contents.</li>
 * </ul>
 *
 * <p>No NBT is written and no client packet is forged. Applying an enchantment is destructive
 * because it consumes the offered level cost and the item's enchantability budget.</p>
 */
final class ApothicEnchantingControlProvider implements MachineControlProvider {
    private static final String PREFIX = "apothic_enchanting.";
    private static final String TABLE = PREFIX + "table.";
    private static final String LIBRARY = PREFIX + "library.";
    private static final String SHELF = PREFIX + "shelf.";

    private static final int MAX_ENTRIES = 32;
    private static final Set<ControlAction> BUTTON_ACTIONS =
            Set.of(ControlAction.CLICK, ControlAction.SUBMIT, ControlAction.CUSTOM);

    private final String providerId;
    private final String targetModId;
    private final String adapterVersion;
    private final String compiledApiVersion;

    ApothicEnchantingControlProvider(String providerId, String targetModId, String adapterVersion,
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
        if (context.menu(ApothEnchantmentMenu.class) != null) {
            return true;
        }
        if ("minecraft:enchanting_table".equals(context.blockId())) {
            return true;
        }
        BlockEntity blockEntity = context.blockEntity(BlockEntity.class);
        return blockEntity instanceof EnchLibraryTile
                || blockEntity instanceof FilteringShelfBlock.FilteringShelfTile;
    }

    @Override
    public List<ControlDescriptor> describe(MachineContext context) {
        if (context == null) {
            return List.of();
        }
        List<ControlDescriptor> controls = new ArrayList<>();
        try {
            BlockEntity blockEntity = context.blockEntity(BlockEntity.class);
            if (blockEntity instanceof EnchLibraryTile library) {
                addLibraryControls(controls, library);
            } else if (blockEntity instanceof FilteringShelfBlock.FilteringShelfTile shelf) {
                addShelfControls(controls, shelf);
            } else if (isEnchantingTable(context)) {
                addTableControls(controls, context);
            }
        } catch (RuntimeException ignored) {
            // A single broken component must not hide the rest of the controls.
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
        if (controlId.startsWith(TABLE)) {
            return invokeTable(context, controlId);
        }
        if (controlId.startsWith(LIBRARY) || controlId.startsWith(SHELF)) {
            return ControlResult.fail("READ_ONLY", "Enchantment storage is read-only");
        }
        return ControlResult.fail("UNKNOWN_CONTROL",
                "Unknown Apothic Enchanting control '" + controlId + "'");
    }

    // ------------------------------------------------------------------ table

    private static void addTableControls(List<ControlDescriptor> controls, MachineContext context) {
        EnchantmentTableStats stats = stats(context);
        if (stats != null) {
            controls.add(indicator(TABLE + "eterna", "Eterna",
                    String.format(Locale.ROOT, "%.1f", stats.eterna())));
            controls.add(indicator(TABLE + "quanta", "Quanta",
                    String.format(Locale.ROOT, "%.1f%%", stats.quanta())));
            controls.add(indicator(TABLE + "arcana", "Arcana",
                    String.format(Locale.ROOT, "%.1f", stats.arcana())));
            controls.add(indicator(TABLE + "clues", "Clues", Integer.toString(stats.clues())));
            controls.add(indicator(TABLE + "stable", "Stable", Boolean.toString(stats.stable())));
            controls.add(indicator(TABLE + "treasure", "Treasure",
                    Boolean.toString(stats.treasure())));
        }
        boolean menuOpen = context.menu(ApothEnchantmentMenu.class) != null;
        for (int slot = 0; slot < 3; slot++) {
            Map<String, String> metadata = new LinkedHashMap<>();
            metadata.put("value", "");
            metadata.put("slot", Integer.toString(slot));
            metadata.put("menu", menuOpen ? "open" : "closed");
            controls.add(new ControlDescriptor(TABLE + "enchant." + slot,
                    "Apply enchantment " + (slot + 1), ControlKind.BUTTON, BUTTON_ACTIONS,
                    menuOpen, true, metadata));
        }
    }

    private static ControlResult invokeTable(MachineContext context, String controlId) {
        if (!controlId.startsWith(TABLE + "enchant.")) {
            return ControlResult.fail("READ_ONLY", "Enchanting statistics are read-only");
        }
        ApothEnchantmentMenu menu = context.menu(ApothEnchantmentMenu.class);
        if (menu == null) {
            return ControlResult.fail("MENU_NOT_OPEN",
                    "Open the Apothic Enchanting table menu to apply an enchantment");
        }
        int slot = parseIndex(controlId.substring((TABLE + "enchant.").length()));
        if (slot < 0 || slot > 2) {
            return ControlResult.fail("BAD_VALUE", "Enchantment slot must be 0, 1 or 2");
        }
        ServerLevel level = context.level(ServerLevel.class);
        ServerPlayer player = ServerGuard.actor(context, level);
        if (player == null) {
            return ControlResult.fail("NO_ACTOR", "AI player is not online");
        }
        boolean applied = menu.clickMenuButton(player, slot);
        if (!applied) {
            return ControlResult.fail("ACTION_REJECTED",
                    "Apothic Enchanting rejected the offer (lapis, levels or a valid item?)");
        }
        Map<String, Object> data = new LinkedHashMap<>();
        data.put("control", controlId);
        data.put("slot", slot);
        return ControlResult.ok("applied enchantment offer " + slot, data);
    }

    private static boolean isEnchantingTable(MachineContext context) {
        if (context.menu(ApothEnchantmentMenu.class) != null) {
            return true;
        }
        return "minecraft:enchanting_table".equals(context.blockId());
    }

    private static EnchantmentTableStats stats(MachineContext context) {
        ServerLevel level = context.level(ServerLevel.class);
        if (level == null) {
            return null;
        }
        try {
            return EnchantmentTableStats.gatherStats(level,
                    new BlockPos(context.x(), context.y(), context.z()), 0);
        } catch (RuntimeException error) {
            return null;
        }
    }

    // ------------------------------------------------------------------ library

    private static void addLibraryControls(List<ControlDescriptor> controls,
                                           EnchLibraryTile library) {
        Object2IntMap<Holder<Enchantment>> points = library.getPointsMap();
        controls.add(indicator(LIBRARY + "enchants", "Stored enchantments",
                Integer.toString(points == null ? 0 : points.size())));
        if (points == null) {
            return;
        }
        int count = 0;
        for (Object2IntMap.Entry<Holder<Enchantment>> entry : points.object2IntEntrySet()) {
            if (count++ >= MAX_ENTRIES) {
                break;
            }
            String enchantment = enchantmentId(entry.getKey());
            Map<String, String> metadata = new LinkedHashMap<>();
            metadata.put("value", Integer.toString(entry.getIntValue()));
            metadata.put("enchantment", enchantment);
            metadata.put("unit", "points");
            controls.add(new ControlDescriptor(LIBRARY + "points." + enchantment,
                    "Points " + enchantment, ControlKind.INDICATOR, Set.of(), true, false,
                    metadata));
        }
    }

    private static String enchantmentId(Holder<Enchantment> holder) {
        if (holder == null) {
            return "unknown";
        }
        return holder.unwrapKey()
                .map(ResourceKey::location)
                .map(Object::toString)
                .orElseGet(() -> holder.toString());
    }

    // ------------------------------------------------------------------ shelf

    private static void addShelfControls(List<ControlDescriptor> controls,
                                         FilteringShelfBlock.FilteringShelfTile shelf) {
        List<ItemStack> books = shelf.getBooks();
        if (books == null) {
            return;
        }
        for (int index = 0; index < books.size(); index++) {
            ItemStack stack = books.get(index);
            Map<String, String> metadata = new LinkedHashMap<>();
            metadata.put("value", stack.isEmpty() ? ""
                    : BuiltInRegistries.ITEM.getKey(stack.getItem()).toString());
            metadata.put("amount", Integer.toString(stack.getCount()));
            metadata.put("index", Integer.toString(index));
            metadata.put("size", Integer.toString(books.size()));
            controls.add(new ControlDescriptor(SHELF + "book." + index, "Shelf book " + index,
                    ControlKind.INDICATOR, Set.of(), true, false, metadata));
        }
    }

    // ------------------------------------------------------------------ helpers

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
}
