package com.tandem.compat.megacells.neoforge.mc1_21_1;

import appeng.api.parts.IPart;
import appeng.api.parts.IPartHost;
import appeng.api.storage.cells.CellState;
import com.tandem.api.ControlAction;
import com.tandem.api.ControlDescriptor;
import com.tandem.api.ControlKind;
import com.tandem.api.ControlResult;
import com.tandem.api.MachineContext;
import com.tandem.api.MachineControlProvider;
import gripe._90.megacells.item.part.CellDockPart;
import net.minecraft.core.Direction;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.world.item.Item;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;

/**
 * Tandem controls for MEGA Cells (4.10.x, NeoForge 1.21.1) Cell Dock parts.
 *
 * <p>A Cell Dock is an AE2 cable part. The adapter walks the public {@link IPartHost} sides and
 * uses the public {@link CellDockPart} API:</p>
 * <ul>
 *   <li>{@code getPriority()} / {@code setPriority(int)} &mdash; storage priority;</li>
 *   <li>{@code getCellCount()}, {@code getCellStatus(int)} and {@code getCellItem(int)} &mdash; cell
 *       slots and their public {@link CellState}.</li>
 * </ul>
 *
 * <p>Control ids are per side so several docks on one cable bus stay unambiguous. Cell contents
 * are not touched; only the dock priority can be changed.</p>
 */
final class MegaCellsControlProvider implements MachineControlProvider {
    private static final String PREFIX = "megacells.";
    private static final String DOCK_PREFIX = PREFIX + "celldock.";
    private static final int MAX_CELLS = 32;

    private static final Set<ControlAction> PRIORITY_ACTIONS =
            Set.of(ControlAction.SET_VALUE, ControlAction.INCREMENT, ControlAction.DECREMENT);

    private final String providerId;
    private final String targetModId;
    private final String adapterVersion;
    private final String compiledApiVersion;

    MegaCellsControlProvider(String providerId, String targetModId, String adapterVersion,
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
        IPartHost host = context.blockEntity(IPartHost.class);
        if (host == null) {
            return false;
        }
        for (Direction direction : Direction.values()) {
            if (host.getPart(direction) instanceof CellDockPart) {
                return true;
            }
        }
        return false;
    }

    @Override
    public List<ControlDescriptor> describe(MachineContext context) {
        IPartHost host = context == null ? null : context.blockEntity(IPartHost.class);
        if (host == null) {
            return List.of();
        }
        List<ControlDescriptor> controls = new ArrayList<>();
        for (Direction direction : Direction.values()) {
            IPart part = host.getPart(direction);
            if (!(part instanceof CellDockPart dock)) {
                continue;
            }
            String prefix = DOCK_PREFIX + direction.getName() + ".";
            int priority;
            int cells;
            try {
                priority = dock.getPriority();
                cells = Math.max(0, dock.getCellCount());
            } catch (RuntimeException error) {
                continue;
            }

            Map<String, String> priorityMetadata = new LinkedHashMap<>();
            priorityMetadata.put("value", Integer.toString(priority));
            priorityMetadata.put("min", Integer.toString(-1_000_000));
            priorityMetadata.put("max", Integer.toString(1_000_000));
            priorityMetadata.put("side", direction.getName());
            controls.add(new ControlDescriptor(prefix + "priority",
                    "Cell dock priority (" + direction.getName() + ")",
                    ControlKind.SLIDER, PRIORITY_ACTIONS, true, false, priorityMetadata));

            Map<String, String> countMetadata = new LinkedHashMap<>();
            countMetadata.put("value", Integer.toString(cells));
            countMetadata.put("side", direction.getName());
            controls.add(new ControlDescriptor(prefix + "cells",
                    "Cell dock cells (" + direction.getName() + ")",
                    ControlKind.INDICATOR, Set.of(), true, false, countMetadata));

            int shown = Math.min(cells, MAX_CELLS);
            for (int slot = 0; slot < shown; slot++) {
                Item item;
                CellState state;
                try {
                    item = dock.getCellItem(slot);
                    state = dock.getCellStatus(slot);
                } catch (RuntimeException ignored) {
                    continue;
                }
                Map<String, String> metadata = new LinkedHashMap<>();
                metadata.put("value", item == null ? ""
                        : BuiltInRegistries.ITEM.getKey(item).toString());
                metadata.put("state", state == null ? "" : state.name());
                metadata.put("slot", Integer.toString(slot));
                metadata.put("side", direction.getName());
                controls.add(new ControlDescriptor(prefix + "status." + slot,
                        "Cell " + slot + " (" + direction.getName() + ")",
                        ControlKind.INDICATOR, Set.of(), true, false, metadata));
            }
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
        IPartHost host = context.blockEntity(IPartHost.class);
        if (host == null) {
            return ControlResult.fail("MEGACELLS_NO_PART_HOST",
                    "Block entity is not an AE2 cable bus part host");
        }
        Map<String, Object> args = arguments == null ? Map.of() : arguments;
        try {
            if (!controlId.startsWith(DOCK_PREFIX)) {
                return ControlResult.fail("UNKNOWN_CONTROL",
                        "Unknown MEGA Cells control '" + controlId + "'");
            }
            String remainder = controlId.substring(DOCK_PREFIX.length());
            String[] parts = remainder.split("\\.");
            if (parts.length < 2) {
                return ControlResult.fail("UNKNOWN_CONTROL",
                        "Malformed MEGA Cells Cell Dock control");
            }
            Direction side = Direction.byName(parts[0]);
            if (side == null) {
                return ControlResult.fail("UNKNOWN_SIDE", "Unknown side '" + parts[0] + "'");
            }
            IPart part = host.getPart(side);
            if (!(part instanceof CellDockPart dock)) {
                return ControlResult.fail("MEGACELLS_NO_DOCK",
                        "No Cell Dock on side " + side.getName());
            }
            if ("priority".equals(parts[1]) && parts.length == 2) {
                Integer requested = intObject(args, "value", "priority", "amount");
                if (requested == null) {
                    return ControlResult.fail("BAD_VALUE", "Expected a numeric priority");
                }
                int clamped = Math.max(-1_000_000, Math.min(requested, 1_000_000));
                dock.setPriority(clamped);
                host.markForSave();
                Map<String, Object> data = new LinkedHashMap<>();
                data.put("control", controlId);
                data.put("side", side.getName());
                data.put("value", clamped);
                return ControlResult.ok("cell dock priority -> " + clamped, data);
            }
            if ("cells".equals(parts[1]) || "status".equals(parts[1])) {
                return ControlResult.fail("READ_ONLY",
                        "MEGA Cells cell slots and states are read-only");
            }
        } catch (RuntimeException error) {
            return ControlResult.fail("MEGACELLS_ERROR", describeError(error));
        }
        return ControlResult.fail("UNKNOWN_CONTROL", "Unknown MEGA Cells control '"
                + controlId + "'");
    }

    private static Integer intObject(Map<String, Object> args, String... keys) {
        for (String key : keys) {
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
        }
        return null;
    }

    private static String describeError(RuntimeException error) {
        return error.getClass().getSimpleName()
                + (error.getMessage() == null ? "" : ": " + error.getMessage());
    }
}
