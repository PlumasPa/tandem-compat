package com.tandem.compat.mysticalagradditions.neoforge.mc1_21_1;

import com.tandem.api.ControlAction;
import com.tandem.api.ControlDescriptor;
import com.tandem.api.ControlKind;
import com.tandem.api.ControlResult;
import com.tandem.api.MachineContext;
import com.tandem.api.MachineControlProvider;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.ResourceLocation;

import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;

/**
 * Tandem status provider for Mystical Agradditions (8.x, NeoForge 1.21.1).
 *
 * <p>Mystical Agradditions is a <strong>NO_GUI</strong> add-on: it adds crops, essences, items and
 * recipes but no block entity or container menu. Its recipes are normal datapack recipes, so
 * Tandem core already indexes them. This adapter exposes only a read-only status indicator and
 * registry counts; it does not fabricate slots or buttons.</p>
 */
final class MysticalAgradditionsStatusProvider implements MachineControlProvider {
    private static final String PREFIX = "mysticalagradditions.";
    private static final String STATUS = PREFIX + "status";
    private static final String ITEMS = PREFIX + "registry.items";
    private static final String BLOCKS = PREFIX + "registry.blocks";

    private final String providerId;
    private final String targetModId;
    private final String adapterVersion;
    private final String compiledApiVersion;

    MysticalAgradditionsStatusProvider(String providerId, String targetModId,
                                       String adapterVersion, String compiledApiVersion) {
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
        if (context == null) {
            return false;
        }
        return belongs(context.blockId()) || belongs(context.blockEntityTypeId())
                || belongs(context.menuType());
    }

    @Override
    public List<ControlDescriptor> describe(MachineContext context) {
        if (context == null || !supports(context)) {
            return List.of();
        }
        Map<String, String> status = new LinkedHashMap<>();
        status.put("value", "NO_GUI");
        status.put("status", "NO_GUI");
        status.put("gui", "false");
        status.put("note", "Mystical Agradditions has no block-entity or container menu; crops, "
                + "items and recipes use normal game mechanics");
        ControlDescriptor statusControl = new ControlDescriptor(STATUS,
                "Mystical Agradditions GUI status", ControlKind.INDICATOR, Set.of(), true, false,
                status);

        return List.of(statusControl,
                new ControlDescriptor(ITEMS, "Mystical Agradditions item count",
                        ControlKind.INDICATOR, Set.of(), true, false, count("items", countItems())),
                new ControlDescriptor(BLOCKS, "Mystical Agradditions block count",
                        ControlKind.INDICATOR, Set.of(), true, false, count("blocks", countBlocks())));
    }

    @Override
    public ControlResult invoke(MachineContext context, String controlId, ControlAction action,
                                Map<String, Object> arguments) {
        ControlResult guard = ServerGuard.verify(context);
        if (guard != null) {
            return guard;
        }
        if (STATUS.equals(controlId) || ITEMS.equals(controlId) || BLOCKS.equals(controlId)) {
            return ControlResult.fail("READ_ONLY",
                    "Mystical Agradditions exposes no operable GUI controls");
        }
        return ControlResult.fail("NO_GUI",
                "Mystical Agradditions has no operable GUI; use normal item, block and recipe "
                        + "actions");
    }

    private boolean belongs(String id) {
        if (id == null || id.isBlank()) {
            return false;
        }
        ResourceLocation key = ResourceLocation.tryParse(id);
        return key != null && targetModId.equals(key.getNamespace());
    }

    private long countItems() {
        return BuiltInRegistries.ITEM.keySet().stream()
                .filter(key -> targetModId.equals(key.getNamespace()))
                .count();
    }

    private long countBlocks() {
        return BuiltInRegistries.BLOCK.keySet().stream()
                .filter(key -> targetModId.equals(key.getNamespace()))
                .count();
    }

    private static Map<String, String> count(String unit, long value) {
        Map<String, String> metadata = new LinkedHashMap<>();
        metadata.put("value", Long.toString(value));
        metadata.put("unit", unit);
        return metadata;
    }
}
