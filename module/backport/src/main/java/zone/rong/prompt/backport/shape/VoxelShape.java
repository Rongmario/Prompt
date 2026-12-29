/*
 * Copyright (c) 2026 Claude Fable 5.2 / Opus 5.5/5.6, Rongmario
 * SPDX-License-Identifier: MIT
 */

package zone.rong.prompt.backport.shape;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.function.Consumer;
import java.util.stream.DoubleStream;

import net.minecraft.util.EnumFacing;
import net.minecraft.util.math.AxisAlignedBB;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.RayTraceResult;
import net.minecraft.util.math.Vec3d;
import zone.rong.collision.BoxConsumer;

/**
 * An immutable region made of axis-aligned boxes, as modern Minecraft's {@code VoxelShape} is.
 *
 * <p>Vanilla 1.21 stores a voxel bitset over a merged coordinate grid. This stores the boxes
 * themselves and does the boolean operations on them directly, which is exact for the same reason
 * vanilla's merged grid is, and which suits 1.12.2 because
 * {@code Block#addCollisionBoxToList} wants a list of boxes anyway.
 *
 * <p>Boxes may overlap. Collision and ray tracing are correct either way, and
 * {@link #optimize()} is what removes the overlap when it matters, such as for an outline.
 */
public final class VoxelShape {

    static final VoxelShape EMPTY = new VoxelShape(Collections.emptyList());

    private final List<AxisAlignedBB> boxes;
    private AxisAlignedBB bounds;

    VoxelShape(List<AxisAlignedBB> boxes) {
        this.boxes = boxes;
    }

    public boolean isEmpty() {
        return this.boxes.isEmpty();
    }

    /**
     * The boxes themselves. Never modify the result.
     */
    public List<AxisAlignedBB> toAabbs() {
        return Collections.unmodifiableList(this.boxes);
    }

    public void forAllBoxes(Consumer<AxisAlignedBB> action) {
        this.boxes.forEach(action);
    }

    /**
     * The boxes as raw corners, which is what the collision module's sweep wants. The callback
     * type is declared there rather than here, so that module depends on nothing but Minecraft.
     */
    public void forAllBoxes(BoxConsumer action) {
        for (AxisAlignedBB box : this.boxes) {
            action.accept(box.minX, box.minY, box.minZ, box.maxX, box.maxY, box.maxZ);
        }
    }

    /**
     * The edges of the boxes taken as one solid, which is the outline modern Minecraft draws. A
     * straight edge may come in several pieces.
     */
    public void forAllEdges(BoxConsumer action) {
        double[][] cuts = new double[3][];
        for (EnumFacing.Axis axis : EnumFacing.Axis.values()) {
            cuts[axis.ordinal()] = this.boxes.stream()
                .flatMapToDouble(box -> DoubleStream.of(Shapes.get(box, axis, false),
                    Shapes.get(box, axis, true)))
                .sorted()
                .distinct()
                .toArray();
        }
        for (int axis = 0; axis < 3; axis++) {
            int first = (axis + 1) % 3;
            int second = (axis + 2) % 3;
            int[] cell = new int[3];
            for (int i = 0; i + 1 < cuts[axis].length; i++) {
                for (int j = 0; j < cuts[first].length; j++) {
                    for (int k = 0; k < cuts[second].length; k++) {
                        // The four cells meeting along this piece of a grid line.
                        cell[axis] = i;
                        boolean[] filled = new boolean[4];
                        for (int side = 0; side < 4; side++) {
                            cell[first] = j - (side & 1);
                            cell[second] = k - (side >> 1);
                            filled[side] = this.fills(cuts, cell);
                        }
                        // A line inside a flat face, or inside or outside the solid, is no edge.
                        if (filled[0] == filled[1] && filled[2] == filled[3]
                            || filled[0] == filled[2] && filled[1] == filled[3]) {
                            continue;
                        }
                        double[] from = new double[3];
                        from[axis] = cuts[axis][i];
                        from[first] = cuts[first][j];
                        from[second] = cuts[second][k];
                        double[] to = from.clone();
                        to[axis] = cuts[axis][i + 1];
                        action.accept(from[0], from[1], from[2], to[0], to[1], to[2]);
                    }
                }
            }
        }
    }

    private boolean fills(double[][] cuts, int[] cell) {
        double[] centre = new double[3];
        for (int axis = 0; axis < 3; axis++) {
            if (cell[axis] < 0 || cell[axis] + 1 >= cuts[axis].length) {
                return false;
            }
            centre[axis] = (cuts[axis][cell[axis]] + cuts[axis][cell[axis] + 1]) / 2;
        }
        for (AxisAlignedBB box : this.boxes) {
            if (box.contains(new Vec3d(centre[0], centre[1], centre[2]))) {
                return true;
            }
        }
        return false;
    }

    /**
     * The smallest box containing the whole shape.
     *
     * @throws UnsupportedOperationException on an empty shape, as vanilla does
     */
    public AxisAlignedBB bounds() {
        if (this.isEmpty()) {
            throw new UnsupportedOperationException("An empty shape has no bounds");
        }
        if (this.bounds == null) {
            double minX = Double.POSITIVE_INFINITY;
            double minY = Double.POSITIVE_INFINITY;
            double minZ = Double.POSITIVE_INFINITY;
            double maxX = Double.NEGATIVE_INFINITY;
            double maxY = Double.NEGATIVE_INFINITY;
            double maxZ = Double.NEGATIVE_INFINITY;
            for (AxisAlignedBB box : this.boxes) {
                minX = Math.min(minX, box.minX);
                minY = Math.min(minY, box.minY);
                minZ = Math.min(minZ, box.minZ);
                maxX = Math.max(maxX, box.maxX);
                maxY = Math.max(maxY, box.maxY);
                maxZ = Math.max(maxZ, box.maxZ);
            }
            this.bounds = new AxisAlignedBB(minX, minY, minZ, maxX, maxY, maxZ);
        }
        return this.bounds;
    }

    public double min(EnumFacing.Axis axis) {
        return this.isEmpty() ? Double.POSITIVE_INFINITY : Shapes.get(this.bounds(), axis, false);
    }

    public double max(EnumFacing.Axis axis) {
        return this.isEmpty() ? Double.NEGATIVE_INFINITY : Shapes.get(this.bounds(), axis, true);
    }

    public VoxelShape move(double x, double y, double z) {
        if (this.isEmpty() || x == 0 && y == 0 && z == 0) {
            return this;
        }
        List<AxisAlignedBB> moved = new ArrayList<>(this.boxes.size());
        for (AxisAlignedBB box : this.boxes) {
            moved.add(box.offset(x, y, z));
        }
        return new VoxelShape(moved);
    }

    public VoxelShape or(VoxelShape... others) {
        VoxelShape result = this;
        for (VoxelShape other : others) {
            result = Shapes.join(result, other, BooleanOp.OR);
        }
        return result;
    }

    /**
     * Drops boxes that are fully contained in another, and merges boxes that share a face and
     * agree on the other two axes. Enough to stop a subtraction's leftovers drawing as a double
     * outline, without pretending to be a general polyhedron simplifier.
     */
    public VoxelShape optimize() {
        if (this.boxes.size() < 2) {
            return this;
        }
        List<AxisAlignedBB> result = new ArrayList<>(this.boxes);
        boolean changed = true;
        while (changed) {
            changed = false;
            outer:
            for (int i = 0; i < result.size(); i++) {
                for (int j = i + 1; j < result.size(); j++) {
                    AxisAlignedBB first = result.get(i);
                    AxisAlignedBB second = result.get(j);
                    if (Shapes.contains(first, second)) {
                        result.remove(j);
                        changed = true;
                        break outer;
                    }
                    if (Shapes.contains(second, first)) {
                        result.remove(i);
                        changed = true;
                        break outer;
                    }
                    AxisAlignedBB merged = Shapes.merge(first, second);
                    if (merged != null) {
                        result.set(i, merged);
                        result.remove(j);
                        changed = true;
                        break outer;
                    }
                }
            }
        }
        return new VoxelShape(result);
    }

    /**
     * Adds this shape's boxes, offset to {@code pos}, to {@code into} wherever they intersect
     * {@code area}. The shape {@code Block#addCollisionBoxToList} wants.
     */
    public void addBoxesTo(BlockPos pos, AxisAlignedBB area, List<AxisAlignedBB> into) {
        for (AxisAlignedBB box : this.boxes) {
            AxisAlignedBB offset = box.offset(pos.getX(), pos.getY(), pos.getZ());
            if (area.intersects(offset)) {
                into.add(offset);
            }
        }
    }

    /**
     * The nearest hit along the segment, as modern Minecraft's {@code clip} returns. The shape is
     * treated as sitting at {@code pos}, and the result's hit vector is in world space, which is
     * what {@code Block#collisionRayTrace} has to return.
     *
     * @return the nearest hit, or null when the segment misses
     */
    public RayTraceResult clip(Vec3d from, Vec3d to, BlockPos pos) {
        if (this.isEmpty()) {
            return null;
        }
        Vec3d localFrom = from.subtract(pos.getX(), pos.getY(), pos.getZ());
        Vec3d localTo = to.subtract(pos.getX(), pos.getY(), pos.getZ());

        RayTraceResult nearest = null;
        double nearestDistance = Double.POSITIVE_INFINITY;
        for (AxisAlignedBB box : this.boxes) {
            RayTraceResult hit = box.calculateIntercept(localFrom, localTo);
            if (hit == null) {
                continue;
            }
            double distance = hit.hitVec.squareDistanceTo(localFrom);
            if (distance < nearestDistance) {
                nearestDistance = distance;
                nearest = hit;
            }
        }
        if (nearest == null) {
            return null;
        }
        return new RayTraceResult(nearest.hitVec.add(pos.getX(), pos.getY(), pos.getZ()),
            nearest.sideHit, pos);
    }

    @Override
    public String toString() {
        return "VoxelShape" + this.boxes;
    }
}
