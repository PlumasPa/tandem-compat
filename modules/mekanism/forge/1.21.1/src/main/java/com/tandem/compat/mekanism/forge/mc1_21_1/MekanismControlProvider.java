package com.tandem.compat.mekanism.forge.mc1_21_1;

import com.tandem.api.ControlAction;
import com.tandem.api.ControlDescriptor;
import com.tandem.api.ControlResult;
import com.tandem.api.MachineContext;
import com.tandem.api.MachineControlProvider;

import java.util.List;
import java.util.Map;
import java.util.UUID;

/**
 * Compile-skeleton provider for Mekanism machines.
 *
 * <p>It intentionally claims no machine. The semantic implementation is deferred until a
 * loadable Forge 1.21.1 Mekanism artifact exists. Planned control surface (mirrors the
 * build-verified NeoForge adapter, not yet validated on Forge):</p>
 *
 * <ul>
 *   <li>{@code mekanism.side.<side>} — side mode for a transmission type</li>
 *   <li>{@code mekanism.side.<transmission>.<side>} — disambiguated side control</li>
 *   <li>{@code mekanism.eject[.<side>]} — eject toggle</li>
 *   <li>{@code mekanism.strict_input} — strict input toggle</li>
 * </ul>
 *
 * <p>The NeoForge implementation reaches these through the public
 * {@code ISideConfiguration} / {@code TileComponentConfig} API. Verify the same public surface
 * in the Forge artifact before adding imports.</p>
 */
final class MekanismControlProvider implements MachineControlProvider {
    private final String providerId;
    private final String targetModId;
    private final String adapterVersion;
    private final String compiledApiVersion;

    MekanismControlProvider(String providerId, String targetModId, String adapterVersion,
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
        // TODO: check a Mekanism block entity type once target classes can be imported.
        return false;
    }

    @Override
    public List<ControlDescriptor> describe(MachineContext context) {
        // TODO: return side/eject/strict-input descriptors.
        return List.of();
    }

    @Override
    public ControlResult invoke(MachineContext context, String controlId,
                                ControlAction action, Map<String, Object> arguments) {
        return ControlResult.fail("COMPAT_MEKANISM_UNIMPLEMENTED",
                "Mekanism Forge 1.21.1 adapter is a compile skeleton");
    }

    @Override
    public void onSessionClosed(UUID actorId) {
        // No per-session state yet.
    }
}
