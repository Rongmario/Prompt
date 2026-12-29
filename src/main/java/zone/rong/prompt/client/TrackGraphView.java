/*
 * Copyright (c) 2026 Claude Fable 5.2 / Opus 5.5/5.6, Rongmario
 * SPDX-License-Identifier: MIT
 */

package zone.rong.prompt.client;

import java.awt.Color;
import java.util.ArrayList;
import java.util.Collections;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.TreeMap;
import java.util.TreeSet;
import java.util.UUID;

import net.minecraft.client.Minecraft;
import net.minecraft.item.Item;
import net.minecraft.util.math.Vec3d;
import net.minecraftforge.fml.relauncher.Side;
import net.minecraftforge.fml.relauncher.SideOnly;
import zone.rong.prompt.AllBlocks;
import zone.rong.prompt.content.trains.RailwaySync;
import zone.rong.prompt.content.trains.graph.EdgePointType;
import zone.rong.prompt.content.trains.graph.TrackEdge;
import zone.rong.prompt.content.trains.graph.TrackGraph;
import zone.rong.prompt.content.trains.graph.TrackNode;
import zone.rong.prompt.content.trains.graph.TrackNodeLocation;
import zone.rong.prompt.content.trains.signal.SignalBoundary;
import zone.rong.prompt.content.trains.signal.TrackEdgePoint;
import zone.rong.prompt.foundation.outliner.Outliner;
import zone.rong.prompt.infrastructure.config.ClientConfig;

/** Draws the client's copy of the railways, by signal block or whole for debugging. */
@SideOnly(Side.CLIENT)
public final class TrackGraphView {

    /** Create's signal block colours, with white for when they run out. */
    private static final int[] COLORS = { 0xEBC255, 0x51C054, 0x5391E1, 0xE36E36, 0xCB92BA, 0xA43538,
        0x6EDAD9, 0xA17C58, 0xE5E1DC };

    private static final double RANGE = 50;

    private static final Map<UUID, Integer> GROUP_COLORS = new HashMap<>();
    private static int coloredVersion = -1;

    private TrackGraphView() {}

    public static void tick() {
        Minecraft mc = Minecraft.getMinecraft();
        if (mc.player == null) {
            return;
        }
        if (ClientConfig.SHOW_TRACK_GRAPH_ON_F3 && mc.gameSettings.showDebugInfo) {
            showGraphs();
        } else if (mc.player.getHeldItemMainhand().getItem() == Item.getItemFromBlock(AllBlocks.TRACK_SIGNAL.get())) {
            showSignalBlocks();
        }
    }

    /** Every node and edge near the camera, in a colour for each network. */
    private static void showGraphs() {
        for (TrackGraph graph : RailwaySync.clientGraphs().values()) {
            int color = Color.HSBtoRGB((graph.id.hashCode() & 0xFFFF) / 65536.0F, 0.7F, 1.0F) & 0xFFFFFF;
            forEachNearby(graph, (node, edges) -> {
                Vec3d base = node.getLocation().getLocation().add(0, 3 / 16.0D, 0);
                Outliner.getInstance()
                    .showLine(node, base, base.add(node.getNormal().scale(3 / 16.0D)))
                    .colored(0xFFFFFF)
                    .lineWidth(1 / 8.0F);
                edges.forEach(edge -> trace(edge, 0, edge.getLength(), 4 / 16.0D, color, 1 / 16.0F));
            });
        }
    }

    /** Each signal block in its own colour, unlike the ones it borders. */
    private static void showSignalBlocks() {
        colorGroups();
        for (TrackGraph graph : RailwaySync.clientGraphs().values()) {
            forEachNearby(graph, (node, edges) -> edges.forEach(edge -> {
                List<Double> cuts = new ArrayList<>(List.of(0.0D, edge.getLength()));
                for (TrackEdgePoint point : edge.getEdgeData().getPoints()) {
                    if (point instanceof SignalBoundary boundary) {
                        cuts.add(boundary.getLocationOn(edge));
                    }
                }
                Collections.sort(cuts);
                for (int i = 1; i < cuts.size(); i++) {
                    double from = cuts.get(i - 1);
                    double to = cuts.get(i);
                    UUID group = edge.getEdgeData().getGroupAtPosition(graph, (from + to) / 2);
                    if (group != null) {
                        // A small gap shows where one block ends.
                        trace(edge, from == 0 ? 0 : from + 1 / 16.0D,
                            to == edge.getLength() ? to : to - 1 / 16.0D, 5 / 64.0D,
                            GROUP_COLORS.getOrDefault(group, COLORS[0]), 1 / 8.0F);
                    }
                }
            }));
        }
    }

    private interface NodeVisitor {
        void visit(TrackNode node, List<TrackEdge> edges);
    }

    /** Each node near the camera with the edges it draws, each edge from one end only. */
    private static void forEachNearby(TrackGraph graph, NodeVisitor visitor) {
        Minecraft mc = Minecraft.getMinecraft();
        Vec3d camera = mc.player.getPositionEyes(1);
        for (TrackNodeLocation location : graph.getNodes()) {
            if (location.getDimension() != mc.world.provider.getDimension()
                || location.getLocation().squareDistanceTo(camera) > RANGE * RANGE) {
                continue;
            }
            TrackNode node = graph.locateNode(location);
            List<TrackEdge> edges = new ArrayList<>();
            graph.getConnectionsFrom(node).forEach((other, edge) -> {
                if (other.getLocation().getDimension() == location.getDimension()
                    && (node.getNetId() < other.getNetId()
                    || other.getLocation().getLocation().squareDistanceTo(camera) > RANGE * RANGE)) {
                    edges.add(edge);
                }
            });
            visitor.visit(node, edges);
        }
    }

    /** A line along part of an edge, following its curve. Distances are in blocks from its start. */
    private static void trace(TrackEdge edge, double from, double to, double lift, int color,
                              float width) {
        double length = edge.getLength();
        int pieces = edge.getTurn() == null ? 1
            : Math.max(1, (int) Math.ceil(edge.getTurn().getSegmentCount() * (to - from) / length));
        Vec3d previous = edge.getPosition(from / length).add(0, lift, 0);
        for (int i = 1; i <= pieces; i++) {
            Vec3d next = edge.getPosition((from + (to - from) * i / pieces) / length).add(0, lift, 0);
            Outliner.getInstance()
                .showLine(List.of(edge, from, i), previous, next)
                .colored(color)
                .lineWidth(width);
            previous = next;
        }
    }

    /** Greedy colouring in a fixed order, so a block keeps its colour while the track does. */
    private static void colorGroups() {
        if (coloredVersion == RailwaySync.clientVersion()) {
            return;
        }
        coloredVersion = RailwaySync.clientVersion();
        Map<UUID, Set<UUID>> borders = new TreeMap<>();
        for (TrackGraph graph : RailwaySync.clientGraphs().values()) {
            for (SignalBoundary boundary : graph.getPoints(EdgePointType.SIGNAL)) {
                UUID one = boundary.getGroup(true);
                UUID other = boundary.getGroup(false);
                if (one != null && other != null) {
                    borders.computeIfAbsent(one, id -> new TreeSet<>()).add(other);
                    borders.computeIfAbsent(other, id -> new TreeSet<>()).add(one);
                }
            }
        }
        GROUP_COLORS.clear();
        borders.forEach((group, neighbours) -> {
            Set<Integer> taken = new TreeSet<>();
            neighbours.forEach(neighbour -> taken.add(GROUP_COLORS.get(neighbour)));
            int free = 0;
            while (free < COLORS.length - 1 && taken.contains(COLORS[free])) {
                free++;
            }
            GROUP_COLORS.put(group, COLORS[free]);
        });
    }
}
