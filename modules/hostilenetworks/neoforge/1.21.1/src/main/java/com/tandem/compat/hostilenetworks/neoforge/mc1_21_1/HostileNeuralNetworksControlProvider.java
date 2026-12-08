package com.tandem.compat.hostilenetworks.neoforge.mc1_21_1;

import com.tandem.api.ControlAction;
import com.tandem.api.ControlDescriptor;
import com.tandem.api.ControlKind;
import com.tandem.api.ControlResult;
import com.tandem.api.MachineContext;
import com.tandem.api.MachineControlProvider;
import dev.shadowsoffire.hostilenetworks.data.DataModel;
import dev.shadowsoffire.hostilenetworks.tile.LootFabTileEntity;
import dev.shadowsoffire.hostilenetworks.tile.SimChamberTileEntity;
import dev.shadowsoffire.hostilenetworks.util.FabSelection;
import dev.shadowsoffire.hostilenetworks.util.RedstoneState;
import dev.shadowsoffire.placebo.reload.DynamicHolder;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.neoforged.neoforge.energy.IEnergyStorage;
import net.neoforged.neoforge.items.IItemHandler;
import it.unimi.dsi.fastutil.objects.Object2IntMap;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;

/**
 * Tandem controls for Hostile Neural Networks (6.3.x, NeoForge 1.21.1).
 *
 * <p>Both machines expose public server-side getters: energy storage, simulation runtime, failure
 * and redstone states, and their inventories. The adapter reports live state and only writes the
 * redstone mode, which is a plain machine setting. No NBT is written and no client packet is
 * forged.</p>
 *
 * <p>Controls:</p>
 * <ul>
 *   <li>{@code hostilenetworks.sim.energy.stored|capacity}, {@code .runtime},
 *       {@code .prediction}, {@code .fail_state}, {@code .can_start} &mdash; simulation chamber
 *       telemetry;</li>
 *   <li>{@code hostilenetworks.sim.redstone} &mdash; redstone mode
 *       ({@code IGNORED}, {@code OFF_WHEN_POWERED}, {@code ON_WHEN_POWERED});</li>
 *   <li>{@code hostilenetworks.sim.slot.<n>} &mdash; simulation inventory (read-only);</li>
 *   <li>{@code hostilenetworks.lootfab.energy.*}, {@code .runtime}, {@code .selections},
 *       {@code .selection.<model>} &mdash; loot fabricator telemetry;</li>
 *   <li>{@code hostilenetworks.lootfab.slot.<n>} &mdash; fabricator inventory (read-only).</li>
 * </ul>
 */
final class HostileNeuralNetworksControlProvider implements MachineControlProvider {
    private static final String PREFIX = "hostilenetworks.";
    private static final String SIM = PREFIX + "sim.";
    private static final String LOOTFAB = PREFIX + "lootfab.";
    private static final Set<ControlAction> SELECT_ACTIONS =
            Set.of(ControlAction.SELECT, ControlAction.SET_VALUE);

    private final String providerId;
    private final String targetModId;
    private final String adapterVersion;
    private final String compiledApiVersion;

    HostileNeuralNetworksControlProvider(String providerId, String targetModId,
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
        if (context == null) {
            return false;
        }
        BlockEntity blockEntity = context.blockEntity(BlockEntity.class);
        return blockEntity instanceof SimChamberTileEntity
                || blockEntity instanceof LootFabTileEntity;
    }

    @Override
    public List<ControlDescriptor> describe(MachineContext context) {
        if (context == null) {
            return List.of();
        }
        BlockEntity blockEntity = context.blockEntity(BlockEntity.class);
        if (blockEntity == null) {
            return List.of();
        }
        List<ControlDescriptor> controls = new ArrayList<>();
        try {
            if (blockEntity instanceof SimChamberTileEntity sim) {
                addSimChamber(controls, sim);
            } else if (blockEntity instanceof LootFabTileEntity lootFab) {
                addLootFab(controls, lootFab);
            }
        } catch (RuntimeException ignored) {
            // A single broken component must not hide the rest of the machine.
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
        Map<String, Object> args = arguments == null ? Map.of() : arguments;
        try {
            if ((SIM + "redstone").equals(controlId)) {
                SimChamberTileEntity sim = context.blockEntity(SimChamberTileEntity.class);
                if (sim == null) {
                    return ControlResult.fail("HNN_NOT_SIM_CHAMBER",
                            "Block entity is not a simulation chamber");
                }
                RedstoneState state = parseEnum(
                        RedstoneState.class,
                        firstString(args, "value", "text", "mode"));
                if (state == null) {
                    return ControlResult.fail("BAD_VALUE",
                            "Expected one of " + optionNames(RedstoneState.values()));
                }
                sim.setRedstoneState(state);
                sim.setChanged();
                Map<String, Object> data = new LinkedHashMap<>();
                data.put("control", controlId);
                data.put("value", state.name());
                return ControlResult.ok("redstone mode -> " + state.name(), data);
            }
            if (controlId.startsWith(SIM) || controlId.startsWith(LOOTFAB)) {
                return ControlResult.fail("READ_ONLY",
                        "Hostile Neural Networks telemetry/inventory is read-only");
            }
        } catch (RuntimeException error) {
            return ControlResult.fail("HOSTILENETWORKS_ERROR",
                    error.getClass().getSimpleName()
                            + (error.getMessage() == null ? "" : ": " + error.getMessage()));
        }
        return ControlResult.fail("UNKNOWN_CONTROL",
                "Unknown Hostile Neural Networks control '" + controlId + "'");
    }

    // ------------------------------------------------------------------ describe

    private static void addSimChamber(List<ControlDescriptor> controls,
                                      SimChamberTileEntity sim) {
        addEnergy(controls, SIM, sim.getEnergy());
        controls.add(indicator(SIM + "runtime", "Simulation runtime",
                Integer.toString(sim.getRuntime())));
        controls.add(indicator(SIM + "prediction", "Prediction succeeded",
                Boolean.toString(sim.didPredictionSucceed())));
        controls.add(indicator(SIM + "fail_state", "Failure state",
                sim.getFailState() == null ? "" : sim.getFailState().name()));
        controls.add(indicator(SIM + "can_start", "Can start simulation",
                Boolean.toString(sim.canStartSimulation())));
        RedstoneState state = sim.getRedstoneState();
        Map<String, String> metadata = new LinkedHashMap<>();
        metadata.put("value", state == null ? "" : state.name());
        metadata.put("options", optionNames(RedstoneState.values()));
        controls.add(new ControlDescriptor(SIM + "redstone", "Redstone mode",
                ControlKind.DROPDOWN, SELECT_ACTIONS, true, false, metadata));
        addSlots(controls, SIM, sim.getInventory());
    }

    private static void addLootFab(List<ControlDescriptor> controls, LootFabTileEntity lootFab) {
        addEnergy(controls, LOOTFAB, lootFab.getEnergy());
        controls.add(indicator(LOOTFAB + "runtime", "Fabricator runtime",
                Integer.toString(lootFab.getRuntime())));
        Map<DynamicHolder<DataModel>, FabSelection> selections = lootFab.getSelections();
        controls.add(indicator(LOOTFAB + "selections", "Configured selections",
                Integer.toString(selections == null ? 0 : selections.size())));
        if (selections != null) {
            int count = 0;
            for (Map.Entry<DynamicHolder<DataModel>, FabSelection> entry
                    : selections.entrySet()) {
                if (count++ >= 32) {
                    break;
                }
                DynamicHolder<DataModel> holder = entry.getKey();
                ResourceLocation id = holder == null ? null : holder.getId();
                String model = id == null ? "unknown" : id.toString();
                Map<String, String> metadata = new LinkedHashMap<>();
                FabSelection selection = entry.getValue();
                metadata.put("value", Integer.toString(selection == null ? 0 : selection.current()));
                metadata.put("model", model);
                controls.add(new ControlDescriptor(LOOTFAB + "selection." + model,
                        "Selection " + model, ControlKind.INDICATOR, Set.of(), true, false,
                        metadata));
            }
        }
        addSlots(controls, LOOTFAB, lootFab.getInventory());
    }

    private static void addEnergy(List<ControlDescriptor> controls, String prefix,
                                  IEnergyStorage energy) {
        if (energy == null) {
            return;
        }
        controls.add(indicator(prefix + "energy.stored", "Stored energy",
                Integer.toString(energy.getEnergyStored())));
        controls.add(indicator(prefix + "energy.capacity", "Energy capacity",
                Integer.toString(energy.getMaxEnergyStored())));
    }

    private static void addSlots(List<ControlDescriptor> controls, String prefix,
                                 IItemHandler items) {
        if (items == null) {
            return;
        }
        for (int index = 0; index < items.getSlots() && index < 32; index++) {
            ItemStack stack = items.getStackInSlot(index);
            Map<String, String> metadata = new LinkedHashMap<>();
            metadata.put("value", stack.isEmpty() ? ""
                    : BuiltInRegistries.ITEM.getKey(stack.getItem()).toString());
            metadata.put("amount", Integer.toString(stack.getCount()));
            metadata.put("index", Integer.toString(index));
            metadata.put("size", Integer.toString(items.getSlots()));
            controls.add(new ControlDescriptor(prefix + "slot." + index, "Slot " + index,
                    ControlKind.INDICATOR, Set.of(), true, false, metadata));
        }
    }

    // ------------------------------------------------------------------ helpers

    private static ControlDescriptor indicator(String id, String label, String value) {
        Map<String, String> metadata = new LinkedHashMap<>();
        metadata.put("value", value);
        return new ControlDescriptor(id, label, ControlKind.INDICATOR, Set.of(), true, false,
                metadata);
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
