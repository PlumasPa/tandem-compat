package com.tandem.compat.ars_nouveau.forge.mc1_20_1;

import com.hollingsworth.arsnouveau.common.block.tile.ItemDetectorTile;
import com.hollingsworth.arsnouveau.common.block.tile.RelayTile;
import com.hollingsworth.arsnouveau.common.block.tile.RepositoryTile;
import com.tandem.api.ControlAction;
import com.tandem.api.ControlDescriptor;
import com.tandem.api.ControlKind;
import com.tandem.api.ControlResult;
import com.tandem.api.MachineContext;
import com.tandem.api.MachineControlProvider;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.ResourceLocation;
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
 * Tandem controls for Ars Nouveau (4.x, Forge 1.20.1).
 *
 * <p>Every control maps onto a public server-side field or setter, never a GUI slot:</p>
 * <ul>
 *   <li>{@code ars_nouveau:repository} &mdash; {@link RepositoryTile#configuration} layout preset
 *       and the read-only {@link RepositoryTile#fillLevel};</li>
 *   <li>{@code ars_nouveau:item_detector} &mdash; {@link ItemDetectorTile#filterStack} item id,
 *       {@link ItemDetectorTile#neededCount} threshold and {@link ItemDetectorTile#inverted};</li>
 *   <li>{@code ars_nouveau:relay} &mdash; {@link RelayTile#disabled}, read-only take/send
 *       positions and transfer rate.</li>
 * </ul>
 *
 * <p>No GUI is clicked, no packet is forged and no NBT is written.</p>
 */
final class ArsNouveauControlProvider implements MachineControlProvider {
    private static final String REPO_PREFIX = "ars_nouveau.repository.";
    private static final String DETECTOR_PREFIX = "ars_nouveau.item_detector.";
    private static final String RELAY_PREFIX = "ars_nouveau.relay.";

    private static final Set<ControlAction> TOGGLE_ACTIONS =
            Set.of(ControlAction.CLICK, ControlAction.SET_VALUE, ControlAction.SELECT);
    private static final Set<ControlAction> VALUE_ACTIONS =
            Set.of(ControlAction.SET_VALUE, ControlAction.SELECT, ControlAction.SUBMIT);
    private static final Set<ControlAction> NUMBER_ACTIONS =
            Set.of(ControlAction.SET_VALUE, ControlAction.INCREMENT, ControlAction.DECREMENT);

    private final String providerId;
    private final String targetModId;
    private final String adapterVersion;
    private final String compiledApiVersion;

    ArsNouveauControlProvider(String providerId, String targetModId, String adapterVersion,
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
        return blockEntity instanceof RepositoryTile
                || blockEntity instanceof ItemDetectorTile
                || blockEntity instanceof RelayTile;
    }

    @Override
    public List<ControlDescriptor> describe(MachineContext context) {
        BlockEntity blockEntity = context == null ? null : context.blockEntity(BlockEntity.class);
        if (blockEntity == null) {
            return List.of();
        }
        List<ControlDescriptor> controls = new ArrayList<>();
        if (blockEntity instanceof RepositoryTile repository) {
            describeRepository(controls, repository);
        }
        if (blockEntity instanceof ItemDetectorTile detector) {
            describeDetector(controls, detector);
        }
        if (blockEntity instanceof RelayTile relay) {
            describeRelay(controls, relay);
        }
        return List.copyOf(controls);
    }

    private static void describeRepository(List<ControlDescriptor> controls,
                                           RepositoryTile repository) {
        int layouts = RepositoryTile.CONFIGURATIONS == null
                ? 0 : RepositoryTile.CONFIGURATIONS.length;
        Map<String, String> config = new LinkedHashMap<>();
        config.put("value", Integer.toString(repository.configuration));
        config.put("options", indexOptions(layouts));
        config.put("min", "0");
        config.put("max", Integer.toString(Math.max(0, layouts - 1)));
        controls.add(new ControlDescriptor(REPO_PREFIX + "configuration",
                "Repository slot layout", ControlKind.DROPDOWN, VALUE_ACTIONS,
                layouts > 0, false, config));

        Map<String, String> fill = new LinkedHashMap<>();
        fill.put("value", Integer.toString(repository.fillLevel));
        fill.put("scope", "global");
        controls.add(new ControlDescriptor(REPO_PREFIX + "fill_level",
                "Repository fill level", ControlKind.INDICATOR, Set.of(),
                true, false, fill));
    }

    private static void describeDetector(List<ControlDescriptor> controls,
                                         ItemDetectorTile detector) {
        Map<String, String> filter = new LinkedHashMap<>();
        filter.put("value", itemId(detector.filterStack));
        filter.put("options", "item_id");
        filter.put("action", "set|clear");
        controls.add(new ControlDescriptor(DETECTOR_PREFIX + "filter",
                "Detected item", ControlKind.TEXT_FIELD, VALUE_ACTIONS, true, false, filter));

        Map<String, String> count = new LinkedHashMap<>();
        count.put("value", Integer.toString(detector.neededCount));
        count.put("min", "1");
        count.put("max", "1024");
        controls.add(new ControlDescriptor(DETECTOR_PREFIX + "count",
                "Required count", ControlKind.SLIDER, NUMBER_ACTIONS, true, false, count));

        Map<String, String> inverted = new LinkedHashMap<>();
        inverted.put("value", Boolean.toString(detector.inverted));
        inverted.put("options", "true,false");
        controls.add(new ControlDescriptor(DETECTOR_PREFIX + "inverted",
                "Invert output", ControlKind.TOGGLE, TOGGLE_ACTIONS, true, false, inverted));

        Map<String, String> powered = new LinkedHashMap<>();
        powered.put("value", Boolean.toString(detector.getPoweredState()));
        powered.put("scope", "global");
        controls.add(new ControlDescriptor(DETECTOR_PREFIX + "powered",
                "Redstone output", ControlKind.INDICATOR, Set.of(), true, false, powered));
    }

    private static void describeRelay(List<ControlDescriptor> controls, RelayTile relay) {
        Map<String, String> disabled = new LinkedHashMap<>();
        disabled.put("value", Boolean.toString(relay.disabled));
        disabled.put("options", "true,false");
        controls.add(new ControlDescriptor(RELAY_PREFIX + "disabled",
                "Relay disabled", ControlKind.TOGGLE, TOGGLE_ACTIONS, true, false, disabled));

        Map<String, String> to = new LinkedHashMap<>();
        to.put("value", position(relay.getToPos()));
        controls.add(new ControlDescriptor(RELAY_PREFIX + "send_to",
                "Relay sends to", ControlKind.INDICATOR, Set.of(), true, false, to));

        Map<String, String> from = new LinkedHashMap<>();
        from.put("value", position(relay.getFromPos()));
        controls.add(new ControlDescriptor(RELAY_PREFIX + "take_from",
                "Relay takes from", ControlKind.INDICATOR, Set.of(), true, false, from));

        Map<String, String> rate = new LinkedHashMap<>();
        rate.put("value", Integer.toString(relay.getTransferRate()));
        rate.put("scope", "global");
        controls.add(new ControlDescriptor(RELAY_PREFIX + "transfer_rate",
                "Source per tick", ControlKind.INDICATOR, Set.of(), true, false, rate));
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
            return ControlResult.fail("ARS_NO_BLOCK_ENTITY",
                    "Block entity is not an Ars Nouveau block");
        }
        Map<String, Object> args = arguments == null ? Map.of() : arguments;
        try {
            if (controlId.startsWith(REPO_PREFIX)) {
                return invokeRepository(blockEntity, controlId, args);
            }
            if (controlId.startsWith(DETECTOR_PREFIX)) {
                return invokeDetector(blockEntity, controlId, args);
            }
            if (controlId.startsWith(RELAY_PREFIX)) {
                return invokeRelay(blockEntity, controlId, args);
            }
        } catch (RuntimeException error) {
            return ControlResult.fail("ARS_ERROR", error.getClass().getSimpleName()
                    + (error.getMessage() == null ? "" : ": " + error.getMessage()));
        }
        return ControlResult.fail("UNKNOWN_CONTROL",
                "Unknown Ars Nouveau control '" + controlId + "'");
    }

    private static ControlResult invokeRepository(BlockEntity blockEntity, String controlId,
                                                  Map<String, Object> args) {
        if (!(blockEntity instanceof RepositoryTile repository)) {
            return ControlResult.fail("ARS_NO_REPOSITORY",
                    "This block is not an Ars Nouveau repository");
        }
        if (controlId.endsWith(".fill_level")) {
            return ControlResult.fail("READ_ONLY", "Repository fill level is read-only");
        }
        if (!controlId.equals(REPO_PREFIX + "configuration")) {
            return ControlResult.fail("UNKNOWN_CONTROL", "Unknown repository control");
        }
        int layouts = RepositoryTile.CONFIGURATIONS == null
                ? 0 : RepositoryTile.CONFIGURATIONS.length;
        Integer value = intValue(args, repository.configuration);
        if (value == null || value < 0 || value >= layouts) {
            return ControlResult.fail("BAD_VALUE",
                    "Repository layout must be 0.." + Math.max(0, layouts - 1));
        }
        repository.configuration = value;
        repository.updateBlock();
        repository.setChanged();
        Map<String, Object> data = new LinkedHashMap<>();
        data.put("control", controlId);
        data.put("value", value);
        return ControlResult.ok("repository layout -> " + value, data);
    }

    private static ControlResult invokeDetector(BlockEntity blockEntity, String controlId,
                                                Map<String, Object> args) {
        if (!(blockEntity instanceof ItemDetectorTile detector)) {
            return ControlResult.fail("ARS_NO_DETECTOR",
                    "This block is not an Ars Nouveau item detector");
        }
        if (controlId.equals(DETECTOR_PREFIX + "filter")) {
            String text = firstString(args, "value", "text", "item", "id", "filter");
            if (text == null || text.isBlank() || isClear(firstString(args, "action", "operation"))) {
                detector.setFilterStack(ItemStack.EMPTY);
                detector.setChanged();
                sync(detector);
                return ControlResult.ok("detector filter cleared");
            }
            ResourceLocation id = ResourceLocation.tryParse(text.trim());
            if (id == null) {
                return ControlResult.fail("BAD_VALUE", "Invalid item id '" + text + "'");
            }
            Item item = BuiltInRegistries.ITEM.get(id);
            if (item == null || item == Items.AIR) {
                return ControlResult.fail("BAD_VALUE", "Unknown item id '" + text + "'");
            }
            detector.setFilterStack(new ItemStack(item));
            detector.setChanged();
            sync(detector);
            Map<String, Object> data = new LinkedHashMap<>();
            data.put("control", controlId);
            data.put("value", id.toString());
            return ControlResult.ok("detector filter -> " + id, data);
        }
        if (controlId.equals(DETECTOR_PREFIX + "count")) {
            Integer value = intValue(args, detector.neededCount);
            if (value == null || value < 1 || value > 1024) {
                return ControlResult.fail("BAD_VALUE", "Required count must be 1..1024");
            }
            detector.neededCount = value;
            detector.setChanged();
            sync(detector);
            Map<String, Object> data = new LinkedHashMap<>();
            data.put("control", controlId);
            data.put("value", value);
            return ControlResult.ok("detector count -> " + value, data);
        }
        if (controlId.equals(DETECTOR_PREFIX + "inverted")) {
            Boolean desired = desiredBoolean(args, detector.inverted);
            if (desired == null) {
                return ControlResult.fail("BAD_VALUE", "Expected true/false for inverted");
            }
            detector.inverted = desired;
            detector.setChanged();
            sync(detector);
            Map<String, Object> data = new LinkedHashMap<>();
            data.put("control", controlId);
            data.put("value", desired);
            return ControlResult.ok("detector inverted -> " + desired, data);
        }
        return ControlResult.fail("READ_ONLY", "Detector redstone output is read-only");
    }

    private static ControlResult invokeRelay(BlockEntity blockEntity, String controlId,
                                             Map<String, Object> args) {
        if (!(blockEntity instanceof RelayTile relay)) {
            return ControlResult.fail("ARS_NO_RELAY",
                    "This block is not an Ars Nouveau relay");
        }
        if (!controlId.equals(RELAY_PREFIX + "disabled")) {
            return ControlResult.fail("READ_ONLY", "Relay positions and rate are read-only");
        }
        Boolean desired = desiredBoolean(args, relay.disabled);
        if (desired == null) {
            return ControlResult.fail("BAD_VALUE", "Expected true/false for disabled");
        }
        relay.disabled = desired;
        relay.setChanged();
        sync(relay);
        Map<String, Object> data = new LinkedHashMap<>();
        data.put("control", controlId);
        data.put("value", desired);
        return ControlResult.ok("relay disabled -> " + desired, data);
    }

    private static void sync(BlockEntity blockEntity) {
        if (blockEntity.getLevel() != null) {
            blockEntity.getLevel().sendBlockUpdated(blockEntity.getBlockPos(),
                    blockEntity.getBlockState(), blockEntity.getBlockState(), 3);
        }
    }

    private static String indexOptions(int count) {
        StringBuilder joined = new StringBuilder();
        for (int i = 0; i < count; i++) {
            if (joined.length() > 0) {
                joined.append(',');
            }
            joined.append(i);
        }
        return joined.toString();
    }

    private static String itemId(ItemStack stack) {
        return stack == null || stack.isEmpty()
                ? "" : BuiltInRegistries.ITEM.getKey(stack.getItem()).toString();
    }

    private static String position(BlockPos pos) {
        return pos == null ? "" : pos.getX() + "," + pos.getY() + "," + pos.getZ();
    }

    private static boolean isClear(String operation) {
        if (operation == null) {
            return false;
        }
        String op = operation.trim().toLowerCase(Locale.ROOT);
        return "clear".equals(op) || "remove".equals(op) || "reset".equals(op)
                || "empty".equals(op);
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

    private static Integer intValue(Map<String, Object> args, int current) {
        String text = firstString(args, "value", "text", "amount", "count");
        if (text == null || text.isBlank()) {
            return current;
        }
        try {
            return Integer.parseInt(text.trim());
        } catch (NumberFormatException error) {
            return null;
        }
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
}
