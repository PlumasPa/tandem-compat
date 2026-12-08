package com.tandem.compat.mysticalagradditions.neoforge.mc1_21_1;

import com.blakebr0.mysticalagradditions.block.InfusedFarmlandBlock;
import com.blakebr0.mysticalagriculture.api.crop.Crop;
import com.blakebr0.mysticalagriculture.api.crop.CropTier;
import com.blakebr0.mysticalagriculture.block.MysticalCropBlock;
import com.tandem.api.ControlAction;
import com.tandem.api.ControlCodes;
import com.tandem.api.ControlDescriptor;
import com.tandem.api.ControlKind;
import com.tandem.api.ControlResult;
import com.tandem.api.MachineContext;
import com.tandem.api.MachineControlProvider;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.CropBlock;
import net.minecraft.world.level.block.FarmBlock;
import net.minecraft.world.level.block.state.BlockState;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;

/**
 * Tandem controls for Mystical Agradditions 8.x (NeoForge 1.21.1).
 *
 * <p>Mystical Agradditions is a crop/farmland expansion rather than a machine mod. This adapter
 * therefore exposes:</p>
 * <ul>
 *   <li>infused farmland status (tier, moisture, fertility), and</li>
 *   <li>the same crop/soil status and guarded harvest action as the Mystical Agriculture adapter,
 *       restricted to crops whose registry namespace is {@code mysticalagradditions}.</li>
 * </ul>
 *
 * <p>Both blocks are public block APIs; no GUI or NBT is involved. Mystical Agradditions has no
 * machines in 8.0.x.</p>
 */
final class MysticalAgradditionsControlProvider implements MachineControlProvider {
    private static final Logger LOG =
            LoggerFactory.getLogger("tandem-compat/mysticalagradditions");
    private static final String MOD_ID = "mysticalagradditions";
    private static final String PREFIX = MOD_ID + ".";
    private static final String FARMLAND_STATUS = PREFIX + "farmland.status";
    private static final String CROP_STATUS = PREFIX + "crop.status";
    private static final String CROP_HARVEST = PREFIX + "crop.harvest";

    private final String providerId;
    private final String targetModId;
    private final String adapterVersion;
    private final String compiledApiVersion;

    MysticalAgradditionsControlProvider(String providerId, String targetModId,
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
        try {
            BlockState state = state(context);
            if (state == null) {
                return false;
            }
            return state.getBlock() instanceof InfusedFarmlandBlock || ownedCrop(context) != null;
        } catch (Throwable t) {
            LOG.debug("supports() failed for {}", context.posString(), t);
            return false;
        }
    }

    @Override
    public List<ControlDescriptor> describe(MachineContext context) {
        if (context == null) {
            return List.of();
        }
        try {
            List<ControlDescriptor> controls = new ArrayList<>();
            BlockState state = state(context);
            if (state == null) {
                return List.of();
            }
            if (state.getBlock() instanceof InfusedFarmlandBlock farmland) {
                describeFarmland(controls, context, state, farmland);
            } else {
                MysticalCropBlock crop = ownedCrop(context);
                if (crop != null) {
                    describeCrop(controls, context, crop);
                }
            }
            return List.copyOf(controls);
        } catch (Throwable t) {
            LOG.warn("describe() failed for {}; returning no controls", context.posString(), t);
            return List.of();
        }
    }

    @Override
    public ControlResult invoke(MachineContext context, String controlId, ControlAction action,
                                Map<String, Object> arguments) {
        return ControlRunner.run(providerId, context, controlId, action, () -> {
            if (context == null || controlId == null) {
                return ControlResult.fail(ControlCodes.INVALID_ARGS,
                        "A context and control id are required");
            }
            if (FARMLAND_STATUS.equals(controlId) || CROP_STATUS.equals(controlId)) {
                return ControlResult.fail(ControlCodes.READ_ONLY,
                        "Control '" + controlId + "' is read-only");
            }
            if (CROP_HARVEST.equals(controlId)) {
                return harvestCrop(context);
            }
            if (controlId.startsWith(PREFIX)) {
                return ControlResult.fail("GUI_UNSUPPORTED",
                        "Control '" + controlId + "' has no public server-side API in Mystical"
                                + " Agradditions 8.0.x");
            }
            return ControlResult.fail(ControlCodes.CONTROL_NOT_FOUND,
                    "Unknown Mystical Agradditions control '" + controlId + "'");
        });
    }

    private void describeFarmland(List<ControlDescriptor> controls, MachineContext context,
                                  BlockState state, InfusedFarmlandBlock farmland) {
        ServerLevel level = context.level(ServerLevel.class);
        BlockPos pos = new BlockPos(context.x(), context.y(), context.z());
        CropTier tier = farmland.getTier();
        int moisture = state.getOptionalValue(FarmBlock.MOISTURE).orElse(0);
        controls.add(indicator(FARMLAND_STATUS, "Infused farmland", meta(
                "block", blockId(state.getBlock()),
                "tier", tier == null ? "unknown" : tier.getName(),
                "tier_value", tier == null ? 0 : tier.getValue(),
                "moisture", moisture,
                "max_moisture", 7,
                "fertile", level != null && farmland.isFertile(state, level, pos))));
    }

    private void describeCrop(List<ControlDescriptor> controls, MachineContext context,
                              MysticalCropBlock cropBlock) {
        ServerLevel level = context.level(ServerLevel.class);
        if (level == null) {
            return;
        }
        BlockPos pos = new BlockPos(context.x(), context.y(), context.z());
        BlockState state = level.getBlockState(pos);
        if (!(state.getBlock() instanceof CropBlock crop)) {
            return;
        }
        Crop definition = cropBlock.getCrop();
        int age = crop.getAge(state);
        int maxAge = crop.getMaxAge();
        BlockState soil = level.getBlockState(pos.below());
        CropTier tier = definition == null ? null : definition.getTier();
        boolean effectiveSoil = tier != null && tier.isEffectiveFarmland(soil.getBlock());
        Map<String, String> status = meta(
                "crop", definition == null ? context.blockId() : definition.getId().toString(),
                "name", definition == null ? "unknown" : definition.getName(),
                "tier", tier == null ? "unknown" : tier.getName(),
                "tier_value", tier == null ? 0 : tier.getValue(),
                "age", age,
                "max_age", maxAge,
                "mature", age >= maxAge,
                "soil", blockId(soil.getBlock()),
                "soil_effective", effectiveSoil,
                "seed", definition == null || definition.getSeedsItem() == null
                        ? "none" : itemId(new ItemStack(definition.getSeedsItem())),
                "essence", definition == null || definition.getEssenceItem() == null
                        ? "none" : itemId(new ItemStack(definition.getEssenceItem())),
                "crux", definition == null || definition.getCruxBlock() == null
                        ? "none" : blockId(definition.getCruxBlock()),
                "secondary_chance", definition == null ? 0.0D
                        : definition.getBaseSecondaryChance());
        controls.add(indicator(CROP_STATUS, "Agradditions crop", status));
        controls.add(new ControlDescriptor(CROP_HARVEST, "Harvest Agradditions crop",
                ControlKind.BUTTON, Set.of(ControlAction.CLICK), age >= maxAge, true,
                meta("value", false,
                        "enabled", age >= maxAge,
                        "mature", age >= maxAge,
                        "crop", status.get("crop"),
                        "tooltip", "Breaks the mature crop with normal loot drops")));
    }

    private ControlResult harvestCrop(MachineContext context) {
        ServerLevel level = context.level(ServerLevel.class);
        if (level == null) {
            return ControlResult.fail("NO_LEVEL", "No server level in context");
        }
        BlockPos pos = new BlockPos(context.x(), context.y(), context.z());
        BlockState state = level.getBlockState(pos);
        if (!(state.getBlock() instanceof MysticalCropBlock cropBlock)) {
            return ControlResult.fail("NOT_A_CROP", "Target block is not a Mystical crop");
        }
        if (cropBlock.getCrop() == null || !MOD_ID.equals(cropBlock.getCrop().getModId())) {
            return ControlResult.fail("NOT_OWNED_CROP",
                    "Crop belongs to another mod's Mystical Agriculture add-on");
        }
        CropBlock crop = cropBlock;
        int age = crop.getAge(state);
        int maxAge = crop.getMaxAge();
        if (age < maxAge) {
            return ControlResult.fail("CROP_NOT_MATURE",
                    "Crop is not mature (" + age + "/" + maxAge + ")");
        }
        ServerPlayer player = ServerGuard.actor(context, level);
        List<ItemStack> drops = Block.getDrops(state, level, pos, null, player,
                player == null ? ItemStack.EMPTY : player.getMainHandItem());
        boolean removed = level.destroyBlock(pos, true, player);
        if (!removed) {
            return ControlResult.fail("HARVEST_FAILED", "The crop block could not be removed");
        }
        return ControlResult.ok("harvested Agradditions crop", data(
                "crop", cropBlock.getCrop() == null ? context.blockId()
                        : cropBlock.getCrop().getId().toString(),
                "age", age,
                "drops", describeDrops(drops)));
    }

    private BlockState state(MachineContext context) {
        ServerLevel level = context.level(ServerLevel.class);
        if (level == null) {
            return null;
        }
        BlockPos pos = new BlockPos(context.x(), context.y(), context.z());
        return level.isLoaded(pos) ? level.getBlockState(pos) : null;
    }

    private MysticalCropBlock ownedCrop(MachineContext context) {
        BlockState state = state(context);
        if (state == null || !(state.getBlock() instanceof MysticalCropBlock cropBlock)) {
            return null;
        }
        Crop crop = cropBlock.getCrop();
        return crop != null && MOD_ID.equals(crop.getModId()) ? cropBlock : null;
    }

    private static ControlDescriptor indicator(String id, String label,
                                               Map<String, String> metadata) {
        return new ControlDescriptor(id, label, ControlKind.INDICATOR, Set.of(),
                true, false, metadata);
    }

    private static Map<String, String> meta(Object... values) {
        Map<String, String> metadata = new LinkedHashMap<>();
        for (int i = 0; i + 1 < values.length; i += 2) {
            metadata.put(String.valueOf(values[i]), String.valueOf(values[i + 1]));
        }
        return metadata;
    }

    private static Map<String, Object> data(Object... values) {
        Map<String, Object> metadata = new LinkedHashMap<>();
        for (int i = 0; i + 1 < values.length; i += 2) {
            metadata.put(String.valueOf(values[i]), values[i + 1]);
        }
        return metadata;
    }

    private static String itemId(ItemStack stack) {
        return stack == null || stack.isEmpty() ? "empty"
                : BuiltInRegistries.ITEM.getKey(stack.getItem()).toString();
    }

    private static String blockId(Block block) {
        return block == null ? "unknown" : BuiltInRegistries.BLOCK.getKey(block).toString();
    }

    private static String describeDrops(List<ItemStack> drops) {
        if (drops == null || drops.isEmpty()) {
            return "none";
        }
        List<String> parts = new ArrayList<>();
        for (ItemStack stack : drops) {
            if (stack != null && !stack.isEmpty()) {
                parts.add(stack.getCount() + "x " + itemId(stack));
            }
        }
        return String.join(",", parts);
    }
}
