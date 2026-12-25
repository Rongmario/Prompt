/*
 * Copyright (c) 2026 Claude Fable 5.2 / Opus 5.5/5.6, Rongmario
 * SPDX-License-Identifier: MIT
 */

package zone.rong.prompt.backport.selfcheck;

import java.util.ArrayList;
import java.util.List;

import net.minecraft.util.EnumFacing;
import net.minecraft.util.math.AxisAlignedBB;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.RayTraceResult;
import net.minecraft.util.math.Vec3d;
import zone.rong.prompt.backport.shape.BooleanOp;
import zone.rong.prompt.backport.shape.Shapes;
import zone.rong.prompt.backport.shape.VoxelShape;

public final class ShapeSelfCheck {

    private static final double EPSILON = 1.0E-6D;

    private ShapeSelfCheck() {}

    static void run() {
        basics();
        boundsAndAxes();
        movement();
        unions();
        intersections();
        subtraction();
        notSame();
        optimization();
        collisionBoxes();
        rayTracing();
        volumeIsConserved();
    }

    private static void basics() {
        assert Shapes.empty().isEmpty();
        assert !Shapes.block().isEmpty();
        assert Shapes.block().toAabbs().size() == 1;
        // A zero-thickness box is no region at all, which is what keeps subtraction from leaving slivers.
        assert Shapes.box(0, 0, 0, 1, 0, 1).isEmpty();
        // Sixteenths, the form 1.12.2 code writes.
        assert Math.abs(Shapes.boxPixels(0, 0, 0, 16, 16, 16).bounds().maxY - 1.0D) < EPSILON;
    }

    private static void boundsAndAxes() {
        VoxelShape shape = Shapes.or(Shapes.box(0, 0, 0, 0.25, 0.25, 0.25),
            Shapes.box(0.75, 0.5, 0.75, 1, 1, 1));
        AxisAlignedBB bounds = shape.bounds();
        assert bounds.minX == 0 && bounds.maxX == 1 : bounds.toString();
        assert Math.abs(shape.min(EnumFacing.Axis.Y)) < EPSILON;
        assert Math.abs(shape.max(EnumFacing.Axis.Y) - 1) < EPSILON;

        boolean threw = false;
        try {
            Shapes.empty().bounds();
        } catch (UnsupportedOperationException expected) {
            threw = true;
        }
        assert threw : "an empty shape has no bounds, as vanilla also insists";
        assert Shapes.empty().min(EnumFacing.Axis.X) == Double.POSITIVE_INFINITY;
    }

    private static void movement() {
        VoxelShape moved = Shapes.box(0, 0, 0, 0.5, 0.5, 0.5).move(0.5, 0, 0);
        assert Math.abs(moved.bounds().minX - 0.5D) < EPSILON : moved.toString();
        VoxelShape still = Shapes.block();
        assert still.move(0, 0, 0) == still : "a zero move returns the same shape";
        assert Shapes.empty().move(1, 1, 1).isEmpty();
    }

    private static void unions() {
        VoxelShape left = Shapes.box(0, 0, 0, 0.5, 1, 1);
        VoxelShape right = Shapes.box(0.5, 0, 0, 1, 1, 1);
        // Two halves meeting on a face are one block, and optimize has to notice.
        VoxelShape whole = Shapes.join(left, right, BooleanOp.OR);
        assert whole.toAabbs().size() == 1 : whole.toString();
        assert Math.abs(volume(whole) - 1.0D) < EPSILON;

        assert Shapes.or(Shapes.empty(), left).toAabbs().equals(left.toAabbs());
        assert Shapes.or(left, Shapes.empty()).toAabbs().equals(left.toAabbs());
    }

    private static void intersections() {
        VoxelShape first = Shapes.box(0, 0, 0, 0.75, 1, 1);
        VoxelShape second = Shapes.box(0.25, 0, 0, 1, 1, 1);
        VoxelShape middle = Shapes.join(first, second, BooleanOp.AND);
        assert Math.abs(volume(middle) - 0.5D) < EPSILON : middle.toString();
        assert Math.abs(middle.bounds().minX - 0.25D) < EPSILON;
        assert Math.abs(middle.bounds().maxX - 0.75D) < EPSILON;

        // Disjoint shapes intersect to nothing, and so do touching ones.
        assert Shapes.join(Shapes.box(0, 0, 0, 0.25, 1, 1), Shapes.box(0.75, 0, 0, 1, 1, 1),
            BooleanOp.AND).isEmpty();
        assert Shapes.join(Shapes.box(0, 0, 0, 0.5, 1, 1), Shapes.box(0.5, 0, 0, 1, 1, 1),
            BooleanOp.AND).isEmpty() : "shapes that only touch share no volume";
        assert Shapes.join(Shapes.block(), Shapes.empty(), BooleanOp.AND).isEmpty();

        // Masking a shape with a block leaves the shape, which is what the belt masks rely on.
        VoxelShape masked = Shapes.joinUnoptimized(Shapes.block(), first, BooleanOp.AND);
        assert Math.abs(volume(masked) - volume(first)) < EPSILON;
    }

    private static void subtraction() {
        // A block with its middle removed is a shell, so the volume is what is left over.
        VoxelShape shell = Shapes.join(Shapes.block(),
            Shapes.box(0.25, 0.25, 0.25, 0.75, 0.75, 0.75), BooleanOp.ONLY_FIRST);
        assert Math.abs(volume(shell) - (1.0D - 0.125D)) < EPSILON : "volume " + volume(shell);
        assert !containsPoint(shell, 0.5, 0.5, 0.5) : "the hole has to be a hole";
        assert containsPoint(shell, 0.1, 0.5, 0.5);
        assert containsPoint(shell, 0.5, 0.1, 0.5);

        // Subtracting a half leaves the other half, as one box.
        VoxelShape half = Shapes.join(Shapes.block(), Shapes.box(0, 0, 0, 0.5, 1, 1), BooleanOp.ONLY_FIRST);
        assert half.toAabbs().size() == 1 : half.toString();
        assert Math.abs(volume(half) - 0.5D) < EPSILON;

        assert Shapes.join(Shapes.block(), Shapes.block(), BooleanOp.ONLY_FIRST).isEmpty();
        assert Shapes.join(Shapes.empty(), Shapes.block(), BooleanOp.ONLY_FIRST).isEmpty();
        assert Math.abs(volume(Shapes.join(Shapes.block(), Shapes.empty(), BooleanOp.ONLY_FIRST)) - 1) < EPSILON;

        VoxelShape onlySecond = Shapes.join(Shapes.box(0, 0, 0, 0.5, 1, 1), Shapes.block(),
            BooleanOp.ONLY_SECOND);
        assert Math.abs(volume(onlySecond) - 0.5D) < EPSILON;
    }

    private static void notSame() {
        VoxelShape first = Shapes.box(0, 0, 0, 0.75, 1, 1);
        VoxelShape second = Shapes.box(0.25, 0, 0, 1, 1, 1);
        // Exactly one of the two: the outer two quarters, not the shared half.
        VoxelShape either = Shapes.join(first, second, BooleanOp.NOT_SAME);
        assert Math.abs(volume(either) - 0.5D) < EPSILON : "volume " + volume(either);
        assert !containsPoint(either, 0.5, 0.5, 0.5);
        assert containsPoint(either, 0.1, 0.5, 0.5);
        assert containsPoint(either, 0.9, 0.5, 0.5);
        assert Shapes.join(Shapes.block(), Shapes.block(), BooleanOp.NOT_OR).isEmpty();
    }

    private static void optimization() {
        // A box inside another is redundant.
        VoxelShape nested = Shapes.join(Shapes.block(), Shapes.box(0.25, 0.25, 0.25, 0.5, 0.5, 0.5),
            BooleanOp.OR);
        assert nested.toAabbs().size() == 1 : nested.toString();

        // Three flush slices merge into one box.
        VoxelShape slices = Shapes.or(Shapes.box(0, 0, 0, 0.25, 1, 1),
            Shapes.box(0.25, 0, 0, 0.5, 1, 1),
            Shapes.box(0.5, 0, 0, 1, 1, 1)).optimize();
        assert slices.toAabbs().size() == 1 : slices.toString();

        // Shapes that cannot merge exactly are left alone rather than approximated.
        VoxelShape apart = Shapes.or(Shapes.box(0, 0, 0, 0.25, 1, 1), Shapes.box(0.75, 0, 0, 1, 1, 1));
        assert apart.toAabbs().size() == 2 : apart.toString();
    }

    private static void collisionBoxes() {
        VoxelShape shape = Shapes.or(Shapes.box(0, 0, 0, 0.25, 1, 1), Shapes.box(0.75, 0, 0, 1, 1, 1));
        BlockPos pos = new BlockPos(10, 20, 30);
        List<AxisAlignedBB> boxes = new ArrayList<>();

        // An area covering the whole block picks up both boxes, offset into world space.
        shape.addBoxesTo(pos, new AxisAlignedBB(pos, pos.add(1, 1, 1)), boxes);
        assert boxes.size() == 2 : boxes.toString();
        assert Math.abs(boxes.get(0).minX - 10.0D) < EPSILON : boxes.get(0).toString();

        // An area over only the far side picks up only that box.
        boxes.clear();
        shape.addBoxesTo(pos, new AxisAlignedBB(10.8D, 20, 30, 11, 21, 31), boxes);
        assert boxes.size() == 1 : boxes.toString();
        assert Math.abs(boxes.get(0).minX - 10.75D) < EPSILON;
    }

    private static void rayTracing() {
        BlockPos pos = new BlockPos(0, 0, 0);
        // Two boxes along x. A ray from -x has to hit the near one, not the far one.
        VoxelShape shape = Shapes.or(Shapes.box(0.1, 0.4, 0.4, 0.2, 0.6, 0.6),
            Shapes.box(0.8, 0.4, 0.4, 0.9, 0.6, 0.6));
        RayTraceResult hit = shape.clip(new Vec3d(-1, 0.5, 0.5), new Vec3d(2, 0.5, 0.5), pos);
        assert hit != null;
        assert Math.abs(hit.hitVec.x - 0.1D) < EPSILON : "hit the far box first: " + hit.hitVec;
        assert hit.sideHit == EnumFacing.WEST : hit.sideHit.toString();

        // The hit vector is world space, so an offset block reports an offset hit.
        RayTraceResult offset = shape.clip(new Vec3d(4, 0.5, 0.5), new Vec3d(7, 0.5, 0.5), new BlockPos(5, 0, 0));
        assert offset != null && Math.abs(offset.hitVec.x - 5.1D) < EPSILON : "not world space";

        assert shape.clip(new Vec3d(-1, 0.9, 0.5), new Vec3d(2, 0.9, 0.5), pos) == null : "a miss is a miss";
        assert Shapes.empty().clip(new Vec3d(-1, 0.5, 0.5), new Vec3d(2, 0.5, 0.5), pos) == null;
    }

    /**
     * The boxes a shape reports have to be disjoint after a subtraction, or a volume sum double
     * counts and a collision list has overlapping entries.
     */
    private static void volumeIsConserved() {
        VoxelShape shell = Shapes.joinUnoptimized(Shapes.block(),
            Shapes.box(0.25, 0.25, 0.25, 0.75, 0.75, 0.75), BooleanOp.ONLY_FIRST);
        List<AxisAlignedBB> boxes = shell.toAabbs();
        for (int i = 0; i < boxes.size(); i++) {
            for (int j = i + 1; j < boxes.size(); j++) {
                assert !overlaps(boxes.get(i), boxes.get(j))
                    : "subtraction produced overlapping boxes: " + boxes.get(i) + " and " + boxes.get(j);
            }
        }
        assert Math.abs(volume(shell) - 0.875D) < EPSILON : "volume " + volume(shell);
    }

    private static boolean overlaps(AxisAlignedBB first, AxisAlignedBB second) {
        return Math.min(first.maxX, second.maxX) - Math.max(first.minX, second.minX) > EPSILON
            && Math.min(first.maxY, second.maxY) - Math.max(first.minY, second.minY) > EPSILON
            && Math.min(first.maxZ, second.maxZ) - Math.max(first.minZ, second.minZ) > EPSILON;
    }

    private static boolean containsPoint(VoxelShape shape, double x, double y, double z) {
        for (AxisAlignedBB box : shape.toAabbs()) {
            if (x > box.minX && x < box.maxX && y > box.minY && y < box.maxY && z > box.minZ && z < box.maxZ) {
                return true;
            }
        }
        return false;
    }

    /** Only meaningful for shapes whose boxes are disjoint, which every operation here produces. */
    private static double volume(VoxelShape shape) {
        double total = 0;
        for (AxisAlignedBB box : shape.toAabbs()) {
            total += (box.maxX - box.minX) * (box.maxY - box.minY) * (box.maxZ - box.minZ);
        }
        return total;
    }
}
