package com.tandem.compat.mekanism.forge.mc1_21_1;

import com.tandem.api.CompatRegistry;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

/**
 * Stage 2 bootstrap for the Mekanism adapter.
 *
 * <p>Compile-skeleton state: it registers {@link MekanismControlProvider}, which is inert. No
 * Mekanism class is imported yet, because Mekanism 10.7.x for 1.21.1 is published for NeoForge
 * only (see docs/VERSION-MATRIX.md). Do not add unverified target imports here just to make the
 * class look complete.</p>
 *
 * <p>When a loadable Forge 1.21.1 target exists, this stays the only entry point allowed to
 * import Mekanism classes. Keep {@link CompatMod} and {@link CompatGate} target-free.</p>
 */
final class CompatBootstrap {
    private static final Logger LOG = LoggerFactory.getLogger("tandem-compat");

    private CompatBootstrap() {
    }

    static void bootstrap(String providerId, String targetModId, String adapterVersion,
                          String compiledApiVersion) {
        CompatRegistry.Registration registration = CompatRegistry.register(
                new MekanismControlProvider(providerId, targetModId, adapterVersion,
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
