package com.tandem.compat.immersivepetroleum.forge.mc1_20_1;

import com.tandem.api.ControlAction;
import com.tandem.api.ControlCodes;
import com.tandem.api.ControlDescriptor;
import com.tandem.api.ControlKind;
import com.tandem.api.ControlResult;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.Nameable;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraftforge.common.capabilities.ForgeCapabilities;
import net.minecraftforge.energy.IEnergyStorage;
import net.minecraftforge.fluids.FluidStack;
import net.minecraftforge.fluids.capability.IFluidHandler;
import net.minecraftforge.items.IItemHandler;
import net.minecraftforge.items.IItemHandlerModifiable;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;

/**
 * Capability-driven control surface shared by adapters whose target exposes no rich public
 * block-entity API but does expose Forge capabilities.
 *
 * <p>Only public Forge capability contracts are used: energy, fluid handler and item handler.
 * Item slots are writable through {@link IItemHandlerModifiable}. No NBT is written and no GUI
 * packet is forged.</p>
 */
final class CapabilityControls {
    private static final Set<ControlAction> SLOT_ACTIONS =
            Set.of(ControlAction.SET_VALUE, ControlAction.SUBMIT, ControlAction.CUSTOM,
                    ControlAction.CLICK);

    private CapabilityControls() {
    }

    static String namespace(BlockEntity be) {
        if (be == null || be.getType() == null) {
            return "";
        }
        ResourceLocation key = BuiltInRegistries.BLOCK_ENTITY_TYPE.getKey(be.getType());
        return key == null ? "" : key.getNamespace();
    }

    static List<ControlDescriptor> describe(String prefix, BlockEntity be) {
        List<ControlDescriptor> controls = new ArrayList<>();
        Map<String, String> status = new LinkedHashMap<>();
        status.put("value", blockId(be));
        status.put("block", blockId(be));
        status.put("block_entity", be.getClass().getSimpleName());
        if (be instanceof Nameable nameable && nameable.hasCustomName()
                && nameable.getCustomName() != null) {
            status.put("name", nameable.getCustomName().getString());
        }
        controls.add(new ControlDescriptor(prefix + "status", "Block status",
                ControlKind.INDICATOR, Set.of(), true, false, status));

        IEnergyStorage energy = energy(be);
        if (energy != null) {
            Map<String, String> metadata = new LinkedHashMap<>();
            metadata.put("value", energy.getEnergyStored() + " / " + energy.getMaxEnergyStored());
            metadata.put("stored", Integer.toString(energy.getEnergyStored()));
            metadata.put("capacity", Integer.toString(energy.getMaxEnergyStored()));
            metadata.put("unit", "FE");
            controls.add(new ControlDescriptor(prefix + "energy", "Energy buffer",
                    ControlKind.INDICATOR, Set.of(), true, false, metadata));
        }

        IFluidHandler fluids = fluids(be);
        if (fluids != null) {
            int tanks = fluids.getTanks();
            for (int i = 0; i < tanks; i++) {
                FluidStack fluid = fluids.getFluidInTank(i);
                Map<String, String> metadata = new LinkedHashMap<>();
                boolean empty = fluid == null || fluid.isEmpty();
                metadata.put("value", empty ? "empty"
                        : fluidName(fluid) + " " + fluid.getAmount() + " / "
                        + fluids.getTankCapacity(i));
                metadata.put("fluid", empty ? "" : fluidName(fluid));
                metadata.put("amount", Integer.toString(empty ? 0 : fluid.getAmount()));
                metadata.put("capacity", Integer.toString(fluids.getTankCapacity(i)));
                controls.add(new ControlDescriptor(prefix + "tank." + i, "Tank " + i,
                        ControlKind.INDICATOR, Set.of(), true, false, metadata));
            }
        }

        IItemHandler items = items(be);
        if (items != null) {
            int slots = items.getSlots();
            for (int i = 0; i < slots; i++) {
                ItemStack stack = items.getStackInSlot(i);
                Map<String, String> metadata = new LinkedHashMap<>();
                if (stack == null || stack.isEmpty()) {
                    metadata.put("value", "empty");
                } else {
                    String id = BuiltInRegistries.ITEM.getKey(stack.getItem()).toString();
                    metadata.put("value", id + " x" + stack.getCount());
                    metadata.put("item", id);
                    metadata.put("count", Integer.toString(stack.getCount()));
                }
                metadata.put("slot_limit", Integer.toString(items.getSlotLimit(i)));
                boolean writable = items instanceof IItemHandlerModifiable;
                controls.add(new ControlDescriptor(prefix + "slot." + i, "Slot " + i,
                        writable ? ControlKind.TEXT_FIELD : ControlKind.INDICATOR,
                        writable ? SLOT_ACTIONS : Set.of(), true, false, metadata));
            }
        }
        return List.copyOf(controls);
    }

    static ControlResult invoke(String prefix, BlockEntity be, String controlId,
                                ControlAction action, Map<String, Object> args) {
        if ((prefix + "status").equals(controlId) || (prefix + "energy").equals(controlId)) {
            return ControlResult.fail(ControlCodes.READ_ONLY,
                    "Indicator '" + controlId + "' is read-only");
        }
        if (controlId.startsWith(prefix + "tank.")) {
            return ControlResult.fail(ControlCodes.READ_ONLY,
                    "Fluid tanks are read-only; pipe fluids in or out instead");
        }
        if (controlId.startsWith(prefix + "slot.")) {
            return invokeSlot(prefix, be, controlId, action, args);
        }
        return ControlResult.fail(ControlCodes.UNSUPPORTED_CONTROL,
                "Unknown control '" + controlId + "'");
    }

    private static ControlResult invokeSlot(String prefix, BlockEntity be, String controlId,
                                            ControlAction action, Map<String, Object> args) {
        String suffix = controlId.substring((prefix + "slot.").length());
        int index;
        try {
            index = Integer.parseInt(suffix);
        } catch (NumberFormatException error) {
            return ControlResult.fail(ControlCodes.INVALID_ARGS,
                    "Bad slot index in '" + controlId + "'");
        }
        IItemHandler handler = items(be);
        if (!(handler instanceof IItemHandlerModifiable modifiable)) {
            return ControlResult.fail(ControlCodes.UNSUPPORTED_ACTION,
                    "This block does not expose a writable item handler");
        }
        if (index < 0 || index >= handler.getSlots()) {
            return ControlResult.fail(ControlCodes.OUT_OF_RANGE,
                    "Slot " + index + " is outside 0.." + (handler.getSlots() - 1));
        }

        ItemStack stack;
        String text = Values.text(args, "value", "item", "id", "text");
        if (action == ControlAction.CLICK || text == null || text.isBlank()
                || "empty".equalsIgnoreCase(text) || "air".equalsIgnoreCase(text)
                || "clear".equalsIgnoreCase(text) || "none".equalsIgnoreCase(text)) {
            stack = ItemStack.EMPTY;
        } else {
            ResourceLocation id = ResourceLocation.tryParse(text.trim());
            if (id == null || BuiltInRegistries.ITEM.getOptional(id).isEmpty()) {
                return ControlResult.fail(ControlCodes.INVALID_ARGS,
                        "Unknown item id '" + text + "'");
            }
            int count = Values.intValue(args, "count", "amount") == null ? 1
                    : Values.intValue(args, "count", "amount");
            int limit = Math.min(handler.getSlotLimit(index),
                    BuiltInRegistries.ITEM.getOptional(id).get().getMaxStackSize());
            count = Values.clamp(count, 1, Math.max(1, limit));
            stack = new ItemStack(BuiltInRegistries.ITEM.getOptional(id).get(), count);
        }
        modifiable.setStackInSlot(index, stack);
        touch(be);
        Map<String, Object> data = new LinkedHashMap<>();
        data.put("control", controlId);
        data.put("slot", index);
        data.put("value", stack.isEmpty() ? "empty"
                : BuiltInRegistries.ITEM.getKey(stack.getItem()) + " x" + stack.getCount());
        return ControlResult.ok("slot " + index + " set", data);
    }

    private static void touch(BlockEntity be) {
        be.setChanged();
        if (be.getLevel() != null) {
            BlockState state = be.getBlockState();
            BlockPos pos = be.getBlockPos();
            be.getLevel().sendBlockUpdated(pos, state, state, 3);
        }
    }

    static IEnergyStorage energy(BlockEntity be) {
        IEnergyStorage direct = be.getCapability(ForgeCapabilities.ENERGY).resolve().orElse(null);
        if (direct != null) {
            return direct;
        }
        for (net.minecraft.core.Direction side : net.minecraft.core.Direction.values()) {
            IEnergyStorage found = be.getCapability(ForgeCapabilities.ENERGY, side)
                    .resolve().orElse(null);
            if (found != null) {
                return found;
            }
        }
        return null;
    }

    static IFluidHandler fluids(BlockEntity be) {
        IFluidHandler direct = be.getCapability(ForgeCapabilities.FLUID_HANDLER)
                .resolve().orElse(null);
        if (direct != null) {
            return direct;
        }
        for (net.minecraft.core.Direction side : net.minecraft.core.Direction.values()) {
            IFluidHandler found = be.getCapability(ForgeCapabilities.FLUID_HANDLER, side)
                    .resolve().orElse(null);
            if (found != null) {
                return found;
            }
        }
        return null;
    }

    static IItemHandler items(BlockEntity be) {
        IItemHandler direct = be.getCapability(ForgeCapabilities.ITEM_HANDLER)
                .resolve().orElse(null);
        if (direct != null) {
            return direct;
        }
        for (net.minecraft.core.Direction side : net.minecraft.core.Direction.values()) {
            IItemHandler found = be.getCapability(ForgeCapabilities.ITEM_HANDLER, side)
                    .resolve().orElse(null);
            if (found != null) {
                return found;
            }
        }
        return null;
    }

    private static String blockId(BlockEntity be) {
        ResourceLocation key = BuiltInRegistries.BLOCK_ENTITY_TYPE.getKey(be.getType());
        return key == null ? "unknown" : key.toString();
    }

    private static String fluidName(FluidStack fluid) {
        Component name = fluid.getDisplayName();
        return name == null ? fluid.getFluid().toString() : name.getString();
    }
}