/*
 * Copyright (c) 2026 Claude Fable 5.2 / Opus 5.5/5.6, Rongmario
 * SPDX-License-Identifier: MIT
 */

package zone.rong.prompt.client;

import java.nio.FloatBuffer;

import net.minecraft.block.state.IBlockState;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.GlStateManager;
import net.minecraft.client.renderer.OpenGlHelper;
import net.minecraft.client.renderer.RenderHelper;
import net.minecraft.client.renderer.block.model.IBakedModel;
import net.minecraft.client.renderer.block.model.ItemCameraTransforms;
import net.minecraft.item.ItemBlock;
import net.minecraft.item.ItemStack;
import net.minecraft.util.EnumFacing;
import net.minecraftforge.fml.relauncher.Side;
import net.minecraftforge.fml.relauncher.SideOnly;
import org.joml.Quaternionf;
import org.lwjgl.BufferUtils;
import net.minecraft.util.math.MathHelper;
import zone.rong.prompt.backport.animation.AnimationTickHolder;
import zone.rong.prompt.backport.render.BlockEntityRenderer;
import zone.rong.prompt.backport.render.ModelBuffer;
import zone.rong.prompt.backport.render.MultiBufferSource;
import zone.rong.prompt.backport.render.PartialModel;
import zone.rong.prompt.backport.render.PoseStack;
import zone.rong.prompt.backport.render.SuperByteBufferCache;
import zone.rong.prompt.content.kinetics.mechanicalArm.ArmBlock;
import zone.rong.prompt.content.kinetics.mechanicalArm.ArmBlockEntity;

/**
 * The arm's cog, its segments, its claw, and whatever it is carrying.
 */
@SideOnly(Side.CLIENT)
public final class ArmRenderer extends BlockEntityRenderer<ArmBlockEntity> {

    private static final FloatBuffer MATRIX = BufferUtils.createFloatBuffer(16);

    @Override
    public void render(ArmBlockEntity blockEntity, float partialTick, PoseStack pose,
                       MultiBufferSource buffer, int packedLight, int packedOverlay) {
        IBlockState state = blockEntity.getBlockState();
        if (!(state.getBlock() instanceof ArmBlock)) {
            return;
        }
        KineticBlockEntityRenderer.renderRotating(SuperByteBufferCache.partial(AllPartialModels.ARM_COG),
            blockEntity, EnumFacing.Axis.Y,
            KineticBlockEntityRenderer.angle(blockEntity, partialTick, blockEntity.getSpeed()), pose,
            buffer.getBuffer(PromptRenderTypes.BLOCK_CUTOUT_LIT), packedLight);

        boolean inverted = state.getValue(ArmBlock.CEILING);
        ItemStack held = blockEntity.heldItem;

        float baseAngle = blockEntity.baseAngle.getValue(partialTick);
        float lowerArmAngle = blockEntity.lowerArmAngle.getValue(partialTick) - 135;
        float upperArmAngle = blockEntity.upperArmAngle.getValue(partialTick) - 90;
        float headAngle = blockEntity.headAngle.getValue(partialTick);

        if (blockEntity.phase == ArmBlockEntity.Phase.DANCING && blockEntity.getSpeed() != 0) {
            float time = (float) AnimationTickHolder.getRenderTime(partialTick) + blockEntity.hashCode() % 64;
            baseAngle = time * 10 % 360;
            lowerArmAngle = lerp((MathHelper.sin(time / 4) + 1) / 2, -45, 15);
            upperArmAngle = lerp((MathHelper.sin(time / 8) + 1) / 4, -45, 95);
            headAngle = -lowerArmAngle;
        }

        pose.pushPose();
        pose.translate(0.5F, 0.5F, 0.5F);
        if (inverted) {
            pose.mulPose(rotateX(180));
        }

        pose.translate(0, 4 / 16.0F, 0);
        pose.mulPose(new Quaternionf().rotateY((float) Math.toRadians(baseAngle)));
        this.part(AllPartialModels.ARM_BASE, pose, buffer, packedLight, packedOverlay);

        pose.translate(0, 2 / 16.0F, 0);
        pose.mulPose(rotateX(lowerArmAngle + 135));
        this.part(AllPartialModels.ARM_LOWER_BODY, pose, buffer, packedLight, packedOverlay);

        pose.translate(0, 0, -14 / 16.0F);
        pose.mulPose(rotateX(upperArmAngle - 90));
        this.part(AllPartialModels.ARM_UPPER_BODY, pose, buffer, packedLight, packedOverlay);

        pose.translate(0, 0, -15 / 16.0F);
        pose.mulPose(rotateX(headAngle - 45));
        this.part(blockEntity.hasGoggles() ? AllPartialModels.ARM_CLAW_BASE_GOGGLES
            : AllPartialModels.ARM_CLAW_BASE, pose, buffer, packedLight, packedOverlay);

        boolean blockItem = !held.isEmpty() && held.getItem() instanceof ItemBlock;
        for (int flip : new int[] {1, -1}) {
            pose.pushPose();
            pose.translate(0, -flip * (held.isEmpty() ? 1 / 16.0F
                : blockItem ? 3 / 16.0F : 5 / 64.0F), -6 / 16.0F);
            this.part(flip > 0 ? AllPartialModels.ARM_CLAW_GRIP_LOWER
                : AllPartialModels.ARM_CLAW_GRIP_UPPER, pose, buffer, packedLight, packedOverlay);
            pose.popPose();
        }

        if (!held.isEmpty()) {
            this.renderHeldItem(held, blockItem, pose, packedLight);
        }
        pose.popPose();
    }

    private static float lerp(float progress, float from, float to) {
        return from + progress * (to - from);
    }

    private static Quaternionf rotateX(float degrees) {
        return new Quaternionf().rotateX((float) Math.toRadians(degrees));
    }

    /** Each part is authored around the joint it hangs from, so only the pose moves. */
    private void part(PartialModel model, PoseStack pose, MultiBufferSource buffer,
                      int packedLight, int packedOverlay) {
        ModelBuffer.emit(model.get(), pose,
            buffer.getBuffer(PromptRenderTypes.BLOCK_CUTOUT_LIT), packedLight, packedOverlay);
    }

    private void renderHeldItem(ItemStack stack, boolean blockItem, PoseStack pose,
                                int packedLight) {
        IBakedModel model = Minecraft.getMinecraft().getRenderItem()
            .getItemModelWithOverrides(stack, null, null);
        boolean threeDimensional = blockItem && model.isGui3d();
        float scale = threeDimensional ? 0.5F : 0.625F;

        GlStateManager.pushMatrix();
        RenderHelper.enableStandardItemLighting();
        GlStateManager.enableRescaleNormal();

        pose.pushPose();
        pose.mulPose(rotateX(90));
        pose.translate(0, threeDimensional ? -9 / 16.0F : -10 / 16.0F, 0);
        pose.scale(scale, scale, scale);

        MATRIX.clear();
        pose.last().pose().get(MATRIX);
        GlStateManager.multMatrix(MATRIX);
        OpenGlHelper.setLightmapTextureCoords(OpenGlHelper.lightmapTexUnit,
            packedLight % 65536, packedLight / 65536);
        Minecraft.getMinecraft().getRenderItem().renderItem(stack,
            ItemCameraTransforms.TransformType.FIXED);

        pose.popPose();
        GlStateManager.disableRescaleNormal();
        RenderHelper.disableStandardItemLighting();
        GlStateManager.popMatrix();
    }
}
