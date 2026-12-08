# Tandem Compat - AE Additions

NeoForge 1.21.1 adapter for **AE Additions** (`ae2additions`). The adapted mod is optional at
runtime; the Tandem core is required. The target jar is compile-only and is never bundled.

- Adapter version: `0.1.0`
- Provider id: `tandem-compat:ae2additions`
- Target range: `[6,7)`
- Compiled against: `AEAdditions-1.21.1-6.0.2.jar` (mod id `ae2additions`), AE2 `19.2.17`
- Upstream: <https://modrinth.com/mod/ae-additions/version/6.0.2> (file
  `AEAdditions-1.21.1-6.0.2.jar`, published 2026-02-22), GitHub
  <https://github.com/the9grounds/AE-Additions> (branch `master`, `gradle.properties`
  `mcVersion=1.21.1`, `modId=ae2additions`)

## Controls

All controls attach to `MEWirelessTransceiverBlockEntity`; the crafting-storage blocks reuse
AE2's `CraftingBlockEntity` and expose read-only state.

| Control | Kind | Actions | Meaning |
| --- | --- | --- | --- |
| `ae2additions.transceiver.status` | INDICATOR | read-only | role, current channel, used/max AE channels |
| `ae2additions.transceiver.role` | DROPDOWN | SELECT / SET_VALUE | `broadcast`, `subscribe`, `none` |
| `ae2additions.transceiver.channel` | DROPDOWN | SELECT / SET_VALUE | join an accessible channel (keeps role, defaults to `subscribe`) |
| `ae2additions.transceiver.channels` | INDICATOR | read-only | accessible channel count and names |
| `ae2additions.transceiver.create` | TEXT_FIELD | CLICK / SUBMIT / SET_VALUE | create `name` with optional `private` and `role` |
| `ae2additions.transceiver.delete` | BUTTON | CLICK / SUBMIT / SET_VALUE | delete an owned channel by `channel` name/id |
| `ae2additions.crafting.status` | INDICATOR | read-only | formed/active/storage/co-processors/busy/job for AE2 crafting storage |

Invoke arguments are matched permissively: `value`, `role`, `channel`, `name`, `id`; booleans accept
`true/false`, `on/off`, `1/0`.

## Implementation notes

The provider uses the addon's public Kotlin classes exactly like its own server packet handlers:

- `MEWirelessTransceiverBlockEntity#getChannelHolder()` → `ChannelHolder#getChannelInfos`,
  `getChannelInfoById`, `getChannelInfoByName`, `removeChannel`;
- `ChannelInfo#hasAccessTo(ServerPlayer)` / `hasAccessToDelete(ServerPlayer)`;
- `MEWirelessTransceiverBlockEntity#broadcastToChannel`, `subscribeToChannel`,
  `destroyConnections`, `setChannelId`, `setChannelConnectionType`;
- `Channel#getUsedChannels` / `getMaxChannels`;
- `CraftingBlockEntity#getCluster` for read-only crafting CPU status.

Channel privacy is immutable in `ChannelInfo`, so it is only accepted at creation time (the same
as the addon screen). No NBT is written, no client packet is forged, and no GUI is clicked.

`GUI_UNSUPPORTED` (deliberately not fabricated):

- storage cell items (`StorageCell`, `DiskCell`, `SuperStorageCell`) and DISK items: item-level
  content with no block entity/menu context, so no machine controls;
- the ME Wireless Transceiver GUI's client-side channel list/screen actions: the equivalent
  server state is exposed through the controls above instead.

## Verification

`javac --release 21` against `AEAdditions-1.21.1-6.0.2.jar`, `appliedenergistics2-19.2.17.jar`,
NeoForge 21.1.215 and `libs/tandem-api-1.0.0.jar` succeeded on 2026-12-08. A full Gradle run was
not possible in this worktree because the Gradle daemon could not allocate its heap
(windows page-file/OOM); no compile errors were reported by javac.
