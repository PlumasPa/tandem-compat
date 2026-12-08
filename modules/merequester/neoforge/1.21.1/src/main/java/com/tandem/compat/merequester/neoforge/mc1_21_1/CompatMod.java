package com.tandem.compat.merequester.neoforge.mc1_21_1;

import net.neoforged.bus.api.IEventBus;
import net.neoforged.fml.ModContainer;
import net.neoforged.fml.common.Mod;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

/**
 * Stage 1 entry point for the ME Requester compatibility adapter.
 *
 * <p>This class and {@link CompatGate} must not import any target-mod class. They only decide
 * whether the adapter can run; the target-aware code lives in {@link CompatBootstrap} and is
 * referenced only after every gate succeeds.</p>
 */
@Mod(CompatMod.MOD_ID)
public final class CompatMod {
    public static final String MOD_ID = "tandem_compat_merequester";
    public static final String PROVIDER_ID = "tandem-compat:merequester";
    static final String TARGET_MOD_ID = "merequester";

    /** Precise supported target range, enforced at runtime (see the toml note). */
    static final String TARGET_VERSION_RANGE = "[1.5,1.6)";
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
        } catch (Throwable error) {
            LOG.error("[{}] bootstrap failed; adapter disabled", MOD_ID, error);
        }
    }
}

