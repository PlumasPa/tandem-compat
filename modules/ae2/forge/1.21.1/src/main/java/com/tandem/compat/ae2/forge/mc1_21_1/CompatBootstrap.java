package com.tandem.compat.ae2.forge.mc1_21_1;

import com.tandem.api.CompatRegistry;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

/**
 * Stage 2 bootstrap for the AE2 adapter.
 *
 * <p>Compile-skeleton state: it registers {@link Ae2ControlProvider}, which is inert. No AE2
 * class is imported yet, because AE2 19.2.x for 1.21.1 is published for NeoForge/Fabric only
 * (see docs/VERSION-MATRIX.md). Do not add unverified target imports here just to make the class
 * look complete.</p>
 *
 * <p>When a loadable Forge 1.21.1 target exists, this stays the only entry point allowed to
 * import AE2 classes. Keep {@link CompatMod} and {@link CompatGate} target-free.</p>
 */
final class CompatBootstrap {
    private static final Logger LOG = LoggerFactory.getLogger("tandem-compat");

    private CompatBootstrap() {
    }

    static void bootstrap(String providerId, String targetModId, String adapterVersion,
                          String compiledApiVersion) {
        CompatRegistry.Registration registration = CompatRegistry.register(
                new Ae2ControlProvider(providerId, targetModId, adapterVersion,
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
