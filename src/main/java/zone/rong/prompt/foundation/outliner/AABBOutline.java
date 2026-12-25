/*
 * Copyright (c) 2026 Claude Fable 5.2 / Opus 5.5/5.6, Rongmario
 * SPDX-License-Identifier: MIT
 */

package zone.rong.prompt.foundation.outliner;

import net.minecraft.util.EnumFacing;
import net.minecraft.util.math.AxisAlignedBB;
import net.minecraft.util.math.Vec3d;
import net.minecraftforge.fml.relauncher.Side;
import net.minecraftforge.fml.relauncher.SideOnly;
import zone.rong.prompt.backport.render.MultiBufferSource;
import zone.rong.prompt.backport.render.PoseStack;
import zone.rong.prompt.backport.render.VertexConsumer;

@SideOnly(Side.CLIENT)
class AABBOutline extends Outline {

    private AxisAlignedBB previous;
    private AxisAlignedBB current;
    private AxisAlignedBB target;

    AABBOutline(AxisAlignedBB box) {
        this.set(box);
    }

    void set(AxisAlignedBB box) {
        this.previous = this.current = this.target = box;
    }

    void chase(AxisAlignedBB box) {
        this.target = box;
    }

    @Override
    public void tick() {
        this.previous = this.current;
        this.current = lerp(this.current, this.target, 0.5F);
    }

    @Override
    public void render(PoseStack pose, MultiBufferSource buffers, Vec3d camera, Vec3d eye,
                       float partialTicks) {
        AxisAlignedBB box = lerp(this.previous, this.current, partialTicks);
        boolean inside = box.contains(eye);
        float inflate = inside ? -1 / 128.0F : 1 / 128.0F;
        float x0 = (float) (box.minX - camera.x) - inflate;
        float y0 = (float) (box.minY - camera.y) - inflate;
        float z0 = (float) (box.minZ - camera.z) - inflate;
        float x1 = (float) (box.maxX - camera.x) + inflate;
        float y1 = (float) (box.maxY - camera.y) + inflate;
        float z1 = (float) (box.maxZ - camera.z) + inflate;

        if (this.params.faceTexture != null) {
            VertexConsumer faces = translucent(buffers, this.params.faceTexture,
                !inside && !this.params.disableCull);
            for (EnumFacing face : EnumFacing.values()) {
                float u = face.getAxis() == EnumFacing.Axis.X ? z1 - z0 : x1 - x0;
                float v = face.getAxis() == EnumFacing.Axis.Y ? z1 - z0 : y1 - y0;
                this.face(pose.last(), faces, face, x0, y0, z0, x1, y1, z1, u, v,
                    this.params.alpha * (face == this.params.highlightedFace ? 1.0F : 0.5F));
            }
        }

        float width = this.params.width();
        if (width == 0) {
            return;
        }
        VertexConsumer edges = solid(buffers);
        float half = width / 2;
        for (float y : new float[] { y0, y1 }) {
            for (float z : new float[] { z0, z1 }) {
                this.cuboid(pose.last(), edges, x0 - half, y - half, z - half, x1 + half, y + half,
                    z + half);
            }
        }
        for (float x : new float[] { x0, x1 }) {
            for (float z : new float[] { z0, z1 }) {
                this.cuboid(pose.last(), edges, x - half, y0 - half, z - half, x + half, y1 + half,
                    z + half);
            }
            for (float y : new float[] { y0, y1 }) {
                this.cuboid(pose.last(), edges, x - half, y - half, z0 - half, x + half, y + half,
                    z1 + half);
            }
        }
    }

    private static AxisAlignedBB lerp(AxisAlignedBB from, AxisAlignedBB to, float t) {
        return new AxisAlignedBB(
            from.minX + (to.minX - from.minX) * t, from.minY + (to.minY - from.minY) * t,
            from.minZ + (to.minZ - from.minZ) * t, from.maxX + (to.maxX - from.maxX) * t,
            from.maxY + (to.maxY - from.maxY) * t, from.maxZ + (to.maxZ - from.maxZ) * t);
    }
}
