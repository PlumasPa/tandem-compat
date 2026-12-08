package com.tandem.compat.croptopia.neoforge.mc1_21_1;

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
 * Tandem status provider for Croptopia (4.x, NeoForge 1.21.1).
 *
 * <p>Croptopia is a <strong>NO_GUI</strong> mod: it adds crops, food and world interactions, but no
 * block entity or container menu. Its crafting/smelting recipes are normal
 * {@code RecipeManager} recipes, so Tandem core already indexes them without help. This adapter
 * therefore exposes a read-only status indicator plus registry counts and fabricates no buttons,
 * slots, text fields or fake menu controls. Placement and harvesting remain ordinary world
 * actions.</p>
 *
 * <p>This module intentionally has no compile-only target jar: it names no Croptopia class. If a
 * future version adds a real menu, a new provider should be added rather than extending this
 * status one.</p>
 */
final class CroptopiaStatusProvider implements MachineControlProvider {
    private static final String PREFIX = "croptopia.";
    private static final String STATUS = PREFIX + "status";
    private static final String ITEMS = PREFIX + "registry.items";
    private static final String BLOCKS = PREFIX + "registry.blocks";

    private final String providerId;
    private final String targetModId;
    private final String adapterVersion;
    private final String compiledApiVersion;

    CroptopiaStatusProvider(String providerId, String targetModId, String adapterVersion,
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
        status.put("note", "Croptopia has no block-entity or container menu; recipes, placement "
                + "and harvesting use normal game mechanics");
        ControlDescriptor statusControl = new ControlDescriptor(STATUS,
                "Croptopia GUI status", ControlKind.INDICATOR, Set.of(), true, false, status);

        return List.of(statusControl,
                new ControlDescriptor(ITEMS, "Croptopia item count", ControlKind.INDICATOR,
                        Set.of(), true, false, count("items", countItems())),
                new ControlDescriptor(BLOCKS, "Croptopia block count", ControlKind.INDICATOR,
                        Set.of(), true, false, count("blocks", countBlocks())));
    }

    @Override
    public ControlResult invoke(MachineContext context, String controlId, ControlAction action,
                                Map<String, Object> arguments) {
        ControlResult guard = ServerGuard.verify(context);
        if (guard != null) {
            return guard;
        }
        if (STATUS.equals(controlId) || ITEMS.equals(controlId) || BLOCKS.equals(controlId)) {
            return ControlResult.fail("READ_ONLY", "Croptopia exposes no operable GUI controls");
        }
        return ControlResult.fail("NO_GUI",
                "Croptopia has no operable GUI; use normal item, block and recipe actions");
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
