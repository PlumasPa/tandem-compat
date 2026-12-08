package com.tandem.compat.ae2wtlib.neoforge.mc1_21_1;

import appeng.api.implementations.items.IAEItemPowerStorage;
import appeng.api.implementations.menuobjects.ItemMenuHost;
import appeng.items.tools.powered.WirelessTerminalItem;
import appeng.menu.AEBaseMenu;
import com.tandem.api.ControlAction;
import com.tandem.api.ControlDescriptor;
import com.tandem.api.ControlKind;
import com.tandem.api.ControlResult;
import com.tandem.api.MachineContext;
import com.tandem.api.MachineControlProvider;
import de.mari_023.ae2wtlib.api.AE2wtlibAPI;
import de.mari_023.ae2wtlib.api.registration.WTDefinition;
import de.mari_023.ae2wtlib.api.terminal.ItemWT;
import net.minecraft.core.BlockPos;
import net.minecraft.core.GlobalPos;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceKey;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;

import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;

/**
 * Tandem controls for AE2WTLib (19.3.x, NeoForge 1.21.1) wireless terminals.
 *
 * <p>The adapter targets an open AE2WTLib item menu. {@link AEBaseMenu#getTarget()} returns the
 * public {@link ItemMenuHost}, which supplies the terminal {@link ItemStack}; no slot indexes or
 * client widgets are used.</p>
 *
 * <ul>
 *   <li>{@code ae2wtlib.wireless.linked} / {@code .binding} &mdash; current grid link;</li>
 *   <li>{@code ae2wtlib.wireless.bind} &mdash; bind to {@code x,y,z,dimension} through AE2's public
 *       {@link WirelessTerminalItem#LINKABLE_HANDLER} (destructive: replaces the previous
 *       link);</li>
 *   <li>{@code ae2wtlib.wireless.unbind} &mdash; clear the link (destructive);</li>
 *   <li>{@code ae2wtlib.wireless.terminal} &mdash; current WUT terminal (read-only);</li>
 *   <li>{@code ae2wtlib.wireless.power} &mdash; AE energy buffer (read-only);</li>
 *   <li>{@code ae2wtlib.wireless.universal} &mdash; universal-terminal flag (read-only).</li>
 * </ul>
 *
 * <p>Binding uses the same handler the wireless terminal item itself registers. The adapter does
 * not write NBT, forge packets or click a screen.</p>
 */
final class Ae2WtLibControlProvider implements MachineControlProvider {
    private static final String PREFIX = "ae2wtlib.";
    private static final String BIND = PREFIX + "wireless.bind";
    private static final String UNBIND = PREFIX + "wireless.unbind";

    private static final Set<ControlAction> BIND_ACTIONS =
            Set.of(ControlAction.CLICK, ControlAction.SET_VALUE, ControlAction.SUBMIT);

    private final String providerId;
    private final String targetModId;
    private final String adapterVersion;
    private final String compiledApiVersion;

    Ae2WtLibControlProvider(String providerId, String targetModId, String adapterVersion,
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
        ItemStack stack = stack(context);
        return stack != null && stack.getItem() instanceof ItemWT;
    }

    @Override
    public List<ControlDescriptor> describe(MachineContext context) {
        ItemStack stack = stack(context);
        if (stack == null || !(stack.getItem() instanceof ItemWT)) {
            return List.of();
        }
        WirelessTerminalItem terminal = (WirelessTerminalItem) stack.getItem();

        GlobalPos linked;
        try {
            linked = terminal.getLinkedPosition(stack);
        } catch (RuntimeException ignored) {
            linked = null;
        }
        Map<String, String> linkedMetadata = new LinkedHashMap<>();
        linkedMetadata.put("value", linked == null ? ""
                : linked.dimension().location() + ":" + formatPos(linked.pos()));
        linkedMetadata.put("options", "true,false");
        linkedMetadata.put("bound", Boolean.toString(linked != null));

        Map<String, String> bindingMetadata = new LinkedHashMap<>();
        bindingMetadata.put("value", linked == null ? "" : formatPos(linked.pos()));
        bindingMetadata.put("pos", linked == null ? "" : formatPos(linked.pos()));
        bindingMetadata.put("dimension", linked == null ? ""
                : linked.dimension().location().toString());
        bindingMetadata.put("arguments", "x,y,z,dimension");

        Map<String, String> bindMetadata = new LinkedHashMap<>();
        bindMetadata.put("arguments", "x,y,z,dimension");
        bindMetadata.put("dimension", context.dimensionId());
        bindMetadata.put("value", linked == null ? "" : formatPos(linked.pos()));
        bindMetadata.put("note", "binding replaces the current grid link");

        WTDefinition definition = WTDefinition.ofOrNull(stack);
        Map<String, String> terminalMetadata = new LinkedHashMap<>();
        terminalMetadata.put("value", definition == null ? "" : definition.terminalName());
        terminalMetadata.put("translation", definition == null ? "" : definition.translationKey());
        terminalMetadata.put("universal", Boolean.toString(AE2wtlibAPI.isUniversalTerminal(stack)));

        Map<String, String> powerMetadata = new LinkedHashMap<>();
        double current = 0.0D;
        double max = 0.0D;
        if (stack.getItem() instanceof IAEItemPowerStorage powerStorage) {
            try {
                current = powerStorage.getAECurrentPower(stack);
                max = powerStorage.getAEMaxPower(stack);
            } catch (RuntimeException ignored) {
                current = 0.0D;
                max = 0.0D;
            }
        }
        powerMetadata.put("value", Long.toString(Math.round(current)));
        powerMetadata.put("max", Long.toString(Math.round(max)));
        powerMetadata.put("unit", "AE");
        powerMetadata.put("percent", max <= 0.0D ? "0"
                : Long.toString(Math.round(current * 100.0D / max)));

        return List.of(
                new ControlDescriptor(PREFIX + "wireless.linked", "Grid link",
                        ControlKind.INDICATOR, Set.of(), true, false, linkedMetadata),
                new ControlDescriptor(PREFIX + "wireless.binding", "Binding target",
                        ControlKind.INDICATOR, Set.of(), true, false, bindingMetadata),
                new ControlDescriptor(BIND, "Bind wireless terminal", ControlKind.TEXT_FIELD,
                        BIND_ACTIONS, true, true, bindMetadata),
                new ControlDescriptor(UNBIND, "Unbind wireless terminal", ControlKind.BUTTON,
                        Set.of(ControlAction.CLICK), true, true, Map.of("value",
                        Boolean.toString(linked != null))),
                new ControlDescriptor(PREFIX + "wireless.terminal", "Current terminal",
                        ControlKind.INDICATOR, Set.of(), true, false, terminalMetadata),
                new ControlDescriptor(PREFIX + "wireless.power", "Terminal AE power",
                        ControlKind.INDICATOR, Set.of(), true, false, powerMetadata),
                new ControlDescriptor(PREFIX + "wireless.universal", "Universal terminal",
                        ControlKind.INDICATOR, Set.of(), true, false,
                        Map.of("value", Boolean.toString(AE2wtlibAPI.isUniversalTerminal(stack))))
        );
    }

    @Override
    public ControlResult invoke(MachineContext context, String controlId, ControlAction action,
                                Map<String, Object> arguments) {
        ControlResult guard = ServerGuard.verifyItem(context);
        if (guard != null) {
            return guard;
        }
        ItemStack stack = stack(context);
        if (stack == null || !(stack.getItem() instanceof ItemWT)) {
            return ControlResult.fail("AE2WTLIB_NO_TERMINAL",
                    "No AE2WTLib wireless terminal is open");
        }
        AEBaseMenu menu = context.menu(AEBaseMenu.class);
        Map<String, Object> args = arguments == null ? Map.of() : arguments;
        try {
            if (UNBIND.equals(controlId)) {
                WirelessTerminalItem.LINKABLE_HANDLER.unlink(stack);
                if (menu != null) {
                    menu.broadcastChanges();
                }
                Map<String, Object> data = new LinkedHashMap<>();
                data.put("control", UNBIND);
                data.put("value", false);
                return ControlResult.ok("wireless terminal unbound", data);
            }
            if (BIND.equals(controlId)) {
                BlockPos pos = parsePos(args);
                if (pos == null) {
                    return ControlResult.fail("BAD_VALUE",
                            "Expected x, y, z (or pos=\"x,y,z\") for the binding target");
                }
                String dimensionText = firstString(args, "dimension", "dim", "world");
                ResourceLocation dimensionId = dimensionText == null || dimensionText.isBlank()
                        ? ResourceLocation.tryParse(context.dimensionId())
                        : ResourceLocation.tryParse(dimensionText.trim());
                if (dimensionId == null) {
                    return ControlResult.fail("BAD_VALUE",
                            "Invalid dimension id '" + dimensionText + "'");
                }
                ResourceKey<Level> dimension = ResourceKey.create(Registries.DIMENSION,
                        dimensionId);
                ServerLevel level = context.level(ServerLevel.class);
                if (level == null || level.getServer().getLevel(dimension) == null) {
                    return ControlResult.fail("NO_SUCH_DIMENSION",
                            "Dimension '" + dimensionId + "' is not loaded");
                }
                if (!WirelessTerminalItem.LINKABLE_HANDLER.canLink(stack)) {
                    return ControlResult.fail("AE2WTLIB_CANNOT_LINK",
                            "This terminal item cannot be linked");
                }
                WirelessTerminalItem.LINKABLE_HANDLER.link(stack, GlobalPos.of(dimension, pos));
                if (menu != null) {
                    menu.broadcastChanges();
                }
                Map<String, Object> data = new LinkedHashMap<>();
                data.put("control", BIND);
                data.put("pos", formatPos(pos));
                data.put("dimension", dimensionId.toString());
                data.put("value", formatPos(pos));
                return ControlResult.ok("wireless terminal bound to " + dimensionId + " "
                        + formatPos(pos), data);
            }
            if (controlId.startsWith(PREFIX + "wireless.")) {
                return ControlResult.fail("READ_ONLY",
                        "AE2WTLib terminal status is read-only except bind/unbind");
            }
        } catch (RuntimeException error) {
            return ControlResult.fail("AE2WTLIB_ERROR", describeError(error));
        }
        return ControlResult.fail("UNKNOWN_CONTROL", "Unknown AE2WTLib control '"
                + controlId + "'");
    }

    // ------------------------------------------------------------------ helpers

    private static ItemStack stack(MachineContext context) {
        if (context == null) {
            return null;
        }
        AEBaseMenu menu = context.menu(AEBaseMenu.class);
        if (menu == null) {
            return null;
        }
        Object target = menu.getTarget();
        if (target instanceof ItemMenuHost<?> host) {
            ItemStack stack = host.getItemStack();
            if (stack != null && !stack.isEmpty()) {
                return stack;
            }
        }
        return null;
    }

    private static BlockPos parsePos(Map<String, Object> args) {
        Integer x = intObject(args, "x");
        Integer y = intObject(args, "y");
        Integer z = intObject(args, "z");
        if (x != null && y != null && z != null) {
            return new BlockPos(x, y, z);
        }
        String packed = firstString(args, "pos", "position", "target", "value");
        if (packed == null || packed.isBlank()) {
            return null;
        }
        String[] parts = packed.trim().split(",");
        if (parts.length != 3) {
            return null;
        }
        try {
            return new BlockPos(Integer.parseInt(parts[0].trim()),
                    Integer.parseInt(parts[1].trim()),
                    Integer.parseInt(parts[2].trim()));
        } catch (NumberFormatException error) {
            return null;
        }
    }

    private static String formatPos(BlockPos pos) {
        return pos.getX() + "," + pos.getY() + "," + pos.getZ();
    }

    private static Integer intObject(Map<String, Object> args, String key) {
        Object raw = args.get(key);
        if (raw instanceof Number number) {
            return number.intValue();
        }
        if (raw != null) {
            try {
                return Integer.parseInt(String.valueOf(raw).trim());
            } catch (NumberFormatException ignored) {
                return null;
            }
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
