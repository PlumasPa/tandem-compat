package com.tandem.compat.tinkers.neoforge.mc1_21_1;

import com.tandem.api.ControlAction;
import com.tandem.api.ControlDescriptor;
import com.tandem.api.ControlKind;
import com.tandem.api.ControlResult;
import com.tandem.api.MachineContext;
import com.tandem.api.MachineControlProvider;
import modernmods.modernfoundry.smeltery.block.entity.CastingBlockEntity;
import modernmods.modernfoundry.smeltery.block.entity.FaucetBlockEntity;
import modernmods.modernfoundry.smeltery.block.entity.controller.HeatingStructureBlockEntity;
import modernmods.modernfoundry.smeltery.block.entity.controller.MelterBlockEntity;
import modernmods.modernfoundry.smeltery.block.entity.controller.SmelteryBlockEntity;
import modernmods.modernfoundry.smeltery.block.entity.module.FuelModule;
import modernmods.modernfoundry.tables.block.entity.table.ModifierWorktableBlockEntity;
import modernmods.modernfoundry.tables.block.entity.table.PartBuilderBlockEntity;
import modernmods.modernfoundry.tables.block.entity.table.TinkerStationBlockEntity;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.neoforged.neoforge.fluids.FluidStack;
import net.neoforged.neoforge.fluids.capability.IFluidHandler;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;

/**
 * Tandem controls for the 1.21.1 NeoForge continuation of Tinkers' Construct.
 *
 * <p>The official SlimeKnights artifact stops at 1.20.1. The 1.21.1 NeoForge artifact is
 * the "Tinkers Construct (Unofficial port)" project, which keeps the same classes and
 * gameplay under mod id {@code modernfoundry} and package {@code modernmods.modernfoundry}.
 * The adapter targets that artifact and refuses any other mod id.</p>
 *
 * <p>Controls: smeltery fuel/temperature/fluid indicators and fluid drain, melter drain,
 * faucet activation, casting table swap/reset, part-builder recipe selection, modifier
 * worktable modifier selection, and tinker-station naming/sync. All are public methods;
 * neither NBT nor GUI packets are touched.</p>
 */
final class TinkersControlProvider implements MachineControlProvider {
    private static final String PREFIX = "tinkers.";
    private static final String SMELTERY_FUEL = PREFIX + "smeltery.fuel";
    private static final String SMELTERY_TEMPERATURE = PREFIX + "smeltery.temperature";
    private static final String SMELTERY_FLUIDS = PREFIX + "smeltery.fluids";
    private static final String SMELTERY_DRAIN = PREFIX + "smeltery.drain";
    private static final String MELTER_DRAIN = PREFIX + "melter.drain";
    private static final String FAUCET_ACTIVATE = PREFIX + "faucet.activate";
    private static final String CASTING_SWAP = PREFIX + "casting.swap";
    private static final String CASTING_RESET = PREFIX + "casting.reset";
    private static final String PART_RECIPE = PREFIX + "partbuilder.recipe";
    private static final String MODIFIER_SELECT = PREFIX + "modifierworktable.modifier";
    private static final String STATION_NAME = PREFIX + "station.name";
    private static final String STATION_SYNC = PREFIX + "station.sync";

    private static final Set<ControlAction> BUTTON_ACTIONS = Set.of(ControlAction.CLICK);
    private static final Set<ControlAction> VALUE_ACTIONS =
            Set.of(ControlAction.SET_VALUE, ControlAction.SUBMIT, ControlAction.SELECT,
                    ControlAction.INCREMENT, ControlAction.DECREMENT);

    private final String providerId;
    private final String targetModId;
    private final String adapterVersion;
    private final String compiledApiVersion;

    TinkersControlProvider(String providerId, String targetModId, String adapterVersion,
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
        BlockEntity blockEntity = context.blockEntity(BlockEntity.class);
        return blockEntity instanceof SmelteryBlockEntity
                || blockEntity instanceof MelterBlockEntity
                || blockEntity instanceof FaucetBlockEntity
                || blockEntity instanceof CastingBlockEntity
                || blockEntity instanceof PartBuilderBlockEntity
                || blockEntity instanceof ModifierWorktableBlockEntity
                || blockEntity instanceof TinkerStationBlockEntity;
    }

    @Override
    public List<ControlDescriptor> describe(MachineContext context) {
        BlockEntity blockEntity = context.blockEntity(BlockEntity.class);
        if (blockEntity == null) {
            return List.of();
        }
        List<ControlDescriptor> controls = new ArrayList<>();
        if (blockEntity instanceof SmelteryBlockEntity smeltery) {
            FuelModule fuel = smeltery.getFuelModule();
            controls.add(indicator(SMELTERY_FUEL, "Smeltery fuel",
                    Map.of("fuel", Integer.toString(fuel.getFuel()),
                            "rate", Integer.toString(fuel.getRate()),
                            "has_fuel", Boolean.toString(fuel.hasFuel()))));
            controls.add(indicator(SMELTERY_TEMPERATURE, "Smeltery temperature",
                    Map.of("value", Integer.toString(fuel.getTemperature()),
                            "quality", Integer.toString(fuel.getFuelQuality()))));
            controls.add(indicator(SMELTERY_FLUIDS, "Smeltery tank",
                    Map.of("capacity", Integer.toString(smeltery.getTank().getCapacity()),
                            "contained", Integer.toString(smeltery.getTank().getContained()),
                            "fluids", fluids(smeltery.getTank()))));
            controls.add(drainControl(SMELTERY_DRAIN, "Drain smeltery fluid",
                    smeltery.getTank().getFluids(), smeltery.getTank().getCapacity()));
        }
        if (blockEntity instanceof MelterBlockEntity melter) {
            controls.add(drainControl(MELTER_DRAIN, "Drain melter fluid",
                    List.of(melter.getTank().getFluid()), melter.getTank().getCapacity()));
        }
        if (blockEntity instanceof FaucetBlockEntity faucet) {
            Map<String, String> metadata = new LinkedHashMap<>();
            metadata.put("value", Boolean.toString(faucet.isPouring()));
            metadata.put("scope", "faucet");
            controls.add(new ControlDescriptor(FAUCET_ACTIVATE, "Activate faucet",
                    ControlKind.BUTTON, BUTTON_ACTIONS, true, false, metadata));
        }
        if (blockEntity instanceof CastingBlockEntity casting) {
            Map<String, String> metadata = new LinkedHashMap<>();
            metadata.put("timer", Integer.toString(casting.getTimer()));
            metadata.put("cooling", Integer.toString(casting.getCoolingTime()));
            metadata.put("output", casting.getRecipeOutput().isEmpty() ? ""
                    : casting.getRecipeOutput().getHoverName().getString());
            controls.add(new ControlDescriptor(CASTING_SWAP, "Swap casting item",
                    ControlKind.BUTTON, BUTTON_ACTIONS, true, false, metadata));
            controls.add(new ControlDescriptor(CASTING_RESET, "Reset casting table",
                    ControlKind.BUTTON, BUTTON_ACTIONS, true, true,
                    Map.of("timer", Integer.toString(casting.getTimer()))));
        }
        if (blockEntity instanceof PartBuilderBlockEntity partBuilder) {
            int size = partBuilder.getSortedButtons() == null ? 0
                    : partBuilder.getSortedButtons().size();
            Map<String, String> metadata = new LinkedHashMap<>();
            metadata.put("value", Integer.toString(partBuilder.getSelectedIndex()));
            metadata.put("min", "0");
            metadata.put("max", Integer.toString(Math.max(0, size - 1)));
            metadata.put("recipes", Integer.toString(size));
            controls.add(new ControlDescriptor(PART_RECIPE, "Part pattern",
                    ControlKind.SLIDER, VALUE_ACTIONS, size > 0, false, metadata));
        }
        if (blockEntity instanceof ModifierWorktableBlockEntity worktable) {
            int size = worktable.getCurrentButtons() == null ? 0
                    : worktable.getCurrentButtons().size();
            Map<String, String> metadata = new LinkedHashMap<>();
            metadata.put("value", Integer.toString(worktable.getSelectedIndex()));
            metadata.put("min", "0");
            metadata.put("max", Integer.toString(Math.max(0, size - 1)));
            metadata.put("modifiers", Integer.toString(size));
            controls.add(new ControlDescriptor(MODIFIER_SELECT, "Worktable modifier",
                    ControlKind.SLIDER, VALUE_ACTIONS, size > 0, false, metadata));
        }
        if (blockEntity instanceof TinkerStationBlockEntity station) {
            Map<String, String> metadata = new LinkedHashMap<>();
            metadata.put("value", station.getItemName() == null ? "" : station.getItemName());
            metadata.put("inputs", Integer.toString(station.getInputCount()));
            controls.add(new ControlDescriptor(STATION_NAME, "Tool name",
                    ControlKind.TEXT_FIELD, VALUE_ACTIONS, true, false, metadata));
            controls.add(new ControlDescriptor(STATION_SYNC, "Recompute result",
                    ControlKind.BUTTON, BUTTON_ACTIONS, true, false,
                    Map.of("inputs", Integer.toString(station.getInputCount()))));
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
        BlockEntity blockEntity = context.blockEntity(BlockEntity.class);
        if (blockEntity == null) {
            return ControlResult.fail("TINKERS_NO_BLOCK_ENTITY",
                    "Block position has no Tinkers block entity");
        }
        ServerLevel level = context.level(ServerLevel.class);
        ServerPlayer player = level == null ? null : ServerGuard.actor(context, level);

        try {
            if (SMELTERY_DRAIN.equals(controlId) && blockEntity instanceof SmelteryBlockEntity smeltery) {
                return drain(smeltery.getTank(), args);
            }
            if (MELTER_DRAIN.equals(controlId) && blockEntity instanceof MelterBlockEntity melter) {
                return drain(melter.getTank(), args);
            }
            if (FAUCET_ACTIVATE.equals(controlId) && blockEntity instanceof FaucetBlockEntity faucet) {
                faucet.activate();
                faucet.setChanged();
                return ControlResult.ok("faucet activated",
                        Map.of("pouring", faucet.isPouring()));
            }
            if (CASTING_SWAP.equals(controlId) && blockEntity instanceof CastingBlockEntity casting) {
                casting.swap();
                casting.setChanged();
                return ControlResult.ok("casting item swapped");
            }
            if (CASTING_RESET.equals(controlId) && blockEntity instanceof CastingBlockEntity casting) {
                casting.reset();
                casting.setChanged();
                return ControlResult.ok("casting table reset");
            }
            if (PART_RECIPE.equals(controlId) && blockEntity instanceof PartBuilderBlockEntity partBuilder) {
                Integer index = intArg(args, "value", "index", "recipe");
                if (index == null) {
                    return ControlResult.fail("BAD_VALUE", "A pattern index is required");
                }
                partBuilder.selectRecipe(index);
                partBuilder.setChanged();
                return ControlResult.ok("part pattern -> " + index, Map.of("value", index));
            }
            if (MODIFIER_SELECT.equals(controlId) && blockEntity instanceof ModifierWorktableBlockEntity worktable) {
                Integer index = intArg(args, "value", "index", "modifier");
                if (index == null) {
                    return ControlResult.fail("BAD_VALUE", "A modifier index is required");
                }
                worktable.selectModifier(index);
                worktable.setChanged();
                return ControlResult.ok("modifier -> " + index, Map.of("value", index));
            }
            if (STATION_NAME.equals(controlId) && blockEntity instanceof TinkerStationBlockEntity station) {
                String name = firstString(args, "value", "name", "text");
                if (name == null) {
                    return ControlResult.fail("BAD_VALUE", "A tool name is required");
                }
                station.setItemName(name);
                station.setChanged();
                return ControlResult.ok("tool name updated", Map.of("value", name));
            }
            if (STATION_SYNC.equals(controlId) && blockEntity instanceof TinkerStationBlockEntity station) {
                if (player == null) {
                    return ControlResult.fail("NO_ACTOR", "No server player to sync the recipe for");
                }
                station.syncRecipe(player);
                station.setChanged();
                return ControlResult.ok("tinker station recipe synced");
            }
        } catch (RuntimeException error) {
            return ControlResult.fail("TINKERS_ERROR",
                    error.getClass().getSimpleName()
                            + (error.getMessage() == null ? "" : ": " + error.getMessage()));
        }
        return ControlResult.fail("UNKNOWN_CONTROL", "Unknown Tinkers control '" + controlId + "'");
    }

    private static ControlResult drain(IFluidHandler handler, Map<String, Object> args) {
        String fluidId = firstString(args, "value", "fluid", "text");
        if (fluidId == null || fluidId.isBlank()) {
            return ControlResult.fail("BAD_VALUE", "A fluid id is required");
        }
        ResourceLocation id = ResourceLocation.tryParse(fluidId.trim());
        if (id == null) {
            return ControlResult.fail("BAD_VALUE", "Malformed fluid id '" + fluidId + "'");
        }
        var fluid = BuiltInRegistries.FLUID.getOptional(id).orElse(null);
        if (fluid == null) {
            return ControlResult.fail("BAD_VALUE", "Unknown fluid id '" + fluidId + "'");
        }
        Integer amountArg = intArg(args, "amount", "count");
        int amount = amountArg == null ? 1000 : Math.max(1, amountArg);
        FluidStack drained = handler.drain(new FluidStack(fluid, amount),
                IFluidHandler.FluidAction.EXECUTE);
        if (drained.isEmpty()) {
            return ControlResult.fail("TINKERS_NO_FLUID",
                    "Tank does not contain '" + fluidId + "'");
        }
        Map<String, Object> data = new LinkedHashMap<>();
        data.put("fluid", fluidId);
        data.put("amount", drained.getAmount());
        return ControlResult.ok("drained " + drained.getAmount() + " mB of " + fluidId, data);
    }

    private static ControlDescriptor indicator(String id, String label,
                                               Map<String, String> metadata) {
        return new ControlDescriptor(id, label, ControlKind.INDICATOR, Set.of(), false,
                false, metadata);
    }

    private static ControlDescriptor drainControl(String id, String label,
                                                  List<FluidStack> fluids, int capacity) {
        List<String> options = new ArrayList<>();
        for (FluidStack stack : fluids) {
            if (stack != null && !stack.isEmpty()) {
                String name = BuiltInRegistries.FLUID.getKey(stack.getFluid()).toString();
                if (!options.contains(name)) {
                    options.add(name);
                }
            }
        }
        Map<String, String> metadata = new LinkedHashMap<>();
        metadata.put("value", options.isEmpty() ? "" : options.get(0));
        metadata.put("options", String.join(",", options));
        metadata.put("amount", "1000");
        metadata.put("capacity", Integer.toString(capacity));
        return new ControlDescriptor(id, label, ControlKind.DROPDOWN, VALUE_ACTIONS,
                !options.isEmpty(), true, metadata);
    }

    private static String fluids(IFluidHandler handler) {
        List<String> result = new ArrayList<>();
        for (int i = 0; i < handler.getTanks(); i++) {
            FluidStack stack = handler.getFluidInTank(i);
            if (stack != null && !stack.isEmpty()) {
                result.add(BuiltInRegistries.FLUID.getKey(stack.getFluid()) + "=" + stack.getAmount());
            }
        }
        return String.join(",", result);
    }

    private static Integer intArg(Map<String, Object> args, String... keys) {
        for (String key : keys) {
            Object raw = args.get(key);
            if (raw instanceof Number number) {
                return number.intValue();
            }
            if (raw != null) {
                try {
                    return Integer.parseInt(String.valueOf(raw).trim());
                } catch (NumberFormatException ignored) {
                    // Try the next key.
                }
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
