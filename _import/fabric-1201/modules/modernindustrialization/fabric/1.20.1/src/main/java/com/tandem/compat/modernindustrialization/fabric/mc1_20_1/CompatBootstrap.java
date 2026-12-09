package com.tandem.compat.modernindustrialization.fabric.mc1_20_1;

import com.tandem.api.CompatRegistry;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

/** Stage 2 bootstrap; the only class that pulls in target-mod classes. */
final class CompatBootstrap {
    private static final Logger LOG = LoggerFactory.getLogger("tandem-compat");

    private CompatBootstrap() {
    }

    static void bootstrap(String providerId, String targetModId, String adapterVersion,
                          String compiledApiVersion) {
        CompatRegistry.Registration registration = CompatRegistry.register(
                new ModernIndustrializationControlProvider(providerId, targetModId, adapterVersion, compiledApiVersion));
        if (!registration.accepted()) {
            LOG.warn("[{}] provider '{}' was not accepted: {} ({})",
                    CompatMod.MOD_ID, providerId, registration.status(),
                    registration.message());
            return;
        }
        LOG.info("[{}] provider '{}' {} ({})", CompatMod.MOD_ID, providerId,
                registration.status(), registration.message());
    }
}