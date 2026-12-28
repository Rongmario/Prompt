/*
 * Copyright (c) 2026 Claude Fable 5.2 / Opus 5.5/5.6, Rongmario
 * SPDX-License-Identifier: MIT
 */

package zone.rong.prompt.compat.trainmap;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import javax.annotation.Nullable;

import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Gui;
import net.minecraft.client.renderer.GlStateManager;
import net.minecraft.util.math.MathHelper;
import net.minecraft.util.math.Vec3d;
import net.minecraftforge.fml.relauncher.Side;
import net.minecraftforge.fml.relauncher.SideOnly;
import zone.rong.prompt.compat.trainmap.TrainMapEntry.Car;
import zone.rong.prompt.compat.trainmap.TrainMapEntry.State;
import zone.rong.prompt.compat.trainmap.TrainMapEntry.Wait;
import zone.rong.prompt.content.trains.RailwaySync;
import zone.rong.prompt.content.trains.graph.EdgePointType;
import zone.rong.prompt.content.trains.graph.TrackEdge;
import zone.rong.prompt.content.trains.graph.TrackGraph;
import zone.rong.prompt.content.trains.graph.TrackNode;
import zone.rong.prompt.content.trains.station.GlobalStation;
import zone.rong.prompt.foundation.gui.AllGuiTextures;

/** The stations and trains, drawn over the tracks with one unit to a block. */
@SideOnly(Side.CLIENT)
final class TrainMapSymbols {

    /** How the sprites of a carriage shift from one slice to the next, per eighth of a turn. */
    private static final int[] SHIFT_X = { 0, 1, 2, 2, 3, -2, -2, -1 };
    private static final int[] SHIFT_Y = { 3, 2, 2, 1, 0, 1, 2, 2 };

    private TrainMapSymbols() {}

    /** Draws every station, and answers with the name of the one at the pointer. */
    static @Nullable String stations(int dimension, Bounds bounds, double pointerX, double pointerZ) {
        String hovered = null;
        for (TrackGraph graph : RailwaySync.clientGraphs().values()) {
            for (GlobalStation station : graph.getPoints(EdgePointType.STATION)) {
                TrackNode node = graph.locateNode(station.edgeLocation[0]);
                TrackNode other = graph.locateNode(station.edgeLocation[1]);
                if (node == null || other == null || node.getLocation().getDimension() != dimension) {
                    continue;
                }
                TrackEdge edge = graph.getConnection(node, other);
                if (edge == null) {
                    continue;
                }
                double t = station.getLocationOn(edge) / edge.getLength();
                Vec3d at = edge.getPosition(t);
                int x = MathHelper.floor(at.x);
                int z = MathHelper.floor(at.z);
                if (!bounds.contains(x, z)) {
                    continue;
                }
                Vec3d ahead = edge.getPosition(t + 0.01).subtract(edge.getPosition(t - 0.01));
                int eighth = Math.floorMod(MathHelper.floor(0.5 + (Math.toDegrees(Math.atan2(ahead.z, ahead.x))
                    + 90 + (station.isPrimary(node) ? 180 : 0)) / 45), 8);
                boolean diagonal = eighth % 2 != 0;
                boolean highlight = hovered == null
                    && Math.max(Math.abs(pointerX - x), Math.abs(pointerZ - z)) < 3;

                GlStateManager.pushMatrix();
                GlStateManager.translate(x + 0.5, z + 0.5, 0);
                GlStateManager.rotate(90 * (eighth / 2), 0, 0, 1);
                GlStateManager.translate(-2.5, -2.5, 0);
                (diagonal ? AllGuiTextures.TRAINMAP_STATION_DIAGO : AllGuiTextures.TRAINMAP_STATION_ORTHO)
                    .render(0, 0);
                if (highlight) {
                    (diagonal ? AllGuiTextures.TRAINMAP_STATION_DIAGO_HIGHLIGHT
                        : AllGuiTextures.TRAINMAP_STATION_ORTHO_HIGHLIGHT).render(-1, -1);
                    hovered = station.name;
                }
                GlStateManager.popMatrix();
            }
        }
        return hovered;
    }

    private record Drawn(UUID train, Car car, double x, double y, double z, int eighth) {}

    /** Draws every carriage, and answers with the train at the pointer. */
    static @Nullable UUID trains(int dimension, Bounds bounds, double pointerX, double pointerZ) {
        List<Drawn> cars = new ArrayList<>();
        Map<UUID, Vec3d> waiting = new HashMap<>();
        TrainMapClient.trains.forEach((id, train) -> {
            for (int i = 0; i < train.cars().size(); i++) {
                Car car = TrainMapClient.now(id, i);
                if (car.dimension() != dimension) {
                    continue;
                }
                Vec3d centre = car.front().add(car.back()).scale(0.5);
                if (!bounds.contains(centre.x, centre.z)) {
                    continue;
                }
                Vec3d along = car.back().subtract(car.front());
                int eighth = Math.floorMod(MathHelper.floor(0.5 + Math.toDegrees(Math.atan2(along.x, along.z)) / 22.5), 8);
                if (train.state() == State.DERAILED) {
                    long spin = (Minecraft.getSystemTime() / 400 + i * 3) * (i % 2 == 0 ? 1 : -1);
                    eighth = (int) Math.floorMod(spin, 8L);
                }
                cars.add(new Drawn(id, car, centre.x, centre.y, centre.z, eighth));
                if (train.held() != Wait.NOT_WAITING && i == (train.backwards() ? train.cars().size() - 1 : 0)) {
                    waiting.put(id, train.backwards() ? car.back() : car.front());
                }
            }
        });
        // Higher and further south goes on top.
        cars.sort(Comparator.<Drawn>comparingDouble(car -> car.y).thenComparingDouble(car -> car.z));

        UUID hovered = null;
        for (Drawn car : cars) {
            TrainMapEntry train = TrainMapClient.trains.get(car.train);
            int slices = slices(car.eighth, car.car.spacing() + 1);
            float pivotX = 7.5F + (slices - 3) * SHIFT_X[car.eighth] / 2.0F;
            float pivotY = 6.5F + (slices - 3) * SHIFT_Y[car.eighth] / 2.0F;

            Minecraft.getMinecraft().getTextureManager().bindTexture(AllGuiTextures.TRAINMAP_SPRITES.location);
            GlStateManager.color(1, 1, 1, 1);
            GlStateManager.pushMatrix();
            GlStateManager.translate(car.x - pivotX, car.z - pivotY, 0);
            for (int slice = 0; slice < slices; slice++) {
                int row = slice == 0 ? 1 : slice == slices - 1 ? 2 : 3;
                int shifts = slice == 0 ? 0 : slice == slices - 1 ? slice - 2 : slice - 1;
                Gui.drawModalRectWithCustomSizedTexture(shifts * SHIFT_X[car.eighth],
                    shifts * SHIFT_Y[car.eighth] - 3, car.eighth * 16 + train.colour() % 4 * 128,
                    row * 16 + train.colour() / 4 * 64, 16, 16, 512, 256);
            }
            GlStateManager.popMatrix();

            double width = 8 + (slices - 3) * SHIFT_X[car.eighth];
            double height = 12 + (slices - 3) * SHIFT_Y[car.eighth];
            if (Math.abs(pointerX - car.x) < Math.abs(width) / 2 + 1
                && Math.abs(pointerZ - (car.z - 3)) < Math.abs(height) / 2 + 1) {
                hovered = car.train;
            }
        }

        waiting.values().forEach(at -> {
            GlStateManager.pushMatrix();
            GlStateManager.translate(at.x - 0.5, at.z - 0.5, 0);
            AllGuiTextures.TRAINMAP_SIGNAL.render(0, -3);
            GlStateManager.popMatrix();
        });
        return hovered;
    }

    /** How many sprites long a carriage is drawn, whose slices differ in length by direction. */
    private static int slices(int eighth, int length) {
        double step = eighth % 4 == 0 ? 3 : eighth % 4 == 2 ? 2 * Math.sqrt(2) : Math.sqrt(5);
        double ends = eighth % 4 == 0 ? 2 : 5 - step;
        return Math.max(2, 2 + MathHelper.floor((length - ends) / step + 0.5));
    }
}
