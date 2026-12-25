/*
 * Copyright (c) 2026 Claude Fable 5.2 / Opus 5.5/5.6, Rongmario
 * SPDX-License-Identifier: MIT
 */

package zone.rong.collision.selfcheck;

import net.minecraft.util.math.AxisAlignedBB;
import net.minecraft.util.math.Vec3d;
import zone.rong.collision.BoxList;
import zone.rong.collision.Colliders;
import zone.rong.collision.Matrix3d;
import zone.rong.collision.OrientedBox;
import zone.rong.collision.SweepResult;

/**
 * Entry point for the collision module's self-checks. Run with {@code ./gradlew selfCheckCollision},
 * which enables asserts. Nothing here needs a running game.
 *
 * <p>Worth having, because the sweep is the one piece of this port that is pure arithmetic with no
 * visible output. A sign error in it reads as an entity sinking through a platform, which is hard
 * to tell apart from a dozen other causes in game.
 */
public final class CollisionSelfCheck {

    private static final double EPSILON = 1E-6;

    private CollisionSelfCheck() {}

    public static void main(String[] args) {
        if (!assertsEnabled()) {
            throw new IllegalStateException("Run with -ea, the checks are assertions");
        }
        check("Matrix3d", CollisionSelfCheck::matrix);
        check("OrientedBox", CollisionSelfCheck::orientedBox);
        check("BoxList", CollisionSelfCheck::boxList);
        check("Sweep", CollisionSelfCheck::sweep);
        System.out.println("collision self-checks passed");
    }

    private static void matrix() {
        Matrix3d identity = new Matrix3d().asIdentity();
        Vec3d vec = new Vec3d(1, 2, 3);
        assertSame(identity.transform(vec), vec);

        // A quarter turn about Y takes +X to -Z, which is Minecraft's own handedness.
        Matrix3d yaw = new Matrix3d().asYRotation((float) (Math.PI / 2));
        assertSame(yaw.transform(new Vec3d(1, 0, 0)), new Vec3d(0, 0, -1));
        assertSame(yaw.transform(new Vec3d(0, 1, 0)), new Vec3d(0, 1, 0));

        // The transpose of a rotation is its inverse, which is what the sweep relies on to take a
        // vector back into the structure's own frame.
        assertSame(yaw.transformTransposed(yaw.transform(vec)), vec);

        Matrix3d pitch = new Matrix3d().asXRotation((float) (Math.PI / 2));
        assertSame(pitch.transform(new Vec3d(0, 1, 0)), new Vec3d(0, 0, 1));

        Matrix3d roll = new Matrix3d().asZRotation((float) (Math.PI / 2));
        assertSame(roll.transform(new Vec3d(1, 0, 0)), new Vec3d(0, 1, 0));

        // Two quarter turns about the same axis are a half turn.
        Matrix3d half = new Matrix3d().asYRotation((float) (Math.PI / 2))
            .multiply(new Matrix3d().asYRotation((float) (Math.PI / 2)));
        assertSame(half.transform(new Vec3d(1, 0, 0)), new Vec3d(-1, 0, 0));
    }

    private static void orientedBox() {
        AxisAlignedBB box = new AxisAlignedBB(1, 2, 3, 3, 6, 4);
        OrientedBox oriented = new OrientedBox(box);
        assertSame(oriented.getCenter(), new Vec3d(2, 4, 3.5));
        assertSame(oriented.getExtents(), new Vec3d(1, 2, 0.5));

        AxisAlignedBB roundTrip = oriented.toAabb();
        assert Math.abs(roundTrip.minX - box.minX) < EPSILON;
        assert Math.abs(roundTrip.maxY - box.maxY) < EPSILON;

        oriented.move(new Vec3d(1, 1, 1));
        assertSame(oriented.getCenter(), new Vec3d(3, 5, 4.5));
    }

    private static void boxList() {
        BoxList list = new BoxList();
        BoxList.Populate populate = new BoxList.Populate(list);
        populate.offsetY = 10;

        // Enough boxes to force a regrow past the default capacity of 16.
        for (int index = 0; index < 20; index++) {
            populate.accept(index, 0, 0, index + 1, 1, 1);
        }

        assert list.size == 20;
        assert Math.abs(list.centerX[7] - 7.5) < EPSILON;
        assert Math.abs(list.centerY[7] - 10.5) < EPSILON : "the offset is not applied";
        assert Math.abs(list.extentsX[7] - 0.5) < EPSILON;
        assert Math.abs(list.centerX[19] - 19.5) < EPSILON : "a regrow lost a box";
    }

    private static void sweep() {
        BoxList floor = new BoxList();
        new BoxList.Populate(floor).accept(0, 0, 0, 1, 1, 1);
        BoxList scratch = new BoxList();

        // Nowhere near the floor, so the whole motion is free.
        SweepResult clear = sweepBox(floor, scratch, player(0.5, 8, 0.5), new Vec3d(0, -0.1, 0));
        assert !clear.surfaceCollision;
        assert clear.response.equals(Vec3d.ZERO);
        assert clear.temporalResponse == 1;

        // Just into the top of the block, which is where an entity standing on one spends every
        // tick. It is lifted back out and told it has something under it.
        SweepResult resting = sweepBox(floor, scratch, player(0.5, 0.98, 0.5), new Vec3d(0, -0.1, 0));
        assert resting.surfaceCollision : "an entity on a block is not resting on it";
        assert resting.response.y > 0 : "an entity on a block is not lifted out of it";

        // Deep enough that stepping out is not an option, so it is pushed out along the shallowest
        // axis instead.
        SweepResult sunk = sweepBox(floor, scratch, player(0.5, 0.2, 0.5), Vec3d.ZERO);
        assert !sunk.response.equals(Vec3d.ZERO) : "an entity inside a block is not pushed out";

        // Walking into the side of it, with room to spare, so the answer is a time of impact
        // rather than a push.
        SweepResult wall = sweepBox(floor, scratch, player(1.5, 0, 0.5), new Vec3d(-0.5, 0, 0));
        assert wall.temporalResponse < 1 : "a wall does not stop horizontal motion";
        assert wall.temporalResponse > 0;

        // Far enough to one side that nothing is even a candidate.
        SweepResult past = sweepBox(floor, scratch, player(20, 0, 0.5), new Vec3d(-0.5, 0, 0));
        assert past.temporalResponse == 1;
        assert scratch.size == 0 : "the filter pass kept a box it should have dropped";

        // The same floor seen by a box turned about Y, which is the case the oriented test exists
        // for. The horizontal pass is off, as it is for a structure with vertical rotation.
        OrientedBox turned = player(0.5, 0.98, 0.5);
        turned.setRotation(new Matrix3d().asYRotation((float) (Math.PI / 4)));
        SweepResult rotated = Colliders.sweep(floor, scratch, turned, new Vec3d(0, -0.1, 0), 0.6F,
            false);
        assert rotated.surfaceCollision : "a turned box does not rest on a block";
    }

    /** A player-sized box, placed by its lower corner as an entity's bounding box is. */
    private static OrientedBox player(double x, double y, double z) {
        return new OrientedBox(new AxisAlignedBB(x - 0.3, y, z - 0.3, x + 0.3, y + 1.8, z + 0.3));
    }

    private static SweepResult sweepBox(BoxList colliders, BoxList scratch, OrientedBox box,
                                        Vec3d motion) {
        return Colliders.sweep(colliders, scratch, box, motion, 0.6F, true);
    }

    private static void assertSame(Vec3d actual, Vec3d expected) {
        assert actual.distanceTo(expected) < EPSILON : actual + " is not " + expected;
    }

    private static void check(String name, Runnable check) {
        check.run();
        System.out.println("  ok " + name);
    }

    @SuppressWarnings("AssertWithSideEffects")
    private static boolean assertsEnabled() {
        boolean enabled = false;
        assert enabled = true;
        return enabled;
    }
}
