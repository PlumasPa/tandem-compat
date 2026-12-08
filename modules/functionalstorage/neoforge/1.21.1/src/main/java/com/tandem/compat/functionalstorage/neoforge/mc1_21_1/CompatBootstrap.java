package com.tandem.compat.functionalstorage.neoforge.mc1_21_1;

import com.tandem.api.CompatRegistry;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

/**
 * Stage 2 bootstrap for the functionalstorage adapter.
 *
 * <p>This is the only class in the module allowed to import target-mod classes (together with
 * the provider it constructs). It is referenced by {@link CompatMod} only after the core API and
 * target-mod gates succeed, so the JVM never resolves target types for a game without them.</p>
 */
final class CompatBootstrap {
    private static final Logger LOG = LoggerFactory.getLogger("tandem-compat");

    private CompatBootstrap() {
    }

    static void bootstrap(String providerId, String targetModId, String adapterVersion,
                          String compiledApiVersion) {
        CompatRegistry.Registration registration = CompatRegistry.register(
                new FunctionalStorageControlProvider(providerId, targetModId, adapterVersion,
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
