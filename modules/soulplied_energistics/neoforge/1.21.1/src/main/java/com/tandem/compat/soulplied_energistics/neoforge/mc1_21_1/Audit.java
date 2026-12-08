package com.tandem.compat.soulplied_energistics.neoforge.mc1_21_1;

import com.tandem.api.ControlAction;
import com.tandem.api.ControlResult;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

/** Small audit sink so every mutation and failure is traceable without logging arguments. */
final class Audit {
    private static final Logger LOG = LoggerFactory.getLogger("tandem-compat/tandem_compat_soulplied_energistics");

    private Audit() {
    }

    static void success(String providerId, String controlId, ControlAction action,
                        ControlResult result) {
        if (LOG.isDebugEnabled()) {
            LOG.debug("[{}] {} {} -> {}", providerId, controlId, action, result.code());
        }
    }

    static void failure(String providerId, String controlId, ControlAction action,
                        ControlResult result) {
        LOG.warn("[{}] {} {} failed: {} ({})", providerId, controlId, action, result.code(),
                result.message());
    }
}

