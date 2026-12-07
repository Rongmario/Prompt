/*
 * Copyright (c) 2026 Rongmario
 * SPDX-License-Identifier: LGPL-3.0-only
 */

package zone.rong.prompt.client;

import net.minecraft.block.state.IBlockState;
import net.minecraft.util.EnumFacing;
import net.minecraftforge.fml.relauncher.Side;
import net.minecraftforge.fml.relauncher.SideOnly;
import org.joml.Quaternionf;
import zone.rong.prompt.backport.render.BlockEntityRenderer;
import zone.rong.prompt.backport.render.ModelBuffer;
import zone.rong.prompt.backport.render.MultiBufferSource;
import zone.rong.prompt.backport.render.PartialModel;
import zone.rong.prompt.backport.render.PoseStack;
import zone.rong.prompt.content.kinetics.base.DirectionalKineticBlock;
import zone.rong.prompt.content.kinetics.crank.HandCrankBlockEntity;
import zone.rong.prompt.content.kinetics.crank.ValveHandleBlock;

/**
 * Draws a crank's base turning with its network and its handle turning on its own, which is what
 * lets the handle keep going for the ten ticks a click is worth.
 *
 * <p>A valve handle is one piece, so only the handle is drawn, and its angle comes from the
 * quarter it was asked to turn rather than from the network.
 */
@SideOnly(Side.CLIENT)
public final class HandCrankRenderer extends BlockEntityRenderer<HandCrankBlockEntity> {

    @Override
    public void render(HandCrankBlockEntity blockEntity, float partialTick, PoseStack pose,
                       MultiBufferSource buffer, int packedLight, int packedOverlay) {
        IBlockState state = blockEntity.getBlockState();
        EnumFacing facing = state.getValue(DirectionalKineticBlock.FACING);

        if (state.getBlock() instanceof ValveHandleBlock valve) {
            // The model stands on the Y axis, like the base below, not along the handle.
            this.draw(pose, buffer, AllPartialModels.valveHandle(valve.getColor()), facing,
                aimUp(facing), blockEntity.getIndependentAngle(partialTick), packedLight, packedOverlay);
            return;
        }

        float speed = blockEntity.getSpeed();
        this.draw(pose, buffer, AllPartialModels.HAND_CRANK_BASE, facing, aimUp(facing),
            speed == 0 ? 0 : KineticBlockEntityRenderer.angle(blockEntity, partialTick, speed),
            packedLight, packedOverlay);
        this.draw(pose, buffer, AllPartialModels.HAND_CRANK_HANDLE, facing, aimNorth(facing),
            blockEntity.getIndependentAngle(partialTick), packedLight, packedOverlay);
    }

    /**
     * The spin is applied after the aim, so the model is first pointed the right way and then
     * turned about the axis it now lies on.
     */
    private void draw(PoseStack pose, MultiBufferSource buffer, PartialModel model, EnumFacing facing,
                      Quaternionf aim, float degrees, int packedLight, int packedOverlay) {
        pose.pushPose();
        pose.translate(0.5F, 0.5F, 0.5F);
        pose.mulPose(KineticBlockEntityRenderer.spin(facing.getAxis(), degrees));
        pose.mulPose(aim);
        pose.translate(-0.5F, -0.5F, -0.5F);

        ModelBuffer.emit(model.get(), pose,
            buffer.getBuffer(PromptRenderTypes.BLOCK_CUTOUT_LIT), packedLight, packedOverlay);

        pose.popPose();
    }

    private static Quaternionf aimUp(EnumFacing facing) {
        return new Quaternionf().rotateTo(0.0F, 1.0F, 0.0F,
            facing.getXOffset(), facing.getYOffset(), facing.getZOffset());
    }

    private static Quaternionf aimNorth(EnumFacing facing) {
        return new Quaternionf().rotateTo(0.0F, 0.0F, -1.0F,
            facing.getXOffset(), facing.getYOffset(), facing.getZOffset());
    }
}
