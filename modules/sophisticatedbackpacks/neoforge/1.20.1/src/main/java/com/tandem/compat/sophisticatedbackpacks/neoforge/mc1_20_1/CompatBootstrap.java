package com.tandem.compat.sophisticatedbackpacks.neoforge.mc1_20_1;

import com.tandem.api.CompatRegistry;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

/**
 * Stage 2 bootstrap for the Tandem Compat - Sophisticated Backpacks adapter.
 *
 * <p>This is the only class referenced by {@link CompatMod} that pulls in the provider, and the
 * provider is the only place allowed to import target-mod classes. It is loaded only after the
 * core API gate, the target-presence gate and the version-range gate all succeed.</p>
 */
final class CompatBootstrap {
    private static final Logger LOG = LoggerFactory.getLogger("tandem-compat");

    private CompatBootstrap() {
    }

    static void bootstrap(String providerId, String targetModId, String adapterVersion,
                          String compiledApiVersion) {
        CompatRegistry.Registration registration = CompatRegistry.register(
                new SophisticatedBackpacksControlProvider(providerId, targetModId, adapterVersion,
                        compiledApiVersion));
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
