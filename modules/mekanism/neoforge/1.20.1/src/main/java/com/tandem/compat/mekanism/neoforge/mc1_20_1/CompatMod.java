package com.tandem.compat.mekanism.neoforge.mc1_20_1;

import net.minecraftforge.eventbus.api.IEventBus;
import net.minecraftforge.fml.ModContainer;
import net.minecraftforge.fml.ModList;
import net.minecraftforge.fml.common.Mod;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

/**
 * Stage 1 entry point for the Tandem Compat - Thermal Series adapter.
 *
 * <p>This class and {@link CompatGate} must not import any Thermal class. They only decide
 * whether the adapter can run; the target-aware code lives in {@link CompatBootstrap} and is
 * referenced only after every gate succeeds. JVM class loading is lazy, so an absent or
 * unsupported target never causes {@code NoClassDefFoundError} here.</p>
 *
 * <p>The target is optional in mods.toml: the adapter loads and stays inert when the mod is
 * absent or outside the supported version line.</p>
 */
@Mod(CompatMod.MOD_ID)
public final class CompatMod {
    /** Must follow {@code tandem_compat_<mod>}. */
    public static final String MOD_ID = "tandem_compat_mekanism";

    /** Globally unique provider id registered with {@code CompatRegistry}. */
    public static final String PROVIDER_ID = "tandem-compat:mekanism";

    /** The mod this adapter gates on (sync with {@code compat_target_mod_id}). */
    static final String TARGET_MOD_ID = "mekanism";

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
            // Mekanism publishes Minecraft-prefixed versions (1.20.1-10.4.16.80), so the
            // optional dependency stays "*" and the real line lives here.
            targetRange = "[10.4.16,10.5)";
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



