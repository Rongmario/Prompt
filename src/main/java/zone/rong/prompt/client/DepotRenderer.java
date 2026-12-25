/*
 * Copyright (c) 2026 Claude Fable 5.2 / Opus 5.5/5.6, Rongmario
 * SPDX-License-Identifier: MIT
 */

package zone.rong.prompt.client;

import java.nio.FloatBuffer;
import java.util.Random;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.GlStateManager;
import net.minecraft.client.renderer.OpenGlHelper;
import net.minecraft.client.renderer.block.model.IBakedModel;
import net.minecraft.client.renderer.block.model.ItemCameraTransforms;
import net.minecraft.item.ItemStack;
import net.minecraft.util.EnumFacing;
import net.minecraft.util.math.MathHelper;
import net.minecraft.util.math.Vec3i;
import net.minecraftforge.fml.relauncher.Side;
import net.minecraftforge.fml.relauncher.SideOnly;
import org.joml.Quaternionf;
import org.lwjgl.BufferUtils;
import zone.rong.prompt.backport.render.BlockEntityRenderer;
import zone.rong.prompt.backport.render.MultiBufferSource;
import zone.rong.prompt.backport.render.PoseStack;
import zone.rong.prompt.content.kinetics.belt.transport.TransportedItemStack;
import zone.rong.prompt.content.logistics.depot.DepotBehaviour;
import zone.rong.prompt.content.logistics.depot.DepotBlockEntity;

/**
 * The item sitting on a depot, sliding in from whichever side it arrived on, and the output buffer
 * laid out in a ring around it.
 */
@SideOnly(Side.CLIENT)
public final class DepotRenderer extends BlockEntityRenderer<DepotBlockEntity> {

    private static final FloatBuffer MATRIX = BufferUtils.createFloatBuffer(16);

    @Override
    public void render(DepotBlockEntity blockEntity, float partialTick, PoseStack pose,
                       MultiBufferSource buffer, int packedLight, int packedOverlay) {
        DepotBehaviour behaviour = blockEntity.getBehaviour(DepotBehaviour.TYPE);
        if (behaviour != null) {
            renderItemsOf(behaviour, partialTick, pose, packedLight);
        }
    }

    public static void renderItemsOf(DepotBehaviour behaviour, float partialTick, PoseStack pose,
                                     int packedLight) {
        pose.pushPose();
        pose.translate(0.5F, 15.0F / 16.0F, 0.5F);

        TransportedItemStack held = behaviour.getHeldItem();
        if (held != null) {
            pose.pushPose();
            float offset = lerp(partialTick, held.prevBeltPosition, held.beltPosition);
            float sideOffset = lerp(partialTick, held.prevSideOffset, held.sideOffset);
            if (held.insertedFrom.getAxis().isHorizontal()) {
                Vec3i normal = held.insertedFrom.getOpposite().getDirectionVec();
                pose.translate(normal.getX() * (0.5F - offset), 0.0F,
                    normal.getZ() * (0.5F - offset));
                boolean alongX = held.insertedFrom.rotateY().getAxis() == EnumFacing.Axis.X;
                pose.translate(alongX ? sideOffset : 0.0F, 0.0F, alongX ? 0.0F : -sideOffset);
            }
            renderItem(pose, held.stack, held.angle, new Random(0), packedLight);
            pose.popPose();
        }

        for (int slot = 0; slot < behaviour.getOutputBuffer().getSlots(); slot++) {
            ItemStack stack = behaviour.getOutputBuffer().getStackInSlot(slot);
            if (stack.isEmpty()) {
                continue;
            }
            pose.pushPose();
            pose.translate(0.0F, slot / 256.0F, 0.0F);
            pose.mulPose(new Quaternionf().rotateY((float) Math.toRadians(360.0F / 8 * slot)));
            pose.translate(0.35F, 0.0F, 0.0F);
            Random jitter = new Random(slot + 1);
            renderItem(pose, stack, (int) (360 * jitter.nextFloat()), jitter, packedLight);
            pose.popPose();
        }

        pose.popPose();
    }

    private static void renderItem(PoseStack pose, ItemStack stack, int angle, Random jitter,
                                   int packedLight) {
        IBakedModel model = Minecraft.getMinecraft().getRenderItem()
            .getItemModelWithOverrides(stack, null, null);
        boolean blockItem = model.isGui3d();
        int copies = MathHelper.log2(Math.max(1, stack.getCount())) / 2;

        pose.pushPose();
        pose.mulPose(new Quaternionf().rotateY((float) Math.toRadians(angle)));
        if (!blockItem) {
            pose.translate(0.0F, -0.09375F, 0.0F);
            pose.mulPose(new Quaternionf().rotateX((float) Math.toRadians(90)));
        }
        for (int copy = 0; copy <= copies; copy++) {
            pose.pushPose();
            if (blockItem) {
                pose.translate(jitter.nextFloat() * 0.0625F * copy, 0.0F,
                    jitter.nextFloat() * 0.0625F * copy);
            }
            pose.scale(0.5F, 0.5F, 0.5F);
            drawItem(pose, stack, packedLight);
            pose.popPose();
            pose.translate(0.0F, blockItem ? 1.0F / 64.0F : 1.0F / 16.0F, 0.0F);
        }
        pose.popPose();
    }

    private static void drawItem(PoseStack pose, ItemStack stack, int packedLight) {
        MATRIX.clear();
        pose.last().pose().get(MATRIX);

        GlStateManager.pushMatrix();
        GlStateManager.multMatrix(MATRIX);
        OpenGlHelper.setLightmapTextureCoords(OpenGlHelper.lightmapTexUnit,
            packedLight % 65536, packedLight / 65536);

        Minecraft.getMinecraft().getRenderItem()
            .renderItem(stack, ItemCameraTransforms.TransformType.FIXED);

        GlStateManager.popMatrix();
    }

    private static float lerp(float partial, float from, float to) {
        return from + (to - from) * partial;
    }
}
