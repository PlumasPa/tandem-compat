package com.tandem.compat.ae2.forge.mc1_21_1;

import com.tandem.api.ControlAction;
import com.tandem.api.ControlDescriptor;
import com.tandem.api.ControlResult;
import com.tandem.api.MachineContext;
import com.tandem.api.MachineControlProvider;

import java.util.List;
import java.util.Map;
import java.util.UUID;

/**
 * Compile-skeleton provider for AE2 parts and machines.
 *
 * <p>It intentionally claims no machine. The semantic implementation is deferred until a
 * loadable Forge 1.21.1 AE2 artifact exists. Planned control surface (mirrors the build-verified
 * NeoForge adapter, not yet validated on Forge):</p>
 *
 * <ul>
 *   <li>{@code ae2.filter.<n>} — import/export/storage bus filter slots</li>
 *   <li>{@code ae2.setting.<name>} — part settings</li>
 *   <li>{@code ae2.setting.<side>.<name>} — disambiguated settings on duplicate names</li>
 * </ul>
 *
 * <p>The NeoForge implementation reaches these through the public {@code IPartHost} /
 * {@code IConfigInvHost} / {@code IConfigurableObject} API. Verify the same public surface in the
 * Forge artifact before adding imports.</p>
 */
final class Ae2ControlProvider implements MachineControlProvider {
    private final String providerId;
    private final String targetModId;
    private final String adapterVersion;
    private final String compiledApiVersion;

    Ae2ControlProvider(String providerId, String targetModId, String adapterVersion,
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
        // TODO: check an AE2 part/cable bus once target classes can be imported.
        return false;
    }

    @Override
    public List<ControlDescriptor> describe(MachineContext context) {
        // TODO: return filter and setting descriptors.
        return List.of();
    }

    @Override
    public ControlResult invoke(MachineContext context, String controlId,
                                ControlAction action, Map<String, Object> arguments) {
        return ControlResult.fail("COMPAT_AE2_UNIMPLEMENTED",
                "AE2 Forge 1.21.1 adapter is a compile skeleton");
    }

    @Override
    public void onSessionClosed(UUID actorId) {
        // No per-session state yet.
    }
}
