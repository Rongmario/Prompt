/*
 * Copyright (c) 2026 Claude Fable 5.2 / Opus 5.5/5.6, Rongmario
 * SPDX-License-Identifier: MIT
 */

package zone.rong.prompt.content.trains;

import java.util.HashMap;
import java.util.Map;
import java.util.UUID;

import javax.annotation.Nullable;

import net.minecraft.entity.player.EntityPlayerMP;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.nbt.NBTTagList;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.fml.common.eventhandler.SubscribeEvent;
import net.minecraftforge.fml.common.gameevent.PlayerEvent;
import net.minecraftforge.fml.common.gameevent.TickEvent;
import net.minecraftforge.fml.common.network.FMLNetworkEvent;

import zone.rong.prompt.Prompt;
import zone.rong.prompt.content.trains.entity.Train;
import zone.rong.prompt.content.trains.graph.TrackGraph;
import zone.rong.prompt.content.trains.signal.SignalEdgeGroup;
import zone.rong.prompt.infrastructure.network.PromptNetwork;

/**
 * Keeps clients' copy of the railway up to date. Once a second whatever changed since it was last
 * sent goes out again whole, and a joining player gets everything.
 *
 * <p>The summary names every signal group and train. Both sides of it live here, and the client's
 * side is only touched by packets.
 */
@Mod.EventBusSubscriber(modid = Prompt.ID)
public final class RailwaySync {

    /** The id the summary of groups and trains travels under. */
    public static final UUID SUMMARY = new UUID(0, 0);

    private static final int INTERVAL = 20;

    private static final Map<UUID, NBTTagCompound> SENT = new HashMap<>();

    private static final Map<UUID, TrackGraph> CLIENT_GRAPHS = new HashMap<>();
    private static NBTTagCompound clientSummary = new NBTTagCompound();

    private static int ticks;

    private static int clientVersion;

    private RailwaySync() {}

    public static Map<UUID, TrackGraph> clientGraphs() {
        return CLIENT_GRAPHS;
    }

    /** Counts the changes to the client's graphs. */
    public static int clientVersion() {
        return clientVersion;
    }

    /** "Groups" and "Trains", as the server last described them. */
    public static NBTTagCompound clientSummary() {
        return clientSummary;
    }

    static void forget() {
        SENT.clear();
    }

    @SubscribeEvent
    public static void onServerTick(TickEvent.ServerTickEvent event) {
        if (event.phase != TickEvent.Phase.END || ++ticks % INTERVAL != 0) {
            return;
        }
        Map<UUID, NBTTagCompound> current = snapshot();
        for (UUID id : SENT.keySet()) {
            if (!current.containsKey(id)) {
                PromptNetwork.sendToAll(new RailwaySyncPacket(id, null));
            }
        }
        current.forEach((id, tag) -> {
            if (!tag.equals(SENT.get(id))) {
                PromptNetwork.sendToAll(new RailwaySyncPacket(id, tag));
            }
        });
        SENT.clear();
        SENT.putAll(current);
    }

    @SubscribeEvent
    public static void onLogin(PlayerEvent.PlayerLoggedInEvent event) {
        if (event.player instanceof EntityPlayerMP player) {
            snapshot().forEach((id, tag) ->
                PromptNetwork.sendToClient(player, new RailwaySyncPacket(id, tag)));
        }
    }

    @SubscribeEvent
    public static void onDisconnect(FMLNetworkEvent.ClientDisconnectionFromServerEvent event) {
        CLIENT_GRAPHS.clear();
        clientVersion++;
        clientSummary = new NBTTagCompound();
    }

    /** What clients should hold right now. */
    public static Map<UUID, NBTTagCompound> snapshot() {
        GlobalRailwayManager railways = GlobalRailwayManager.get();
        Map<UUID, NBTTagCompound> current = new HashMap<>();
        for (TrackGraph graph : railways.getTrackNetworks()) {
            current.put(graph.id, graph.write());
        }

        NBTTagList groups = new NBTTagList();
        for (SignalEdgeGroup group : railways.getSignalEdgeGroups().values()) {
            groups.appendTag(group.write());
        }
        NBTTagList trains = new NBTTagList();
        for (Train train : railways.getTrains()) {
            NBTTagCompound tag = new NBTTagCompound();
            tag.setUniqueId("Id", train.id);
            tag.setString("Name", train.name);
            tag.setString("IconType", train.iconType.toString());
            tag.setInteger("MapColorIndex", train.mapColorIndex);
            if (train.graph != null) {
                tag.setUniqueId("Graph", train.graph.id);
            }
            trains.appendTag(tag);
        }
        NBTTagCompound summary = new NBTTagCompound();
        summary.setTag("Groups", groups);
        summary.setTag("Trains", trains);
        current.put(SUMMARY, summary);
        return current;
    }

    /** A null tag removes the graph. */
    static void receive(UUID id, @Nullable NBTTagCompound tag) {
        if (SUMMARY.equals(id)) {
            clientSummary = tag == null ? new NBTTagCompound() : tag;
        } else if (tag == null) {
            CLIENT_GRAPHS.remove(id);
            clientVersion++;
        } else {
            CLIENT_GRAPHS.put(id, TrackGraph.read(tag));
            clientVersion++;
        }
    }
}
