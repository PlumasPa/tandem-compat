package com.tandem.compat.silentgear.neoforge.mc1_21_1;

import com.tandem.api.ControlAction;
import com.tandem.api.ControlDescriptor;
import com.tandem.api.ControlKind;
import com.tandem.api.ControlResult;
import com.tandem.api.MachineContext;
import com.tandem.api.MachineControlProvider;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.silentchaos512.gear.api.item.GearItem;
import net.silentchaos512.gear.api.item.GearType;
import net.silentchaos512.gear.api.part.MaterialGrade;
import net.silentchaos512.gear.api.traits.TraitInstance;
import net.silentchaos512.gear.block.SgContainerBlockEntity;
import net.silentchaos512.gear.block.alloymaker.AlloyMakerBlockEntity;
import net.silentchaos512.gear.block.charger.ChargerBlockEntity;
import net.silentchaos512.gear.block.grader.GraderBlockEntity;
import net.silentchaos512.gear.block.salvager.SalvagerBlockEntity;
import net.silentchaos512.gear.block.stoneanvil.StoneAnvilBlockEntity;
import net.silentchaos512.gear.core.component.GearPropertiesData;
import net.silentchaos512.gear.gear.material.MaterialInstance;
import net.silentchaos512.gear.setup.SgDataComponents;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;

/**
 * Tandem controls for Silent Gear (4.0.x, NeoForge 1.21.1).
 *
 * <p>Silent Gear has real machine menus and block entities for the alloy maker, charger, grader,
 * metal press, salvager and stone anvil. It has no single "gear GUI": gear/part state lives in
 * public data components. This adapter therefore exposes both machine slots and read-only
 * equipment/material/tool state for gear stacks found in those slots.</p>
 *
 * <p>Controls:</p>
 * <ul>
 *   <li>{@code silentgear.machine}, {@code .size} &mdash; machine family and slot count;</li>
 *   <li>{@code silentgear.slot.<n>} &mdash; real server-side item slot, settable with
 *       {@code item=<id>} or {@code action=clear}; output slots reject insertion through the
 *       block entity's own {@code canPlaceItem};</li>
 *   <li>{@code silentgear.slot.<n>.gear_type}, {@code .durability}, {@code .materials},
 *       {@code .grade}, {@code .traits}, {@code .part_type} &mdash; read-only gear state from
 *       public {@link SgDataComponents};</li>
 *   <li>{@code silentgear.alloymaker.*}, {@code .charger.*}, {@code .grader.*},
 *       {@code .salvager.*}, {@code .anvil.*} &mdash; machine-specific read-only state.</li>
 * </ul>
 *
 * <p>No NBT is written directly and no client {@code Screen} is read or clicked.</p>
 */
final class SilentGearControlProvider implements MachineControlProvider {
    private static final String PREFIX = "silentgear.";
    private static final String SLOT = PREFIX + "slot.";
    private static final Set<ControlAction> SLOT_ACTIONS =
            Set.of(ControlAction.SET_VALUE, ControlAction.SUBMIT, ControlAction.CUSTOM);

    private final String providerId;
    private final String targetModId;
    private final String adapterVersion;
    private final String compiledApiVersion;

    SilentGearControlProvider(String providerId, String targetModId, String adapterVersion,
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
        return blockEntity instanceof SgContainerBlockEntity
                || blockEntity instanceof StoneAnvilBlockEntity;
    }

    @Override
    public List<ControlDescriptor> describe(MachineContext context) {
        if (context == null) {
            return List.of();
        }
        BlockEntity blockEntity = context.blockEntity(BlockEntity.class);
        if (blockEntity == null) {
            return List.of();
        }
        List<ControlDescriptor> controls = new ArrayList<>();
        try {
            Map<String, String> machine = new LinkedHashMap<>();
            machine.put("value", blockEntity.getClass().getSimpleName());
            controls.add(new ControlDescriptor(PREFIX + "machine", "Silent Gear machine",
                    ControlKind.INDICATOR, Set.of(), true, false, machine));

            if (blockEntity instanceof SgContainerBlockEntity container) {
                addSlots(controls, container);
                addMachineSpecific(controls, container);
            } else if (blockEntity instanceof StoneAnvilBlockEntity anvil) {
                ItemStack item = anvil.getItem();
                controls.add(stackIndicator(PREFIX + "anvil.item", "Stone anvil item", item));
                addGearState(controls, PREFIX + "anvil.item", item);
            }
        } catch (RuntimeException ignored) {
            // A single broken component must not hide the rest of the machine.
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
        BlockEntity blockEntity = context.blockEntity(BlockEntity.class);
        if (blockEntity == null) {
            return ControlResult.fail("SG_NO_BLOCK_ENTITY",
                    "Block entity is not a Silent Gear machine");
        }
        Map<String, Object> args = arguments == null ? Map.of() : arguments;
        try {
            if (controlId.startsWith(SLOT) && blockEntity instanceof SgContainerBlockEntity container) {
                if (controlId.contains(".gear_type") || controlId.contains(".durability")
                        || controlId.contains(".materials") || controlId.contains(".grade")
                        || controlId.contains(".traits") || controlId.contains(".part_type")) {
                    return ControlResult.fail("READ_ONLY", "Gear state is read-only");
                }
                return invokeSlot(container, controlId, args);
            }
            if (controlId.startsWith(PREFIX)) {
                return ControlResult.fail("READ_ONLY",
                        "Silent Gear machine state is read-only; move items through the normal "
                                + "container slots");
            }
        } catch (RuntimeException error) {
            return ControlResult.fail("SILENTGEAR_ERROR",
                    error.getClass().getSimpleName()
                            + (error.getMessage() == null ? "" : ": " + error.getMessage()));
        }
        return ControlResult.fail("UNKNOWN_CONTROL",
                "Unknown Silent Gear control '" + controlId + "'");
    }

    // ------------------------------------------------------------------ describe

    private static void addSlots(List<ControlDescriptor> controls,
                                 SgContainerBlockEntity container) {
        int size = container.getContainerSize();
        Map<String, String> sizeMetadata = new LinkedHashMap<>();
        sizeMetadata.put("value", Integer.toString(size));
        controls.add(new ControlDescriptor(PREFIX + "size", "Slot count",
                ControlKind.INDICATOR, Set.of(), true, false, sizeMetadata));

        for (int index = 0; index < size; index++) {
            ItemStack stack = container.getItem(index);
            Map<String, String> metadata = new LinkedHashMap<>();
            metadata.put("value", stack.isEmpty() ? ""
                    : BuiltInRegistries.ITEM.getKey(stack.getItem()).toString());
            metadata.put("amount", Integer.toString(stack.getCount()));
            metadata.put("index", Integer.toString(index));
            metadata.put("size", Integer.toString(size));
            metadata.put("options", "item_id");
            metadata.put("action", "set|clear");
            controls.add(new ControlDescriptor(SLOT + index, "Slot " + index,
                    ControlKind.TEXT_FIELD, SLOT_ACTIONS, true, false, metadata));
            addGearState(controls, SLOT + index, stack);
        }
    }

    private static void addGearState(List<ControlDescriptor> controls, String prefix,
                                     ItemStack stack) {
        if (stack == null || stack.isEmpty() || !(stack.getItem() instanceof GearItem gearItem)) {
            return;
        }
        GearType type = gearItem.getGearType();
        controls.add(indicator(prefix + ".gear_type", "Gear type",
                type == null ? "" : type.toString()));
        controls.add(indicator(prefix + ".durability", "Gear durability",
                stack.getDamageValue() + "/" + stack.getMaxDamage()));

        List<MaterialInstance> materials = stack.get(SgDataComponents.MATERIAL_LIST.get());
        if (materials != null && !materials.isEmpty()) {
            StringBuilder joined = new StringBuilder();
            for (MaterialInstance material : materials) {
                if (material == null) {
                    continue;
                }
                if (joined.length() > 0) {
                    joined.append(',');
                }
                joined.append(material.getId());
            }
            controls.add(indicator(prefix + ".materials", "Gear materials", joined.toString()));
        } else {
            MaterialInstance single = stack.get(SgDataComponents.MATERIAL_SINGLE.get());
            if (single != null) {
                controls.add(indicator(prefix + ".materials", "Gear materials",
                        single.getId().toString()));
            }
        }

        MaterialGrade grade = stack.get(SgDataComponents.MATERIAL_GRADE.get());
        if (grade != null) {
            controls.add(indicator(prefix + ".grade", "Material grade", grade.name()));
        }
        var partType = stack.get(SgDataComponents.PART_TYPE.get());
        if (partType != null) {
            controls.add(indicator(prefix + ".part_type", "Part type", partType.toString()));
        }

        GearPropertiesData properties = stack.get(SgDataComponents.GEAR_PROPERTIES.get());
        if (properties != null) {
            List<TraitInstance> traits = properties.getTraits();
            if (traits != null && !traits.isEmpty()) {
                StringBuilder joined = new StringBuilder();
                for (TraitInstance trait : traits) {
                    if (trait == null) {
                        continue;
                    }
                    if (joined.length() > 0) {
                        joined.append(',');
                    }
                    joined.append(trait.getTraitId()).append('=').append(trait.getLevel());
                }
                controls.add(indicator(prefix + ".traits", "Gear traits", joined.toString()));
            }
        }
    }

    private static void addMachineSpecific(List<ControlDescriptor> controls,
                                           SgContainerBlockEntity container) {
        if (container instanceof AlloyMakerBlockEntity<?> alloyMaker) {
            controls.add(indicator(PREFIX + "alloymaker.inputs", "Alloy maker inputs",
                    Integer.toString(alloyMaker.getInputSlotCount())));
            controls.add(indicator(PREFIX + "alloymaker.output", "Alloy maker output slot",
                    Integer.toString(alloyMaker.getOutputSlotIndex())));
            ItemStack hint = alloyMaker.getHintStack();
            controls.add(indicator(PREFIX + "alloymaker.hint", "Alloy maker hint",
                    hint.isEmpty() ? ""
                            : BuiltInRegistries.ITEM.getKey(hint.getItem()).toString()));
        }
        if (container instanceof ChargerBlockEntity<?> charger) {
            ItemStack input = charger.getItem(0);
            controls.add(indicator(PREFIX + "charger.chargeable", "Input can be charged",
                    Boolean.toString(!input.isEmpty() && ChargerBlockEntity.canCharge(input))));
        }
        if (container instanceof GraderBlockEntity grader) {
            ItemStack input = grader.getItem(0);
            controls.add(indicator(PREFIX + "grader.gradeable", "Input can be graded",
                    Boolean.toString(!input.isEmpty() && GraderBlockEntity.canGrade(input))));
            controls.add(indicator(PREFIX + "grader.catalyst_tier", "Catalyst tier",
                    Integer.toString(GraderBlockEntity.getCatalystTier(grader.getItem(1)))));
        }
        if (container instanceof SalvagerBlockEntity salvager) {
            ItemStack input = salvager.getInputItem();
            controls.add(indicator(PREFIX + "salvager.input", "Salvage input",
                    input.isEmpty() ? ""
                            : BuiltInRegistries.ITEM.getKey(input.getItem()).toString()));
        }
    }

    // ------------------------------------------------------------------ invoke

    private static ControlResult invokeSlot(SgContainerBlockEntity container, String controlId,
                                            Map<String, Object> args) {
        int index = parseIndex(controlId.substring(SLOT.length()));
        int size = container.getContainerSize();
        if (index < 0 || index >= size) {
            return ControlResult.fail("NO_SUCH_SLOT",
                    "Slot " + index + " does not exist (size " + size + ")");
        }
        String operation = firstString(args, "action", "operation", "op");
        String text = firstString(args, "value", "text", "item", "id");
        boolean clear = isClear(operation, text);
        if (clear) {
            container.setItem(index, ItemStack.EMPTY);
            container.setChanged();
            Map<String, Object> data = new LinkedHashMap<>();
            data.put("control", controlId);
            data.put("index", index);
            data.put("value", "");
            return ControlResult.ok("slot " + index + " cleared", data);
        }
        ItemStack parsed = parseItem(text);
        if (parsed.isEmpty()) {
            return ControlResult.fail("BAD_VALUE",
                    "Unknown or missing item id '" + text + "'");
        }
        if (!container.canPlaceItem(index, parsed)) {
            return ControlResult.fail("SLOT_REJECTED",
                    "Slot " + index + " does not accept " + text);
        }
        container.setItem(index, parsed);
        container.setChanged();
        Map<String, Object> data = new LinkedHashMap<>();
        data.put("control", controlId);
        data.put("index", index);
        data.put("value", BuiltInRegistries.ITEM.getKey(parsed.getItem()).toString());
        data.put("amount", parsed.getCount());
        return ControlResult.ok("slot " + index + " -> " + data.get("value"), data);
    }

    // ------------------------------------------------------------------ helpers

    private static ControlDescriptor stackIndicator(String id, String label, ItemStack stack) {
        Map<String, String> metadata = new LinkedHashMap<>();
        metadata.put("value", stack == null || stack.isEmpty() ? ""
                : BuiltInRegistries.ITEM.getKey(stack.getItem()).toString());
        metadata.put("amount", Integer.toString(stack == null ? 0 : stack.getCount()));
        return new ControlDescriptor(id, label, ControlKind.INDICATOR, Set.of(), true, false,
                metadata);
    }

    private static ControlDescriptor indicator(String id, String label, String value) {
        Map<String, String> metadata = new LinkedHashMap<>();
        metadata.put("value", value == null ? "" : value);
        return new ControlDescriptor(id, label, ControlKind.INDICATOR, Set.of(), true, false,
                metadata);
    }

    private static int parseIndex(String raw) {
        try {
            return Integer.parseInt(raw.trim());
        } catch (NumberFormatException error) {
            return -1;
        }
    }

    private static boolean isClear(String operation, String text) {
        if (operation != null) {
            String op = operation.trim().toLowerCase(Locale.ROOT);
            return "clear".equals(op) || "remove".equals(op) || "reset".equals(op)
                    || "empty".equals(op) || "delete".equals(op);
        }
        return text == null || text.isBlank();
    }

    private static ItemStack parseItem(String text) {
        if (text == null || text.isBlank()) {
            return ItemStack.EMPTY;
        }
        ResourceLocation id = ResourceLocation.tryParse(text.trim());
        if (id == null) {
            return ItemStack.EMPTY;
        }
        Item item = BuiltInRegistries.ITEM.get(id);
        if (item == null || item == Items.AIR) {
            return ItemStack.EMPTY;
        }
        return new ItemStack(item);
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
