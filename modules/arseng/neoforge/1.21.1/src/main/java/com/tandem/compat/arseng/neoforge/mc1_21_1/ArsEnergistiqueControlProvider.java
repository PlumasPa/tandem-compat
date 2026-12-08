package com.tandem.compat.arseng.neoforge.mc1_21_1;

import appeng.blockentity.powersink.IExternalPowerSink;
import com.tandem.api.ControlAction;
import com.tandem.api.ControlDescriptor;
import com.tandem.api.ControlKind;
import com.tandem.api.ControlResult;
import com.tandem.api.MachineContext;
import gripe._90.arseng.block.entity.MESourceJarBlockEntity;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;

/**
 * Ars 脡nergistique energy/source controls.
 *
 * <p>The source converter is a public {@link IExternalPowerSink}; its AE charge, capacity and power
 * flow are read-only here. The ME Source Jar exposes its stored source and capacity. Ars Nouveau's
 * own source-capability API remains authoritative; the adapter never fabricates source.</p>
 */
final class ArsEnergistiqueControlProvider extends Ae2PartControlProvider {
    private static final String CONVERTER = "arseng.converter.";
    private static final String JAR = "arseng.source_jar.";

    ArsEnergistiqueControlProvider(String providerId, String targetModId, String adapterVersion,
                                   String compiledApiVersion) {
        super(providerId, targetModId, adapterVersion, compiledApiVersion, "arseng.");
    }

    @Override
    public boolean supports(MachineContext context) {
        return super.supports(context) || hasPowerTarget(context);
    }

    @Override
    public List<ControlDescriptor> describe(MachineContext context) {
        List<ControlDescriptor> controls = new ArrayList<>(super.describe(context));
        for (Target target : targets(context)) {
            Object object = target.object();
            String base = target.side() == null ? "arseng." : "arseng." + target.side().getName() + ".";
            if (object instanceof IExternalPowerSink sink) {
                addIndicator(controls, base + CONVERTER + "ae_stored", "AE charge", target,
                        Double.toString(safeDouble(sink::getAECurrentPower)), "AE");
                addIndicator(controls, base + CONVERTER + "ae_max", "AE capacity", target,
                        Double.toString(safeDouble(sink::getAEMaxPower)), "AE");
                addIndicator(controls, base + CONVERTER + "power_flow", "Power flow", target,
                        safeText(() -> String.valueOf(sink.getPowerFlow())), "");
            }
            if (object instanceof MESourceJarBlockEntity jar) {
                addIndicator(controls, base + JAR + "source", "Source", target,
                        Integer.toString(safeInt(jar::getSource)), "source");
                addIndicator(controls, base + JAR + "capacity", "Source capacity", target,
                        Integer.toString(safeInt(jar::getSourceCapacity)), "source");
                addIndicator(controls, base + JAR + "max_receive", "Max receive", target,
                        Integer.toString(safeInt(jar::getMaxReceive)), "source/t");
                addIndicator(controls, base + JAR + "max_extract", "Max extract", target,
                        Integer.toString(safeInt(jar::getMaxExtract)), "source/t");
            }
        }
        return List.copyOf(controls);
    }

    @Override
    protected ControlResult dispatch(MachineContext context, String controlId, ControlAction action,
                                     Map<String, Object> args) {
        if (controlId != null && controlId.startsWith("arseng.")
                && (controlId.contains(CONVERTER) || controlId.contains(JAR))) {
            return ControlResult.fail("READ_ONLY", "Ars 脡nergistique energy status is read-only");
        }
        return super.dispatch(context, controlId, action, args);
    }

    private boolean hasPowerTarget(MachineContext context) {
        if (context == null) {
            return false;
        }
        for (Target target : targets(context)) {
            if (target.object() instanceof IExternalPowerSink
                    || target.object() instanceof MESourceJarBlockEntity) {
                return true;
            }
        }
        return false;
    }

    private static void addIndicator(List<ControlDescriptor> controls, String id, String label,
                                     Target target, String value, String unit) {
        Map<String, String> meta = new LinkedHashMap<>();
        meta.put("target", target.object().getClass().getSimpleName());
        if (target.side() != null) {
            meta.put("side", target.side().getName());
        }
        meta.put("value", value == null ? "" : value);
        if (unit != null && !unit.isEmpty()) {
            meta.put("unit", unit);
        }
        controls.add(new ControlDescriptor(id, label, ControlKind.INDICATOR, Set.of(), false,
                false, meta));
    }

    private static double safeDouble(DoubleSupplier supplier) {
        try {
            return supplier.get();
        } catch (RuntimeException error) {
            return 0.0D;
        }
    }

    private static int safeInt(IntSupplier supplier) {
        try {
            return supplier.get();
        } catch (RuntimeException error) {
            return 0;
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
    private interface DoubleSupplier {
        double get();
    }

    @FunctionalInterface
    private interface IntSupplier {
        int get();
    }

    @FunctionalInterface
    private interface TextSupplier {
        String get();
    }
}

