package com.tandem.compat.appmek.neoforge.mc1_21_1;

import appeng.api.implementations.blockentities.IChestOrDrive;
import appeng.api.parts.IPartHost;
import appeng.menu.me.common.MEStorageMenu;
import appeng.menu.me.crafting.CraftingCPUMenu;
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
 * Explicit "known but no public control API" adapter.
 *
 * <p>Registers for the AE2 context the addon actually modifies and reports a single read-only
 * {@code <prefix>status} indicator with {@code status=GUI_UNSUPPORTED}. This keeps the absence of
 * an API visible to the AI instead of silently pretending the addon has controls.</p>
 */
final class UnsupportedControlProvider implements MachineControlProvider {
    private static final String PREFIX = "appmek.";
    private static final String STATUS = PREFIX + "status";
    private static final String KIND = "storage_menu_or_part";

    private final String providerId;
    private final String targetModId;
    private final String adapterVersion;
    private final String compiledApiVersion;

    UnsupportedControlProvider(String providerId, String targetModId, String adapterVersion,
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
        if (context == null || "none".equals(KIND)) {
            return false;
        }
        try {
            if ("part_host".equals(KIND)) {
                return context.blockEntity(IPartHost.class) != null;
            }
            if ("storage_menu".equals(KIND)) {
                return context.menu(MEStorageMenu.class) != null;
            }
            if ("cpu_menu".equals(KIND)) {
                return context.menu(CraftingCPUMenu.class) != null;
            }
            if ("drive".equals(KIND)) {
                return context.blockEntity(IChestOrDrive.class) != null;
            }
            if ("storage_menu_or_part".equals(KIND)) {
                return context.menu(MEStorageMenu.class) != null
                        || context.blockEntity(IPartHost.class) != null;
            }
        } catch (RuntimeException ignored) {
        }
        return false;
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
        meta.put("reason", "Applied Mekanistics 1.6.3 exposes chemical cells and P2P parts but no public GUI/config API");
        return List.of(new ControlDescriptor(STATUS, "Chemical storage", ControlKind.INDICATOR,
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
            data.put("reason", "Applied Mekanistics 1.6.3 exposes chemical cells and P2P parts but no public GUI/config API");
            return ControlResult.fail("GUI_UNSUPPORTED", "Applied Mekanistics 1.6.3 exposes chemical cells and P2P parts but no public GUI/config API", data);
        }
        return ControlResult.fail("UNKNOWN_CONTROL", "Unknown control '" + controlId + "'");
    }
}

