package com.tandem.compat.recipe.mekanism.neoforge.mc1_21_1;

import com.tandem.api.CompatRegistry;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

/** Stage 2: the only class that instantiates the Mekanism-aware provider. */
final class CompatBootstrap {
    private static final Logger LOG = LoggerFactory.getLogger("tandem-compat");

    private CompatBootstrap() {
    }

    static void bootstrap(String providerId, String targetModId, String compiledApiVersion) {
        var registration = CompatRegistry.register(
                new MekanismRecipeProvider(providerId, targetModId, compiledApiVersion));
        if (!registration.accepted()) {
            LOG.warn("[{}] recipe provider '{}' rejected: {} ({})",
                    CompatMod.MOD_ID, providerId, registration.status(),
                    registration.message());
            return;
        }
        LOG.info("[{}] recipe provider '{}' {}", CompatMod.MOD_ID, providerId,
                registration.status());
    }
}
