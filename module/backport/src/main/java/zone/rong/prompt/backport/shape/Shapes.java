/*
 * Copyright (c) 2026 Claude Fable 5.2 / Opus 5.5/5.6, Rongmario
 * SPDX-License-Identifier: MIT
 */

package zone.rong.prompt.backport.shape;

import java.util.ArrayList;
import java.util.Collections;
import java.util.EnumMap;
import java.util.List;
import java.util.Map;

import net.minecraft.util.EnumFacing;
import net.minecraft.util.math.AxisAlignedBB;

/**
 * Builds and combines {@link VoxelShape}s, as modern Minecraft's {@code Shapes} does.
 */
public final class Shapes {

    private static final VoxelShape BLOCK = box(0, 0, 0, 1, 1, 1);

    /** Boxes thinner than this in any axis are dropped, which is what keeps subtraction tidy. */
    private static final double EPSILON = 1.0E-7D;

    private Shapes() {}

    public static VoxelShape empty() {
        return VoxelShape.EMPTY;
    }

    public static VoxelShape block() {
        return BLOCK;
    }

    /**
     * A single box, in block units. {@link #boxPixels} is the 0 to 16 form 1.12.2 code tends to use.
     */
    public static VoxelShape box(double minX, double minY, double minZ, double maxX, double maxY, double maxZ) {
        return create(new AxisAlignedBB(minX, minY, minZ, maxX, maxY, maxZ));
    }

    /**
     * A single box in sixteenths, the form modern Minecraft's {@code Block.box} takes.
     */
    public static VoxelShape boxPixels(double minX, double minY, double minZ,
                                       double maxX, double maxY, double maxZ) {
        return box(minX / 16.0D, minY / 16.0D, minZ / 16.0D, maxX / 16.0D, maxY / 16.0D, maxZ / 16.0D);
    }

    public static VoxelShape create(AxisAlignedBB box) {
        return isDegenerate(box) ? empty() : new VoxelShape(Collections.singletonList(normalize(box)));
    }

    /**
     * The same shape aimed at each of the six directions, as Catnip's {@code VoxelShaper} gives
     * Create. The argument is the shape as it looks facing up, which is how Create authors them.
     */
    public static Map<EnumFacing, VoxelShape> forDirectional(VoxelShape up) {
        Map<EnumFacing, VoxelShape> shapes = new EnumMap<>(EnumFacing.class);
        shapes.put(EnumFacing.UP, up);
        shapes.put(EnumFacing.DOWN, rotate(up, EnumFacing.Axis.X, 2));
        shapes.put(EnumFacing.SOUTH, rotate(up, EnumFacing.Axis.X, 1));
        shapes.put(EnumFacing.NORTH, rotate(up, EnumFacing.Axis.X, 3));
        shapes.put(EnumFacing.EAST, rotate(up, EnumFacing.Axis.Z, 3));
        shapes.put(EnumFacing.WEST, rotate(up, EnumFacing.Axis.Z, 1));
        return shapes;
    }

    /**
     * The same for a shape that only turns about Y. The shape is authored facing south.
     */
    public static Map<EnumFacing, VoxelShape> forHorizontal(VoxelShape south) {
        Map<EnumFacing, VoxelShape> shapes = new EnumMap<>(EnumFacing.class);
        shapes.put(EnumFacing.SOUTH, south);
        shapes.put(EnumFacing.WEST, rotate(south, EnumFacing.Axis.Y, 1));
        shapes.put(EnumFacing.NORTH, rotate(south, EnumFacing.Axis.Y, 2));
        shapes.put(EnumFacing.EAST, rotate(south, EnumFacing.Axis.Y, 3));
        return shapes;
    }

    /**
     * Turns a shape a quarter at a time about the block's centre.
     */
    public static VoxelShape rotate(VoxelShape shape, EnumFacing.Axis axis, int quarterTurns) {
        VoxelShape result = shape;
        for (int turn = 0; turn < ((quarterTurns % 4) + 4) % 4; turn++) {
            List<AxisAlignedBB> turned = new ArrayList<>();
            for (AxisAlignedBB box : result.toAabbs()) {
                turned.add(quarterTurn(box, axis));
            }
            result = new VoxelShape(turned);
        }
        return result;
    }

    /**
     * One quarter turn of a box. Each corner maps to a corner, so taking the min and max of the
     * two afterwards is what keeps the box well formed.
     */
    private static AxisAlignedBB quarterTurn(AxisAlignedBB box, EnumFacing.Axis axis) {
        return switch (axis) {
            // (y, z) -> (-z, y) about the centre, so y runs into z.
            case X -> normalize(new AxisAlignedBB(box.minX, 1.0D - box.minZ, box.minY,
                box.maxX, 1.0D - box.maxZ, box.maxY));
            case Y -> normalize(new AxisAlignedBB(1.0D - box.minZ, box.minY, box.minX,
                1.0D - box.maxZ, box.maxY, box.maxX));
            case Z -> normalize(new AxisAlignedBB(1.0D - box.minY, box.minX, box.minZ,
                1.0D - box.maxY, box.maxX, box.maxZ));
        };
    }

    public static VoxelShape or(VoxelShape first, VoxelShape... others) {
        VoxelShape result = first;
        for (VoxelShape other : others) {
            result = join(result, other, BooleanOp.OR);
        }
        return result;
    }

    public static VoxelShape join(VoxelShape first, VoxelShape second, BooleanOp op) {
        return joinUnoptimized(first, second, op).optimize();
    }

    /**
     * {@link #join} without the tidy-up pass. Worth reaching for when the result is immediately
     * combined again, or when it is only ever asked for collision boxes.
     */
    public static VoxelShape joinUnoptimized(VoxelShape first, VoxelShape second, BooleanOp op) {
        return switch (op) {
            case OR -> union(first, second);
            case AND -> intersect(first, second);
            case ONLY_FIRST -> subtract(first, second);
            case ONLY_SECOND -> subtract(second, first);
            case NOT_SAME -> union(subtract(first, second), subtract(second, first));
            case NOT_OR -> empty();
        };
    }

    /**
     * Whether the two shapes share any volume. Vanilla's {@code joinIsNotEmpty}.
     */
    public static boolean joinIsNotEmpty(VoxelShape first, VoxelShape second, BooleanOp op) {
        return !joinUnoptimized(first, second, op).isEmpty();
    }

    static double get(AxisAlignedBB box, EnumFacing.Axis axis, boolean max) {
        return switch (axis) {
            case X -> max ? box.maxX : box.minX;
            case Y -> max ? box.maxY : box.minY;
            case Z -> max ? box.maxZ : box.minZ;
        };
    }

    static boolean contains(AxisAlignedBB outer, AxisAlignedBB inner) {
        return outer.minX <= inner.minX && outer.minY <= inner.minY && outer.minZ <= inner.minZ
            && outer.maxX >= inner.maxX && outer.maxY >= inner.maxY && outer.maxZ >= inner.maxZ;
    }

    /**
     * The single box covering both, when they are flush on one axis and identical on the other two.
     *
     * @return the merged box, or null when they cannot merge exactly
     */
    static AxisAlignedBB merge(AxisAlignedBB first, AxisAlignedBB second) {
        if (sameOn(first, second, EnumFacing.Axis.Y) && sameOn(first, second, EnumFacing.Axis.Z)
            && flush(first.minX, first.maxX, second.minX, second.maxX)) {
            return new AxisAlignedBB(Math.min(first.minX, second.minX), first.minY, first.minZ,
                Math.max(first.maxX, second.maxX), first.maxY, first.maxZ);
        }
        if (sameOn(first, second, EnumFacing.Axis.X) && sameOn(first, second, EnumFacing.Axis.Z)
            && flush(first.minY, first.maxY, second.minY, second.maxY)) {
            return new AxisAlignedBB(first.minX, Math.min(first.minY, second.minY), first.minZ,
                first.maxX, Math.max(first.maxY, second.maxY), first.maxZ);
        }
        if (sameOn(first, second, EnumFacing.Axis.X) && sameOn(first, second, EnumFacing.Axis.Y)
            && flush(first.minZ, first.maxZ, second.minZ, second.maxZ)) {
            return new AxisAlignedBB(first.minX, first.minY, Math.min(first.minZ, second.minZ),
                first.maxX, first.maxY, Math.max(first.maxZ, second.maxZ));
        }
        return null;
    }

    private static boolean sameOn(AxisAlignedBB first, AxisAlignedBB second, EnumFacing.Axis axis) {
        return Math.abs(get(first, axis, false) - get(second, axis, false)) < EPSILON
            && Math.abs(get(first, axis, true) - get(second, axis, true)) < EPSILON;
    }

    private static boolean flush(double firstMin, double firstMax, double secondMin, double secondMax) {
        return Math.abs(firstMax - secondMin) < EPSILON || Math.abs(secondMax - firstMin) < EPSILON;
    }

    private static VoxelShape union(VoxelShape first, VoxelShape second) {
        if (first.isEmpty()) {
            return second;
        }
        if (second.isEmpty()) {
            return first;
        }
        List<AxisAlignedBB> boxes = new ArrayList<>(first.toAabbs());
        boxes.addAll(second.toAabbs());
        return new VoxelShape(boxes);
    }

    /**
     * The intersection of two unions is the union of the pairwise intersections, and the
     * intersection of two boxes is one box, so this is exact.
     */
    private static VoxelShape intersect(VoxelShape first, VoxelShape second) {
        if (first.isEmpty() || second.isEmpty()) {
            return empty();
        }
        List<AxisAlignedBB> boxes = new ArrayList<>();
        for (AxisAlignedBB a : first.toAabbs()) {
            for (AxisAlignedBB b : second.toAabbs()) {
                AxisAlignedBB overlap = overlap(a, b);
                if (overlap != null) {
                    boxes.add(overlap);
                }
            }
        }
        return boxes.isEmpty() ? empty() : new VoxelShape(boxes);
    }

    private static VoxelShape subtract(VoxelShape first, VoxelShape second) {
        if (first.isEmpty() || second.isEmpty()) {
            return first;
        }
        List<AxisAlignedBB> remaining = new ArrayList<>(first.toAabbs());
        for (AxisAlignedBB cut : second.toAabbs()) {
            List<AxisAlignedBB> next = new ArrayList<>(remaining.size());
            for (AxisAlignedBB box : remaining) {
                subtractInto(box, cut, next);
            }
            remaining = next;
            if (remaining.isEmpty()) {
                return empty();
            }
        }
        return new VoxelShape(remaining);
    }

    /**
     * Splits {@code box} around {@code cut} into at most six boxes. Slicing one axis at a time and
     * keeping the remainder inside the previous slice is what makes the pieces disjoint.
     */
    private static void subtractInto(AxisAlignedBB box, AxisAlignedBB cut, List<AxisAlignedBB> into) {
        AxisAlignedBB overlap = overlap(box, cut);
        if (overlap == null) {
            into.add(box);
            return;
        }
        add(into, box.minX, box.minY, box.minZ, overlap.minX, box.maxY, box.maxZ);
        add(into, overlap.maxX, box.minY, box.minZ, box.maxX, box.maxY, box.maxZ);
        add(into, overlap.minX, box.minY, box.minZ, overlap.maxX, overlap.minY, box.maxZ);
        add(into, overlap.minX, overlap.maxY, box.minZ, overlap.maxX, box.maxY, box.maxZ);
        add(into, overlap.minX, overlap.minY, box.minZ, overlap.maxX, overlap.maxY, overlap.minZ);
        add(into, overlap.minX, overlap.minY, overlap.maxZ, overlap.maxX, overlap.maxY, box.maxZ);
    }

    private static void add(List<AxisAlignedBB> into, double minX, double minY, double minZ,
                            double maxX, double maxY, double maxZ) {
        if (maxX - minX > EPSILON && maxY - minY > EPSILON && maxZ - minZ > EPSILON) {
            into.add(new AxisAlignedBB(minX, minY, minZ, maxX, maxY, maxZ));
        }
    }

    /**
     * @return the shared volume, or null when the two only touch or miss entirely
     */
    private static AxisAlignedBB overlap(AxisAlignedBB first, AxisAlignedBB second) {
        double minX = Math.max(first.minX, second.minX);
        double minY = Math.max(first.minY, second.minY);
        double minZ = Math.max(first.minZ, second.minZ);
        double maxX = Math.min(first.maxX, second.maxX);
        double maxY = Math.min(first.maxY, second.maxY);
        double maxZ = Math.min(first.maxZ, second.maxZ);
        return maxX - minX > EPSILON && maxY - minY > EPSILON && maxZ - minZ > EPSILON
            ? new AxisAlignedBB(minX, minY, minZ, maxX, maxY, maxZ)
            : null;
    }

    private static boolean isDegenerate(AxisAlignedBB box) {
        return Math.abs(box.maxX - box.minX) < EPSILON
            || Math.abs(box.maxY - box.minY) < EPSILON
            || Math.abs(box.maxZ - box.minZ) < EPSILON;
    }

    /**
     * 1.12.2's {@link AxisAlignedBB} keeps whatever order it was given, so a box built with its
     * corners swapped would break every comparison here.
     */
    private static AxisAlignedBB normalize(AxisAlignedBB box) {
        return new AxisAlignedBB(
            Math.min(box.minX, box.maxX), Math.min(box.minY, box.maxY), Math.min(box.minZ, box.maxZ),
            Math.max(box.minX, box.maxX), Math.max(box.minY, box.maxY), Math.max(box.minZ, box.maxZ));
    }
}
