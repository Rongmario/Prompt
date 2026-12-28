/*
 * Copyright (c) 2026 Claude Fable 5.2 / Opus 5.5/5.6, Rongmario
 * SPDX-License-Identifier: MIT
 */

package zone.rong.prompt.client;

import net.minecraft.block.state.IBlockState;
import net.minecraft.util.EnumFacing;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.MathHelper;
import net.minecraft.util.math.Vec3d;
import net.minecraftforge.fml.relauncher.Side;
import net.minecraftforge.fml.relauncher.SideOnly;
import org.joml.Quaternionf;
import zone.rong.prompt.AllBlocks;
import zone.rong.prompt.backport.render.BlockEntityRenderer;
import zone.rong.prompt.backport.render.MultiBufferSource;
import zone.rong.prompt.backport.render.PoseStack;
import zone.rong.prompt.backport.render.SuperByteBuffer;
import zone.rong.prompt.backport.render.SuperByteBufferCache;
import zone.rong.prompt.content.kinetics.belt.BeltBlock;
import zone.rong.prompt.content.schematics.cannon.LaunchedItem;
import zone.rong.prompt.content.schematics.cannon.SchematicannonBlockEntity;

/** The barrel, turned at its target, and the blocks in flight. */
@SideOnly(Side.CLIENT)
public class SchematicannonRenderer extends BlockEntityRenderer<SchematicannonBlockEntity> {

    @Override
    public void render(SchematicannonBlockEntity cannon, float partialTick, PoseStack pose, MultiBufferSource buffer,
                       int packedLight, int packedOverlay) {
        BlockPos pos = cannon.getPos();
        for (LaunchedItem item : cannon.flyingBlocks) {
            if (item.ticksRemaining > 0) {
                flight(item, pos, partialTick, pose, buffer, packedLight);
            }
        }

        double yaw = cannon.defaultYaw;
        double pitch = 40;
        BlockPos target = cannon.target;
        if (target != null) {
            BlockPos from = cannon.previousTarget != null ? cannon.previousTarget : target;
            double dx = from.getX() + (target.getX() - from.getX()) * partialTick - pos.getX();
            double dy = from.getY() + (target.getY() - from.getY()) * partialTick - pos.getY();
            double dz = from.getZ() + (target.getZ() - from.getZ()) * partialTick - pos.getZ();
            yaw = Math.toDegrees(MathHelper.atan2(dx, dz));
            double distance = Math.sqrt(dx * dx + dz * dz);
            pitch = Math.toDegrees(MathHelper.atan2(distance, dy * 3 + distance * 2)) + 10;
        }
        double recoil = 0;
        for (LaunchedItem item : cannon.flyingBlocks) {
            double since = item.ticksRemaining + 1 - partialTick - item.totalTicks + 10;
            if (item.ticksRemaining > 0) {
                recoil = Math.max(recoil, since);
            }
        }

        SuperByteBuffer connector = SuperByteBufferCache.partial(AllPartialModels.SCHEMATICANNON_CONNECTOR);
        connector.translate(0.5F, 0, 0.5F);
        connector.rotate((float) Math.toRadians(yaw + 90), EnumFacing.Axis.Y);
        connector.translate(-0.5F, 0, -0.5F);
        connector.light(packedLight).renderInto(pose, buffer.getBuffer(PromptRenderTypes.BLOCK_CUTOUT_LIT));

        SuperByteBuffer pipe = SuperByteBufferCache.partial(AllPartialModels.SCHEMATICANNON_PIPE);
        pipe.translate(0.5F, 15 / 16.0F, 0.5F);
        pipe.rotate((float) Math.toRadians(yaw + 90), EnumFacing.Axis.Y);
        pipe.rotate((float) Math.toRadians(pitch), EnumFacing.Axis.Z);
        pipe.translate(-0.5F, -15 / 16.0F, -0.5F);
        pipe.translate(0, (float) (-recoil / 100), 0);
        pipe.light(packedLight).renderInto(pose, buffer.getBuffer(PromptRenderTypes.BLOCK_CUTOUT_LIT));
    }

    /** A small tumbling copy of the block, following a curve from the muzzle to its place. */
    private static void flight(LaunchedItem item, BlockPos pos, float partialTick, PoseStack pose,
                               MultiBufferSource buffer, int light) {
        Vec3d reach = new Vec3d(item.target.subtract(pos.up()));
        double throwHeight = reach.length() * 0.6D + reach.y;
        Vec3d muzzle = reach.add(0, throwHeight, 0).normalize().scale(2);
        Vec3d distance = reach.subtract(muzzle);
        float t = (item.totalTicks - (item.ticksRemaining + 1 - partialTick)) / item.totalTicks;
        double height = 2 * (1 - t) * t * throwHeight + t * t * distance.y;

        pose.pushPose();
        pose.translate(muzzle.x + distance.x * t + 0.5D, muzzle.y + height + 1.5D, muzzle.z + distance.z * t + 0.5D);
        pose.translate(0.125F, 0.125F, 0.125F);
        pose.mulPose(new Quaternionf().rotateY((float) (Math.PI * 2 * t)).rotateX((float) (Math.PI * 2 * t)));
        pose.translate(-0.125F, -0.125F, -0.125F);
        pose.scale(0.3F, 0.3F, 0.3F);
        if (item.blocks.isEmpty()) {
            pose.translate(0.5F, 0.5F, 0.5F);
            DepotRenderer.drawItem(pose, item.icon, light);
            pose.popPose();
            return;
        }
        IBlockState state = item.blocks.get(0).state();
        // A belt has no block model of its own.
        if (state.getBlock() instanceof BeltBlock) {
            state = AllBlocks.SHAFT.getDefaultState();
        }
        SuperByteBufferCache.block(state).light(light)
            .renderInto(pose, buffer.getBuffer(PromptRenderTypes.BLOCK_CUTOUT_LIT));
        pose.popPose();
    }

    @Override
    public int getViewDistance() {
        return 128;
    }
}
