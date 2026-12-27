/*
 * Copyright (c) 2026 Claude Fable 5.2 / Opus 5.5/5.6, Rongmario
 * SPDX-License-Identifier: MIT
 */

package zone.rong.prompt.client;

import net.minecraft.block.BlockDoor;
import net.minecraft.block.state.IBlockState;
import net.minecraft.util.EnumFacing;
import net.minecraft.util.math.MathHelper;
import net.minecraftforge.fml.relauncher.Side;
import net.minecraftforge.fml.relauncher.SideOnly;
import zone.rong.prompt.backport.render.BlockEntityRenderer;
import zone.rong.prompt.backport.render.MultiBufferSource;
import zone.rong.prompt.backport.render.PartialModel;
import zone.rong.prompt.backport.render.PoseStack;
import zone.rong.prompt.backport.render.SuperByteBuffer;
import zone.rong.prompt.backport.render.SuperByteBufferCache;
import zone.rong.prompt.backport.render.VertexConsumer;
import zone.rong.prompt.content.decoration.palettes.MetalDoorBlock;
import zone.rong.prompt.content.decoration.slidingDoor.SlidingDoorBlockEntity;
import zone.rong.prompt.foundation.utility.AngleHelper;

/** Draws a door on its way into the frame, and while it stays there. */
@SideOnly(Side.CLIENT)
public final class SlidingDoorRenderer extends BlockEntityRenderer<SlidingDoorBlockEntity> {

    @Override
    public void render(SlidingDoorBlockEntity blockEntity, float partialTick, PoseStack pose,
                       MultiBufferSource buffer, int packedLight, int packedOverlay) {
        IBlockState state = blockEntity.getBlockState();
        if (state.getBlock() instanceof MetalDoorBlock && blockEntity.drawsItself()) {
            draw(state.getActualState(blockEntity.getWorld(), blockEntity.getPos()),
                blockEntity.animation.getValue(partialTick), pose, buffer, packedLight);
        }
    }

    /** Both halves of a door, {@code value} of the way open. The state is the lower half's actual one. */
    public static void draw(IBlockState state, float value, PoseStack pose, MultiBufferSource buffer,
                            int packedLight) {
        VertexConsumer consumer = buffer.getBuffer(PromptRenderTypes.BLOCK_CUTOUT_LIT);
        EnumFacing facing = state.getValue(BlockDoor.FACING);
        boolean rightHinge = state.getValue(BlockDoor.HINGE) == BlockDoor.EnumHingePosition.RIGHT;
        // The leaf first steps out of the frame's plane, then runs along it.
        float step = MathHelper.clamp(value * 10, 0, 1) / 32;

        PartialModel[] leaves = AllPartialModels.FOLDING_DOORS.get(state.getBlock().getRegistryName().getPath());
        if (leaves != null) {
            float turn = rightHinge ? -1 : 1;
            float fold = value * value;
            float yaw = AngleHelper.rad(AngleHelper.horizontalAngle(facing.rotateY()));
            for (int leaf = 0; leaf < 2; leaf++) {
                SuperByteBuffer partial = SuperByteBufferCache.partial(leaves[rightHinge ? 1 - leaf : leaf])
                    .translate(facing.getXOffset() * step, -1 / 512.0F, facing.getZOffset() * step)
                    .rotateCentered(yaw, EnumFacing.Axis.Y);
                if (rightHinge) {
                    partial.translate(0, 0, 1);
                }
                partial.rotate(AngleHelper.rad(91 * turn * fold), EnumFacing.Axis.Y);
                if (leaf == 1) {
                    partial.translate(0, 0, turn / 2)
                        .rotate(AngleHelper.rad(-181 * turn * fold), EnumFacing.Axis.Y);
                }
                if (rightHinge) {
                    partial.translate(0, 0, -0.5F);
                }
                partial.light(packedLight).renderInto(pose, consumer);
            }
            return;
        }

        EnumFacing along = rightHinge ? facing.rotateY() : facing.rotateYCCW();
        float slide = value * value * 13 / 16;
        IBlockState shut = state.withProperty(BlockDoor.OPEN, false).withProperty(MetalDoorBlock.VISIBLE, true);
        for (BlockDoor.EnumDoorHalf half : BlockDoor.EnumDoorHalf.values()) {
            SuperByteBufferCache.block(shut.withProperty(BlockDoor.HALF, half))
                .translate(along.getXOffset() * slide + facing.getXOffset() * step,
                    half == BlockDoor.EnumDoorHalf.UPPER ? 1 - 1 / 512.0F : 0,
                    along.getZOffset() * slide + facing.getZOffset() * step)
                .light(packedLight)
                .renderInto(pose, consumer);
        }
    }
}
