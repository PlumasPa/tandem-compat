package com.tandem.compat.mekanism.forge.mc1_21_1;

import net.minecraftforge.eventbus.api.IEventBus;
import net.minecraftforge.fml.ModContainer;
import net.minecraftforge.fml.common.Mod;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

/**
 * Stage 1 entry point for the Mekanism Tandem adapter on Forge 1.21.1.
 *
 * <p>Must not import Mekanism classes. The Forge 1.21.1 build is a compile skeleton: no
 * Mekanism Forge 1.21.1 artifact exists upstream yet, so {@link CompatBootstrap} registers an
 * inert provider and never references target classes. Once a Forge (or connector-compatible)
 * artifact is available, the target imports move into {@link CompatBootstrap} and the provider
 * implementation.</p>
 */
@Mod(CompatMod.MOD_ID)
public final class CompatMod {
    public static final String MOD_ID = "tandem_compat_mekanism";
    public static final String PROVIDER_ID = "tandem-compat:mekanism";

    static final String TARGET_MOD_ID = "mekanism";
    static final String COMPILED_API_VERSION = "1.0.0";

    private static final Logger LOG = LoggerFactory.getLogger("tandem-compat/" + MOD_ID);

    public CompatMod(IEventBus modEventBus, ModContainer modContainer) {
        if (!CompatGate.coreReady(MOD_ID, COMPILED_API_VERSION)) {
            return;
        }

        String targetRange = CompatGate.declaredRange(modContainer, TARGET_MOD_ID);
        if (!CompatGate.targetReady(MOD_ID, TARGET_MOD_ID, targetRange)) {
            return;
        }

        String adapterVersion = modContainer == null || modContainer.getModInfo() == null
                ? "unknown"
                : modContainer.getModInfo().getVersion().toString();
        try {
            CompatBootstrap.bootstrap(PROVIDER_ID, TARGET_MOD_ID, adapterVersion,
                    COMPILED_API_VERSION);
        } catch (Throwable t) {
            LOG.error("[{}] bootstrap failed; adapter disabled", MOD_ID, t);
        }
    }
}
