package com.tandem.compat.projecte.neoforge.mc1_21_1;

import com.tandem.api.ControlAction;
import com.tandem.api.ControlDescriptor;
import com.tandem.api.ControlKind;
import com.tandem.api.ControlResult;
import com.tandem.api.MachineContext;
import com.tandem.api.MachineControlProvider;
import moze_intel.projecte.api.ItemInfo;
import moze_intel.projecte.gameObjs.block_entities.AlchBlockEntityChest;
import moze_intel.projecte.gameObjs.block_entities.CollectorMK1BlockEntity;
import moze_intel.projecte.gameObjs.block_entities.CondenserBlockEntity;
import moze_intel.projecte.gameObjs.block_entities.DMFurnaceBlockEntity;
import moze_intel.projecte.gameObjs.block_entities.RelayMK1BlockEntity;
import moze_intel.projecte.gameObjs.container.CondenserContainer;
import moze_intel.projecte.gameObjs.container.TransmutationContainer;
import moze_intel.projecte.gameObjs.container.inventory.TransmutationInventory;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.neoforged.neoforge.items.IItemHandler;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;

/**
 * Tandem controls for ProjectE (1.1.x, NeoForge 1.21.1).
 *
 * <p>ProjectE has two kinds of screens: hand-held containers (transmutation tablet, alchemical
 * bag, philosophers' stone) and block-entity menus (condenser, collector, relay, matter furnace,
 * alchemical chest). This adapter uses only public server-side APIs: the container's
 * {@link TransmutationInventory}, block-entity inventories, EMC getters and the public
 * {@link ItemInfo} lock value.</p>
 *
 * <p>Controls:</p>
 * <ul>
 *   <li>{@code projecte.transmutation.emc|knowledge|full_knowledge|filter} &mdash; EMC, learned
 *       item count, full-knowledge flag and the server-side search filter;</li>
 *   <li>{@code projecte.transmutation.page.next|previous} &mdash; page through the knowledge
 *       list;</li>
 *   <li>{@code projecte.condenser.emc|required|progress|lock} and
 *       {@code condenser.input.<n>}/{@code .output.<n>} &mdash; read-only condenser state;</li>
 *   <li>{@code projecte.collector.*}, {@code .relay.*}, {@code .furnace.*},
 *       {@code .chest.inventory.<n>} &mdash; read-only block-entity state.</li>
 * </ul>
 *
 * <p>Actions that consume items/EMC are deliberately left to normal slot actions. No NBT is
 * written directly.</p>
 */
final class ProjectEControlProvider implements MachineControlProvider {
    private static final String PREFIX = "projecte.";
    private static final String TRANSMUTATION = PREFIX + "transmutation.";
    private static final String CONDENSER = PREFIX + "condenser.";
    private static final String COLLECTOR = PREFIX + "collector.";
    private static final String RELAY = PREFIX + "relay.";
    private static final String FURNACE = PREFIX + "furnace.";
    private static final String CHEST = PREFIX + "chest.";

    private static final Set<ControlAction> BUTTON_ACTIONS =
            Set.of(ControlAction.CLICK, ControlAction.SUBMIT, ControlAction.CUSTOM);
    private static final Set<ControlAction> TEXT_ACTIONS =
            Set.of(ControlAction.SET_VALUE, ControlAction.SUBMIT, ControlAction.CUSTOM);

    private final String providerId;
    private final String targetModId;
    private final String adapterVersion;
    private final String compiledApiVersion;

    ProjectEControlProvider(String providerId, String targetModId, String adapterVersion,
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
        if (blockEntity instanceof CondenserBlockEntity
                || blockEntity instanceof CollectorMK1BlockEntity
                || blockEntity instanceof RelayMK1BlockEntity
                || blockEntity instanceof DMFurnaceBlockEntity
                || blockEntity instanceof AlchBlockEntityChest) {
            return true;
        }
        return context.menu(TransmutationContainer.class) != null
                || context.menu(CondenserContainer.class) != null;
    }

    @Override
    public List<ControlDescriptor> describe(MachineContext context) {
        if (context == null) {
            return List.of();
        }
        List<ControlDescriptor> controls = new ArrayList<>();
        try {
            TransmutationContainer transmutation = context.menu(TransmutationContainer.class);
            if (transmutation != null) {
                addTransmutation(controls, transmutation.transmutationInventory);
            }
            BlockEntity blockEntity = context.blockEntity(BlockEntity.class);
            if (blockEntity instanceof CondenserBlockEntity condenser) {
                addCondenser(controls, condenser, context.menu(CondenserContainer.class));
            } else if (blockEntity instanceof CollectorMK1BlockEntity collector) {
                addCollector(controls, collector);
            } else if (blockEntity instanceof RelayMK1BlockEntity relay) {
                addRelay(controls, relay);
            } else if (blockEntity instanceof DMFurnaceBlockEntity furnace) {
                addFurnace(controls, furnace);
            } else if (blockEntity instanceof AlchBlockEntityChest chest) {
                addInventory(controls, CHEST + "inventory.", chest.getInventory());
            }
        } catch (RuntimeException ignored) {
            // A broken component must not hide the rest of the machine.
        }
        return List.copyOf(controls);
    }

    @Override
    public ControlResult invoke(MachineContext context, String controlId, ControlAction action,
                                Map<String, Object> arguments) {
        ServerLevel level = context == null ? null : context.level(ServerLevel.class);
        boolean menuOnly = context != null && context.blockEntity(BlockEntity.class) == null;
        ControlResult guard = menuOnly
                ? ServerGuard.verifyMenuOnly(context)
                : ServerGuard.verify(context);
        if (guard != null) {
            return guard;
        }
        Map<String, Object> args = arguments == null ? Map.of() : arguments;
        try {
            if (controlId.startsWith(TRANSMUTATION)) {
                return invokeTransmutation(context, controlId, args);
            }
            if (controlId.startsWith(PREFIX)) {
                return ControlResult.fail("READ_ONLY",
                        "ProjectE block-entity state is read-only; use normal slot actions");
            }
        } catch (RuntimeException error) {
            return ControlResult.fail("PROJECTE_ERROR",
                    error.getClass().getSimpleName()
                            + (error.getMessage() == null ? "" : ": " + error.getMessage()));
        }
        return ControlResult.fail("UNKNOWN_CONTROL",
                "Unknown ProjectE control '" + controlId + "'");
    }

    // ------------------------------------------------------------------ transmutation

    private static void addTransmutation(List<ControlDescriptor> controls,
                                         TransmutationInventory inventory) {
        if (inventory == null) {
            return;
        }
        controls.add(indicator(TRANSMUTATION + "emc", "Available EMC",
                inventory.getAvailableEmc().toString()));
        controls.add(indicator(TRANSMUTATION + "knowledge", "Learned items",
                Integer.toString(inventory.provider.getKnowledge().size())));
        controls.add(indicator(TRANSMUTATION + "full_knowledge", "Full knowledge",
                Boolean.toString(inventory.provider.hasFullKnowledge())));

        Map<String, String> filter = new LinkedHashMap<>();
        filter.put("value", inventory.filter == null ? "" : inventory.filter.toString());
        filter.put("options", "search_text");
        controls.add(new ControlDescriptor(TRANSMUTATION + "filter", "Transmutation filter",
                ControlKind.TEXT_FIELD, TEXT_ACTIONS, true, false, filter));

        Map<String, String> previous = new LinkedHashMap<>();
        previous.put("value", "");
        previous.put("action", "previous page");
        controls.add(new ControlDescriptor(TRANSMUTATION + "page.previous", "Previous page",
                ControlKind.BUTTON, BUTTON_ACTIONS, inventory.hasPreviousPage(), false, previous));
        Map<String, String> next = new LinkedHashMap<>();
        next.put("value", "");
        next.put("action", "next page");
        controls.add(new ControlDescriptor(TRANSMUTATION + "page.next", "Next page",
                ControlKind.BUTTON, BUTTON_ACTIONS, inventory.hasNextPage(), false, next));

        IItemHandler inputs = inventory.provider.getInputAndLocks();
        addInventory(controls, TRANSMUTATION, inputs);
    }

    private ControlResult invokeTransmutation(MachineContext context, String controlId,
                                              Map<String, Object> args) {
        TransmutationContainer container = context.menu(TransmutationContainer.class);
        if (container == null) {
            return ControlResult.fail("MENU_NOT_OPEN",
                    "Open the transmutation tablet to change its filter or page");
        }
        TransmutationInventory inventory = container.transmutationInventory;
        if (inventory == null) {
            return ControlResult.fail("TRANSMUTATION_UNAVAILABLE",
                    "The transmutation inventory is not available");
        }
        if ((TRANSMUTATION + "filter").equals(controlId)) {
            String text = firstString(args, "value", "text", "filter", "query");
            inventory.updateFilter(text == null ? "" : text);
            Map<String, Object> data = new LinkedHashMap<>();
            data.put("control", controlId);
            data.put("value", text == null ? "" : text);
            return ControlResult.ok("transmutation filter updated", data);
        }
        if ((TRANSMUTATION + "page.next").equals(controlId)) {
            if (!inventory.hasNextPage()) {
                return ControlResult.fail("NO_NEXT_PAGE", "There is no next transmutation page");
            }
            inventory.nextPage();
            Map<String, Object> data = new LinkedHashMap<>();
            data.put("control", controlId);
            return ControlResult.ok("moved to the next transmutation page", data);
        }
        if ((TRANSMUTATION + "page.previous").equals(controlId)) {
            if (!inventory.hasPreviousPage()) {
                return ControlResult.fail("NO_PREVIOUS_PAGE",
                        "There is no previous transmutation page");
            }
            inventory.previousPage();
            Map<String, Object> data = new LinkedHashMap<>();
            data.put("control", controlId);
            return ControlResult.ok("moved to the previous transmutation page", data);
        }
        return ControlResult.fail("READ_ONLY", "Transmutation state is read-only");
    }

    // ------------------------------------------------------------------ block entities

    private static void addCondenser(List<ControlDescriptor> controls,
                                     CondenserBlockEntity condenser,
                                     CondenserContainer menu) {
        controls.add(indicator(CONDENSER + "emc", "Condenser EMC",
                Long.toString(condenser.displayEmc)));
        controls.add(indicator(CONDENSER + "required", "Condenser required EMC",
                Long.toString(condenser.requiredEmc)));
        controls.add(indicator(CONDENSER + "progress", "Condenser progress",
                Integer.toString(menu == null ? 0 : menu.getProgressScaled())));
        ItemInfo lock = condenser.getLockInfo();
        controls.add(indicator(CONDENSER + "lock", "Condenser lock",
                lock == null ? "" : lock.toString()));
        addInventory(controls, CONDENSER + "input.", condenser.getInput());
        addInventory(controls, CONDENSER + "output.", condenser.getOutput());
    }

    private static void addCollector(List<ControlDescriptor> controls,
                                     CollectorMK1BlockEntity collector) {
        controls.add(indicator(COLLECTOR + "emc", "Collector EMC",
                collector.getStoredEmc() + "/" + collector.getMaximumEmc()));
        controls.add(indicator(COLLECTOR + "goal", "EMC to next goal",
                Long.toString(collector.getEmcToNextGoal())));
        controls.add(indicator(COLLECTOR + "charge", "Item charge",
                Double.toString(collector.getItemCharge())));
        controls.add(indicator(COLLECTOR + "fuel", "Fuel progress",
                Double.toString(collector.getFuelProgress())));
        controls.add(indicator(COLLECTOR + "sun", "Sun level",
                Integer.toString(collector.getSunLevel())));
        addInventory(controls, COLLECTOR + "input.", collector.getInput());
        addInventory(controls, COLLECTOR + "aux.", collector.getAux());
    }

    private static void addRelay(List<ControlDescriptor> controls, RelayMK1BlockEntity relay) {
        controls.add(indicator(RELAY + "emc", "Relay EMC",
                relay.getStoredEmc() + "/" + relay.getMaximumEmc()));
        controls.add(indicator(RELAY + "charge", "Item charge",
                Double.toString(relay.getItemChargeProportion())));
        controls.add(indicator(RELAY + "bonus", "Bonus EMC",
                Double.toString(relay.getBonusToAdd())));
        addInventory(controls, RELAY + "input.", relay.getInput());
        addInventory(controls, RELAY + "output.", relay.getOutput());
    }

    private static void addFurnace(List<ControlDescriptor> controls,
                                   DMFurnaceBlockEntity furnace) {
        controls.add(indicator(FURNACE + "emc", "Furnace EMC",
                furnace.getStoredEmc() + "/" + furnace.getMaximumEmc()));
        controls.add(indicator(FURNACE + "lit", "Furnace lit",
                Boolean.toString(furnace.isLit())));
        controls.add(indicator(FURNACE + "burn_progress", "Burn progress",
                Float.toString(furnace.getBurnProgress())));
        controls.add(indicator(FURNACE + "cook_progress", "Cook progress",
                furnace.cookingProgress + "/" + furnace.cookingTotalTime));
        addInventory(controls, FURNACE + "input.", furnace.getInput());
        addInventory(controls, FURNACE + "fuel.", furnace.getFuel());
        addInventory(controls, FURNACE + "output.", furnace.getOutput());
    }

    private static void addInventory(List<ControlDescriptor> controls, String prefix,
                                     IItemHandler inventory) {
        if (inventory == null) {
            return;
        }
        int slots = inventory.getSlots();
        for (int index = 0; index < slots; index++) {
            ItemStack stack = inventory.getStackInSlot(index);
            Map<String, String> metadata = new LinkedHashMap<>();
            metadata.put("value", stack.isEmpty() ? ""
                    : BuiltInRegistries.ITEM.getKey(stack.getItem()).toString());
            metadata.put("amount", Integer.toString(stack.getCount()));
            metadata.put("index", Integer.toString(index));
            metadata.put("size", Integer.toString(slots));
            controls.add(new ControlDescriptor(prefix + index, "Slot " + index,
                    ControlKind.INDICATOR, Set.of(), true, false, metadata));
        }
    }

    // ------------------------------------------------------------------ helpers

    private static ControlDescriptor indicator(String id, String label, String value) {
        Map<String, String> metadata = new LinkedHashMap<>();
        metadata.put("value", value == null ? "" : value);
        return new ControlDescriptor(id, label, ControlKind.INDICATOR, Set.of(), true, false,
                metadata);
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
