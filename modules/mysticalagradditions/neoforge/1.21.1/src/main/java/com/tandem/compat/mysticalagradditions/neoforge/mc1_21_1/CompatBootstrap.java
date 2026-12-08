package com.tandem.compat.mysticalagradditions.neoforge.mc1_21_1;

import com.tandem.api.CompatRegistry;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

/**
 * Stage 2 bootstrap for the Mystical Agradditions adapter.
 *
 * <p>This is the only class allowed to reference Mystical Agradditions / Mystical Agriculture
 * types. It is loaded only after the Tandem API and target-version gates pass.</p>
 */
final class CompatBootstrap {
    private static final Logger LOG = LoggerFactory.getLogger("tandem-compat");

    private CompatBootstrap() {
    }

    static void bootstrap(String providerId, String targetModId, String adapterVersion,
                          String compiledApiVersion) {
        MysticalAgradditionsControlProvider provider =
                new MysticalAgradditionsControlProvider(providerId, targetModId,
                        adapterVersion, compiledApiVersion);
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
