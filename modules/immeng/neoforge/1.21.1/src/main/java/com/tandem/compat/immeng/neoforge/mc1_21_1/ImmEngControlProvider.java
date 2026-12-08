package com.tandem.compat.immeng.neoforge.mc1_21_1;

import com.tandem.api.ControlAction;
import com.tandem.api.ControlDescriptor;
import com.tandem.api.ControlKind;
import com.tandem.api.ControlResult;
import com.tandem.api.MachineContext;
import com.tandem.api.MachineControlProvider;
import dev.technici4n.immeng.MEConnectorBlockEntity;

import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;

/**
 * Immersive Energistics connector status.
 *
 * <p>The 1.1.0-beta connector only exposes IE wire/grid connectivity; it has no public settings or
 * filter API. The adapter therefore reports an explicit {@code GUI_UNSUPPORTED} status instead of
 * inventing controls.</p>
 */
final class ImmEngControlProvider implements MachineControlProvider {
    private static final String STATUS = "immeng.connector.status";

    private final String providerId;
    private final String targetModId;
    private final String adapterVersion;
    private final String compiledApiVersion;

    ImmEngControlProvider(String providerId, String targetModId, String adapterVersion,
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
            return context.blockEntity(MEConnectorBlockEntity.class) != null;
        } catch (RuntimeException error) {
            return false;
        }
    }

    @Override
    public List<ControlDescriptor> describe(MachineContext context) {
        if (!supports(context)) {
            return List.of();
        }
        Map<String, String> meta = new LinkedHashMap<>();
        meta.put("status", "GUI_UNSUPPORTED");
        meta.put("code", "GUI_UNSUPPORTED");
        meta.put("value", "");
        meta.put("options", "none");
        meta.put("reason", "Immersive Energistics 1.1.0 exposes only IE wire/grid connectivity; "
                + "no public settings or filter API");
        return List.of(new ControlDescriptor(STATUS, "Connector", ControlKind.INDICATOR,
                Set.of(), false, false, meta));
    }

    @Override
    public ControlResult invoke(MachineContext context, String controlId, ControlAction action,
                                Map<String, Object> arguments) {
        ControlResult guard = ServerGuard.verify(context);
        if (guard != null) {
            return guard;
        }
        if (STATUS.equals(controlId)) {
            Map<String, Object> data = new LinkedHashMap<>();
            data.put("status", "GUI_UNSUPPORTED");
            data.put("code", "GUI_UNSUPPORTED");
            return ControlResult.fail("GUI_UNSUPPORTED",
                    "Immersive Energistics connector has no public control API", data);
        }
        return ControlResult.fail("UNKNOWN_CONTROL", "Unknown control '" + controlId + "'");
    }
}

