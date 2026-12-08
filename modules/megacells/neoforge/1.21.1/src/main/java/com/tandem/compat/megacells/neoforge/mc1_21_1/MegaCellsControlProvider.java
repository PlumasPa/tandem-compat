package com.tandem.compat.megacells.neoforge.mc1_21_1;

/** MEGA Cells uses the shared AE2 public part/drive surface (cell dock, MEGA interface/pattern provider). */
final class MegaCellsControlProvider extends Ae2PartControlProvider {
    MegaCellsControlProvider(String providerId, String targetModId, String adapterVersion,
                             String compiledApiVersion) {
        super(providerId, targetModId, adapterVersion, compiledApiVersion, "megacells.");
    }
}

