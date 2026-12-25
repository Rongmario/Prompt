/*
 * Copyright (c) 2026 Claude Fable 5.2 / Opus 5.5/5.6, Rongmario
 * SPDX-License-Identifier: MIT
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
import net.minecraft.block.state.IBlockState;
import zone.rong.prompt.backport.render.PartialModel;
import zone.rong.prompt.content.kinetics.base.DirectionalKineticBlock;
import zone.rong.prompt.content.kinetics.waterwheel.LargeWaterWheelBlock;
import zone.rong.prompt.content.kinetics.waterwheel.WaterWheelBlockEntity;

/**
 * Draws a turning wheel, small or large. The small wheel's housing is an ordinary block model the
 * chunk renderer handles, so only the wheel itself comes from here; the large wheel has no chunk
 * geometry at all.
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
        IBlockState state = blockEntity.getBlockState();
        PartialModel model;
        EnumFacing.Axis axis;
        if (state.getBlock() instanceof LargeWaterWheelBlock) {
            axis = state.getValue(LargeWaterWheelBlock.AXIS);
            model = state.getValue(LargeWaterWheelBlock.EXTENSION)
                ? AllPartialModels.LARGE_WATER_WHEEL_EXTENSION : AllPartialModels.LARGE_WATER_WHEEL;
        } else {
            axis = state.getValue(DirectionalKineticBlock.FACING).getAxis();
            model = AllPartialModels.WATER_WHEEL;
        }
        float angle = KineticBlockEntityRenderer.angle(blockEntity, partialTick, blockEntity.getSpeed());

        pose.pushPose();
        pose.translate(0.5F, 0.5F, 0.5F);
        // The wheel is modelled standing on the Y axis, so it is first laid onto the block's own.
        pose.mulPose(faceVertical(axis).rotateY(radians(angle)));
        pose.translate(-0.5F, -0.5F, -0.5F);

        ModelBuffer.emit(model.get(), pose,
            buffer.getBuffer(PromptRenderTypes.BLOCK_CUTOUT_LIT), packedLight, packedOverlay);

        pose.popPose();
    }

    private static Quaternionf faceVertical(EnumFacing.Axis axis) {
        return switch (axis) {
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
