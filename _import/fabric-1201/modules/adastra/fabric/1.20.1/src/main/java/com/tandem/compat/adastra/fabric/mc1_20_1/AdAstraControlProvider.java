package com.tandem.compat.adastra.fabric.mc1_20_1;

import com.tandem.api.ControlAction;
import com.tandem.api.ControlCodes;
import com.tandem.api.ControlDescriptor;
import com.tandem.api.ControlKind;
import com.tandem.api.ControlResult;
import com.tandem.api.MachineContext;
import com.tandem.api.MachineControlProvider;
import earth.terrarium.adastra.common.blockentities.base.ContainerMachineBlockEntity;
import earth.terrarium.adastra.common.blockentities.base.EnergyContainerMachineBlockEntity;
import earth.terrarium.adastra.common.blockentities.base.MachineBlockEntity;
import earth.terrarium.adastra.common.blockentities.base.RedstoneControl;
import earth.terrarium.adastra.common.blockentities.base.RecipeMachineBlockEntity;
import earth.terrarium.adastra.common.blockentities.base.sideconfig.Configuration;
import earth.terrarium.adastra.common.blockentities.base.sideconfig.ConfigurationEntry;
import earth.terrarium.botarium.common.energy.impl.WrappedBlockEnergyContainer;
import earth.terrarium.botarium.common.fluid.base.BotariumFluidBlock;
import earth.terrarium.botarium.common.fluid.base.FluidContainer;
import earth.terrarium.botarium.common.fluid.base.FluidHolder;
import net.minecraft.core.Direction;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.Container;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.entity.BlockEntity;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;

/**
 * Tandem controls for Ad Astra machines on Fabric 1.20.1.
 *
 * <p>Only public machine block-entity methods are used: lit state, redstone policy, per-side
 * configuration, recipe progress, item slots, and read-only Botarium energy/fluid state. Fabric
 * has no standard energy or fluid capability, so generic energy/fluid transfer controls are not
 * emulated: they return {@code CAPABILITY_MISSING} instead of pretending to be a Forge handler.</p>
 */
final class AdAstraControlProvider implements MachineControlProvider {
    private static final String PREFIX = "ad_astra.";
    private static final String SIDE_PREFIX = PREFIX + "side.";
    private static final String SLOT_PREFIX = PREFIX + "container.slot.";
    private static final String LIT = PREFIX + "machine.lit";
    private static final String STATUS = PREFIX + "machine.status";
    private static final String REDSTONE = PREFIX + "machine.redstone";
    private static final String PROGRESS = PREFIX + "machine.progress";
    private static final String ENERGY = PREFIX + "energy.stored";
    private static final String FLUID = PREFIX + "fluid.stored";
    private static final String ENERGY_TRANSFER = PREFIX + "energy.transfer";
    private static final String FLUID_TRANSFER = PREFIX + "fluid.transfer";

    private static final Set<ControlAction> TOGGLE_ACTIONS =
            Set.of(ControlAction.CLICK, ControlAction.SET_VALUE, ControlAction.SELECT);
    private static final Set<ControlAction> SELECT_ACTIONS =
            Set.of(ControlAction.SELECT, ControlAction.SET_VALUE);
    private static final Set<ControlAction> VALUE_ACTIONS =
            Set.of(ControlAction.SET_VALUE, ControlAction.SUBMIT, ControlAction.CUSTOM);

    private final String providerId;
    private final String targetModId;
    private final String adapterVersion;
    private final String compiledApiVersion;

    AdAstraControlProvider(String providerId, String targetModId, String adapterVersion,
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
        if (context == null || !context.blockId().startsWith("ad_astra:")) {
            return false;
        }
        return context.blockEntity(BlockEntity.class) instanceof MachineBlockEntity;
    }

    @Override
    public List<ControlDescriptor> describe(MachineContext context) {
        BlockEntity blockEntity = context.blockEntity(BlockEntity.class);
        if (!(blockEntity instanceof MachineBlockEntity machine)) {
            return List.of();
        }
        try {
            List<ControlDescriptor> controls = new ArrayList<>();
            controls.add(new ControlDescriptor(LIT, "Machine lit", ControlKind.TOGGLE,
                    TOGGLE_ACTIONS, true, false, boolMetadata(machine.isLit())));
            Map<String, String> status = new LinkedHashMap<>();
            status.put("value", machine.isLit() ? "lit" : "idle");
            status.put("lit", Boolean.toString(machine.isLit()));
            status.put("redstone_powered", Boolean.toString(machine.isRedstonePowered()));
            if (machine instanceof ContainerMachineBlockEntity containerMachine) {
                status.put("can_function", Boolean.toString(containerMachine.canFunction()));
                status.put("redstone", containerMachine.getRedstoneControl().name());
            }
            controls.add(new ControlDescriptor(STATUS, "Machine status",
                    ControlKind.INDICATOR, Set.of(), true, false, status));

            if (machine instanceof ContainerMachineBlockEntity containerMachine) {
                controls.add(redstoneControl(containerMachine.getRedstoneControl()));
                addSideControls(controls, containerMachine.getSideConfig());
                addSlotControls(controls, containerMachine);
            }
            if (machine instanceof RecipeMachineBlockEntity<?> recipeMachine) {
                Map<String, String> progress = new LinkedHashMap<>();
                progress.put("value", Integer.toString(recipeMachine.cookTime()));
                progress.put("cook_time", Integer.toString(recipeMachine.cookTime()));
                progress.put("cook_time_total", Integer.toString(recipeMachine.cookTimeTotal()));
                float percent = recipeMachine.cookTimeTotal() <= 0 ? 0.0F
                        : (100.0F * recipeMachine.cookTime() / recipeMachine.cookTimeTotal());
                progress.put("percent", String.format(Locale.ROOT, "%.1f", percent));
                controls.add(new ControlDescriptor(PROGRESS, "Recipe progress",
                        ControlKind.INDICATOR, Set.of(), true, false, progress));
            }
            if (machine instanceof EnergyContainerMachineBlockEntity energyMachine) {
                WrappedBlockEnergyContainer energy = energyMachine.getEnergyStorage();
                if (energy != null) {
                    Map<String, String> metadata = new LinkedHashMap<>();
                    metadata.put("value", Long.toString(energy.getStoredEnergy()));
                    metadata.put("stored", Long.toString(energy.getStoredEnergy()));
                    metadata.put("capacity", Long.toString(energy.getMaxCapacity()));
                    metadata.put("unit", "E");
                    controls.add(new ControlDescriptor(ENERGY, "Stored energy",
                            ControlKind.INDICATOR, Set.of(), true, false, metadata));
                }
                Map<String, String> transfer = new LinkedHashMap<>();
                transfer.put("value", "");
                transfer.put("placeholder", "amount");
                transfer.put("reason", "CAPABILITY_MISSING");
                controls.add(new ControlDescriptor(ENERGY_TRANSFER, "Energy transfer (unsupported)",
                        ControlKind.TEXT_FIELD, VALUE_ACTIONS, true, false, transfer));
            }
            FluidContainer fluid = fluidContainer(machine);
            if (fluid != null) {
                Map<String, String> metadata = new LinkedHashMap<>();
                metadata.put("value", Long.toString(fluid.getFluids().isEmpty() ? 0
                        : fluid.getFluids().get(0).getFluidAmount()));
                metadata.put("tanks", Integer.toString(fluid.getSize()));
                List<String> names = new ArrayList<>();
                long total = 0;
                for (FluidHolder holder : fluid.getFluids()) {
                    total += holder.getFluidAmount();
                    if (!holder.isEmpty()) {
                        names.add(BuiltInRegistries.FLUID.getKey(holder.getFluid()) + "="
                                + holder.getFluidAmount());
                    }
                }
                metadata.put("total", Long.toString(total));
                metadata.put("fluids", String.join(",", names));
                controls.add(new ControlDescriptor(FLUID, "Stored fluid",
                        ControlKind.INDICATOR, Set.of(), true, false, metadata));
                Map<String, String> transfer = new LinkedHashMap<>();
                transfer.put("value", "");
                transfer.put("placeholder", "fluid_id");
                transfer.put("reason", "CAPABILITY_MISSING");
                controls.add(new ControlDescriptor(FLUID_TRANSFER, "Fluid transfer (unsupported)",
                        ControlKind.TEXT_FIELD, VALUE_ACTIONS, true, false, transfer));
            }
            return List.copyOf(controls);
        } catch (RuntimeException error) {
            return List.of();
        }
    }

    @Override
    public ControlResult invoke(MachineContext context, String controlId, ControlAction action,
                                Map<String, Object> arguments) {
        ControlResult guard = ServerGuard.verify(context);
        if (guard != null) {
            return guard;
        }
        BlockEntity blockEntity = context.blockEntity(BlockEntity.class);
        if (!(blockEntity instanceof MachineBlockEntity machine)) {
            return ControlResult.fail("AD_ASTRA_NO_MACHINE",
                    "Block entity is not an Ad Astra machine");
        }
        Map<String, Object> args = arguments == null ? Map.of() : arguments;
        try {
            if (LIT.equals(controlId)) {
                Boolean desired = desiredBoolean(args, machine.isLit());
                if (desired == null) {
                    return ControlResult.fail(ControlCodes.INVALID_ARGS,
                            "Expected true/false for machine lit state");
                }
                machine.setLit(desired);
                machine.sync();
                return ControlResult.ok("machine lit -> " + desired,
                        Map.of("control", controlId, "value", desired));
            }
            if (REDSTONE.equals(controlId)) {
                if (!(machine instanceof ContainerMachineBlockEntity containerMachine)) {
                    return ControlResult.fail("AD_ASTRA_NO_REDSTONE",
                            "This machine exposes no redstone policy");
                }
                RedstoneControl mode = parseEnum(RedstoneControl.values(),
                        firstString(args, "value", "text", "mode"));
                if (mode == null) {
                    return ControlResult.fail(ControlCodes.INVALID_ARGS,
                            "Expected one of " + optionNames(RedstoneControl.values()));
                }
                containerMachine.setRedstoneControl(mode);
                containerMachine.sync();
                return ControlResult.ok("redstone -> " + mode.name(),
                        Map.of("control", controlId, "value", mode.name()));
            }
            if (controlId.startsWith(SIDE_PREFIX)) {
                return invokeSide(machine, controlId, args);
            }
            if (controlId.startsWith(SLOT_PREFIX)) {
                return invokeSlot(machine, controlId, args);
            }
            if (ENERGY_TRANSFER.equals(controlId) || FLUID_TRANSFER.equals(controlId)) {
                return capabilityMissing(controlId);
            }
            if (STATUS.equals(controlId) || PROGRESS.equals(controlId)
                    || ENERGY.equals(controlId) || FLUID.equals(controlId)) {
                return ControlResult.fail(ControlCodes.READ_ONLY,
                        "Ad Astra status indicator '" + controlId + "' is read-only");
            }
        } catch (RuntimeException error) {
            return ControlResult.fail("AD_ASTRA_ERROR",
                    error.getClass().getSimpleName()
                            + (error.getMessage() == null ? "" : ": " + error.getMessage()));
        }
        return ControlResult.fail(ControlCodes.UNSUPPORTED_CONTROL,
                "Unknown Ad Astra control '" + controlId + "'");
    }

    private ControlResult invokeSide(MachineBlockEntity machine, String controlId,
                                     Map<String, Object> args) {
        if (!(machine instanceof ContainerMachineBlockEntity containerMachine)) {
            return ControlResult.fail("AD_ASTRA_NO_SIDE_CONFIG",
                    "This machine exposes no side configuration");
        }
        String suffix = controlId.substring(SIDE_PREFIX.length());
        int split = suffix.indexOf('.');
        if (split <= 0) {
            return ControlResult.fail(ControlCodes.INVALID_ARGS,
                    "Malformed side control '" + controlId + "'");
        }
        String typeName = suffix.substring(0, split);
        Direction side = Direction.byName(suffix.substring(split + 1));
        if (side == null) {
            return ControlResult.fail(ControlCodes.INVALID_ARGS,
                    "Unknown side in '" + controlId + "'");
        }
        for (ConfigurationEntry entry : containerMachine.getSideConfig()) {
            if (!entry.type().name().equalsIgnoreCase(typeName)) {
                continue;
            }
            Configuration value = parseEnum(Configuration.values(),
                    firstString(args, "value", "text", "mode"));
            if (value == null) {
                return ControlResult.fail(ControlCodes.INVALID_ARGS,
                        "Expected one of " + optionNames(Configuration.values()));
            }
            entry.set(side, value);
            containerMachine.sync();
            containerMachine.setChanged();
            return ControlResult.ok("side " + typeName + "." + side.getName() + " -> " + value.name(),
                    Map.of("control", controlId, "value", value.name()));
        }
        return ControlResult.fail("AD_ASTRA_NO_SIDE_ENTRY",
                "Machine exposes no '" + typeName + "' side configuration");
    }

    private ControlResult invokeSlot(MachineBlockEntity machine, String controlId,
                                     Map<String, Object> args) {
        if (!(machine instanceof ContainerMachineBlockEntity containerMachine)) {
            return ControlResult.fail("AD_ASTRA_NO_CONTAINER",
                    "This machine has no item container");
        }
        int slot;
        try {
            slot = Integer.parseInt(controlId.substring(SLOT_PREFIX.length()));
        } catch (NumberFormatException error) {
            return ControlResult.fail(ControlCodes.INVALID_ARGS,
                    "Malformed slot control '" + controlId + "'");
        }
        if (slot < 0 || slot >= containerMachine.getContainerSize()) {
            return ControlResult.fail("NO_SUCH_SLOT", "Slot " + slot + " does not exist");
        }
        String operation = firstString(args, "action", "operation", "op");
        String text = firstString(args, "value", "text", "item", "id");
        boolean clear = operation != null
                ? "clear".equalsIgnoreCase(operation.trim())
                : text == null || text.isBlank();
        ItemStack stack;
        if (clear) {
            stack = ItemStack.EMPTY;
        } else {
            ParsedItem parsed = parseItem(text, intArg(args, 1, "amount", "count"));
            if (parsed.error() != null) {
                return ControlResult.fail(ControlCodes.INVALID_ARGS, parsed.error());
            }
            stack = parsed.stack();
        }
        containerMachine.setItem(slot, stack);
        containerMachine.setChanged();
        return ControlResult.ok("slot " + slot + " -> " + (stack.isEmpty() ? ""
                        : BuiltInRegistries.ITEM.getKey(stack.getItem())),
                Map.of("control", controlId, "index", slot,
                        "value", stack.isEmpty() ? ""
                                : BuiltInRegistries.ITEM.getKey(stack.getItem()).toString()));
    }

    private static void addSideControls(List<ControlDescriptor> controls,
                                        List<ConfigurationEntry> entries) {
        for (ConfigurationEntry entry : entries) {
            for (Direction side : Direction.values()) {
                Configuration current = entry.get(side);
                Map<String, String> metadata = new LinkedHashMap<>();
                metadata.put("value", current.name());
                metadata.put("options", optionNames(Configuration.values()));
                metadata.put("type", entry.type().name());
                metadata.put("side", side.getName());
                controls.add(new ControlDescriptor(
                        SIDE_PREFIX + entry.type().name().toLowerCase(Locale.ROOT)
                                + "." + side.getName(),
                        entry.type().name() + " " + side.getName(),
                        ControlKind.DROPDOWN, SELECT_ACTIONS, true, false, metadata));
            }
        }
    }

    private static void addSlotControls(List<ControlDescriptor> controls,
                                        ContainerMachineBlockEntity machine) {
        int size = Math.max(0, Math.min(machine.getContainerSize(), 64));
        for (int slot = 0; slot < size; slot++) {
            ItemStack current = machine.getItem(slot);
            Map<String, String> metadata = new LinkedHashMap<>();
            metadata.put("value", current == null || current.isEmpty() ? ""
                    : BuiltInRegistries.ITEM.getKey(current.getItem()).toString());
            metadata.put("amount", current == null ? "0" : Integer.toString(current.getCount()));
            metadata.put("placeholder", "minecraft:item_id");
            metadata.put("action", "set|clear");
            metadata.put("index", Integer.toString(slot));
            metadata.put("size", Integer.toString(size));
            controls.add(new ControlDescriptor(SLOT_PREFIX + slot, "Machine slot " + slot,
                    ControlKind.TEXT_FIELD, VALUE_ACTIONS, true, false, metadata));
        }
    }

    private static ControlDescriptor redstoneControl(RedstoneControl current) {
        Map<String, String> metadata = new LinkedHashMap<>();
        metadata.put("value", current == null ? "" : current.name());
        metadata.put("options", optionNames(RedstoneControl.values()));
        return new ControlDescriptor(REDSTONE, "Redstone policy", ControlKind.DROPDOWN,
                SELECT_ACTIONS, true, false, metadata);
    }

    private static ControlResult capabilityMissing(String controlId) {
        return ControlResult.fail("CAPABILITY_MISSING",
                "Fabric exposes no standard energy/fluid capability; '" + controlId
                        + "' is not emulated by this adapter");
    }

    private static FluidContainer fluidContainer(MachineBlockEntity machine) {
        if (machine instanceof BotariumFluidBlock<?> fluidBlock) {
            return fluidBlock.getFluidContainer();
        }
        return null;
    }

    private static Map<String, String> boolMetadata(boolean value) {
        Map<String, String> metadata = new LinkedHashMap<>();
        metadata.put("value", Boolean.toString(value));
        metadata.put("options", "true,false");
        return metadata;
    }

    private static String optionNames(Enum<?>[] values) {
        StringBuilder builder = new StringBuilder();
        for (Enum<?> value : values) {
            if (builder.length() > 0) {
                builder.append(',');
            }
            builder.append(value.name());
        }
        return builder.toString();
    }

    private static <E extends Enum<E>> E parseEnum(E[] values, String text) {
        if (text == null) {
            return null;
        }
        String wanted = text.trim().toUpperCase(Locale.ROOT).replace('-', '_');
        for (E value : values) {
            if (value.name().equals(wanted)) {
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
        if ("true".equals(text) || "on".equals(text) || "yes".equals(text) || "1".equals(text)) {
            return true;
        }
        if ("false".equals(text) || "off".equals(text) || "no".equals(text) || "0".equals(text)) {
            return false;
        }
        return null;
    }

    private static ParsedItem parseItem(String text, int amount) {
        if (text == null || text.isBlank()) {
            return new ParsedItem(ItemStack.EMPTY, "An item id is required");
        }
        ResourceLocation id = ResourceLocation.tryParse(text.trim());
        if (id == null) {
            return new ParsedItem(ItemStack.EMPTY, "Invalid item id '" + text + "'");
        }
        Item item = BuiltInRegistries.ITEM.get(id);
        if (item == null || item == Items.AIR) {
            return new ParsedItem(ItemStack.EMPTY, "Unknown item id '" + text + "'");
        }
        return new ParsedItem(new ItemStack(item, Math.max(1, Math.min(amount, 64))), null);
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

    private static int intArg(Map<String, Object> args, int fallback, String... keys) {
        for (String key : keys) {
            Object raw = args.get(key);
            if (raw instanceof Number number) {
                return number.intValue();
            }
            if (raw != null) {
                try {
                    return Integer.parseInt(String.valueOf(raw).trim());
                } catch (NumberFormatException ignored) {
                    return fallback;
                }
            }
        }
        return fallback;
    }

    private record ParsedItem(ItemStack stack, String error) {
    }
}
