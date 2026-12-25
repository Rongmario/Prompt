/*
 * Copyright (c) 2026 Claude Fable 5.2 / Opus 5.5/5.6, Rongmario
 * SPDX-License-Identifier: MIT
 */

package zone.rong.collision;

import static java.lang.Math.abs;
import static java.lang.Math.signum;

import net.minecraft.util.math.Vec3d;

/**
 * A sweep test between one oriented box and many axis-aligned ones.
 *
 * <p>Separating axes, run twice. The first pass answers whether the two boxes overlap right now and
 * how far apart to push them. The second answers how far along its motion the box gets before they
 * do. Both answers come back in one {@link SweepResult}.
 *
 * <p>Only six axes are tested, the two boxes' own, and not the nine cross products a general test
 * needs. That is sound as long as the oriented box turns about one axis at a time, which is all a
 * contraption ever does.
 */
public final class Colliders {

    private static final Vec3d X_AXIS = new Vec3d(1, 0, 0);
    private static final Vec3d Y_AXIS = new Vec3d(0, 1, 0);
    private static final Vec3d Z_AXIS = new Vec3d(0, 0, 1);

    private Colliders() {}

    /**
     * @param colliders     the boxes to test against, in the oriented box's own space
     * @param scratch       reused between calls, and overwritten. The candidates that survive the
     *                      filter pass are copied into it so the test pass reads them densely
     * @param maxStep       how high a step the box may be lifted over rather than stopped by
     * @param horizontalPass run a first pass with the horizontal response widened, which is what
     *                       lets a box slide along a wall instead of catching on every seam. Only
     *                       sound when the structure has no vertical rotation
     */
    public static SweepResult sweep(BoxList colliders, BoxList scratch, OrientedBox box,
                                    Vec3d motion, float maxStep, boolean horizontalPass) {
        Vec3d center = box.getCenter();
        Vec3d extents = box.getExtents();
        Matrix3d rotation = box.getRotation();

        double a00 = abs(rotation.m00);
        double a01 = abs(rotation.m01);
        double a02 = abs(rotation.m02);
        double a10 = abs(rotation.m10);
        double a11 = abs(rotation.m11);
        double a12 = abs(rotation.m12);
        double a20 = abs(rotation.m20);
        double a21 = abs(rotation.m21);
        double a22 = abs(rotation.m22);

        // Half extents of the axis-aligned box enclosing the oriented one, plus half a block of
        // slack, which is what the cheap filter below compares against.
        double enclosingX = (a00 + a01 + a02) * extents.x + 0.5;
        double enclosingY = (a10 + a11 + a12) * extents.y + 0.5;
        double enclosingZ = (a20 + a21 + a22) * extents.z + 0.5;

        // Drop candidates that cannot be reached even at the end of the motion, and copy the rest
        // into one dense run. The real test is fifteen times more expensive than this.
        scratch.size = 0;
        BoxList.Populate dense = new BoxList.Populate(scratch);
        for (int index = 0; index < colliders.size; index++) {
            if (abs(center.x + motion.x - colliders.centerX[index])
                > colliders.extentsX[index] + enclosingX) {
                continue;
            }
            if (abs(center.y + motion.y - colliders.centerY[index])
                > colliders.extentsY[index] + enclosingY) {
                continue;
            }
            if (abs(center.z + motion.z - colliders.centerZ[index])
                > colliders.extentsZ[index] + enclosingZ) {
                continue;
            }
            dense.appendFrom(colliders, index);
        }

        SweepResult result = new SweepResult();
        if (scratch.size == 0) {
            return result;
        }

        double responseX = 0;
        double responseY = 0;
        double responseZ = 0;
        double locationX = 0;
        double locationY = 0;
        double locationZ = 0;
        double normalX = 0;
        double normalY = 0;
        double normalZ = 0;
        boolean surfaceCollision = false;
        double temporalResponse = 1;

        Vec3d boxX = new Vec3d(rotation.m00, rotation.m10, rotation.m20).normalize();
        Vec3d boxY = new Vec3d(rotation.m01, rotation.m11, rotation.m21).normalize();
        Vec3d boxZ = new Vec3d(rotation.m02, rotation.m12, rotation.m22).normalize();

        Vec3d localMotion = rotation.transformTransposed(motion);
        Manifold manifold = new Manifold(boxY);

        for (boolean horizontal : new boolean[] { true, false }) {
            boolean vertical = !horizontal || !horizontalPass;
            if (horizontal && !horizontalPass) {
                continue;
            }

            for (int index = 0; index < scratch.size; index++) {
                double deltaX = center.x + responseX - scratch.centerX[index];
                double deltaY = center.y + responseY - scratch.centerY[index];
                double deltaZ = center.z + responseZ - scratch.centerZ[index];

                manifold.reset();

                double colliderX = scratch.extentsX[index];
                double colliderY = scratch.extentsY[index];
                double colliderZ = scratch.extentsZ[index];

                if (manifold.separate(X_AXIS, deltaX, colliderX,
                        a00 * extents.x + a01 * extents.y + a02 * extents.z, motion.x, true)
                    || manifold.separate(Y_AXIS, deltaY, colliderY,
                        a10 * extents.x + a11 * extents.y + a12 * extents.z, motion.y, true)
                    || manifold.separate(Z_AXIS, deltaZ, colliderZ,
                        a20 * extents.x + a21 * extents.y + a22 * extents.z, motion.z, true)) {
                    continue;
                }

                Vec3d localDelta = rotation.transformTransposed(deltaX, deltaY, deltaZ);

                if (manifold.separate(boxX, localDelta.x,
                        colliderX * a00 + colliderY * a10 + colliderZ * a20, extents.x,
                        localMotion.x, false)
                    || manifold.separate(boxY, localDelta.y,
                        colliderX * a01 + colliderY * a11 + colliderZ * a21, extents.y,
                        localMotion.y, false)
                    || manifold.separate(boxZ, localDelta.z,
                        colliderX * a02 + colliderY * a12 + colliderZ * a22, extents.z,
                        localMotion.z, false)) {
                    continue;
                }

                if (vertical) {
                    surfaceCollision = true;
                }

                double timeOfImpact = manifold.timeOfImpact();
                boolean temporal = timeOfImpact > 0 && timeOfImpact < 1;

                if (!temporal && manifold.discreteCollision) {
                    // A shallow overlap on the step axis is stepped over rather than pushed out of.
                    if (manifold.stepSeparation <= maxStep) {
                        double separation = withSignedEpsilon(manifold.stepSeparation);
                        responseX += manifold.stepAxis.x * separation;
                        responseY += manifold.stepAxis.y * separation;
                        responseZ += manifold.stepAxis.z * separation;
                    } else {
                        double separation = withSignedEpsilon(manifold.separation);
                        responseX += manifold.axis.x * separation;
                        responseY += manifold.axis.y * separation;
                        responseZ += manifold.axis.z * separation;
                    }
                    timeOfImpact = 0;
                }

                if (timeOfImpact >= 0 && temporalResponse > timeOfImpact) {
                    double scale = withSignedEpsilon(manifold.normalSeparation);
                    normalX = manifold.normalAxis.x * scale;
                    normalY = manifold.normalAxis.y * scale;
                    normalZ = manifold.normalAxis.z * scale;
                    locationX = manifold.collisionX;
                    locationY = manifold.collisionY;
                    locationZ = manifold.collisionZ;
                }

                if (temporal && temporalResponse > timeOfImpact) {
                    temporalResponse = timeOfImpact;
                }
            }

            if (vertical) {
                break;
            }
            if (responseY == 0 && temporalResponse == 1) {
                break;
            }

            // Widen the horizontal response a little before the real pass, so a box resting on a
            // seam is not caught by the box it is already clear of.
            responseX *= 129.0 / 128.0;
            responseZ *= 129.0 / 128.0;
        }

        result.surfaceCollision = surfaceCollision;
        result.response = new Vec3d(responseX, responseY, responseZ);
        result.normal = new Vec3d(normalX, normalY, normalZ);
        result.location = new Vec3d(locationX, locationY, locationZ);
        result.temporalResponse = temporalResponse;
        return result;
    }

    private static double withSignedEpsilon(double separation) {
        return separation + signum(separation) * 1E-4;
    }

    /**
     * The running best answer across one candidate's axes: the shallowest separation, the axis it
     * is along, and the entry and exit times that bound the time of impact.
     */
    private static final class Manifold {

        private static final double UNDEFINED = -1;

        private final Vec3d stepAxis;

        private double latestEntryTime = UNDEFINED;
        private double earliestExitTime = Double.MAX_VALUE;
        private boolean discreteCollision = true;

        private double collisionX;
        private double collisionY;
        private double collisionZ;

        private double stepSeparation;
        private Vec3d normalAxis;
        private double normalSeparation;
        private Vec3d axis;
        private double separation;

        private Manifold(Vec3d stepAxis) {
            this.stepAxis = stepAxis;
        }

        /**
         * @param projection how far apart the two centres are along this axis
         * @param ownAxis    true when the axis is one of the world's, false when it is the oriented
         *                   box's own, which decides which radius the contact point is measured from
         * @return true when the two are separated along this axis, and so cannot collide at all
         */
        private boolean separate(Vec3d axis, double projection, double colliderRadius,
                                 double boxRadius, double projectedMotion, boolean ownAxis) {
            double distance = abs(projection);
            double gap = distance - (colliderRadius + boxRadius);
            boolean overlapping = gap <= 0;

            // Already apart and moving further apart, so nothing to do on this axis.
            if (!overlapping && signum(projectedMotion) == signum(projection)) {
                return true;
            }

            double separation = signum(projection) * abs(gap);

            if (!overlapping) {
                this.discreteCollision = false;

                // The motion is too short to close this gap, which separates the two outright.
                if (abs(separation) > abs(projectedMotion)) {
                    return true;
                }

                double entryTime = abs(separation) / abs(projectedMotion);
                double exitTime = (gap + abs(colliderRadius) + abs(boxRadius))
                    / abs(projectedMotion);
                this.latestEntryTime = Math.max(entryTime, this.latestEntryTime);
                this.earliestExitTime = Math.min(exitTime, this.earliestExitTime);
            }

            if (ownAxis && distance != 0 && -gap <= abs(this.normalSeparation)) {
                this.normalAxis = axis;
                this.normalSeparation = separation;
            }

            double dot = this.stepAxis.dotProduct(axis);
            if (dot != 0 && overlapping) {
                Vec3d cross = axis.crossProduct(this.stepAxis);
                double alongStep = signum(dot) * projection - (colliderRadius + boxRadius);
                double stepSeparation = -alongStep;

                if (cross.equals(Vec3d.ZERO)) {
                    if (abs(this.stepSeparation) > stepSeparation) {
                        this.stepSeparation = stepSeparation;
                    }
                } else {
                    // The axis is tilted against the step axis, so the step height is the
                    // separation projected onto the step plane rather than the separation itself.
                    Vec3d separationVec = axis.scale(alongStep);
                    Vec3d axisPlane = axis.crossProduct(cross);
                    Vec3d stepPlane = this.stepAxis.crossProduct(cross);
                    stepSeparation = separationVec.subtract(axisPlane.scale(
                        separationVec.dotProduct(stepPlane) / axisPlane.dotProduct(stepPlane)))
                        .length();
                    if (abs(this.stepSeparation) > abs(stepSeparation) && stepSeparation != 0) {
                        this.stepSeparation = stepSeparation;
                    }
                }
            }

            if (distance != 0 && -gap <= abs(this.separation)) {
                this.axis = axis;
                this.separation = separation;
                double scale = signum(projection) * (ownAxis ? -colliderRadius : -boxRadius)
                    - signum(separation) * 0.125;
                this.collisionX = axis.x * scale;
                this.collisionY = axis.y * scale;
                this.collisionZ = axis.z * scale;
            }

            return false;
        }

        /** Negative when the two never meet along the motion. */
        private double timeOfImpact() {
            if (this.latestEntryTime == UNDEFINED
                || this.latestEntryTime > this.earliestExitTime) {
                return UNDEFINED;
            }
            return this.latestEntryTime;
        }

        private void reset() {
            this.axis = null;
            this.normalAxis = null;
            this.separation = Double.MAX_VALUE;
            this.stepSeparation = Double.MAX_VALUE;
            this.normalSeparation = Double.MAX_VALUE;
            this.latestEntryTime = UNDEFINED;
            this.earliestExitTime = Double.MAX_VALUE;
            this.discreteCollision = true;
        }
    }
}
