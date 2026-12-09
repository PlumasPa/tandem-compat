package com.tandem.compat.mekanism.fabric.mc1_21_1;

import com.tandem.api.MachineContext;
import net.fabricmc.fabric.api.transfer.v1.fluid.FluidStorage;
import net.fabricmc.fabric.api.transfer.v1.fluid.FluidVariant;
import net.fabricmc.fabric.api.transfer.v1.item.ItemStorage;
import net.fabricmc.fabric.api.transfer.v1.item.ItemVariant;
import net.fabricmc.fabric.api.transfer.v1.storage.Storage;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.entity.BlockEntity;

import java.util.Optional;

/**
 * Fabric capability bridge for Tandem machine contexts.
 *
 * <p>Always use the Fabric Transfer API ({@link ItemStorage#SIDED} and
 * {@link FluidStorage#SIDED}). Do not cast to NeoForge capability interfaces or emulate them: a
 * Fabric machine may expose only Transfer API storages, and wrapping them as NeoForge handlers
 * would be incorrect.</p>
 *
 * <p>These helpers are the only supported capability entry points for adapters. They return empty
 * when the context has no block entity or the block exposes no storage on that side.</p>
 */
final class FabricTransferSupport {
    private FabricTransferSupport() {
    }

    static boolean itemLookupAvailable() {
        return ItemStorage.SIDED != null;
    }

    static boolean fluidLookupAvailable() {
        return FluidStorage.SIDED != null;
    }

    /** Item storage for the context block, or empty when none is exposed. */
    static Optional<Storage<ItemVariant>> itemStorage(MachineContext context, Direction side) {
        BlockEntity blockEntity = blockEntity(context);
        if (blockEntity == null) {
            return Optional.empty();
        }
        Level level = level(context, blockEntity);
        if (level == null) {
            return Optional.empty();
        }
        BlockPos pos = blockEntity.getBlockPos();
        return Optional.ofNullable(ItemStorage.SIDED.find(level, pos, side));
    }

    /** Fluid storage for the context block, or empty when none is exposed. */
    static Optional<Storage<FluidVariant>> fluidStorage(MachineContext context, Direction side) {
        BlockEntity blockEntity = blockEntity(context);
        if (blockEntity == null) {
            return Optional.empty();
        }
        Level level = level(context, blockEntity);
        if (level == null) {
            return Optional.empty();
        }
        BlockPos pos = blockEntity.getBlockPos();
        return Optional.ofNullable(FluidStorage.SIDED.find(level, pos, side));
    }

    private static BlockEntity blockEntity(MachineContext context) {
        return context == null ? null : context.blockEntity(BlockEntity.class);
    }

    private static Level level(MachineContext context, BlockEntity blockEntity) {
        Level level = blockEntity.getLevel();
        return level != null ? level : context.level(Level.class);
    }
}
