package com.tandem.compat.appflux.neoforge.mc1_21_1;

import com.glodblock.github.appflux.common.tileentities.TileFluxAccessor;
import com.tandem.api.ControlAction;
import com.tandem.api.ControlDescriptor;
import com.tandem.api.ControlKind;
import com.tandem.api.ControlResult;
import com.tandem.api.MachineContext;
import com.tandem.api.MachineControlProvider;
import net.neoforged.neoforge.energy.IEnergyStorage;

import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;

/**
 * Tandem controls for AppliedFlux (2.1.x, NeoForge 1.21.1).
 *
 * <p>AppliedFlux stores FE in AE2 cells and exposes a Flux Accessor block that distributes network
 * energy. The adapter uses the public block-entity API:</p>
 * <ul>
 *   <li>{@link TileFluxAccessor#isFastMode()} / {@code setFastMode(boolean)} &mdash; the accessor's
 *       fast-transfer policy;</li>
 *   <li>{@link TileFluxAccessor#isActive()} &mdash; grid connection state;</li>
 *   <li>{@link TileFluxAccessor#getEnergyStorage()} &mdash; read-only FE buffer view.</li>
 * </ul>
 *
 * <p>The FE buffer is reported, never fabricated: the adapter does not call
 * {@code receiveEnergy}/{@code extractEnergy}, so it cannot create or void energy.</p>
 */
final class AppFluxControlProvider implements MachineControlProvider {
    private static final String PREFIX = "appflux.";
    private static final String FAST_MODE = PREFIX + "accessor.fast_mode";

    private static final Set<ControlAction> TOGGLE_ACTIONS =
            Set.of(ControlAction.CLICK, ControlAction.SET_VALUE, ControlAction.SELECT);

    private final String providerId;
    private final String targetModId;
    private final String adapterVersion;
    private final String compiledApiVersion;

    AppFluxControlProvider(String providerId, String targetModId, String adapterVersion,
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
        return context.blockEntity(TileFluxAccessor.class) != null;
    }

    @Override
    public List<ControlDescriptor> describe(MachineContext context) {
        TileFluxAccessor accessor = context == null
                ? null : context.blockEntity(TileFluxAccessor.class);
        if (accessor == null) {
            return List.of();
        }
        boolean fastMode;
        boolean active;
        try {
            fastMode = accessor.isFastMode();
            active = accessor.isActive();
        } catch (RuntimeException error) {
            return List.of();
        }

        Map<String, String> fastMetadata = new LinkedHashMap<>();
        fastMetadata.put("value", Boolean.toString(fastMode));
        fastMetadata.put("options", "true,false");

        Map<String, String> activeMetadata = new LinkedHashMap<>();
        activeMetadata.put("value", Boolean.toString(active));
        activeMetadata.put("options", "true,false");

        Map<String, String> energyMetadata = new LinkedHashMap<>();
        IEnergyStorage storage = null;
        try {
            storage = accessor.getEnergyStorage();
        } catch (RuntimeException ignored) {
            // A grid that is not ready has no buffer view yet.
        }
        long stored = 0L;
        long max = 0L;
        if (storage != null) {
            try {
                stored = Integer.toUnsignedLong(storage.getEnergyStored());
                max = Integer.toUnsignedLong(storage.getMaxEnergyStored());
            } catch (RuntimeException ignored) {
                stored = 0L;
                max = 0L;
            }
        }
        energyMetadata.put("value", Long.toString(stored));
        energyMetadata.put("unit", "FE");
        energyMetadata.put("max", Long.toString(max));
        energyMetadata.put("percent", max <= 0 ? "0" : Long.toString(stored * 100L / max));

        Map<String, String> limits = new LinkedHashMap<>();
        limits.put("value", Boolean.toString(storage != null));
        limits.put("note", "FE buffer is read-only; the accessor distributes network energy");
        return List.of(
                new ControlDescriptor(FAST_MODE, "Accessor fast mode", ControlKind.TOGGLE,
                        TOGGLE_ACTIONS, true, false, fastMetadata),
                new ControlDescriptor(PREFIX + "accessor.active", "Accessor active",
                        ControlKind.INDICATOR, Set.of(), true, false, activeMetadata),
                new ControlDescriptor(PREFIX + "accessor.energy", "Accessor FE buffer",
                        ControlKind.INDICATOR, Set.of(), true, false, energyMetadata),
                new ControlDescriptor(PREFIX + "accessor.energy_view", "Accessor buffer view",
                        ControlKind.INDICATOR, Set.of(), true, false, limits)
        );
    }

    @Override
    public ControlResult invoke(MachineContext context, String controlId, ControlAction action,
                                Map<String, Object> arguments) {
        ControlResult guard = ServerGuard.verify(context);
        if (guard != null) {
            return guard;
        }
        TileFluxAccessor accessor = context.blockEntity(TileFluxAccessor.class);
        if (accessor == null) {
            return ControlResult.fail("APPFLUX_NO_ACCESSOR",
                    "Block entity is not an AppliedFlux flux accessor");
        }
        Map<String, Object> args = arguments == null ? Map.of() : arguments;
        try {
            if (FAST_MODE.equals(controlId)) {
                Boolean desired = desiredBoolean(args, accessor.isFastMode());
                if (desired == null) {
                    return ControlResult.fail("BAD_VALUE",
                            "Expected true/false for accessor fast mode");
                }
                accessor.setFastMode(desired);
                accessor.setChanged();
                Map<String, Object> data = new LinkedHashMap<>();
                data.put("control", controlId);
                data.put("value", desired);
                return ControlResult.ok("accessor fast mode -> " + desired, data);
            }
            if ((PREFIX + "accessor.active").equals(controlId)
                    || (PREFIX + "accessor.energy").equals(controlId)
                    || (PREFIX + "accessor.energy_view").equals(controlId)) {
                return ControlResult.fail("READ_ONLY",
                        "AppliedFlux accessor status and FE buffer are read-only");
            }
        } catch (RuntimeException error) {
            return ControlResult.fail("APPFLUX_ERROR", describeError(error));
        }
        return ControlResult.fail("UNKNOWN_CONTROL", "Unknown AppliedFlux control '"
                + controlId + "'");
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

    private static String describeError(RuntimeException error) {
        return error.getClass().getSimpleName()
                + (error.getMessage() == null ? "" : ": " + error.getMessage());
    }
}
