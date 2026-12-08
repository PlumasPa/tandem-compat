package com.tandem.compat.mysticalagriculture.neoforge.mc1_21_1;

import com.blakebr0.cucumber.energy.BaseEnergyStorage;
import com.blakebr0.cucumber.inventory.BaseItemStackHandler;
import com.blakebr0.cucumber.tileentity.BaseInventoryTileEntity;
import com.blakebr0.mysticalagriculture.api.machine.IUpgradeableMachine;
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
import net.minecraft.core.NonNullList;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.entity.BlockEntity;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;

/**
 * Tandem controls for Mystical Agriculture (8.x, NeoForge 1.21.1).
 *
 * <p>Cucumber's {@link BaseInventoryTileEntity} exposes its {@link BaseItemStackHandler} and
 * {@link BaseEnergyStorage}, and Mystical Agriculture's processing tiles add public progress,
 * fuel and energy getters. Altars expose their activation state and pedestal positions. The
 * adapter is read-only except for explicitly starting an idle infusion or awakening altar through
 * the public {@code activate()} method.</p>
 *
 * <p>Controls:</p>
 * <ul>
 *   <li>{@code mysticalagriculture.<machine>.progress|operation_time|fuel_left|fuel_value|
 *       fuel_usage|energy} &mdash; live machine state;</li>
 *   <li>{@code mysticalagriculture.<machine>.slot.<n>} and {@code .upgrade.<n>} &mdash; read-only
 *       inventory and installed upgrades;</li>
 *   <li>{@code mysticalagriculture.infusion.*} / {@code .awakening.*} &mdash; altar state,
 *       pedestal count, essences and an {@code activate} button.</li>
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
                addFuelMachine(controls, PREFIX + "reprocessor", machine, machine);
            } else if (blockEntity instanceof EssenceFurnaceTileEntity machine) {
                addFuelMachine(controls, PREFIX + "essencefurnace", machine, machine);
            } else if (blockEntity instanceof HarvesterTileEntity machine) {
                addFuelMachine(controls, PREFIX + "harvester", machine, machine);
            } else if (blockEntity instanceof SoulExtractorTileEntity machine) {
                addFuelMachine(controls, PREFIX + "soulextractor", machine, machine);
            } else if (blockEntity instanceof InfusionAltarTileEntity altar) {
                addAltar(controls, PREFIX + "infusion", altar.isActive(),
                        altar.getPedestalPositions(), altar.getInventory());
            } else if (blockEntity instanceof AwakeningAltarTileEntity altar) {
                addAltar(controls, PREFIX + "awakening", altar.isActive(),
                        altar.getPedestalPositions(), altar.getInventory());
                addEssences(controls, PREFIX + "awakening", altar.getEssenceItems());
            } else if (blockEntity instanceof EnchanterTileEntity enchanter) {
                addInventory(controls, PREFIX + "enchanter", enchanter.getInventory());
            } else if (blockEntity instanceof TinkeringTableTileEntity table) {
                addInventory(controls, PREFIX + "tinkeringtable", table.getInventory());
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
                return activate(controlId, altar.isActive(), altar::activate, blockEntity);
            }
            if ((PREFIX + "awakening.activate").equals(controlId)
                    && blockEntity instanceof AwakeningAltarTileEntity altar) {
                return activate(controlId, altar.isActive(), altar::activate, blockEntity);
            }
            if (controlId.startsWith(PREFIX)) {
                return ControlResult.fail("READ_ONLY",
                        "Mystical Agriculture machine state is read-only; use the normal "
                                + "container slots to move items");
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

    private static void addFuelMachine(List<ControlDescriptor> controls, String prefix,
                                       BaseInventoryTileEntity machine,
                                       Object typedMachine) {
        int progress;
        int operationTime;
        int fuelLeft;
        int fuelValue;
        int fuelUsage;
        BaseEnergyStorage energy;
        if (typedMachine instanceof ReprocessorTileEntity r) {
            progress = r.getProgress();
            operationTime = r.getOperationTime();
            fuelLeft = r.getFuelLeft();
            fuelValue = r.getFuelItemValue();
            fuelUsage = r.getFuelUsage();
            energy = r.getEnergy();
        } else if (typedMachine instanceof EssenceFurnaceTileEntity f) {
            progress = f.getProgress();
            operationTime = f.getOperationTime();
            fuelLeft = f.getFuelLeft();
            fuelValue = f.getFuelItemValue();
            fuelUsage = f.getFuelUsage();
            energy = f.getEnergy();
        } else if (typedMachine instanceof HarvesterTileEntity h) {
            progress = h.getProgress();
            operationTime = h.getOperationTime();
            fuelLeft = h.getFuelLeft();
            fuelValue = h.getFuelItemValue();
            fuelUsage = h.getFuelUsage();
            energy = h.getEnergy();
        } else if (typedMachine instanceof SoulExtractorTileEntity s) {
            progress = s.getProgress();
            operationTime = s.getOperationTime();
            fuelLeft = s.getFuelLeft();
            fuelValue = s.getFuelItemValue();
            fuelUsage = s.getFuelUsage();
            energy = s.getEnergy();
        } else {
            return;
        }
        controls.add(indicator(prefix + ".progress", "Progress", Integer.toString(progress)));
        controls.add(indicator(prefix + ".operation_time", "Operation time",
                Integer.toString(operationTime)));
        controls.add(indicator(prefix + ".fuel_left", "Fuel left", Integer.toString(fuelLeft)));
        controls.add(indicator(prefix + ".fuel_value", "Fuel item value",
                Integer.toString(fuelValue)));
        controls.add(indicator(prefix + ".fuel_usage", "Fuel usage",
                Integer.toString(fuelUsage)));
        if (energy != null) {
            controls.add(indicator(prefix + ".energy", "Energy",
                    energy.getEnergyStored() + "/" + energy.getMaxEnergyStored()));
        }
        addInventory(controls, prefix, machine.getInventory());
        if (typedMachine instanceof IUpgradeableMachine upgradeable) {
            addUpgrades(controls, prefix, upgradeable.getUpgradeInventory());
        }
    }

    private static void addInventory(List<ControlDescriptor> controls, String prefix,
                                     BaseItemStackHandler inventory) {
        if (inventory == null) {
            return;
        }
        int slots = inventory.getSlots();
        for (int index = 0; index < slots; index++) {
            controls.add(slot(prefix + ".slot." + index, "Slot " + index,
                    inventory.getStackInSlot(index), index, slots));
        }
    }

    private static void addUpgrades(List<ControlDescriptor> controls, String prefix,
                                    MachineUpgradeItemStackHandler upgrades) {
        if (upgrades == null) {
            return;
        }
        int slots = upgrades.getSlots();
        for (int index = 0; index < slots; index++) {
            controls.add(slot(prefix + ".upgrade." + index, "Upgrade " + index,
                    upgrades.getStackInSlot(index), index, slots));
        }
    }

    private static void addAltar(List<ControlDescriptor> controls, String prefix, boolean active,
                                 List<?> pedestals, BaseItemStackHandler inventory) {
        Map<String, String> activeMetadata = new LinkedHashMap<>();
        activeMetadata.put("value", Boolean.toString(active));
        activeMetadata.put("options", "true,false");
        controls.add(new ControlDescriptor(prefix + ".active", "Altar active",
                ControlKind.INDICATOR, Set.of(), true, false, activeMetadata));
        controls.add(indicator(prefix + ".pedestals", "Pedestal count",
                Integer.toString(pedestals == null ? 0 : pedestals.size())));

        Map<String, String> activate = new LinkedHashMap<>();
        activate.put("value", "");
        activate.put("action", "activate");
        controls.add(new ControlDescriptor(prefix + ".activate", "Activate altar",
                ControlKind.BUTTON, BUTTON_ACTIONS, !active, true, activate));

        addInventory(controls, prefix, inventory);
    }

    private static void addEssences(List<ControlDescriptor> controls, String prefix,
                                    NonNullList<ItemStack> essences) {
        if (essences == null) {
            return;
        }
        for (int index = 0; index < essences.size(); index++) {
            controls.add(slot(prefix + ".essence." + index, "Essence " + index,
                    essences.get(index), index, essences.size()));
        }
    }

    private static ControlDescriptor slot(String id, String label, ItemStack stack, int index,
                                          int size) {
        Map<String, String> metadata = new LinkedHashMap<>();
        metadata.put("value", stack == null || stack.isEmpty() ? ""
                : BuiltInRegistries.ITEM.getKey(stack.getItem()).toString());
        metadata.put("amount", Integer.toString(stack == null ? 0 : stack.getCount()));
        metadata.put("index", Integer.toString(index));
        metadata.put("size", Integer.toString(size));
        return new ControlDescriptor(id, label, ControlKind.INDICATOR, Set.of(), true, false,
                metadata);
    }

    // ------------------------------------------------------------------ invoke

    private static ControlResult activate(String controlId, boolean active, Runnable activate,
                                          BlockEntity blockEntity) {
        if (active) {
            return ControlResult.fail("ALREADY_ACTIVE", "The altar is already active");
        }
        activate.run();
        blockEntity.setChanged();
        Map<String, Object> data = new LinkedHashMap<>();
        data.put("control", controlId);
        data.put("value", "active");
        return ControlResult.ok("altar activated", data);
    }

    private static ControlDescriptor indicator(String id, String label, String value) {
        Map<String, String> metadata = new LinkedHashMap<>();
        metadata.put("value", value == null ? "" : value);
        return new ControlDescriptor(id, label, ControlKind.INDICATOR, Set.of(), true, false,
                metadata);
    }
}
