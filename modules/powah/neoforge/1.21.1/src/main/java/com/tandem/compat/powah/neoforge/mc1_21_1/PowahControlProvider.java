package com.tandem.compat.powah.neoforge.mc1_21_1;

import com.tandem.api.ControlAction;
import com.tandem.api.ControlDescriptor;
import com.tandem.api.ControlKind;
import com.tandem.api.ControlResult;
import com.tandem.api.MachineContext;
import com.tandem.api.MachineControlProvider;
import net.minecraft.core.Direction;
import net.minecraft.world.level.block.entity.BlockEntity;
import owmii.powah.block.furnator.FurnatorTile;
import owmii.powah.block.magmator.MagmatorTile;
import owmii.powah.block.reactor.ReactorTile;
import owmii.powah.lib.block.AbstractEnergyProvider;
import owmii.powah.lib.block.AbstractEnergyStorage;
import owmii.powah.lib.logistics.Transfer;
import owmii.powah.lib.logistics.energy.Energy;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;

/**
 * Tandem controls for Powah energy blocks (6.2.x, NeoForge 1.21.1).
 *
 * <p>Powah's {@link AbstractEnergyStorage} exposes its {@link Energy} buffer and a per-side
 * {@link Transfer} configuration through public getters. The adapter drives those values plus
 * generator and reactor state; no NBT is written and no client packet is forged.</p>
 *
 * <p>Controls use a {@code powah.} prefix:</p>
 * <ul>
 *   <li>{@code .energy.stored} / {@code .energy.capacity} &mdash; FE buffer;</li>
 *   <li>{@code .side.<north|east|south|west|up|down>} &mdash; transfer mode
 *       ({@code ALL}, {@code EXTRACT}, {@code RECEIVE}, {@code NONE});</li>
 *   <li>{@code .generation} &mdash; generator output rate;</li>
 *   <li>{@code .burning} &mdash; furnator/magmator burn state;</li>
 *   <li>{@code .reactor.built|running|production|consumption|gen_mode} &mdash; reactor state.</li>
 * </ul>
 */
final class PowahControlProvider implements MachineControlProvider {
    private static final String PREFIX = "powah.";
    private static final String SIDE_PREFIX = PREFIX + "side.";
    private static final String REACTOR = PREFIX + "reactor.";
    private static final Set<ControlAction> TOGGLE_ACTIONS =
            Set.of(ControlAction.CLICK, ControlAction.SET_VALUE, ControlAction.SELECT);
    private static final Set<ControlAction> SELECT_ACTIONS =
            Set.of(ControlAction.SELECT, ControlAction.SET_VALUE);

    private final String providerId;
    private final String targetModId;
    private final String adapterVersion;
    private final String compiledApiVersion;

    PowahControlProvider(String providerId, String targetModId, String adapterVersion,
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
        return context.blockEntity(AbstractEnergyStorage.class) instanceof AbstractEnergyStorage<?, ?>;
    }

    @Override
    public List<ControlDescriptor> describe(MachineContext context) {
        AbstractEnergyStorage<?, ?> storage = context == null
                ? null : context.blockEntity(AbstractEnergyStorage.class);
        if (storage == null) {
            return List.of();
        }
        List<ControlDescriptor> controls = new ArrayList<>();
        try {
            Energy energy = storage.getEnergy();
            if (energy != null) {
                controls.add(indicator(PREFIX + "energy.stored", "Stored energy",
                        Long.toString(energy.getStored())));
                controls.add(indicator(PREFIX + "energy.capacity", "Energy capacity",
                        Long.toString(energy.getCapacity())));
            }
            if (storage.getSideConfig() != null) {
                for (Direction direction : Direction.values()) {
                    Transfer transfer = storage.getSideConfig().getType(direction);
                    Map<String, String> metadata = new LinkedHashMap<>();
                    metadata.put("value", transfer == null ? "" : transfer.name());
                    metadata.put("options", optionNames(Transfer.values()));
                    metadata.put("side", direction.getName());
                    controls.add(new ControlDescriptor(SIDE_PREFIX + direction.getName(),
                            "Side " + direction.getName(), ControlKind.DROPDOWN, SELECT_ACTIONS,
                            true, false, metadata));
                }
            }
            if (storage instanceof AbstractEnergyProvider<?> provider) {
                controls.add(indicator(PREFIX + "generation", "Generation rate",
                        Long.toString(provider.getGeneration())));
            }
            if (storage instanceof FurnatorTile furnator) {
                controls.add(indicator(PREFIX + "burning", "Burning",
                        Boolean.toString(furnator.isBurning())));
            } else if (storage instanceof MagmatorTile magmator) {
                controls.add(indicator(PREFIX + "burning", "Burning",
                        Boolean.toString(magmator.isBurning())));
            }
            if (storage instanceof ReactorTile reactor) {
                controls.add(indicator(REACTOR + "built", "Reactor built",
                        Boolean.toString(reactor.isBuilt())));
                controls.add(indicator(REACTOR + "running", "Reactor running",
                        Boolean.toString(reactor.isRunning())));
                controls.add(indicator(REACTOR + "production", "Reactor production",
                        Double.toString(reactor.calcProduction())));
                controls.add(indicator(REACTOR + "consumption", "Reactor consumption",
                        Double.toString(reactor.calcConsumption())));
                addToggle(controls, REACTOR + "gen_mode", "Generator mode",
                        reactor.isGenModeOn());
            }
        } catch (RuntimeException ignored) {
            // A single broken component must not hide the rest of the block.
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
        AbstractEnergyStorage<?, ?> storage = context.blockEntity(AbstractEnergyStorage.class);
        if (storage == null) {
            return ControlResult.fail("POWAH_NO_STORAGE", "Block entity is not a Powah energy block");
        }
        Map<String, Object> args = arguments == null ? Map.of() : arguments;
        try {
            if (controlId.startsWith(SIDE_PREFIX)) {
                if (storage.getSideConfig() == null) {
                    return ControlResult.fail("POWAH_NO_SIDES", "Block has no side configuration");
                }
                String sideName = controlId.substring(SIDE_PREFIX.length());
                Direction direction = Direction.byName(sideName);
                if (direction == null) {
                    return ControlResult.fail("UNKNOWN_SIDE", "Unknown side '" + sideName + "'");
                }
                String text = firstString(args, "value", "text", "mode", "transfer");
                Transfer transfer = parseEnum(Transfer.class, text);
                if (transfer == null) {
                    return ControlResult.fail("BAD_VALUE",
                            "Expected one of " + optionNames(Transfer.values()));
                }
                storage.getSideConfig().setType(direction, transfer);
                markChanged(storage);
                Map<String, Object> data = new LinkedHashMap<>();
                data.put("control", controlId);
                data.put("side", direction.getName());
                data.put("value", transfer.name());
                return ControlResult.ok("side " + direction.getName() + " -> " + transfer.name(),
                        data);
            }
            if ((REACTOR + "gen_mode").equals(controlId) && storage instanceof ReactorTile reactor) {
                Boolean desired = desiredBoolean(args, reactor.isGenModeOn());
                if (desired == null) {
                    return ControlResult.fail("BAD_VALUE", "Expected true/false");
                }
                reactor.setGenModeOn(desired);
                markChanged(storage);
                Map<String, Object> data = new LinkedHashMap<>();
                data.put("control", controlId);
                data.put("value", desired);
                return ControlResult.ok("reactor generator mode -> " + desired, data);
            }
            if (controlId.startsWith(PREFIX + "energy.")
                    || controlId.equals(PREFIX + "generation")
                    || controlId.equals(PREFIX + "burning")
                    || controlId.startsWith(REACTOR)) {
                return ControlResult.fail("READ_ONLY", "This Powah value is read-only");
            }
        } catch (RuntimeException error) {
            return ControlResult.fail("POWAH_ERROR", error.getClass().getSimpleName()
                    + (error.getMessage() == null ? "" : ": " + error.getMessage()));
        }
        return ControlResult.fail("UNKNOWN_CONTROL",
                "Unknown Powah control '" + controlId + "'");
    }

    private static void addToggle(List<ControlDescriptor> controls, String id, String label,
                                  boolean value) {
        Map<String, String> metadata = new LinkedHashMap<>();
        metadata.put("value", Boolean.toString(value));
        metadata.put("options", "true,false");
        controls.add(new ControlDescriptor(id, label, ControlKind.TOGGLE, TOGGLE_ACTIONS,
                true, false, metadata));
    }

    private static ControlDescriptor indicator(String id, String label, String value) {
        Map<String, String> metadata = new LinkedHashMap<>();
        metadata.put("value", value);
        return new ControlDescriptor(id, label, ControlKind.INDICATOR, Set.of(), true, false,
                metadata);
    }

    private static void markChanged(BlockEntity blockEntity) {
        blockEntity.setChanged();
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

    private static <E extends Enum<E>> E parseEnum(Class<E> type, String text) {
        if (text == null) {
            return null;
        }
        String wanted = text.trim();
        for (E value : type.getEnumConstants()) {
            if (value.name().equalsIgnoreCase(wanted)) {
                return value;
            }
        }
        return null;
    }

    private static String optionNames(Enum<?>[] values) {
        StringBuilder builder = new StringBuilder();
        for (Enum<?> value : values) {
            if (builder.length() > 0) {
                builder.append(',');
            }
            builder.append(value.name());
        }
        return builder.toString();
    }
}
