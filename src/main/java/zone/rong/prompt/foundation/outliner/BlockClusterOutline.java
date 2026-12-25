/*
 * Copyright (c) 2026 Claude Fable 5.2 / Opus 5.5/5.6, Rongmario
 * SPDX-License-Identifier: MIT
 */

package zone.rong.prompt.foundation.outliner;

import java.util.HashMap;
import java.util.HashSet;
import java.util.Map;
import java.util.Set;

import net.minecraft.util.EnumFacing;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Vec3d;
import net.minecraftforge.fml.relauncher.Side;
import net.minecraftforge.fml.relauncher.SideOnly;
import zone.rong.prompt.backport.render.MultiBufferSource;
import zone.rong.prompt.backport.render.PoseStack;
import zone.rong.prompt.backport.render.VertexConsumer;

/** The outer faces and edges of a set of blocks, drawn as one shape. */
@SideOnly(Side.CLIENT)
class BlockClusterOutline extends Outline {

    private BlockPos anchor;
    /** Faces and edges are stored from the anchor, keyed by the block whose minimum corner they sit on. */
    private final Map<Entry, EnumFacing.AxisDirection> faces = new HashMap<>();
    private final Set<Entry> edges = new HashSet<>();

    BlockClusterOutline(Iterable<BlockPos> positions) {
        positions.forEach(this::include);
    }

    private void include(BlockPos pos) {
        if (this.anchor == null) {
            this.anchor = pos.toImmutable();
        }
        BlockPos local = pos.subtract(this.anchor);
        for (EnumFacing.Axis axis : EnumFacing.Axis.values()) {
            EnumFacing positive =
                EnumFacing.getFacingFromAxis(EnumFacing.AxisDirection.POSITIVE, axis);
            for (int offset = 0; offset < 2; offset++) {
                Entry face = new Entry(axis, local.offset(positive, offset));
                // A face two blocks share is inside the shape.
                if (this.faces.remove(face) == null) {
                    this.faces.put(face, offset == 0 ? EnumFacing.AxisDirection.NEGATIVE
                        : EnumFacing.AxisDirection.POSITIVE);
                }
            }
            int x = axis == EnumFacing.Axis.X ? 0 : 1;
            int y = axis == EnumFacing.Axis.Y ? 0 : 1;
            int z = axis == EnumFacing.Axis.Z ? 0 : 1;
            for (int i = 0; i <= x; i++) {
                for (int j = 0; j <= y; j++) {
                    for (int k = 0; k <= z; k++) {
                        Entry edge = new Entry(axis, local.add(i, j, k));
                        if (!this.edges.remove(edge)) {
                            this.edges.add(edge);
                        }
                    }
                }
            }
        }
    }

    @Override
    public void render(PoseStack pose, MultiBufferSource buffers, Vec3d camera, Vec3d eye,
                       float partialTicks) {
        if (this.anchor == null) {
            return;
        }
        pose.pushPose();
        pose.translate(this.anchor.getX() - camera.x, this.anchor.getY() - camera.y,
            this.anchor.getZ() - camera.z);

        if (this.params.faceTexture != null) {
            VertexConsumer consumer = translucent(buffers, this.params.faceTexture, true);
            this.faces.forEach((entry, direction) -> {
                EnumFacing face = EnumFacing.getFacingFromAxis(direction, entry.axis);
                BlockPos pos = direction == EnumFacing.AxisDirection.POSITIVE
                    ? entry.pos.offset(face.getOpposite()) : entry.pos;
                float x = pos.getX() + face.getXOffset() / 128.0F;
                float y = pos.getY() + face.getYOffset() / 128.0F;
                float z = pos.getZ() + face.getZOffset() / 128.0F;
                this.face(pose.last(), consumer, face, x, y, z, x + 1, y + 1, z + 1, 1, 1,
                    this.params.alpha);
            });
        }

        float width = this.params.width();
        if (width != 0) {
            VertexConsumer consumer = solid(buffers);
            float half = width / 2;
            for (Entry edge : this.edges) {
                BlockPos pos = edge.pos;
                this.cuboid(pose.last(), consumer,
                    pos.getX() - half, pos.getY() - half, pos.getZ() - half,
                    pos.getX() + half + (edge.axis == EnumFacing.Axis.X ? 1 : 0),
                    pos.getY() + half + (edge.axis == EnumFacing.Axis.Y ? 1 : 0),
                    pos.getZ() + half + (edge.axis == EnumFacing.Axis.Z ? 1 : 0));
            }
        }
        pose.popPose();
    }

    private record Entry(EnumFacing.Axis axis, BlockPos pos) {}
}
