/*
 * Copyright (c) 2026 Rongmario
 * SPDX-License-Identifier: LGPL-3.0-only
 */

package zone.rong.prompt.client;

import net.minecraft.util.EnumFacing;
import net.minecraftforge.fml.relauncher.Side;
import net.minecraftforge.fml.relauncher.SideOnly;
import org.joml.Quaternionf;
import zone.rong.prompt.backport.render.BlockEntityRenderer;
import zone.rong.prompt.backport.render.ModelBuffer;
import zone.rong.prompt.backport.render.MultiBufferSource;
import zone.rong.prompt.backport.render.PoseStack;
import zone.rong.prompt.content.kinetics.base.DirectionalKineticBlock;
import zone.rong.prompt.content.kinetics.waterwheel.WaterWheelBlockEntity;

/**
 * Draws the turning wheel. The housing it sits in is an ordinary block model the chunk renderer
 * handles, so only the wheel comes from here.
 *
 * <p>Create swaps the wheel's plank and log textures for the material it was built from. Prompt
 * bakes one wheel in oak, because the material needs a block tag and tags are Cleanroom's to
 * own. See {@code docs/divergences.md}.
 */
@SideOnly(Side.CLIENT)
public final class WaterWheelRenderer extends BlockEntityRenderer<WaterWheelBlockEntity> {

    @Override
    public void render(WaterWheelBlockEntity blockEntity, float partialTick, PoseStack pose,
                       MultiBufferSource buffer, int packedLight, int packedOverlay) {
        EnumFacing facing = blockEntity.getBlockState().getValue(DirectionalKineticBlock.FACING);
        float angle = KineticBlockEntityRenderer.angle(blockEntity, partialTick, blockEntity.getSpeed());

        pose.pushPose();
        pose.translate(0.5F, 0.5F, 0.5F);
        // The wheel is modelled standing on the Y axis, so it is first laid onto the block's own.
        pose.mulPose(faceVertical(facing).rotateY(radians(angle)));
        pose.translate(-0.5F, -0.5F, -0.5F);

        ModelBuffer.emit(AllPartialModels.WATER_WHEEL.get(), pose,
            buffer.getBuffer(PromptRenderTypes.BLOCK_CUTOUT_LIT), packedLight, packedOverlay);

        pose.popPose();
    }

    private static Quaternionf faceVertical(EnumFacing facing) {
        return switch (facing.getAxis()) {
            case X -> new Quaternionf().rotateZ(radians(90));
            case Y -> new Quaternionf();
            case Z -> new Quaternionf().rotateX(radians(90));
        };
    }

    private static float radians(float degrees) {
        return (float) Math.toRadians(degrees);
    }

    @Override
    public boolean shouldRenderOffScreen(WaterWheelBlockEntity blockEntity) {
        return true;
    }
}
