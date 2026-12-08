package com.tandem.compat.naturesaura.neoforge.mc1_21_1;

import com.tandem.api.ControlAction;
import com.tandem.api.ControlCodes;
import com.tandem.api.ControlDescriptor;
import com.tandem.api.ControlKind;
import com.tandem.api.ControlResult;
import com.tandem.api.MachineContext;
import com.tandem.api.MachineControlProvider;
import de.ellpeck.naturesaura.blocks.tiles.BlockEntityAuraBloom;
import de.ellpeck.naturesaura.blocks.tiles.BlockEntityFlowerGenerator;
import de.ellpeck.naturesaura.blocks.tiles.BlockEntityImpl;
import de.ellpeck.naturesaura.blocks.tiles.BlockEntityMossGenerator;
import de.ellpeck.naturesaura.blocks.tiles.BlockEntityNatureAltar;
import de.ellpeck.naturesaura.blocks.tiles.BlockEntityOakGenerator;
import de.ellpeck.naturesaura.blocks.tiles.BlockEntityOfferingTable;
import de.ellpeck.naturesaura.blocks.tiles.BlockEntityWoodStand;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.neoforged.neoforge.items.ItemStackHandler;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;

/**
 * Tandem controls for Nature's Aura 41.x (NeoForge 1.21.1).
 *
 * <p>Uses only public fields and methods: the altar's {@link BlockEntityNatureAltar#container}
 * aura store, the public {@link ItemStackHandler} inventories of the altar, offering table and
 * wood stand, and the public generator flags. Item IO is a direct, transactional
 * {@code simulate -> execute} call on the same handler the block exposes to hoppers; no NBT is
 * read or written and no GUI packet is forged.</p>
 *
 * <p>The altar craft itself is triggered by inserting the offering item into its public
 * inventory, which is exactly what a player or hopper does, so no synthetic "start" control is
 * needed. Tree rituals are started by the sapling/ritual item and are not controllable by id
 * from a public server method; such requests return {@code GUI_UNSUPPORTED}.</p>
 */
final class NaturesAuraControlProvider implements MachineControlProvider {
    private static final Logger LOG = LoggerFactory.getLogger("tandem-compat/naturesaura");
    private static final String MOD_ID = "naturesaura";
    private static final String PREFIX = MOD_ID + ".";

    private static final String ALTAR_STATUS = PREFIX + "altar.status";
    private static final String ALTAR_ITEM = PREFIX + "altar.slot";
    private static final String ALTAR_INSERT = PREFIX + "altar.insert";
    private static final String ALTAR_EXTRACT = PREFIX + "altar.extract";
    private static final String OFFERING_STATUS = PREFIX + "offering.status";
    private static final String OFFERING_ITEM = PREFIX + "offering.slot";
    private static final String OFFERING_INSERT = PREFIX + "offering.insert";
    private static final String OFFERING_EXTRACT = PREFIX + "offering.extract";
    private static final String STAND_STATUS = PREFIX + "wood_stand.status";
    private static final String STAND_ITEM = PREFIX + "wood_stand.slot";
    private static final String STAND_INSERT = PREFIX + "wood_stand.insert";
    private static final String STAND_EXTRACT = PREFIX + "wood_stand.extract";
    private static final String BLOOM_STATUS = PREFIX + "aura_bloom.status";
    private static final String GENERATOR_STATUS = PREFIX + "generator.status";

    private static final Set<ControlAction> CLICK = Set.of(ControlAction.CLICK);
    private static final Set<ControlAction> SUBMIT = Set.of(ControlAction.SUBMIT,
            ControlAction.SET_VALUE, ControlAction.CLICK);

    private final String providerId;
    private final String targetModId;
    private final String adapterVersion;
    private final String compiledApiVersion;

    NaturesAuraControlProvider(String providerId, String targetModId, String adapterVersion,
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
            return blockEntity instanceof BlockEntityNatureAltar
                    || blockEntity instanceof BlockEntityOfferingTable
                    || blockEntity instanceof BlockEntityWoodStand
                    || blockEntity instanceof BlockEntityAuraBloom
                    || blockEntity instanceof BlockEntityFlowerGenerator
                    || blockEntity instanceof BlockEntityMossGenerator
                    || blockEntity instanceof BlockEntityOakGenerator;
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
            if (blockEntity instanceof BlockEntityNatureAltar altar) {
                describeAltar(controls, altar);
            } else if (blockEntity instanceof BlockEntityOfferingTable table) {
                describeInventory(controls, table.items, "offering", "offering",
                        OFFERING_STATUS, OFFERING_ITEM, OFFERING_INSERT, OFFERING_EXTRACT);
            } else if (blockEntity instanceof BlockEntityWoodStand stand) {
                describeInventory(controls, stand.items, "wood_stand", "ritual stand",
                        STAND_STATUS, STAND_ITEM, STAND_INSERT, STAND_EXTRACT);
            } else if (blockEntity instanceof BlockEntityAuraBloom bloom) {
                controls.add(indicator(BLOOM_STATUS, "Aura bloom", meta(
                        "machine", "aura_bloom",
                        "just_generated", bloom.justGenerated,
                        "redstone_power", bloom.redstonePower)));
            } else if (blockEntity instanceof BlockEntityImpl generator) {
                controls.add(indicator(GENERATOR_STATUS, "Aura generator", meta(
                        "machine", blockId(blockEntity),
                        "redstone_power", generator.redstonePower,
                        "wants_limit_remover", generator.wantsLimitRemover())));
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

            BlockEntity blockEntity = context.blockEntity(BlockEntity.class);
            ItemStackHandler handler = null;
            String family = null;
            if (blockEntity instanceof BlockEntityNatureAltar altar) {
                handler = altar.items;
                family = "altar";
            } else if (blockEntity instanceof BlockEntityOfferingTable table) {
                handler = table.items;
                family = "offering";
            } else if (blockEntity instanceof BlockEntityWoodStand stand) {
                handler = stand.items;
                family = "wood_stand";
            }
            if (handler == null) {
                return ControlResult.fail("GUI_UNSUPPORTED",
                        "Control '" + controlId + "' has no public server-side inventory in"
                                + " Nature's Aura 41.10");
            }
            if ((PREFIX + family + ".insert").equals(controlId)) {
                return insert(context, handler, arguments);
            }
            if ((PREFIX + family + ".extract").equals(controlId)) {
                return extract(context, handler, arguments);
            }
            return ControlResult.fail("GUI_UNSUPPORTED",
                    "Control '" + controlId + "' has no public server-side API in Nature's Aura"
                            + " 41.10; use the in-game interaction");
        });
    }

    // ---------------------------------------------------------------- describe

    private void describeAltar(List<ControlDescriptor> controls, BlockEntityNatureAltar altar) {
        int stored = altar.container.getStoredAura();
        int max = altar.container.getMaxAura();
        int percent = max <= 0 ? 0 : (int) Math.round(stored * 100.0D / max);
        controls.add(indicator(ALTAR_STATUS, "Nature altar", meta(
                "machine", "nature_altar",
                "aura", stored,
                "aura_max", max,
                "aura_percent", percent,
                "complete", altar.isComplete,
                "redstone_power", altar.redstonePower,
                "aura_color", altar.container.getAuraColor(),
                "slots", altar.items.getSlots())));
        for (int i = 0; i < altar.items.getSlots(); i++) {
            controls.add(indicator(ALTAR_ITEM + "." + i, "Altar slot " + i,
                    slotMeta(i, "content", altar.items.getStackInSlot(i))));
        }
        controls.add(insertControl(ALTAR_INSERT, "Insert altar item"));
        controls.add(extractControl(ALTAR_EXTRACT, "Extract altar item"));
    }

    private void describeInventory(List<ControlDescriptor> controls, ItemStackHandler handler,
                                   String family, String label, String statusId, String itemPrefix,
                                   String insertId, String extractId) {
        List<String> items = new ArrayList<>();
        for (int i = 0; i < handler.getSlots(); i++) {
            ItemStack stack = handler.getStackInSlot(i);
            items.add(itemId(stack) + "x" + (stack == null ? 0 : stack.getCount()));
        }
        controls.add(indicator(statusId, label, meta(
                "machine", family,
                "slots", handler.getSlots(),
                "contents", String.join(",", items))));
        for (int i = 0; i < handler.getSlots(); i++) {
            controls.add(indicator(itemPrefix + "." + i, label + " slot " + i,
                    slotMeta(i, "content", handler.getStackInSlot(i))));
        }
        controls.add(insertControl(insertId, "Insert " + label + " item"));
        controls.add(extractControl(extractId, "Extract " + label + " item"));
    }

    private ControlDescriptor insertControl(String id, String label) {
        return new ControlDescriptor(id, label, ControlKind.TEXT_FIELD, SUBMIT, true, false,
                meta("value", "", "arguments", "item,count",
                        "tooltip", "item is an item registry id; count defaults to 1"));
    }

    private ControlDescriptor extractControl(String id, String label) {
        return new ControlDescriptor(id, label, ControlKind.TEXT_FIELD, SUBMIT, true, true,
                meta("value", "", "arguments", "item,count",
                        "tooltip", "Removes up to count of the item from the public inventory"));
    }

    // ---------------------------------------------------------------- invoke

    private ControlResult insert(MachineContext context, ItemStackHandler handler,
                                 Map<String, Object> arguments) {
        ItemStack requested = requestedStack(arguments);
        if (requested == null) {
            return ControlResult.fail(ControlCodes.INVALID_ARGS,
                    "A valid item registry id and positive count are required");
        }
        ItemStack remaining = requested.copy();
        for (int i = 0; i < handler.getSlots() && !remaining.isEmpty(); i++) {
            if (!handler.isItemValid(i, remaining)) {
                continue;
            }
            remaining = handler.insertItem(i, remaining, false);
        }
        int inserted = requested.getCount() - remaining.getCount();
        if (inserted <= 0) {
            return ControlResult.fail("INVENTORY_FULL",
                    "The public inventory accepted none of " + itemId(requested));
        }
        changed(context);
        return ControlResult.ok("inserted " + inserted + " x " + itemId(requested), data(
                "item", itemId(requested),
                "inserted", inserted,
                "remaining", remaining.getCount()));
    }

    private ControlResult extract(MachineContext context, ItemStackHandler handler,
                                  Map<String, Object> arguments) {
        ResourceLocation id = itemIdArgument(arguments);
        int count = countArgument(arguments, 1);
        if (id == null || count <= 0) {
            return ControlResult.fail(ControlCodes.INVALID_ARGS,
                    "A valid item registry id and positive count are required");
        }
        Item item = BuiltInRegistries.ITEM.get(id);
        int extracted = 0;
        for (int i = 0; i < handler.getSlots() && extracted < count; i++) {
            ItemStack stack = handler.getStackInSlot(i);
            if (stack == null || stack.isEmpty() || !stack.is(item)) {
                continue;
            }
            ItemStack taken = handler.extractItem(i, count - extracted, false);
            extracted += taken.getCount();
        }
        if (extracted <= 0) {
            return ControlResult.fail("ITEM_NOT_FOUND",
                    "No " + id + " is present in the public inventory");
        }
        changed(context);
        return ControlResult.ok("extracted " + extracted + " x " + id, data(
                "item", id.toString(),
                "extracted", extracted));
    }

    // ---------------------------------------------------------------- helpers

    private static ItemStack requestedStack(Map<String, Object> arguments) {
        ResourceLocation id = itemIdArgument(arguments);
        int count = countArgument(arguments, 1);
        if (id == null || count <= 0 || !BuiltInRegistries.ITEM.containsKey(id)) {
            return null;
        }
        Item item = BuiltInRegistries.ITEM.get(id);
        return new ItemStack(item, Math.min(count, item.getDefaultInstance().getMaxStackSize()));
    }

    private static ResourceLocation itemIdArgument(Map<String, Object> arguments) {
        String text = firstString(arguments, "item", "id", "value");
        if (text == null || text.isBlank()) {
            return null;
        }
        return ResourceLocation.tryParse(text.trim().toLowerCase(Locale.ROOT));
    }

    private static int countArgument(Map<String, Object> arguments, int fallback) {
        if (arguments == null) {
            return fallback;
        }
        Object raw = arguments.containsKey("count") ? arguments.get("count") : arguments.get("amount");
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
        return fallback;
    }

    private void changed(MachineContext context) {
        BlockEntity blockEntity = context.blockEntity(BlockEntity.class);
        if (blockEntity instanceof BlockEntityImpl impl) {
            impl.setChanged();
            impl.sendToClients();
        } else if (blockEntity != null) {
            blockEntity.setChanged();
        }
    }

    private static boolean isIndicator(String controlId) {
        return controlId.endsWith(".status") || controlId.contains(".slot.");
    }

    private static ControlDescriptor indicator(String id, String label,
                                               Map<String, String> metadata) {
        return new ControlDescriptor(id, label, ControlKind.INDICATOR, Set.of(),
                true, false, metadata);
    }

    private static Map<String, String> slotMeta(int slot, String role, ItemStack stack) {
        return meta("slot", slot,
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

    private static Map<String, Object> data(Object... values) {
        Map<String, Object> metadata = new LinkedHashMap<>();
        for (int i = 0; i + 1 < values.length; i += 2) {
            metadata.put(String.valueOf(values[i]), values[i + 1]);
        }
        return metadata;
    }

    private static String firstString(Map<String, Object> arguments, String... keys) {
        if (arguments == null) {
            return null;
        }
        for (String key : keys) {
            Object value = arguments.get(key);
            if (value != null) {
                return String.valueOf(value);
            }
        }
        return null;
    }

    private static String itemId(ItemStack stack) {
        return stack == null || stack.isEmpty() ? "empty"
                : BuiltInRegistries.ITEM.getKey(stack.getItem()).toString();
    }

    private static String blockId(BlockEntity blockEntity) {
        return BuiltInRegistries.BLOCK.getKey(blockEntity.getBlockState().getBlock()).toString();
    }
}
