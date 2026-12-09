package com.tandem.compat.apotheosis.forge.mc1_20_1;

import com.tandem.api.ControlAction;
import com.tandem.api.ControlDescriptor;
import com.tandem.api.ControlKind;
import com.tandem.api.ControlResult;
import com.tandem.api.MachineContext;
import com.tandem.api.MachineControlProvider;
import dev.shadowsoffire.apotheosis.spawn.spawner.ApothSpawnerTile;
import net.minecraft.world.level.block.entity.BlockEntity;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;

/**
 * Tandem controls for Apotheosis (7.x, Forge 1.20.1).
 *
 * <p>Apotheosis replaces the vanilla monster spawner with {@link ApothSpawnerTile} and exposes
 * its upgrade flags as public server-side fields. The adapter reads and writes those fields
 * directly:</p>
 * <ul>
 *   <li>{@code apotheosis.spawner.ignore_players}, {@code ignore_conditions},
 *       {@code redstone_control}, {@code ignore_light}, {@code no_ai}, {@code silent},
 *       {@code baby} &mdash; toggle flags;</li>
 *   <li>{@code apotheosis.spawner.flags} &mdash; read-only summary of all flags.</li>
 * </ul>
 *
 * <p>The spawner's spawn count, delays, entity type and stat modifiers live in the private
 * {@code BaseSpawner} state / {@code SpawnerStats} map and have no public setter in 7.4.8, so
 * they stay out of the control surface. No GUI is clicked, no packet is forged and no NBT is
 * written.</p>
 */
final class ApotheosisControlProvider implements MachineControlProvider {
    private static final String PREFIX = "apotheosis.spawner.";
    private static final String SUMMARY = PREFIX + "flags";

    private static final String IGNORE_PLAYERS = "ignore_players";
    private static final String IGNORE_CONDITIONS = "ignore_conditions";
    private static final String REDSTONE_CONTROL = "redstone_control";
    private static final String IGNORE_LIGHT = "ignore_light";
    private static final String NO_AI = "no_ai";
    private static final String SILENT = "silent";
    private static final String BABY = "baby";

    private static final List<String> FLAGS = List.of(
            IGNORE_PLAYERS, IGNORE_CONDITIONS, REDSTONE_CONTROL, IGNORE_LIGHT, NO_AI, SILENT, BABY);

    private static final Set<ControlAction> TOGGLE_ACTIONS =
            Set.of(ControlAction.CLICK, ControlAction.SET_VALUE, ControlAction.SELECT);

    private final String providerId;
    private final String targetModId;
    private final String adapterVersion;
    private final String compiledApiVersion;

    ApotheosisControlProvider(String providerId, String targetModId, String adapterVersion,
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
        return context != null && context.blockEntity(BlockEntity.class) instanceof ApothSpawnerTile;
    }

    @Override
    public List<ControlDescriptor> describe(MachineContext context) {
        BlockEntity blockEntity = context == null ? null : context.blockEntity(BlockEntity.class);
        if (!(blockEntity instanceof ApothSpawnerTile spawner)) {
            return List.of();
        }
        List<ControlDescriptor> controls = new ArrayList<>();
        for (String flag : FLAGS) {
            Map<String, String> metadata = new LinkedHashMap<>();
            metadata.put("value", Boolean.toString(read(spawner, flag)));
            metadata.put("options", "true,false");
            metadata.put("flag", flag);
            controls.add(new ControlDescriptor(PREFIX + flag, label(flag),
                    ControlKind.TOGGLE, TOGGLE_ACTIONS, true, false, metadata));
        }
        Map<String, String> summary = new LinkedHashMap<>();
        for (String flag : FLAGS) {
            summary.put(flag, Boolean.toString(read(spawner, flag)));
        }
        summary.put("value", activeCount(spawner) + "/" + FLAGS.size());
        summary.put("scope", "global");
        controls.add(new ControlDescriptor(SUMMARY, "Spawner flag summary",
                ControlKind.INDICATOR, Set.of(), true, false, summary));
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
        if (!(blockEntity instanceof ApothSpawnerTile spawner)) {
            return ControlResult.fail("APOTH_NO_SPAWNER",
                    "Block entity is not an Apotheosis spawner");
        }
        if (SUMMARY.equals(controlId)) {
            return ControlResult.fail("READ_ONLY", "Spawner flag summary is read-only");
        }
        if (!controlId.startsWith(PREFIX)) {
            return ControlResult.fail("UNKNOWN_CONTROL",
                    "Unknown Apotheosis control '" + controlId + "'");
        }
        String flag = controlId.substring(PREFIX.length());
        if (!FLAGS.contains(flag)) {
            return ControlResult.fail("UNKNOWN_CONTROL",
                    "Unknown Apotheosis spawner flag '" + flag + "'");
        }
        Map<String, Object> args = arguments == null ? Map.of() : arguments;
        try {
            Boolean desired = desiredBoolean(args, read(spawner, flag));
            if (desired == null) {
                return ControlResult.fail("BAD_VALUE",
                        "Expected true/false for spawner flag '" + flag + "'");
            }
            write(spawner, flag, desired);
            spawner.setChanged();
            if (spawner.getLevel() != null) {
                spawner.getLevel().sendBlockUpdated(spawner.getBlockPos(),
                        spawner.getBlockState(), spawner.getBlockState(), 3);
            }
            Map<String, Object> data = new LinkedHashMap<>();
            data.put("control", controlId);
            data.put("flag", flag);
            data.put("value", desired);
            return ControlResult.ok("spawner " + flag + " -> " + desired, data);
        } catch (RuntimeException error) {
            return ControlResult.fail("APOTH_ERROR", error.getClass().getSimpleName()
                    + (error.getMessage() == null ? "" : ": " + error.getMessage()));
        }
    }

    private static String label(String flag) {
        return switch (flag) {
            case IGNORE_PLAYERS -> "Ignore players";
            case IGNORE_CONDITIONS -> "Ignore spawn conditions";
            case REDSTONE_CONTROL -> "Redstone control";
            case IGNORE_LIGHT -> "Ignore light level";
            case NO_AI -> "Spawned mobs have no AI";
            case SILENT -> "Silent spawns";
            case BABY -> "Spawn babies";
            default -> flag;
        };
    }

    private static boolean read(ApothSpawnerTile spawner, String flag) {
        return switch (flag) {
            case IGNORE_PLAYERS -> spawner.ignoresPlayers;
            case IGNORE_CONDITIONS -> spawner.ignoresConditions;
            case REDSTONE_CONTROL -> spawner.redstoneControl;
            case IGNORE_LIGHT -> spawner.ignoresLight;
            case NO_AI -> spawner.hasNoAI;
            case SILENT -> spawner.silent;
            case BABY -> spawner.baby;
            default -> false;
        };
    }

    private static void write(ApothSpawnerTile spawner, String flag, boolean value) {
        switch (flag) {
            case IGNORE_PLAYERS -> spawner.ignoresPlayers = value;
            case IGNORE_CONDITIONS -> spawner.ignoresConditions = value;
            case REDSTONE_CONTROL -> spawner.redstoneControl = value;
            case IGNORE_LIGHT -> spawner.ignoresLight = value;
            case NO_AI -> spawner.hasNoAI = value;
            case SILENT -> spawner.silent = value;
            case BABY -> spawner.baby = value;
            default -> {
                // Unreachable: callers validate the flag against FLAGS.
            }
        }
    }

    private static int activeCount(ApothSpawnerTile spawner) {
        int active = 0;
        for (String flag : FLAGS) {
            if (read(spawner, flag)) {
                active++;
            }
        }
        return active;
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
}
