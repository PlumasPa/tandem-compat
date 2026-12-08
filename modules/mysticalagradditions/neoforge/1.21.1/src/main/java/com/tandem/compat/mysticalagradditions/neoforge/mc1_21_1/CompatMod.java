package com.tandem.compat.mysticalagradditions.neoforge.mc1_21_1;

import net.neoforged.bus.api.IEventBus;
import net.neoforged.fml.ModContainer;
import net.neoforged.fml.common.Mod;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

/**
 * Stage 1 entry point for the Mystical Agradditions compatibility adapter.
 *
 * <p>This class and {@link CompatGate} must not import any Mystical Agradditions class. They only
 * decide whether the adapter can run; the Mystical Agradditions-aware code lives in
 * {@link CompatBootstrap} and is referenced only after every gate succeeds. JVM class loading is
 * lazy, so an absent or unsupported Mystical Agradditions never causes a
 * {@code NoClassDefFoundError} here.</p>
 */
@Mod(CompatMod.MOD_ID)
public final class CompatMod {
    /** Must follow {@code tandem_compat_<mod>}. */
    public static final String MOD_ID = "tandem_compat_mysticalagradditions";

    /** Globally unique provider id registered with {@code CompatRegistry}. */
    public static final String PROVIDER_ID = "tandem-compat:mysticalagradditions";

    /** The mod this adapter supports (sync with {@code compat_target_mod_id}). */
    static final String TARGET_MOD_ID = "mysticalagradditions";

    /** Tandem API version this adapter was compiled against (sync with gradle.properties). */
    static final String COMPILED_API_VERSION = "1.0.0";

    private static final Logger LOG = LoggerFactory.getLogger("tandem-compat/" + MOD_ID);

    public CompatMod(IEventBus modEventBus, ModContainer modContainer) {
        if (!CompatGate.coreReady(MOD_ID, COMPILED_API_VERSION)) {
            return;
        }

        // Version range comes from the optional dependency declared in neoforge.mods.toml,
        // so metadata and runtime policy cannot drift apart.
        String targetRange = CompatGate.declaredRange(modContainer, TARGET_MOD_ID);
        if (!CompatGate.targetReady(MOD_ID, TARGET_MOD_ID, targetRange)) {
            return;
        }

        String adapterVersion = modContainer.getModInfo().getVersion().toString();
        try {
            CompatBootstrap.bootstrap(PROVIDER_ID, TARGET_MOD_ID, adapterVersion,
                    COMPILED_API_VERSION);
        } catch (Throwable t) {
            // A broken adapter degrades to "not registered"; never break Tandem core.
            LOG.error("[{}] bootstrap failed; adapter disabled", MOD_ID, t);
        }
    }
}

