# tandem-compat-ars_nouveau (Forge 1.20.1)

Target: Ars Nouveau 4.12.7. Gate: `ars_nouveau` `[4.0,5.0)`.

## Compile inputs (`libs/`, compile-only, not committed)

- `ars_nouveau-1.20.1-4.12.7-all.jar`
- `geckolib-forge-1.20.1-4.8.6.jar` (required supertype; Ars also jar-jars 4.4.4)

## Control surface

- `ars_nouveau.repository.configuration` — slot-layout preset index
  (`RepositoryTile.CONFIGURATIONS`, 0..5).
- `ars_nouveau.repository.fill_level` — read-only fill level.
- `ars_nouveau.item_detector.filter` — detected item id (`setFilterStack`).
- `ars_nouveau.item_detector.count` — required count (`neededCount`).
- `ars_nouveau.item_detector.inverted` — invert redstone output.
- `ars_nouveau.item_detector.powered` — read-only current output.
- `ars_nouveau.relay.disabled` — relay disabled toggle.
- `ars_nouveau.relay.send_to` / `take_from` — read-only linked positions.
- `ars_nouveau.relay.transfer_rate` — read-only source per tick.

## GUI_UNSUPPORTED

- **Storage lectern search / sort settings.** `StorageLecternTile.sortSettings` is a
  `client.container.SortSettings` instance with no server setter; the lectern only reads it while
  serving its container.
- **Repository item contents.** Slots are filled through the storage menu
  (`RepositoryTile.m_6836_` / slot clicks); there is no server-side "insert item" action that
  validates the AI's cursor.
- **Relay link re-targeting.** Positions are set by the Dominion Wand flow
  (`RelayTile.onFinishedConnectionLast` requires the player's held wand and a ray trace); there is
  no plain server setter used by the GUI.
- **Source fill amount.** `AbstractSourceMachine` exposes extraction/insertion helpers but no
  public absolute setter in 4.12.7, so jar/relay source is read-only here.
