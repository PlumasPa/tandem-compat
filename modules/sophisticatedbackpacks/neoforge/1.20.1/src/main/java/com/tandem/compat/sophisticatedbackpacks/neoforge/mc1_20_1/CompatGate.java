package com.tandem.compat.sophisticatedbackpacks.neoforge.mc1_20_1;

import com.tandem.api.TandemApi;
import net.minecraftforge.fml.ModContainer;
import net.minecraftforge.fml.ModList;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

/**
 * Runtime gates evaluated before any target-mod class is touched.
 *
 * <p>Must not import target-mod classes. Tandem core is a hard dependency in mods.toml;
 * these checks are defense in depth for a mismatched API or an unexpectedly absent target.</p>
 */
final class CompatGate {
    /** True supported range; mods.toml declares '*' when the mod version carries a Minecraft prefix. */
    static final String SUPPORTED_RANGE = "[3.26,3.27)";

    private static final Logger LOG = LoggerFactory.getLogger("tandem-compat");

    private CompatGate() {
    }

    /** Tandem core presence plus public API major-version compatibility. */
    static boolean coreReady(String compatModId, String compiledApiVersion) {
        ModList modList = ModList.get();
        if (modList == null || !modList.isLoaded("tandem")) {
            LOG.warn("[{}] Tandem core is not loaded; adapter disabled.", compatModId);
            return false;
        }
        String tandemVersion = modList.getModContainerById("tandem")
                .map(container -> container.getModInfo().getVersion().toString())
                .orElse("unknown");
        if (!TandemApi.isCompatible(compiledApiVersion)) {
            LOG.warn("[{}] compiled against Tandem API {} but the installed core exposes API {};"
                            + " adapter disabled.", compatModId, compiledApiVersion,
                    TandemApi.API_VERSION);
            return false;
        }
        LOG.debug("[{}] Tandem core {} (API {}) is present.", compatModId, tandemVersion,
                TandemApi.API_VERSION);
        return true;
    }

    /** Target mod presence plus version-range check (for example {@code [11.0,11.1)}). */
    static boolean targetReady(String compatModId, String targetModId, String supportedRange) {
        ModList modList = ModList.get();
        if (modList == null || !modList.isLoaded(targetModId)) {
            LOG.info("[{}] target mod '{}' is not installed; adapter stays inert.",
                    compatModId, targetModId);
            return false;
        }
        String targetVersion = modList.getModContainerById(targetModId)
                .map(container -> container.getModInfo().getVersion().toString())
                .orElse("unknown");
        if (!SimpleVersionRange.contains(supportedRange, targetVersion)) {
            LOG.warn("[{}] target '{}' version {} is outside supported range {};"
                            + " adapter disabled.", compatModId, targetModId, targetVersion,
                    supportedRange);
            return false;
        }
        LOG.info("[{}] target '{}' {} is within supported range {}.",
                compatModId, targetModId, targetVersion, supportedRange);
        return true;
    }

    /**
     * Reads the version range declared for {@code targetModId} in {@code mods.toml}.
     * Returns {@code *} when the dependency is absent, so an adapter without a declared
     * range is still allowed to run.
     */
    static String declaredRange(ModContainer container, String targetModId) {
        if (container == null || container.getModInfo() == null) {
            return "*";
        }
        return container.getModInfo().getDependencies().stream()
                .filter(dependency -> dependency != null
                        && targetModId.equals(dependency.getModId()))
                .map(dependency -> String.valueOf(dependency.getVersionRange()))
                .findFirst()
                .orElse("*");
    }
}
