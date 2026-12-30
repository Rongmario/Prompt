/*
 * Copyright (c) 2026 Claude Fable 5.2 / Opus 5.5/5.6, Rongmario
 * SPDX-License-Identifier: MIT
 */

package zone.rong.prompt.backport.render;

import java.util.ArrayList;
import java.util.List;

import net.minecraftforge.fml.relauncher.Side;
import net.minecraftforge.fml.relauncher.SideOnly;
import org.joml.Matrix3f;
import org.joml.Matrix4f;
import org.joml.Quaternionf;
import org.joml.Vector3f;

/**
 * The transform stack modern Minecraft threads through every render call, which 1.12.2 does with
 * {@code GlStateManager} instead.
 *
 * <p>Modern Minecraft's own {@code PoseStack} is already JOML-based, and Cleanroom ships JOML, so
 * this is source-compatible rather than merely equivalent: {@code last().pose()} really is an
 * {@link Matrix4f}.
 *
 * <p>Prefer baking the transform into vertices, which is what {@link VertexConsumer#transformed}
 * does, over pushing it onto the fixed-function matrix stack. It batches, and it has no depth
 * limit.
 */
@SideOnly(Side.CLIENT)
public final class PoseStack {

    /** Every depth the stack has reached, so that pushing again reuses its matrices. */
    private final List<Pose> levels = new ArrayList<>();
    private int top;

    public PoseStack() {
        this.levels.add(new Pose(new Matrix4f(), new Matrix3f()));
    }

    /** A later push to the same depth overwrites this entry, so do not keep it past its pop. */
    public Pose last() {
        return this.levels.get(this.top);
    }

    public void pushPose() {
        Pose last = this.last();
        if (++this.top == this.levels.size()) {
            this.levels.add(new Pose(new Matrix4f(), new Matrix3f()));
        }
        Pose next = this.levels.get(this.top);
        next.pose.set(last.pose);
        next.normal.set(last.normal);
    }

    public void popPose() {
        if (this.top == 0) {
            throw new IllegalStateException("Popped an empty pose stack");
        }
        this.top--;
    }

    public void translate(double x, double y, double z) {
        this.translate((float) x, (float) y, (float) z);
    }

    public void translate(float x, float y, float z) {
        this.last().pose().translate(x, y, z);
    }

    public void scale(float x, float y, float z) {
        Pose last = this.last();
        last.pose().scale(x, y, z);
        if (x == y && y == z) {
            // A uniform positive scale leaves normals alone. A uniform negative one only flips them.
            if (x > 0.0F) {
                return;
            }
            last.normal().scale(-1.0F);
            return;
        }
        // A non-uniform scale transforms normals by the inverse scale, which changes their length.
        // The cube root keeps the normal matrix's determinant at 1, so overall brightness holds;
        // renormalising is GL's job, through GlStateManager.enableRescaleNormal.
        float inverseX = 1.0F / x;
        float inverseY = 1.0F / y;
        float inverseZ = 1.0F / z;
        float cubeRoot = fastInverseCbrt(inverseX * inverseY * inverseZ);
        last.normal().scale(cubeRoot * inverseX, cubeRoot * inverseY, cubeRoot * inverseZ);
    }

    public void mulPose(Quaternionf rotation) {
        Pose last = this.last();
        last.pose().rotate(rotation);
        last.normal().rotate(rotation);
    }

    public void mulPose(Matrix4f matrix) {
        this.last().pose().mul(matrix);
    }

    public void mulPoseMatrix(Matrix4f matrix) {
        this.mulPose(matrix);
    }

    /**
     * Rotates about a point rather than the origin, which saves the push, three translates and pop
     * that every rotation around a model's own pivot would otherwise need.
     */
    public void rotateAround(Quaternionf rotation, float x, float y, float z) {
        Pose last = this.last();
        last.pose().rotateAround(rotation, x, y, z);
        last.normal().rotate(rotation);
    }

    public void setIdentity() {
        Pose last = this.last();
        last.pose().identity();
        last.normal().identity();
    }

    public boolean clear() {
        return this.top == 0;
    }

    public int depth() {
        return this.top + 1;
    }

    /**
     * Vanilla's own normal-matrix scale factor. Keeps a non-uniform scale from changing how long
     * normals are, which would change the lighting.
     */
    private static float fastInverseCbrt(float value) {
        int bits = Float.floatToIntBits(value);
        bits = 0x548C2B4B - bits / 3;
        float approximation = Float.intBitsToFloat(bits);
        approximation = 0.6666667F * approximation + 1.0F / (3.0F * approximation * approximation * value);
        return 0.6666667F * approximation + 1.0F / (3.0F * approximation * approximation * value);
    }

    /**
     * One entry on the stack: the transform, and the matrix normals are rotated by.
     */
    public static final class Pose {

        private final Matrix4f pose;
        private final Matrix3f normal;

        private Pose(Matrix4f pose, Matrix3f normal) {
            this.pose = pose;
            this.normal = normal;
        }

        public Matrix4f pose() {
            return this.pose;
        }

        public Matrix3f normal() {
            return this.normal;
        }

        public Vector3f transformNormal(float x, float y, float z, Vector3f into) {
            return this.normal.transform(x, y, z, into);
        }

        @Override
        public String toString() {
            return "Pose" + this.pose;
        }
    }
}
