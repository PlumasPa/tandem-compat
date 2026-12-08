package com.tandem.compat.mysticalagriculture.neoforge.mc1_21_1;

import com.blakebr0.cucumber.energy.BaseEnergyStorage;
import com.blakebr0.cucumber.inventory.BaseItemStackHandler;
import com.blakebr0.mysticalagriculture.api.machine.MachineUpgradeItemStackHandler;
import com.blakebr0.mysticalagriculture.tileentity.AwakeningAltarTileEntity;
import com.blakebr0.mysticalagriculture.tileentity.EnchanterTileEntity;
import com.blakebr0.mysticalagriculture.tileentity.EssenceFurnaceTileEntity;
import com.blakebr0.mysticalagriculture.tileentity.HarvesterTileEntity;
import com.blakebr0.mysticalagriculture.tileentity.InfusionAltarTileEntity;
import com.blakebr0.mysticalagriculture.tileentity.ReprocessorTileEntity;
import com.blakebr0.mysticalagriculture.tileentity.SoulExtractorTileEntity;
import com.blakebr0.mysticalagriculture.tileentity.TinkeringTableTileEntity;
import com.tandem.api.ControlAction;
import com.tandem.api.ControlDescriptor;
import com.tandem.api.ControlKind;
import com.tandem.api.ControlResult;
import com.tandem.api.MachineContext;
import com.tandem.api.MachineControlProvider;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.entity.BlockEntity;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;

/**
 * Tandem controls for Mystical Agriculture (8.0.x, NeoForge 1.21.1).
 *
 * <p>Cucumber's {@link BaseInventoryTileEntity} exposes its {@link BaseItemStackHandler} and
 * {@link BaseEnergyStorage}; Mystical Agriculture's processing tiles add public progress, fuel and
 * energy getters. Altars expose their activation state and pedestal positions. The adapter is
 * read-only except for explicitly starting an idle infusion/awakening altar.</p>
 *
 * <p>Controls:</p>
 * <ul>
 *   <li>{@code mysticalagriculture.reprocessor|essencefurnace|harvester|soulextractor.*} &mdash;
 *       progress, operation time, fuel and energy;</li>
 *   <li>{@code mysticalagriculture.*.slot.<n>} &mdash; machine inventory (read-only);</li>
 *   <li>{@code mysticalagriculture.*.upgrade.<n>} &mdash; installed machine upgrades (read-only);</li>
 *   <li>{@code mysticalagriculture.infusion.*} / {@code .awakening.*} &mdash; altar state,
 *       pedestal count, essence items and an {@code activate} action.</li>
 * </ul>
 */
final class MysticalAgricultureControlProvider implements MachineControlProvider {
    private static final String PREFIX = "mysticalagriculture.";
    private static final Set<ControlAction> BUTTON_ACTIONS =
            Set.of(ControlAction.CLICK, ControlAction.SUBMIT, ControlAction.CUSTOM);

    private final String providerId;
    private final String targetModId;
    private final String adapterVersion;
    private final String compiledApiVersion;

    MysticalAgricultureControlProvider(String providerId, String targetModId,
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
        return blockEntity instanceof ReprocessorTileEntity
                || blockEntity instanceof EssenceFurnaceTileEntity
                || blockEntity instanceof HarvesterTileEntity
                || blockEntity instanceof SoulExtractorTileEntity
                || blockEntity instanceof InfusionAltarTileEntity
                || blockEntity instanceof AwakeningAltarTileEntity
                || blockEntity instanceof EnchanterTileEntity
                || blockEntity instanceof TinkeringTableTileEntity;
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
            if (blockEntity instanceof ReprocessorTileEntity machine) {
                addFuelMachine(controls, PREFIX + "reprocessor", machine.getProgress(),
                        machine.getOperationTime(), machine.getFuelLeft(),
                        machine.getFuelItemValue(), machine.getFuelUsage(), machine.getEnergy(),
                        machine.getUpgradeInventory(), machine.getInventory());
            } else if (blockEntity instanceof EssenceFurnaceTileEntity machine) {
                addFuelMachine(controls, PREFIX + "essencefurnace", machine.getProgress(),
                        machine.getOperationTime(), machine.getFuelLeft(),
                        machine.getFuelItemValue(), machine.getFuelUsage(), machine.getEnergy(),
                        machine.getUpgradeInventory(), machine.getInventory());
            } else if (blockEntity instanceof HarvesterTileEntity machine) {
                addFuelMachine(controls, PREFIX + "harvester", machine.getProgress(),
                        machine.getOperationTime(), machine.getFuelLeft(),
                        machine.getFuelItemValue(), machine.getFuelUsage(), machine.getEnergy(),
                        machine.getUpgradeInventory(), machine.getInventory());
            } else if (blockEntity instanceof SoulExtractorTileEntity machine) {
                addFuelMachine(controls, PREFIX + "soulextractor", machine.getProgress(),
                        machine.getOperationTime(), machine.getFuelLeft(),
                        machine.getFuelItemValue(), machine.getFuelUsage(), machine.getEnergy(),
                        machine.getUpgradeInventory(), machine.getInventory());
            } else if (blockEntity instanceof InfusionAltarTileEntity altar) {
                addAltar(controls, PREFIX + "infusion", altar.isActive(),
                        altar.getPedestalPositions(), altar.getInventory());
            } else if (blockEntity instanceof AwakeningAltarTileEntity altar) {
                addAltar(controls, PREFIX + "awakening", altar.isActive(),
                        altar.getPedestalPositions(), altar.getInventory());
                addEssences(controls, PREFIX + "awakening", altar);
            } else if (blockEntity instanceof EnchanterTileEntity enchanter) {
                addSlots(controls, PREFIX + "enchanter", enchanter.getInventory());
            } else if (blockEntity instanceof TinkeringTableTileEntity table) {
                addSlots(controls, PREFIX + "tinkeringtable", table.getInventory());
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
            return ControlResult.fail("MA_NO_BLOCK_ENTITY",
                    "Block entity is not a Mystical Agriculture machine");
        }
        try {
            if ((PREFIX + "infusion.activate").equals(controlId)
                    && blockEntity instanceof InfusionAltarTileEntity altar) {
                return activateAltar(PREFIX + "infusion", altar.isActive(), altar::activate, blockEntity);
            }
            if ((PREFIX + "awakening.activate").equals(controlId)
                    && blockEntity instanceof AwakeningAltarTileEntity altar) {
                return activateAltar(PREFIX + "awakening", altar.isActive(), altar::activate,
                        blockEntity);
            }
        } catch (RuntimeException error) {
            return ControlResult.fail("MYSTICALAGRICULTURE_ERROR",
                    error.getClass().getSimpleName()
                            + (error.getMessage() == null ? "" : ": " + error.getMessage()));
        }
        return ControlResult.fail("UNKNOWN_CONTROL",
                "Unknown Mystical Agriculture control '" + controlId + "'");
    }

    // ------------------------------------------------------------------ describe

    private static void addFuelMachine(List<ControlDescriptor> controls, String prefix, int progress,
                                       int operationTime, int fuelLeft, int fuelItemValue,
                                       int fuelUsage, BaseEnergyStorage energy,
                                       MachineUpgradeItemStackHandler upgrades,
                                       BaseItemStackHandler inventory) {
        controls.add(indicator(prefix + ".progress", "Progress", Integer.toString(progress)));
        controls.add(indicator(prefix + ".operation_time", "Operation time",
                Integer.toString(operationTime)));
        controls.add(indicator(prefix + ".fuel_left", "Fuel left", Integer.toString(fuelLeft)));
        controls.add(indicator(prefix + ".fuel_value", "Fuel item value",
                Integer.toString(fuelItemValue)));
        controls.add(indicator(prefix + ".fuel_usage", "Fuel usage",
                Integer.toString(fuelUsage)));
        if (energy != null) {
            controls.add(indicator(prefix + ".energy.stored", "Stored energy",
                    Integer.toString(energy.getEnergyStored())));
            controls.add(indicator(prefix + ".energy.capacity", "Energy capacity",
                    Integer.toString(energy.getMaxEnergyStored())));
        }
        if (upgrades != null) {
            controls.add(indicator(prefix + ".upgrades", "Machine upgrade tier",
                    String.valueOf(upgrades.getUpgradeTier())));
            for (int index = 0; index < upgrades.getSlots() && index < 16; index++) {
                ItemStack stack = upgrades.getStackInSlot(index);
                Map<String, String> metadata = new LinkedHashMap<>();
                metadata.put("value", stack.isEmpty() ? ""
                        : BuiltInRegistries.ITEM.getKey(stack.getItem()).toString());
                metadata.put("index", Integer.toString(index));
                controls.add(new ControlDescriptor(prefix + ".upgrade." + index,
                        "Upgrade " + index, ControlKind.INDICATOR, Set.of(), true, false,
                        metadata));
            }
        }
        addSlots(controls, prefix, inventory);
    }

    private static void addAltar(List<ControlDescriptor> controls, String prefix, boolean active,
                                 List<net.minecraft.core.BlockPos> pedestals,
                                 BaseItemStackHandler inventory) {
        controls.add(indicator(prefix + ".active", "Altar active", Boolean.toString(active)));
        int pedestalCount = pedestals == null ? 0 : pedestals.size();
        controls.add(indicator(prefix + ".pedestals", "Altar pedestals",
                Integer.toString(pedestalCount)));
        Map<String, String> metadata = new LinkedHashMap<>();
        metadata.put("value", "");
        metadata.put("enabled", Boolean.toString(!active));
        controls.add(new ControlDescriptor(prefix + ".activate", "Activate altar",
                ControlKind.BUTTON, BUTTON_ACTIONS, !active, true, metadata));
        addSlots(controls, prefix, inventory);
    }

    private static void addEssences(List<ControlDescriptor> controls, String prefix,
                                    AwakeningAltarTileEntity altar) {
        List<ItemStack> essences = altar.getEssenceItems();
        if (essences == null) {
            return;
        }
        for (int index = 0; index < essences.size() && index < 16; index++) {
            ItemStack stack = essences.get(index);
            Map<String, String> metadata = new LinkedHashMap<>();
            metadata.put("value", stack.isEmpty() ? ""
                    : BuiltInRegistries.ITEM.getKey(stack.getItem()).toString());
            metadata.put("amount", Integer.toString(stack.getCount()));
            metadata.put("index", Integer.toString(index));
            controls.add(new ControlDescriptor(prefix + ".essence." + index,
                    "Essence " + index, ControlKind.INDICATOR, Set.of(), true, false, metadata));
        }
    }

    private static void addSlots(List<ControlDescriptor> controls, String prefix,
                                 BaseItemStackHandler inventory) {
        if (inventory == null) {
            return;
        }
        for (int index = 0; index < inventory.getSlots() && index < 32; index++) {
            ItemStack stack = inventory.getStackInSlot(index);
            Map<String, String> metadata = new LinkedHashMap<>();
            metadata.put("value", stack.isEmpty() ? ""
                    : BuiltInRegistries.ITEM.getKey(stack.getItem()).toString());
            metadata.put("amount", Integer.toString(stack.getCount()));
            metadata.put("index", Integer.toString(index));
            metadata.put("size", Integer.toString(inventory.getSlots()));
            controls.add(new ControlDescriptor(prefix + ".slot." + index, "Slot " + index,
                    ControlKind.INDICATOR, Set.of(), true, false, metadata));
        }
    }

    // ------------------------------------------------------------------ invoke

    private static ControlResult activateAltar(String prefix, boolean active, Runnable activate,
                                                BlockEntity blockEntity) {
        if (active) {
            return ControlResult.fail("ALREADY_ACTIVE", "Altar is already active");
        }
        activate.run();
        blockEntity.setChanged();
        Map<String, Object> data = new LinkedHashMap<>();
        data.put("control", prefix + ".activate");
        return ControlResult.ok("altar activation started", data);
    }

    private static ControlDescriptor indicator(String id, String label, String value) {
        Map<String, String> metadata = new LinkedHashMap<>();
        metadata.put("value", value);
        return new ControlDescriptor(id, label, ControlKind.INDICATOR, Set.of(), true, false,
                metadata);
    }
}
