package com.tandem.compat.recipe.mekanism.neoforge.mc1_21_1;

import com.tandem.api.TandemApi;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.fml.ModContainer;
import net.neoforged.fml.ModList;
import net.neoforged.fml.common.Mod;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

/** Server-side Mekanism recipe adapter entry point; contains no Mekanism imports. */
@Mod(CompatMod.MOD_ID)
public final class CompatMod {
    public static final String MOD_ID = "tandem_compat_recipe_mekanism";
    public static final String PROVIDER_ID = "tandem-compat:recipe-mekanism";
    static final String TARGET_MOD_ID = "mekanism";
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
            LOG.info("[{}] Mekanism is not installed; adapter inert", MOD_ID);
            return;
        }
        try {
            CompatBootstrap.bootstrap(PROVIDER_ID, TARGET_MOD_ID, COMPILED_API_VERSION);
        } catch (Throwable t) {
            LOG.error("[{}] bootstrap failed; adapter disabled", MOD_ID, t);
        }
    }
}
