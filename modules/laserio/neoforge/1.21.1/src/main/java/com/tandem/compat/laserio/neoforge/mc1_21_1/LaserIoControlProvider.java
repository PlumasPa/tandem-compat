package com.tandem.compat.laserio.neoforge.mc1_21_1;

import com.direwolf20.laserio.common.blockentities.LaserNodeBE;
import com.direwolf20.laserio.common.containers.customhandler.LaserNodeItemHandler;
import com.direwolf20.laserio.common.items.cards.BaseCard;
import com.direwolf20.laserio.common.items.cards.CardEnergy;
import com.direwolf20.laserio.common.items.cards.CardFluid;
import com.direwolf20.laserio.common.items.cards.CardItem;
import com.direwolf20.laserio.common.items.cards.CardRedstone;
import com.direwolf20.laserio.util.NodeSideCache;
import com.tandem.api.ControlAction;
import com.tandem.api.ControlDescriptor;
import com.tandem.api.ControlKind;
import com.tandem.api.ControlResult;
import com.tandem.api.MachineContext;
import com.tandem.api.MachineControlProvider;
import net.minecraft.core.Direction;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.world.item.ItemStack;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;

/**
 * Tandem controls for LaserIO (1.9.x, NeoForge 1.21.1) laser nodes.
 *
 * <p>LaserIO stores per-side card configuration in ordinary item components on the card stack.
 * The adapter reads the node's public {@code nodeSideCaches} / {@code LaserNodeItemHandler} and
 * uses the public static card accessors ({@link BaseCard}, {@link CardItem}, {@link CardEnergy},
 * {@link CardFluid}, {@link CardRedstone}); no menu, packet or client screen is used.</p>
 *
 * <p>Control ids describe intent:</p>
 * <ul>
 *   <li>{@code laserio.side.<side>.cards} &mdash; cards installed on a side;</li>
 *   <li>{@code laserio.card.<side>.<slot>.transfer_mode} &mdash; INSERT / EXTRACT / STOCK /
 *       SENSOR;</li>
 *   <li>{@code ...channel}, {@code ...priority}, {@code ...sneaky}, {@code ...round_robin},
 *       {@code ...redstone_mode}, {@code ...extract_speed}, {@code ...extract_amount};</li>
 *   <li>{@code ...regulate}, {@code ...exact}, {@code ...strong} &mdash; toggles;</li>
 *   <li>{@code ...filter} and {@code ...type} &mdash; read-only status.</li>
 * </ul>
 *
 * <p>Filter entry editing is menu-only in 1.9.11; only the filter item identity is reported.</p>
 */
final class LaserIoControlProvider implements MachineControlProvider {
    private static final String PREFIX = "laserio.";
    private static final String SIDE_PREFIX = PREFIX + "side.";
    private static final String CARD_PREFIX = PREFIX + "card.";

    private static final Set<ControlAction> TOGGLE_ACTIONS =
            Set.of(ControlAction.CLICK, ControlAction.SET_VALUE, ControlAction.SELECT);
    private static final Set<ControlAction> SELECT_ACTIONS =
            Set.of(ControlAction.SELECT, ControlAction.SET_VALUE);
    private static final Set<ControlAction> NUMBER_ACTIONS =
            Set.of(ControlAction.SET_VALUE, ControlAction.INCREMENT, ControlAction.DECREMENT);

    private static final int MAX_CARD_SLOTS = 16;

    private final String providerId;
    private final String targetModId;
    private final String adapterVersion;
    private final String compiledApiVersion;

    LaserIoControlProvider(String providerId, String targetModId, String adapterVersion,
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
        return context.blockEntity(LaserNodeBE.class) != null;
    }

    @Override
    public List<ControlDescriptor> describe(MachineContext context) {
        LaserNodeBE node = context == null ? null : context.blockEntity(LaserNodeBE.class);
        if (node == null) {
            return List.of();
        }
        List<ControlDescriptor> controls = new ArrayList<>();
        addNumberIndicator(controls, PREFIX + "connections", "Connected nodes",
                node.getWorldConnections() == null ? 0 : node.getWorldConnections().size());
        for (Direction side : Direction.values()) {
            LaserNodeItemHandler handler = handler(node, side);
            if (handler == null) {
                continue;
            }
            int slots;
            try {
                slots = Math.max(0, handler.getSlots());
            } catch (RuntimeException error) {
                continue;
            }
            Map<String, String> countMetadata = new LinkedHashMap<>();
            countMetadata.put("value", Integer.toString(slots));
            countMetadata.put("side", side.getName());
            controls.add(new ControlDescriptor(SIDE_PREFIX + side.getName() + ".cards",
                    "Cards on " + side.getName(), ControlKind.INDICATOR, Set.of(),
                    true, false, countMetadata));
            int shown = Math.min(slots, MAX_CARD_SLOTS);
            for (int slot = 0; slot < shown; slot++) {
                ItemStack stack;
                try {
                    stack = handler.getStackInSlot(slot);
                } catch (RuntimeException ignored) {
                    continue;
                }
                if (stack == null || stack.isEmpty() || !(stack.getItem() instanceof BaseCard card)) {
                    continue;
                }
                addCardControls(controls, side, slot, stack, card);
            }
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
        LaserNodeBE node = context.blockEntity(LaserNodeBE.class);
        if (node == null) {
            return ControlResult.fail("LASERIO_NO_NODE", "Block entity is not a LaserIO node");
        }
        Map<String, Object> args = arguments == null ? Map.of() : arguments;
        try {
            if (controlId.startsWith(SIDE_PREFIX)) {
                return ControlResult.fail("READ_ONLY", "LaserIO card counts are read-only");
            }
            if (controlId.startsWith(CARD_PREFIX)) {
                return invokeCard(node, controlId, args);
            }
            if ((PREFIX + "connections").equals(controlId)) {
                return ControlResult.fail("READ_ONLY", "LaserIO connections are read-only");
            }
        } catch (RuntimeException error) {
            return ControlResult.fail("LASERIO_ERROR", describeError(error));
        }
        return ControlResult.fail("UNKNOWN_CONTROL", "Unknown LaserIO control '" + controlId + "'");
    }

    // ------------------------------------------------------------------ describe

    private static void addCardControls(List<ControlDescriptor> controls, Direction side, int slot,
                                        ItemStack stack, BaseCard card) {
        String prefix = CARD_PREFIX + side.getName() + "." + slot + ".";
        String cardType = card.getCardType() == null ? "ITEM" : card.getCardType().name();

        Map<String, String> typeMetadata = new LinkedHashMap<>();
        typeMetadata.put("value", cardType);
        typeMetadata.put("slot", Integer.toString(slot));
        typeMetadata.put("side", side.getName());
        controls.add(new ControlDescriptor(prefix + "type", "Card type", ControlKind.INDICATOR,
                Set.of(), true, false, typeMetadata));

        BaseCard.TransferMode transfer = transferMode(stack);
        Map<String, String> transferMetadata = new LinkedHashMap<>();
        transferMetadata.put("value", transfer == null ? "" : transfer.name());
        transferMetadata.put("options", "INSERT,EXTRACT,STOCK,SENSOR");
        transferMetadata.put("slot", Integer.toString(slot));
        transferMetadata.put("side", side.getName());
        controls.add(new ControlDescriptor(prefix + "transfer_mode",
                "Transfer mode " + side.getName() + " " + slot, ControlKind.DROPDOWN,
                SELECT_ACTIONS, true, false, transferMetadata));

        addNumber(controls, prefix + "channel", "Channel " + side.getName() + " " + slot,
                BaseCard.getChannel(stack), 0, 127, slot, side);
        addNumber(controls, prefix + "priority", "Priority " + side.getName() + " " + slot,
                BaseCard.getPriority(stack), Short.MIN_VALUE, Short.MAX_VALUE, slot, side);
        addNumber(controls, prefix + "sneaky", "Sneaky side " + side.getName() + " " + slot,
                BaseCard.getSneaky(stack), 0, 6, slot, side);
        addNumber(controls, prefix + "round_robin", "Round robin " + side.getName() + " " + slot,
                BaseCard.getRoundRobin(stack), 0, 64, slot, side);
        addNumber(controls, prefix + "redstone_mode",
                "Redstone mode " + side.getName() + " " + slot,
                BaseCard.getRedstoneMode(stack), 0, 7, slot, side);
        addNumber(controls, prefix + "extract_speed",
                "Extract speed " + side.getName() + " " + slot,
                BaseCard.getExtractSpeed(stack), 0, 1_000_000, slot, side);

        if ("ITEM".equals(cardType)) {
            addNumber(controls, prefix + "extract_amount",
                    "Item amount " + side.getName() + " " + slot,
                    CardItem.getItemExtractAmt(stack), 1, 64, slot, side);
        } else if ("FLUID".equals(cardType)) {
            addNumber(controls, prefix + "extract_amount",
                    "Fluid amount " + side.getName() + " " + slot,
                    CardFluid.getFluidExtractAmt(stack), 1, 1_000_000, slot, side);
        } else if ("ENERGY".equals(cardType)) {
            addNumber(controls, prefix + "extract_amount",
                    "Energy amount " + side.getName() + " " + slot,
                    CardEnergy.getEnergyExtractAmt(stack), 0, 1_000_000, slot, side);
        }

        addBoolean(controls, prefix + "regulate", "Regulate " + side.getName() + " " + slot,
                BaseCard.getRegulate(stack), slot, side);
        addBoolean(controls, prefix + "exact", "Exact " + side.getName() + " " + slot,
                BaseCard.getExact(stack), slot, side);
        if ("REDSTONE".equals(cardType)) {
            addBoolean(controls, prefix + "strong", "Strong redstone " + side.getName()
                    + " " + slot, CardRedstone.getStrong(stack), slot, side);
        }

        ItemStack filter = BaseCard.getFilter(stack);
        Map<String, String> filterMetadata = new LinkedHashMap<>();
        filterMetadata.put("value", filter == null || filter.isEmpty()
                ? "" : BuiltInRegistries.ITEM.getKey(filter.getItem()).toString());
        filterMetadata.put("slot", Integer.toString(slot));
        filterMetadata.put("side", side.getName());
        controls.add(new ControlDescriptor(prefix + "filter",
                "Filter item " + side.getName() + " " + slot, ControlKind.INDICATOR,
                Set.of(), true, false, filterMetadata));
    }

    private static void addNumber(List<ControlDescriptor> controls, String id, String label,
                                  long value, long min, long max, int slot, Direction side) {
        Map<String, String> metadata = new LinkedHashMap<>();
        metadata.put("value", Long.toString(value));
        metadata.put("min", Long.toString(min));
        metadata.put("max", Long.toString(max));
        metadata.put("slot", Integer.toString(slot));
        metadata.put("side", side.getName());
        controls.add(new ControlDescriptor(id, label, ControlKind.SLIDER, NUMBER_ACTIONS,
                true, false, metadata));
    }

    private static void addBoolean(List<ControlDescriptor> controls, String id, String label,
                                   boolean value, int slot, Direction side) {
        Map<String, String> metadata = new LinkedHashMap<>();
        metadata.put("value", Boolean.toString(value));
        metadata.put("options", "true,false");
        metadata.put("slot", Integer.toString(slot));
        metadata.put("side", side.getName());
        controls.add(new ControlDescriptor(id, label, ControlKind.TOGGLE, TOGGLE_ACTIONS,
                true, false, metadata));
    }

    private static void addNumberIndicator(List<ControlDescriptor> controls, String id,
                                           String label, long value) {
        Map<String, String> metadata = new LinkedHashMap<>();
        metadata.put("value", Long.toString(value));
        controls.add(new ControlDescriptor(id, label, ControlKind.INDICATOR, Set.of(),
                true, false, metadata));
    }

    // ------------------------------------------------------------------ invoke

    private static ControlResult invokeCard(LaserNodeBE node, String controlId,
                                            Map<String, Object> args) {
        String remainder = controlId.substring(CARD_PREFIX.length());
        String[] parts = remainder.split("\\.");
        if (parts.length != 3) {
            return ControlResult.fail("UNKNOWN_CONTROL", "Malformed LaserIO card control");
        }
        Direction side = Direction.byName(parts[0]);
        if (side == null) {
            return ControlResult.fail("UNKNOWN_SIDE", "Unknown side '" + parts[0] + "'");
        }
        int slot;
        try {
            slot = Integer.parseInt(parts[1]);
        } catch (NumberFormatException error) {
            return ControlResult.fail("UNKNOWN_CONTROL", "Malformed card slot");
        }
        LaserNodeItemHandler handler = handler(node, side);
        if (handler == null || slot < 0 || slot >= handler.getSlots()) {
            return ControlResult.fail("NO_SUCH_CARD", "Card slot " + slot + " does not exist");
        }
        ItemStack stack = handler.getStackInSlot(slot);
        if (stack == null || stack.isEmpty() || !(stack.getItem() instanceof BaseCard card)) {
            return ControlResult.fail("NO_SUCH_CARD", "Card slot " + slot + " is empty");
        }
        String property = parts[2];
        String cardType = card.getCardType() == null ? "ITEM" : card.getCardType().name();

        if ("type".equals(property) || "filter".equals(property)) {
            return ControlResult.fail("READ_ONLY", "LaserIO " + property + " is read-only");
        }
        if ("transfer_mode".equals(property)) {
            BaseCard.TransferMode mode = match(BaseCard.TransferMode.values(),
                    firstString(args, "value", "mode", "text"));
            if (mode == null) {
                return ControlResult.fail("BAD_VALUE", "Expected INSERT, EXTRACT, STOCK or SENSOR");
            }
            BaseCard.setTransferMode(stack, (byte) mode.ordinal());
            changed(node, handler, slot, stack);
            return ok(controlId, property, mode.name(), side, slot);
        }
        if ("channel".equals(property)) {
            Integer value = intArg(args);
            if (value == null) {
                return ControlResult.fail("BAD_VALUE", "Expected a channel number");
            }
            byte clamped = (byte) clamp(value, 0, 127);
            BaseCard.setChannel(stack, clamped);
            changed(node, handler, slot, stack);
            return ok(controlId, property, Byte.toString(clamped), side, slot);
        }
        if ("priority".equals(property)) {
            Integer value = intArg(args);
            if (value == null) {
                return ControlResult.fail("BAD_VALUE", "Expected a priority number");
            }
            short clamped = (short) clamp(value, Short.MIN_VALUE, Short.MAX_VALUE);
            BaseCard.setPriority(stack, clamped);
            changed(node, handler, slot, stack);
            return ok(controlId, property, Short.toString(clamped), side, slot);
        }
        if ("sneaky".equals(property)) {
            Integer value = intArg(args);
            if (value == null) {
                return ControlResult.fail("BAD_VALUE", "Expected a sneaky side number (0..6)");
            }
            byte clamped = (byte) clamp(value, 0, 6);
            BaseCard.setSneaky(stack, clamped);
            changed(node, handler, slot, stack);
            return ok(controlId, property, Byte.toString(clamped), side, slot);
        }
        if ("round_robin".equals(property)) {
            Integer value = intArg(args);
            if (value == null) {
                return ControlResult.fail("BAD_VALUE", "Expected a round-robin number");
            }
            int clamped = clamp(value, 0, 64);
            BaseCard.setRoundRobin(stack, clamped);
            changed(node, handler, slot, stack);
            return ok(controlId, property, Integer.toString(clamped), side, slot);
        }
        if ("redstone_mode".equals(property)) {
            Integer value = intArg(args);
            if (value == null) {
                return ControlResult.fail("BAD_VALUE", "Expected a redstone mode number");
            }
            byte clamped = (byte) clamp(value, 0, 7);
            BaseCard.setRedstoneMode(stack, clamped);
            changed(node, handler, slot, stack);
            return ok(controlId, property, Byte.toString(clamped), side, slot);
        }
        if ("extract_speed".equals(property)) {
            Integer value = intArg(args);
            if (value == null) {
                return ControlResult.fail("BAD_VALUE", "Expected an extract speed");
            }
            int clamped = clamp(value, 0, 1_000_000);
            BaseCard.setExtractSpeed(stack, clamped);
            changed(node, handler, slot, stack);
            return ok(controlId, property, Integer.toString(clamped), side, slot);
        }
        if ("extract_amount".equals(property)) {
            Integer value = intArg(args);
            if (value == null) {
                return ControlResult.fail("BAD_VALUE", "Expected an extract amount");
            }
            if ("ITEM".equals(cardType)) {
                byte clamped = (byte) clamp(value, 1, 64);
                CardItem.setItemExtractAmt(stack, clamped);
                changed(node, handler, slot, stack);
                return ok(controlId, property, Byte.toString(clamped), side, slot);
            }
            if ("FLUID".equals(cardType)) {
                int clamped = clamp(value, 1, 1_000_000);
                CardFluid.setFluidExtractAmt(stack, clamped);
                changed(node, handler, slot, stack);
                return ok(controlId, property, Integer.toString(clamped), side, slot);
            }
            if ("ENERGY".equals(cardType)) {
                int clamped = clamp(value, 0, 1_000_000);
                CardEnergy.setEnergyExtractAmt(stack, clamped);
                changed(node, handler, slot, stack);
                return ok(controlId, property, Integer.toString(clamped), side, slot);
            }
            return ControlResult.fail("LASERIO_NO_AMOUNT",
                    "This card type has no extract amount");
        }
        if ("regulate".equals(property)) {
            Boolean desired = desiredBoolean(args, BaseCard.getRegulate(stack));
            if (desired == null) {
                return ControlResult.fail("BAD_VALUE", "Expected true/false for regulate");
            }
            BaseCard.setRegulate(stack, desired);
            changed(node, handler, slot, stack);
            return ok(controlId, property, Boolean.toString(desired), side, slot);
        }
        if ("exact".equals(property)) {
            Boolean desired = desiredBoolean(args, BaseCard.getExact(stack));
            if (desired == null) {
                return ControlResult.fail("BAD_VALUE", "Expected true/false for exact");
            }
            BaseCard.setExact(stack, desired);
            changed(node, handler, slot, stack);
            return ok(controlId, property, Boolean.toString(desired), side, slot);
        }
        if ("strong".equals(property)) {
            if (!"REDSTONE".equals(cardType)) {
                return ControlResult.fail("LASERIO_NOT_REDSTONE",
                        "Only redstone cards have a strong signal");
            }
            Boolean desired = desiredBoolean(args, CardRedstone.getStrong(stack));
            if (desired == null) {
                return ControlResult.fail("BAD_VALUE", "Expected true/false for strong");
            }
            CardRedstone.setStrong(stack, desired);
            changed(node, handler, slot, stack);
            return ok(controlId, property, Boolean.toString(desired), side, slot);
        }
        return ControlResult.fail("UNKNOWN_CONTROL", "Unknown LaserIO card property '" + property + "'");
    }

    // ------------------------------------------------------------------ helpers

    private static LaserNodeItemHandler handler(LaserNodeBE node, Direction side) {
        NodeSideCache[] caches = node.nodeSideCaches;
        if (caches == null || side.ordinal() >= caches.length) {
            return null;
        }
        NodeSideCache cache = caches[side.ordinal()];
        return cache == null ? null : cache.itemHandler;
    }

    private static BaseCard.TransferMode transferMode(ItemStack stack) {
        byte raw = BaseCard.getTransferMode(stack);
        BaseCard.TransferMode[] values = BaseCard.TransferMode.values();
        return raw >= 0 && raw < values.length ? values[raw] : null;
    }

    private static void changed(LaserNodeBE node, LaserNodeItemHandler handler, int slot,
                                ItemStack stack) {
        handler.setStackInSlot(slot, stack);
        node.setChanged();
    }

    private static ControlResult ok(String controlId, String property, String value,
                                    Direction side, int slot) {
        Map<String, Object> data = new LinkedHashMap<>();
        data.put("control", controlId);
        data.put("property", property);
        data.put("value", value);
        data.put("side", side.getName());
        data.put("slot", slot);
        return ControlResult.ok(property + " -> " + value, data);
    }

    private static <E extends Enum<E>> E match(E[] values, String text) {
        if (text == null || text.isBlank()) {
            return null;
        }
        String wanted = text.trim().toUpperCase(Locale.ROOT).replace('-', '_').replace(' ', '_');
        for (E value : values) {
            if (value.name().equals(wanted)) {
                return value;
            }
        }
        return null;
    }

    private static Integer intArg(Map<String, Object> args) {
        for (String key : new String[]{"value", "amount", "number", "level", "mode"}) {
            Object raw = args.get(key);
            if (raw instanceof Number number) {
                return number.intValue();
            }
            if (raw != null) {
                try {
                    return Integer.parseInt(String.valueOf(raw).trim());
                } catch (NumberFormatException ignored) {
                    return null;
                }
            }
        }
        return null;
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

    private static String firstString(Map<String, Object> args, String... keys) {
        for (String key : keys) {
            Object value = args.get(key);
            if (value != null) {
                return String.valueOf(value);
            }
        }
        return null;
    }

    private static int clamp(int value, int min, int max) {
        return Math.max(min, Math.min(value, max));
    }

    private static String describeError(RuntimeException error) {
        return error.getClass().getSimpleName()
                + (error.getMessage() == null ? "" : ": " + error.getMessage());
    }
}
