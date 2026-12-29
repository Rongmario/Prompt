/*
 * Copyright (c) 2026 Claude Fable 5.2 / Opus 5.5/5.6, Rongmario
 * SPDX-License-Identifier: MIT
 */

package zone.rong.prompt.client;

import java.nio.FloatBuffer;
import java.util.ArrayList;
import java.util.List;
import java.util.Random;

import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.GlStateManager;
import net.minecraft.client.renderer.OpenGlHelper;
import net.minecraft.client.renderer.RenderHelper;
import net.minecraft.client.renderer.block.model.ItemCameraTransforms;
import net.minecraft.item.ItemStack;
import net.minecraft.util.EnumFacing;
import net.minecraft.util.math.MathHelper;
import net.minecraft.util.math.Vec3d;
import net.minecraftforge.fluids.FluidStack;
import net.minecraftforge.fml.relauncher.Side;
import net.minecraftforge.fml.relauncher.SideOnly;
import net.minecraftforge.items.IItemHandlerModifiable;
import org.joml.Quaternionf;
import org.lwjgl.BufferUtils;
import zone.rong.prompt.backport.animation.AnimationTickHolder;
import zone.rong.prompt.backport.render.BlockEntityRenderer;
import zone.rong.prompt.backport.render.MultiBufferSource;
import zone.rong.prompt.backport.render.PoseStack;
import zone.rong.prompt.content.processing.basin.BasinBlock;
import zone.rong.prompt.content.processing.basin.BasinBlockEntity;
import zone.rong.prompt.foundation.blockEntity.behaviour.fluid.SmartFluidTankBehaviour;
import zone.rong.prompt.foundation.utility.AngleHelper;
import zone.rong.prompt.foundation.utility.VecHelper;

/** The fluids a basin holds, the ingredients turning in them and what leaves by the spout. */
@SideOnly(Side.CLIENT)
public final class BasinRenderer extends BlockEntityRenderer<BasinBlockEntity> {

    private static final FloatBuffer MATRIX = BufferUtils.createFloatBuffer(16);

    @Override
    public void render(BasinBlockEntity blockEntity, float partialTick, PoseStack pose,
                       MultiBufferSource buffer, int packedLight, int packedOverlay) {
        float surface = renderFluids(blockEntity, partialTick, pose, packedLight);
        RenderHelper.enableStandardItemLighting();
        GlStateManager.enableRescaleNormal();
        renderItems(blockEntity, partialTick, pose, surface, packedLight);
        renderLeaving(blockEntity, partialTick, pose, packedLight);
        GlStateManager.disableRescaleNormal();
        RenderHelper.disableStandardItemLighting();
    }

    /** Fills the basin to the sum of its fluids, each given a strip as wide as its share. */
    private static float renderFluids(BasinBlockEntity basin, float partialTick, PoseStack pose, int packedLight) {
        float total = basin.getTotalFluidUnits(partialTick);
        if (total < 1) {
            return 0;
        }
        float space = 1 - MathHelper.clamp(total / 2000, 0, 1);
        float top = 2 / 16.0F + 12 / 16.0F * (1 - space * space);
        float west = 2 / 16.0F;
        for (SmartFluidTankBehaviour tanks : new SmartFluidTankBehaviour[] { basin.getInputTanks(),
            basin.getOutputTanks() }) {
            for (SmartFluidTankBehaviour.TankSegment segment : tanks.getTanks()) {
                FluidStack fluid = segment.getRenderedFluid();
                float units = segment.getTotalUnits(partialTick);
                if (fluid == null || units < 1) {
                    continue;
                }
                float east = west + MathHelper.clamp(units / total, 0, 1) * 12 / 16.0F;
                FluidCuboid.render(pose, fluid, packedLight, west, 2 / 16.0F, 2 / 16.0F, east, top, 14 / 16.0F);
                west = east;
            }
        }
        return top;
    }

    /** The ingredients ride in a ring that turns while the machine above is working, bobbing in fluid. */
    private static void renderItems(BasinBlockEntity basin, float partialTick, PoseStack pose, float surface,
                                    int packedLight) {
        List<ItemStack> stacks = new ArrayList<>();
        for (IItemHandlerModifiable inventory : new IItemHandlerModifiable[] { basin.getInputInventory(),
            basin.getOutputInventory() }) {
            for (int slot = 0; slot < inventory.getSlots(); slot++) {
                ItemStack stack = inventory.getStackInSlot(slot);
                if (!stack.isEmpty()) {
                    stacks.add(stack);
                }
            }
        }

        float height = MathHelper.clamp(surface - 0.3F, 0.125F, 0.6F);
        Vec3d arm = new Vec3d(stacks.size() == 1 ? 0 : 0.125D, height, 0);
        float step = 360.0F / stacks.size();
        Random random = new Random(basin.getPos().hashCode());
        pose.pushPose();
        pose.translate(0.5F, 0.2F, 0.5F);
        pose.mulPose(new Quaternionf().rotateY(radians(basin.ingredientRotation.getValue(partialTick))));
        for (int index = 0; index < stacks.size(); index++) {
            ItemStack stack = stacks.get(index);
            float angle = step * (stacks.size() - index);
            pose.pushPose();
            if (surface > 0) {
                float time = (float) AnimationTickHolder.getRenderTime(partialTick);
                pose.translate(0, (MathHelper.sin(time / 12 + radians(angle)) + 1.5F) / 32, 0);
            }
            Vec3d at = VecHelper.rotate(arm, angle, EnumFacing.Axis.Y);
            pose.translate((float) at.x, (float) at.y, (float) at.z);
            pose.mulPose(new Quaternionf().rotateY(radians(angle + 35)).rotateX(radians(65)));
            for (int copy = 0; copy <= stack.getCount() / 8; copy++) {
                Vec3d scatter = VecHelper.offsetRandomly(Vec3d.ZERO, random, 1 / 16.0F);
                pose.pushPose();
                pose.translate((float) scatter.x, (float) scatter.y, (float) scatter.z);
                drawItem(pose, stack, packedLight);
                pose.popPose();
            }
            pose.popPose();
        }
        pose.popPose();
    }

    /** What the spout just let go of tips over its lip, all the way down where a basin takes it. */
    private static void renderLeaving(BasinBlockEntity basin, float partialTick, PoseStack pose, int packedLight) {
        EnumFacing facing = basin.getBlockState().getValue(BasinBlock.FACING);
        if (facing == EnumFacing.DOWN) {
            return;
        }
        boolean caught = basin.getWorld().getBlockState(basin.getPos().offset(facing)).getBlock() instanceof BasinBlock;
        basin.getLeavingItems().forEach((stack, ticks) -> {
            float progress = 1 - (ticks - partialTick) / BasinBlockEntity.LEAVING_TIME;
            if (!caught && progress > 0.35F) {
                return;
            }
            float out = 0.55F + progress * 0.5F;
            pose.pushPose();
            pose.translate(0.5F + facing.getXOffset() * out, Math.max(-0.55F, -2 * progress * progress),
                0.5F + facing.getZOffset() * out);
            pose.mulPose(new Quaternionf().rotateY(radians(AngleHelper.horizontalAngle(facing)))
                .rotateX(radians(progress * 180)));
            drawItem(pose, stack, packedLight);
            pose.popPose();
        });
    }

    private static float radians(float degrees) {
        return (float) Math.toRadians(degrees);
    }

    private static void drawItem(PoseStack pose, ItemStack stack, int packedLight) {
        MATRIX.clear();
        pose.last().pose().get(MATRIX);

        GlStateManager.pushMatrix();
        GlStateManager.multMatrix(MATRIX);
        OpenGlHelper.setLightmapTextureCoords(OpenGlHelper.lightmapTexUnit,
            packedLight % 65536, packedLight / 65536);

        Minecraft.getMinecraft().getRenderItem()
            .renderItem(stack, ItemCameraTransforms.TransformType.GROUND);

        GlStateManager.popMatrix();
    }
}
