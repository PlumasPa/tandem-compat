package com.tandem.compat.merequester.neoforge.mc1_21_1;

import appeng.api.stacks.AEKey;
import appeng.api.stacks.GenericStack;
import com.almostreliable.merequester.requester.Request;
import com.almostreliable.merequester.requester.RequestManager;
import com.almostreliable.merequester.requester.RequesterBlockEntity;
import com.almostreliable.merequester.requester.StorageManager;
import com.almostreliable.merequester.requester.status.RequestStatus;
import com.tandem.api.ControlAction;
import com.tandem.api.ControlDescriptor;
import com.tandem.api.ControlKind;
import com.tandem.api.ControlResult;
import com.tandem.api.MachineContext;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.world.item.ItemStack;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;

/**
 * ME Requester controls.
 *
 * <p>Requests are exposed through the public {@link RequestManager} (a GenericInternalInventory)
 * and {@link Request} accessors. Each request slot can be configured without clicking the GUI:
 * {@code merequester.request.<n>.item}, {@code .amount}, {@code .batch}, {@code .enabled}. Live
 * amounts and status are read-only. The adapter never fabricates a request or a crafting job.</p>
 */
final class MeRequesterControlProvider extends Ae2PartControlProvider {
    private static final String REQUEST = "merequester.request.";
    private static final String STORAGE = "merequester.storage.";
    private static final Set<ControlAction> TOGGLE_ACTIONS =
            Set.of(ControlAction.CLICK, ControlAction.SET_VALUE, ControlAction.SELECT);

    MeRequesterControlProvider(String providerId, String targetModId, String adapterVersion,
                               String compiledApiVersion) {
        super(providerId, targetModId, adapterVersion, compiledApiVersion, "merequester.");
    }

    @Override
    public boolean supports(MachineContext context) {
        return requester(context) != null || super.supports(context);
    }

    @Override
    public List<ControlDescriptor> describe(MachineContext context) {
        RequesterBlockEntity requester = requester(context);
        if (requester == null) {
            return super.describe(context);
        }
        Target target = new Target(null, requester);
        List<ControlDescriptor> controls = new ArrayList<>();
        RequestManager manager = requester.getRequestManager();
        int size = manager == null ? 0 : Math.max(0, manager.size());
        Map<String, String> countMeta = targetMeta(target);
        countMeta.put("value", Integer.toString(size));
        controls.add(new ControlDescriptor("merequester.requests", "Request slots",
                ControlKind.INDICATOR, Set.of(), false, false, countMeta));
        for (int index = 0; index < size; index++) {
            Request request;
            try {
                request = manager.get(index);
            } catch (RuntimeException error) {
                continue;
            }
            if (request == null) {
                continue;
            }
            String base = REQUEST + index + ".";
            Map<String, String> itemMeta = targetMeta(target);
            itemMeta.put("slot", Integer.toString(index));
            itemMeta.put("value", keyId(request.getKey()));
            itemMeta.put("amount", Long.toString(request.getAmount()));
            itemMeta.put("options", "item_id|fluid:<id>");
            itemMeta.put("action", "add|clear");
            controls.add(new ControlDescriptor(base + "item", "Request " + index + " item",
                    ControlKind.TEXT_FIELD, TEXT_ACTIONS, true, false, itemMeta));

            Map<String, String> amountMeta = targetMeta(target);
            amountMeta.put("slot", Integer.toString(index));
            amountMeta.put("value", Long.toString(request.getAmount()));
            amountMeta.put("min", "0");
            amountMeta.put("unit", "items");
            controls.add(new ControlDescriptor(base + "amount", "Request " + index + " amount",
                    ControlKind.TEXT_FIELD, NUMBER_ACTIONS, true, false, amountMeta));

            Map<String, String> batchMeta = targetMeta(target);
            batchMeta.put("slot", Integer.toString(index));
            batchMeta.put("value", Long.toString(request.getBatch()));
            batchMeta.put("min", "0");
            batchMeta.put("unit", "items");
            controls.add(new ControlDescriptor(base + "batch", "Request " + index + " batch",
                    ControlKind.TEXT_FIELD, NUMBER_ACTIONS, true, false, batchMeta));

            Map<String, String> enabledMeta = targetMeta(target);
            enabledMeta.put("slot", Integer.toString(index));
            enabledMeta.put("value", Boolean.toString(request.getState()));
            controls.add(new ControlDescriptor(base + "enabled", "Request " + index + " enabled",
                    ControlKind.TOGGLE, TOGGLE_ACTIONS, true, false, enabledMeta));

            Map<String, String> statusMeta = targetMeta(target);
            statusMeta.put("slot", Integer.toString(index));
            RequestStatus status = request.getClientStatus();
            statusMeta.put("value", status == null ? "" : status.name());
            controls.add(new ControlDescriptor(base + "status", "Request " + index + " status",
                    ControlKind.INDICATOR, Set.of(), false, false, statusMeta));
        }
        StorageManager storageManager = requester.getStorageManager();
        if (storageManager != null) {
            for (int index = 0; index < size; index++) {
                StorageManager.Storage storage;
                try {
                    storage = storageManager.get(index);
                } catch (RuntimeException error) {
                    continue;
                }
                if (storage == null) {
                    continue;
                }
                String base = STORAGE + index + ".";
                Map<String, String> knownMeta = targetMeta(target);
                knownMeta.put("slot", Integer.toString(index));
                knownMeta.put("value", Long.toString(storage.getKnownAmount()));
                knownMeta.put("key", keyId(storage.getKey()));
                controls.add(new ControlDescriptor(base + "known", "Storage " + index + " known",
                        ControlKind.INDICATOR, Set.of(), false, false, knownMeta));
                Map<String, String> bufferMeta = targetMeta(target);
                bufferMeta.put("slot", Integer.toString(index));
                bufferMeta.put("value", Long.toString(storage.getBufferAmount()));
                bufferMeta.put("key", keyId(storage.getKey()));
                controls.add(new ControlDescriptor(base + "buffer", "Storage " + index + " buffer",
                        ControlKind.INDICATOR, Set.of(), false, false, bufferMeta));
            }
        }
        return List.copyOf(controls);
    }

    @Override
    protected ControlResult dispatch(MachineContext context, String controlId, ControlAction action,
                                     Map<String, Object> args) {
        RequesterBlockEntity requester = requester(context);
        if (requester == null) {
            return super.dispatch(context, controlId, action, args);
        }
        if ("merequester.requests".equals(controlId)) {
            return ControlResult.fail("READ_ONLY", "Request slot count is read-only");
        }
        if (controlId != null && controlId.startsWith(STORAGE)) {
            return ControlResult.fail("READ_ONLY", "Requester storage status is read-only");
        }
        if (controlId != null && controlId.startsWith(REQUEST)) {
            String rest = controlId.substring(REQUEST.length());
            int dot = rest.indexOf('.');
            if (dot <= 0) {
                return ControlResult.fail("UNKNOWN_CONTROL", "Malformed requester control");
            }
            int index;
            try {
                index = Integer.parseInt(rest.substring(0, dot));
            } catch (NumberFormatException error) {
                return ControlResult.fail("UNKNOWN_CONTROL", "Malformed requester slot");
            }
            String property = rest.substring(dot + 1);
            RequestManager manager = requester.getRequestManager();
            if (manager == null || index < 0 || index >= manager.size()) {
                return ControlResult.fail("NO_SUCH_SLOT", "No requester slot " + index);
            }
            Request request = manager.get(index);
            if (request == null) {
                return ControlResult.fail("NO_SUCH_SLOT", "No requester slot " + index);
            }
            Target target = new Target(null, requester);
            if ("item".equals(property)) {
                String operation = firstString(args, "action", "operation", "op");
                String text = firstString(args, "text", "value", "item", "id", "filter");
                boolean clear = operation != null
                        ? isClear(operation) : (text == null || text.isBlank());
                if (operation != null && !clear && !isAdd(operation)) {
                    return ControlResult.fail("BAD_ACTION",
                            "Unknown request action '" + operation + "'");
                }
                if (clear) {
                    manager.setStack(index, null);
                } else {
                    ParsedStack parsed = parseStack(text,
                            intArgument(args, 1, "amount", "count"));
                    if (parsed.error() != null) {
                        return ControlResult.fail("BAD_VALUE", parsed.error());
                    }
                    manager.setStack(index, parsed.stack());
                }
                requester.requestChanged(index);
                markDirty(context, target);
                Map<String, Object> data = targetData(target);
                data.put("slot", index);
                data.put("value", clear ? "" : keyId(request.getKey()));
                ControlResult result = ControlResult.ok("request " + index + " item -> "
                        + data.get("value"), data);
                Audit.success(providerId, controlId, action, result);
                return result;
            }
            if ("amount".equals(property) || "batch".equals(property)) {
                Long value = longArg(args);
                if (value == null || value < 0) {
                    return ControlResult.fail("BAD_VALUE", "A non-negative amount is required");
                }
                if ("amount".equals(property)) {
                    request.updateAmount(value);
                } else {
                    request.updateBatch(value);
                }
                requester.requestChanged(index);
                markDirty(context, target);
                Map<String, Object> data = targetData(target);
                data.put("slot", index);
                data.put("value", value);
                ControlResult result = ControlResult.ok("request " + index + " " + property
                        + " -> " + value, data);
                Audit.success(providerId, controlId, action, result);
                return result;
            }
            if ("enabled".equals(property)) {
                Boolean value = booleanArg(args, "value", "enabled", "state");
                if (value == null) {
                    return ControlResult.fail("BAD_VALUE", "A boolean state is required");
                }
                request.updateState(value);
                requester.requestChanged(index);
                markDirty(context, target);
                Map<String, Object> data = targetData(target);
                data.put("slot", index);
                data.put("value", value);
                ControlResult result = ControlResult.ok("request " + index + " enabled -> "
                        + value, data);
                Audit.success(providerId, controlId, action, result);
                return result;
            }
            if ("status".equals(property)) {
                return ControlResult.fail("READ_ONLY", "Requester status is read-only");
            }
            return ControlResult.fail("UNKNOWN_CONTROL",
                    "Unknown requester control '" + controlId + "'");
        }
        return super.dispatch(context, controlId, action, args);
    }

    private RequesterBlockEntity requester(MachineContext context) {
        if (context == null) {
            return null;
        }
        try {
            RequesterBlockEntity blockEntity = context.blockEntity(RequesterBlockEntity.class);
            if (blockEntity != null) {
                return blockEntity;
            }
            appeng.menu.AEBaseMenu menu = context.menu(appeng.menu.AEBaseMenu.class);
            if (menu != null && menu.getTarget() instanceof RequesterBlockEntity target) {
                return target;
            }
        } catch (RuntimeException ignored) {
        }
        return null;
    }

    private static boolean isClear(String operation) {
        String op = operation.trim().toLowerCase(Locale.ROOT);
        return "clear".equals(op) || "remove".equals(op) || "reset".equals(op)
                || "empty".equals(op) || "delete".equals(op);
    }

    private static boolean isAdd(String operation) {
        String op = operation.trim().toLowerCase(Locale.ROOT);
        return "add".equals(op) || "set".equals(op) || "put".equals(op);
    }

    private static Long longArg(Map<String, Object> args) {
        for (String key : new String[]{"value", "amount", "batch", "count"}) {
            Object raw = args.get(key);
            if (raw instanceof Number number) {
                return number.longValue();
            }
            if (raw != null) {
                try {
                    return Long.parseLong(String.valueOf(raw).trim());
                } catch (NumberFormatException ignored) {
                    return null;
                }
            }
        }
        return null;
    }

    private static Boolean booleanArg(Map<String, Object> args, String... keys) {
        for (String key : keys) {
            Object raw = args.get(key);
            if (raw instanceof Boolean value) {
                return value;
            }
            if (raw != null) {
                String text = String.valueOf(raw).trim().toLowerCase(Locale.ROOT);
                if ("true".equals(text) || "on".equals(text) || "yes".equals(text)
                        || "1".equals(text) || "enabled".equals(text)) {
                    return true;
                }
                if ("false".equals(text) || "off".equals(text) || "no".equals(text)
                        || "0".equals(text) || "disabled".equals(text)) {
                    return false;
                }
            }
        }
        return null;
    }

    private static String keyId(AEKey key) {
        return key == null ? "" : key.getId().toString();
    }
}

