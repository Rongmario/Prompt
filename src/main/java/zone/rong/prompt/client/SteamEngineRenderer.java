/*
 * Copyright (c) 2026 Claude Fable 5.2 / Opus 5.5/5.6, Rongmario
 * SPDX-License-Identifier: MIT
 */

package zone.rong.prompt.client;

import net.minecraft.util.EnumFacing;
import net.minecraft.util.math.MathHelper;
import net.minecraftforge.fml.relauncher.Side;
import net.minecraftforge.fml.relauncher.SideOnly;
import org.joml.Quaternionf;
import zone.rong.prompt.backport.render.BlockEntityRenderer;
import zone.rong.prompt.backport.render.ModelBuffer;
import zone.rong.prompt.backport.render.MultiBufferSource;
import zone.rong.prompt.backport.render.PoseStack;
import zone.rong.prompt.backport.render.VertexConsumer;
import zone.rong.prompt.content.kinetics.steamEngine.SteamEngineBlock;
import zone.rong.prompt.content.kinetics.steamEngine.SteamEngineBlockEntity;
import zone.rong.prompt.foundation.utility.AngleHelper;

/** Works an engine's piston, linkage and connecting rod in step with the shaft it turns. */
@SideOnly(Side.CLIENT)
public final class SteamEngineRenderer extends BlockEntityRenderer<SteamEngineBlockEntity> {

    @Override
    public void render(SteamEngineBlockEntity engine, float partialTick, PoseStack pose,
                       MultiBufferSource buffer, int packedLight, int packedOverlay) {
        Float target = engine.getCrankAngle(partialTick);
        if (target == null) {
            return;
        }
        float angle = (float) Math.toRadians(target);
        EnumFacing facing = engine.getBlockState().getValue(SteamEngineBlock.FACING);
        EnumFacing.Axis shaft = engine.getShaftAxis();
        boolean rolled = facing.getAxis().isHorizontal() && shaft == EnumFacing.Axis.Y
            || facing.getAxis().isVertical() && shaft == EnumFacing.Axis.Z;

        float sine = MathHelper.sin(angle);
        float cosine = MathHelper.cos(angle);
        float crank = 6 / 16.0F;
        float rod = 14 / 16.0F;
        float piston = crank * sine - MathHelper.sqrt(rod * rod - crank * crank * cosine * cosine);
        float tilt = (float) Math.acos(MathHelper.clamp(Math.abs(piston - crank * sine) / rod, -1, 1))
            * (cosine >= 0 ? 1 : -1);

        pose.pushPose();
        pose.translate(0.5F, 0.5F, 0.5F);
        pose.mulPose(new Quaternionf()
            .rotateY((float) Math.toRadians(AngleHelper.horizontalAngle(facing)))
            .rotateX((float) Math.toRadians(AngleHelper.verticalAngle(facing) + 90))
            .rotateY(rolled ? (float) -Math.PI / 2 : 0));
        pose.translate(-0.5F, -0.5F, -0.5F);
        VertexConsumer consumer = buffer.getBuffer(PromptRenderTypes.BLOCK_CUTOUT_LIT);

        pose.pushPose();
        pose.translate(0, piston + 20 / 16.0F, 0);
        ModelBuffer.emit(AllPartialModels.ENGINE_PISTON.get(), pose, consumer, packedLight, packedOverlay);
        pose.popPose();

        pose.pushPose();
        pose.translate(0, 1 + piston + 20 / 16.0F + 4 / 16.0F, 0.5F);
        pose.mulPose(new Quaternionf().rotateX(tilt));
        pose.translate(0, -4 / 16.0F, -0.5F);
        ModelBuffer.emit(AllPartialModels.ENGINE_LINKAGE.get(), pose, consumer, packedLight, packedOverlay);
        pose.popPose();

        pose.translate(0.5F, 2.5F, 0.5F);
        pose.mulPose(new Quaternionf().rotateX((float) (-angle - Math.PI / 2)));
        pose.translate(-0.5F, -0.5F, -0.5F);
        ModelBuffer.emit(AllPartialModels.ENGINE_CONNECTOR.get(), pose, consumer, packedLight, packedOverlay);
        pose.popPose();
    }
}
