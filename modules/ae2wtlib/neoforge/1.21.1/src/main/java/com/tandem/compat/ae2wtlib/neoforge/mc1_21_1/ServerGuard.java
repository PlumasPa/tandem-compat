package com.tandem.compat.ae2wtlib.neoforge.mc1_21_1;

import com.tandem.api.ControlResult;
import com.tandem.api.MachineContext;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.inventory.AbstractContainerMenu;

/**
 * Server-side preconditions for AE2WTLib item-menu controls.
 *
 * <p>A wireless terminal has no block position. The guard therefore checks the server thread, the
 * actor's liveness/dimension, and that the AI's live menu is still the terminal menu described by
 * the context. The block-distance check used by block adapters does not apply.</p>
 */
final class ServerGuard {
    private ServerGuard() {
    }

    /** Returns {@code null} when the actor may act on the described item menu. */
    static ControlResult verifyItem(MachineContext context) {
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
            return ControlResult.fail("ACTOR_SPECTATOR",
                    "Spectators cannot change terminal settings");
        }
        if (!player.isAlive()) {
            return ControlResult.fail("ACTOR_DEAD", "AI player is not alive");
        }
        if (player.serverLevel() != level) {
            return ControlResult.fail("ACTOR_WRONG_LEVEL", "AI player is in another dimension");
        }
        if (player.isBlocking()) {
            return ControlResult.fail("ACTOR_BUSY", "AI player is currently blocking");
        }
        AbstractContainerMenu declared = context.menu(AbstractContainerMenu.class);
        if (declared == null) {
            return ControlResult.fail("MENU_NOT_OPEN",
                    "The wireless terminal menu is not open");
        }
        if (player.containerMenu != declared) {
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
