package com.tandem.compat.recipe.emi.neoforge.mc1_21_1;

import com.tandem.api.TandemApi;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.fml.ModContainer;
import net.neoforged.fml.ModList;
import net.neoforged.fml.common.Mod;
import net.neoforged.fml.loading.FMLEnvironment;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

/** Client-only EMI recipe adapter entry point; contains no EMI imports. */
@Mod(CompatMod.MOD_ID)
public final class CompatMod {
    public static final String MOD_ID = "tandem_compat_recipe_emi";
    public static final String PROVIDER_ID = "tandem-compat:recipe-emi";
    static final String TARGET_MOD_ID = "emi";
    static final String COMPILED_API_VERSION = "1.0.0";

    private static final Logger LOG = LoggerFactory.getLogger("tandem-compat/" + MOD_ID);

    public CompatMod(IEventBus modEventBus, ModContainer modContainer) {
        if (!ModList.get().isLoaded("tandem")) {
            return;
        }
        if (!TandemApi.isCompatible(COMPILED_API_VERSION)) {
            LOG.warn("[{}] compiled for Tandem API {}, installed API {}; disabled", MOD_ID,
                    COMPILED_API_VERSION, TandemApi.API_VERSION);
            return;
        }
        if (!ModList.get().isLoaded(TARGET_MOD_ID)) {
            LOG.info("[{}] EMI is not installed; adapter inert", MOD_ID);
            return;
        }
        if (!FMLEnvironment.dist.isClient()) {
            LOG.debug("[{}] dedicated server; EMI recipes are client-only", MOD_ID);
            return;
        }
        try {
            CompatBootstrap.bootstrap(PROVIDER_ID, TARGET_MOD_ID, COMPILED_API_VERSION);
        } catch (Throwable t) {
            LOG.error("[{}] bootstrap failed; adapter disabled", MOD_ID, t);
        }
    }
}
