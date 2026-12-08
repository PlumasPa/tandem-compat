package com.tandem.compat.create_mechanical_extruder.neoforge.mc1_21_1;

import net.neoforged.bus.api.IEventBus;
import net.neoforged.fml.ModContainer;
import net.neoforged.fml.common.Mod;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

/**
 * Stage 1 entry point for the Tandem Compat - Create: Mechanical Extruder compatibility adapter.
 *
 * <p>This class and {@link CompatGate} must not import any target-mod class. They only decide
 * whether the adapter can run; the target-aware code lives in {@link CompatBootstrap} and is
 * referenced only after every gate succeeds. JVM class loading is lazy, so an absent or
 * unsupported target never causes {@code NoClassDefFoundError} here.</p>
 */
@Mod(CompatMod.MOD_ID)
public final class CompatMod {
    /** Must follow {@code tandem_compat_<mod>}. */
    public static final String MOD_ID = "tandem_compat_create_mechanical_extruder";

    /** Globally unique provider id registered with {@code CompatRegistry}. */
    public static final String PROVIDER_ID = "tandem-compat:create-mechanical-extruder";

    /** The mod this adapter supports (sync with {@code compat_target_mod_id}). */
    static final String TARGET_MOD_ID = "create_mechanical_extruder";

    /** Precise supported target range, enforced at runtime (see the toml note). */
    static final String TARGET_VERSION_RANGE = "[2.2,2.3)";

    /** Tandem API version this adapter was compiled against (sync with gradle.properties). */
    static final String COMPILED_API_VERSION = "1.0.0";

    private static final Logger LOG = LoggerFactory.getLogger("tandem-compat/" + MOD_ID);

    public CompatMod(IEventBus modEventBus, ModContainer modContainer) {
        if (!CompatGate.coreReady(MOD_ID, COMPILED_API_VERSION)) {
            return;
        }

        // FML cannot evaluate an optional-dependency range against an MC-prefixed
        // target version ("1.21-3.6.27" parses as 1.21), so neoforge.mods.toml
        // declares "*" and the precise line is enforced here.
        if (!CompatGate.targetReady(MOD_ID, TARGET_MOD_ID, TARGET_VERSION_RANGE)) {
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

