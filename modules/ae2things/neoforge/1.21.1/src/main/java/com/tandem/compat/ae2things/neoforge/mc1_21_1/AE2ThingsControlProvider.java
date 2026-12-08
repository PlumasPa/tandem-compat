package com.tandem.compat.ae2things.neoforge.mc1_21_1;

import com.tandem.api.ControlAction;
import com.tandem.api.ControlDescriptor;
import com.tandem.api.ControlKind;
import com.tandem.api.ControlResult;
import com.tandem.api.MachineContext;
import com.tandem.api.MachineControlProvider;

import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;

/**
 * Explicit "known but no public control API" adapter for AE2 Things 1.4.2-beta.
 *
 * <p>1.4.2-beta registers only storage-cell items ({@code DISKDrive},
 * {@code IDISKCellItem}) and no block entity or menu. Tandem controls are attached to a
 * block/menu context, so this provider stays inert and never fabricates item-NBT controls.
 * The reason is surfaced as {@code GUI_UNSUPPORTED} in the module docs instead of pretending
 * the addon has machine controls.</p>
 */
final class AE2ThingsControlProvider implements MachineControlProvider {
    static final String REASON = "AE2 Things 1.4.2-beta adds only DISK storage items; "
            + "no BlockEntity or AbstractContainerMenu is registered (missing: a block entity "
            + "class and menu class to attach controls to)";

    private final String providerId;
    private final String targetModId;
    private final String adapterVersion;
    private final String compiledApiVersion;

    AE2ThingsControlProvider(String providerId, String targetModId, String adapterVersion,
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
        return false;
    }

    @Override
    public List<ControlDescriptor> describe(MachineContext context) {
        return List.of();
    }

    @Override
    public ControlResult invoke(MachineContext context, String controlId, ControlAction action,
                                Map<String, Object> arguments) {
        ControlResult guard = ServerGuard.verify(context);
        if (guard != null) {
            return guard;
        }
        Map<String, Object> data = new LinkedHashMap<>();
        data.put("status", "GUI_UNSUPPORTED");
        data.put("code", "GUI_UNSUPPORTED");
        data.put("reason", REASON);
        return ControlResult.fail("GUI_UNSUPPORTED", REASON, data);
    }
}
