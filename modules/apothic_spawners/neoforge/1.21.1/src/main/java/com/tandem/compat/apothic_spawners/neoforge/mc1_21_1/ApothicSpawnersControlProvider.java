package com.tandem.compat.apothic_spawners.neoforge.mc1_21_1;

import com.tandem.api.ControlAction;
import com.tandem.api.ControlDescriptor;
import com.tandem.api.ControlKind;
import com.tandem.api.ControlResult;
import com.tandem.api.MachineContext;
import com.tandem.api.MachineControlProvider;
import dev.shadowsoffire.apothic_spawners.block.ApothSpawnerTile;
import dev.shadowsoffire.apothic_spawners.stats.SpawnerStat;
import dev.shadowsoffire.apothic_spawners.stats.SpawnerStats;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.level.block.entity.BlockEntity;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;

/**
 * Tandem controls for Apothic Spawners (1.3.x, NeoForge 1.21.1).
 *
 * <p>An Apothic spawner is a modified vanilla spawner with no container menu. Its state is a
 * registry of public {@link SpawnerStat} objects, each with a typed
 * {@link SpawnerStat#getValue(ApothSpawnerTile)} and {@link SpawnerStat#setValue(ApothSpawnerTile,
 * Object)} method. This adapter exposes every registered stat and writes only through that API;
 * it never edits spawner NBT.</p>
 *
 * <p>Controls:</p>
 * <ul>
 *   <li>{@code apothic_spawners.stat.<path>} &mdash; one per registered stat, with the live value;
 *       boolean stats are toggles, numeric stats accept {@code value=<number>};</li>
 *   <li>{@code apothic_spawners.modified} &mdash; whether the spawner differs from vanilla.</li>
 * </ul>
 */
final class ApothicSpawnersControlProvider implements MachineControlProvider {
    private static final String PREFIX = "apothic_spawners.";
    private static final String STAT = PREFIX + "stat.";
    private static final String MODIFIED = PREFIX + "modified";

    private static final Set<ControlAction> TOGGLE_ACTIONS =
            Set.of(ControlAction.CLICK, ControlAction.SET_VALUE, ControlAction.SELECT);
    private static final Set<ControlAction> NUMBER_ACTIONS =
            Set.of(ControlAction.SET_VALUE, ControlAction.SUBMIT, ControlAction.INCREMENT,
                    ControlAction.DECREMENT);

    private final String providerId;
    private final String targetModId;
    private final String adapterVersion;
    private final String compiledApiVersion;

    ApothicSpawnersControlProvider(String providerId, String targetModId, String adapterVersion,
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
        return context != null && context.blockEntity(ApothSpawnerTile.class) != null;
    }

    @Override
    public List<ControlDescriptor> describe(MachineContext context) {
        ApothSpawnerTile spawner = context == null ? null
                : context.blockEntity(ApothSpawnerTile.class);
        if (spawner == null) {
            return List.of();
        }
        List<ControlDescriptor> controls = new ArrayList<>();
        try {
            Map<String, String> modified = new LinkedHashMap<>();
            modified.put("value", Boolean.toString(spawner.hasBeenModified()));
            modified.put("options", "true,false");
            controls.add(new ControlDescriptor(MODIFIED, "Spawner modified",
                    ControlKind.INDICATOR, Set.of(), true, false, modified));

            for (SpawnerStat<?> stat : SpawnerStats.REGISTRY) {
                String id = statId(stat);
                if (id == null) {
                    continue;
                }
                Object value = stat.getValue(spawner);
                Map<String, String> metadata = new LinkedHashMap<>();
                metadata.put("value", value == null ? "" : String.valueOf(value));
                metadata.put("stat", id);
                if (value instanceof Boolean) {
                    metadata.put("options", "true,false");
                    controls.add(new ControlDescriptor(STAT + id, "Spawner " + id,
                            ControlKind.TOGGLE, TOGGLE_ACTIONS, true, false, metadata));
                } else {
                    metadata.put("step", value instanceof Float || value instanceof Double
                            ? "0.1" : "1");
                    controls.add(new ControlDescriptor(STAT + id, "Spawner " + id,
                            ControlKind.TEXT_FIELD, NUMBER_ACTIONS, true, false, metadata));
                }
            }
        } catch (RuntimeException ignored) {
            // A broken stat must not hide the other spawner settings.
        }
        return List.copyOf(controls);
    }

    @Override
    @SuppressWarnings({"rawtypes", "unchecked"})
    public ControlResult invoke(MachineContext context, String controlId, ControlAction action,
                                Map<String, Object> arguments) {
        ControlResult guard = ServerGuard.verify(context);
        if (guard != null) {
            return guard;
        }
        ApothSpawnerTile spawner = context.blockEntity(ApothSpawnerTile.class);
        if (spawner == null) {
            return ControlResult.fail("SPAWNER_NO_BLOCK_ENTITY",
                    "Block entity is not an Apothic spawner");
        }
        if (MODIFIED.equals(controlId)) {
            return ControlResult.fail("READ_ONLY", "Spawner modification flag is read-only");
        }
        if (!controlId.startsWith(STAT)) {
            return ControlResult.fail("UNKNOWN_CONTROL",
                    "Unknown Apothic Spawners control '" + controlId + "'");
        }
        String statId = controlId.substring(STAT.length());
        SpawnerStat<?> stat = findStat(statId);
        if (stat == null) {
            return ControlResult.fail("CONTROL_NOT_FOUND",
                    "Unknown spawner stat '" + statId + "'");
        }
        Object current = stat.getValue(spawner);
        Object next = parseValue(current, arguments == null ? Map.of() : arguments);
        if (next == null) {
            return ControlResult.fail("BAD_VALUE",
                    "Expected a value for spawner stat '" + statId + "'");
        }
        try {
            ((SpawnerStat) stat).setValue(spawner, next);
            spawner.setChanged();
        } catch (RuntimeException error) {
            return ControlResult.fail("SPAWNER_SET_REJECTED",
                    error.getClass().getSimpleName()
                            + (error.getMessage() == null ? "" : ": " + error.getMessage()));
        }
        Map<String, Object> data = new LinkedHashMap<>();
        data.put("control", controlId);
        data.put("stat", statId);
        data.put("value", String.valueOf(next));
        return ControlResult.ok("spawner " + statId + " -> " + next, data);
    }

    private static SpawnerStat<?> findStat(String id) {
        for (SpawnerStat<?> stat : SpawnerStats.REGISTRY) {
            if (id.equals(statId(stat))) {
                return stat;
            }
        }
        return null;
    }

    private static String statId(SpawnerStat<?> stat) {
        try {
            ResourceLocation id = stat.getId();
            return id == null ? null : id.getPath();
        } catch (RuntimeException ignored) {
            return null;
        }
    }

    private static Object parseValue(Object current, Map<String, Object> args) {
        String text = firstString(args, "value", "text", "state");
        if (text == null || text.isBlank()) {
            if (current instanceof Boolean bool) {
                return !bool;
            }
            return null;
        }
        String value = text.trim();
        if (current instanceof Boolean) {
            String lower = value.toLowerCase(Locale.ROOT);
            if ("true".equals(lower) || "on".equals(lower) || "yes".equals(lower)
                    || "1".equals(lower)) {
                return Boolean.TRUE;
            }
            if ("false".equals(lower) || "off".equals(lower) || "no".equals(lower)
                    || "0".equals(lower)) {
                return Boolean.FALSE;
            }
            return null;
        }
        if (current instanceof Float) {
            try {
                return Float.parseFloat(value);
            } catch (NumberFormatException ignored) {
                return null;
            }
        }
        if (current instanceof Double) {
            try {
                return Double.parseDouble(value);
            } catch (NumberFormatException ignored) {
                return null;
            }
        }
        if (current instanceof Integer || current instanceof Long || current instanceof Short
                || current instanceof Byte || current == null) {
            try {
                int parsed = Integer.parseInt(value);
                if (current instanceof Long) {
                    return (long) parsed;
                }
                if (current instanceof Short) {
                    return (short) parsed;
                }
                if (current instanceof Byte) {
                    return (byte) parsed;
                }
                return parsed;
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
}
