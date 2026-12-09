package com.tandem.compat.occultism.forge.mc1_20_1;

import com.klikli_dev.occultism.api.common.data.SortDirection;
import com.klikli_dev.occultism.api.common.data.SortType;
import com.klikli_dev.occultism.common.blockentity.StorageControllerBlockEntity;
import com.tandem.api.ControlAction;
import com.tandem.api.ControlDescriptor;
import com.tandem.api.ControlKind;
import com.tandem.api.ControlResult;
import com.tandem.api.MachineContext;
import com.tandem.api.MachineControlProvider;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.entity.BlockEntity;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;

/**
 * Tandem controls for Occultism (1.x, Forge 1.20.1).
 *
 * <p>Only the server-side storage controller API is used:</p>
 * <ul>
 *   <li>{@code occultism.storage.sort_type} &mdash; {@link StorageControllerBlockEntity#setSortType}
 *       ({@link SortType});</li>
 *   <li>{@code occultism.storage.sort_direction} &mdash;
 *       {@link StorageControllerBlockEntity#setSortDirection} ({@link SortDirection});</li>
 *   <li>{@code occultism.storage.max_slots} &mdash;
 *       {@link StorageControllerBlockEntity#setMaxSlots(int)};</li>
 *   <li>{@code occultism.storage.used_slots}, {@code order_stack} &mdash; read-only summary.</li>
 * </ul>
 *
 * <p>The controller's search text and scroll offset are client-only GUI state in 1.158.0, and
 * the stabilizer range is derived from block placement, so neither is exposed. No GUI is
 * clicked, no packet is forged and no NBT is written.</p>
 */
final class OccultismControlProvider implements MachineControlProvider {
    private static final String PREFIX = "occultism.storage.";

    private static final Set<ControlAction> SELECT_ACTIONS =
            Set.of(ControlAction.SET_VALUE, ControlAction.SELECT, ControlAction.SUBMIT);
    private static final Set<ControlAction> NUMBER_ACTIONS =
            Set.of(ControlAction.SET_VALUE, ControlAction.INCREMENT, ControlAction.DECREMENT);

    private final String providerId;
    private final String targetModId;
    private final String adapterVersion;
    private final String compiledApiVersion;

    OccultismControlProvider(String providerId, String targetModId, String adapterVersion,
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
        return context != null
                && context.blockEntity(BlockEntity.class) instanceof StorageControllerBlockEntity;
    }

    @Override
    public List<ControlDescriptor> describe(MachineContext context) {
        BlockEntity blockEntity = context == null ? null : context.blockEntity(BlockEntity.class);
        if (!(blockEntity instanceof StorageControllerBlockEntity controller)) {
            return List.of();
        }
        List<ControlDescriptor> controls = new ArrayList<>();

        Map<String, String> sortType = new LinkedHashMap<>();
        sortType.put("value", controller.getSortType().name());
        sortType.put("options", names(SortType.values()));
        controls.add(new ControlDescriptor(PREFIX + "sort_type", "Storage sort type",
                ControlKind.DROPDOWN, SELECT_ACTIONS, true, false, sortType));

        Map<String, String> sortDirection = new LinkedHashMap<>();
        sortDirection.put("value", controller.getSortDirection().name());
        sortDirection.put("options", names(SortDirection.values()));
        controls.add(new ControlDescriptor(PREFIX + "sort_direction", "Storage sort direction",
                ControlKind.DROPDOWN, SELECT_ACTIONS, true, false, sortDirection));

        int used = controller.getUsedSlots();
        Map<String, String> maxSlots = new LinkedHashMap<>();
        maxSlots.put("value", Integer.toString(controller.getMaxSlots()));
        maxSlots.put("min", Integer.toString(Math.max(1, used)));
        maxSlots.put("max", "4096");
        controls.add(new ControlDescriptor(PREFIX + "max_slots", "Storage slot capacity",
                ControlKind.SLIDER, NUMBER_ACTIONS, true, false, maxSlots));

        Map<String, String> usedSlots = new LinkedHashMap<>();
        usedSlots.put("value", Integer.toString(used));
        usedSlots.put("scope", "global");
        controls.add(new ControlDescriptor(PREFIX + "used_slots", "Used storage slots",
                ControlKind.INDICATOR, Set.of(), true, false, usedSlots));

        ItemStack order = controller.getOrderStack();
        Map<String, String> orderStack = new LinkedHashMap<>();
        orderStack.put("value", order == null || order.isEmpty()
                ? "" : BuiltInRegistries.ITEM.getKey(order.getItem()).toString());
        orderStack.put("amount", order == null || order.isEmpty()
                ? "0" : Integer.toString(order.getCount()));
        controls.add(new ControlDescriptor(PREFIX + "order_stack", "Insertion order stack",
                ControlKind.INDICATOR, Set.of(), true, false, orderStack));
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
        if (!(blockEntity instanceof StorageControllerBlockEntity controller)) {
            return ControlResult.fail("OCC_NO_CONTROLLER",
                    "Block entity is not an Occultism storage controller");
        }
        Map<String, Object> args = arguments == null ? Map.of() : arguments;
        try {
            if ((PREFIX + "sort_type").equals(controlId)) {
                SortType parsed = enumValue(SortType.class, firstString(args,
                        "value", "text", "sort", "type"), SortType.values());
                if (parsed == null) {
                    return ControlResult.fail("BAD_VALUE",
                            "Sort type must be one of " + names(SortType.values()));
                }
                controller.setSortType(parsed);
                controller.setChanged();
                return ok(controlId, parsed.name(), "storage sort type -> " + parsed.name());
            }
            if ((PREFIX + "sort_direction").equals(controlId)) {
                SortDirection parsed = enumValue(SortDirection.class, firstString(args,
                        "value", "text", "direction", "order"), SortDirection.values());
                if (parsed == null) {
                    return ControlResult.fail("BAD_VALUE",
                            "Sort direction must be one of " + names(SortDirection.values()));
                }
                controller.setSortDirection(parsed);
                controller.setChanged();
                return ok(controlId, parsed.name(),
                        "storage sort direction -> " + parsed.name());
            }
            if ((PREFIX + "max_slots").equals(controlId)) {
                Integer value = intValue(args, controller.getMaxSlots());
                if (value == null || value < Math.max(1, controller.getUsedSlots())
                        || value > 4096) {
                    return ControlResult.fail("BAD_VALUE",
                            "Slot capacity must be between used slots and 4096");
                }
                controller.setMaxSlots(value);
                controller.setChanged();
                return ok(controlId, value, "storage slot capacity -> " + value);
            }
            if (controlId.startsWith(PREFIX)) {
                return ControlResult.fail("READ_ONLY",
                        "Storage controller counters are read-only");
            }
        } catch (RuntimeException error) {
            return ControlResult.fail("OCC_ERROR", error.getClass().getSimpleName()
                    + (error.getMessage() == null ? "" : ": " + error.getMessage()));
        }
        return ControlResult.fail("UNKNOWN_CONTROL",
                "Unknown Occultism control '" + controlId + "'");
    }

    private static ControlResult ok(String controlId, Object value, String message) {
        Map<String, Object> data = new LinkedHashMap<>();
        data.put("control", controlId);
        data.put("value", value);
        return ControlResult.ok(message, data);
    }

    private static <E extends Enum<E>> E enumValue(Class<E> type, String text, E[] values) {
        if (text == null || text.isBlank()) {
            return null;
        }
        String normalized = text.trim().toUpperCase(Locale.ROOT).replace(' ', '_');
        for (E value : values) {
            if (value.name().equals(normalized)) {
                return value;
            }
        }
        return null;
    }

    private static String names(Enum<?>[] values) {
        StringBuilder joined = new StringBuilder();
        for (Enum<?> value : values) {
            if (joined.length() > 0) {
                joined.append(',');
            }
            joined.append(value.name());
        }
        return joined.toString();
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
        String text = firstString(args, "value", "text", "amount", "slots", "count");
        if (text == null || text.isBlank()) {
            return current;
        }
        try {
            return Integer.parseInt(text.trim());
        } catch (NumberFormatException error) {
            return null;
        }
    }
}
