package com.tandem.compat.modernindustrialization.fabric.mc1_20_1;

import net.fabricmc.api.ModInitializer;
import net.fabricmc.loader.api.FabricLoader;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

/**
 * Stage 1 entry point. This class and CompatGate must not import target-mod classes;
 * the target-aware provider is referenced only after every gate succeeds.
 */
public final class CompatMod implements ModInitializer {
    public static final String MOD_ID = "tandem_compat_modernindustrialization";

    public static final String PROVIDER_ID = "tandem-compat:modernindustrialization";

    static final String TARGET_MOD_ID = "modern_industrialization";

    static final String COMPILED_API_VERSION = "1.0.0";

    private static final Logger LOG = LoggerFactory.getLogger("tandem-compat/" + MOD_ID);

    @Override
    public void onInitialize() {
        if (!CompatGate.coreReady(MOD_ID, COMPILED_API_VERSION)) {
            return;
        }
        if (!CompatGate.targetReady(MOD_ID, TARGET_MOD_ID)) {
            return;
        }
        String adapterVersion = FabricLoader.getInstance().getModContainer(MOD_ID)
                .map(container -> container.getMetadata().getVersion().getFriendlyString())
                .orElse("unknown");
        try {
            CompatBootstrap.bootstrap(PROVIDER_ID, TARGET_MOD_ID, adapterVersion,
                    COMPILED_API_VERSION);
        } catch (Throwable t) {
            LOG.error("[{}] bootstrap failed; adapter disabled", MOD_ID, t);
        }
    }
}