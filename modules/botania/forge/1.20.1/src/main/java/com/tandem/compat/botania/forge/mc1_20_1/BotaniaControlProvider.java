package com.tandem.compat.botania.forge.mc1_20_1;

import com.tandem.api.ControlAction;
import com.tandem.api.ControlDescriptor;
import com.tandem.api.ControlKind;
import com.tandem.api.ControlResult;
import com.tandem.api.MachineContext;
import com.tandem.api.MachineControlProvider;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.Container;
import net.minecraft.world.item.DyeColor;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.resources.ResourceLocation;
import vazkii.botania.api.block.PetalApothecary;
import vazkii.botania.api.block_entity.FunctionalFlowerBlockEntity;
import vazkii.botania.api.block_entity.GeneratingFlowerBlockEntity;
import vazkii.botania.api.block_entity.SpecialFlowerBlockEntity;
import vazkii.botania.api.mana.ManaReceiver;
import vazkii.botania.common.block.block_entity.AlfheimPortalBlockEntity;
import vazkii.botania.common.block.block_entity.AnimatedTorchBlockEntity;
import vazkii.botania.common.block.block_entity.BreweryBlockEntity;
import vazkii.botania.common.block.block_entity.HoveringHourglassBlockEntity;
import vazkii.botania.common.block.block_entity.PetalApothecaryBlockEntity;
import vazkii.botania.common.block.block_entity.RunicAltarBlockEntity;
import vazkii.botania.common.block.block_entity.SimpleInventoryBlockEntity;
import vazkii.botania.common.block.block_entity.TerrestrialAgglomerationPlateBlockEntity;
import vazkii.botania.common.block.block_entity.mana.ManaPoolBlockEntity;
import vazkii.botania.common.block.block_entity.mana.ManaSpreaderBlockEntity;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Optional;
import java.util.Set;

/**
 * Tandem controls for Botania 1.20.1-456 on Forge.
 *
 * <p>Only public, server-executable APIs are used:</p>
 * <ul>
 *   <li>{@code botania.mana.*} &mdash; mana level on pools, spreaders, altars, plates,
 *       breweries and flowers, plus direct mana injection through {@code ManaReceiver};</li>
 *   <li>{@code botania.spreader.*} &mdash; burst on/off and rotation (public setters);</li>
 *   <li>{@code botania.runic_altar.*}, {@code botania.apothecary.*},
 *       {@code botania.brewery.*} &mdash; start / fluid state / item container;</li>
 *   <li>{@code botania.plate.*}, {@code botania.portal.*} &mdash; terrasteel completion and
 *       Alfheim portal state / pylon lighting;</li>
 *   <li>{@code botania.hourglass.*}, {@code botania.torch.*} &mdash; timer and redstone
 *       torch state;</li>
 *   <li>{@code botania.container.*} &mdash; read/insert/clear slots through the public
 *       {@link Container} each inventory block exposes.</li>
 * </ul>
 *
 * <p>Not supported: forcing a terrasteel craft (the plate consumes items/mana only during its
 * own tick) and elven trade selection (no public "start trade" method).
 * Both are documented as {@code GUI_UNSUPPORTED} in the module README.</p>
 */
final class BotaniaControlProvider implements MachineControlProvider {
    private static final String SLOT = "botania.container.";

    private static final Set<ControlAction> BUTTON = Set.of(ControlAction.CLICK);
    private static final Set<ControlAction> TOGGLE = Set.of(
            ControlAction.CLICK, ControlAction.SET_VALUE, ControlAction.SELECT);
    private static final Set<ControlAction> DROPDOWN = Set.of(
            ControlAction.SELECT, ControlAction.SET_VALUE);
    private static final Set<ControlAction> SLIDER = Set.of(
            ControlAction.SET_VALUE, ControlAction.INCREMENT, ControlAction.DECREMENT);
    private static final Set<ControlAction> TEXT = Set.of(
            ControlAction.SET_VALUE, ControlAction.SUBMIT);

    private static final String COLORS = "none,white,orange,magenta,light_blue,yellow,lime,pink,"
            + "gray,light_gray,cyan,purple,blue,brown,green,red,black";

    private final String providerId;
    private final String targetModId;
    private final String adapterVersion;
    private final String compiledApiVersion;

    BotaniaControlProvider(String providerId, String targetModId, String adapterVersion,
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
        return be != null && be.getClass().getName().startsWith("vazkii.botania.");
    }

    @Override
    public List<ControlDescriptor> describe(MachineContext context) {
        if (context == null) {
            return List.of();
        }
        BlockEntity be = context.blockEntity(BlockEntity.class);
        if (be == null || !be.getClass().getName().startsWith("vazkii.botania.")) {
            return List.of();
        }
        try {
            return describeUnsafe(be);
        } catch (RuntimeException error) {
            Map<String, String> metadata = new LinkedHashMap<>();
            metadata.put("error", error.getClass().getSimpleName());
            return List.of(new ControlDescriptor("botania.status", "Botania block",
                    ControlKind.INDICATOR, Set.of(), false, false, metadata));
        }
    }

    private List<ControlDescriptor> describeUnsafe(BlockEntity be) {
        List<ControlDescriptor> controls = new ArrayList<>();
        controls.add(indicator("botania.status", "Botania block", blockId(be),
                Map.of("block_entity", be.getClass().getSimpleName())));

        if (be instanceof ManaReceiver receiver) {
            int current = receiver.getCurrentMana();
            Map<String, String> metadata = new LinkedHashMap<>();
            metadata.put("value", Integer.toString(current));
            metadata.put("mana", Integer.toString(current));
            metadata.put("full", Boolean.toString(receiver.isFull()));
            controls.add(new ControlDescriptor("botania.mana", "Mana", ControlKind.INDICATOR,
                    Set.of(), true, false, metadata));
            controls.add(new ControlDescriptor("botania.mana.receive", "Add mana",
                    ControlKind.SLIDER, Set.of(ControlAction.SET_VALUE, ControlAction.CUSTOM),
                    true, false, Map.of("min", "1", "max", "1000000", "step", "100",
                            "note", "server-side ManaReceiver.receiveMana injection")));
        }

        if (be instanceof ManaPoolBlockEntity pool) {
            Map<String, String> metadata = new LinkedHashMap<>();
            metadata.put("value", Integer.toString(pool.getMaxMana()));
            metadata.put("capacity", Integer.toString(pool.getMaxMana()));
            controls.add(indicator("botania.mana_pool.capacity", "Pool capacity",
                    Integer.toString(pool.getMaxMana()), metadata));
            Optional<DyeColor> color = pool.getColor();
            Map<String, String> colorMetadata = new LinkedHashMap<>();
            colorMetadata.put("value", color.map(DyeColor::getName).orElse("none"));
            colorMetadata.put("options", COLORS);
            controls.add(new ControlDescriptor("botania.mana_pool.color", "Pool color",
                    ControlKind.DROPDOWN, DROPDOWN, true, false, colorMetadata));
        }

        if (be instanceof ManaSpreaderBlockEntity spreader) {
            controls.add(new ControlDescriptor("botania.spreader.shoot", "Shoot bursts",
                    ControlKind.TOGGLE, TOGGLE, true, false,
                    Map.of("value", Boolean.toString(spreader.canShootBurst))));
            Map<String, String> yaw = new LinkedHashMap<>();
            yaw.put("value", Float.toString(spreader.getRotationX()));
            yaw.put("min", "-180");
            yaw.put("max", "180");
            yaw.put("step", "1");
            controls.add(new ControlDescriptor("botania.spreader.yaw", "Aim yaw",
                    ControlKind.SLIDER, SLIDER, true, false, yaw));
            Map<String, String> pitch = new LinkedHashMap<>();
            pitch.put("value", Float.toString(spreader.getRotationY()));
            pitch.put("min", "-90");
            pitch.put("max", "90");
            pitch.put("step", "1");
            controls.add(new ControlDescriptor("botania.spreader.pitch", "Aim pitch",
                    ControlKind.SLIDER, SLIDER, true, false, pitch));
            BlockPos binding = spreader.getBinding();
            controls.add(indicator("botania.spreader.binding", "Bound receiver",
                    binding == null ? "none" : binding.toShortString(),
                    Map.of("variant", String.valueOf(spreader.getVariant()))));
        }

        if (be instanceof RunicAltarBlockEntity altar) {
            controls.add(indicator("botania.runic_altar.mana", "Altar mana",
                    altar.getCurrentMana() + " / " + altar.getTargetMana(),
                    Map.of("current", Integer.toString(altar.getCurrentMana()),
                            "target", Integer.toString(altar.getTargetMana()))));
            controls.add(new ControlDescriptor("botania.runic_altar.start", "Start last rune",
                    ControlKind.BUTTON, BUTTON, altar.canAddLastRecipe(), false,
                    Map.of("note", "RunicAltarBlockEntity.trySetLastRecipe")));
            controls.add(new ControlDescriptor("botania.runic_altar.recipe", "Last recipe",
                    ControlKind.INDICATOR, Set.of(), true, false,
                    Map.of("value", Boolean.toString(altar.canAddLastRecipe()))));
        }

        if (be instanceof BreweryBlockEntity brewery) {
            controls.add(indicator("botania.brewery.mana_cost", "Brew mana cost",
                    Integer.toString(brewery.getManaCost()), Map.of()));
        }

        if (be instanceof TerrestrialAgglomerationPlateBlockEntity plate) {
            controls.add(indicator("botania.plate.completion", "Terrasteel progress",
                    Float.toString(plate.getCompletion()),
                    Map.of("comparator", Integer.toString(plate.getComparatorLevel()))));
        }

        if (be instanceof AlfheimPortalBlockEntity portal) {
            controls.add(indicator("botania.portal.state", "Portal state",
                    portal.ticksOpen > 0 ? "open" : "closed",
                    Map.of("ticks_open", Integer.toString(portal.ticksOpen),
                            "mana_cost", Integer.toString(AlfheimPortalBlockEntity.MANA_COST))));
            controls.add(new ControlDescriptor("botania.portal.light_pylons", "Light pylons",
                    ControlKind.BUTTON, BUTTON, true, false, Map.of()));
        }

        if (be instanceof PetalApothecaryBlockEntity apothecary) {
            Map<String, String> fluid = new LinkedHashMap<>();
            fluid.put("value", apothecary.getFluid().name().toLowerCase(Locale.ROOT));
            fluid.put("options", "empty,water,lava");
            controls.add(new ControlDescriptor("botania.apothecary.fluid", "Apothecary fluid",
                    ControlKind.DROPDOWN, DROPDOWN, true, false, fluid));
            controls.add(new ControlDescriptor("botania.apothecary.craft", "Craft last recipe",
                    ControlKind.BUTTON, BUTTON, apothecary.canAddLastRecipe(), false, Map.of()));
        }

        if (be instanceof SpecialFlowerBlockEntity flower) {
            Map<String, String> metadata = new LinkedHashMap<>();
            metadata.put("floating", Boolean.toString(flower.isFloating()));
            metadata.put("overgrowth", Boolean.toString(flower.overgrowth));
            metadata.put("special_soil", Boolean.toString(flower.isOnSpecialSoil()));
            controls.add(indicator("botania.flower.state", "Flower state",
                    flower.getEffectivePos().toShortString(), metadata));
            if (flower instanceof GeneratingFlowerBlockEntity generating) {
                controls.add(indicator("botania.flower.mana", "Stored mana",
                        Integer.toString(generating.getMana()),
                        Map.of("type", "generating")));
            } else if (flower instanceof FunctionalFlowerBlockEntity functional) {
                controls.add(indicator("botania.flower.mana", "Stored mana",
                        Integer.toString(functional.getMana()),
                        Map.of("type", "functional",
                                "redstone", Integer.toString(functional.redstoneSignal),
                                "accepts_redstone",
                                Boolean.toString(functional.acceptsRedstone()))));
            }
        }

        if (be instanceof HoveringHourglassBlockEntity hourglass) {
            controls.add(indicator("botania.hourglass.time", "Sand progress",
                    Float.toString(hourglass.timeFraction),
                    Map.of("total_time", Integer.toString(hourglass.getTotalTime()))));
            controls.add(new ControlDescriptor("botania.hourglass.lock", "Lock rotation",
                    ControlKind.TOGGLE, TOGGLE, true, false,
                    Map.of("value", Boolean.toString(hourglass.lock))));
            controls.add(new ControlDescriptor("botania.hourglass.move", "Move when empty",
                    ControlKind.TOGGLE, TOGGLE, true, false,
                    Map.of("value", Boolean.toString(hourglass.move))));
            controls.add(new ControlDescriptor("botania.hourglass.flip", "Flip",
                    ControlKind.BUTTON, BUTTON, true, false, Map.of()));
        }

        if (be instanceof AnimatedTorchBlockEntity torch) {
            controls.add(indicator("botania.torch.side", "Torch side",
                    Integer.toString(torch.side), Map.of("rotating",
                            Boolean.toString(torch.rotating))));
            controls.add(new ControlDescriptor("botania.torch.toggle", "Toggle direction",
                    ControlKind.BUTTON, BUTTON, true, false, Map.of()));
            controls.add(new ControlDescriptor("botania.torch.rotate", "Rotate",
                    ControlKind.BUTTON, BUTTON, true, false, Map.of()));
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
        if (be == null || !be.getClass().getName().startsWith("vazkii.botania.")) {
            return ControlResult.fail("BOTANIA_NOT_SUPPORTED",
                    "Block entity is not a supported Botania block");
        }
        Map<String, Object> args = arguments == null ? Map.of() : arguments;
        try {
            ControlResult special = invokeSpecial(context, be, controlId, args);
            if (special != null) {
                return special;
            }
            if (controlId.startsWith(SLOT)) {
                return invokeContainer(be, controlId, args);
            }
        } catch (RuntimeException error) {
            return ControlResult.fail("BOTANIA_ERROR",
                    error.getClass().getSimpleName()
                            + (error.getMessage() == null ? "" : ": " + error.getMessage()));
        }
        return ControlResult.fail("UNKNOWN_CONTROL",
                "Unknown Botania control '" + controlId + "'");
    }

    private ControlResult invokeSpecial(MachineContext context, BlockEntity be, String controlId,
                                        Map<String, Object> args) {
        if ("botania.mana.receive".equals(controlId)) {
            if (!(be instanceof ManaReceiver receiver)) {
                return ControlResult.fail("NO_MANA_RECEIVER", "Block does not accept mana");
            }
            Integer amount = intObject(args, "value", "amount", "mana");
            if (amount == null || amount <= 0) {
                return ControlResult.fail("BAD_VALUE", "A positive mana amount is required");
            }
            int capped = Math.min(amount, 1_000_000);
            receiver.receiveMana(capped);
            touch(be);
            return ControlResult.ok("mana +" + capped, Map.of("amount", capped,
                    "mana", receiver.getCurrentMana()));
        }
        if (be instanceof ManaPoolBlockEntity pool
                && "botania.mana_pool.color".equals(controlId)) {
            String text = firstString(args, "value", "text", "color");
            if (text == null) {
                return ControlResult.fail("BAD_VALUE", "A color name is required");
            }
            String wanted = text.trim().toLowerCase(Locale.ROOT);
            Optional<DyeColor> color = Optional.empty();
            if (!wanted.isEmpty() && !"none".equals(wanted) && !"clear".equals(wanted)) {
                DyeColor found = null;
                for (DyeColor candidate : DyeColor.values()) {
                    if (candidate.getName().equals(wanted)) {
                        found = candidate;
                        break;
                    }
                }
                if (found == null) {
                    return ControlResult.fail("BAD_VALUE", "Unknown color '" + text + "'");
                }
                color = Optional.of(found);
            }
            pool.setColor(color);
            touch(be);
            return ControlResult.ok("pool color -> " + color.map(DyeColor::getName).orElse("none"),
                    Map.of("value", color.map(DyeColor::getName).orElse("none")));
        }
        if (be instanceof ManaSpreaderBlockEntity spreader) {
            if ("botania.spreader.shoot".equals(controlId)) {
                boolean value = boolArgument(args, !spreader.canShootBurst);
                spreader.setCanShoot(value);
                touch(be);
                return ControlResult.ok("shoot -> " + value, Map.of("value", value));
            }
            if ("botania.spreader.yaw".equals(controlId)) {
                Float value = floatObject(args, "value", "angle", "yaw");
                if (value == null) {
                    return ControlResult.fail("BAD_VALUE", "A yaw angle is required");
                }
                float clamped = Math.max(-180F, Math.min(180F, value));
                spreader.setRotationX(clamped);
                touch(be);
                return ControlResult.ok("yaw -> " + clamped, Map.of("value", clamped));
            }
            if ("botania.spreader.pitch".equals(controlId)) {
                Float value = floatObject(args, "value", "angle", "pitch");
                if (value == null) {
                    return ControlResult.fail("BAD_VALUE", "A pitch angle is required");
                }
                float clamped = Math.max(-90F, Math.min(90F, value));
                spreader.setRotationY(clamped);
                touch(be);
                return ControlResult.ok("pitch -> " + clamped, Map.of("value", clamped));
            }
        }
        if (be instanceof RunicAltarBlockEntity altar
                && "botania.runic_altar.start".equals(controlId)) {
            if (!altar.canAddLastRecipe()) {
                return ControlResult.fail("NO_RECIPE", "No last rune recipe to start");
            }
            var result = altar.trySetLastRecipe(actor(context));
            if (result == null || result.consumesAction()) {
                touch(be);
                return ControlResult.ok("runic altar started", Map.of());
            }
            return ControlResult.fail("RECIPE_REJECTED", "The altar rejected the last recipe");
        }
        if (be instanceof PetalApothecaryBlockEntity apothecary) {
            if ("botania.apothecary.fluid".equals(controlId)) {
                String text = firstString(args, "value", "text", "fluid", "state");
                if (text == null) {
                    return ControlResult.fail("BAD_VALUE", "empty/water/lava is required");
                }
                PetalApothecary.State state;
                try {
                    state = PetalApothecary.State.valueOf(text.trim().toUpperCase(Locale.ROOT));
                } catch (IllegalArgumentException error) {
                    return ControlResult.fail("BAD_VALUE", "Expected empty, water or lava");
                }
                apothecary.setFluid(state);
                touch(be);
                return ControlResult.ok("apothecary fluid -> " + state, Map.of("value", state.name()));
            }
            if ("botania.apothecary.craft".equals(controlId)) {
                var result = apothecary.trySetLastRecipe(actor(context));
                if (result == null || result.consumesAction()) {
                    touch(be);
                    return ControlResult.ok("apothecary recipe set", Map.of());
                }
                return ControlResult.fail("RECIPE_REJECTED", "No last recipe available");
            }
        }
        if (be instanceof AlfheimPortalBlockEntity portal
                && "botania.portal.light_pylons".equals(controlId)) {
            portal.lightPylons();
            touch(be);
            return ControlResult.ok("pylons lit", Map.of());
        }
        if (be instanceof HoveringHourglassBlockEntity hourglass) {
            if ("botania.hourglass.lock".equals(controlId)) {
                boolean value = boolArgument(args, !hourglass.lock);
                hourglass.lock = value;
                touch(be);
                return ControlResult.ok("lock -> " + value, Map.of("value", value));
            }
            if ("botania.hourglass.move".equals(controlId)) {
                boolean value = boolArgument(args, !hourglass.move);
                hourglass.move = value;
                touch(be);
                return ControlResult.ok("move -> " + value, Map.of("value", value));
            }
            if ("botania.hourglass.flip".equals(controlId)) {
                hourglass.flip = true;
                touch(be);
                return ControlResult.ok("hourglass flipped", Map.of());
            }
        }
        if (be instanceof AnimatedTorchBlockEntity torch) {
            if ("botania.torch.toggle".equals(controlId)) {
                torch.toggle();
                touch(be);
                return ControlResult.ok("torch toggled", Map.of("side", torch.side));
            }
            if ("botania.torch.rotate".equals(controlId)) {
                torch.handRotate();
                touch(be);
                return ControlResult.ok("torch rotated", Map.of("side", torch.side));
            }
        }
        return null;
    }

    // ------------------------------------------------------------------ containers

    private static List<ControlDescriptor> containerControls(BlockEntity be) {
        List<ControlDescriptor> controls = new ArrayList<>();
        if (!(be instanceof SimpleInventoryBlockEntity inventory)) {
            return controls;
        }
        Container container = inventory.getItemHandler();
        for (int i = 0; i < container.getContainerSize(); i++) {
            ItemStack stack = container.getItem(i);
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
                    ControlKind.TEXT_FIELD, TEXT, true, i == 0,
                    metadata));
        }
        return controls;
    }

    private ControlResult invokeContainer(BlockEntity be, String controlId,
                                          Map<String, Object> args) {
        if (!(be instanceof SimpleInventoryBlockEntity inventory)) {
            return ControlResult.fail("NO_INVENTORY", "Block has no public inventory");
        }
        int index;
        try {
            index = Integer.parseInt(controlId.substring(SLOT.length()));
        } catch (NumberFormatException error) {
            return ControlResult.fail("BAD_VALUE", "Bad slot index");
        }
        Container container = inventory.getItemHandler();
        if (index < 0 || index >= container.getContainerSize()) {
            return ControlResult.fail("OUT_OF_RANGE", "No such slot " + index);
        }
        String text = firstString(args, "value", "text", "item", "id");
        int amount = intArgument(args, 1, "amount", "count");
        if (text == null || text.isBlank() || "clear".equalsIgnoreCase(text.trim())) {
            container.setItem(index, ItemStack.EMPTY);
            container.setChanged();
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
        container.setItem(index, stack);
        container.setChanged();
        touch(be);
        return ControlResult.ok("slot " + index + " -> " + id + " x" + stack.getCount(),
                Map.of("slot", index, "item", id.toString(), "count", stack.getCount()));
    }

    // ------------------------------------------------------------------ helpers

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

    private static Float floatObject(Map<String, Object> args, String... keys) {
        for (String key : keys) {
            Object raw = args.get(key);
            if (raw instanceof Number number) {
                return number.floatValue();
            }
            if (raw != null) {
                try {
                    return Float.parseFloat(String.valueOf(raw).trim());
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

    /** The invoking AI player, or {@code null} when it vanished between guard and call. */
    private static net.minecraft.world.entity.player.Player actor(MachineContext context) {
        ServerLevel level = context.level(ServerLevel.class);
        return level == null ? null : ServerGuard.actor(context, level);
    }
}
