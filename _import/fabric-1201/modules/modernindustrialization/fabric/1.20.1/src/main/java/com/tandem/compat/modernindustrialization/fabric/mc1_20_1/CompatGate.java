package com.tandem.compat.modernindustrialization.fabric.mc1_20_1;

import com.tandem.api.TandemApi;
import net.fabricmc.loader.api.FabricLoader;
import net.fabricmc.loader.api.ModContainer;
import net.fabricmc.loader.api.Version;
import net.fabricmc.loader.api.metadata.ModDependency;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.util.Optional;

/** Runtime gates evaluated before any target-mod class is touched. */
final class CompatGate {
    private static final Logger LOG = LoggerFactory.getLogger("tandem-compat");

    private CompatGate() {
    }

    static boolean coreReady(String compatModId, String compiledApiVersion) {
        FabricLoader loader = FabricLoader.getInstance();
        Optional<ModContainer> tandem = loader.getModContainer("tandem");
        if (tandem.isEmpty()) {
            LOG.warn("[{}] Tandem core is not loaded; adapter disabled.", compatModId);
            return false;
        }
        String tandemVersion = tandem.get().getMetadata().getVersion().getFriendlyString();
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

    static boolean targetReady(String compatModId, String targetModId) {
        FabricLoader loader = FabricLoader.getInstance();
        Optional<ModContainer> target = loader.getModContainer(targetModId);
        if (target.isEmpty()) {
            LOG.info("[{}] target mod '{}' is not installed; adapter stays inert.",
                    compatModId, targetModId);
            return false;
        }

        Version targetVersion = target.get().getMetadata().getVersion();
        Optional<ModDependency> declared = loader.getModContainer(compatModId)
                .flatMap(self -> self.getMetadata().getDependencies().stream()
                        .filter(dependency -> targetModId.equals(dependency.getModId()))
                        .filter(dependency -> dependency.getKind().isPositive())
                        .findFirst());

        if (declared.isPresent() && !declared.get().matches(targetVersion)) {
            LOG.warn("[{}] target '{}' version {} is outside declared range {};"
                            + " adapter disabled.", compatModId, targetModId,
                    targetVersion.getFriendlyString(), declared.get().getVersionRequirements());
            return false;
        }

        LOG.info("[{}] target '{}' {} is within the declared range.",
                compatModId, targetModId, targetVersion.getFriendlyString());
        return true;
    }
}