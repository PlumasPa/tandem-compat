package com.tandem.compat.mekanismgenerators.neoforge.mc1_21_1;

import com.tandem.api.ControlResult;
import com.tandem.api.MachineContext;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

/**
 * Adapter-local audit trail for control invocations.
 *
 * <p>Core already isolates provider exceptions. This helper adds the operational audit required
 * for energy machines: every successful mutation is recorded at DEBUG, every rejected action at
 * INFO, and every thrown exception at WARN with the dimension/position and control id. Arguments
 * are never logged so player-provided text cannot leak into server logs.</p>
 */
final class Audit {
    private static final Logger LOG = LoggerFactory.getLogger("tandem-compat/audit");

    private Audit() {
    }

    static ControlResult error(String code, String modId, MachineContext context,
                               String controlId, String action, Throwable error) {
        LOG.warn("[{}] {} {} at {} {} failed: {}", modId, controlId, action,
                dimension(context), pos(context), describe(error));
        return ControlResult.fail(code, describe(error));
    }

    static void describeFailed(String modId, MachineContext context, Throwable error) {
        LOG.warn("[{}] describe at {} {} failed: {}", modId, dimension(context), pos(context),
                describe(error));
    }
    static void record(String modId, MachineContext context, String controlId,
                       String action, ControlResult result) {
        if (result == null) {
            return;
        }
        if (result.ok()) {
            LOG.debug("[{}] {} {} at {} {} -> {} {}", modId, controlId, action,
                    dimension(context), pos(context), result.code(), result.message());
        } else {
            LOG.info("[{}] {} {} at {} {} rejected: {} {}", modId, controlId, action,
                    dimension(context), pos(context), result.code(), result.message());
        }
    }

    private static String dimension(MachineContext context) {
        return context == null || context.dimensionId().isBlank()
                ? "?" : context.dimensionId();
    }

    private static String pos(MachineContext context) {
        return context == null ? "?" : context.posString();
    }

    private static String describe(Throwable error) {
        if (error == null) {
            return "unknown error";
        }
        String message = error.getMessage();
        return error.getClass().getSimpleName()
                + (message == null || message.isBlank() ? "" : ": " + message);
    }
}
