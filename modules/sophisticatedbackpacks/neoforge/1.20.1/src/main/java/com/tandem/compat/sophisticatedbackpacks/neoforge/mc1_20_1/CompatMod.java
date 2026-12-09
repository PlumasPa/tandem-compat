package com.tandem.compat.sophisticatedbackpacks.neoforge.mc1_20_1;

import net.minecraftforge.eventbus.api.IEventBus;
import net.minecraftforge.fml.ModContainer;
import net.minecraftforge.fml.ModList;
import net.minecraftforge.fml.common.Mod;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

/**
 * Stage 1 entry point for the Tandem Compat - Sophisticated Backpacks adapter.
 *
 * <p>This class and {@link CompatGate} must not import any SophisticatedBackpacks class. They only decide
 * whether the adapter can run; the target-aware code lives in {@link CompatBootstrap} and is
 * referenced only after every gate succeeds. JVM class loading is lazy, so an absent or
 * unsupported target never causes {@code NoClassDefFoundError} here.</p>
 *
 * <p>SophisticatedBackpacks ships as one family sharing mod id {@code sophisticatedbackpacks} (SophisticatedBackpacks Core, nested inside
 * SophisticatedBackpacks Foundation) plus the {@code sophisticatedbackpacks_expansion} activator. The gate watches
 * {@code sophisticatedbackpacks_expansion}; the provider serves every machine, dynamo, cell and device.</p>
 */
@Mod(CompatMod.MOD_ID)
public final class CompatMod {
    /** Must follow {@code tandem_compat_<mod>}. */
    public static final String MOD_ID = "tandem_compat_sophisticatedbackpacks";

    /** Globally unique provider id registered with {@code CompatRegistry}. */
    public static final String PROVIDER_ID = "tandem-compat:sophisticatedbackpacks";

    /** The mod this adapter gates on (sync with {@code compat_target_mod_id}). */
    static final String TARGET_MOD_ID = "sophisticatedbackpacks";

    /** Tandem API version this adapter was compiled against (sync with gradle.properties). */
    static final String COMPILED_API_VERSION = "1.0.0";

    private static final Logger LOG = LoggerFactory.getLogger("tandem-compat/" + MOD_ID);

    public CompatMod() {
        if (!CompatGate.coreReady(MOD_ID, COMPILED_API_VERSION)) {
            return;
        }

        ModContainer container = ModList.get() == null ? null
                : ModList.get().getModContainerById(MOD_ID).orElse(null);

        // Version range comes from the optional dependency declared in mods.toml,
        // so metadata and runtime policy cannot drift apart.
        String targetRange = CompatGate.declaredRange(container, TARGET_MOD_ID);
        if ("*".equals(targetRange)) {
            targetRange = CompatGate.SUPPORTED_RANGE;
        }
        if (!CompatGate.targetReady(MOD_ID, TARGET_MOD_ID, targetRange)) {
            return;
        }

        String adapterVersion = container == null ? "0" : container.getModInfo().getVersion().toString();
        try {
            CompatBootstrap.bootstrap(PROVIDER_ID, TARGET_MOD_ID, adapterVersion,
                    COMPILED_API_VERSION);
        } catch (Throwable t) {
            // A broken adapter degrades to "not registered"; never break Tandem core.
            LOG.error("[{}] bootstrap failed; adapter disabled", MOD_ID, t);
        }
    }
}
