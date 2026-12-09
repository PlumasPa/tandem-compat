package com.tandem.compat.storagedrawers.forge.mc1_21_1;

import com.tandem.api.CompatRegistry;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

/**
 * Stage 2 bootstrap for the Storage Drawers adapter.
 *
 * <p>This is the only class in the module allowed to import Storage Drawers classes (through
 * {@link StorageDrawersControlProvider}). It is referenced by {@link CompatMod} only after the
 * core API and target-mod gates succeed, so the JVM never resolves Storage Drawers types for a
 * game without it.</p>
 */
final class CompatBootstrap {
    private static final Logger LOG = LoggerFactory.getLogger("tandem-compat");

    private CompatBootstrap() {
    }

    static void bootstrap(String providerId, String targetModId, String adapterVersion,
                          String compiledApiVersion) {
        CompatRegistry.Registration registration = CompatRegistry.register(
                new StorageDrawersControlProvider(providerId, targetModId, adapterVersion,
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
