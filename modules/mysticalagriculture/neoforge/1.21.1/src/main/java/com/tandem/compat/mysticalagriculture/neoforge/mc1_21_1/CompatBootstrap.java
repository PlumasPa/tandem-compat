package com.tandem.compat.mysticalagriculture.neoforge.mc1_21_1;

import com.tandem.api.CompatRegistry;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

/**
 * Stage 2 bootstrap for the Mystical Agriculture adapter.
 *
 * <p>This is the only class allowed to reference Mystical Agriculture types. It is loaded only
 * after {@link CompatMod} has passed the Tandem API and target-version gates.</p>
 */
final class CompatBootstrap {
    private static final Logger LOG = LoggerFactory.getLogger("tandem-compat");

    private CompatBootstrap() {
    }

    static void bootstrap(String providerId, String targetModId, String adapterVersion,
                          String compiledApiVersion) {
        register(new MysticalAgricultureControlProvider(providerId, targetModId,
                adapterVersion, compiledApiVersion));
    }

    private static void register(MysticalAgricultureControlProvider provider) {
        CompatRegistry.Registration registration = CompatRegistry.register(provider);
        if (!registration.accepted()) {
            LOG.warn("[{}] provider '{}' was not accepted: {} ({})",
                    CompatMod.MOD_ID, provider.id(), registration.status(),
                    registration.message());
            return;
        }
        LOG.info("[{}] provider '{}' {} ({})", CompatMod.MOD_ID, provider.id(),
                registration.status(), registration.message());
    }
}
