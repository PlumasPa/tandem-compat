package com.tandem.compat.mekanism.fabric.mc1_21_1;

import com.tandem.api.CompatRegistry;
import com.tandem.api.ControlAction;
import com.tandem.api.ControlDescriptor;
import com.tandem.api.ControlResult;
import com.tandem.api.MachineContext;
import com.tandem.api.MachineControlProvider;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.util.List;
import java.util.Map;
import java.util.UUID;

/**
 * Stage 2 bootstrap for one compatibility adapter.
 *
 * <p>This is the only class in the template allowed to import target-mod classes. It is referenced
 * by {@link CompatMod} only after the core API and target-mod gates succeed, so the JVM never
 * resolves target classes for a game without the target mod.</p>
 *
 * <p>The provider below is an inert placeholder: it never claims a machine. Replace it with the
 * real adapter after a Fabric build of the target mod exists and the Tandem API is final. On the
 * Fabric side, machine inventory/fluid capabilities must be read through
 * {@link FabricTransferSupport} (Fabric Transfer API), never through NeoForge capability types.</p>
 */
final class CompatBootstrap {
    private static final Logger LOG = LoggerFactory.getLogger("tandem-compat");

    private CompatBootstrap() {
    }

    static void bootstrap(String providerId, String targetModId, String adapterVersion,
                          String compiledApiVersion) {
        LOG.debug("[{}] Fabric Transfer API lookups: item={}, fluid={}", CompatMod.MOD_ID,
                FabricTransferSupport.itemLookupAvailable(),
                FabricTransferSupport.fluidLookupAvailable());

        CompatRegistry.Registration registration = CompatRegistry.register(
                new MekanismProvider(providerId, targetModId, adapterVersion, compiledApiVersion));
        if (!registration.accepted()) {
            LOG.warn("[{}] provider '{}' was not accepted: {} ({})",
                    CompatMod.MOD_ID, providerId, registration.status(),
                    registration.message());
            return;
        }
        LOG.info("[{}] provider '{}' {} ({})", CompatMod.MOD_ID, providerId,
                registration.status(), registration.message());
    }

    /**
     * Placeholder provider. It intentionally supports no machine; real adapters replace this with
     * target-mod-aware logic and concrete {@link ControlDescriptor}s.
     */
    private static final class MekanismProvider implements MachineControlProvider {
        private final String providerId;
        private final String targetModId;
        private final String adapterVersion;
        private final String compiledApiVersion;

        private MekanismProvider(String providerId, String targetModId, String adapterVersion,
                                 String compiledApiVersion) {
            this.providerId = providerId;
            this.targetModId = targetModId;
            this.adapterVersion = adapterVersion;
            this.compiledApiVersion = compiledApiVersion;
        }

        @Override
        public String id() {
            return providerId;
        }

        @Override
        public String modId() {
            return targetModId;
        }

        @Override
        public String version() {
            return adapterVersion;
        }

        @Override
        public String apiVersion() {
            return compiledApiVersion;
        }

        @Override
        public boolean supports(MachineContext context) {
            return false;
        }

        @Override
        public List<ControlDescriptor> describe(MachineContext context) {
            return List.of();
        }

        @Override
        public ControlResult invoke(MachineContext context, String controlId,
                                    ControlAction action, Map<String, Object> arguments) {
            return ControlResult.fail("COMPAT_MEKANISM_SKELETON",
                    "Mekanism Fabric skeleton exposes no controls until a Fabric build is available");
        }

        @Override
        public void onSessionClosed(UUID actorId) {
            // Release per-session state here in a real adapter.
        }
    }
}
