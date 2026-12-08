package com.tandem.compat.mysticalautomation.neoforge.mc1_21_1;

import com.blakebr0.mysticalautomation.block.CrafterBlock;
import com.blakebr0.mysticalautomation.block.InfuserBlock;
import com.blakebr0.mysticalautomation.tileentity.AwakeningAltarnatorTileEntity;
import com.blakebr0.mysticalautomation.tileentity.CrafterTileEntity;
import com.blakebr0.mysticalautomation.tileentity.EnchanternatorTileEntity;
import com.blakebr0.mysticalautomation.tileentity.FarmerTileEntity;
import com.blakebr0.mysticalautomation.tileentity.FertilizerTileEntity;
import com.blakebr0.mysticalautomation.tileentity.InfuserTileEntity;
import com.blakebr0.mysticalautomation.tileentity.InfusionAltarnatorTileEntity;
import com.tandem.api.ControlAction;
import com.tandem.api.ControlDescriptor;
import com.tandem.api.ControlKind;
import com.tandem.api.ControlResult;
import com.tandem.api.MachineContext;
import com.tandem.api.MachineControlProvider;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.neoforged.neoforge.capabilities.Capabilities;
import net.neoforged.neoforge.energy.IEnergyStorage;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;

/**
 * Tandem controls for Mystical Automation 1.0.x on NeoForge 1.21.1.
 *
 * <p>Public methods only: {@code InfuserTileEntity#setSelectedIndex(int)} (0..15),
 * {@code EnchanternatorTileEntity#setSelectedLevel(int)} (0..5), the machine's NeoForge
 * energy capability, the active recipe class, and the public RUNNING block-state properties.</p>
 */
final class MysticalAutomationControlProvider implements MachineControlProvider {
    private static final String PREFIX = "mysticalautomation.";
    private static final String INFUSER_INDEX = PREFIX + "infuser.selected_index";
    private static final String ENCHANTER_LEVEL = PREFIX + "enchanternator.selected_level";
    private static final String ENERGY = PREFIX + "energy";
    private static final String RUNNING = PREFIX + "running";
    private static final String RECIPE = PREFIX + "active_recipe";

    private static final Set<ControlAction> VALUE_ACTIONS =
            Set.of(ControlAction.SET_VALUE, ControlAction.SUBMIT, ControlAction.SELECT,
                    ControlAction.INCREMENT, ControlAction.DECREMENT);

    private final String providerId;
    private final String targetModId;
    private final String adapterVersion;
    private final String compiledApiVersion;

    MysticalAutomationControlProvider(String providerId, String targetModId,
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
        return blockEntity instanceof InfuserTileEntity
                || blockEntity instanceof EnchanternatorTileEntity
                || blockEntity instanceof CrafterTileEntity
                || blockEntity instanceof FarmerTileEntity
                || blockEntity instanceof FertilizerTileEntity
                || blockEntity instanceof InfusionAltarnatorTileEntity
                || blockEntity instanceof AwakeningAltarnatorTileEntity;
    }

    @Override
    public List<ControlDescriptor> describe(MachineContext context) {
        BlockEntity blockEntity = context.blockEntity(BlockEntity.class);
        ServerLevel level = context.level(ServerLevel.class);
        if (blockEntity == null || level == null) {
            return List.of();
        }
        BlockPos pos = new BlockPos(context.x(), context.y(), context.z());
        BlockState state = level.getBlockState(pos);
        List<ControlDescriptor> controls = new ArrayList<>();

        IEnergyStorage energy = level.getCapability(Capabilities.EnergyStorage.BLOCK, pos, null);
        Map<String, String> energyMetadata = new LinkedHashMap<>();
        energyMetadata.put("stored", Integer.toString(energy == null ? 0 : energy.getEnergyStored()));
        energyMetadata.put("capacity", Integer.toString(energy == null ? 0 : energy.getMaxEnergyStored()));
        controls.add(new ControlDescriptor(ENERGY, "Energy buffer", ControlKind.INDICATOR,
                Set.of(), energy != null, false, energyMetadata));

        Map<String, String> running = new LinkedHashMap<>();
        running.put("value", Boolean.toString(running(state)));
        running.put("readonly", "true");
        controls.add(new ControlDescriptor(RUNNING, "Running", ControlKind.INDICATOR,
                Set.of(), true, false, running));

        if (blockEntity instanceof InfuserTileEntity infuser) {
            Map<String, String> metadata = new LinkedHashMap<>();
            metadata.put("value", Integer.toString(infuser.getSelectedIndex()));
            metadata.put("min", "0");
            metadata.put("max", "15");
            metadata.put("scope", "infuser_slot");
            controls.add(new ControlDescriptor(INFUSER_INDEX, "Infuser input slot",
                    ControlKind.SLIDER, VALUE_ACTIONS, true, false, metadata));
        }
        if (blockEntity instanceof EnchanternatorTileEntity enchanternator) {
            Map<String, String> metadata = new LinkedHashMap<>();
            metadata.put("value", Integer.toString(enchanternator.getSelectedLevel()));
            metadata.put("min", "0");
            metadata.put("max", "5");
            metadata.put("scope", "enchant_level");
            controls.add(new ControlDescriptor(ENCHANTER_LEVEL, "Enchantment level",
                    ControlKind.SLIDER, VALUE_ACTIONS, true, false, metadata));
        }
        Map<String, String> recipe = new LinkedHashMap<>();
        recipe.put("value", recipeName(blockEntity));
        recipe.put("readonly", "true");
        controls.add(new ControlDescriptor(RECIPE, "Active recipe", ControlKind.INDICATOR,
                Set.of(), true, false, recipe));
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
            return ControlResult.fail("MYSTICALAUTOMATION_NO_BLOCK_ENTITY",
                    "Block position has no Mystical Automation block entity");
        }

        try {
            if (INFUSER_INDEX.equals(controlId) && blockEntity instanceof InfuserTileEntity infuser) {
                Integer index = intArg(args, "value", "index", "slot");
                if (index == null || index < 0 || index > 15) {
                    return ControlResult.fail("BAD_VALUE", "Infuser slot must be 0..15");
                }
                infuser.setSelectedIndex(index);
                infuser.setChanged();
                return ControlResult.ok("infuser slot -> " + index,
                        Map.of("value", infuser.getSelectedIndex()));
            }
            if (ENCHANTER_LEVEL.equals(controlId)
                    && blockEntity instanceof EnchanternatorTileEntity enchanternator) {
                Integer value = intArg(args, "value", "level");
                if (value == null || value < 0 || value > 5) {
                    return ControlResult.fail("BAD_VALUE", "Enchantment level must be 0..5");
                }
                enchanternator.setSelectedLevel(value);
                enchanternator.setChanged();
                return ControlResult.ok("enchantment level -> " + value,
                        Map.of("value", enchanternator.getSelectedLevel()));
            }
        } catch (RuntimeException error) {
            return ControlResult.fail("MYSTICALAUTOMATION_ERROR",
                    error.getClass().getSimpleName()
                            + (error.getMessage() == null ? "" : ": " + error.getMessage()));
        }
        return ControlResult.fail("UNKNOWN_CONTROL",
                "Unknown Mystical Automation control '" + controlId + "'");
    }

    private static boolean running(BlockState state) {
        if (state.hasProperty(InfuserBlock.RUNNING)) {
            return state.getValue(InfuserBlock.RUNNING);
        }
        if (state.hasProperty(CrafterBlock.RUNNING)) {
            return state.getValue(CrafterBlock.RUNNING);
        }
        return false;
    }

    private static String recipeName(BlockEntity blockEntity) {
        Object recipe = null;
        if (blockEntity instanceof CrafterTileEntity crafter) {
            recipe = crafter.getActiveRecipe();
        } else if (blockEntity instanceof InfusionAltarnatorTileEntity altarnator) {
            recipe = altarnator.getActiveRecipe();
        } else if (blockEntity instanceof AwakeningAltarnatorTileEntity altarnator) {
            recipe = altarnator.getActiveRecipe();
        } else if (blockEntity instanceof EnchanternatorTileEntity enchanternator) {
            recipe = enchanternator.getActiveRecipe();
        }
        return recipe == null ? "none" : recipe.getClass().getSimpleName();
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
}
