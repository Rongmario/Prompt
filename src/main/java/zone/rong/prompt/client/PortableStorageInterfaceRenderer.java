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

import zone.rong.prompt.AllBlocks;
import zone.rong.prompt.backport.animation.LerpedFloat;
import zone.rong.prompt.backport.render.BlockEntityRenderer;
import zone.rong.prompt.backport.render.ModelBuffer;
import zone.rong.prompt.backport.render.MultiBufferSource;
import zone.rong.prompt.backport.render.PoseStack;
import zone.rong.prompt.content.contraptions.actors.psi.PortableStorageInterfaceBlock;
import zone.rong.prompt.content.contraptions.actors.psi.PortableStorageInterfaceBlockEntity;
import zone.rong.prompt.content.contraptions.actors.psi.PortableStorageInterfaceMovement;
import zone.rong.prompt.content.contraptions.behaviour.MovementContext;
import zone.rong.prompt.foundation.utility.AngleHelper;

/** The arm and the head it pushes out. The casing is chunk geometry. */
@SideOnly(Side.CLIENT)
public final class PortableStorageInterfaceRenderer
    extends BlockEntityRenderer<PortableStorageInterfaceBlockEntity> {

    @Override
    public void render(PortableStorageInterfaceBlockEntity blockEntity, float partialTick, PoseStack pose,
                       MultiBufferSource buffer, int packedLight, int packedOverlay) {
        draw(blockEntity.getBlockState(), blockEntity.isConnected(),
            blockEntity.getExtensionDistance(partialTick), pose, buffer, packedLight);
    }

    public static void renderInContraption(MovementContext context, PoseStack pose, MultiBufferSource buffer,
                                           float partialTick, int packedLight) {
        LerpedFloat animation = PortableStorageInterfaceMovement.getAnimation(context);
        float progress = animation.getValue(partialTick);
        draw(context.state, animation.settled() && progress > 0, progress, pose, buffer, packedLight);
    }

    private static void draw(IBlockState state, boolean lit, float progress, PoseStack pose,
                             MultiBufferSource buffer, int packedLight) {
        boolean fluids = state.getBlock() == AllBlocks.PORTABLE_FLUID_INTERFACE.get();
        EnumFacing facing = state.getValue(PortableStorageInterfaceBlock.FACING);
        float pitch = facing == EnumFacing.UP ? 0 : facing == EnumFacing.DOWN ? 180 : 90;

        pose.pushPose();
        pose.translate(0.5F, 0.5F, 0.5F);
        pose.mulPose(new Quaternionf().rotateY(AngleHelper.rad(AngleHelper.horizontalAngle(facing))));
        pose.mulPose(new Quaternionf().rotateX(AngleHelper.rad(pitch)));
        pose.translate(-0.5F, -0.5F, -0.5F);

        pose.pushPose();
        pose.translate(0.0F, progress * 0.5F + 0.375F, 0.0F);
        ModelBuffer.emit((fluids
                ? lit ? AllPartialModels.PSI_FLUID_MIDDLE_POWERED : AllPartialModels.PSI_FLUID_MIDDLE
                : lit ? AllPartialModels.PSI_MIDDLE_POWERED : AllPartialModels.PSI_MIDDLE).get(),
            pose, buffer.getBuffer(PromptRenderTypes.BLOCK_CUTOUT_LIT), packedLight, 0);
        pose.popPose();

        pose.translate(0.0F, progress, 0.0F);
        ModelBuffer.emit((fluids ? AllPartialModels.PSI_FLUID_TOP : AllPartialModels.PSI_TOP).get(),
            pose, buffer.getBuffer(PromptRenderTypes.BLOCK_CUTOUT_LIT), packedLight, 0);
        pose.popPose();
    }
}
