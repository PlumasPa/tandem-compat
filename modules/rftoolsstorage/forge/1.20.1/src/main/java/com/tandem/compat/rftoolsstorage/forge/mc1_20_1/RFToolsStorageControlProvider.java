package com.tandem.compat.rftoolsstorage.forge.mc1_20_1;

import com.tandem.api.ControlAction;
import com.tandem.api.ControlDescriptor;
import com.tandem.api.ControlKind;
import com.tandem.api.ControlResult;
import com.tandem.api.MachineContext;
import com.tandem.api.MachineControlProvider;
import mcjty.rftoolsstorage.modules.modularstorage.blocks.ModularStorageTileEntity;
import net.minecraft.world.level.block.entity.BlockEntity;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;

/**
 * Tandem controls for RFTools Storage (5.x, Forge 1.20.1).
 *
 * <p>The modular storage exposes its GUI state as public getters/setters on
 * {@link ModularStorageTileEntity}:</p>
 * <ul>
 *   <li>{@code rftoolsstorage.storage.filter} &mdash; name filter;</li>
 *   <li>{@code rftoolsstorage.storage.view_mode}, {@code sort_mode} &mdash; view and sort
 *       presets;</li>
 *   <li>{@code rftoolsstorage.storage.group_mode}, {@code locked} &mdash; toggles;</li>
 *   <li>{@code rftoolsstorage.storage.num_stacks}, {@code max_size}, {@code version} &mdash;
 *       read-only summary.</li>
 * </ul>
 *
 * <p>The storage scanner's radius is only reachable through a {@code Value} wrapper used by the
 * GUI and has no plain server setter in 5.0.6, so it is not exposed. No GUI is clicked, no packet
 * is forged and no NBT is written.</p>
 */
final class RFToolsStorageControlProvider implements MachineControlProvider {
    private static final String PREFIX = "rftoolsstorage.storage.";

    private static final Set<ControlAction> TEXT_ACTIONS =
            Set.of(ControlAction.SET_VALUE, ControlAction.SUBMIT, ControlAction.CUSTOM);
    private static final Set<ControlAction> TOGGLE_ACTIONS =
            Set.of(ControlAction.CLICK, ControlAction.SET_VALUE, ControlAction.SELECT);

    private final String providerId;
    private final String targetModId;
    private final String adapterVersion;
    private final String compiledApiVersion;

    RFToolsStorageControlProvider(String providerId, String targetModId, String adapterVersion,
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
                && context.blockEntity(BlockEntity.class) instanceof ModularStorageTileEntity;
    }

    @Override
    public List<ControlDescriptor> describe(MachineContext context) {
        BlockEntity blockEntity = context == null ? null : context.blockEntity(BlockEntity.class);
        if (!(blockEntity instanceof ModularStorageTileEntity storage)) {
            return List.of();
        }
        List<ControlDescriptor> controls = new ArrayList<>();

        controls.add(textControl("filter", "Name filter", storage.getFilter()));
        controls.add(textControl("view_mode", "View mode", storage.getViewMode()));
        controls.add(textControl("sort_mode", "Sort mode", storage.getSortMode()));

        Map<String, String> group = new LinkedHashMap<>();
        group.put("value", Boolean.toString(storage.isGroupMode()));
        group.put("options", "true,false");
        controls.add(new ControlDescriptor(PREFIX + "group_mode", "Group mode",
                ControlKind.TOGGLE, TOGGLE_ACTIONS, true, false, group));

        Map<String, String> locked = new LinkedHashMap<>();
        locked.put("value", Boolean.toString(storage.isLocked()));
        locked.put("options", "true,false");
        controls.add(new ControlDescriptor(PREFIX + "locked", "Lock storage",
                ControlKind.TOGGLE, TOGGLE_ACTIONS, true, false, locked));

        Map<String, String> numStacks = new LinkedHashMap<>();
        numStacks.put("value", Integer.toString(storage.getNumStacks()));
        numStacks.put("scope", "global");
        controls.add(new ControlDescriptor(PREFIX + "num_stacks", "Stored stacks",
                ControlKind.INDICATOR, Set.of(), true, false, numStacks));

        Map<String, String> maxSize = new LinkedHashMap<>();
        maxSize.put("value", Integer.toString(storage.getMaxSize()));
        maxSize.put("scope", "global");
        controls.add(new ControlDescriptor(PREFIX + "max_size", "Maximum stacks",
                ControlKind.INDICATOR, Set.of(), true, false, maxSize));

        Map<String, String> version = new LinkedHashMap<>();
        version.put("value", Integer.toString(storage.getVersion()));
        version.put("scope", "global");
        controls.add(new ControlDescriptor(PREFIX + "version", "Storage version",
                ControlKind.INDICATOR, Set.of(), true, false, version));
        return List.copyOf(controls);
    }

    private static ControlDescriptor textControl(String id, String label, String value) {
        Map<String, String> metadata = new LinkedHashMap<>();
        metadata.put("value", value == null ? "" : value);
        metadata.put("options", "text");
        metadata.put("action", "set|clear");
        return new ControlDescriptor(PREFIX + id, label, ControlKind.TEXT_FIELD,
                TEXT_ACTIONS, true, false, metadata);
    }

    @Override
    public ControlResult invoke(MachineContext context, String controlId, ControlAction action,
                                Map<String, Object> arguments) {
        ControlResult guard = ServerGuard.verify(context);
        if (guard != null) {
            return guard;
        }
        BlockEntity blockEntity = context.blockEntity(BlockEntity.class);
        if (!(blockEntity instanceof ModularStorageTileEntity storage)) {
            return ControlResult.fail("RFTS_NO_STORAGE",
                    "Block entity is not RFTools modular storage");
        }
        Map<String, Object> args = arguments == null ? Map.of() : arguments;
        String text = firstString(args, "value", "text", "filter", "mode");
        try {
            if ((PREFIX + "filter").equals(controlId)) {
                storage.setFilter(text == null ? "" : text);
                storage.setChanged();
                return ok(controlId, text == null ? "" : text,
                        "storage filter -> '" + (text == null ? "" : text) + "'");
            }
            if ((PREFIX + "view_mode").equals(controlId)) {
                if (text == null || text.isBlank()) {
                    return ControlResult.fail("BAD_VALUE", "A view mode is required");
                }
                storage.setViewMode(text);
                storage.setChanged();
                return ok(controlId, text, "storage view mode -> " + text);
            }
            if ((PREFIX + "sort_mode").equals(controlId)) {
                if (text == null || text.isBlank()) {
                    return ControlResult.fail("BAD_VALUE", "A sort mode is required");
                }
                storage.setSortMode(text);
                storage.setChanged();
                return ok(controlId, text, "storage sort mode -> " + text);
            }
            if ((PREFIX + "group_mode").equals(controlId)) {
                Boolean desired = desiredBoolean(args, storage.isGroupMode());
                if (desired == null) {
                    return ControlResult.fail("BAD_VALUE", "Expected true/false for group mode");
                }
                storage.setGroupMode(desired);
                return ok(controlId, desired, "storage group mode -> " + desired);
            }
            if ((PREFIX + "locked").equals(controlId)) {
                Boolean desired = desiredBoolean(args, storage.isLocked());
                if (desired == null) {
                    return ControlResult.fail("BAD_VALUE", "Expected true/false for lock");
                }
                storage.setLocked(desired);
                return ok(controlId, desired, "storage locked -> " + desired);
            }
            if (controlId.startsWith(PREFIX)) {
                return ControlResult.fail("READ_ONLY",
                        "Storage counters are read-only");
            }
        } catch (RuntimeException error) {
            return ControlResult.fail("RFTS_ERROR", error.getClass().getSimpleName()
                    + (error.getMessage() == null ? "" : ": " + error.getMessage()));
        }
        return ControlResult.fail("UNKNOWN_CONTROL",
                "Unknown RFTools Storage control '" + controlId + "'");
    }

    private static ControlResult ok(String controlId, Object value, String message) {
        Map<String, Object> data = new LinkedHashMap<>();
        data.put("control", controlId);
        data.put("value", value);
        return ControlResult.ok(message, data);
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

    private static Boolean desiredBoolean(Map<String, Object> args, boolean current) {
        String text = firstString(args, "value", "text", "enabled", "state");
        if (text == null || text.isBlank()) {
            return !current;
        }
        String value = text.trim().toLowerCase(Locale.ROOT);
        if ("true".equals(value) || "on".equals(value) || "yes".equals(value)
                || "1".equals(value)) {
            return Boolean.TRUE;
        }
        if ("false".equals(value) || "off".equals(value) || "no".equals(value)
                || "0".equals(value)) {
            return Boolean.FALSE;
        }
        return null;
    }
}
