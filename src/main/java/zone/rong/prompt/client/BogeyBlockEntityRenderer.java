/*
 * Copyright (c) 2026 Claude Fable 5.2 / Opus 5.5/5.6, Rongmario
 * SPDX-License-Identifier: MIT
 */

package zone.rong.prompt.client;

import javax.annotation.Nullable;

import net.minecraft.block.state.IBlockState;
import net.minecraft.util.EnumFacing;
import net.minecraftforge.fml.relauncher.Side;
import net.minecraftforge.fml.relauncher.SideOnly;
import org.joml.Quaternionf;
import zone.rong.prompt.backport.render.BlockEntityRenderer;
import zone.rong.prompt.backport.render.MultiBufferSource;
import zone.rong.prompt.backport.render.PoseStack;
import zone.rong.prompt.content.trains.bogey.AbstractBogeyBlock;
import zone.rong.prompt.content.trains.bogey.AbstractBogeyBlockEntity;

/**
 * A bogey standing in the world. The models are authored with the track along Z and the frame
 * hanging below its block, which is what the translation here corrects.
 */
@SideOnly(Side.CLIENT)
public final class BogeyBlockEntityRenderer extends BlockEntityRenderer<AbstractBogeyBlockEntity> {

    @Override
    public void render(AbstractBogeyBlockEntity blockEntity, float partialTick, PoseStack pose,
                       MultiBufferSource buffer, int packedLight, int packedOverlay) {
        IBlockState state = blockEntity.getBlockState();
        if (!(state.getBlock() instanceof AbstractBogeyBlock bogey)) {
            return;
        }
        @Nullable BogeyRenderer renderer =
            AllBogeyRenderers.get(blockEntity.getStyle(), bogey.getSize());
        if (renderer == null) {
            return;
        }

        pose.pushPose();
        pose.translate(0.5F, 0.5F, 0.5F);
        if (state.getValue(AbstractBogeyBlock.AXIS) == EnumFacing.Axis.X) {
            pose.mulPose(new Quaternionf().rotateY((float) Math.toRadians(90)));
        }
        pose.translate(0.0F, -1.5F - 1 / 128.0F, 0.0F);
        renderer.render(blockEntity.getBogeyData(), blockEntity.getWheelAngle(partialTick), pose,
            buffer, packedLight, packedOverlay);
        pose.popPose();
    }
}
