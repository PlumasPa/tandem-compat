package com.tandem.compat.ae2wtlib.neoforge.mc1_21_1;

import appeng.api.inventories.InternalInventory;
import appeng.api.stacks.GenericStack;
import appeng.api.util.IConfigManager;
import appeng.menu.me.common.MEStorageMenu;
import com.tandem.api.ControlAction;
import com.tandem.api.ControlDescriptor;
import com.tandem.api.ControlKind;
import com.tandem.api.ControlResult;
import com.tandem.api.MachineContext;
import de.mari_023.ae2wtlib.api.registration.WTDefinition;
import de.mari_023.ae2wtlib.api.results.ActionHostResult;
import de.mari_023.ae2wtlib.api.results.LongResult;
import de.mari_023.ae2wtlib.api.terminal.WTMenuHost;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;

/**
 * AE2WTLib wireless-terminal controls.
 *
 * <p>Uses the public {@code ae2wtlib_api} ({@link WTMenuHost}, {@link WTDefinition},
 * {@link LongResult}) and the public AE2 terminal menu contract. Binding is driven by the
 * terminal's own {@code updateConnectedAccessPoint()} path; the adapter never writes the quantum
 * bridge frequency or forges a client packet.</p>
 */
final class Ae2WtLibControlProvider extends Ae2PartControlProvider {
    private static final String TERMINAL = "ae2wtlib.terminal.";
    private static final String LINK = TERMINAL + "link";
    private static final String QUANTUM = TERMINAL + "quantum_bridge";
    private static final String REFRESH = TERMINAL + "refresh_binding";
    private static final String CLOSE_HOTKEY = TERMINAL + "close_hotkey";
    private static final String VIEW_CELLS = TERMINAL + "view_cells";
    private static final String SINGULARITY = TERMINAL + "singularity";
    private static final String DEFINITION = TERMINAL + "definition";
    private static final String SETTING = "ae2wtlib.setting.";
    private static final Set<ControlAction> BUTTON_ACTIONS =
            Set.of(ControlAction.CLICK, ControlAction.SET_VALUE);
    private static final Set<ControlAction> TOGGLE_ACTIONS =
            Set.of(ControlAction.CLICK, ControlAction.SET_VALUE, ControlAction.SELECT);

    Ae2WtLibControlProvider(String providerId, String targetModId, String adapterVersion,
                            String compiledApiVersion) {
        super(providerId, targetModId, adapterVersion, compiledApiVersion, "ae2wtlib.");
    }

    @Override
    public boolean supports(MachineContext context) {
        return host(context) != null || super.supports(context);
    }

    @Override
    public List<ControlDescriptor> describe(MachineContext context) {
        WTMenuHost host = host(context);
        if (host == null) {
            return super.describe(context);
        }
        Target target = new Target(null, host);
        List<ControlDescriptor> controls = new ArrayList<>();
        Map<String, String> linkMeta = targetMeta(target);
        try {
            linkMeta.put("value", Boolean.toString(host.getLinkStatus().connected()));
            linkMeta.put("status", String.valueOf(host.getLinkStatus().statusDescription()
                    .getString()));
        } catch (RuntimeException ignored) {
        }
        controls.add(new ControlDescriptor(LINK, "Wireless link", ControlKind.INDICATOR,
                Set.of(), false, false, linkMeta));

        Map<String, String> quantumMeta = targetMeta(target);
        quantumMeta.put("value", "");
        quantumMeta.put("status", "NotLinked");
        try {
            LongResult frequency = host.getQEFrequency();
            quantumMeta.put("value", Long.toString(frequency.result()));
            quantumMeta.put("status", frequency.status().name());
            if (frequency.valid()) {
                Level level = context.level(Level.class);
                ActionHostResult bridge = level == null ? null
                        : host.findQuantumBridge(level, frequency.result());
                if (bridge != null) {
                    quantumMeta.put("bridge", bridge.status().name());
                    quantumMeta.put("connected", Boolean.toString(bridge.valid()));
                }
            }
        } catch (RuntimeException ignored) {
        }
        controls.add(new ControlDescriptor(QUANTUM, "Quantum bridge", ControlKind.INDICATOR,
                Set.of(), false, false, quantumMeta));

        controls.add(new ControlDescriptor(REFRESH, "Refresh binding", ControlKind.BUTTON,
                BUTTON_ACTIONS, true, false, new LinkedHashMap<>()));

        Map<String, String> hotkeyMeta = targetMeta(target);
        try {
            hotkeyMeta.put("value", String.valueOf(host.getCloseHotkey()));
        } catch (RuntimeException ignored) {
        }
        controls.add(new ControlDescriptor(CLOSE_HOTKEY, "Close hotkey", ControlKind.INDICATOR,
                Set.of(), false, false, hotkeyMeta));

        Map<String, String> viewMeta = targetMeta(target);
        try {
            InternalInventory viewCells = host.getViewCellStorage();
            viewMeta.put("value", Integer.toString(viewCells == null ? 0 : viewCells.size()));
        } catch (RuntimeException ignored) {
        }
        controls.add(new ControlDescriptor(VIEW_CELLS, "View cells", ControlKind.INDICATOR,
                Set.of(), false, false, viewMeta));

        Map<String, String> singularityMeta = targetMeta(target);
        try {
            InternalInventory inventory = host.getSubInventory(WTMenuHost.INV_SINGULARITY);
            ItemStack stack = inventory == null || inventory.size() == 0
                    ? ItemStack.EMPTY : inventory.getStackInSlot(0);
            singularityMeta.put("value", stack == null || stack.isEmpty() ? ""
                    : BuiltInRegistries.ITEM.getKey(stack.getItem()).toString());
        } catch (RuntimeException ignored) {
        }
        controls.add(new ControlDescriptor(SINGULARITY, "Singularity", ControlKind.INDICATOR,
                Set.of(), false, false, singularityMeta));

        Map<String, String> definitionMeta = targetMeta(target);
        try {
            WTDefinition definition = WTDefinition.ofOrNull(host.getItemStack());
            if (definition != null) {
                definitionMeta.put("value", definition.terminalName());
                definitionMeta.put("hotkey", definition.hotkeyName());
                definitionMeta.put("upgrades", Integer.toString(definition.upgradeCount()));
            }
        } catch (RuntimeException ignored) {
        }
        controls.add(new ControlDescriptor(DEFINITION, "Terminal definition",
                ControlKind.INDICATOR, Set.of(), false, false, definitionMeta));

        MEStorageMenu menu = context.menu(MEStorageMenu.class);
        if (menu != null) {
            try {
                IConfigManager manager = menu.getConfigManager();
                if (manager != null) {
                    describeSettings(controls, "ae2wtlib.", target, manager);
                }
            } catch (RuntimeException ignored) {
            }
        }
        return List.copyOf(controls);
    }

    @Override
    protected ControlResult dispatch(MachineContext context, String controlId, ControlAction action,
                                     Map<String, Object> args) {
        WTMenuHost host = host(context);
        if (host == null) {
            return super.dispatch(context, controlId, action, args);
        }
        if (REFRESH.equals(controlId)) {
            host.updateConnectedAccessPoint();
            host.updateLinkStatus();
            ControlResult result = ControlResult.ok("wireless terminal binding refreshed");
            Audit.success(providerId, controlId, action, result);
            return result;
        }
        if (controlId.startsWith(SETTING)) {
            MEStorageMenu menu = context.menu(MEStorageMenu.class);
            if (menu == null) {
                return ControlResult.fail("NO_SUCH_SETTING", "Terminal menu is not open");
            }
            IConfigManager manager = menu.getConfigManager();
            if (manager == null) {
                return ControlResult.fail("NO_SUCH_SETTING", "Terminal has no config manager");
            }
            String name = controlId.substring(SETTING.length());
            appeng.api.config.Setting<?> setting = null;
            for (appeng.api.config.Setting<?> candidate : manager.getSettings()) {
                if (candidate.getName().equals(name)) {
                    setting = candidate;
                    break;
                }
            }
            if (setting == null) {
                return ControlResult.fail("NO_SUCH_SETTING", "Unknown setting '" + name + "'");
            }
            String text = firstString(args, "value", "text", "mode");
            Integer index = intObject(args, "index");
            Enum<?> value = matchValue(setting, text, index);
            if (value == null) {
                return ControlResult.fail("BAD_VALUE",
                        "Expected one of " + optionNames(setting));
            }
            putSetting(manager, setting, value);
            ControlResult result = ControlResult.ok(name + " -> " + value.name());
            Audit.success(providerId, controlId, ControlAction.SET_VALUE, result);
            return result;
        }
        if (controlId.startsWith(TERMINAL)) {
            return ControlResult.fail("READ_ONLY", "Wireless-terminal status is read-only");
        }
        return super.dispatch(context, controlId, action, args);
    }

    private WTMenuHost host(MachineContext context) {
        if (context == null) {
            return null;
        }
        try {
            MEStorageMenu menu = context.menu(MEStorageMenu.class);
            if (menu != null && menu.getHost() instanceof WTMenuHost host) {
                return host;
            }
            appeng.menu.AEBaseMenu base = context.menu(appeng.menu.AEBaseMenu.class);
            if (base != null && base.getTarget() instanceof WTMenuHost host) {
                return host;
            }
        } catch (RuntimeException ignored) {
        }
        return null;
    }
}

