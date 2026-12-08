package com.tandem.compat.projecte.neoforge.mc1_21_1;

import com.tandem.api.ControlResult;
import com.tandem.api.MachineContext;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.inventory.AbstractContainerMenu;

/**
 * Server-side preconditions shared by every control invocation.
 *
 * <p>Tandem core already checks its own actor permissions before routing a control here. This
 * guard adds the adapter-local checks the API contract requires: the call must be on the server
 * thread, the actor must still exist as a live non-spectator player in the same dimension, the
 * block must be loaded and within interaction reach, and the AI's live menu must still be the one
 * described by {@link MachineContext}. Any failure is returned as a {@link ControlResult}; the
 * caller never mutates block state before this guard passes.</p>
 */
final class ServerGuard {
    /**
     * Eight blocks is more generous than vanilla block reach but still prevents remote edits.
     * A Tandem player may be a little further away than a vanilla player while the menu stays open.
     */
    private static final double MAX_DISTANCE_SQR = 8.0D * 8.0D;

    private ServerGuard() {
    }

    /** Returns {@code null} when the actor may act, otherwise a failure result. */
    static ControlResult verify(MachineContext context) {
        if (context == null) {
            return ControlResult.fail("NO_CONTEXT", "No machine context was supplied");
        }
        ServerLevel level = context.level(ServerLevel.class);
        if (level == null) {
            return ControlResult.fail("NO_LEVEL", "Machine context has no server level");
        }
        if (!level.getServer().isSameThread()) {
            return ControlResult.fail("NOT_SERVER_THREAD",
                    "Machine controls must be invoked on the server thread");
        }

        BlockPos pos = new BlockPos(context.x(), context.y(), context.z());
        ServerPlayer player = actor(context, level);
        if (player == null) {
            return ControlResult.fail("NO_ACTOR", "AI player is not online");
        }
        if (player.isSpectator()) {
            return ControlResult.fail("ACTOR_SPECTATOR", "Spectators cannot change block settings");
        }
        if (!player.isAlive()) {
            return ControlResult.fail("ACTOR_DEAD", "AI player is not alive");
        }
        if (player.serverLevel() != level) {
            return ControlResult.fail("ACTOR_WRONG_LEVEL", "AI player is in another dimension");
        }
        // Defense in depth: a player in a different game mode may still hold a stale menu,
        // but it must not be able to drive arbitrary block state through an adapter.
        if (player.isBlocking()) {
            return ControlResult.fail("ACTOR_BUSY", "AI player is currently blocking");
        }
        // Covers adventure-mode restrictions and spawn protection in addition to the
        // adapter-local distance/state checks below.
        if (!player.mayInteract(level, pos)) {
            return ControlResult.fail("NO_PERMISSION",
                    "AI player may not interact with this block");
        }

        if (!level.isLoaded(pos)) {
            return ControlResult.fail("CHUNK_UNLOADED", "Target chunk is not loaded");
        }
        if (player.distanceToSqr(pos.getX() + 0.5D, pos.getY() + 0.5D, pos.getZ() + 0.5D)
                > MAX_DISTANCE_SQR) {
            return ControlResult.fail("TOO_FAR", "AI player is too far from the block");
        }

        AbstractContainerMenu menu = context.menu(AbstractContainerMenu.class);
        if (menu != null && player.containerMenu != menu) {
            return ControlResult.fail("MENU_MISMATCH",
                    "The described menu is not the AI player's current menu");
        }
        return null;
    }

    /**
     * Menu-only guard for hand-held ProjectE containers (transmutation tablet, alchemical bag).
     * There is no block position to range-check, so this verifies the server thread, a live
     * non-spectator actor in the same level, and that the described menu is still the actor's.
     */
    static ControlResult verifyMenuOnly(MachineContext context) {
        if (context == null) {
            return ControlResult.fail("NO_CONTEXT", "No machine context was supplied");
        }
        ServerLevel level = context.level(ServerLevel.class);
        if (level == null) {
            return ControlResult.fail("NO_LEVEL", "Machine context has no server level");
        }
        if (!level.getServer().isSameThread()) {
            return ControlResult.fail("NOT_SERVER_THREAD",
                    "Machine controls must be invoked on the server thread");
        }
        ServerPlayer player = actor(context, level);
        if (player == null) {
            return ControlResult.fail("NO_ACTOR", "AI player is not online");
        }
        if (player.isSpectator()) {
            return ControlResult.fail("ACTOR_SPECTATOR", "Spectators cannot change machine settings");
        }
        if (!player.isAlive()) {
            return ControlResult.fail("ACTOR_DEAD", "AI player is not alive");
        }
        if (player.serverLevel() != level) {
            return ControlResult.fail("ACTOR_WRONG_LEVEL", "AI player is in another dimension");
        }
        AbstractContainerMenu menu = context.menu(AbstractContainerMenu.class);
        if (menu != null && player.containerMenu != menu) {
            return ControlResult.fail("MENU_MISMATCH",
                    "The described menu is not the AI player's current menu");
        }
        return null;
    }
    static ServerPlayer actor(MachineContext context, ServerLevel level) {
        if (context.actorId() == null) {
            return null;
        }
        return level.getServer().getPlayerList().getPlayer(context.actorId());
    }
}
