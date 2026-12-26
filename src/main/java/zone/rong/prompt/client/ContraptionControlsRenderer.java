/*
 * Copyright (c) 2026 Claude Fable 5.2 / Opus 5.5/5.6, Rongmario
 * SPDX-License-Identifier: MIT
 */

package zone.rong.prompt.client;

import zone.rong.prompt.content.contraptions.actors.contraptionControls.ElevatorFloorSelection;
import net.minecraft.entity.Entity;
import java.nio.FloatBuffer;

import net.minecraft.block.state.IBlockState;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.GlStateManager;
import net.minecraft.client.renderer.OpenGlHelper;
import net.minecraft.client.renderer.RenderHelper;
import net.minecraft.client.renderer.block.model.ItemCameraTransforms;
import net.minecraft.item.ItemStack;
import net.minecraft.util.EnumFacing;
import net.minecraft.util.math.Vec3d;
import net.minecraftforge.fml.relauncher.Side;
import net.minecraftforge.fml.relauncher.SideOnly;
import org.joml.Matrix4f;
import org.joml.Quaternionf;
import org.lwjgl.BufferUtils;
import zone.rong.prompt.backport.render.BlockEntityRenderer;
import zone.rong.prompt.backport.render.ModelBuffer;
import zone.rong.prompt.backport.render.MultiBufferSource;
import zone.rong.prompt.backport.render.PartialModel;
import zone.rong.prompt.backport.render.PoseStack;
import zone.rong.prompt.content.contraptions.actors.contraptionControls.ContraptionControlsBlockEntity;
import zone.rong.prompt.content.contraptions.actors.contraptionControls.ContraptionControlsMovement;
import zone.rong.prompt.content.contraptions.actors.contraptionControls.ContraptionControlsSlot;
import zone.rong.prompt.content.contraptions.actors.controls.ControlsBlock;
import zone.rong.prompt.content.contraptions.behaviour.MovementContext;
import zone.rong.prompt.foundation.utility.AngleHelper;
import zone.rong.prompt.foundation.utility.VecHelper;

/** The button and dial on the console, and on a moving structure the filtered item too. */
@SideOnly(Side.CLIENT)
public final class ContraptionControlsRenderer
    extends BlockEntityRenderer<ContraptionControlsBlockEntity> {

    private static final FloatBuffer MATRIX = BufferUtils.createFloatBuffer(16);

    @Override
    public void render(ContraptionControlsBlockEntity blockEntity, float partialTick, PoseStack pose,
                       MultiBufferSource buffer, int packedLight, int packedOverlay) {
        draw(blockEntity.getBlockState(), blockEntity.animation, partialTick, pose, buffer, packedLight);
    }

    public static void renderInContraption(MovementContext context, PoseStack pose,
                                           MultiBufferSource buffer, float partialTick,
                                           int packedLight) {
        draw(context.state, ContraptionControlsMovement.getAnimation(context), partialTick, pose,
            buffer, packedLight);

        if (ContraptionControlsMovement.getAnimation(context) instanceof ElevatorFloorSelection selection) {
            drawFloor(context, selection, partialTick, pose);
        }

        ItemStack filter = ContraptionControlsMovement.getFilter(context);
        if (filter.isEmpty()) {
            return;
        }
        ContraptionControlsSlot slot = new ContraptionControlsSlot();
        Matrix4f matrix = new Matrix4f(pose.last().pose());
        slot.transform(context.state, EnumFacing.UP, matrix);
        MATRIX.clear();
        matrix.get(MATRIX);

        boolean block = Minecraft.getMinecraft().getRenderItem()
            .getItemModelWithOverrides(filter, Minecraft.getMinecraft().world, null)
            .isGui3d();
        float scale = (block ? 1.0F : 0.5F) + 1 / 64.0F;

        GlStateManager.pushMatrix();
        GlStateManager.multMatrix(MATRIX);
        GlStateManager.scale(scale, scale, scale);
        GlStateManager.translate(0, 0, block ? 0 : -0.15F);
        OpenGlHelper.setLightmapTextureCoords(OpenGlHelper.lightmapTexUnit,
            packedLight & 0xFFFF, packedLight >> 16);
        GlStateManager.enableRescaleNormal();
        RenderHelper.enableStandardItemLighting();
        Minecraft.getMinecraft().getRenderItem()
            .renderItem(filter, ItemCameraTransforms.TransformType.FIXED);
        RenderHelper.disableStandardItemLighting();
        GlStateManager.disableRescaleNormal();
        GlStateManager.popMatrix();
    }

    /** The floor's short name over its long one, lying on the slope of the console. */
    private static void drawFloor(MovementContext context, ElevatorFloorSelection selection,
                                  float partialTick, PoseStack pose) {
        Entity camera = Minecraft.getMinecraft().getRenderViewEntity();
        double distance = context.position == null || camera == null ? 0
            : context.position.squareDistanceTo(camera.getPositionEyes(partialTick));
        int bright = selection.onTarget ? 0xEDEAE5 : 0xEBA45B;
        int dark = selection.onTarget ? 0x595654 : 0x7A3F22;
        float depth = -selection.button.getValue(partialTick) / 24;

        pose.pushPose();
        pose.translate(0.5F, 0.5F, 0.5F);
        pose.mulPose(new Quaternionf().rotateY(AngleHelper.rad(
            AngleHelper.horizontalAngle(context.state.getValue(ControlsBlock.FACING)))));
        pose.translate(-0.5F, -0.5F, -0.5F);
        pose.translate(0.4F, 1.125F, 0.5F);
        pose.mulPose(new Quaternionf().rotateX(AngleHelper.rad(-67.5F)));

        if (distance < 100) {
            drawLine(pose, selection.shortName, 12, 5, 0, 0.15F, depth, bright, dark);
        }
        if (distance < 20) {
            drawLine(pose, selection.longName, 55, 3, -0.0635F, 0.06F, depth, bright, dark);
        }
        pose.popPose();
    }

    private static void drawLine(PoseStack pose, String text, int minWidth, int size, float x, float y,
                                 float depth, int bright, int dark) {
        if (text.isBlank()) {
            return;
        }
        int textWidth = Minecraft.getMinecraft().fontRenderer.getStringWidth(text);
        int width = Math.max(textWidth, minWidth);
        float scale = 1 / (size * (width - 0.5F));

        pose.pushPose();
        pose.translate(x, y, depth - 0.25F);
        pose.scale(scale, -scale, scale);
        pose.translate(Math.max(0, width - textWidth) / 2.0F, (width - 8) / 2.0F, 0);
        NixieTubeRenderer.drawString(pose, Minecraft.getMinecraft().fontRenderer, text, bright);
        pose.translate(0.5F, 0.5F, -1 / 16.0F);
        NixieTubeRenderer.drawString(pose, Minecraft.getMinecraft().fontRenderer, text, dark);
        pose.popPose();
    }

    private static void draw(IBlockState state, ContraptionControlsBlockEntity.Animation animation,
                             float partialTick, PoseStack pose, MultiBufferSource buffer,
                             int packedLight) {
        float yRot = AngleHelper.horizontalAngle(state.getValue(ControlsBlock.FACING).getOpposite());
        Vec3d travel = VecHelper.rotate(new Vec3d(0, 1, -0.325D), yRot, EnumFacing.Axis.Y)
            .scale(-animation.button.getValue(partialTick) / 24);

        pose.pushPose();
        pose.translate((float) travel.x, (float) travel.y, (float) travel.z);
        emit(AllPartialModels.CONTRAPTION_CONTROLS_BUTTON, yRot, pose, buffer, packedLight);
        pose.popPose();

        int step = Math.floorMod((int) animation.indicator.getValue(partialTick) / 45, 8);
        emit(AllPartialModels.CONTRAPTION_CONTROLS_INDICATORS[step], yRot, pose, buffer, packedLight);
    }

    private static void emit(PartialModel model, float yRot, PoseStack pose, MultiBufferSource buffer,
                             int packedLight) {
        pose.pushPose();
        pose.translate(0.5F, 0.5F, 0.5F);
        pose.mulPose(new Quaternionf().rotateY(AngleHelper.rad(yRot)));
        pose.translate(-0.5F, -0.5F, -0.5F);
        ModelBuffer.emit(model.get(), pose, buffer.getBuffer(PromptRenderTypes.BLOCK_CUTOUT_LIT),
            packedLight, 0);
        pose.popPose();
    }
}
