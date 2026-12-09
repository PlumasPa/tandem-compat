package com.tandem.compat.immersiveengineering.forge.mc1_20_1;

import blusunrize.immersiveengineering.api.IETags;
import blusunrize.immersiveengineering.api.multiblocks.blocks.component.RedstoneControl;
import blusunrize.immersiveengineering.api.multiblocks.blocks.env.IMultiblockBEHelper;
import blusunrize.immersiveengineering.api.multiblocks.blocks.env.IMultiblockContext;
import blusunrize.immersiveengineering.api.multiblocks.blocks.logic.IMultiblockBE;
import blusunrize.immersiveengineering.api.multiblocks.blocks.registry.MultiblockBlockEntityDummy;
import blusunrize.immersiveengineering.api.multiblocks.blocks.registry.MultiblockBlockEntityMaster;
import blusunrize.immersiveengineering.common.blocks.IEBlockInterfaces.IProcessBE;
import blusunrize.immersiveengineering.common.blocks.multiblocks.blockimpl.ComponentInstance;
import blusunrize.immersiveengineering.common.blocks.multiblocks.blockimpl.MultiblockBEHelperMaster;
import com.tandem.api.ControlAction;
import com.tandem.api.ControlDescriptor;
import com.tandem.api.ControlKind;
import com.tandem.api.ControlMetadata;
import com.tandem.api.ControlResult;
import com.tandem.api.MachineContext;
import com.tandem.api.MachineControlProvider;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.common.capabilities.ForgeCapabilities;
import net.minecraftforge.energy.IEnergyStorage;
import net.minecraftforge.fluids.capability.IFluidHandler;
import net.minecraftforge.items.IItemHandler;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;

/**
 * Tandem controls for Immersive Engineering 12.4.x (Forge 1.20.1).
 *
 * <p>IE machines intentionally do not expose a Mekanism-style arbitrary per-side IO map. This
 * adapter therefore exposes the machine state the public API actually has:</p>
 * <ul>
 *   <li>multiblock formation and structure id;</li>
 *   <li>the public {@link RedstoneControl} component (effective enabled state and a screwdriver
 *       toggle);</li>
 *   <li>single-block {@link IProcessBE} progress;</li>
 *   <li>NeoForge capability ports (item/fluid/energy) per absolute side and the totals behind
 *       them.</li>
 * </ul>
 *
 * <p>The redstone toggle invokes the same component click handler as the in-world screwdriver
 * interaction. It does not forge a GUI packet and never writes NBT. The AI player must hold an
 * item in {@link IETags#screwdrivers}; otherwise the adapter returns {@code REQUIRES_TOOL} and
 * leaves the machine untouched.</p>
 */
final class ImmersiveEngineeringControlProvider implements MachineControlProvider {
    private static final String PREFIX = "immersiveengineering.";
    private static final String REDSTONE_ENABLED = PREFIX + "redstone.enabled";
    private static final String REDSTONE_TOGGLE = PREFIX + "redstone.toggle";
    private static final String MULTIBLOCK = PREFIX + "multiblock";
    private static final String PROCESS_PREFIX = PREFIX + "process.";

    private static final Set<ControlAction> BUTTON_ACTIONS =
            Set.of(ControlAction.CLICK, ControlAction.SET_VALUE, ControlAction.CUSTOM);

    private final String providerId;
    private final String targetModId;
    private final String adapterVersion;
    private final String compiledApiVersion;

    ImmersiveEngineeringControlProvider(String providerId, String targetModId,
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
        return blockEntity instanceof IMultiblockBE<?> || blockEntity instanceof IProcessBE;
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
            addMultiblockControls(controls, blockEntity);
            addProcessControls(controls, blockEntity);
            addPortControls(controls, context, blockEntity);
        } catch (RuntimeException ignored) {
            // One broken multiblock/process must not hide the remaining controls.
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
            return ControlResult.fail("IE_NO_BLOCK_ENTITY",
                    "Block entity is not an Immersive Engineering machine");
        }
        try {
            if (REDSTONE_TOGGLE.equals(controlId)) {
                return invokeRedstoneToggle(context, blockEntity);
            }
            if (REDSTONE_ENABLED.equals(controlId) || MULTIBLOCK.equals(controlId)
                    || controlId.startsWith(PROCESS_PREFIX)
                    || controlId.startsWith(PREFIX + "port.")
                    || controlId.startsWith(PREFIX + "items")
                    || controlId.startsWith(PREFIX + "fluids")
                    || controlId.startsWith(PREFIX + "energy")) {
                return ControlResult.fail("READ_ONLY", "This IE control is read-only");
            }
        } catch (RuntimeException error) {
            return ControlResult.fail("IE_ERROR", describeError(error));
        }
        return ControlResult.fail("UNKNOWN_CONTROL",
                "Unknown Immersive Engineering control '" + controlId + "'");
    }

    // ------------------------------------------------------------------ multiblock / redstone

    private static void addMultiblockControls(List<ControlDescriptor> controls,
                                              BlockEntity blockEntity) {
        if (!(blockEntity instanceof IMultiblockBE<?> multiblock)) {
            return;
        }
        IMultiblockBEHelper<?> helper = multiblock.getHelper();
        if (helper == null) {
            return;
        }
        String role = helper instanceof MultiblockBlockEntityMaster<?> ? "master"
                : helper instanceof MultiblockBlockEntityDummy<?> ? "dummy" : "part";
        Map<String, String> metadata = new LinkedHashMap<>();
        metadata.put(ControlMetadata.VALUE, role);
        metadata.put("structure", helper.getMultiblock().id().toString());
        metadata.put("position_in_mb", helper.getPositionInMB().toShortString());
        controls.add(new ControlDescriptor(MULTIBLOCK, "Multiblock state",
                ControlKind.INDICATOR, Set.of(ControlAction.CLICK), true, false, metadata));

        if (!(helper instanceof MultiblockBEHelperMaster<?> master)) {
            return;
        }
        ComponentInstance<?> redstone = findRedstone(master);
        if (redstone == null) {
            return;
        }
        Object state = redstone.state();
        if (!(state instanceof RedstoneControl.RSState rsState)) {
            return;
        }
        IMultiblockContext<?> context = redstone.wrappedContext();
        Map<String, String> enabledMetadata = new LinkedHashMap<>();
        enabledMetadata.put(ControlMetadata.VALUE, Boolean.toString(rsState.isEnabled(context)));
        enabledMetadata.put(ControlMetadata.OPTIONS, "true,false");
        controls.add(new ControlDescriptor(REDSTONE_ENABLED, "Redstone control enabled",
                ControlKind.INDICATOR, Set.of(), true, false, enabledMetadata));

        Map<String, String> toggleMetadata = new LinkedHashMap<>();
        toggleMetadata.put(ControlMetadata.VALUE, "toggle");
        toggleMetadata.put("requires_tool", "immersiveengineering:screwdriver");
        toggleMetadata.put("effect", "invert redstone control");
        controls.add(new ControlDescriptor(REDSTONE_TOGGLE, "Toggle redstone control",
                ControlKind.BUTTON, BUTTON_ACTIONS, true, false, toggleMetadata));
    }

    private static ComponentInstance<?> findRedstone(MultiblockBEHelperMaster<?> master) {
        for (ComponentInstance<?> instance : master.getComponentInstances()) {
            if (instance != null && instance.component() instanceof RedstoneControl<?>) {
                return instance;
            }
        }
        return null;
    }

    private ControlResult invokeRedstoneToggle(MachineContext context, BlockEntity blockEntity) {
        if (!(blockEntity instanceof IMultiblockBE<?> multiblock)) {
            return ControlResult.fail("IE_NOT_MULTIBLOCK",
                    "This block is not an Immersive Engineering multiblock");
        }
        IMultiblockBEHelper<?> helper = multiblock.getHelper();
        if (!(helper instanceof MultiblockBEHelperMaster<?> master)) {
            return ControlResult.fail("IE_NOT_MASTER",
                    "Redstone control can only be toggled on the multiblock master");
        }
        ComponentInstance<?> redstone = findRedstone(master);
        if (redstone == null) {
            return ControlResult.fail("IE_NO_REDSTONE",
                    "This multiblock has no redstone control component");
        }
        ServerLevel level = context.level(ServerLevel.class);
        ServerPlayer player = ServerGuard.actor(context, level);
        if (player == null) {
            return ControlResult.fail("NO_ACTOR", "AI player is not online");
        }
        ItemStack held = player.getItemInHand(InteractionHand.MAIN_HAND);
        if (held.isEmpty() || !held.is(IETags.screwdrivers)) {
            return ControlResult.fail("REQUIRES_TOOL",
                    "Hold an Immersive Engineering screwdriver to toggle redstone control");
        }
        BlockPos pos = new BlockPos(context.x(), context.y(), context.z());
        BlockHitResult hit = new BlockHitResult(Vec3.atCenterOf(pos), Direction.UP, pos, false);
        Object result = redstone.click(pos, player, InteractionHand.MAIN_HAND, hit, false);
        if (result == null) {
            return ControlResult.fail("IE_TOGGLE_FAILED",
                    "Immersive Engineering did not accept the redstone toggle");
        }
        blockEntity.setChanged();
        Object state = redstone.state();
        boolean enabled = state instanceof RedstoneControl.RSState rsState
                && rsState.isEnabled(redstone.wrappedContext());
        Map<String, Object> data = new LinkedHashMap<>();
        data.put("control", REDSTONE_TOGGLE);
        data.put("enabled", enabled);
        return ControlResult.ok("redstone control toggled (enabled=" + enabled + ")", data);
    }

    // ------------------------------------------------------------------ process

    private static void addProcessControls(List<ControlDescriptor> controls,
                                           BlockEntity blockEntity) {
        if (!(blockEntity instanceof IProcessBE process)) {
            return;
        }
        int[] steps = process.getCurrentProcessesStep();
        int[] max = process.getCurrentProcessesMax();
        if (steps == null || max == null) {
            return;
        }
        int count = Math.min(steps.length, max.length);
        for (int i = 0; i < count; i++) {
            if (max[i] <= 0) {
                continue;
            }
            Map<String, String> metadata = new LinkedHashMap<>();
            metadata.put(ControlMetadata.VALUE, Integer.toString(steps[i]));
            metadata.put("step", Integer.toString(steps[i]));
            metadata.put("max", Integer.toString(max[i]));
            metadata.put(ControlMetadata.UNIT, "ticks");
            controls.add(new ControlDescriptor(PROCESS_PREFIX + i, "Process " + i,
                    ControlKind.INDICATOR, Set.of(), true, false, metadata));
        }
    }

    // ------------------------------------------------------------------ capability ports

    private static void addPortControls(List<ControlDescriptor> controls, MachineContext context,
                                        BlockEntity blockEntity) {
        ServerLevel level = context.level(ServerLevel.class);
        if (level == null) {
            return;
        }
        BlockPos pos = new BlockPos(context.x(), context.y(), context.z());
        IItemHandler items = null;
        IFluidHandler fluids = null;
        IEnergyStorage energy = null;
        for (Direction side : Direction.values()) {
            IItemHandler itemHandler = blockEntity.getCapability(ForgeCapabilities.ITEM_HANDLER, side).orElse(null);
            IFluidHandler fluidHandler = blockEntity.getCapability(ForgeCapabilities.FLUID_HANDLER, side).orElse(null);
            IEnergyStorage energyHandler = blockEntity.getCapability(ForgeCapabilities.ENERGY,
                    side).orElse(null);
            controls.add(port(PREFIX + "port." + side.getName() + ".item", side, "item",
                    itemHandler != null));
            controls.add(port(PREFIX + "port." + side.getName() + ".fluid", side, "fluid",
                    fluidHandler != null));
            controls.add(port(PREFIX + "port." + side.getName() + ".energy", side, "energy",
                    energyHandler != null));
            if (items == null) {
                items = itemHandler;
            }
            if (fluids == null) {
                fluids = fluidHandler;
            }
            if (energy == null) {
                energy = energyHandler;
            }
        }
        if (items != null) {
            int filled = 0;
            for (int i = 0; i < items.getSlots(); i++) {
                if (!items.getStackInSlot(i).isEmpty()) {
                    filled++;
                }
            }
            Map<String, String> metadata = new LinkedHashMap<>();
            metadata.put(ControlMetadata.VALUE, Integer.toString(filled));
            metadata.put("slots", Integer.toString(items.getSlots()));
            metadata.put(ControlMetadata.UNIT, "slots");
            controls.add(new ControlDescriptor(PREFIX + "items", "Filled item slots",
                    ControlKind.INDICATOR, Set.of(), true, false, metadata));
        }
        if (fluids != null) {
            long amount = 0L;
            long capacity = 0L;
            for (int i = 0; i < fluids.getTanks(); i++) {
                amount += fluids.getFluidInTank(i).getAmount();
                capacity += fluids.getTankCapacity(i);
            }
            Map<String, String> metadata = new LinkedHashMap<>();
            metadata.put(ControlMetadata.VALUE, Long.toString(amount));
            metadata.put("capacity", Long.toString(capacity));
            metadata.put(ControlMetadata.UNIT, "mB");
            controls.add(new ControlDescriptor(PREFIX + "fluids", "Stored fluid",
                    ControlKind.INDICATOR, Set.of(), true, false, metadata));
        }
        if (energy != null) {
            controls.add(indicator(PREFIX + "energy", "Energy stored",
                    Integer.toString(energy.getEnergyStored()), "FE"));
            controls.add(indicator(PREFIX + "energy_capacity", "Energy capacity",
                    Integer.toString(energy.getMaxEnergyStored()), "FE"));
        }
    }

    private static ControlDescriptor port(String id, Direction side, String type, boolean present) {
        Map<String, String> metadata = new LinkedHashMap<>();
        metadata.put(ControlMetadata.VALUE, Boolean.toString(present));
        metadata.put(ControlMetadata.SIDE, side.getName());
        metadata.put("type", type);
        metadata.put(ControlMetadata.OPTIONS, "true,false");
        return new ControlDescriptor(id, "Port " + side.getName() + " (" + type + ")",
                ControlKind.INDICATOR, Set.of(), true, false, metadata);
    }

    private static ControlDescriptor indicator(String id, String label, String value,
                                                String unit) {
        Map<String, String> metadata = new LinkedHashMap<>();
        metadata.put(ControlMetadata.VALUE, value);
        metadata.put(ControlMetadata.UNIT, unit);
        return new ControlDescriptor(id, label, ControlKind.INDICATOR, Set.of(), true, false,
                metadata);
    }

    private static String describeError(RuntimeException error) {
        return error.getClass().getSimpleName()
                + (error.getMessage() == null ? "" : ": " + error.getMessage());
    }
}

