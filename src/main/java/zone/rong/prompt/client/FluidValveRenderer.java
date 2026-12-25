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
import zone.rong.prompt.backport.render.ModelBuffer;
import zone.rong.prompt.backport.render.MultiBufferSource;
import zone.rong.prompt.backport.render.PartialModel;
import zone.rong.prompt.backport.render.PoseStack;
import zone.rong.prompt.content.fluids.valve.FluidValveBlock;
import zone.rong.prompt.content.fluids.valve.FluidValveBlockEntity;
import zone.rong.prompt.foundation.utility.AngleHelper;

/**
 * The shaft through a valve, and the pointer on its dial. The pointer lies along the pipe while the
 * valve is open and across it while shut.
 */
@SideOnly(Side.CLIENT)
public final class FluidValveRenderer extends BlockEntityRenderer<FluidValveBlockEntity> {

    @Override
    public void render(FluidValveBlockEntity blockEntity, float partialTick, PoseStack pose,
                       MultiBufferSource buffer, int packedLight, int packedOverlay) {
        IBlockState state = blockEntity.getBlockState();
        EnumFacing facing = state.getValue(FluidValveBlock.FACING);
        EnumFacing.Axis pipe = FluidValveBlock.getPipeAxis(state);
        EnumFacing.Axis shaft = ((FluidValveBlock) state.getBlock()).getRotationAxis(state);

        Quaternionf turned = KineticBlockEntityRenderer.spin(shaft, KineticBlockEntityRenderer
            .angle(blockEntity, partialTick, blockEntity.getSpeed()));
        if (shaft != EnumFacing.Axis.Y) {
            // The shaft model stands on Y.
            turned.mul(KineticBlockEntityRenderer.spin(
                shaft == EnumFacing.Axis.X ? EnumFacing.Axis.Z : EnumFacing.Axis.X, 90.0F));
        }
        emit(AllPartialModels.SHAFT, turned, pose, buffer, packedLight, packedOverlay);

        boolean twisted = pipe == EnumFacing.Axis.Y || shaft == EnumFacing.Axis.X;
        emit(AllPartialModels.FLUID_VALVE_POINTER, new Quaternionf()
            .rotateY(AngleHelper.rad(AngleHelper.horizontalAngle(facing)))
            .rotateX(AngleHelper.rad(facing.getAxis() != EnumFacing.Axis.Y ? 90
                : facing == EnumFacing.UP ? 0 : 180))
            .rotateY(AngleHelper.rad((twisted ? 90 : 0)
                - 90 * blockEntity.getPointer(partialTick))),
            pose, buffer, packedLight, packedOverlay);
    }

    private static void emit(PartialModel model, Quaternionf rotation, PoseStack pose,
                             MultiBufferSource buffer, int packedLight, int packedOverlay) {
        pose.pushPose();
        pose.translate(0.5F, 0.5F, 0.5F);
        pose.mulPose(rotation);
        pose.translate(-0.5F, -0.5F, -0.5F);
        ModelBuffer.emit(model.get(), pose, buffer.getBuffer(PromptRenderTypes.BLOCK_CUTOUT_LIT),
            packedLight, packedOverlay);
        pose.popPose();
    }
}
