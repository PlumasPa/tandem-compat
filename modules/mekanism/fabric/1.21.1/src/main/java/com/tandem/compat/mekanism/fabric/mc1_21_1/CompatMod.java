package com.tandem.compat.mekanism.fabric.mc1_21_1;

import net.fabricmc.api.ModInitializer;
import net.fabricmc.loader.api.FabricLoader;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

/**
 * Stage 1 entry point for one Tandem compatibility adapter.
 *
 * <p>This class and {@link CompatGate} must not import any class from the target mod. They only
 * decide whether the adapter can run; the target-mod code lives in {@link CompatBootstrap} and is
 * referenced only after every gate succeeds. JVM class loading is lazy, so an absent target mod
 * never causes {@code NoClassDefFoundError} here.</p>
 *
 * <p>Core is required by {@code fabric.mod.json}. The runtime checks below are defense in depth
 * for a mismatched API or an unexpectedly absent target mod.</p>
 */
public final class CompatMod implements ModInitializer {
    /** Must follow {@code tandem_compat_<mod>}. */
    public static final String MOD_ID = "tandem_compat_mekanism";

    /** Globally unique provider id registered with {@code CompatRegistry}. */
    public static final String PROVIDER_ID = "tandem-compat:mekanism";

    /** The mod this adapter supports (sync with {@code compat_target_mod_id}). */
    static final String TARGET_MOD_ID = "mekanism";

    /** Tandem API version this adapter was compiled against (sync with gradle.properties). */
    static final String COMPILED_API_VERSION = "1.0.0";

    private static final Logger LOG = LoggerFactory.getLogger("tandem-compat/" + MOD_ID);

    @Override
    public void onInitialize() {
        if (!CompatGate.coreReady(MOD_ID, COMPILED_API_VERSION)) {
            return;
        }

        // The optional dependency range comes from fabric.mod.json, so metadata and
        // runtime policy cannot drift apart.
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
            // A broken adapter degrades to "not registered"; never break Tandem core.
            LOG.error("[{}] bootstrap failed; adapter disabled", MOD_ID, t);
        }
    }
}
