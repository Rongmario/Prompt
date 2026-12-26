/*
 * Copyright (c) 2026 Claude Fable 5.2 / Opus 5.5/5.6, Rongmario
 * SPDX-License-Identifier: MIT
 */

package zone.rong.prompt.client;

import net.minecraft.block.state.IBlockState;
import net.minecraft.util.EnumFacing;
import net.minecraftforge.fml.relauncher.Side;
import net.minecraftforge.fml.relauncher.SideOnly;
import org.joml.Quaternionf;
import zone.rong.prompt.backport.render.BlockEntityRenderer;
import zone.rong.prompt.backport.render.MultiBufferSource;
import zone.rong.prompt.backport.render.PoseStack;
import zone.rong.prompt.backport.render.SuperByteBufferCache;
import zone.rong.prompt.content.logistics.packagePort.postbox.PostboxBlock;
import zone.rong.prompt.content.logistics.packagePort.postbox.PostboxBlockEntity;

/** The flag on the side of a postbox, which wiggles as it goes up. */
@SideOnly(Side.CLIENT)
public final class PostboxRenderer extends BlockEntityRenderer<PostboxBlockEntity> {

    @Override
    public void render(PostboxBlockEntity postbox, float partialTick, PoseStack pose,
                       MultiBufferSource buffer, int packedLight, int packedOverlay) {
        IBlockState state = postbox.getBlockState();
        if (!(state.getBlock() instanceof PostboxBlock)) {
            return;
        }
        float value = postbox.flag.getValue(partialTick);
        float progress = (float) Math.pow(Math.min(value * 5, 1), 2);
        if (postbox.flag.getChaseTarget() > 0 && !postbox.flag.settled() && progress == 1) {
            float wiggle = (value - 0.2F) / 0.8F;
            progress += (float) ((Math.sin(wiggle * 2 * Math.PI * 4) / 8) / Math.max(1, 8 * wiggle));
        }

        EnumFacing facing = state.getValue(PostboxBlock.FACING);
        pose.pushPose();
        pose.translate(0.5F, 0.5F, 0.5F);
        pose.mulPose(new Quaternionf()
            .rotationY((float) Math.toRadians(180 - facing.getHorizontalAngle())));
        pose.translate(-0.5F, -0.5F, -0.5F);
        pose.translate(0, 10 / 16.0F, 2 / 16.0F);
        pose.mulPose(new Quaternionf().rotationX((float) Math.toRadians(-progress * 90)));
        pose.translate(0, -10 / 16.0F, -2 / 16.0F);
        SuperByteBufferCache.partial(AllPartialModels.POSTBOX_FLAG)
            .light(packedLight)
            .renderInto(pose, buffer.getBuffer(PromptRenderTypes.BLOCK_CUTOUT_LIT));
        pose.popPose();
    }
}
