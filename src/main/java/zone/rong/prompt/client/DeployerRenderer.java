/*
 * Copyright (c) 2026 Rongmario
 * SPDX-License-Identifier: LGPL-3.0-only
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
import zone.rong.prompt.backport.render.BlockEntityRenderer;
import zone.rong.prompt.backport.render.ModelBuffer;
import zone.rong.prompt.backport.render.MultiBufferSource;
import zone.rong.prompt.backport.render.PartialModel;
import zone.rong.prompt.backport.render.PoseStack;
import zone.rong.prompt.content.kinetics.base.DirectionalAxisKineticBlock;
import zone.rong.prompt.content.kinetics.base.DirectionalKineticBlock;
import zone.rong.prompt.content.kinetics.deployer.DeployerBlockEntity;
import zone.rong.prompt.content.kinetics.deployer.DeployerBlockEntity.Mode;

/**
 * The pole, the hand on the end of it, and whatever the hand is holding.
 */
@SideOnly(Side.CLIENT)
public final class DeployerRenderer extends BlockEntityRenderer<DeployerBlockEntity> {

    private static final FloatBuffer MATRIX = BufferUtils.createFloatBuffer(16);

    /**
     * Turns a model authored pointing south so it points the given way. Shared with the drill and
     * the fan, whose parts are aimed the same way.
     */
    public static Quaternionf aim(EnumFacing facing) {
        // Create negates the yaw on the X axis, so east and west are not swapped.
        float yaw = facing.getAxis().isVertical() ? 0.0F
            : facing.getAxis() == EnumFacing.Axis.X ? -facing.getHorizontalAngle()
            : facing.getHorizontalAngle();
        float pitch = facing == EnumFacing.UP ? 270.0F : facing == EnumFacing.DOWN ? 90.0F : 0.0F;
        return new Quaternionf()
            .rotateY((float) Math.toRadians(yaw))
            .rotateX((float) Math.toRadians(pitch));
    }

    @Override
    public void render(DeployerBlockEntity blockEntity, float partialTick, PoseStack pose,
                       MultiBufferSource buffer, int packedLight, int packedOverlay) {
        IBlockState state = blockEntity.getBlockState();
        EnumFacing facing = state.getValue(DirectionalKineticBlock.FACING);
        float distance = blockEntity.getHandOffset(partialTick);
        float offsetX = facing.getXOffset() * distance;
        float offsetY = facing.getYOffset() * distance;
        float offsetZ = facing.getZOffset() * distance;

        this.part(AllPartialModels.DEPLOYER_POLE, state, facing, true, pose, buffer, packedLight,
            packedOverlay, offsetX, offsetY, offsetZ);
        this.part(handPose(blockEntity), state, facing, false, pose, buffer, packedLight, packedOverlay,
            offsetX, offsetY, offsetZ);

        this.renderHeldItem(blockEntity, facing, offsetX, offsetY, offsetZ, pose, packedLight);
    }

    private static PartialModel handPose(DeployerBlockEntity blockEntity) {
        if (blockEntity.mode == Mode.PUNCH) {
            return AllPartialModels.DEPLOYER_HAND_PUNCHING;
        }
        return blockEntity.heldItem.isEmpty() ? AllPartialModels.DEPLOYER_HAND_POINTING
            : AllPartialModels.DEPLOYER_HAND_HOLDING;
    }

    /**
     * The pole's cross section follows the shaft's alignment, so it alone takes the roll.
     */
    private void part(PartialModel model, IBlockState state, EnumFacing facing, boolean roll,
                      PoseStack pose, MultiBufferSource buffer, int packedLight, int packedOverlay,
                      float offsetX, float offsetY, float offsetZ) {
        pose.pushPose();
        pose.translate(offsetX, offsetY, offsetZ);
        pose.translate(0.5F, 0.5F, 0.5F);
        pose.mulPose(aim(facing));
        if (roll && (state.getValue(DirectionalAxisKineticBlock.AXIS_ALONG_FIRST_COORDINATE)
            ^ facing.getAxis() == EnumFacing.Axis.Z)) {
            pose.mulPose(new Quaternionf().rotateZ((float) Math.toRadians(90.0D)));
        }
        pose.translate(-0.5F, -0.5F, -0.5F);
        ModelBuffer.emit(model.get(), pose, buffer.getBuffer(PromptRenderTypes.BLOCK_CUTOUT_LIT),
            packedLight, packedOverlay);
        pose.popPose();
    }

    /**
     * A resting deployer facing up holds the item above itself and turns it, which is how Create
     * shows what is loaded.
     */
    private void renderHeldItem(DeployerBlockEntity blockEntity, EnumFacing facing, float offsetX,
                                float offsetY, float offsetZ, PoseStack pose, int packedLight) {
        ItemStack stack = blockEntity.heldItem;
        if (stack.isEmpty()) {
            return;
        }

        boolean punching = blockEntity.mode == Mode.PUNCH;
        boolean onDisplay = facing == EnumFacing.UP && blockEntity.getSpeed() == 0 && !punching;

        IBakedModel model = Minecraft.getMinecraft().getRenderItem()
            .getItemModelWithOverrides(stack, blockEntity.getWorld(), null);
        boolean blockItem = stack.getItem() instanceof ItemBlock && model.isGui3d();

        GlStateManager.pushMatrix();
        RenderHelper.enableStandardItemLighting();
        GlStateManager.enableRescaleNormal();

        pose.pushPose();
        pose.translate(0.5F + offsetX, 0.5F + offsetY, 0.5F + offsetZ);

        float yaw = facing.getAxis().isVertical() ? 0.0F : facing.getHorizontalAngle();
        pose.mulPose(new Quaternionf().rotateY((float) Math.toRadians(yaw + 180.0F)));

        if (!onDisplay) {
            float pitch = facing == EnumFacing.UP ? 90.0F : facing == EnumFacing.DOWN ? 270.0F : 0.0F;
            pose.mulPose(new Quaternionf().rotateX((float) Math.toRadians(pitch)));
            pose.translate(0.0F, 0.0F, -11.0F / 16.0F);
        }
        if (punching) {
            pose.translate(0.0F, 1.0F / 8.0F, -1.0F / 16.0F);
        }

        if (onDisplay) {
            float scale = blockItem ? 1.25F : 1.0F;
            pose.translate(0.0F, blockItem ? 9.0F / 16.0F : 11.0F / 16.0F, 0.0F);
            pose.scale(scale, scale, scale);
            float spin = blockEntity.getWorld().getTotalWorldTime() % 360;
            pose.mulPose(new Quaternionf().rotateY((float) Math.toRadians(spin)));
        } else {
            float scale = punching ? 0.75F : blockItem ? 0.75F - 1.0F / 64.0F : 0.5F;
            pose.scale(scale, scale, scale);
        }

        MATRIX.clear();
        pose.last().pose().get(MATRIX);
        GlStateManager.multMatrix(MATRIX);
        OpenGlHelper.setLightmapTextureCoords(OpenGlHelper.lightmapTexUnit,
            packedLight % 65536, packedLight / 65536);
        Minecraft.getMinecraft().getRenderItem().renderItem(stack,
            punching ? ItemCameraTransforms.TransformType.THIRD_PERSON_RIGHT_HAND
                : onDisplay ? ItemCameraTransforms.TransformType.GROUND
                : ItemCameraTransforms.TransformType.FIXED);

        pose.popPose();

        GlStateManager.disableRescaleNormal();
        RenderHelper.disableStandardItemLighting();
        GlStateManager.popMatrix();
    }
}
