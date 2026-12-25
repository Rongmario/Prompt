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
import zone.rong.prompt.backport.render.PoseStack;
import zone.rong.prompt.backport.render.SuperByteBufferCache;
import zone.rong.prompt.content.kinetics.crafter.MechanicalCrafterBlock;
import zone.rong.prompt.content.kinetics.crafter.MechanicalCrafterBlockEntity;
import zone.rong.prompt.foundation.utility.AngleHelper;
import zone.rong.prompt.foundation.utility.Pointing;

/**
 * The crafter's cog, its lid, and the arrow showing where it passes its items.
 *
 * <p>Create animates the belt and the lid while a chain runs, and draws the gathered grid on the
 * face. Prompt draws both parts still.
 */
@SideOnly(Side.CLIENT)
public final class MechanicalCrafterRenderer
    extends BlockEntityRenderer<MechanicalCrafterBlockEntity> {

    @Override
    public void render(MechanicalCrafterBlockEntity blockEntity, float partialTick, PoseStack pose,
                       MultiBufferSource buffer, int packedLight, int packedOverlay) {
        IBlockState state = blockEntity.getBlockState();
        if (!(state.getBlock() instanceof MechanicalCrafterBlock)) {
            return;
        }
        EnumFacing facing = state.getValue(MechanicalCrafterBlock.HORIZONTAL_FACING);
        KineticBlockEntityRenderer.renderRotating(
            SuperByteBufferCache.partialFacingVertical(AllPartialModels.SHAFTLESS_COGWHEEL, facing),
            blockEntity, facing.getAxis(),
            KineticBlockEntityRenderer.angle(blockEntity, partialTick, blockEntity.getSpeed()), pose,
            buffer.getBuffer(PromptRenderTypes.BLOCK_CUTOUT_LIT), packedLight);

        Pointing pointing = state.getValue(MechanicalCrafterBlock.POINTING);

        pose.pushPose();
        pose.translate(0.5F, 0.5F, 0.5F);
        pose.mulPose(new Quaternionf()
            .rotateY(AngleHelper.rad(AngleHelper.horizontalAngle(facing)))
            .rotateZ(AngleHelper.rad(pointing.getXRotation())));
        pose.translate(-0.5F, -0.5F, -0.5F);
        MechanicalCrafterBlockEntity.Phase phase = blockEntity.phase;
        if ((blockEntity.covered || phase != MechanicalCrafterBlockEntity.Phase.IDLE)
            && phase != MechanicalCrafterBlockEntity.Phase.CRAFTING
            && phase != MechanicalCrafterBlockEntity.Phase.INSERTING) {
            ModelBuffer.emit(AllPartialModels.MECHANICAL_CRAFTER_LID.get(), pose,
                buffer.getBuffer(PromptRenderTypes.BLOCK_CUTOUT_LIT), packedLight, packedOverlay);
        }
        ModelBuffer.emit(AllPartialModels.MECHANICAL_CRAFTER_ARROW.get(), pose,
            buffer.getBuffer(PromptRenderTypes.BLOCK_CUTOUT_LIT), packedLight, packedOverlay);
        ModelBuffer.emit(AllPartialModels.MECHANICAL_CRAFTER_BELT.get(), pose,
            buffer.getBuffer(PromptRenderTypes.BLOCK_CUTOUT_LIT), packedLight, packedOverlay);
        pose.popPose();
    }
}
