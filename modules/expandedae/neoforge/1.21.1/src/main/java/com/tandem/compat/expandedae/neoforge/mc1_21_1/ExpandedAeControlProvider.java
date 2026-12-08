package com.tandem.compat.expandedae.neoforge.mc1_21_1;

/** Expanded AE parts and colorable drive use the shared AE2 public part/drive surface. */
final class ExpandedAeControlProvider extends Ae2PartControlProvider {
    ExpandedAeControlProvider(String providerId, String targetModId, String adapterVersion,
                              String compiledApiVersion) {
        super(providerId, targetModId, adapterVersion, compiledApiVersion, "expandedae.");
    }
}

