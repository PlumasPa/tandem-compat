package com.tandem.compat.mysticalagradditions.neoforge.mc1_21_1;

import com.tandem.api.ControlAction;
import com.tandem.api.ControlCodes;
import com.tandem.api.ControlResult;
import com.tandem.api.MachineContext;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.util.concurrent.Callable;

/**
 * Common execution path for every control: server guard, exception isolation and audit logging.
 *
 * <p>Providers only contain the read/action logic. This runner makes sure that</p>
 * <ul>
 *   <li>{@link ServerGuard} runs before any mutation,</li>
 *   <li>a target-mod exception becomes {@code PROVIDER_ERROR} instead of escaping into Tandem,</li>
 *   <li>every accepted call is logged with provider, control, action, actor and position so a
 *       server operator can audit what the AI changed.</li>
 * </ul>
 */
final class ControlRunner {
    private static final Logger AUDIT = LoggerFactory.getLogger("tandem-compat/audit");

    private ControlRunner() {
    }

    static ControlResult run(String providerId, MachineContext context, String controlId,
                             ControlAction action, Callable<ControlResult> body) {
        ControlResult guard = ServerGuard.verify(context);
        if (guard != null) {
            return audit(providerId, context, controlId, action, guard);
        }
        ControlResult result;
        try {
            result = body.call();
        } catch (Throwable t) {
            result = ControlResult.fail(ControlCodes.PROVIDER_ERROR,
                    t.getClass().getSimpleName()
                            + (t.getMessage() == null ? "" : ": " + t.getMessage()));
        }
        return audit(providerId, context, controlId, action, result);
    }

    private static ControlResult audit(String providerId, MachineContext context,
                                       String controlId, ControlAction action,
                                       ControlResult result) {
        String actor = context == null ? "unknown" : context.actorName();
        String pos = context == null ? "unknown" : context.posString();
        if (result.ok()) {
            AUDIT.info("compat_audit provider={} control={} action={} actor={} pos={} ok=true"
                            + " code={} message={}",
                    providerId, controlId, action, actor, pos, result.code(), result.message());
        } else {
            AUDIT.warn("compat_audit provider={} control={} action={} actor={} pos={} ok=false"
                            + " code={} message={}",
                    providerId, controlId, action, actor, pos, result.code(), result.message());
        }
        return result;
    }
}

