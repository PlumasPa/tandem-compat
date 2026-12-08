package com.tandem.compat.ae2additions.neoforge.mc1_21_1;

import appeng.blockentity.crafting.CraftingBlockEntity;
import appeng.me.cluster.implementations.CraftingCPUCluster;
import com.tandem.api.ControlAction;
import com.tandem.api.ControlDescriptor;
import com.tandem.api.ControlKind;
import com.tandem.api.ControlResult;
import com.tandem.api.MachineContext;
import com.tandem.api.MachineControlProvider;
import com.the9grounds.aeadditions.block.CraftingStorageBlock;
import com.the9grounds.aeadditions.blockentity.MEWirelessTransceiverBlockEntity;
import com.the9grounds.aeadditions.util.Channel;
import com.the9grounds.aeadditions.util.ChannelHolder;
import com.the9grounds.aeadditions.util.ChannelInfo;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import java.util.UUID;

/**
 * Tandem controls for AE Additions 6.x on NeoForge 1.21.1.
 *
 * <p>The controllable block is the ME Wireless Transceiver. All state is driven through the
 * addon's public server classes, exactly like its own server packet handlers:</p>
 * <ul>
 *   <li>{@link MEWirelessTransceiverBlockEntity#getChannelHolder()} and
 *       {@link ChannelHolder} for the level-wide channel registry;</li>
 *   <li>{@link ChannelInfo#hasAccessTo} / {@link ChannelInfo#hasAccessToDelete} for ownership;</li>
 *   <li>{@link MEWirelessTransceiverBlockEntity#broadcastToChannel},
 *       {@link MEWirelessTransceiverBlockEntity#subscribeToChannel} and
 *       {@link MEWirelessTransceiverBlockEntity#destroyConnections} for the link itself.</li>
 * </ul>
 *
 * <p>Control ids describe intent, not GUI pixels. Channel privacy is immutable in
 * {@link ChannelInfo} and is therefore only accepted at creation time, matching the addon GUI.
 * No NBT is written and no client packet is forged.</p>
 *
 * <p>AE Additions crafting-storage blocks reuse AE2's {@link CraftingBlockEntity}; their status
 * is exposed read-only. Storage cells and DISK items are item-level content with no block
 * context and are reported as {@code GUI_UNSUPPORTED} in the module docs.</p>
 */
final class AEAdditionsControlProvider implements MachineControlProvider {
    private static final String PREFIX = "ae2additions.";
    private static final String STATUS = PREFIX + "transceiver.status";
    private static final String ROLE = PREFIX + "transceiver.role";
    private static final String CHANNEL = PREFIX + "transceiver.channel";
    private static final String CHANNELS = PREFIX + "transceiver.channels";
    private static final String CREATE = PREFIX + "transceiver.create";
    private static final String DELETE = PREFIX + "transceiver.delete";
    private static final String CRAFTING_STATUS = PREFIX + "crafting.status";

    private static final String ROLE_BROADCAST = "broadcast";
    private static final String ROLE_SUBSCRIBE = "subscribe";
    private static final String ROLE_NONE = "none";
    private static final String NO_CHANNEL = "(none)";

    private static final Set<ControlAction> DROPDOWN_ACTIONS =
            Set.of(ControlAction.SELECT, ControlAction.SET_VALUE);
    private static final Set<ControlAction> SUBMIT_ACTIONS =
            Set.of(ControlAction.CLICK, ControlAction.SUBMIT, ControlAction.SET_VALUE);

    private final String providerId;
    private final String targetModId;
    private final String adapterVersion;
    private final String compiledApiVersion;

    AEAdditionsControlProvider(String providerId, String targetModId, String adapterVersion,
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
        try {
            if (context.blockEntity(MEWirelessTransceiverBlockEntity.class) != null) {
                return true;
            }
            CraftingBlockEntity crafting = context.blockEntity(CraftingBlockEntity.class);
            return crafting != null && isAeAdditionsCrafting(crafting);
        } catch (RuntimeException ignored) {
            return false;
        }
    }

    @Override
    public List<ControlDescriptor> describe(MachineContext context) {
        MEWirelessTransceiverBlockEntity transceiver =
                context.blockEntity(MEWirelessTransceiverBlockEntity.class);
        if (transceiver != null) {
            try {
                return describeTransceiver(context, transceiver);
            } catch (RuntimeException ignored) {
                // A machine that lost its level/registry should not break the control panel.
                return List.of();
            }
        }
        CraftingBlockEntity crafting = context.blockEntity(CraftingBlockEntity.class);
        if (crafting != null && isAeAdditionsCrafting(crafting)) {
            return List.of(craftingStatus(crafting));
        }
        return List.of();
    }

    private List<ControlDescriptor> describeTransceiver(MachineContext context,
                                                        MEWirelessTransceiverBlockEntity be) {
        ChannelHolder holder = be.getChannelHolder();
        if (holder == null) {
            return List.of();
        }
        ServerPlayer actor = actor(context);
        List<ChannelInfo> accessible = accessibleChannels(holder, actor);
        Channel current = be.getCurrentChannel();
        ChannelInfo currentInfo = current == null ? null : current.getChannelInfo();
        String role = normalizeRole(be.getChannelConnectionType());
        int used = current == null ? 0 : current.getUsedChannels();
        int max = current == null ? 0 : current.getMaxChannels();

        List<ControlDescriptor> controls = new ArrayList<>();

        Map<String, String> statusMeta = new LinkedHashMap<>();
        statusMeta.put("value", role);
        statusMeta.put("role", role);
        statusMeta.put("channel", currentInfo == null ? NO_CHANNEL : currentInfo.getName());
        statusMeta.put("channel_id", currentInfo == null ? "" : currentInfo.getId().toString());
        statusMeta.put("used_channels", Integer.toString(used));
        statusMeta.put("max_channels", Integer.toString(max));
        statusMeta.put("channels", Integer.toString(accessible.size()));
        controls.add(new ControlDescriptor(STATUS, "Wireless transceiver status",
                ControlKind.INDICATOR, Set.of(), true, false, statusMeta));

        Map<String, String> roleMeta = new LinkedHashMap<>();
        roleMeta.put("value", role);
        roleMeta.put("options", ROLE_BROADCAST + "," + ROLE_SUBSCRIBE + "," + ROLE_NONE);
        roleMeta.put("channel", currentInfo == null ? NO_CHANNEL : currentInfo.getName());
        roleMeta.put("scope", "transceiver");
        controls.add(new ControlDescriptor(ROLE, "Connection role",
                ControlKind.DROPDOWN, DROPDOWN_ACTIONS, true, false, roleMeta));

        List<String> names = new ArrayList<>();
        for (ChannelInfo info : accessible) {
            names.add(info.getName());
        }
        Map<String, String> channelMeta = new LinkedHashMap<>();
        channelMeta.put("value", currentInfo == null ? NO_CHANNEL : currentInfo.getName());
        channelMeta.put("options", String.join(",", withNone(names)));
        channelMeta.put("scope", "transceiver");
        controls.add(new ControlDescriptor(CHANNEL, "Channel",
                ControlKind.DROPDOWN, DROPDOWN_ACTIONS, true, false, channelMeta));

        Map<String, String> listMeta = new LinkedHashMap<>();
        listMeta.put("value", Integer.toString(accessible.size()));
        listMeta.put("options", String.join(",", names));
        listMeta.put("scope", "level");
        controls.add(new ControlDescriptor(CHANNELS, "Accessible channels",
                ControlKind.INDICATOR, Set.of(), true, false, listMeta));

        Map<String, String> createMeta = new LinkedHashMap<>();
        createMeta.put("schema", "name;private;role");
        createMeta.put("options", ROLE_BROADCAST + "," + ROLE_SUBSCRIBE + "," + ROLE_NONE);
        createMeta.put("scope", "level");
        controls.add(new ControlDescriptor(CREATE, "Create channel (name, private, role)",
                ControlKind.TEXT_FIELD, SUBMIT_ACTIONS, true, false, createMeta));

        Map<String, String> deleteMeta = new LinkedHashMap<>();
        deleteMeta.put("options", String.join(",", withNone(names)));
        deleteMeta.put("scope", "level");
        controls.add(new ControlDescriptor(DELETE, "Delete channel",
                ControlKind.BUTTON, SUBMIT_ACTIONS, !accessible.isEmpty(), false, deleteMeta));

        return List.copyOf(controls);
    }

    @Override
    public ControlResult invoke(MachineContext context, String controlId, ControlAction action,
                                Map<String, Object> arguments) {
        ControlResult guard = ServerGuard.verify(context);
        if (guard != null) {
            return guard;
        }
        Map<String, Object> args = arguments == null ? Map.of() : arguments;

        MEWirelessTransceiverBlockEntity be =
                context.blockEntity(MEWirelessTransceiverBlockEntity.class);
        if (be == null) {
            CraftingBlockEntity crafting = context.blockEntity(CraftingBlockEntity.class);
            if (crafting != null && isAeAdditionsCrafting(crafting)
                    && CRAFTING_STATUS.equals(controlId)) {
                Map<String, Object> data = craftingData(crafting);
                return ControlResult.ok("crafting storage status", data);
            }
            return ControlResult.fail("NOT_AEADDITIONS_MACHINE",
                    "Block entity is not an AE Additions wireless transceiver or crafting storage");
        }

        ChannelHolder holder;
        try {
            holder = be.getChannelHolder();
        } catch (RuntimeException error) {
            return ControlResult.fail("CHANNEL_HOLDER_UNAVAILABLE",
                    "Level channel registry is not available on this side");
        }
        if (holder == null) {
            return ControlResult.fail("CHANNEL_HOLDER_UNAVAILABLE",
                    "Level channel registry is not available on this side");
        }

        ServerPlayer player = actor(context);
        if (player == null) {
            return ControlResult.fail("NO_ACTOR", "AI player is not online");
        }

        try {
            if (STATUS.equals(controlId) || CHANNELS.equals(controlId)) {
                return readOnlyChannelState(be, holder, player, controlId);
            }
            if (ROLE.equals(controlId)) {
                return invokeRole(be, holder, player, args);
            }
            if (CHANNEL.equals(controlId)) {
                return invokeChannel(be, holder, player, args);
            }
            if (CREATE.equals(controlId)) {
                return invokeCreate(be, holder, player, args);
            }
            if (DELETE.equals(controlId)) {
                return invokeDelete(be, holder, player, args);
            }
        } catch (RuntimeException error) {
            return ControlResult.fail("AEADDITIONS_ERROR",
                    error.getClass().getSimpleName()
                            + (error.getMessage() == null ? "" : ": " + error.getMessage()));
        }
        return ControlResult.fail("UNKNOWN_CONTROL",
                "Unknown AE Additions control '" + controlId + "'");
    }

    private ControlResult readOnlyChannelState(MEWirelessTransceiverBlockEntity be,
                                               ChannelHolder holder, ServerPlayer player,
                                               String controlId) {
        Channel current = be.getCurrentChannel();
        ChannelInfo currentInfo = current == null ? null : current.getChannelInfo();
        List<ChannelInfo> accessible = accessibleChannels(holder, player);
        List<String> names = new ArrayList<>();
        for (ChannelInfo info : accessible) {
            names.add(info.getName());
        }
        Map<String, Object> data = new LinkedHashMap<>();
        data.put("control", controlId);
        data.put("role", normalizeRole(be.getChannelConnectionType()));
        data.put("channel", currentInfo == null ? NO_CHANNEL : currentInfo.getName());
        data.put("channel_id", currentInfo == null ? "" : currentInfo.getId().toString());
        data.put("channels", names);
        data.put("count", accessible.size());
        if (current != null) {
            data.put("used_channels", current.getUsedChannels());
            data.put("max_channels", current.getMaxChannels());
        } else {
            data.put("used_channels", 0);
            data.put("max_channels", 0);
        }
        return ControlResult.ok("wireless transceiver state", data);
    }

    private ControlResult invokeRole(MEWirelessTransceiverBlockEntity be, ChannelHolder holder,
                                     ServerPlayer player, Map<String, Object> args) {
        String requested = firstString(args, "value", "role", "mode", "connection");
        if (requested == null || requested.isBlank()) {
            return ControlResult.fail("BAD_VALUE", "A role (broadcast/subscribe/none) is required");
        }
        String role = normalizeRole(requested);
        if (ROLE_NONE.equals(role)) {
            detach(be);
            Map<String, Object> data = new LinkedHashMap<>();
            data.put("role", ROLE_NONE);
            data.put("channel", NO_CHANNEL);
            return ControlResult.ok("channel link cleared", data);
        }
        ChannelInfo info = resolveChannel(holder, player, args);
        if (info == null) {
            Channel current = be.getCurrentChannel();
            info = current == null ? null : current.getChannelInfo();
        }
        if (info == null) {
            return ControlResult.fail("NO_CHANNEL",
                    "Select or create a channel before setting a broadcast/subscribe role");
        }
        if (!info.hasAccessTo(player)) {
            return ControlResult.fail("NO_PERMISSION", "The AI player cannot access this channel");
        }
        applyRole(be, info, role);
        return okRole(be, info, role);
    }

    private ControlResult invokeChannel(MEWirelessTransceiverBlockEntity be, ChannelHolder holder,
                                        ServerPlayer player, Map<String, Object> args) {
        String requested = firstString(args, "value", "channel", "name", "id");
        if (requested == null || requested.isBlank() || NO_CHANNEL.equalsIgnoreCase(requested)) {
            detach(be);
            Map<String, Object> data = new LinkedHashMap<>();
            data.put("role", ROLE_NONE);
            data.put("channel", NO_CHANNEL);
            return ControlResult.ok("channel link cleared", data);
        }
        ChannelInfo info = findChannel(holder, requested);
        if (info == null) {
            return ControlResult.fail("CONTROL_NOT_FOUND", "Unknown channel '" + requested + "'");
        }
        if (!info.hasAccessTo(player)) {
            return ControlResult.fail("NO_PERMISSION", "The AI player cannot access this channel");
        }
        String role = normalizeRole(be.getChannelConnectionType());
        if (ROLE_NONE.equals(role)) {
            role = ROLE_SUBSCRIBE;
        }
        applyRole(be, info, role);
        return okRole(be, info, role);
    }

    private ControlResult invokeCreate(MEWirelessTransceiverBlockEntity be, ChannelHolder holder,
                                       ServerPlayer player, Map<String, Object> args) {
        String name = firstString(args, "name", "channel", "value");
        if (name == null) {
            return ControlResult.fail("BAD_VALUE", "A channel name is required");
        }
        name = name.trim();
        if (name.isEmpty() || name.length() > 64) {
            return ControlResult.fail("BAD_VALUE", "Channel name must be 1-64 characters");
        }
        boolean privateChannel = booleanArg(args, "private", false);
        String role = normalizeRole(firstString(args, "role", "connection"));
        if (role == null) {
            role = ROLE_SUBSCRIBE;
        }
        for (ChannelInfo existing : holder.getChannelInfos()) {
            if (!existing.getName().equals(name)) {
                continue;
            }
            if (!existing.isPrivate() || existing.hasAccessTo(player)) {
                return ControlResult.fail("DUPLICATE_CHANNEL",
                        "An accessible channel named '" + name + "' already exists");
            }
        }
        UUID creator = player.getUUID();
        ChannelInfo info = new ChannelInfo(UUID.randomUUID(), name, privateChannel, creator,
                player.getGameProfile().getName());
        holder.getChannelInfos().add(info);
        if (!ROLE_NONE.equals(role)) {
            applyRole(be, info, role);
        }
        be.setChanged();

        Map<String, Object> data = okData(be, info, role);
        data.put("private", privateChannel);
        data.put("creator", creator.toString());
        return ControlResult.ok("created channel '" + name + "'", data);
    }

    private ControlResult invokeDelete(MEWirelessTransceiverBlockEntity be, ChannelHolder holder,
                                       ServerPlayer player, Map<String, Object> args) {
        String requested = firstString(args, "channel", "name", "id", "value");
        ChannelInfo info;
        if (requested == null || requested.isBlank()) {
            Channel current = be.getCurrentChannel();
            info = current == null ? null : current.getChannelInfo();
        } else {
            info = findChannel(holder, requested);
        }
        if (info == null) {
            return ControlResult.fail("CONTROL_NOT_FOUND",
                    "Unknown or unspecified channel '" + requested + "'");
        }
        if (!info.hasAccessToDelete(player)) {
            return ControlResult.fail("NO_PERMISSION",
                    "Only the channel creator (or their FTB team) may delete it");
        }
        String name = info.getName();
        holder.removeChannel(info);
        be.setChanged();
        Map<String, Object> data = new LinkedHashMap<>();
        data.put("channel", name);
        data.put("channel_id", info.getId().toString());
        data.put("deleted", true);
        return ControlResult.ok("deleted channel '" + name + "'", data);
    }

    private static ControlResult okRole(MEWirelessTransceiverBlockEntity be, ChannelInfo info,
                                        String role) {
        Map<String, Object> data = okData(be, info, role);
        return ControlResult.ok(role + " channel '" + info.getName() + "'", data);
    }

    private static Map<String, Object> okData(MEWirelessTransceiverBlockEntity be,
                                              ChannelInfo info, String role) {
        Channel channel = be.getCurrentChannel();
        Map<String, Object> data = new LinkedHashMap<>();
        data.put("role", role);
        data.put("channel", info.getName());
        data.put("channel_id", info.getId().toString());
        data.put("private", info.isPrivate());
        if (channel != null) {
            data.put("used_channels", channel.getUsedChannels());
            data.put("max_channels", channel.getMaxChannels());
        }
        return data;
    }

    private static void applyRole(MEWirelessTransceiverBlockEntity be, ChannelInfo info,
                                  String role) {
        if (ROLE_BROADCAST.equals(role)) {
            be.broadcastToChannel(info, false);
        } else {
            be.subscribeToChannel(info, false);
        }
        be.setChanged();
    }

    private static void detach(MEWirelessTransceiverBlockEntity be) {
        be.destroyConnections(true, true);
        be.setChannelId(null);
        be.setChannelConnectionType(null);
        be.setChanged();
    }

    private static ChannelInfo resolveChannel(ChannelHolder holder, ServerPlayer player,
                                              Map<String, Object> args) {
        String requested = firstString(args, "channel", "channel_id", "name", "id");
        if (requested == null || requested.isBlank()) {
            return null;
        }
        ChannelInfo info = findChannel(holder, requested);
        if (info == null || !info.hasAccessTo(player)) {
            return null;
        }
        return info;
    }

    private static ChannelInfo findChannel(ChannelHolder holder, String requested) {
        try {
            ChannelInfo byId = holder.getChannelInfoById(UUID.fromString(requested));
            if (byId != null) {
                return byId;
            }
        } catch (IllegalArgumentException ignored) {
            // Not a UUID; fall through to the name lookup.
        }
        return holder.getChannelInfoByName(requested);
    }

    private static List<ChannelInfo> accessibleChannels(ChannelHolder holder,
                                                        ServerPlayer player) {
        List<ChannelInfo> result = new ArrayList<>();
        for (ChannelInfo info : holder.getChannelInfos()) {
            if (player == null ? !info.isPrivate() : info.hasAccessTo(player)) {
                result.add(info);
            }
        }
        return result;
    }

    private static List<String> withNone(List<String> names) {
        List<String> options = new ArrayList<>(names.size() + 1);
        options.add(NO_CHANNEL);
        options.addAll(names);
        return options;
    }

    private static ServerPlayer actor(MachineContext context) {
        if (context == null || context.actorId() == null) {
            return null;
        }
        ServerLevel level = context.level(ServerLevel.class);
        if (level == null) {
            return null;
        }
        return level.getServer().getPlayerList().getPlayer(context.actorId());
    }

    private static boolean isAeAdditionsCrafting(CraftingBlockEntity be) {
        return be.getBlockState().getBlock() instanceof CraftingStorageBlock;
    }

    private static ControlDescriptor craftingStatus(CraftingBlockEntity be) {        Map<String, String> meta = new LinkedHashMap<>();
        meta.put("formed", Boolean.toString(be.isFormed()));
        meta.put("active", Boolean.toString(be.isActive()));
        meta.put("storage_bytes", Long.toString(be.getStorageBytes()));
        meta.put("co_processors", Integer.toString(be.getAcceleratorThreads()));
        meta.put("scope", "crafting_cpu");
        return new ControlDescriptor(CRAFTING_STATUS, "Crafting storage status",
                ControlKind.INDICATOR, Set.of(), true, false, meta);
    }

    private static Map<String, Object> craftingData(CraftingBlockEntity be) {
        Map<String, Object> data = new LinkedHashMap<>();
        data.put("formed", be.isFormed());
        data.put("active", be.isActive());
        data.put("storage_bytes", be.getStorageBytes());
        data.put("accelerator_threads", be.getAcceleratorThreads());
        CraftingCPUCluster cluster = be.getCluster();
        data.put("cluster", cluster != null);
        if (cluster != null) {
            data.put("busy", cluster.isBusy());
            data.put("co_processors", cluster.getCoProcessors());
            data.put("available_storage", cluster.getAvailableStorage());
            Component name = cluster.getName();
            data.put("name", name == null ? "" : name.getString());
            data.put("job", String.valueOf(cluster.getJobStatus()));
        }
        return data;
    }

    private static String normalizeRole(String raw) {
        if (raw == null) {
            return ROLE_NONE;
        }
        String value = raw.trim().toLowerCase(Locale.ROOT);
        if (value.isEmpty() || "toggle".equals(value) || "cycle".equals(value)) {
            return ROLE_NONE;
        }
        if ("broadcast".equals(value) || "broadcaster".equals(value) || "host".equals(value)) {
            return ROLE_BROADCAST;
        }
        if ("subscribe".equals(value) || "subscriber".equals(value) || "client".equals(value)) {
            return ROLE_SUBSCRIBE;
        }
        return ROLE_NONE;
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

    private static boolean booleanArg(Map<String, Object> args, String key, boolean fallback) {
        Object raw = args.get(key);
        if (raw == null) {
            return fallback;
        }
        if (raw instanceof Boolean bool) {
            return bool;
        }
        String text = String.valueOf(raw).trim().toLowerCase(Locale.ROOT);
        if ("true".equals(text) || "on".equals(text) || "yes".equals(text) || "1".equals(text)) {
            return true;
        }
        if ("false".equals(text) || "off".equals(text) || "no".equals(text) || "0".equals(text)) {
            return false;
        }
        return fallback;
    }
}
