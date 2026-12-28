/*
 * Copyright (c) 2026 Claude Fable 5.2 / Opus 5.5/5.6, Rongmario
 * SPDX-License-Identifier: MIT
 */

package zone.rong.prompt.client;

import java.util.Map;

import net.minecraft.block.state.IBlockState;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.GlStateManager;
import net.minecraft.client.renderer.RenderHelper;
import net.minecraft.client.renderer.texture.TextureAtlasSprite;
import net.minecraft.item.ItemStack;
import net.minecraft.util.EnumFacing;
import net.minecraft.util.math.MathHelper;
import net.minecraftforge.fml.relauncher.Side;
import net.minecraftforge.fml.relauncher.SideOnly;
import org.joml.Quaternionf;
import zone.rong.prompt.backport.animation.AnimationTickHolder;
import zone.rong.prompt.backport.render.BlockEntityRenderer;
import zone.rong.prompt.backport.render.ModelBuffer;
import zone.rong.prompt.backport.render.MultiBufferSource;
import zone.rong.prompt.backport.render.PoseStack;
import zone.rong.prompt.backport.render.SuperByteBufferCache;
import zone.rong.prompt.backport.render.VertexConsumer;
import zone.rong.prompt.content.kinetics.crafter.GroupedItems;
import zone.rong.prompt.content.kinetics.crafter.MechanicalCrafterBlock;
import zone.rong.prompt.content.kinetics.crafter.MechanicalCrafterBlockEntity;
import zone.rong.prompt.content.kinetics.crafter.MechanicalCrafterBlockEntity.Phase;
import zone.rong.prompt.content.kinetics.crafter.RecipeGridHandler;
import zone.rong.prompt.foundation.utility.AngleHelper;
import zone.rong.prompt.foundation.utility.Pointing;

/**
 * The crafter's cog, its lid, and the arrow showing where it passes its items.
 *
 * <p>Create animates the belt and the lid while a chain runs, and draws the gathered grid on the
 * face. Prompt draws both parts still.
 */
@SideOnly(Side.CLIENT)
public final class MechanicalCrafterRenderer
    extends BlockEntityRenderer<MechanicalCrafterBlockEntity> {

    @Override
    public void render(MechanicalCrafterBlockEntity blockEntity, float partialTick, PoseStack pose,
                       MultiBufferSource buffer, int packedLight, int packedOverlay) {
        IBlockState state = blockEntity.getBlockState();
        if (!(state.getBlock() instanceof MechanicalCrafterBlock)) {
            return;
        }
        EnumFacing facing = state.getValue(MechanicalCrafterBlock.HORIZONTAL_FACING);
        this.renderItems(blockEntity, partialTick, state, facing, pose, packedLight);
        KineticBlockEntityRenderer.renderRotating(
            SuperByteBufferCache.partialFacingVertical(AllPartialModels.SHAFTLESS_COGWHEEL, facing),
            blockEntity, facing.getAxis(),
            KineticBlockEntityRenderer.angle(blockEntity, partialTick, blockEntity.getSpeed()), pose,
            buffer.getBuffer(PromptRenderTypes.BLOCK_CUTOUT_LIT), packedLight);

        Phase phase = blockEntity.phase;
        VertexConsumer consumer = buffer.getBuffer(PromptRenderTypes.BLOCK_CUTOUT_LIT);
        pose.pushPose();
        pose.translate(0.5F, 0.5F, 0.5F);
        pose.mulPose(new Quaternionf()
            .rotateY(AngleHelper.rad(AngleHelper.horizontalAngle(facing)))
            .rotateZ(AngleHelper.rad(state.getValue(MechanicalCrafterBlock.POINTING).getXRotation())));
        pose.translate(-0.5F, -0.5F, -0.5F);
        if ((blockEntity.covered || phase != Phase.IDLE) && phase != Phase.CRAFTING && phase != Phase.INSERTING) {
            ModelBuffer.emit(AllPartialModels.MECHANICAL_CRAFTER_LID.get(), pose, consumer, packedLight,
                packedOverlay);
        }
        if (RecipeGridHandler.getTargetingCrafter(blockEntity) == null) {
            ModelBuffer.emit(AllPartialModels.MECHANICAL_CRAFTER_ARROW.get(), pose, consumer, packedLight,
                packedOverlay);
        } else {
            ModelBuffer.emit(AllPartialModels.MECHANICAL_CRAFTER_BELT_FRAME.get(), pose, consumer, packedLight,
                packedOverlay);
            // The belt shows the next of the four frames drawn side by side in its texture.
            int frame = phase != Phase.EXPORTING ? 0
                : (int) (blockEntity.getCountDownSpeed() / 128.0F * AnimationTickHolder.getTicks()) % 4;
            TextureAtlasSprite sprite = Minecraft.getMinecraft().getTextureMapBlocks()
                .getAtlasSprite("prompt:block/crafter_thingies");
            float shift = frame / 4.0F * (sprite.getMaxU() - sprite.getMinU());
            ModelBuffer.emit(AllPartialModels.MECHANICAL_CRAFTER_BELT.get(), pose, consumer, packedLight,
                packedOverlay, -1, (u, v, out) -> {
                    out[0] = u + shift;
                    out[1] = v;
                });
        }
        pose.popPose();
    }

    /**
     * The held item, or the grid being gathered: sliding on to the next crafter, then drawing
     * together and shrinking while the result spins up out of it.
     */
    private void renderItems(MechanicalCrafterBlockEntity blockEntity, float partialTick, IBlockState state,
                             EnumFacing facing, PoseStack pose, int packedLight) {
        Phase phase = blockEntity.phase;
        ItemStack held = blockEntity.getInventory().getStackInSlot(0);
        if (phase == Phase.IDLE && held.isEmpty()) {
            return;
        }
        float ahead = blockEntity.getCountDownSpeed() * partialTick;

        pose.pushPose();
        pose.translate(0.5F + facing.getXOffset() * 0.58F, 0.5F, 0.5F + facing.getZOffset() * 0.58F);
        if (phase == Phase.EXPORTING) {
            float progress = MathHelper.clamp((1000 - blockEntity.countDown + ahead) / 1000.0F, 0, 1);
            EnumFacing target = MechanicalCrafterBlock.getTargetDirection(state);
            pose.translate(target.getXOffset() * progress * 0.75F, target.getYOffset() * progress * 0.75F,
                target.getZOffset() * progress * 0.75F);
        }
        pose.scale(0.5F, 0.5F, 0.5F);
        pose.mulPose(new Quaternionf().rotateY(AngleHelper.rad(AngleHelper.horizontalAngle(facing))));

        GlStateManager.pushMatrix();
        RenderHelper.enableStandardItemLighting();
        GlStateManager.enableRescaleNormal();

        if (phase == Phase.IDLE) {
            pose.pushPose();
            pose.translate(0, 0, -1 / 256.0F);
            pose.mulPose(new Quaternionf().rotateY(AngleHelper.rad(180)));
            SawRenderer.drawItem(pose, held, packedLight);
            pose.popPose();
        } else {
            GroupedItems items = blockEntity.groupedItems;
            float spacing = 0.5F;
            pose.pushPose();
            if (phase == Phase.CRAFTING) {
                items = blockEntity.groupedItemsBeforeCraft;
                items.calcStats();
                float progress = MathHelper.clamp((2000 - blockEntity.countDown + ahead) / 1000.0F, 0, 1);
                float early = MathHelper.clamp(progress * 2, 0, 1);
                float late = MathHelper.clamp(progress * 2 - 1, 0, 1);
                pose.scale(1 - late, 1 - late, 1 - late);
                pose.translate((-items.minX + (1 - items.width) / 2.0F) * early * 0.5F,
                    (-items.minY + (1 - items.height) / 2.0F) * early * 0.5F, 0);
                spacing += (1 - 4 * (progress - 0.5F) * (progress - 0.5F)) * 0.25F;
            }

            boolean onlyFirst = phase == Phase.INSERTING
                || phase == Phase.CRAFTING && blockEntity.countDown < 1000;
            int offset = 0;
            if (phase == Phase.EXPORTING) {
                Pointing pointing = state.getValue(MechanicalCrafterBlock.POINTING);
                offset = pointing == Pointing.UP ? -1 : pointing == Pointing.LEFT ? 2
                    : pointing == Pointing.RIGHT ? -2 : 1;
            }
            for (Map.Entry<Long, ItemStack> entry : items.grid.entrySet()) {
                int x = GroupedItems.x(entry.getKey());
                int y = GroupedItems.y(entry.getKey());
                if (onlyFirst && (x != 0 || y != 0) || entry.getValue().isEmpty()) {
                    continue;
                }
                pose.pushPose();
                pose.translate(x * spacing, y * spacing, 0);
                pose.mulPose(new Quaternionf().rotateY(AngleHelper.rad(180)));
                pose.translate(0, 0, (x + y * 3 + offset * 9) / 1024.0F);
                SawRenderer.drawItem(pose, entry.getValue(), packedLight);
                pose.popPose();
            }
            pose.popPose();

            ItemStack result = blockEntity.groupedItems.grid.get(GroupedItems.key(0, 0));
            if (phase == Phase.CRAFTING && result != null) {
                float progress = MathHelper.clamp((1000 - blockEntity.countDown + ahead) / 1000.0F, 0, 1);
                float early = MathHelper.clamp(progress * 2, 0, 1);
                float late = MathHelper.clamp(progress * 2 - 1, 0, 1);
                float scale = early * 1.125F * (1 + (1 - late) * 0.125F);
                pose.mulPose(new Quaternionf().rotateZ(AngleHelper.rad(early * 720)));
                pose.scale(scale, scale, scale);
                pose.mulPose(new Quaternionf().rotateY(AngleHelper.rad(180)));
                SawRenderer.drawItem(pose, result, packedLight);
            }
        }

        GlStateManager.disableRescaleNormal();
        RenderHelper.disableStandardItemLighting();
        GlStateManager.popMatrix();
        pose.popPose();
    }
}
