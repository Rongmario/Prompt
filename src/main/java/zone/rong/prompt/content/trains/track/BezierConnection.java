/*
 * Copyright (c) 2026 Claude Fable 5.2 / Opus 5.5/5.6, Rongmario
 * SPDX-License-Identifier: MIT
 */

package zone.rong.prompt.content.trains.track;

import java.util.Iterator;
import javax.annotation.Nullable;

import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.nbt.NBTTagDouble;
import net.minecraft.nbt.NBTTagList;
import net.minecraft.util.EnumFacing;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.MathHelper;
import net.minecraft.util.math.Vec3d;
import zone.rong.prompt.foundation.utility.Couple;
import zone.rong.prompt.foundation.utility.VecHelper;

/**
 * A curve of track between two blocks. Both blocks hold it, each with its own end listed first, and
 * the copy marked primary is the one that is drawn and counted.
 */
public class BezierConnection implements Iterable<BezierConnection.Segment> {

    public final Couple<BlockPos> positions;
    public final Couple<Vec3d> starts;
    public final Couple<Vec3d> axes;
    public final Couple<Vec3d> normals;
    public final boolean primary;
    public final boolean girder;
    public TrackMaterial material = TrackMaterial.ANDESITE;
    /** How many pixels each end stands above its block, where the block leans. */
    public @Nullable Couple<Integer> smoothing;

    private volatile @Nullable Runtime runtime;

    public BezierConnection(Couple<BlockPos> positions, Couple<Vec3d> starts, Couple<Vec3d> axes,
                            Couple<Vec3d> normals, boolean primary, boolean girder) {
        this.positions = positions;
        this.starts = starts;
        this.axes = axes;
        this.normals = normals;
        this.primary = primary;
        this.girder = girder;
    }

    public BezierConnection secondary() {
        BezierConnection reverse = new BezierConnection(this.positions.swap(), this.starts.swap(),
            this.axes.swap(), this.normals.swap(), !this.primary, this.girder);
        reverse.material = this.material;
        reverse.smoothing = this.smoothing == null ? null : this.smoothing.swap();
        return reverse;
    }

    /** The same curve leaving this end from elsewhere. */
    BezierConnection withStart(Vec3d start, Vec3d axis, int pixels) {
        BezierConnection moved = new BezierConnection(this.positions,
            new Couple<>(start, this.starts.second()), new Couple<>(axis, this.axes.second()),
            this.normals, this.primary, this.girder);
        moved.material = this.material;
        int far = this.smoothing == null ? 0 : this.smoothing.second();
        moved.smoothing = pixels == 0 && far == 0 ? null : new Couple<>(pixels, far);
        return moved;
    }

    public int yOffsetAt(Vec3d end) {
        if (this.smoothing == null) {
            return 0;
        }
        if (TrackBlockEntityTilt.compareHandles(this.starts.first(), end)) {
            return this.smoothing.first();
        }
        return TrackBlockEntityTilt.compareHandles(this.starts.second(), end)
            ? this.smoothing.second() : 0;
    }

    /** The block the other end is on. */
    public BlockPos getKey() {
        return this.positions.second();
    }

    public double getLength() {
        return this.resolve().length;
    }

    public int getSegmentCount() {
        return this.resolve().segments;
    }

    public double getHandleLength() {
        return this.resolve().handleLength;
    }

    public double getRadius() {
        return this.resolve().radius;
    }

    public float getSegmentT(int index) {
        Runtime resolved = this.resolve();
        return index == resolved.segments ? 1 : index * resolved.stepLUT[index] / resolved.segments;
    }

    public Vec3d getPosition(double t) {
        Runtime resolved = this.resolve();
        return VecHelper.bezier(this.starts.first(), this.starts.second(), resolved.finish1,
            resolved.finish2, t);
    }

    Vec3d derivative(double t) {
        Runtime resolved = this.resolve();
        return VecHelper.bezierDerivative(this.starts.first(), this.starts.second(),
            resolved.finish1, resolved.finish2, t);
    }

    public Vec3d getNormal(double t) {
        Vec3d derivative = this.derivative(t).normalize();
        Vec3d normal = this.faceNormal(t).crossProduct(derivative).normalize();
        return derivative.crossProduct(normal);
    }

    Vec3d faceNormal(double t) {
        Vec3d first = this.normals.first();
        Vec3d second = this.normals.second();
        return first.equals(second) ? first : VecHelper.slerp(t, first, second);
    }

    public double incrementT(double currentT, double distance) {
        return currentT + distance / (this.derivative(currentT).length() / this.getLength());
    }

    /** A curve that only climbs gently in a straight line is taken at full speed. */
    public boolean slowsTrains() {
        double climb = Math.abs(this.starts.first().y - this.starts.second().y);
        Vec3d first = this.axes.first();
        Vec3d second = this.axes.second();
        boolean straight =
            new Vec3d(first.x + second.x, 0, first.z + second.z).length() < 1 / 64.0D;
        return !(climb > 1 / 16.0D && straight && climb / this.getLength() < 0.225D);
    }

    public int getTrackItemCost() {
        return (this.getSegmentCount() + 1) / 2;
    }

    public int getGirderItemCost() {
        return this.girder ? this.getTrackItemCost() * 2 : 0;
    }

    /** The half-block steps the curve is drawn and dropped in, relative to the first block. */
    @Override
    public Iterator<Segment> iterator() {
        BlockPos origin = this.positions.first();
        Vec3d offset = new Vec3d(-origin.getX(), -origin.getY() + 3 / 16.0D, -origin.getZ());
        return new Iterator<>() {

            private int index;

            @Override
            public boolean hasNext() {
                return this.index <= BezierConnection.this.getSegmentCount();
            }

            @Override
            public Segment next() {
                int i = this.index++;
                double t = BezierConnection.this.getSegmentT(i);
                Vec3d derivative = BezierConnection.this.derivative(t).normalize();
                Vec3d faceNormal = BezierConnection.this.faceNormal(t);
                return new Segment(i, BezierConnection.this.getPosition(t).add(offset), derivative,
                    faceNormal, faceNormal.crossProduct(derivative).normalize());
            }
        };
    }

    public record Segment(int index, Vec3d position, Vec3d derivative, Vec3d faceNormal,
                          Vec3d normal) {}

    private Runtime resolve() {
        Runtime resolved = this.runtime;
        if (resolved == null) {
            this.runtime = resolved = new Runtime(this.starts, this.axes);
        }
        return resolved;
    }

    public NBTTagCompound write(BlockPos localTo) {
        Vec3d origin = new Vec3d(localTo);
        NBTTagCompound tag = new NBTTagCompound();
        tag.setBoolean("Primary", this.primary);
        tag.setBoolean("Girder", this.girder);
        tag.setLong("Position1", this.positions.first().subtract(localTo).toLong());
        tag.setLong("Position2", this.positions.second().subtract(localTo).toLong());
        writeVec(tag, "Start1", this.starts.first().subtract(origin));
        writeVec(tag, "Start2", this.starts.second().subtract(origin));
        writeVec(tag, "Axis1", this.axes.first());
        writeVec(tag, "Axis2", this.axes.second());
        writeVec(tag, "Normal1", this.normals.first());
        writeVec(tag, "Normal2", this.normals.second());
        tag.setString("Material", this.material.id().toString());
        if (this.smoothing != null) {
            tag.setIntArray("Smoothing",
                new int[] { this.smoothing.first(), this.smoothing.second() });
        }
        return tag;
    }

    public static BezierConnection read(NBTTagCompound tag, BlockPos localTo) {
        Vec3d origin = new Vec3d(localTo);
        BezierConnection connection = new BezierConnection(
            new Couple<>(BlockPos.fromLong(tag.getLong("Position1")).add(localTo),
                BlockPos.fromLong(tag.getLong("Position2")).add(localTo)),
            new Couple<>(readVec(tag, "Start1").add(origin), readVec(tag, "Start2").add(origin)),
            new Couple<>(readVec(tag, "Axis1"), readVec(tag, "Axis2")),
            new Couple<>(readVec(tag, "Normal1"), readVec(tag, "Normal2")),
            tag.getBoolean("Primary"), tag.getBoolean("Girder"));
        connection.material = TrackMaterial.get(tag.getString("Material"));
        int[] smoothing = tag.getIntArray("Smoothing");
        if (smoothing.length == 2) {
            connection.smoothing = new Couple<>(smoothing[0], smoothing[1]);
        }
        return connection;
    }

    private static void writeVec(NBTTagCompound tag, String key, Vec3d vec) {
        NBTTagList list = new NBTTagList();
        list.appendTag(new NBTTagDouble(vec.x));
        list.appendTag(new NBTTagDouble(vec.y));
        list.appendTag(new NBTTagDouble(vec.z));
        tag.setTag(key, list);
    }

    private static Vec3d readVec(NBTTagCompound tag, String key) {
        NBTTagList list = tag.getTagList(key, 6);
        return new Vec3d(list.getDoubleAt(0), list.getDoubleAt(1), list.getDoubleAt(2));
    }

    private static final class Runtime {

        private final Vec3d finish1;
        private final Vec3d finish2;
        private final double length;
        private final float[] stepLUT;
        private final int segments;

        private double radius;
        private double handleLength;

        private Runtime(Couple<Vec3d> starts, Couple<Vec3d> axes) {
            Vec3d end1 = starts.first();
            Vec3d end2 = starts.second();
            Vec3d axis1 = axes.first().normalize();
            Vec3d axis2 = axes.second().normalize();

            this.determineHandles(end1, end2, axis1, axis2);
            this.finish1 = axis1.scale(this.handleLength).add(end1);
            this.finish2 = axis2.scale(this.handleLength).add(end2);

            double total = 0;
            Vec3d previous = end1;
            for (int i = 1; i <= 16; i++) {
                Vec3d next = VecHelper.bezier(end1, end2, this.finish1, this.finish2, i / 16.0D);
                total += next.distanceTo(previous);
                previous = next;
            }
            this.length = total;

            this.segments = (int) (total * 2);
            this.stepLUT = new float[this.segments + 1];
            this.stepLUT[0] = 1;
            float combined = 0;
            previous = end1;
            for (int i = 1; i <= this.segments; i++) {
                float t = i / (float) this.segments;
                Vec3d next = VecHelper.bezier(end1, end2, this.finish1, this.finish2, t);
                combined += (float) (next.distanceTo(previous) / total);
                this.stepLUT[i] = t / combined;
                previous = next;
            }
        }

        private void determineHandles(Vec3d end1, Vec3d end2, Vec3d axis1, Vec3d axis2) {
            Vec3d up = new Vec3d(0, 1, 0);
            Vec3d cross1 = axis1.crossProduct(up);
            Vec3d cross2 = axis2.crossProduct(up);

            double circle = 2 * Math.PI;
            double angle = MathHelper.atan2(-axis2.z, -axis2.x) - MathHelper.atan2(axis1.z, axis1.x);
            angle = (angle + circle) % circle;
            if (Math.abs(circle - angle) < Math.abs(angle)) {
                angle = circle - angle;
            }

            if (Math.abs(angle) < 1.0E-5D) {
                double[] hit = VecHelper.intersect(end1, end2, axis1, cross2, EnumFacing.Axis.Y);
                if (hit != null) {
                    double t = Math.abs(hit[0]);
                    double u = Math.abs(hit[1]);
                    double min = Math.min(t, u);
                    double max = Math.max(t, u);
                    if (min > 1.2D && max / min > 1 && max / min < 3) {
                        this.handleLength = max - min;
                        return;
                    }
                }
                this.handleLength = end2.distanceTo(end1) / 3;
                return;
            }

            double factor = 4 / 3.0D * Math.tan(Math.PI / (2 * (circle / angle)));
            double[] hit = VecHelper.intersect(end1, end2, cross1, cross2, EnumFacing.Axis.Y);
            if (hit == null) {
                this.handleLength = end2.distanceTo(end1) / 3;
                return;
            }
            this.radius = Math.abs(hit[1]);
            this.handleLength = this.radius * factor;
            if (Math.abs(this.handleLength) < 1.0E-5D) {
                this.handleLength = 1;
            }
        }
    }
}
