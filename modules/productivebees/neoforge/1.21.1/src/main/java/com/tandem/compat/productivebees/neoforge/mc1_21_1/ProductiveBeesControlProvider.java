package com.tandem.compat.productivebees.neoforge.mc1_21_1;

import com.tandem.api.ControlAction;
import com.tandem.api.ControlDescriptor;
import com.tandem.api.ControlKind;
import com.tandem.api.ControlResult;
import com.tandem.api.MachineContext;
import com.tandem.api.MachineControlProvider;
import cy.jdkdigital.productivebees.common.block.entity.AdvancedBeehiveBlockEntityAbstract;
import cy.jdkdigital.productivebees.common.block.entity.BottlerBlockEntity;
import cy.jdkdigital.productivebees.common.block.entity.CentrifugeBlockEntity;
import cy.jdkdigital.productivebees.common.block.entity.IncubatorBlockEntity;
import cy.jdkdigital.productivebees.common.block.entity.PoweredCentrifugeBlockEntity;
import cy.jdkdigital.productivebees.common.recipe.TimedRecipeInterface;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.crafting.RecipeHolder;
import net.minecraft.world.level.block.BeehiveBlock;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.neoforged.neoforge.energy.EnergyStorage;
import net.neoforged.neoforge.fluids.FluidStack;
import net.neoforged.neoforge.fluids.capability.templates.FluidTank;
import net.neoforged.neoforge.items.IItemHandler;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;

/**
 * Tandem controls for Productive Bees (13.11.x, NeoForge 1.21.1).
 *
 * <p>Productive Bees and ProductiveLib expose item handlers, fluid tanks, FE storage and recipe
 * progress through public getters. The adapter reports that live state and never writes NBT or
 * forges a client packet. Machine inventories are read-only because moving an item directly would
 * bypass the machine's own input/output rules.</p>
 *
 * <p>Controls:</p>
 * <ul>
 *   <li>{@code productivebees.centrifuge.progress|max_progress|recipe} and
 *       {@code .energy.stored|capacity} (powered centrifuge) &mdash; processing state;</li>
 *   <li>{@code productivebees.incubator.progress|max_progress|running|energy.*} &mdash;
 *       incubator state;</li>
 *   <li>{@code productivebees.bottler.fluid|fluid_amount|fluid_capacity} &mdash; bottler tank;</li>
 *   <li>{@code productivebees.centrifuge|incubator.upgrade.<n>} &mdash; installed upgrades
 *       (read-only);</li>
 *   <li>{@code productivebees.slot.<n>} &mdash; machine item slots (read-only);</li>
 *   <li>{@code productivebees.beehive.full|honey_level|max_honey} &mdash; advanced beehive
 *       state.</li>
 * </ul>
 */
final class ProductiveBeesControlProvider implements MachineControlProvider {
    private static final String PREFIX = "productivebees.";
    private static final String CENTRIFUGE = PREFIX + "centrifuge.";
    private static final String INCUBATOR = PREFIX + "incubator.";
    private static final String BOTTLER = PREFIX + "bottler.";
    private static final String BEEHIVE = PREFIX + "beehive.";
    private static final String SLOT = PREFIX + "slot.";

    private final String providerId;
    private final String targetModId;
    private final String adapterVersion;
    private final String compiledApiVersion;

    ProductiveBeesControlProvider(String providerId, String targetModId, String adapterVersion,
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
        return blockEntity instanceof CentrifugeBlockEntity
                || blockEntity instanceof IncubatorBlockEntity
                || blockEntity instanceof BottlerBlockEntity
                || blockEntity instanceof AdvancedBeehiveBlockEntityAbstract;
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
            if (blockEntity instanceof CentrifugeBlockEntity centrifuge) {
                addCentrifuge(controls, centrifuge);
            } else if (blockEntity instanceof IncubatorBlockEntity incubator) {
                addIncubator(controls, incubator);
            } else if (blockEntity instanceof BottlerBlockEntity bottler) {
                addBottler(controls, bottler);
            } else if (blockEntity instanceof AdvancedBeehiveBlockEntityAbstract beehive) {
                addBeehive(controls, beehive);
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
        return ControlResult.fail("READ_ONLY",
                "Productive Bees machine state is read-only in this adapter ('" + controlId + "')");
    }

    // ------------------------------------------------------------------ describe

    private static void addCentrifuge(List<ControlDescriptor> controls,
                                      CentrifugeBlockEntity centrifuge) {
        controls.add(indicator(CENTRIFUGE + "progress", "Centrifuge progress",
                Integer.toString(centrifuge.getRecipeProgress())));
        RecipeHolder<? extends TimedRecipeInterface> recipe = centrifuge.getCurrentRecipe();
        int max = recipe == null ? 0 : centrifuge.getProcessingTime(recipe);
        controls.add(indicator(CENTRIFUGE + "max_progress", "Centrifuge processing time",
                Integer.toString(max)));
        controls.add(indicator(CENTRIFUGE + "recipe", "Centrifuge recipe",
                recipe == null ? "" : recipe.id().toString()));
        addTank(controls, CENTRIFUGE, centrifuge.getFluidHandler());
        addEnergy(controls, CENTRIFUGE,
                centrifuge instanceof PoweredCentrifugeBlockEntity powered
                        ? powered.getEnergyHandler() : null);
        addUpgrades(controls, CENTRIFUGE, centrifuge.getUpgradeHandler());
        addSlots(controls, centrifuge.getItemHandler());
    }

    private static void addIncubator(List<ControlDescriptor> controls,
                                     IncubatorBlockEntity incubator) {
        controls.add(indicator(INCUBATOR + "progress", "Incubator progress",
                Integer.toString(incubator.getRecipeProgress())));
        RecipeHolder<? extends TimedRecipeInterface> recipe = incubator.getCurrentRecipe();
        int max = recipe == null ? 0 : incubator.getProcessingTime(recipe);
        controls.add(indicator(INCUBATOR + "max_progress", "Incubator processing time",
                Integer.toString(max)));
        controls.add(indicator(INCUBATOR + "running", "Incubator running",
                Boolean.toString(incubator.isRunning)));
        addEnergy(controls, INCUBATOR, incubator.getEnergyHandler());
        addUpgrades(controls, INCUBATOR, incubator.getUpgradeHandler());
        addSlots(controls, incubator.getItemHandler());
    }

    private static void addBottler(List<ControlDescriptor> controls, BottlerBlockEntity bottler) {
        addTank(controls, BOTTLER, bottler.getFluidHandler());
        addSlots(controls, bottler.getItemHandler());
    }

    private static void addBeehive(List<ControlDescriptor> controls,
                                   AdvancedBeehiveBlockEntityAbstract beehive) {
        controls.add(indicator(BEEHIVE + "full", "Beehive full",
                Boolean.toString(beehive.isFull())));
        int maxHoney = AdvancedBeehiveBlockEntityAbstract.getMaxHoneyLevel(
                beehive.getBlockState());
        controls.add(indicator(BEEHIVE + "max_honey", "Beehive max honey",
                Integer.toString(maxHoney)));
        try {
            int honey = beehive.getBlockState().getValue(BeehiveBlock.HONEY_LEVEL);
            controls.add(indicator(BEEHIVE + "honey_level", "Beehive honey level",
                    Integer.toString(honey)));
        } catch (RuntimeException ignored) {
            // Non-standard beehive block: honey level is not exposed as a property.
        }
    }

    private static void addEnergy(List<ControlDescriptor> controls, String prefix,
                                  EnergyStorage energy) {
        if (energy == null) {
            return;
        }
        controls.add(indicator(prefix + "energy.stored", "Stored energy",
                Integer.toString(energy.getEnergyStored())));
        controls.add(indicator(prefix + "energy.capacity", "Energy capacity",
                Integer.toString(energy.getMaxEnergyStored())));
    }

    private static void addTank(List<ControlDescriptor> controls, String prefix, FluidTank tank) {
        if (tank == null) {
            return;
        }
        FluidStack fluid = tank.getFluid();
        controls.add(indicator(prefix + "fluid", "Tank fluid",
                fluid.isEmpty() ? ""
                        : BuiltInRegistries.FLUID.getKey(fluid.getFluid()).toString()));
        controls.add(indicator(prefix + "fluid_amount", "Tank amount",
                Integer.toString(tank.getFluidAmount())));
        controls.add(indicator(prefix + "fluid_capacity", "Tank capacity",
                Integer.toString(tank.getCapacity())));
    }

    private static void addUpgrades(List<ControlDescriptor> controls, String prefix,
                                    IItemHandler upgrades) {
        if (upgrades == null) {
            return;
        }
        controls.add(indicator(prefix + "upgrades", "Installed upgrades",
                Integer.toString(upgrades.getSlots())));
        for (int index = 0; index < upgrades.getSlots() && index < 16; index++) {
            ItemStack stack = upgrades.getStackInSlot(index);
            Map<String, String> metadata = new LinkedHashMap<>();
            metadata.put("value", stack.isEmpty() ? ""
                    : BuiltInRegistries.ITEM.getKey(stack.getItem()).toString());
            metadata.put("index", Integer.toString(index));
            controls.add(new ControlDescriptor(prefix + "upgrade." + index,
                    "Upgrade " + index, ControlKind.INDICATOR, Set.of(), true, false, metadata));
        }
    }

    private static void addSlots(List<ControlDescriptor> controls, IItemHandler items) {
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
            controls.add(new ControlDescriptor(SLOT + index, "Slot " + index,
                    ControlKind.INDICATOR, Set.of(), true, false, metadata));
        }
    }

    private static ControlDescriptor indicator(String id, String label, String value) {
        Map<String, String> metadata = new LinkedHashMap<>();
        metadata.put("value", value);
        return new ControlDescriptor(id, label, ControlKind.INDICATOR, Set.of(), true, false,
                metadata);
    }
}
