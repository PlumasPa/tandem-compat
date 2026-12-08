package com.tandem.compat.extendedae.neoforge.mc1_21_1;

import appeng.api.implementations.blockentities.IChestOrDrive;
import appeng.api.stacks.GenericStack;
import appeng.helpers.externalstorage.GenericStackInv;
import com.glodblock.github.extendedae.api.CanerMode;
import com.glodblock.github.extendedae.api.IPage;
import com.glodblock.github.extendedae.api.ThresholdMode;
import com.glodblock.github.extendedae.api.caps.IGenericInvHost;
import com.glodblock.github.extendedae.common.parts.PartModStorageBus;
import com.glodblock.github.extendedae.common.parts.PartTagStorageBus;
import com.glodblock.github.extendedae.common.parts.PartThresholdExportBus;
import com.glodblock.github.extendedae.common.parts.PartThresholdLevelEmitter;
import com.glodblock.github.extendedae.common.tileentities.TileCaner;
import com.glodblock.github.extendedae.common.tileentities.TileCircuitCutter;
import com.glodblock.github.extendedae.common.tileentities.TileCrystalAssembler;
import com.glodblock.github.extendedae.common.tileentities.TileExCharger;
import com.glodblock.github.extendedae.common.tileentities.TileExInscriber;
import com.glodblock.github.extendedae.common.tileentities.TileExIOPort;
import com.glodblock.github.extendedae.common.tileentities.TileExMolecularAssembler;
import com.glodblock.github.extendedae.common.tileentities.TileIngredientBuffer;
import com.glodblock.github.extendedae.common.tileentities.TileWirelessConnector;
import com.glodblock.github.extendedae.common.tileentities.TileWirelessHub;
import com.tandem.api.ControlAction;
import com.tandem.api.ControlDescriptor;
import com.tandem.api.ControlKind;
import com.tandem.api.ControlResult;
import com.tandem.api.MachineContext;
import net.minecraft.core.BlockPos;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;

/**
 * ExtendedAE controls.
 *
 * <p>All standard AE2-compatible parts and blocks are covered by the shared public-API provider
 * (config inventory, enum settings, priority, pattern provider, drive/cell status). This subclass
 * adds the ExtendedAE-specific public state: threshold buses/emitters, tag and mod storage filters,
 * interface pages, caner mode, machine progress, wireless connector/hub frequency and ingredient
 * buffer contents.</p>
 */
final class ExtendedAeControlProvider extends Ae2PartControlProvider {
    private static final String THRESHOLD_EXPORT_MODE = "threshold_export.mode";
    private static final String THRESHOLD_EMITTER_UPPER = "threshold_emitter.upper";
    private static final String THRESHOLD_EMITTER_LOWER = "threshold_emitter.lower";
    private static final String TAG_STORAGE_WHITE = "tag_storage.white";
    private static final String TAG_STORAGE_BLACK = "tag_storage.black";
    private static final String MOD_STORAGE_FILTER = "mod_storage.filter";
    private static final String INTERFACE_PAGE = "interface.page";
    private static final String CANER_MODE = "caner.mode";
    private static final String CHARGER_WORKING = "charger.working";
    private static final String MACHINE_WORKING = "machine.working";
    private static final String MACHINE_PROGRESS = "machine.progress";
    private static final String INSCRIBER_SMASH = "inscriber.smash";
    private static final String INSCRIBER_PROGRESS = "inscriber.progress";
    private static final String MOLECULAR_POWERED = "molecular_assembler.powered";
    private static final String MOLECULAR_ACTIVE = "molecular_assembler.active";
    private static final String IO_PORT_ACTIVE = "io_port.active";
    private static final String WIRELESS_FREQUENCY = "wireless.frequency";
    private static final String WIRELESS_CONNECTED = "wireless.connected";
    private static final String WIRELESS_POWER = "wireless.power_use";
    private static final String HUB_PORT = "wireless_hub.port.";
    private static final String BUFFER = "buffer.";

    ExtendedAeControlProvider(String providerId, String targetModId, String adapterVersion,
                              String compiledApiVersion) {
        super(providerId, targetModId, adapterVersion, compiledApiVersion, "extendedae.");
    }

    @Override
    public boolean supports(MachineContext context) {
        return super.supports(context) || hasSpecial(context);
    }

    @Override
    public List<ControlDescriptor> describe(MachineContext context) {
        List<ControlDescriptor> controls = new ArrayList<>(super.describe(context));
        for (Target target : targets(context)) {
            try {
                describeSpecial(controls, target);
            } catch (RuntimeException ignored) {
                // One broken addon special must not hide the rest of the target.
            }
        }
        return List.copyOf(controls);
    }

    @Override
    protected ControlResult dispatch(MachineContext context, String controlId, ControlAction action,
                                     Map<String, Object> args) {
        ControlResult special = invokeSpecial(context, controlId, action, args);
        if (special != null) {
            return special;
        }
        return super.dispatch(context, controlId, action, args);
    }

    private boolean hasSpecial(MachineContext context) {
        if (context == null) {
            return false;
        }
        for (Target target : targets(context)) {
            if (isSpecial(target.object())) {
                return true;
            }
        }
        return false;
    }

    private static boolean isSpecial(Object object) {
        return object instanceof PartThresholdExportBus
                || object instanceof PartThresholdLevelEmitter
                || object instanceof PartTagStorageBus
                || object instanceof PartModStorageBus
                || object instanceof IPage
                || object instanceof TileCaner
                || object instanceof TileExCharger
                || object instanceof TileCircuitCutter
                || object instanceof TileCrystalAssembler
                || object instanceof TileExInscriber
                || object instanceof TileExMolecularAssembler
                || object instanceof TileExIOPort
                || object instanceof TileWirelessConnector
                || object instanceof TileWirelessHub
                || object instanceof IGenericInvHost;
    }

    private void describeSpecial(List<ControlDescriptor> controls, Target target) {
        Object object = target.object();
        String base = specialBase(target);
        if (object instanceof PartThresholdExportBus bus) {
            addEnum(controls, base + THRESHOLD_EXPORT_MODE, "Threshold mode", target,
                    bus.getMode());
        }
        if (object instanceof PartThresholdLevelEmitter emitter) {
            addLong(controls, base + THRESHOLD_EMITTER_UPPER, "Upper threshold", target,
                    safeLong(() -> emitter.getUpperValue()), true);
            addLong(controls, base + THRESHOLD_EMITTER_LOWER, "Lower threshold", target,
                    safeLong(() -> emitter.getLowerValue()), true);
        }
        if (object instanceof PartTagStorageBus bus) {
            addText(controls, base + TAG_STORAGE_WHITE, "Ore dictionary whitelist", target,
                    safeText(() -> bus.getTagFilter(true)));
            addText(controls, base + TAG_STORAGE_BLACK, "Ore dictionary blacklist", target,
                    safeText(() -> bus.getTagFilter(false)));
        }
        if (object instanceof PartModStorageBus bus) {
            addText(controls, base + MOD_STORAGE_FILTER, "Mod filter", target,
                    safeText(bus::getModNameFilter));
        }
        if (object instanceof IPage page) {
            addLong(controls, base + INTERFACE_PAGE, "Interface page", target,
                    safeInt(page::getPage), false);
        }
        if (object instanceof TileCaner caner) {
            addEnum(controls, base + CANER_MODE, "Caner mode", target, caner.getMode());
        }
        if (object instanceof TileExCharger charger) {
            addIndicator(controls, base + CHARGER_WORKING, "Charger working", target,
                    Boolean.toString(safeBool(charger::isWorking)));
        }
        if (object instanceof TileCircuitCutter cutter) {
            addIndicator(controls, base + MACHINE_WORKING, "Working", target,
                    Boolean.toString(safeBool(cutter::isWorking)));
            addIndicator(controls, base + MACHINE_PROGRESS, "Progress", target,
                    safeInt(cutter::getProgress) + "/" + TileCircuitCutter.MAX_PROGRESS);
        }
        if (object instanceof TileCrystalAssembler assembler) {
            addIndicator(controls, base + MACHINE_WORKING, "Working", target,
                    Boolean.toString(safeBool(assembler::isWorking)));
            addIndicator(controls, base + MACHINE_PROGRESS, "Progress", target,
                    safeInt(assembler::getProgress) + "/" + TileCrystalAssembler.MAX_PROGRESS);
        }
        if (object instanceof TileExInscriber inscriber) {
            addIndicator(controls, base + INSCRIBER_SMASH, "Inscriber smash", target,
                    Boolean.toString(safeBool(inscriber::isSmash)));
            addIndicator(controls, base + INSCRIBER_PROGRESS, "Inscriber progress", target,
                    safeInt(() -> inscriber.getProcessingTime(0)) + "/"
                            + safeInt(inscriber::getMaxProcessingTime));
        }
        if (object instanceof TileExMolecularAssembler assembler) {
            addIndicator(controls, base + MOLECULAR_POWERED, "Powered", target,
                    Boolean.toString(safeBool(assembler::isPowered)));
            addIndicator(controls, base + MOLECULAR_ACTIVE, "Active", target,
                    Boolean.toString(safeBool(assembler::isActive)));
        }
        if (object instanceof TileExIOPort port) {
            addIndicator(controls, base + IO_PORT_ACTIVE, "IO port active", target,
                    Boolean.toString(safeBool(port::isActive)));
        }
        if (object instanceof TileWirelessConnector connector) {
            addLong(controls, base + WIRELESS_FREQUENCY, "Wireless frequency", target,
                    safeLong(connector::getFrequency), true);
            addIndicator(controls, base + WIRELESS_CONNECTED, "Wireless connected", target,
                    Boolean.toString(safeBool(connector::isConnected)));
            addIndicator(controls, base + WIRELESS_POWER, "Wireless power use", target,
                    Double.toString(safeDouble(connector::getPowerUse)));
        }
        if (object instanceof TileWirelessHub hub) {
            for (int port = 0; port < TileWirelessHub.MAX_PORT; port++) {
                int index = port;
                String portBase = base + HUB_PORT + port + ".";
                addLong(controls, portBase + "frequency", "Hub port " + port + " frequency", target,
                        safeLong(() -> hub.getFrequency(index)), true);
                addIndicator(controls, portBase + "connected", "Hub port " + port + " connected",
                        target, Boolean.toString(safeBool(hub::isConnected)));
                addIndicator(controls, portBase + "other", "Hub port " + port + " peer", target,
                        point(hub.getOtherSide(index)));
            }
            addIndicator(controls, base + WIRELESS_POWER, "Hub power use", target,
                    Double.toString(safeDouble(hub::getPowerUse)));
        }
        if (object instanceof IGenericInvHost invHost) {
            try {
                GenericStackInv inv = invHost.getGenericInv();
                if (inv != null) {
                    int size = Math.max(0, inv.size());
                    for (int slot = 0; slot < size; slot++) {
                        GenericStack stack = inv.getStack(slot);
                        addIndicator(controls, base + BUFFER + slot, "Buffer " + slot, target,
                                stack == null ? "" : stack.what().getId() + " x" + stack.amount());
                    }
                }
            } catch (RuntimeException ignored) {
            }
        }
    }

    private ControlResult invokeSpecial(MachineContext context, String controlId,
                                        ControlAction action, Map<String, Object> args) {
        if (controlId == null) {
            return null;
        }
        for (Target target : targets(context)) {
            String base = specialBase(target);
            if (!controlId.startsWith(base)) {
                continue;
            }
            String suffix = controlId.substring(base.length());
            Object object = target.object();
            try {
                ControlResult result = invokeSpecial(target, object, suffix, action, args);
                if (result != null) {
                    return result;
                }
            } catch (RuntimeException error) {
                ControlResult result = ControlResult.fail("EXTENDEDAE_ERROR",
                        error.getClass().getSimpleName()
                                + (error.getMessage() == null ? "" : ": " + error.getMessage()));
                Audit.failure(providerId, controlId, action, result);
                return result;
            }
        }
        return null;
    }

    private ControlResult invokeSpecial(Target target, Object object, String suffix,
                                        ControlAction action, Map<String, Object> args) {
        if (object instanceof PartThresholdExportBus bus
                && THRESHOLD_EXPORT_MODE.equals(suffix)) {
            ThresholdMode value = enumArg(args, ThresholdMode.values(), bus.getMode());
            if (value == null) {
                return ControlResult.fail("BAD_VALUE", "Expected GREATER or LOWER");
            }
            bus.setMode(value);
            return ok("threshold mode -> " + value, target, "mode", value.name(), action, suffix);
        }
        if (object instanceof PartThresholdLevelEmitter emitter) {
            if (THRESHOLD_EMITTER_UPPER.equals(suffix)) {
                Long value = longArg(args);
                if (value == null) {
                    return ControlResult.fail("BAD_VALUE", "A long upper threshold is required");
                }
                emitter.setUpperValue(value);
                return ok("upper threshold -> " + value, target, "value", value, action, suffix);
            }
            if (THRESHOLD_EMITTER_LOWER.equals(suffix)) {
                Long value = longArg(args);
                if (value == null) {
                    return ControlResult.fail("BAD_VALUE", "A long lower threshold is required");
                }
                emitter.setLowerValue(value);
                return ok("lower threshold -> " + value, target, "value", value, action, suffix);
            }
        }
        if (object instanceof PartTagStorageBus bus) {
            if (TAG_STORAGE_WHITE.equals(suffix) || TAG_STORAGE_BLACK.equals(suffix)) {
                String text = firstString(args, "value", "text", "filter", "tag");
                if (text == null) {
                    return ControlResult.fail("BAD_VALUE", "A tag expression is required");
                }
                boolean white = TAG_STORAGE_WHITE.equals(suffix);
                bus.setTagFilter(text, white);
                return ok("tag filter -> " + text, target, "value", text, action, suffix);
            }
        }
        if (object instanceof PartModStorageBus bus && MOD_STORAGE_FILTER.equals(suffix)) {
            String text = firstString(args, "value", "text", "filter", "mod");
            if (text == null) {
                return ControlResult.fail("BAD_VALUE", "A mod id is required");
            }
            bus.setModNameFilter(text);
            return ok("mod filter -> " + text, target, "value", text, action, suffix);
        }
        if (object instanceof IPage page && INTERFACE_PAGE.equals(suffix)) {
            Integer value = intObject(args, "value", "page", "index");
            if (value == null) {
                return ControlResult.fail("BAD_VALUE", "An integer page is required");
            }
            page.setPage(Math.max(0, value));
            return ok("page -> " + value, target, "value", value, action, suffix);
        }
        if (object instanceof TileCaner caner && CANER_MODE.equals(suffix)) {
            CanerMode value = enumArg(args, CanerMode.values(), caner.getMode());
            if (value == null) {
                return ControlResult.fail("BAD_VALUE", "Expected FILL or EMPTY");
            }
            caner.setMode(value);
            return ok("caner mode -> " + value, target, "mode", value.name(), action, suffix);
        }
        if (object instanceof TileWirelessConnector connector
                && WIRELESS_FREQUENCY.equals(suffix)) {
            Long value = longArg(args);
            if (value == null) {
                return ControlResult.fail("BAD_VALUE", "A long frequency is required");
            }
            connector.setFrequency(value);
            return ok("frequency -> " + value, target, "value", value, action, suffix);
        }
        if (object instanceof TileWirelessHub hub && suffix.startsWith(HUB_PORT)) {
            String rest = suffix.substring(HUB_PORT.length());
            int dot = rest.indexOf('.');
            if (dot > 0) {
                int port;
                try {
                    port = Integer.parseInt(rest.substring(0, dot));
                } catch (NumberFormatException error) {
                    return ControlResult.fail("BAD_VALUE", "Malformed hub port");
                }
                String property = rest.substring(dot + 1);
                if ("frequency".equals(property)) {
                    Long value = longArg(args);
                    if (value == null) {
                        return ControlResult.fail("BAD_VALUE", "A long frequency is required");
                    }
                    hub.setFrequency(value, port);
                    return ok("hub port " + port + " frequency -> " + value, target, "value",
                            value, action, suffix);
                }
            }
        }
        if (suffix.startsWith(BUFFER) || isReadOnlySuffix(suffix)) {
            if (object instanceof IGenericInvHost || isReadOnlySuffix(suffix)) {
                return ControlResult.fail("READ_ONLY", "This ExtendedAE status is read-only");
            }
        }
        return null;
    }

    private static boolean isReadOnlySuffix(String suffix) {
        return CHARGER_WORKING.equals(suffix) || MACHINE_WORKING.equals(suffix)
                || MACHINE_PROGRESS.equals(suffix) || INSCRIBER_SMASH.equals(suffix)
                || INSCRIBER_PROGRESS.equals(suffix) || MOLECULAR_POWERED.equals(suffix)
                || MOLECULAR_ACTIVE.equals(suffix) || IO_PORT_ACTIVE.equals(suffix)
                || WIRELESS_CONNECTED.equals(suffix) || WIRELESS_POWER.equals(suffix)
                || suffix.endsWith(".connected") || suffix.endsWith(".other");
    }

    private String specialBase(Target target) {
        return target.side() == null ? "extendedae." : "extendedae." + target.side().getName() + ".";
    }

    private static void addEnum(List<ControlDescriptor> controls, String id, String label,
                                Target target, Enum<?> value) {
        Map<String, String> meta = targetMetaStatic(target);
        meta.put("value", value == null ? "" : value.name());
        meta.put("options", value == null ? "" : options(value.getClass()));
        controls.add(new ControlDescriptor(id, label, ControlKind.DROPDOWN, SELECT_ACTIONS,
                true, false, meta));
    }

    private static void addLong(List<ControlDescriptor> controls, String id, String label,
                                Target target, long value, boolean writable) {
        Map<String, String> meta = targetMetaStatic(target);
        meta.put("value", Long.toString(value));
        controls.add(new ControlDescriptor(id, label, ControlKind.TEXT_FIELD,
                writable ? NUMBER_ACTIONS : Set.of(), writable, false, meta));
    }

    private static void addText(List<ControlDescriptor> controls, String id, String label,
                                Target target, String value) {
        Map<String, String> meta = targetMetaStatic(target);
        meta.put("value", value == null ? "" : value);
        meta.put("options", "text");
        controls.add(new ControlDescriptor(id, label, ControlKind.TEXT_FIELD, TEXT_ACTIONS,
                true, false, meta));
    }

    private static void addIndicator(List<ControlDescriptor> controls, String id, String label,
                                     Target target, String value) {
        Map<String, String> meta = targetMetaStatic(target);
        meta.put("value", value == null ? "" : value);
        controls.add(new ControlDescriptor(id, label, ControlKind.INDICATOR, Set.of(), false,
                false, meta));
    }

    private static Map<String, String> targetMetaStatic(Target target) {
        Map<String, String> meta = new java.util.LinkedHashMap<>();
        meta.put("target", target.object().getClass().getSimpleName());
        if (target.side() != null) {
            meta.put("side", target.side().getName());
        }
        return meta;
    }

    private static String options(Class<?> enumClass) {
        Object[] values = enumClass.getEnumConstants();
        if (values == null) {
            return "";
        }
        List<String> names = new ArrayList<>();
        for (Object value : values) {
            names.add(((Enum<?>) value).name());
        }
        return String.join(",", names);
    }

    private ControlResult ok(String message, Target target, String key, Object value,
                             ControlAction action, String suffix) {
        Map<String, Object> data = targetData(target);
        data.put(key, value);
        ControlResult result = ControlResult.ok(message, data);
        Audit.success(providerId, specialBase(target) + suffix, action, result);
        return result;
    }

    @SuppressWarnings("unchecked")
    private static <T extends Enum<T>> T enumArg(Map<String, Object> args, T[] values, T fallback) {
        String text = firstString(args, "value", "text", "mode");
        Integer index = intObject(args, "index");
        if (index != null) {
            return index < 0 || index >= values.length ? null : values[index];
        }
        if (text == null) {
            return fallback;
        }
        String wanted = text.trim().toLowerCase(Locale.ROOT);
        for (T value : values) {
            if (value.name().toLowerCase(Locale.ROOT).equals(wanted)
                    || value.toString().toLowerCase(Locale.ROOT).equals(wanted)) {
                return value;
            }
        }
        return null;
    }

    private static Long longArg(Map<String, Object> args) {
        for (String key : new String[]{"value", "amount", "threshold", "frequency"}) {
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

    private static String point(BlockPos pos) {
        return pos == null ? "" : pos.getX() + "," + pos.getY() + "," + pos.getZ();
    }

    private static long safeLong(LongSupplier supplier) {
        try {
            return supplier.get();
        } catch (RuntimeException error) {
            return 0L;
        }
    }

    private static int safeInt(IntSupplier supplier) {
        try {
            return supplier.get();
        } catch (RuntimeException error) {
            return 0;
        }
    }

    private static boolean safeBool(BooleanSupplier supplier) {
        try {
            return supplier.get();
        } catch (RuntimeException error) {
            return false;
        }
    }

    private static double safeDouble(DoubleSupplier supplier) {
        try {
            return supplier.get();
        } catch (RuntimeException error) {
            return 0.0D;
        }
    }

    private static String safeText(TextSupplier supplier) {
        try {
            return supplier.get();
        } catch (RuntimeException error) {
            return "";
        }
    }

    @FunctionalInterface
    private interface LongSupplier {
        long get();
    }

    @FunctionalInterface
    private interface IntSupplier {
        int get();
    }

    @FunctionalInterface
    private interface BooleanSupplier {
        boolean get();
    }

    @FunctionalInterface
    private interface DoubleSupplier {
        double get();
    }

    @FunctionalInterface
    private interface TextSupplier {
        String get();
    }
}

