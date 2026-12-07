package com.tandem.compat.recipe.emi.neoforge.mc1_21_1;

import net.minecraft.client.Minecraft;
import net.neoforged.fml.loading.FMLEnvironment;

import java.util.concurrent.CompletableFuture;
import java.util.concurrent.TimeUnit;
import java.util.function.Supplier;

/** Executes client-only EMI collection on the render/client thread with a bounded wait. */
final class ClientThreads {
    private ClientThreads() {
    }

    static <T> T onClient(Supplier<T> supplier, T fallback) {
        if (!FMLEnvironment.dist.isClient()) {
            return fallback;
        }
        Minecraft minecraft = Minecraft.getInstance();
        if (minecraft == null) {
            return fallback;
        }
        if (minecraft.isSameThread()) {
            return supplier.get();
        }
        CompletableFuture<T> future = new CompletableFuture<>();
        minecraft.execute(() -> {
            try {
                future.complete(supplier.get());
            } catch (Throwable t) {
                future.completeExceptionally(t);
            }
        });
        try {
            return future.get(8000, TimeUnit.MILLISECONDS);
        } catch (Throwable t) {
            return fallback;
        }
    }
}
