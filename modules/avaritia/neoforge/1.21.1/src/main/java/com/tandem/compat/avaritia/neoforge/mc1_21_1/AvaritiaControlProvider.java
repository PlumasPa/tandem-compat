package com.tandem.compat.avaritia.neoforge.mc1_21_1;

import com.tandem.api.ControlAction;
import com.tandem.api.ControlDescriptor;
import com.tandem.api.ControlKind;
import com.tandem.api.ControlResult;
import com.tandem.api.MachineContext;
import com.tandem.api.MachineControlProvider;
import committee.nova.mods.avaritia.api.iface.ITileIO;
import committee.nova.mods.avaritia.common.tile.InfinityChestTile;
import committee.nova.mods.avaritia.common.tile.NeutronCollectorTile;
import committee.nova.mods.avaritia.common.tile.NeutronCompressorTile;
import committee.nova.mods.avaritia.common.tile.TesseractTile;
import committee.nova.mods.avaritia.common.tile.TierCraftTile;
import committee.nova.mods.avaritia.core.io.SideConfiguration;
import committee.nova.mods.avaritia.init.registry.enums.CollectorTier;
import committee.nova.mods.avaritia.init.registry.enums.CompressorTier;
import net.minecraft.core.Direction;
import net.minecraft.world.level.block.entity.BlockEntity;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;

/**
 * Tandem controls for Re:Avaritia 1.4.x on NeoForge 1.21.1 (mod id {@code avaritia}).
 *
 * <p>The upstream Avaritia line has no 1.21.1 release; Re:Avaritia and AvaritiaNeo both
 * declare mod id {@code avaritia}. This adapter targets Re:Avaritia 1.4.5 because it
 * publishes the public {@link ITileIO} / {@link SideConfiguration} API used here.
 * AvaritiaNeo exposes no equivalent server-side side/recipe API, so it is not a second
 * compile target in the same module.</p>
 *
 * <p>Controls are public methods only: neutron compressor recipe lock/clear/tier,
 * collector tier, per-side IO modes, infinity chest lock/filter/sort, tesseract
 * lock/filter/sort/crafting mode, and the tier craft table's tier indicator.</p>
 */
final class AvaritiaControlProvider implements MachineControlProvider {
    private static final String PREFIX = "avaritia.";
    private static final String SIDE_PREFIX = PREFIX + "side.";
    private static final String COMPRESSOR_LOCK = PREFIX + "compressor.lock";
    private static final String COMPRESSOR_CLEAR = PREFIX + "compressor.clear";
    private static final String COMPRESSOR_TIER = PREFIX + "compressor.tier";
    private static final String COLLECTOR_TIER = PREFIX + "collector.tier";
    private static final String CHEST_LOCKED = PREFIX + "chest.locked";
    private static final String CHEST_FILTER = PREFIX + "chest.filter";
    private static final String CHEST_SORT = PREFIX + "chest.sort";
    private static final String TESSERACT_LOCKED = PREFIX + "tesseract.locked";
    private static final String TESSERACT_FILTER = PREFIX + "tesseract.filter";
    private static final String TESSERACT_SORT = PREFIX + "tesseract.sort";
    private static final String TESSERACT_CRAFTING = PREFIX + "tesseract.crafting_mode";
    private static final String CRAFT_TIER = PREFIX + "craft_table.tier";

    private static final Set<ControlAction> TOGGLE_ACTIONS =
            Set.of(ControlAction.CLICK, ControlAction.SET_VALUE, ControlAction.SELECT);
    private static final Set<ControlAction> VALUE_ACTIONS =
            Set.of(ControlAction.SET_VALUE, ControlAction.SUBMIT, ControlAction.SELECT,
                    ControlAction.INCREMENT, ControlAction.DECREMENT);
    private static final List<String> SIDE_MODES = new ArrayList<>();

    static {
        for (SideConfiguration.SideMode mode : SideConfiguration.SideMode.values()) {
            SIDE_MODES.add(mode.getName());
        }
    }

    private final String providerId;
    private final String targetModId;
    private final String adapterVersion;
    private final String compiledApiVersion;

    AvaritiaControlProvider(String providerId, String targetModId, String adapterVersion,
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
        BlockEntity blockEntity = context.blockEntity(BlockEntity.class);
        return blockEntity instanceof ITileIO
                || blockEntity instanceof InfinityChestTile
                || blockEntity instanceof TesseractTile
                || blockEntity instanceof TierCraftTile;
    }

    @Override
    public List<ControlDescriptor> describe(MachineContext context) {
        BlockEntity blockEntity = context.blockEntity(BlockEntity.class);
        if (blockEntity == null) {
            return List.of();
        }
        List<ControlDescriptor> controls = new ArrayList<>();
        if (blockEntity instanceof ITileIO tileIO) {
            SideConfiguration configuration = tileIO.getSideConfiguration();
            for (Direction side : Direction.values()) {
                String value = configuration == null ? "off"
                        : configuration.getSideMode(side).getName();
                Map<String, String> metadata = new LinkedHashMap<>();
                metadata.put("value", value);
                metadata.put("options", String.join(",", SIDE_MODES));
                metadata.put("side", side.getName());
                metadata.put("scope", "side");
                controls.add(new ControlDescriptor(SIDE_PREFIX + side.getName(),
                        "Side " + side.getName(), ControlKind.DROPDOWN, VALUE_ACTIONS,
                        configuration != null, false, metadata));
            }
        }

        if (blockEntity instanceof NeutronCompressorTile compressor) {
            Map<String, String> lock = new LinkedHashMap<>();
            lock.put("value", Boolean.toString(compressor.isRecipeLocked()));
            lock.put("options", "true,false");
            lock.put("recipe", compressor.hasRecipe()
                    ? compressor.getActiveRecipe().getClass().getSimpleName() : "none");
            controls.add(new ControlDescriptor(COMPRESSOR_LOCK, "Lock current recipe",
                    ControlKind.TOGGLE, TOGGLE_ACTIONS, compressor.hasRecipe(), false, lock));
            controls.add(new ControlDescriptor(COMPRESSOR_CLEAR, "Clear input materials",
                    ControlKind.BUTTON, Set.of(ControlAction.CLICK),
                    compressor.getMaterialCount() > 0, true, Map.of()));
            controls.add(tierControl(COMPRESSOR_TIER, "Compressor tier",
                    compressor.getTier().name(), names(CompressorTier.values()), false));
        }

        if (blockEntity instanceof NeutronCollectorTile collector) {
            controls.add(tierControl(COLLECTOR_TIER, "Collector tier",
                    collector.getTier().name(), names(CollectorTier.values()), false));
        }

        if (blockEntity instanceof InfinityChestTile chest) {
            controls.add(toggle(CHEST_LOCKED, "Chest locked", chest.isLocked()));
            controls.add(text(CHEST_FILTER, "Chest filter", chest.getFilter()));
            controls.add(new ControlDescriptor(CHEST_SORT, "Chest sort mode",
                    ControlKind.SLIDER, VALUE_ACTIONS, true, false,
                    sortMetadata(chest.getSortType())));
        }

        if (blockEntity instanceof TesseractTile tesseract) {
            controls.add(toggle(TESSERACT_LOCKED, "Tesseract locked", tesseract.isLocked()));
            controls.add(toggle(TESSERACT_CRAFTING, "Crafting mode", tesseract.isCraftingMode()));
            controls.add(text(TESSERACT_FILTER, "Tesseract filter", tesseract.getFilter()));
            controls.add(new ControlDescriptor(TESSERACT_SORT, "Tesseract sort mode",
                    ControlKind.SLIDER, VALUE_ACTIONS, true, false,
                    sortMetadata(tesseract.getSortType())));
        }

        if (blockEntity instanceof TierCraftTile craftTile) {
            Map<String, String> metadata = new LinkedHashMap<>();
            metadata.put("value", craftTile.tier == null ? "unknown" : craftTile.tier.name());
            metadata.put("readonly", "true");
            controls.add(new ControlDescriptor(CRAFT_TIER, "Tier craft table",
                    ControlKind.INDICATOR, Set.of(), false, false, metadata));
        }
        return List.copyOf(controls);
    }

    @Override
    public ControlResult invoke(MachineContext context, String controlId, ControlAction action,
                                Map<String, Object> arguments) {
        ControlResult guard = ServerGuard.verify(context);
        if (guard != null) {
            return guard;
        }
        Map<String, Object> args = arguments == null ? Map.of() : arguments;
        BlockEntity blockEntity = context.blockEntity(BlockEntity.class);
        if (blockEntity == null) {
            return ControlResult.fail("AVARITIA_NO_BLOCK_ENTITY", "Block position has no Avaritia block entity");
        }

        try {
            if (controlId.startsWith(SIDE_PREFIX) && blockEntity instanceof ITileIO tileIO) {
                return invokeSide(tileIO, controlId.substring(SIDE_PREFIX.length()), args);
            }
            if (COMPRESSOR_LOCK.equals(controlId) && blockEntity instanceof NeutronCompressorTile compressor) {
                return invokeCompressorLock(compressor, args);
            }
            if (COMPRESSOR_CLEAR.equals(controlId) && blockEntity instanceof NeutronCompressorTile compressor) {
                int count = compressor.getMaterialCount();
                compressor.clearMaterials();
                compressor.setChanged();
                return ControlResult.ok("cleared " + count + " input items",
                        Map.of("cleared", count));
            }
            if (COMPRESSOR_TIER.equals(controlId) && blockEntity instanceof NeutronCompressorTile compressor) {
                CompressorTier tier = enumByName(CompressorTier.class, firstString(args, "value", "tier", "text"));
                if (tier == null) {
                    return ControlResult.fail("BAD_VALUE", "Unknown compressor tier");
                }
                compressor.setTier(tier);
                compressor.setChanged();
                return ControlResult.ok("compressor tier -> " + tier.name(),
                        Map.of("value", tier.name()));
            }
            if (COLLECTOR_TIER.equals(controlId) && blockEntity instanceof NeutronCollectorTile collector) {
                CollectorTier tier = enumByName(CollectorTier.class, firstString(args, "value", "tier", "text"));
                if (tier == null) {
                    return ControlResult.fail("BAD_VALUE", "Unknown collector tier");
                }
                collector.setTier(tier);
                collector.setChanged();
                return ControlResult.ok("collector tier -> " + tier.name(),
                        Map.of("value", tier.name()));
            }
            if (blockEntity instanceof InfinityChestTile chest) {
                ControlResult result = invokeChest(chest, controlId, args);
                if (result != null) {
                    return result;
                }
            }
            if (blockEntity instanceof TesseractTile tesseract) {
                ControlResult result = invokeTesseract(tesseract, controlId, args);
                if (result != null) {
                    return result;
                }
            }
            if (CRAFT_TIER.equals(controlId)) {
                return ControlResult.fail("AVARITIA_READ_ONLY",
                        "The tier craft table tier is an indicator, not a mutable control");
            }
        } catch (RuntimeException error) {
            return ControlResult.fail("AVARITIA_ERROR",
                    error.getClass().getSimpleName()
                            + (error.getMessage() == null ? "" : ": " + error.getMessage()));
        }
        return ControlResult.fail("UNKNOWN_CONTROL", "Unknown Avaritia control '" + controlId + "'");
    }

    private ControlResult invokeSide(ITileIO tileIO, String sideName, Map<String, Object> args) {
        Direction side = Direction.byName(sideName);
        if (side == null) {
            return ControlResult.fail("UNKNOWN_SIDE", "Unknown side '" + sideName + "'");
        }
        SideConfiguration configuration = tileIO.getSideConfiguration();
        if (configuration == null) {
            return ControlResult.fail("AVARITIA_NO_SIDE_CONFIG",
                    "Block entity has no side configuration");
        }
        String text = firstString(args, "value", "mode", "text");
        SideConfiguration.SideMode mode = SideConfiguration.SideMode.fromName(text);
        if (mode == null) {
            return ControlResult.fail("BAD_VALUE", "Unknown side mode '" + text + "'");
        }
        configuration.setSideMode(side, mode);
        tileIO.setSideConfiguration(configuration);
        tileIO.setIOChange();
        ((BlockEntity) tileIO).setChanged();
        Map<String, Object> data = new LinkedHashMap<>();
        data.put("side", side.getName());
        data.put("value", mode.getName());
        return ControlResult.ok("side " + side.getName() + " -> " + mode.getName(), data);
    }

    private ControlResult invokeCompressorLock(NeutronCompressorTile compressor,
                                               Map<String, Object> args) {
        Boolean desired = desiredBoolean(args, compressor.isRecipeLocked());
        if (desired == null) {
            return ControlResult.fail("BAD_VALUE", "Expected true/false for recipe lock");
        }
        if (desired && !compressor.hasRecipe()) {
            return ControlResult.fail("AVARITIA_NO_RECIPE",
                    "No active compressor recipe to lock");
        }
        compressor.setRecipeLock(desired, compressor.getActiveRecipe());
        compressor.setChanged();
        return ControlResult.ok("recipe lock -> " + desired, Map.of("value", desired));
    }

    private ControlResult invokeChest(InfinityChestTile chest, String controlId,
                                      Map<String, Object> args) {
        if (CHEST_LOCKED.equals(controlId)) {
            Boolean desired = desiredBoolean(args, chest.isLocked());
            if (desired == null) {
                return ControlResult.fail("BAD_VALUE", "Expected true/false for chest lock");
            }
            chest.setLocked(desired);
            chest.setChanged();
            return ControlResult.ok("chest lock -> " + desired, Map.of("value", desired));
        }
        if (CHEST_FILTER.equals(controlId)) {
            String filter = firstString(args, "value", "filter", "text");
            chest.setFilter(filter == null ? "" : filter);
            chest.setChanged();
            return ControlResult.ok("chest filter updated", Map.of("value", String.valueOf(filter)));
        }
        if (CHEST_SORT.equals(controlId)) {
            Integer sort = intArg(args, "value", "sort");
            if (sort == null || sort < 0 || sort > 255) {
                return ControlResult.fail("BAD_VALUE", "Sort mode must be 0..255");
            }
            chest.setSortType(sort.byteValue());
            chest.setChanged();
            return ControlResult.ok("chest sort -> " + sort, Map.of("value", sort));
        }
        return null;
    }

    private ControlResult invokeTesseract(TesseractTile tesseract, String controlId,
                                          Map<String, Object> args) {
        if (TESSERACT_LOCKED.equals(controlId)) {
            Boolean desired = desiredBoolean(args, tesseract.isLocked());
            if (desired == null) {
                return ControlResult.fail("BAD_VALUE", "Expected true/false for tesseract lock");
            }
            tesseract.setLocked(desired);
            tesseract.setChanged();
            return ControlResult.ok("tesseract lock -> " + desired, Map.of("value", desired));
        }
        if (TESSERACT_CRAFTING.equals(controlId)) {
            Boolean desired = desiredBoolean(args, tesseract.isCraftingMode());
            if (desired == null) {
                return ControlResult.fail("BAD_VALUE", "Expected true/false for crafting mode");
            }
            tesseract.setCraftingMode(desired);
            tesseract.setChanged();
            return ControlResult.ok("crafting mode -> " + desired, Map.of("value", desired));
        }
        if (TESSERACT_FILTER.equals(controlId)) {
            String filter = firstString(args, "value", "filter", "text");
            tesseract.setFilter(filter == null ? "" : filter);
            tesseract.setChanged();
            return ControlResult.ok("tesseract filter updated",
                    Map.of("value", String.valueOf(filter)));
        }
        if (TESSERACT_SORT.equals(controlId)) {
            Integer sort = intArg(args, "value", "sort");
            if (sort == null || sort < 0 || sort > 255) {
                return ControlResult.fail("BAD_VALUE", "Sort mode must be 0..255");
            }
            tesseract.setSortType(sort.byteValue());
            tesseract.setChanged();
            return ControlResult.ok("tesseract sort -> " + sort, Map.of("value", sort));
        }
        return null;
    }

    private static ControlDescriptor toggle(String id, String label, boolean value) {
        Map<String, String> metadata = new LinkedHashMap<>();
        metadata.put("value", Boolean.toString(value));
        metadata.put("options", "true,false");
        return new ControlDescriptor(id, label, ControlKind.TOGGLE, TOGGLE_ACTIONS, true,
                false, metadata);
    }

    private static ControlDescriptor text(String id, String label, String value) {
        Map<String, String> metadata = new LinkedHashMap<>();
        metadata.put("value", value == null ? "" : value);
        return new ControlDescriptor(id, label, ControlKind.TEXT_FIELD, VALUE_ACTIONS, true,
                false, metadata);
    }

    private static ControlDescriptor tierControl(String id, String label, String value,
                                                 List<String> options, boolean destructive) {
        Map<String, String> metadata = new LinkedHashMap<>();
        metadata.put("value", value);
        metadata.put("options", String.join(",", options));
        return new ControlDescriptor(id, label, ControlKind.DROPDOWN, VALUE_ACTIONS, true,
                destructive, metadata);
    }

    private static Map<String, String> sortMetadata(byte value) {
        Map<String, String> metadata = new LinkedHashMap<>();
        metadata.put("value", Byte.toString(value));
        metadata.put("min", "0");
        metadata.put("max", "255");
        return metadata;
    }

    private static List<String> names(Enum<?>[] values) {
        List<String> result = new ArrayList<>();
        for (Enum<?> value : values) {
            result.add(value.name());
        }
        return result;
    }

    private static <E extends Enum<E>> E enumByName(Class<E> type, String name) {
        if (name == null) {
            return null;
        }
        for (E value : type.getEnumConstants()) {
            if (value.name().equalsIgnoreCase(name.trim())) {
                return value;
            }
        }
        return null;
    }

    private static Boolean desiredBoolean(Map<String, Object> args, boolean current) {
        Object raw = null;
        for (String key : List.of("value", "enabled", "state", "text", "mode")) {
            if (args.containsKey(key)) {
                raw = args.get(key);
                break;
            }
        }
        if (raw == null) {
            return !current;
        }
        if (raw instanceof Boolean bool) {
            return bool;
        }
        if (raw instanceof Number number) {
            return number.intValue() != 0;
        }
        String text = String.valueOf(raw).trim().toLowerCase(Locale.ROOT);
        if (text.isEmpty() || "toggle".equals(text) || "cycle".equals(text)) {
            return !current;
        }
        if ("true".equals(text) || "on".equals(text) || "yes".equals(text)
                || "1".equals(text) || "enable".equals(text) || "enabled".equals(text)) {
            return true;
        }
        if ("false".equals(text) || "off".equals(text) || "no".equals(text)
                || "0".equals(text) || "disable".equals(text) || "disabled".equals(text)) {
            return false;
        }
        return null;
    }

    private static Integer intArg(Map<String, Object> args, String... keys) {
        for (String key : keys) {
            Object raw = args.get(key);
            if (raw instanceof Number number) {
                return number.intValue();
            }
            if (raw != null) {
                try {
                    return Integer.parseInt(String.valueOf(raw).trim());
                } catch (NumberFormatException ignored) {
                    // Try the next key.
                }
            }
        }
        return null;
    }

    private static String firstString(Map<String, Object> args, String... keys) {
        for (String key : keys) {
            Object value = args.get(key);
            if (value != null) {
                return String.valueOf(value);
            }
        }
        return null;
    }
}
