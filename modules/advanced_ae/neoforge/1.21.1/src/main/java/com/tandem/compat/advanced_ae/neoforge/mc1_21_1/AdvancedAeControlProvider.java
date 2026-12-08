package com.tandem.compat.advanced_ae.neoforge.mc1_21_1;

import appeng.api.stacks.GenericStack;
import appeng.helpers.externalstorage.GenericStackInv;
import com.tandem.api.ControlAction;
import com.tandem.api.ControlDescriptor;
import com.tandem.api.ControlKind;
import com.tandem.api.ControlResult;
import com.tandem.api.MachineContext;
import net.pedroksl.advanced_ae.common.entities.ReactionChamberEntity;
import net.pedroksl.advanced_ae.common.logic.AdvPatternProviderLogic;
import net.pedroksl.advanced_ae.common.logic.AdvPatternProviderLogicHost;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;

/**
 * Advanced AE controls.
 *
 * <p>AE2-compatible parts (advanced IO bus, stock export bus, advanced pattern provider, quantum
 * crafter terminal) are handled by the shared public-API surface. The reaction chamber adds
 * read-only progress / working / tank state from its public getters. Its own config manager is
 * exposed through the generic setting controls.</p>
 */
final class AdvancedAeControlProvider extends Ae2PartControlProvider {
    private static final String REACTION = "advanced_ae.reaction.";

    AdvancedAeControlProvider(String providerId, String targetModId, String adapterVersion,
                              String compiledApiVersion) {
        super(providerId, targetModId, adapterVersion, compiledApiVersion, "advanced_ae.");
    }

    @Override
    public boolean supports(MachineContext context) {
        return super.supports(context) || reaction(context) != null;
    }

    @Override
    public List<ControlDescriptor> describe(MachineContext context) {
        List<ControlDescriptor> controls = new ArrayList<>(super.describe(context));
        for (Target target : targets(context)) {
            if (target.object() instanceof AdvPatternProviderLogicHost host) {
                try {
                    describeAdvPattern(controls, target, host);
                } catch (RuntimeException ignored) {
                    // A broken advanced provider must not hide the rest of the surface.
                }
            }
        }
        ReactionChamberEntity chamber = reaction(context);
        if (chamber == null) {
            return List.copyOf(controls);
        }
        Target target = new Target(null, chamber);
        Map<String, String> workingMeta = targetMeta(target);
        workingMeta.put("value", Boolean.toString(safeWorking(chamber)));
        controls.add(new ControlDescriptor(REACTION + "working", "Working", ControlKind.INDICATOR,
                Set.of(), false, false, workingMeta));
        Map<String, String> progressMeta = targetMeta(target);
        progressMeta.put("value", Integer.toString(safeProgress(chamber)));
        progressMeta.put("max", Integer.toString(safeMaxProgress(chamber)));
        progressMeta.put("unit", "tick");
        controls.add(new ControlDescriptor(REACTION + "progress", "Progress",
                ControlKind.INDICATOR, Set.of(), false, false, progressMeta));
        try {
            GenericStackInv tank = chamber.getTank();
            if (tank != null) {
                int size = Math.max(0, tank.size());
                for (int slot = 0; slot < size; slot++) {
                    GenericStack stack = tank.getStack(slot);
                    Map<String, String> meta = targetMeta(target);
                    meta.put("slot", Integer.toString(slot));
                    meta.put("value", stack == null ? "" : stack.what().getId().toString());
                    meta.put("amount", stack == null ? "0" : Long.toString(stack.amount()));
                    controls.add(new ControlDescriptor(REACTION + "tank." + slot,
                            "Tank " + slot, ControlKind.INDICATOR, Set.of(), false, false, meta));
                }
            }
        } catch (RuntimeException ignored) {
        }
        return List.copyOf(controls);
    }

    @Override
    protected ControlResult dispatch(MachineContext context, String controlId, ControlAction action,
                                     Map<String, Object> args) {
        if (controlId != null && controlId.startsWith(REACTION)) {
            return ControlResult.fail("READ_ONLY", "Advanced AE reaction status is read-only");
        }
        if (controlId != null) {
            for (Target target : targets(context)) {
                if (!(target.object() instanceof AdvPatternProviderLogicHost host)) {
                    continue;
                }
                String base = target.side() == null ? "advanced_ae."
                        : "advanced_ae." + target.side().getName() + ".";
                if (!(base + "pattern_priority").equals(controlId)) {
                    continue;
                }
                Integer value = intObject(args, "value", "amount", "priority");
                if (value == null) {
                    return ControlResult.fail("BAD_VALUE", "An integer priority is required");
                }
                AdvPatternProviderLogic logic = host.getLogic();
                if (logic == null) {
                    return ControlResult.fail("NO_SUCH_CONTROL", "Advanced pattern logic missing");
                }
                logic.setPriority(value);
                host.saveChanges();
                markDirty(context, target);
                Map<String, Object> data = targetData(target);
                data.put("value", value);
                ControlResult result = ControlResult.ok("pattern priority -> " + value, data);
                Audit.success(providerId, controlId, action, result);
                return result;
            }
        }
        return super.dispatch(context, controlId, action, args);
    }

    private void describeAdvPattern(List<ControlDescriptor> controls, Target target,
                                    AdvPatternProviderLogicHost host) {
        AdvPatternProviderLogic logic = host.getLogic();
        if (logic == null) {
            return;
        }
        String base = target.side() == null ? "advanced_ae."
                : "advanced_ae." + target.side().getName() + ".";
        int priority = 0;
        int count = 0;
        int slots = 0;
        try {
            priority = logic.getPriority();
            count = logic.getAvailablePatterns().size();
            slots = logic.getPatternInv().size();
        } catch (RuntimeException ignored) {
        }
        Map<String, String> priorityMeta = targetMeta(target);
        priorityMeta.put("value", Integer.toString(priority));
        controls.add(new ControlDescriptor(base + "pattern_priority",
                "Pattern priority" + sideSuffix(target), ControlKind.TEXT_FIELD, NUMBER_ACTIONS,
                true, false, priorityMeta));
        Map<String, String> countMeta = targetMeta(target);
        countMeta.put("value", Integer.toString(count));
        controls.add(new ControlDescriptor(base + "pattern_count",
                "Patterns" + sideSuffix(target), ControlKind.INDICATOR, Set.of(), false, false,
                countMeta));
        Map<String, String> slotMeta = targetMeta(target);
        slotMeta.put("value", Integer.toString(slots));
        controls.add(new ControlDescriptor(base + "pattern_slots",
                "Pattern slots" + sideSuffix(target), ControlKind.INDICATOR, Set.of(), false, false,
                slotMeta));
    }

    private static ReactionChamberEntity reaction(MachineContext context) {
        if (context == null) {
            return null;
        }
        try {
            return context.blockEntity(ReactionChamberEntity.class);
        } catch (RuntimeException ignored) {
            return null;
        }
    }

    private static boolean safeWorking(ReactionChamberEntity chamber) {
        try {
            return chamber.isWorking();
        } catch (RuntimeException error) {
            return false;
        }
    }

    private static int safeProgress(ReactionChamberEntity chamber) {
        try {
            return chamber.getProcessingTime();
        } catch (RuntimeException error) {
            return 0;
        }
    }

    private static int safeMaxProgress(ReactionChamberEntity chamber) {
        try {
            return chamber.getMaxProcessingTime();
        } catch (RuntimeException error) {
            return 0;
        }
    }
}

