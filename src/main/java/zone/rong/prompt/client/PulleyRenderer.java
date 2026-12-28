/*
 * Copyright (c) 2026 Claude Fable 5.2 / Opus 5.5/5.6, Rongmario
 * SPDX-License-Identifier: MIT
 */

package zone.rong.prompt.client;

import net.minecraft.block.state.IBlockState;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.block.model.IBakedModel;
import net.minecraft.util.EnumFacing;
import net.minecraft.util.math.BlockPos;
import net.minecraftforge.fml.relauncher.Side;
import net.minecraftforge.fml.relauncher.SideOnly;
import org.joml.Quaternionf;
import zone.rong.prompt.AllBlocks;
import zone.rong.prompt.backport.render.BlockEntityRenderer;
import zone.rong.prompt.backport.render.ModelBuffer;
import zone.rong.prompt.backport.render.MultiBufferSource;
import zone.rong.prompt.backport.render.PoseStack;
import zone.rong.prompt.backport.render.SpriteShift;
import zone.rong.prompt.backport.render.VertexConsumer;
import zone.rong.prompt.content.contraptions.pulley.PulleyBlockEntity;
import zone.rong.prompt.content.kinetics.base.HorizontalAxisKineticBlock;
import zone.rong.prompt.foundation.utility.AngleHelper;
import zone.rong.prompt.infrastructure.config.KineticsConfig;

/**
 * The rope hanging under a pulley, and the coil it is paid out from.
 *
 * <p>The rope is drawn from the renderer rather than placed as blocks while the pulley runs, so
 * only the coil's own scroll and the segment positions move. Each segment is lit where it hangs,
 * because the column reaches well past the pulley's own block.
 */
@SideOnly(Side.CLIENT)
public final class PulleyRenderer extends BlockEntityRenderer<PulleyBlockEntity> {

    /** Create's own figure, which puts the coil's seam under the rope rather than beside it. */
    private static final float COIL_SEAM = 3.0F / 16.0F;

    @Override
    public void render(PulleyBlockEntity blockEntity, float partialTick, PoseStack pose,
                       MultiBufferSource buffer, int packedLight, int packedOverlay) {
        EnumFacing.Axis axis = blockEntity.getBlockState()
            .getValue(HorizontalAxisKineticBlock.HORIZONTAL_AXIS);
        float offset = blockEntity.getInterpolatedOffset(partialTick);
        VertexConsumer consumer = buffer.getBuffer(PromptRenderTypes.BLOCK_CUTOUT_LIT);

        this.renderCoil(axis, offset, pose, buffer, packedLight, packedOverlay);

        if (!blockEntity.running && offset != 0) {
            return;
        }

        BlockPos pos = blockEntity.getPos();
        IBakedModel magnet = offset > 0.25F ? blockModel(AllBlocks.PULLEY_MAGNET.getDefaultState())
            : AllPartialModels.ROPE_HALF_MAGNET.get();
        this.renderAt(blockEntity, magnet, offset, pos, pose, consumer, packedOverlay);

        // A half segment covers the gap when the magnet sits between two whole blocks.
        float fraction = offset % 1;
        if (offset > 0.75F && (fraction < 0.25F || fraction > 0.75F)) {
            this.renderAt(blockEntity, AllPartialModels.ROPE_HALF.get(),
                fraction > 0.75F ? fraction - 1 : fraction, pos, pose, consumer, packedOverlay);
        }

        if (!blockEntity.running) {
            return;
        }
        IBakedModel rope = blockModel(AllBlocks.ROPE.getDefaultState());
        for (int i = 0; i < offset - 1.25F; i++) {
            this.renderAt(blockEntity, rope, offset - i - 1, pos, pose, consumer, packedOverlay);
        }
    }

    private void renderCoil(EnumFacing.Axis axis, float offset, PoseStack pose,
                            MultiBufferSource buffer, int packedLight, int packedOverlay) {
        EnumFacing facing = EnumFacing.getFacingFromAxis(EnumFacing.AxisDirection.POSITIVE, axis);

        pose.pushPose();
        pose.translate(0.5F, 0.5F, 0.5F);
        pose.mulPose(new Quaternionf()
            .rotateY(AngleHelper.rad(AngleHelper.horizontalAngle(facing)))
            .rotateX(AngleHelper.rad(AngleHelper.verticalAngle(facing) + 90.0F)));
        pose.translate(-0.5F, -0.5F, -0.5F);
        SpriteShift shift = AllSpriteShifts.ROPE_PULLEY_COIL;
        VertexConsumer consumer = buffer.getBuffer(PromptRenderTypes.sheet(shift.sheetTexture()));
        ModelBuffer.emit(AllPartialModels.ROPE_COIL.get(), pose, consumer, packedLight,
            packedOverlay, 0xFFFFFFFF, shift.scrolling(coilScroll(offset)));
        pose.popPose();
    }

    /** How far the coil's texture has wound on, as a fraction of its own sprite. */
    private static float coilScroll(float offset) {
        if (offset == 0) {
            return 0;
        }
        double wound = offset / 2 + COIL_SEAM;
        return (float) -(wound - Math.floor(wound * -2) / 2);
    }

    private void renderAt(PulleyBlockEntity blockEntity, IBakedModel model, float offset,
                          BlockPos pulleyPos, PoseStack pose, VertexConsumer consumer,
                          int packedOverlay) {
        BlockPos actual = pulleyPos.down((int) offset);
        int light = blockEntity.getWorld().getCombinedLight(actual, 0);

        pose.pushPose();
        pose.translate(0.0F, -offset, 0.0F);
        ModelBuffer.emit(model, pose, consumer, light, packedOverlay);
        pose.popPose();
    }

    private static IBakedModel blockModel(IBlockState state) {
        return Minecraft.getMinecraft().getBlockRendererDispatcher().getModelForState(state);
    }

    @Override
    public boolean shouldRenderOffScreen(PulleyBlockEntity blockEntity) {
        return true;
    }

    @Override
    public int getViewDistance() {
        return KineticsConfig.MAX_ROPE_LENGTH;
    }
}
