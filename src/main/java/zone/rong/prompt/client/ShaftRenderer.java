/*
 * Copyright (c) 2026 Rongmario
 * SPDX-License-Identifier: LGPL-3.0-only
 */

package zone.rong.prompt.client;

import net.minecraftforge.fml.relauncher.Side;
import net.minecraftforge.fml.relauncher.SideOnly;
import org.joml.Quaternionf;
import zone.rong.prompt.Prompt;
import zone.rong.prompt.backport.render.BlockEntityRenderer;
import zone.rong.prompt.backport.render.MultiBufferSource;
import zone.rong.prompt.backport.render.PoseStack;
import zone.rong.prompt.backport.render.VertexConsumer;
import zone.rong.prompt.content.kinetics.ShaftBlockEntity;

/**
 * Draws a spinning quad above a shaft.
 *
 * <p>Placeholder geometry. Create's real shaft renderer re-emits the block's baked model, which
 * needs the captured-model buffer from stage 2b. What this does exercise is the whole backport
 * render path, so a wrong matrix, a wrong vertex order or a missed flush shows up as something
 * visible rather than as a surprise later.
 */
@SideOnly(Side.CLIENT)
public final class ShaftRenderer extends BlockEntityRenderer<ShaftBlockEntity> {

    private static boolean reported;

    @Override
    public void render(ShaftBlockEntity blockEntity, float partialTick, PoseStack pose,
                       MultiBufferSource buffer, int packedLight, int packedOverlay) {
        VertexConsumer consumer = buffer.getBuffer(PromptRenderTypes.CUTOUT_LIT);
        if (!reported) {
            reported = true;
            Prompt.LOGGER.info("Backport render path reached: {} at {}, light {}",
                PromptRenderTypes.CUTOUT_LIT, blockEntity.getPos(), packedLight);
        }

        pose.pushPose();
        pose.translate(0.5F, 1.25F, 0.5F);
        pose.mulPose(new Quaternionf().rotateY((float) Math.toRadians(blockEntity.angle(partialTick))));

        float half = 0.25F;
        quad(consumer, pose, -half, half, packedLight, packedOverlay);
        // The back face, because the render type does not disable culling.
        quad(consumer, pose, half, -half, packedLight, packedOverlay);

        pose.popPose();
    }

    private static void quad(VertexConsumer consumer, PoseStack pose, float from, float to,
                             int packedLight, int packedOverlay) {
        vertex(consumer, pose, from, -0.25F, 0.0F, 0.0F, 1.0F, packedLight, packedOverlay);
        vertex(consumer, pose, to, -0.25F, 0.0F, 1.0F, 1.0F, packedLight, packedOverlay);
        vertex(consumer, pose, to, 0.25F, 0.0F, 1.0F, 0.0F, packedLight, packedOverlay);
        vertex(consumer, pose, from, 0.25F, 0.0F, 0.0F, 0.0F, packedLight, packedOverlay);
    }

    private static void vertex(VertexConsumer consumer, PoseStack pose, float x, float y, float z,
                               float u, float v, int packedLight, int packedOverlay) {
        consumer.addVertex(pose.last(), x, y, z)
            .setColor(0xFF, 0xFF, 0xFF, 0xFF)
            .setUv(u, v)
            .setOverlay(packedOverlay)
            .setLight(packedLight)
            .setNormal(pose.last(), 0.0F, 0.0F, 1.0F);
    }
}
