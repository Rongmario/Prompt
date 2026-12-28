/*
 * Copyright (c) 2026 Claude Fable 5.2 / Opus 5.5/5.6, Rongmario
 * SPDX-License-Identifier: MIT
 */

package zone.rong.prompt.client;

import net.minecraft.util.math.Vec3d;
import zone.rong.prompt.foundation.utility.VecHelper;
import zone.rong.prompt.content.contraptions.behaviour.MovementContext;
import java.nio.FloatBuffer;

import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.GlStateManager;
import net.minecraft.client.renderer.OpenGlHelper;
import net.minecraft.client.renderer.RenderHelper;
import net.minecraft.client.renderer.block.model.IBakedModel;
import net.minecraft.client.renderer.block.model.ItemCameraTransforms;
import net.minecraft.block.state.IBlockState;
import net.minecraft.item.ItemStack;
import net.minecraft.util.EnumFacing;
import net.minecraft.util.math.MathHelper;
import net.minecraftforge.fml.relauncher.Side;
import net.minecraftforge.fml.relauncher.SideOnly;
import org.joml.Quaternionf;
import org.lwjgl.BufferUtils;
import zone.rong.prompt.backport.render.BlockEntityRenderer;
import zone.rong.prompt.backport.render.ModelBuffer;
import zone.rong.prompt.backport.render.MultiBufferSource;
import zone.rong.prompt.backport.render.PartialModel;
import zone.rong.prompt.backport.render.PoseStack;
import zone.rong.prompt.content.kinetics.base.DirectionalAxisKineticBlock;
import zone.rong.prompt.content.kinetics.base.DirectionalKineticBlock;
import zone.rong.prompt.content.kinetics.saw.SawBlockEntity;

/**
 * The blade, and the item riding across it.
 *
 * <p>The blade is three models rather than an animated one, picked by which way the saw turns, the
 * same as Create. The housing is chunk geometry.
 */
@SideOnly(Side.CLIENT)
public final class SawRenderer extends BlockEntityRenderer<SawBlockEntity> {

    private static final FloatBuffer MATRIX = BufferUtils.createFloatBuffer(16);

    @Override
    public void render(SawBlockEntity blockEntity, float partialTick, PoseStack pose,
                       MultiBufferSource buffer, int packedLight, int packedOverlay) {
        this.renderBlade(blockEntity, pose, buffer, packedLight, packedOverlay);
        this.renderItems(blockEntity, partialTick, pose, packedLight);
    }

    private void renderBlade(SawBlockEntity blockEntity, PoseStack pose, MultiBufferSource buffer,
                             int packedLight, int packedOverlay) {
        draw(blockEntity.getBlockState(), blockEntity.getSpeed(), pose, buffer, packedLight, packedOverlay);
    }

    public static void renderInContraption(MovementContext context, PoseStack pose, MultiBufferSource buffer,
                                           int packedLight) {
        EnumFacing facing = context.state.getValue(DirectionalKineticBlock.FACING);
        Vec3d turned = context.rotation.apply(new Vec3d(facing.getDirectionVec()));
        boolean horizontal = EnumFacing.getFacingFromVector((float) turned.x, (float) turned.y,
            (float) turned.z).getAxis().isHorizontal();
        boolean running = context.contraption.stalled ? horizontal
            : context.getAnimationSpeed() != 0
                && !VecHelper.isVecPointingTowards(context.relativeMotion, facing.getOpposite());
        draw(context.state, running ? 1 : 0, pose, buffer, packedLight, 0);
    }

    private static void draw(IBlockState state, float speed, PoseStack pose, MultiBufferSource buffer,
                             int packedLight, int packedOverlay) {
        EnumFacing facing = state.getValue(DirectionalKineticBlock.FACING);
        boolean horizontal = facing.getAxis().isHorizontal();

        PartialModel blade;
        if (horizontal) {
            blade = speed > 0 ? AllPartialModels.SAW_BLADE_HORIZONTAL_ACTIVE
                : speed < 0 ? AllPartialModels.SAW_BLADE_HORIZONTAL_REVERSED
                : AllPartialModels.SAW_BLADE_HORIZONTAL_INACTIVE;
        } else {
            blade = speed > 0 ? AllPartialModels.SAW_BLADE_VERTICAL_ACTIVE
                : speed < 0 ? AllPartialModels.SAW_BLADE_VERTICAL_REVERSED
                : AllPartialModels.SAW_BLADE_VERTICAL_INACTIVE;
        }

        pose.pushPose();
        pose.translate(0.5F, 0.5F, 0.5F);
        pose.mulPose(new Quaternionf()
            .rotateY((float) Math.toRadians(horizontalAngle(facing)))
            .rotateX((float) Math.toRadians(verticalAngle(facing))));
        if (!horizontal && state.getValue(DirectionalAxisKineticBlock.AXIS_ALONG_FIRST_COORDINATE)) {
            pose.mulPose(new Quaternionf().rotateY((float) Math.toRadians(90.0D)));
        }
        pose.translate(-0.5F, -0.5F, -0.5F);
        ModelBuffer.emit(blade.get(), pose, buffer.getBuffer(PromptRenderTypes.BLOCK_CUTOUT_LIT),
            packedLight, packedOverlay);
        pose.popPose();
    }

    private static float horizontalAngle(EnumFacing facing) {
        if (facing.getAxis().isVertical()) {
            return 0;
        }
        float angle = facing.getHorizontalAngle();
        return facing.getAxis() == EnumFacing.Axis.X ? -angle : angle;
    }

    private static float verticalAngle(EnumFacing facing) {
        return facing == EnumFacing.UP ? -90.0F : facing == EnumFacing.DOWN ? 90.0F : 0.0F;
    }

    /**
     * The item slides from one edge to the other over the recipe's duration, crossing the middle
     * at the moment the recipe applies.
     */
    private void renderItems(SawBlockEntity blockEntity, float partialTick, PoseStack pose,
                             int packedLight) {
        IBlockState state = blockEntity.getBlockState();
        if (state.getValue(DirectionalKineticBlock.FACING) != EnumFacing.UP
            || blockEntity.inventory.isEmpty()) {
            return;
        }

        boolean alongZ = !state.getValue(DirectionalAxisKineticBlock.AXIS_ALONG_FIRST_COORDINATE);

        float duration = blockEntity.inventory.recipeDuration;
        float offset = 0.5F;
        if (duration != 0 && blockEntity.getSpeed() != 0) {
            float processingSpeed = MathHelper.clamp(Math.abs(blockEntity.getSpeed()) / 32.0F, 1.0F, 128.0F);
            offset = MathHelper.clamp(blockEntity.inventory.remainingTime / duration
                + ((-partialTick + 0.5F) * processingSpeed) / duration, 0.125F, 1.0F);
            if (!blockEntity.inventory.appliedRecipe) {
                offset += 1.0F;
            }
            offset /= 2.0F;
        }
        if (blockEntity.getSpeed() < 0 ^ alongZ) {
            offset = 1.0F - offset;
        }

        int outputs = 0;
        for (int slot = 1; slot < blockEntity.inventory.getSlots(); slot++) {
            if (!blockEntity.inventory.getStackInSlot(slot).isEmpty()) {
                outputs++;
            }
        }

        GlStateManager.pushMatrix();
        RenderHelper.enableStandardItemLighting();
        GlStateManager.enableRescaleNormal();

        pose.pushPose();
        if (alongZ) {
            pose.mulPose(new Quaternionf().rotateY((float) Math.toRadians(90.0D)));
        }
        pose.translate(outputs <= 1 ? 0.5F : 0.25F, 0.0F, offset);
        pose.translate(alongZ ? -1.0F : 0.0F, 0.0F, 0.0F);

        int rendered = 0;
        for (int slot = 0; slot < blockEntity.inventory.getSlots(); slot++) {
            ItemStack stack = blockEntity.inventory.getStackInSlot(slot);
            if (stack.isEmpty()) {
                continue;
            }

            IBakedModel model = Minecraft.getMinecraft().getRenderItem()
                .getItemModelWithOverrides(stack, blockEntity.getWorld(), null);

            pose.pushPose();
            pose.translate(0.0F, model.isGui3d() ? 0.925F : 13.0F / 16.0F, 0.0F);
            if (slot > 0 && outputs > 1) {
                pose.translate((0.5F / (outputs - 1)) * rendered, 0.0F, 0.0F);
            }
            pose.scale(0.5F, 0.5F, 0.5F);
            pose.mulPose(new Quaternionf().rotateX((float) Math.toRadians(90.0D)));
            drawItem(pose, stack, packedLight);
            pose.popPose();
            rendered++;
        }

        pose.popPose();

        GlStateManager.disableRescaleNormal();
        RenderHelper.disableStandardItemLighting();
        GlStateManager.popMatrix();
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
}
