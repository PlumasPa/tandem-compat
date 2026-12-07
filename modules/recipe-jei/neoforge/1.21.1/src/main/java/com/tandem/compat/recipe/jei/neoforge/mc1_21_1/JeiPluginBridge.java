package com.tandem.compat.recipe.jei.neoforge.mc1_21_1;

import mezz.jei.api.IModPlugin;
import mezz.jei.api.JeiPlugin;
import mezz.jei.api.runtime.IJeiRuntime;
import net.minecraft.resources.ResourceLocation;

/**
 * JEI plugin entry point. JEI discovers this class and supplies its public runtime handle; no
 * internal JEI API is used.
 */
@JeiPlugin
public final class JeiPluginBridge implements IModPlugin {
    private static final ResourceLocation UID = ResourceLocation.fromNamespaceAndPath(
            CompatMod.MOD_ID, "runtime");

    @Override
    public ResourceLocation getPluginUid() {
        return UID;
    }

    @Override
    public void onRuntimeAvailable(IJeiRuntime jeiRuntime) {
        JeiRecipeProvider.setRuntime(jeiRuntime);
    }
}
