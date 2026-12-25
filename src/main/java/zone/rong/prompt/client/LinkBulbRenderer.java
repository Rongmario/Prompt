/*
 * Copyright (c) 2026 Claude Fable 5.2 / Opus 5.5/5.6, Rongmario
 * SPDX-License-Identifier: MIT
 */

package zone.rong.prompt.client;

import net.minecraft.block.state.IBlockState;
import net.minecraft.util.math.MathHelper;
import net.minecraftforge.fml.relauncher.Side;
import net.minecraftforge.fml.relauncher.SideOnly;
import org.joml.Quaternionf;
import zone.rong.prompt.backport.render.BlockEntityRenderer;
import zone.rong.prompt.backport.render.ModelBuffer;
import zone.rong.prompt.backport.render.MultiBufferSource;
import zone.rong.prompt.backport.render.PoseStack;
import zone.rong.prompt.content.redstone.displayLink.DisplayLinkBlock;
import zone.rong.prompt.content.redstone.displayLink.DisplayLinkBlockEntity;
import zone.rong.prompt.foundation.utility.AngleHelper;

/**
 * The link's bulb, lit for a moment on every transfer.
 */
@SideOnly(Side.CLIENT)
public final class LinkBulbRenderer extends BlockEntityRenderer<DisplayLinkBlockEntity> {

    private static final int FULL_BRIGHT = 0xF000F0;

    @Override
    public void render(DisplayLinkBlockEntity blockEntity, float partialTick, PoseStack pose,
                       MultiBufferSource buffer, int packedLight, int packedOverlay) {
        float glow = blockEntity.getGlow(partialTick);
        if (glow < 0.125F) {
            return;
        }
        IBlockState state = blockEntity.getBlockState();
        if (!(state.getBlock() instanceof DisplayLinkBlock)) {
            return;
        }
        glow = MathHelper.clamp((float) (1 - 2 * Math.pow(glow - 0.75F, 2)), -1.0F, 1.0F);

        net.minecraft.util.EnumFacing face = state.getValue(DisplayLinkBlock.FACING);
        pose.pushPose();
        pose.translate(0.5F, 0.5F, 0.5F);
        pose.mulPose(new Quaternionf()
            .rotateY(AngleHelper.rad(AngleHelper.horizontalAngle(face) + 180))
            .rotateX(AngleHelper.rad(-AngleHelper.verticalAngle(face) - 90)));
        pose.translate(-0.5F, -0.5F, -0.5F);
        ModelBuffer.emit(AllPartialModels.DISPLAY_LINK_GLOW.get(), pose,
            buffer.getBuffer(PromptRenderTypes.BLOCK_TRANSLUCENT_LIT), FULL_BRIGHT,
            packedOverlay);
        pose.popPose();
    }
}
