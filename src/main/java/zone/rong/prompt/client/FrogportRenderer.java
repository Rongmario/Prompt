/*
 * Copyright (c) 2026 Claude Fable 5.2 / Opus 5.5/5.6, Rongmario
 * SPDX-License-Identifier: MIT
 */

package zone.rong.prompt.client;

import net.minecraft.item.ItemStack;
import net.minecraft.util.math.MathHelper;
import net.minecraft.util.math.Vec3d;
import net.minecraftforge.fml.relauncher.Side;
import net.minecraftforge.fml.relauncher.SideOnly;
import org.joml.Quaternionf;
import zone.rong.prompt.backport.render.BlockEntityRenderer;
import zone.rong.prompt.backport.render.MultiBufferSource;
import zone.rong.prompt.backport.render.PoseStack;
import zone.rong.prompt.backport.render.SuperByteBufferCache;
import zone.rong.prompt.backport.render.VertexConsumer;
import zone.rong.prompt.content.logistics.packagePort.frogport.FrogportBlockEntity;
import zone.rong.prompt.foundation.utility.VecHelper;

/** The frog's body and head, and the tongue that reaches for the chain. */
@SideOnly(Side.CLIENT)
public final class FrogportRenderer extends BlockEntityRenderer<FrogportBlockEntity> {

    @Override
    public void render(FrogportBlockEntity port, float partialTick, PoseStack pose,
                       MultiBufferSource buffer, int packedLight, int packedOverlay) {
        VertexConsumer consumer = buffer.getBuffer(PromptRenderTypes.BLOCK_CUTOUT_LIT);
        boolean animating = port.isAnimationInProgress();
        boolean depositing = port.currentlyDepositing;

        float headPitch = 80;
        float tonguePitch = 0;
        float tongueLength = 0;
        float headModifier;
        Vec3d diff = Vec3d.ZERO;

        Vec3d target = port.targetLocation();
        if (target != null) {
            diff = target.subtract(0, animating && depositing ? 0 : 0.75D, 0)
                .subtract(VecHelper.getCenterOf(port.getPos()));
            tonguePitch = (float) Math.toDegrees(MathHelper.atan2(diff.y,
                Math.sqrt(diff.x * diff.x + diff.z * diff.z) + 3 / 16.0D));
            tongueLength = Math.max((float) diff.length(), 1);
            headPitch = MathHelper.clamp(tonguePitch * 2, 60, 100);
        }

        float scale = 1;
        float itemDistance = 0;
        if (animating) {
            float progress = port.animationProgress.getValue(partialTick);
            if (depositing) {
                double reach = Math.max(0, 1 - Math.pow((progress - 0.25D) * 4 - 1, 4));
                itemDistance = (float) Math.max(
                    tongueLength * Math.min(1, (progress - 0.25D) * 3), tongueLength * reach);
                tongueLength *= (float) Math.max(0,
                    1 - Math.pow((progress * 1.25D - 0.25D) * 4 - 1, 4));
                headModifier = (float) Math.max(0, 1 - Math.pow(progress * 1.25D * 2 - 1, 4));
                scale = 0.25F + progress * 3 / 4;
            } else {
                tongueLength *= (float) Math.pow(Math.max(0, 1 - progress * 1.25D), 5);
                headModifier = 1
                    - (float) Math.min(1, Math.max(0, (Math.pow(progress * 1.5D, 2) - 0.5D) * 2));
                scale = (float) Math.max(0.5D, 1 - progress * 1.25D);
                itemDistance = tongueLength;
            }
        } else {
            tongueLength = 0;
            float anticipation = port.anticipationProgress.getValue(partialTick);
            headModifier = anticipation > 0
                ? (float) Math.max(0, 1 - Math.pow(anticipation * 1.25D * 2 - 1, 4)) : 0;
        }
        float open = port.openProgress.getValue(partialTick);
        headPitch = Math.max(headPitch * headModifier, open * 60);
        tongueLength = Math.max(tongueLength, open * 0.25F);

        float yaw = (float) Math.toRadians(port.getYaw());

        pose.pushPose();
        pose.translate(0.5F, 0, 0.5F);
        pose.mulPose(new Quaternionf().rotationY(yaw));
        pose.translate(-0.5F, 0, -0.5F);
        SuperByteBufferCache.partial(AllPartialModels.FROGPORT_BODY)
            .light(packedLight).renderInto(pose, consumer);

        pose.pushPose();
        hinge(pose, headPitch, 1);
        SuperByteBufferCache.partial(port.goggles ? AllPartialModels.FROGPORT_HEAD_GOGGLES
                : AllPartialModels.FROGPORT_HEAD)
            .light(packedLight).renderInto(pose, consumer);
        pose.popPose();

        if (tongueLength > 0) {
            pose.pushPose();
            hinge(pose, tonguePitch, tongueLength / (7 / 16.0F));
            SuperByteBufferCache.partial(AllPartialModels.FROGPORT_TONGUE)
                .light(packedLight).renderInto(pose, consumer);
            pose.popPose();
        }
        pose.popPose();

        ItemStack box = port.animatedPackage;
        if (!animating || box.isEmpty() || scale < 0.45F) {
            return;
        }
        Vec3d along = diff.normalize().scale(itemDistance)
            .subtract(0, depositing ? 0.75D : 0, 0);
        pose.pushPose();
        pose.translate(along.x + 0.5D, along.y + 3 / 16.0D + 0.5D, along.z + 0.5D);
        pose.scale(scale, scale, scale);
        pose.translate(-0.5F, -0.5F, -0.5F);
        if (depositing) {
            HangingPackages.rigging(box, pose, consumer, packedLight);
        }
        HangingPackages.box(box, pose, packedLight);
        pose.popPose();
    }

    /** Turns about the jaw, stretching forwards from it. */
    private static void hinge(PoseStack pose, float pitch, float stretch) {
        pose.translate(8 / 16.0F, 10 / 16.0F, 11 / 16.0F);
        pose.mulPose(new Quaternionf().rotationX((float) Math.toRadians(pitch)));
        pose.scale(1, 1, stretch);
        pose.translate(-8 / 16.0F, -10 / 16.0F, -11 / 16.0F);
    }

    @Override
    public boolean shouldRenderOffScreen(FrogportBlockEntity port) {
        return port.target != null;
    }
}
