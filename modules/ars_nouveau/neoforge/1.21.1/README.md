# Ars Nouveau adapter

Target: `ars_nouveau` 5.x, NeoForge 1.21.1. Built against 5.10.6 (ATM10 5.4).

## Controls

| Control | Kind | Notes |
| --- | --- | --- |
| `ars_nouveau.source.status` | indicator | source, max, percent, transfer rate, accept/provide |
| `ars_nouveau.imbuement.status` | indicator | input, recipe, pedestal count, draining, source |
| `ars_nouveau.imbuement.pedestals` | indicator | pedestal count/filled |
| `ars_nouveau.apparatus.status` | indicator | input, crafting flag, pedestal count, craftable |
| `ars_nouveau.apparatus.craft` | button (destructive) | public `attemptCraft` |
| `ars_nouveau.ritual.status` | indicator | ritual id/name, running/done/progress, source cost, off, can-start |
| `ars_nouveau.ritual.enabled` | toggle | pauses/resumes the brazier tick via public `isOff` |
| `ars_nouveau.ritual.start` | button (destructive) | public `startRitual(player)` |
| `ars_nouveau.crop.status` | indicator | crop, age/max, mature, soil |
| `ars_nouveau.crop.harvest` | button (destructive) | breaks a mature crop |

## Deliberately unsupported

- Ritual creation/tablet insertion: the ritual object is installed by the normal item interaction.
  The adapter can pause, resume and start an existing ritual, but does not fabricate one.
- Source transfer/set: only status is exposed; source movement is done by Ars machines.
- Item movement inside imbuement/apparatus inventories: no public insert/extract API is used;
  requests for such GUI controls return `GUI_UNSUPPORTED`.
- Sorcelink/relay-specific modes and spell crafting screens are not covered.
