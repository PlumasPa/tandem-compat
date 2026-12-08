package com.tandem.compat.modernindustrialization.neoforge.mc1_21_1;

import com.tandem.api.CompatRegistry;
import net.neoforged.fml.ModList;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.util.List;

/**
 * Stage 2 bootstrap for the Modern Industrialization adapter.
 *
 * <p>This is the only class in the module allowed to import MI classes. It is referenced by
 * {@link CompatMod} only after the core API and target-mod gates succeed.</p>
 */
final class CompatBootstrap {
    private static final Logger LOG = LoggerFactory.getLogger("tandem-compat");

    /** Addons verified to register machines through MI's base {@code MachineBlockEntity}. */
    private static final List<String> KNOWN_ADDONS =
            List.of("extended_industrialization", "industrialization_overdrive");

    private CompatBootstrap() {
    }

    static void bootstrap(String providerId, String targetModId, String adapterVersion,
                          String compiledApiVersion) {
        CompatRegistry.Registration registration = CompatRegistry.register(
                new ModernIndustrializationControlProvider(providerId, targetModId,
                        adapterVersion, compiledApiVersion));
        if (!registration.accepted()) {
            LOG.warn("[{}] provider '{}' was not accepted: {} ({})",
                    CompatMod.MOD_ID, providerId, registration.status(),
                    registration.message());
            return;
        }
        LOG.info("[{}] provider '{}' {} ({})", CompatMod.MOD_ID, providerId,
                registration.status(), registration.message());
        logAddonCoverage();
    }

    private static void logAddonCoverage() {
        ModList mods = ModList.get();
        if (mods == null) {
            return;
        }
        for (String addon : KNOWN_ADDONS) {
            if (mods.isLoaded(addon)) {
                LOG.info("[{}] addon '{}' detected; its machines extend MI's base"
                        + " MachineBlockEntity and are covered by this provider.",
                        CompatMod.MOD_ID, addon);
            }
        }
    }
}
