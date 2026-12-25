/*
 * Copyright (c) 2026 Claude Fable 5.2 / Opus 5.5/5.6, Rongmario
 * SPDX-License-Identifier: MIT
 */

package zone.rong.collision;

import net.minecraft.util.math.AxisAlignedBB;
import net.minecraft.util.math.Vec3d;

/**
 * A box that can be turned: a centre, half extents, and a rotation.
 *
 * <p>Minecraft has no such thing. {@link AxisAlignedBB} is axis-aligned by name and a voxel shape
 * is a union of those, so anything that rotates and has to collide needs this.
 */
public class OrientedBox {

    private Vec3d center;
    private Vec3d extents;
    private Matrix3d rotation;

    public OrientedBox() {
        this(Vec3d.ZERO, Vec3d.ZERO, new Matrix3d().asIdentity());
    }

    public OrientedBox(AxisAlignedBB box) {
        this(centerOf(box), extentsOf(box), new Matrix3d().asIdentity());
    }

    public OrientedBox(Vec3d center, Vec3d extents, Matrix3d rotation) {
        this.center = center;
        this.extents = extents;
        this.rotation = rotation;
    }

    public OrientedBox copy() {
        return new OrientedBox(this.center, this.extents, this.rotation);
    }

    /** 1.12.2's {@link AxisAlignedBB} has no centre accessor. */
    public static Vec3d centerOf(AxisAlignedBB box) {
        return new Vec3d((box.minX + box.maxX) / 2, (box.minY + box.maxY) / 2,
            (box.minZ + box.maxZ) / 2);
    }

    private static Vec3d extentsOf(AxisAlignedBB box) {
        return new Vec3d((box.maxX - box.minX) / 2, (box.maxY - box.minY) / 2,
            (box.maxZ - box.minZ) / 2);
    }

    public Matrix3d getRotation() {
        return this.rotation;
    }

    public void setRotation(Matrix3d rotation) {
        this.rotation = rotation;
    }

    public Vec3d getCenter() {
        return this.center;
    }

    public void setCenter(Vec3d center) {
        this.center = center;
    }

    public Vec3d getExtents() {
        return this.extents;
    }

    public void move(Vec3d offset) {
        this.center = this.center.add(offset);
    }

    /** The box with its rotation dropped, not the axis-aligned box that encloses it. */
    public AxisAlignedBB toAabb() {
        return new AxisAlignedBB(
            this.center.x - this.extents.x, this.center.y - this.extents.y,
            this.center.z - this.extents.z, this.center.x + this.extents.x,
            this.center.y + this.extents.y, this.center.z + this.extents.z);
    }
}
