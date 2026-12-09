package com.tandem.compat.blood_magic.forge.mc1_20_1;

import com.tandem.api.ControlAction;
import com.tandem.api.ControlDescriptor;
import com.tandem.api.ControlKind;
import com.tandem.api.ControlResult;
import com.tandem.api.MachineContext;
import com.tandem.api.MachineControlProvider;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.Container;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import wayoftime.bloodmagic.api.compat.EnumDemonWillType;
import wayoftime.bloodmagic.common.tile.TileAlchemyArray;
import wayoftime.bloodmagic.common.tile.TileAltar;
import wayoftime.bloodmagic.common.tile.TileDemonCrucible;
import wayoftime.bloodmagic.common.tile.TileDemonCrystallizer;
import wayoftime.bloodmagic.common.tile.TileIncenseAltar;
import wayoftime.bloodmagic.common.tile.TileInventory;
import wayoftime.bloodmagic.common.tile.TileMasterRitualStone;
import wayoftime.bloodmagic.common.tile.TileSoulForge;
import wayoftime.bloodmagic.ritual.Ritual;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;

/**
 * Tandem controls for Blood Magic 3.3.8-50 on Forge 1.20.1.
 *
 * <p>Only public block-entity methods are used:</p>
 * <ul>
 *   <li>{@code bloodmagic.altar.*} &mdash; blood level, tier, progress, start cycle,
 *       pause-after-craft and output toggle;</li>
 *   <li>{@code bloodmagic.soulforge.*} &mdash; progress, burn time and demon will per type;</li>
 *   <li>{@code bloodmagic.ritual.*} &mdash; running state, current ritual, stop, active /
 *       inverted / redstone flags, cooldown and area bounds;</li>
 *   <li>{@code bloodmagic.array.*} &mdash; alchemy array state, craft and rotation;</li>
 *   <li>{@code bloodmagic.incense.*}, {@code bloodmagic.demon.*} &mdash; tranquility and
 *       demon will read/fill/drain;</li>
 *   <li>{@code bloodmagic.container.*} &mdash; read/write slots through the public
 *       {@link Container} of each inventory tile.</li>
 * </ul>
 *
 * <p>Not supported: starting an arbitrary ritual by id. Blood Magic keeps
 * {@code RitualManager} private and {@code activateRitual} requires a live {@link Ritual}
 * instance chosen from a held item; only stop and state flags are exposed.
 * This is documented as {@code GUI_UNSUPPORTED} in the module README.</p>
 */
final class BloodMagicControlProvider implements MachineControlProvider {
    private static final String SLOT = "bloodmagic.container.";

    private static final Set<ControlAction> BUTTON = Set.of(ControlAction.CLICK);
    private static final Set<ControlAction> TOGGLE = Set.of(
            ControlAction.CLICK, ControlAction.SET_VALUE, ControlAction.SELECT);
    private static final Set<ControlAction> DROPDOWN = Set.of(
            ControlAction.SELECT, ControlAction.SET_VALUE);
    private static final Set<ControlAction> SLIDER = Set.of(
            ControlAction.SET_VALUE, ControlAction.INCREMENT, ControlAction.DECREMENT);
    private static final Set<ControlAction> TEXT = Set.of(
            ControlAction.SET_VALUE, ControlAction.SUBMIT);

    private final String providerId;
    private final String targetModId;
    private final String adapterVersion;
    private final String compiledApiVersion;

    BloodMagicControlProvider(String providerId, String targetModId, String adapterVersion,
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
        BlockEntity be = context.blockEntity(BlockEntity.class);
        return be != null && be.getClass().getName().startsWith("wayoftime.bloodmagic.");
    }

    @Override
    public List<ControlDescriptor> describe(MachineContext context) {
        if (context == null) {
            return List.of();
        }
        BlockEntity be = context.blockEntity(BlockEntity.class);
        if (be == null || !be.getClass().getName().startsWith("wayoftime.bloodmagic.")) {
            return List.of();
        }
        try {
            return describeUnsafe(be);
        } catch (RuntimeException error) {
            Map<String, String> metadata = new LinkedHashMap<>();
            metadata.put("error", error.getClass().getSimpleName());
            return List.of(new ControlDescriptor("bloodmagic.status", "Blood Magic block",
                    ControlKind.INDICATOR, Set.of(), false, false, metadata));
        }
    }

    private List<ControlDescriptor> describeUnsafe(BlockEntity be) {
        List<ControlDescriptor> controls = new ArrayList<>();
        controls.add(indicator("bloodmagic.status", "Blood Magic block", blockId(be),
                Map.of("block_entity", be.getClass().getSimpleName())));

        if (be instanceof TileAltar altar) {
            Map<String, String> blood = new LinkedHashMap<>();
            blood.put("value", altar.getCurrentBlood() + " / " + altar.getCapacity());
            blood.put("blood", Integer.toString(altar.getCurrentBlood()));
            blood.put("capacity", Integer.toString(altar.getCapacity()));
            blood.put("tier", Integer.toString(altar.getTier()));
            controls.add(new ControlDescriptor("bloodmagic.altar.blood", "Blood",
                    ControlKind.INDICATOR, Set.of(), true, false, blood));
            Map<String, String> progress = new LinkedHashMap<>();
            progress.put("value", Integer.toString(altar.getProgress()));
            progress.put("liquid_required", Integer.toString(altar.getLiquidRequired()));
            controls.add(new ControlDescriptor("bloodmagic.altar.progress", "Craft progress",
                    ControlKind.INDICATOR, Set.of(), true, false, progress));
            controls.add(new ControlDescriptor("bloodmagic.altar.start", "Start crafting cycle",
                    ControlKind.BUTTON, BUTTON, altar.getCurrentBlood() > 0, false, Map.of()));
            controls.add(new ControlDescriptor("bloodmagic.altar.pause", "Pause after crafting",
                    ControlKind.TOGGLE, TOGGLE, true, false,
                    Map.of("value", Boolean.toString(altar.isActive()))));
            controls.add(new ControlDescriptor("bloodmagic.altar.output", "Auto output",
                    ControlKind.TOGGLE, TOGGLE, true, false,
                    Map.of("value", Boolean.toString(altar.getOutputState()))));
            controls.add(new ControlDescriptor("bloodmagic.altar.fill", "Add blood",
                    ControlKind.SLIDER, SLIDER, true, false,
                    Map.of("min", "1", "max", "100000", "step", "100")));
        }

        if (be instanceof TileSoulForge forge) {
            Map<String, String> progress = new LinkedHashMap<>();
            progress.put("value", Double.toString(forge.getProgressForGui()));
            progress.put("burn_time", Integer.toString(forge.burnTime));
            progress.put("weight", Integer.toString(forge.getWeight()));
            controls.add(new ControlDescriptor("bloodmagic.soulforge.progress", "Forge progress",
                    ControlKind.INDICATOR, Set.of(), true, false, progress));
            controls.add(indicator("bloodmagic.soulforge.will", "Demon will",
                    willSummary(forge::getWill), Map.of()));
        }

        if (be instanceof TileMasterRitualStone ritual) {
            Ritual current = ritual.getCurrentRitual();
            controls.add(indicator("bloodmagic.ritual.current", "Current ritual",
                    current == null ? "none" : current.getClass().getSimpleName(),
                    Map.of("running_time", Integer.toString(ritual.getRunningTime()))));
            controls.add(indicator("bloodmagic.ritual.state", "Ritual state",
                    ritual.isActive() ? "active" : "idle",
                    Map.of("powered", Boolean.toString(ritual.isPowered()),
                            "redstoned", Boolean.toString(ritual.isRedstoned()),
                            "inverted", Boolean.toString(ritual.isInverted()),
                            "cooldown", Integer.toString(ritual.getCooldown()))));
            controls.add(new ControlDescriptor("bloodmagic.ritual.stop", "Stop ritual",
                    ControlKind.BUTTON, BUTTON, ritual.isActive(), false, Map.of()));
            controls.add(new ControlDescriptor("bloodmagic.ritual.active", "Active flag",
                    ControlKind.TOGGLE, TOGGLE, true, false,
                    Map.of("value", Boolean.toString(ritual.isActive()))));
            controls.add(new ControlDescriptor("bloodmagic.ritual.inverted", "Inverted",
                    ControlKind.TOGGLE, TOGGLE, true, false,
                    Map.of("value", Boolean.toString(ritual.isInverted()))));
            controls.add(new ControlDescriptor("bloodmagic.ritual.redstoned", "Redstone controlled",
                    ControlKind.TOGGLE, TOGGLE, true, false,
                    Map.of("value", Boolean.toString(ritual.isRedstoned()))));
            Map<String, String> cooldown = new LinkedHashMap<>();
            cooldown.put("value", Integer.toString(ritual.getCooldown()));
            cooldown.put("min", "0");
            cooldown.put("max", "1200");
            cooldown.put("step", "20");
            controls.add(new ControlDescriptor("bloodmagic.ritual.cooldown", "Cooldown",
                    ControlKind.SLIDER, SLIDER, true, false, cooldown));
        }

        if (be instanceof TileAlchemyArray array) {
            controls.add(indicator("bloodmagic.array.state", "Alchemy array",
                    array.isActive ? "active" : "idle",
                    Map.of("counter", Integer.toString(array.activeCounter),
                            "rotation", array.getRotation() == null
                                    ? "none" : array.getRotation().getName())));
            controls.add(new ControlDescriptor("bloodmagic.array.craft", "Attempt craft",
                    ControlKind.BUTTON, BUTTON, true, false, Map.of()));
            controls.add(new ControlDescriptor("bloodmagic.array.rotate", "Rotate array",
                    ControlKind.BUTTON, BUTTON, true, false, Map.of()));
        }

        if (be instanceof TileIncenseAltar incense) {
            Map<String, String> metadata = new LinkedHashMap<>();
            metadata.put("tranquility", Double.toString(incense.tranquility));
            metadata.put("incense", Double.toString(incense.incenseAddition));
            metadata.put("road_distance", Integer.toString(incense.roadDistance));
            controls.add(new ControlDescriptor("bloodmagic.incense.state", "Incense altar",
                    ControlKind.INDICATOR, Set.of(), true, false, metadata));
        }

        if (be instanceof TileDemonCrucible crucible) {
            controls.add(indicator("bloodmagic.demon.will", "Crucible will",
                    willSummary(crucible::getCurrentWill),
                    Map.of("max_will", Integer.toString(crucible.maxWill))));
            controls.add(new ControlDescriptor("bloodmagic.demon.fill", "Add demon will",
                    ControlKind.CUSTOM, Set.of(ControlAction.CUSTOM), true, false,
                    Map.of("arguments", "type,amount",
                            "types", willTypes())));
        }

        if (be instanceof TileDemonCrystallizer crystallizer) {
            controls.add(indicator("bloodmagic.demon.will", "Crystallizer will",
                    willSummary(crystallizer::getCurrentWill),
                    Map.of("forming", Double.toString(crystallizer.internalCounter))));
        }

        controls.addAll(containerControls(be));
        return List.copyOf(controls);
    }

    @Override
    public ControlResult invoke(MachineContext context, String controlId, ControlAction action,
                                Map<String, Object> arguments) {
        ControlResult guard = ServerGuard.verify(context);
        if (guard != null) {
            return guard;
        }
        BlockEntity be = context.blockEntity(BlockEntity.class);
        if (be == null || !be.getClass().getName().startsWith("wayoftime.bloodmagic.")) {
            return ControlResult.fail("BLOODMAGIC_NOT_SUPPORTED",
                    "Block entity is not a supported Blood Magic block");
        }
        Map<String, Object> args = arguments == null ? Map.of() : arguments;
        try {
            ControlResult special = invokeSpecial(be, controlId, args);
            if (special != null) {
                return special;
            }
            if (controlId.startsWith(SLOT)) {
                return invokeContainer(be, controlId, args);
            }
        } catch (RuntimeException error) {
            return ControlResult.fail("BLOODMAGIC_ERROR",
                    error.getClass().getSimpleName()
                            + (error.getMessage() == null ? "" : ": " + error.getMessage()));
        }
        return ControlResult.fail("UNKNOWN_CONTROL",
                "Unknown Blood Magic control '" + controlId + "'");
    }

    private ControlResult invokeSpecial(BlockEntity be, String controlId,
                                        Map<String, Object> args) {
        if (be instanceof TileAltar altar) {
            switch (controlId) {
                case "bloodmagic.altar.start" -> {
                    altar.startCycle();
                    touch(be);
                    return ControlResult.ok("altar cycle started", Map.of());
                }
                case "bloodmagic.altar.pause" -> {
                    boolean value = boolArgument(args, !altar.isActive());
                    altar.requestPauseAfterCrafting(value ? 1 : 0);
                    touch(be);
                    return ControlResult.ok("pause after crafting -> " + value,
                            Map.of("value", value));
                }
                case "bloodmagic.altar.output" -> {
                    boolean value = boolArgument(args, !altar.getOutputState());
                    altar.setOutputState(value);
                    touch(be);
                    return ControlResult.ok("auto output -> " + value, Map.of("value", value));
                }
                case "bloodmagic.altar.fill" -> {
                    Integer amount = intObject(args, "value", "amount", "blood");
                    if (amount == null || amount <= 0) {
                        return ControlResult.fail("BAD_VALUE", "A positive blood amount is required");
                    }
                    int filled = altar.fillMainTank(amount);
                    touch(be);
                    return ControlResult.ok("blood +" + filled, Map.of("amount", filled,
                            "blood", altar.getCurrentBlood()));
                }
                default -> {
                }
            }
        }
        if (be instanceof TileMasterRitualStone ritual) {
            switch (controlId) {
                case "bloodmagic.ritual.stop" -> {
                    ritual.stopRitual(Ritual.BreakType.DEACTIVATE);
                    touch(be);
                    return ControlResult.ok("ritual stopped", Map.of());
                }
                case "bloodmagic.ritual.active" -> {
                    boolean value = boolArgument(args, !ritual.isActive());
                    ritual.setActive(value);
                    touch(be);
                    return ControlResult.ok("active -> " + value, Map.of("value", value));
                }
                case "bloodmagic.ritual.inverted" -> {
                    boolean value = boolArgument(args, !ritual.isInverted());
                    ritual.setInverted(value);
                    touch(be);
                    return ControlResult.ok("inverted -> " + value, Map.of("value", value));
                }
                case "bloodmagic.ritual.redstoned" -> {
                    boolean value = boolArgument(args, !ritual.isRedstoned());
                    ritual.setRedstoned(value);
                    touch(be);
                    return ControlResult.ok("redstoned -> " + value, Map.of("value", value));
                }
                case "bloodmagic.ritual.cooldown" -> {
                    Integer value = intObject(args, "value", "amount", "cooldown");
                    if (value == null) {
                        return ControlResult.fail("BAD_VALUE", "An integer cooldown is required");
                    }
                    int clamped = Math.max(0, Math.min(1200, value));
                    ritual.setCooldown(clamped);
                    touch(be);
                    return ControlResult.ok("cooldown -> " + clamped, Map.of("value", clamped));
                }
                default -> {
                }
            }
        }
        if (be instanceof TileAlchemyArray array) {
            if ("bloodmagic.array.craft".equals(controlId)) {
                boolean crafted = array.attemptCraft();
                touch(be);
                return crafted ? ControlResult.ok("array crafted", Map.of())
                        : ControlResult.fail("CRAFT_FAILED", "The array rejected the craft");
            }
            if ("bloodmagic.array.rotate".equals(controlId)) {
                Direction rotation = array.getRotation();
                Direction next = rotation == null ? Direction.NORTH
                        : Direction.from2DDataValue((rotation.get2DDataValue() + 1) % 4);
                array.setRotation(next);
                touch(be);
                return ControlResult.ok("array rotated", Map.of("rotation", next.getName()));
            }
        }
        if (be instanceof TileDemonCrucible crucible
                && "bloodmagic.demon.fill".equals(controlId)) {
            EnumDemonWillType type = willType(firstString(args, "type", "will"));
            if (type == null) {
                return ControlResult.fail("BAD_VALUE", "Expected one of " + willTypes());
            }
            Double amount = doubleObject(args, "value", "amount", "will");
            if (amount == null || amount <= 0) {
                return ControlResult.fail("BAD_VALUE", "A positive will amount is required");
            }
            double filled = crucible.fillDemonWill(type, amount, false);
            touch(be);
            return ControlResult.ok("will +" + filled,
                    Map.of("type", type.name(), "amount", filled));
        }
        return null;
    }

    // ------------------------------------------------------------------ containers

    private static List<ControlDescriptor> containerControls(BlockEntity be) {
        List<ControlDescriptor> controls = new ArrayList<>();
        if (!(be instanceof TileInventory inventory)) {
            return controls;
        }
        for (int i = 0; i < inventory.getContainerSize(); i++) {
            ItemStack stack = inventory.getItem(i);
            Map<String, String> metadata = new LinkedHashMap<>();
            if (stack == null || stack.isEmpty()) {
                metadata.put("value", "empty");
            } else {
                String id = BuiltInRegistries.ITEM.getKey(stack.getItem()).toString();
                metadata.put("value", id + " x" + stack.getCount());
                metadata.put("item", id);
                metadata.put("count", Integer.toString(stack.getCount()));
            }
            controls.add(new ControlDescriptor(SLOT + i, "Slot " + i,
                    ControlKind.TEXT_FIELD, TEXT, true, i == 0, metadata));
        }
        return controls;
    }

    private ControlResult invokeContainer(BlockEntity be, String controlId,
                                          Map<String, Object> args) {
        if (!(be instanceof TileInventory inventory)) {
            return ControlResult.fail("NO_INVENTORY", "Block has no public inventory");
        }
        int index;
        try {
            index = Integer.parseInt(controlId.substring(SLOT.length()));
        } catch (NumberFormatException error) {
            return ControlResult.fail("BAD_VALUE", "Bad slot index");
        }
        if (index < 0 || index >= inventory.getContainerSize()) {
            return ControlResult.fail("OUT_OF_RANGE", "No such slot " + index);
        }
        String text = firstString(args, "value", "text", "item", "id");
        int amount = intArgument(args, 1, "amount", "count");
        if (text == null || text.isBlank() || "clear".equalsIgnoreCase(text.trim())) {
            inventory.setItem(index, ItemStack.EMPTY);
            inventory.setChanged();
            touch(be);
            return ControlResult.ok("slot " + index + " cleared", Map.of("slot", index));
        }
        ResourceLocation id = ResourceLocation.tryParse(text.trim());
        if (id == null) {
            return ControlResult.fail("BAD_VALUE", "Invalid item id '" + text + "'");
        }
        Item item = BuiltInRegistries.ITEM.get(id);
        if (item == null || item == Items.AIR) {
            return ControlResult.fail("BAD_VALUE", "Unknown item id '" + text + "'");
        }
        ItemStack stack = new ItemStack(item, Math.max(1, Math.min(amount, 64)));
        inventory.setItem(index, stack);
        inventory.setChanged();
        touch(be);
        return ControlResult.ok("slot " + index + " -> " + id + " x" + stack.getCount(),
                Map.of("slot", index, "item", id.toString(), "count", stack.getCount()));
    }

    // ------------------------------------------------------------------ helpers

    private static String willSummary(java.util.function.Function<EnumDemonWillType, Double> getter) {
        StringBuilder out = new StringBuilder();
        for (EnumDemonWillType type : EnumDemonWillType.values()) {
            double value = getter.apply(type);
            if (value > 0) {
                if (out.length() > 0) {
                    out.append(", ");
                }
                out.append(type.name()).append('=').append(value);
            }
        }
        return out.length() == 0 ? "none" : out.toString();
    }

    private static String willTypes() {
        StringBuilder out = new StringBuilder();
        for (EnumDemonWillType type : EnumDemonWillType.values()) {
            if (out.length() > 0) {
                out.append(',');
            }
            out.append(type.name());
        }
        return out.toString();
    }

    private static EnumDemonWillType willType(String text) {
        if (text == null) {
            return null;
        }
        String wanted = text.trim().toUpperCase(Locale.ROOT);
        for (EnumDemonWillType type : EnumDemonWillType.values()) {
            if (type.name().equals(wanted)) {
                return type;
            }
        }
        return null;
    }

    private static ControlDescriptor indicator(String id, String label, String value,
                                               Map<String, String> extra) {
        Map<String, String> metadata = new LinkedHashMap<>(extra);
        metadata.put("value", value);
        return new ControlDescriptor(id, label, ControlKind.INDICATOR, Set.of(),
                true, false, metadata);
    }

    private static String blockId(BlockEntity be) {
        return BuiltInRegistries.BLOCK_ENTITY_TYPE.getKey(be.getType()).toString();
    }

    private static void touch(BlockEntity be) {
        be.setChanged();
        if (be.getLevel() != null) {
            BlockState state = be.getBlockState();
            BlockPos pos = be.getBlockPos();
            be.getLevel().sendBlockUpdated(pos, state, state, 3);
        }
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

    private static int intArgument(Map<String, Object> args, int fallback, String... keys) {
        Integer value = intObject(args, keys);
        return value == null ? fallback : value;
    }

    private static Integer intObject(Map<String, Object> args, String... keys) {
        for (String key : keys) {
            Object raw = args.get(key);
            if (raw instanceof Number number) {
                return number.intValue();
            }
            if (raw != null) {
                try {
                    return Integer.parseInt(String.valueOf(raw).trim());
                } catch (NumberFormatException ignored) {
                    return null;
                }
            }
        }
        return null;
    }

    private static Double doubleObject(Map<String, Object> args, String... keys) {
        for (String key : keys) {
            Object raw = args.get(key);
            if (raw instanceof Number number) {
                return number.doubleValue();
            }
            if (raw != null) {
                try {
                    return Double.parseDouble(String.valueOf(raw).trim());
                } catch (NumberFormatException ignored) {
                    return null;
                }
            }
        }
        return null;
    }

    private static boolean boolArgument(Map<String, Object> args, boolean fallback) {
        Object raw = args.get("value");
        if (raw == null) {
            raw = args.get("enabled");
        }
        if (raw == null) {
            raw = args.get("state");
        }
        if (raw == null) {
            return fallback;
        }
        if (raw instanceof Boolean bool) {
            return bool;
        }
        if (raw instanceof Number number) {
            return number.intValue() != 0;
        }
        String text = String.valueOf(raw).trim().toLowerCase(Locale.ROOT);
        if (text.equals("true") || text.equals("on") || text.equals("yes") || text.equals("1")) {
            return true;
        }
        if (text.equals("false") || text.equals("off") || text.equals("no") || text.equals("0")) {
            return false;
        }
        return fallback;
    }
}
