package com.tandem.compat.appflux.neoforge.mc1_21_1;

import com.glodblock.github.appflux.common.me.service.IEnergyDistributor;
import com.glodblock.github.appflux.common.parts.PartFluxAccessor;
import com.glodblock.github.appflux.common.tileentities.TileFluxAccessor;
import com.tandem.api.ControlAction;
import com.tandem.api.ControlDescriptor;
import com.tandem.api.ControlKind;
import com.tandem.api.ControlResult;
import com.tandem.api.MachineContext;
import net.neoforged.neoforge.energy.IEnergyStorage;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;

/**
 * AppliedFlux accessor controls.
 *
 * <p>The public {@link IEnergyDistributor} contract supplies the fast-mode flag and the active
 * state. {@link PartFluxAccessor} and {@link TileFluxAccessor} additionally expose their local FE
 * buffer through {@link IEnergyStorage}. Network-wide FE accounting is performed by AppliedFlux's
 * own grid service and is not duplicated here.</p>
 */
final class AppFluxControlProvider extends Ae2PartControlProvider {
    private static final String ACCESSOR = "appflux.accessor.";
    private static final String FAST_MODE = ACCESSOR + "fast_mode";
    private static final String ACTIVE = ACCESSOR + "active";
    private static final String BUFFER = ACCESSOR + "buffer";
    private static final Set<ControlAction> TOGGLE_ACTIONS =
            Set.of(ControlAction.CLICK, ControlAction.SET_VALUE, ControlAction.SELECT);

    AppFluxControlProvider(String providerId, String targetModId, String adapterVersion,
                           String compiledApiVersion) {
        super(providerId, targetModId, adapterVersion, compiledApiVersion, "appflux.");
    }

    @Override
    public boolean supports(MachineContext context) {
        if (super.supports(context)) {
            return true;
        }
        return accessor(context) != null;
    }

    @Override
    public List<ControlDescriptor> describe(MachineContext context) {
        List<ControlDescriptor> controls = new ArrayList<>(super.describe(context));
        Target target = accessor(context);
        if (target == null) {
            return List.copyOf(controls);
        }
        IEnergyDistributor accessor = (IEnergyDistributor) target.object();
        Map<String, String> fastMeta = targetMeta(target);
        fastMeta.put("value", Boolean.toString(safeFast(accessor)));
        controls.add(new ControlDescriptor(FAST_MODE, "Fast mode" + sideSuffix(target),
                ControlKind.TOGGLE, TOGGLE_ACTIONS, true, false, fastMeta));
        Map<String, String> activeMeta = targetMeta(target);
        activeMeta.put("value", Boolean.toString(safeActive(accessor)));
        controls.add(new ControlDescriptor(ACTIVE, "Active" + sideSuffix(target),
                ControlKind.INDICATOR, Set.of(), false, false, activeMeta));
        IEnergyStorage energy = null;
        try {
            energy = energyStorage(target.object());
        } catch (RuntimeException ignored) {
        }
        if (energy != null) {
            Map<String, String> bufferMeta = targetMeta(target);
            bufferMeta.put("value", Integer.toString(safeStored(energy)));
            bufferMeta.put("max", Integer.toString(safeCapacity(energy)));
            bufferMeta.put("unit", "FE");
            controls.add(new ControlDescriptor(BUFFER, "Local buffer" + sideSuffix(target),
                    ControlKind.INDICATOR, Set.of(), false, false, bufferMeta));
        }
        return List.copyOf(controls);
    }

    @Override
    protected ControlResult dispatch(MachineContext context, String controlId, ControlAction action,
                                     Map<String, Object> args) {
        if (FAST_MODE.equals(controlId)) {
            Target target = accessor(context);
            if (target == null) {
                return ControlResult.fail("NO_SUCH_CONTROL", "No AppliedFlux accessor here");
            }
            Boolean requested = booleanArgument(args, "value", "enabled", "fast", "mode");
            if (requested == null) {
                return ControlResult.fail("BAD_VALUE", "A boolean fast-mode value is required");
            }
            ((IEnergyDistributor) target.object()).setFastMode(requested);
            markDirty(context, target);
            Map<String, Object> data = targetData(target);
            data.put("value", requested);
            ControlResult result = ControlResult.ok("fast mode -> " + requested, data);
            Audit.success(providerId, controlId, action, result);
            return result;
        }
        if (ACTIVE.equals(controlId) || BUFFER.equals(controlId)) {
            return ControlResult.fail("READ_ONLY", "AppliedFlux status controls are read-only");
        }
        return super.dispatch(context, controlId, action, args);
    }

    private Target accessor(MachineContext context) {
        if (context == null) {
            return null;
        }
        for (Target target : targets(context)) {
            if (target.object() instanceof IEnergyDistributor) {
                return target;
            }
        }
        return null;
    }

    private static IEnergyStorage energyStorage(Object object) {
        if (object instanceof PartFluxAccessor part) {
            return part.getEnergyStorage();
        }
        if (object instanceof TileFluxAccessor tile) {
            return tile.getEnergyStorage();
        }
        return null;
    }

    private static boolean safeFast(IEnergyDistributor accessor) {
        try {
            return accessor.isFastMode();
        } catch (RuntimeException error) {
            return false;
        }
    }

    private static boolean safeActive(IEnergyDistributor accessor) {
        try {
            return accessor.isActive();
        } catch (RuntimeException error) {
            return false;
        }
    }

    private static int safeStored(IEnergyStorage storage) {
        try {
            return storage.getEnergyStored();
        } catch (RuntimeException error) {
            return 0;
        }
    }

    private static int safeCapacity(IEnergyStorage storage) {
        try {
            return storage.getMaxEnergyStored();
        } catch (RuntimeException error) {
            return 0;
        }
    }

    private static Boolean booleanArgument(Map<String, Object> args, String... keys) {
        for (String key : keys) {
            Object raw = args.get(key);
            if (raw instanceof Boolean value) {
                return value;
            }
            if (raw != null) {
                String text = String.valueOf(raw).trim().toLowerCase(Locale.ROOT);
                if ("true".equals(text) || "on".equals(text) || "yes".equals(text)
                        || "1".equals(text) || "fast".equals(text)) {
                    return true;
                }
                if ("false".equals(text) || "off".equals(text) || "no".equals(text)
                        || "0".equals(text) || "slow".equals(text)) {
                    return false;
                }
            }
        }
        return null;
    }
}

