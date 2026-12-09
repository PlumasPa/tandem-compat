package com.tandem.compat.industrialforegoing.forge.mc1_20_1;

import com.buuz135.industrial.block.tile.IndustrialMachineTile;
import com.hrznstudio.titanium.block.redstone.RedstoneAction;
import com.hrznstudio.titanium.block.redstone.RedstoneManager;
import com.tandem.api.ControlAction;
import com.tandem.api.ControlDescriptor;
import com.tandem.api.ControlKind;
import com.tandem.api.ControlResult;
import com.tandem.api.MachineContext;
import com.tandem.api.MachineControlProvider;
import net.minecraft.world.level.block.entity.BlockEntity;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;

/**
 * Tandem controls for Industrial Foregoing (3.5.x, Forge 1.20.1).
 *
 * <p>Every IF machine extends {@link IndustrialMachineTile}, which exposes a Titanium
 * {@link RedstoneManager}. That manager is the one genuine server-side per-machine setting
 * shared by the whole family:</p>
 * <ul>
 *   <li>{@code industrialforegoing.redstone} &mdash; redstone mode
 *       ({@code IGNORE}, {@code NO_REDSTONE}, {@code WITH_REDSTONE}, {@code ONCE});</li>
 *   <li>{@code industrialforegoing.redstone_state} &mdash; read-only live input state.</li>
 * </ul>
 *
 * <p>Side configuration and range addons are GUI-only in 3.5.28: the side buttons are handled
 * by the machine container while the tile keeps no public per-side setter, and range plugins
 * are read from the addon item at GUI open time. No GUI is clicked, no packet is forged and no
 * NBT is written.</p>
 */
final class IndustrialForegoingControlProvider implements MachineControlProvider {
    private static final String REDSTONE = "industrialforegoing.redstone";
    private static final String REDSTONE_STATE = "industrialforegoing.redstone_state";

    private static final Set<ControlAction> SELECT_ACTIONS =
            Set.of(ControlAction.SET_VALUE, ControlAction.SELECT, ControlAction.SUBMIT);

    private final String providerId;
    private final String targetModId;
    private final String adapterVersion;
    private final String compiledApiVersion;

    IndustrialForegoingControlProvider(String providerId, String targetModId,
                                       String adapterVersion, String compiledApiVersion) {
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
                && context.blockEntity(BlockEntity.class) instanceof IndustrialMachineTile;
    }

    @Override
    public List<ControlDescriptor> describe(MachineContext context) {
        BlockEntity blockEntity = context == null ? null : context.blockEntity(BlockEntity.class);
        if (!(blockEntity instanceof IndustrialMachineTile<?> machine)) {
            return List.of();
        }
        List<ControlDescriptor> controls = new ArrayList<>();
        RedstoneManager<RedstoneAction> manager = machine.getRedstoneManager();
        if (manager != null) {
            Map<String, String> mode = new LinkedHashMap<>();
            mode.put("value", manager.getAction().name());
            mode.put("options", names());
            controls.add(new ControlDescriptor(REDSTONE, "Redstone mode",
                    ControlKind.DROPDOWN, SELECT_ACTIONS, true, false, mode));
            Map<String, String> state = new LinkedHashMap<>();
            state.put("value", Boolean.toString(manager.getLastRedstoneState()));
            state.put("should_work", Boolean.toString(manager.shouldWork()));
            state.put("scope", "global");
            controls.add(new ControlDescriptor(REDSTONE_STATE, "Redstone input",
                    ControlKind.INDICATOR, Set.of(), true, false, state));
        }
        return List.copyOf(controls);
    }

    @Override
    public ControlResult invoke(MachineContext context, String controlId, ControlAction action,
                                Map<String, Object> arguments) {
        ControlResult guard = ServerGuard.verify(context);
        if (guard != null) {
            return guard;
        }
        BlockEntity blockEntity = context.blockEntity(BlockEntity.class);
        if (!(blockEntity instanceof IndustrialMachineTile<?> machine)) {
            return ControlResult.fail("IF_NO_MACHINE",
                    "Block entity is not an Industrial Foregoing machine");
        }
        if (REDSTONE_STATE.equals(controlId)) {
            return ControlResult.fail("READ_ONLY", "Redstone input state is read-only");
        }
        if (!REDSTONE.equals(controlId)) {
            return ControlResult.fail("UNKNOWN_CONTROL",
                    "Unknown Industrial Foregoing control '" + controlId + "'");
        }
        RedstoneManager<RedstoneAction> manager = machine.getRedstoneManager();
        if (manager == null) {
            return ControlResult.fail("IF_NO_REDSTONE",
                    "This machine has no redstone manager");
        }
        String text = arguments == null ? null : firstString(arguments,
                "value", "text", "mode", "state");
        RedstoneAction parsed = parse(text);
        if (parsed == null) {
            return ControlResult.fail("BAD_VALUE", "Redstone mode must be one of " + names());
        }
        try {
            manager.setAction(parsed);
            blockEntity.setChanged();
            Map<String, Object> data = new LinkedHashMap<>();
            data.put("control", REDSTONE);
            data.put("value", parsed.name());
            return ControlResult.ok("redstone mode -> " + parsed.name(), data);
        } catch (RuntimeException error) {
            return ControlResult.fail("IF_ERROR", error.getClass().getSimpleName()
                    + (error.getMessage() == null ? "" : ": " + error.getMessage()));
        }
    }

    private static RedstoneAction parse(String text) {
        if (text == null || text.isBlank()) {
            return null;
        }
        String normalized = text.trim().toUpperCase(Locale.ROOT).replace(' ', '_');
        for (RedstoneAction action : RedstoneAction.values()) {
            if (action.name().equals(normalized)) {
                return action;
            }
        }
        // Accept the human labels used by the in-game GUI.
        return switch (normalized) {
            case "IGNORED", "DISABLED" -> RedstoneAction.IGNORE;
            case "LOW", "HIGH", "PULSE" -> switch (normalized) {
                case "LOW" -> RedstoneAction.NO_REDSTONE;
                case "HIGH" -> RedstoneAction.WITH_REDSTONE;
                default -> RedstoneAction.ONCE;
            };
            default -> null;
        };
    }

    private static String names() {
        StringBuilder joined = new StringBuilder();
        for (RedstoneAction action : RedstoneAction.values()) {
            if (joined.length() > 0) {
                joined.append(',');
            }
            joined.append(action.name());
        }
        return joined.toString();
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
}
