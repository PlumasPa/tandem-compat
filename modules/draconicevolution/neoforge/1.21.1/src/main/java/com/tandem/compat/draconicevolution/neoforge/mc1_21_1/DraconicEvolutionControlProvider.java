package com.tandem.compat.draconicevolution.neoforge.mc1_21_1;

import com.brandon3055.brandonscore.api.power.IOPStorage;
import com.brandon3055.draconicevolution.blocks.machines.EnergyPylon;
import com.brandon3055.draconicevolution.blocks.reactor.tileentity.TileReactorCore;
import com.brandon3055.draconicevolution.blocks.tileentity.TileEnergyCore;
import com.brandon3055.draconicevolution.blocks.tileentity.TileEnergyPylon;
import com.brandon3055.draconicevolution.blocks.tileentity.TileEnergyTransfuser;
import com.brandon3055.draconicevolution.blocks.tileentity.TileFusionCraftingCore;
import com.brandon3055.draconicevolution.blocks.tileentity.TileGenerator;
import com.brandon3055.draconicevolution.blocks.tileentity.TileGrinder;
import com.brandon3055.draconicevolution.blocks.tileentity.chest.SmeltingLogic;
import com.brandon3055.draconicevolution.blocks.tileentity.chest.TileDraconiumChest;
import com.brandon3055.draconicevolution.blocks.tileentity.flowgate.TileFlowGate;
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
 * Tandem controls for Draconic Evolution machines (3.1.x, NeoForge 1.21.1).
 *
 * <p>Every control is backed by the public server-side tile API. Draconic Evolution stores most
 * live settings in public {@code Managed*} fields (Brandon's Core data manager); no NBT is written
 * directly, no {@code Screen} is clicked and no client packet is forged.</p>
 *
 * <p>Families and representative controls:</p>
 * <ul>
 *   <li>generator &mdash; mode, fuel, production rate and stored OP;</li>
 *   <li>grinder &mdash; AOE, item/XP collection and stored OP;</li>
 *   <li>energy core &mdash; activation, tier, structure validity and fill;</li>
 *   <li>fusion crafting core &mdash; state, progress, start/cancel;</li>
 *   <li>reactor core &mdash; state, temperature, shield, saturation, charge/activate/shutdown,
 *       fail-safe;</li>
 *   <li>energy pylon &mdash; input/output mode and structure validity;</li>
 *   <li>flow gate (flux/fluid) &mdash; min/max rate and rate override;</li>
 *   <li>draconium chest &mdash; smelting feed mode and progress;</li>
 *   <li>energy transfuser &mdash; balanced mode and stored OP.</li>
 * </ul>
 */
final class DraconicEvolutionControlProvider implements MachineControlProvider {
    private static final String PREFIX = "draconicevolution.";
    private static final String GENERATOR = PREFIX + "generator.";
    private static final String GRINDER = PREFIX + "grinder.";
    private static final String ENERGY_CORE = PREFIX + "energycore.";
    private static final String FUSION = PREFIX + "fusion.";
    private static final String REACTOR = PREFIX + "reactor.";
    private static final String PYLON = PREFIX + "pylon.";
    private static final String FLOW_GATE = PREFIX + "flowgate.";
    private static final String CHEST = PREFIX + "chest.";
    private static final String TRANSFUSER = PREFIX + "transfuser.";

    private static final Set<ControlAction> TOGGLE_ACTIONS =
            Set.of(ControlAction.CLICK, ControlAction.SET_VALUE, ControlAction.SELECT);
    private static final Set<ControlAction> SELECT_ACTIONS =
            Set.of(ControlAction.SELECT, ControlAction.SET_VALUE);
    private static final Set<ControlAction> NUMBER_ACTIONS =
            Set.of(ControlAction.SET_VALUE, ControlAction.SUBMIT, ControlAction.INCREMENT,
                    ControlAction.DECREMENT);
    private static final Set<ControlAction> BUTTON_ACTIONS =
            Set.of(ControlAction.CLICK, ControlAction.SUBMIT, ControlAction.CUSTOM);

    private final String providerId;
    private final String targetModId;
    private final String adapterVersion;
    private final String compiledApiVersion;

    DraconicEvolutionControlProvider(String providerId, String targetModId, String adapterVersion,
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
        return blockEntity instanceof TileGenerator
                || blockEntity instanceof TileGrinder
                || blockEntity instanceof TileEnergyCore
                || blockEntity instanceof TileFusionCraftingCore
                || blockEntity instanceof TileReactorCore
                || blockEntity instanceof TileEnergyPylon
                || blockEntity instanceof TileFlowGate
                || blockEntity instanceof TileDraconiumChest
                || blockEntity instanceof TileEnergyTransfuser;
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
            if (blockEntity instanceof TileGenerator generator) {
                addGeneratorControls(controls, generator);
            } else if (blockEntity instanceof TileGrinder grinder) {
                addGrinderControls(controls, grinder);
            } else if (blockEntity instanceof TileEnergyCore core) {
                addEnergyCoreControls(controls, core);
            } else if (blockEntity instanceof TileFusionCraftingCore fusion) {
                addFusionControls(controls, fusion);
            } else if (blockEntity instanceof TileReactorCore reactor) {
                addReactorControls(controls, reactor);
            } else if (blockEntity instanceof TileEnergyPylon pylon) {
                addPylonControls(controls, pylon);
            } else if (blockEntity instanceof TileFlowGate gate) {
                addFlowGateControls(controls, gate);
            } else if (blockEntity instanceof TileDraconiumChest chest) {
                addChestControls(controls, chest);
            } else if (blockEntity instanceof TileEnergyTransfuser transfuser) {
                addTransfuserControls(controls, transfuser);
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
        BlockEntity blockEntity = context.blockEntity(BlockEntity.class);
        if (blockEntity == null) {
            return ControlResult.fail("DE_NO_BLOCK_ENTITY", "Block entity is not a Draconic machine");
        }
        Map<String, Object> args = arguments == null ? Map.of() : arguments;
        try {
            if (controlId.startsWith(GENERATOR) && blockEntity instanceof TileGenerator generator) {
                return invokeGenerator(generator, controlId, args);
            }
            if (controlId.startsWith(GRINDER) && blockEntity instanceof TileGrinder grinder) {
                return invokeGrinder(grinder, controlId, args);
            }
            if (controlId.startsWith(ENERGY_CORE) && blockEntity instanceof TileEnergyCore core) {
                return invokeEnergyCore(core, controlId, args);
            }
            if (controlId.startsWith(FUSION) && blockEntity instanceof TileFusionCraftingCore fusion) {
                return invokeFusion(fusion, controlId, action, args);
            }
            if (controlId.startsWith(REACTOR) && blockEntity instanceof TileReactorCore reactor) {
                return invokeReactor(reactor, controlId, args);
            }
            if (controlId.startsWith(PYLON) && blockEntity instanceof TileEnergyPylon pylon) {
                return invokePylon(pylon, controlId, args);
            }
            if (controlId.startsWith(FLOW_GATE) && blockEntity instanceof TileFlowGate gate) {
                return invokeFlowGate(gate, controlId, args);
            }
            if (controlId.startsWith(CHEST) && blockEntity instanceof TileDraconiumChest chest) {
                return invokeChest(chest, controlId, args);
            }
            if (controlId.startsWith(TRANSFUSER)
                    && blockEntity instanceof TileEnergyTransfuser transfuser) {
                return invokeTransfuser(transfuser, controlId, args);
            }
        } catch (RuntimeException error) {
            return ControlResult.fail("DE_ERROR", describeError(error));
        }
        return ControlResult.fail("UNKNOWN_CONTROL",
                "Unknown Draconic Evolution control '" + controlId + "'");
    }

    // ------------------------------------------------------------------ generator

    private static void addGeneratorControls(List<ControlDescriptor> controls,
                                             TileGenerator generator) {
        addEnergy(controls, GENERATOR, generator.opStorage);
        controls.add(indicator(GENERATOR + "active", "Generator active",
                Boolean.toString(generator.active.get())));
        controls.add(indicator(GENERATOR + "fuel", "Fuel remaining",
                Integer.toString(generator.fuelRemaining.get())));
        controls.add(indicator(GENERATOR + "production", "Production rate",
                Integer.toString(generator.productionRate.get())));
        TileGenerator.Mode mode = generator.mode.get();
        Map<String, String> metadata = new LinkedHashMap<>();
        metadata.put("value", mode == null ? "" : mode.name());
        metadata.put("options", optionNames(TileGenerator.Mode.values()));
        metadata.put("group", "generator");
        controls.add(new ControlDescriptor(GENERATOR + "mode", "Generator mode",
                ControlKind.DROPDOWN, SELECT_ACTIONS, true, false, metadata));
    }

    private static ControlResult invokeGenerator(TileGenerator generator, String controlId,
                                                 Map<String, Object> args) {
        if ((GENERATOR + "active").equals(controlId)
                || (GENERATOR + "fuel").equals(controlId)
                || (GENERATOR + "production").equals(controlId)) {
            return ControlResult.fail("READ_ONLY", "Generator state amounts are read-only");
        }
        if ((GENERATOR + "mode").equals(controlId)) {
            TileGenerator.Mode mode = parseEnum(TileGenerator.Mode.class,
                    firstString(args, "value", "text", "mode"));
            if (mode == null) {
                return ControlResult.fail("BAD_VALUE",
                        "Expected one of " + optionNames(TileGenerator.Mode.values()));
            }
            generator.mode.set(mode);
            markChanged(generator);
            return ok(controlId, "mode", mode.name(), "generator mode");
        }
        return ControlResult.fail("UNKNOWN_CONTROL",
                "Unknown Draconic generator control '" + controlId + "'");
    }

    // ------------------------------------------------------------------ grinder

    private static void addGrinderControls(List<ControlDescriptor> controls, TileGrinder grinder) {
        addEnergy(controls, GRINDER, grinder.opStorage);
        controls.add(indicator(GRINDER + "active", "Grinder active",
                Boolean.toString(grinder.active.get())));
        controls.add(indicator(GRINDER + "stored_xp", "Stored XP",
                Integer.toString(grinder.storedXP.get())));
        Map<String, String> aoeMetadata = new LinkedHashMap<>();
        aoeMetadata.put("value", Integer.toString(grinder.aoe.get()));
        aoeMetadata.put("min", "0");
        aoeMetadata.put("max", Integer.toString(grinder.getMaxAOE()));
        aoeMetadata.put("step", "1");
        controls.add(new ControlDescriptor(GRINDER + "aoe", "Grinder AOE", ControlKind.TEXT_FIELD,
                NUMBER_ACTIONS, true, false, aoeMetadata));
        controls.add(toggle(GRINDER + "collect_items", "Collect items",
                grinder.collectItems.get()));
        controls.add(toggle(GRINDER + "collect_xp", "Collect XP", grinder.collectXP.get()));
        controls.add(toggle(GRINDER + "show_aoe", "Show AOE", grinder.showAOE.get()));
    }

    private static ControlResult invokeGrinder(TileGrinder grinder, String controlId,
                                               Map<String, Object> args) {
        switch (controlId.substring(GRINDER.length())) {
            case "active", "stored_xp" -> {
                return ControlResult.fail("READ_ONLY", "Grinder state amounts are read-only");
            }
            case "aoe" -> {
                Integer value = intObject(args, "value", "text", "amount");
                if (value == null) {
                    return ControlResult.fail("BAD_VALUE", "Expected an integer AOE");
                }
                int clamped = Math.max(0, Math.min(grinder.getMaxAOE(), value));
                grinder.aoe.set(clamped);
                grinder.validateKillZone(true);
                markChanged(grinder);
                return ok(controlId, "aoe", Integer.toString(clamped), "grinder AOE");
            }
            case "collect_items" -> {
                Boolean desired = desiredBoolean(args, grinder.collectItems.get());
                if (desired == null) {
                    return ControlResult.fail("BAD_VALUE", "Expected true/false");
                }
                grinder.collectItems.set(desired);
                markChanged(grinder);
                return ok(controlId, "value", Boolean.toString(desired), "collect items");
            }
            case "collect_xp" -> {
                Boolean desired = desiredBoolean(args, grinder.collectXP.get());
                if (desired == null) {
                    return ControlResult.fail("BAD_VALUE", "Expected true/false");
                }
                grinder.collectXP.set(desired);
                markChanged(grinder);
                return ok(controlId, "value", Boolean.toString(desired), "collect XP");
            }
            case "show_aoe" -> {
                Boolean desired = desiredBoolean(args, grinder.showAOE.get());
                if (desired == null) {
                    return ControlResult.fail("BAD_VALUE", "Expected true/false");
                }
                grinder.showAOE.set(desired);
                markChanged(grinder);
                return ok(controlId, "value", Boolean.toString(desired), "show AOE");
            }
            default -> {
                return ControlResult.fail("UNKNOWN_CONTROL",
                        "Unknown Draconic grinder control '" + controlId + "'");
            }
        }
    }

    // ------------------------------------------------------------------ energy core

    private static void addEnergyCoreControls(List<ControlDescriptor> controls,
                                              TileEnergyCore core) {
        addEnergy(controls, ENERGY_CORE, core.energy);
        controls.add(indicator(ENERGY_CORE + "tier", "Energy core tier",
                Integer.toString(core.tier.get())));
        controls.add(indicator(ENERGY_CORE + "fill", "Energy core fill",
                String.format(Locale.ROOT, "%.2f", core.fillPercent.get())));
        controls.add(indicator(ENERGY_CORE + "structure", "Energy core structure",
                Boolean.toString(core.isStructureValid())));
        controls.add(toggle(ENERGY_CORE + "active", "Energy core active", core.active.get()));
    }

    private static ControlResult invokeEnergyCore(TileEnergyCore core, String controlId,
                                                  Map<String, Object> args) {
        switch (controlId.substring(ENERGY_CORE.length())) {
            case "tier", "fill", "structure" -> {
                return ControlResult.fail("READ_ONLY", "Energy core state is read-only");
            }
            case "active" -> {
                Boolean desired = desiredBoolean(args, core.active.get());
                if (desired == null) {
                    return ControlResult.fail("BAD_VALUE", "Expected true/false");
                }
                if (desired != core.active.get()) {
                    core.toggleActivation();
                }
                markChanged(core);
                return ok(controlId, "value", Boolean.toString(desired), "energy core active");
            }
            default -> {
                return ControlResult.fail("UNKNOWN_CONTROL",
                        "Unknown Draconic energy core control '" + controlId + "'");
            }
        }
    }

    // ------------------------------------------------------------------ fusion

    private static void addFusionControls(List<ControlDescriptor> controls,
                                          TileFusionCraftingCore fusion) {
        controls.add(indicator(FUSION + "state", "Fusion state",
                fusion.getFusionState() == null ? "" : fusion.getFusionState().name()));
        controls.add(indicator(FUSION + "crafting", "Fusion crafting",
                Boolean.toString(fusion.isCrafting())));
        controls.add(indicator(FUSION + "progress", "Fusion progress",
                Integer.toString(fusion.getCounter())));
        Map<String, String> craftMetadata = new LinkedHashMap<>();
        craftMetadata.put("value", "");
        craftMetadata.put("action", "start");
        craftMetadata.put("recipe", "catalyst + injectors must be present");
        controls.add(new ControlDescriptor(FUSION + "craft", "Start fusion craft",
                ControlKind.BUTTON, BUTTON_ACTIONS, true, true, craftMetadata));
        controls.add(new ControlDescriptor(FUSION + "cancel", "Cancel fusion craft",
                ControlKind.BUTTON, BUTTON_ACTIONS, fusion.isCrafting(), true, Map.of()));
    }

    private static ControlResult invokeFusion(TileFusionCraftingCore fusion, String controlId,
                                              ControlAction action, Map<String, Object> args) {
        switch (controlId.substring(FUSION.length())) {
            case "state", "crafting", "progress" -> {
                return ControlResult.fail("READ_ONLY", "Fusion state is read-only");
            }
            case "craft" -> {
                if (fusion.getCatalystStack().isEmpty()) {
                    return ControlResult.fail("NO_CATALYST",
                            "Place a fusion catalyst in the core before starting");
                }
                fusion.startCraft();
                markChanged(fusion);
                return ok(controlId, "state",
                        fusion.getFusionState() == null ? "" : fusion.getFusionState().name(),
                        "fusion craft");
            }
            case "cancel" -> {
                fusion.cancelCraft();
                markChanged(fusion);
                return ok(controlId, "state", "CANCELLED", "fusion craft");
            }
            default -> {
                return ControlResult.fail("UNKNOWN_CONTROL",
                        "Unknown Draconic fusion control '" + controlId + "'");
            }
        }
    }

    // ------------------------------------------------------------------ reactor

    private static void addReactorControls(List<ControlDescriptor> controls,
                                           TileReactorCore reactor) {
        controls.add(indicator(REACTOR + "state", "Reactor state",
                reactor.reactorState.get() == null ? "" : reactor.reactorState.get().name()));
        controls.add(indicator(REACTOR + "temperature", "Reactor temperature",
                String.format(Locale.ROOT, "%.2f", reactor.temperature.get())));
        controls.add(indicator(REACTOR + "shield", "Reactor shield",
                String.format(Locale.ROOT, "%.2f / %.2f", reactor.shieldCharge.get(),
                        reactor.maxShieldCharge.get())));
        controls.add(indicator(REACTOR + "saturation", "Reactor saturation",
                reactor.saturation.get() + " / " + reactor.maxSaturation.get()));
        controls.add(toggle(REACTOR + "failsafe", "Reactor fail-safe",
                reactor.failSafeMode.get()));
        Map<String, String> chargeMetadata = new LinkedHashMap<>();
        chargeMetadata.put("value", "");
        chargeMetadata.put("enabled", Boolean.toString(reactor.canCharge()));
        controls.add(new ControlDescriptor(REACTOR + "charge", "Charge reactor",
                ControlKind.BUTTON, BUTTON_ACTIONS, reactor.canCharge(), true, chargeMetadata));
        controls.add(new ControlDescriptor(REACTOR + "activate", "Activate reactor",
                ControlKind.BUTTON, BUTTON_ACTIONS, reactor.canActivate(), true,
                Map.of("value", "")));
        controls.add(new ControlDescriptor(REACTOR + "shutdown", "Shutdown reactor",
                ControlKind.BUTTON, BUTTON_ACTIONS, reactor.canStop(), true,
                Map.of("value", "")));
    }

    private static ControlResult invokeReactor(TileReactorCore reactor, String controlId,
                                               Map<String, Object> args) {
        switch (controlId.substring(REACTOR.length())) {
            case "state", "temperature", "shield", "saturation" -> {
                return ControlResult.fail("READ_ONLY", "Reactor telemetry is read-only");
            }
            case "failsafe" -> {
                Boolean desired = desiredBoolean(args, reactor.failSafeMode.get());
                if (desired == null) {
                    return ControlResult.fail("BAD_VALUE", "Expected true/false");
                }
                if (desired != reactor.failSafeMode.get()) {
                    reactor.toggleFailSafe();
                }
                markChanged(reactor);
                return ok(controlId, "value", Boolean.toString(desired), "reactor fail-safe");
            }
            case "charge" -> {
                if (!reactor.canCharge()) {
                    return ControlResult.fail("REACTOR_NOT_CHARGEABLE",
                            "Reactor cannot be charged in its current state");
                }
                reactor.chargeReactor();
                return ok(controlId, "state",
                        reactor.reactorState.get() == null ? "" : reactor.reactorState.get().name(),
                        "reactor charge");
            }
            case "activate" -> {
                if (!reactor.canActivate()) {
                    return ControlResult.fail("REACTOR_NOT_ACTIVATABLE",
                            "Reactor cannot be activated in its current state");
                }
                reactor.activateReactor();
                return ok(controlId, "state",
                        reactor.reactorState.get() == null ? "" : reactor.reactorState.get().name(),
                        "reactor activate");
            }
            case "shutdown" -> {
                if (!reactor.canStop()) {
                    return ControlResult.fail("REACTOR_NOT_RUNNING",
                            "Reactor cannot be shut down in its current state");
                }
                reactor.shutdownReactor();
                return ok(controlId, "state",
                        reactor.reactorState.get() == null ? "" : reactor.reactorState.get().name(),
                        "reactor shutdown");
            }
            default -> {
                return ControlResult.fail("UNKNOWN_CONTROL",
                        "Unknown Draconic reactor control '" + controlId + "'");
            }
        }
    }

    // ------------------------------------------------------------------ pylon

    private static void addPylonControls(List<ControlDescriptor> controls, TileEnergyPylon pylon) {
        addEnergy(controls, PYLON, pylon.opAdapter);
        controls.add(indicator(PYLON + "structure", "Pylon structure",
                Boolean.toString(pylon.isStructureValid())));
        EnergyPylon.Mode mode = pylon.ioMode.get();
        Map<String, String> metadata = new LinkedHashMap<>();
        metadata.put("value", mode == null ? "" : mode.name());
        metadata.put("options", optionNames(EnergyPylon.Mode.values()));
        controls.add(new ControlDescriptor(PYLON + "mode", "Pylon mode",
                ControlKind.DROPDOWN, SELECT_ACTIONS, true, false, metadata));
    }

    private static ControlResult invokePylon(TileEnergyPylon pylon, String controlId,
                                             Map<String, Object> args) {
        switch (controlId.substring(PYLON.length())) {
            case "structure" -> {
                return ControlResult.fail("READ_ONLY", "Pylon structure is read-only");
            }
            case "mode" -> {
                EnergyPylon.Mode mode = parseEnum(EnergyPylon.Mode.class,
                        firstString(args, "value", "text", "mode"));
                if (mode == null) {
                    return ControlResult.fail("BAD_VALUE",
                            "Expected one of " + optionNames(EnergyPylon.Mode.values()));
                }
                pylon.ioMode.set(mode);
                markChanged(pylon);
                return ok(controlId, "mode", mode.name(), "pylon mode");
            }
            default -> {
                return ControlResult.fail("UNKNOWN_CONTROL",
                        "Unknown Draconic pylon control '" + controlId + "'");
            }
        }
    }

    // ------------------------------------------------------------------ flow gate

    private static void addFlowGateControls(List<ControlDescriptor> controls, TileFlowGate gate) {
        controls.add(indicator(FLOW_GATE + "flow", "Current flow",
                gate.getFlow() + " " + gate.getUnits()));
        controls.add(longControl(FLOW_GATE + "min", "Minimum flow", gate.minFlow.get(),
                gate.getUnits()));
        controls.add(longControl(FLOW_GATE + "max", "Maximum flow", gate.maxFlow.get(),
                gate.getUnits()));
        controls.add(toggle(FLOW_GATE + "override", "Override flow",
                gate.flowOverridden.get()));
        controls.add(longControl(FLOW_GATE + "override_value", "Override value",
                gate.flowOverride.get(), gate.getUnits()));
    }

    private static ControlResult invokeFlowGate(TileFlowGate gate, String controlId,
                                                Map<String, Object> args) {
        Long value = longObject(args, "value", "text", "amount");
        switch (controlId.substring(FLOW_GATE.length())) {
            case "flow" -> {
                return ControlResult.fail("READ_ONLY", "Current flow is read-only");
            }
            case "min" -> {
                if (value == null) {
                    return ControlResult.fail("BAD_VALUE", "Expected a long minimum");
                }
                long min = Math.max(0L, Math.min(value, gate.maxFlow.get()));
                gate.minFlow.set(min);
                markChanged(gate);
                return ok(controlId, "value", Long.toString(min), "minimum flow");
            }
            case "max" -> {
                if (value == null) {
                    return ControlResult.fail("BAD_VALUE", "Expected a long maximum");
                }
                long max = Math.max(gate.minFlow.get(), value);
                gate.maxFlow.set(max);
                markChanged(gate);
                return ok(controlId, "value", Long.toString(max), "maximum flow");
            }
            case "override" -> {
                Boolean desired = desiredBoolean(args, gate.flowOverridden.get());
                if (desired == null) {
                    return ControlResult.fail("BAD_VALUE", "Expected true/false");
                }
                gate.flowOverridden.set(desired);
                markChanged(gate);
                return ok(controlId, "value", Boolean.toString(desired), "flow override");
            }
            case "override_value" -> {
                if (value == null) {
                    return ControlResult.fail("BAD_VALUE", "Expected a long override value");
                }
                long clamped = Math.max(0L, value);
                gate.flowOverride.set(clamped);
                markChanged(gate);
                return ok(controlId, "value", Long.toString(clamped), "flow override value");
            }
            default -> {
                return ControlResult.fail("UNKNOWN_CONTROL",
                        "Unknown Draconic flow gate control '" + controlId + "'");
            }
        }
    }

    // ------------------------------------------------------------------ chest / transfuser

    private static void addChestControls(List<ControlDescriptor> controls,
                                         TileDraconiumChest chest) {
        addEnergy(controls, CHEST, chest.opStorage);
        SmeltingLogic smelting = chest.smeltingLogic;
        if (smelting == null) {
            return;
        }
        controls.add(indicator(CHEST + "smelt_progress", "Smelting progress",
                String.format(Locale.ROOT, "%.2f", smelting.smeltProgress.get())));
        SmeltingLogic.FeedMode feedMode = smelting.feedMode.get();
        Map<String, String> metadata = new LinkedHashMap<>();
        metadata.put("value", feedMode == null ? "" : feedMode.name());
        metadata.put("options", optionNames(SmeltingLogic.FeedMode.values()));
        controls.add(new ControlDescriptor(CHEST + "feed_mode", "Chest smelting feed mode",
                ControlKind.DROPDOWN, SELECT_ACTIONS, true, false, metadata));
    }

    private static ControlResult invokeChest(TileDraconiumChest chest, String controlId,
                                             Map<String, Object> args) {
        SmeltingLogic smelting = chest.smeltingLogic;
        if (smelting == null) {
            return ControlResult.fail("CHEST_NO_SMELTING", "Chest has no smelting logic");
        }
        switch (controlId.substring(CHEST.length())) {
            case "smelt_progress" -> {
                return ControlResult.fail("READ_ONLY", "Smelting progress is read-only");
            }
            case "feed_mode" -> {
                SmeltingLogic.FeedMode mode = parseEnum(SmeltingLogic.FeedMode.class,
                        firstString(args, "value", "text", "mode"));
                if (mode == null) {
                    return ControlResult.fail("BAD_VALUE",
                            "Expected one of " + optionNames(SmeltingLogic.FeedMode.values()));
                }
                smelting.feedMode.set(mode);
                markChanged(chest);
                return ok(controlId, "mode", mode.name(), "chest feed mode");
            }
            default -> {
                return ControlResult.fail("UNKNOWN_CONTROL",
                        "Unknown Draconic chest control '" + controlId + "'");
            }
        }
    }

    private static void addTransfuserControls(List<ControlDescriptor> controls,
                                              TileEnergyTransfuser transfuser) {
        addEnergy(controls, TRANSFUSER, transfuser.opStorage);
        controls.add(toggle(TRANSFUSER + "balanced", "Balanced mode",
                transfuser.balancedMode.get()));
    }

    private static ControlResult invokeTransfuser(TileEnergyTransfuser transfuser, String controlId,
                                                  Map<String, Object> args) {
        if ((TRANSFUSER + "balanced").equals(controlId)) {
            Boolean desired = desiredBoolean(args, transfuser.balancedMode.get());
            if (desired == null) {
                return ControlResult.fail("BAD_VALUE", "Expected true/false");
            }
            transfuser.balancedMode.set(desired);
            markChanged(transfuser);
            return ok(controlId, "value", Boolean.toString(desired), "balanced mode");
        }
        return ControlResult.fail("UNKNOWN_CONTROL",
                "Unknown Draconic transfuser control '" + controlId + "'");
    }

    // ------------------------------------------------------------------ helpers

    private static void addEnergy(List<ControlDescriptor> controls, String prefix,
                                  IOPStorage storage) {
        if (storage == null) {
            return;
        }
        Map<String, String> stored = new LinkedHashMap<>();
        stored.put("value", Long.toString(storage.getOPStored()));
        stored.put("unit", "OP");
        controls.add(new ControlDescriptor(prefix + "energy.stored", "Stored energy",
                ControlKind.INDICATOR, Set.of(), true, false, stored));
        Map<String, String> capacity = new LinkedHashMap<>();
        capacity.put("value", Long.toString(storage.getMaxOPStored()));
        capacity.put("unit", "OP");
        controls.add(new ControlDescriptor(prefix + "energy.capacity", "Energy capacity",
                ControlKind.INDICATOR, Set.of(), true, false, capacity));
    }

    private static ControlDescriptor indicator(String id, String label, String value) {
        Map<String, String> metadata = new LinkedHashMap<>();
        metadata.put("value", value);
        return new ControlDescriptor(id, label, ControlKind.INDICATOR, Set.of(), true, false,
                metadata);
    }

    private static ControlDescriptor toggle(String id, String label, boolean value) {
        Map<String, String> metadata = new LinkedHashMap<>();
        metadata.put("value", Boolean.toString(value));
        metadata.put("options", "true,false");
        return new ControlDescriptor(id, label, ControlKind.TOGGLE, TOGGLE_ACTIONS, true, false,
                metadata);
    }

    private static ControlDescriptor longControl(String id, String label, long value,
                                                 String unit) {
        Map<String, String> metadata = new LinkedHashMap<>();
        metadata.put("value", Long.toString(value));
        metadata.put("min", "0");
        metadata.put("step", "1");
        metadata.put("unit", unit == null ? "" : unit);
        return new ControlDescriptor(id, label, ControlKind.TEXT_FIELD, NUMBER_ACTIONS, true,
                false, metadata);
    }

    private static ControlResult ok(String controlId, String field, String value, String what) {
        Map<String, Object> data = new LinkedHashMap<>();
        data.put("control", controlId);
        data.put(field, value);
        return ControlResult.ok(what + " -> " + value, data);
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

    private static Long longObject(Map<String, Object> args, String... keys) {
        for (String key : keys) {
            Object raw = args.get(key);
            if (raw instanceof Number number) {
                return number.longValue();
            }
            if (raw != null) {
                try {
                    return Long.parseLong(String.valueOf(raw).trim());
                } catch (NumberFormatException ignored) {
                    return null;
                }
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

    private static String describeError(RuntimeException error) {
        return error.getClass().getSimpleName()
                + (error.getMessage() == null ? "" : ": " + error.getMessage());
    }
}
