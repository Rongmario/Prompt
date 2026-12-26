/*
 * Copyright (c) 2026 Claude Fable 5.2 / Opus 5.5/5.6, Rongmario
 * SPDX-License-Identifier: MIT
 */

package zone.rong.prompt.client;

import net.minecraft.util.EnumFacing;
import net.minecraft.world.World;
import zone.rong.prompt.content.logistics.stockTicker.StockTickerBlock;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.texture.TextureAtlasSprite;
import net.minecraft.util.math.MathHelper;
import net.minecraftforge.fml.relauncher.Side;
import net.minecraftforge.fml.relauncher.SideOnly;
import org.joml.Quaternionf;
import zone.rong.prompt.backport.animation.AnimationTickHolder;
import zone.rong.prompt.backport.render.BlockEntityRenderer;
import zone.rong.prompt.backport.render.ModelBuffer;
import zone.rong.prompt.backport.render.MultiBufferSource;
import zone.rong.prompt.backport.render.PartialModel;
import zone.rong.prompt.backport.render.PoseStack;
import zone.rong.prompt.backport.render.SpriteShift;
import zone.rong.prompt.content.processing.burner.BlazeBurnerBlock;
import zone.rong.prompt.content.processing.burner.BlazeBurnerBlockEntity;
import zone.rong.prompt.content.processing.burner.HeatLevel;
import zone.rong.prompt.foundation.utility.AngleHelper;

/** The blaze in its cage, with the rods floating round it and the flame it throws while working. */
@SideOnly(Side.CLIENT)
public final class BlazeBurnerRenderer extends BlockEntityRenderer<BlazeBurnerBlockEntity> {

    private static final int FULL_BRIGHT = 0xF000F0;

    @Override
    public void render(BlazeBurnerBlockEntity blockEntity, float partialTick, PoseStack pose,
                       MultiBufferSource buffer, int packedLight, int packedOverlay) {
        HeatLevel heat = blockEntity.getBlockState().getValue(BlazeBurnerBlock.HEAT_LEVEL);
        if (heat == HeatLevel.NONE) {
            return;
        }
        draw(heat, blockEntity.getHeadAnimation().getValue(partialTick) * 0.175F,
            blockEntity.getHeadAngle().getValue(partialTick), blockEntity.hasGoggles(),
            keepsStock(blockEntity), true,
            blockEntity.getPos().hashCode(), partialTick, pose, buffer);
    }

    private static boolean keepsStock(BlazeBurnerBlockEntity burner) {
        World world = burner.getWorld();
        for (EnumFacing side : EnumFacing.HORIZONTALS) {
            for (int up = 0; up <= 1; up++) {
                if (world.getBlockState(burner.getPos().offset(side).up(up)).getBlock()
                    instanceof StockTickerBlock) {
                    return true;
                }
            }
        }
        return false;
    }

    /**
     * @param animation how far the head has ducked, which past most of the way also shows the flame
     * @param angle where the head looks, in degrees
     * @param seed keeps neighbouring burners from bobbing together
     */
    public static void draw(HeatLevel heat, float animation, float angle, boolean goggles, boolean hat,
                     boolean flame,
                     int seed, float partialTick, PoseStack pose, MultiBufferSource buffer) {
        boolean covered = animation > 0.125F;
        boolean lively = heat.isAtLeast(HeatLevel.FADING);
        boolean seething = heat == HeatLevel.SEETHING;
        float time = (float) AnimationTickHolder.getRenderTime(partialTick);
        double phase = (time + Math.floorMod(seed, 13) * 16) / 16.0D % (2 * Math.PI);
        float reach = 1.0F / (lively ? 64 : 16);
        float bob = MathHelper.sin((float) phase) * reach;
        float headY = bob - animation * 0.75F;
        float yRot = AngleHelper.rad(angle);

        PartialModel head;
        if (seething) {
            head = covered ? AllPartialModels.BLAZE_SUPER_ACTIVE : AllPartialModels.BLAZE_SUPER;
        } else if (lively) {
            head = covered && heat.isAtLeast(HeatLevel.KINDLED)
                ? AllPartialModels.BLAZE_ACTIVE : AllPartialModels.BLAZE_IDLE;
        } else {
            head = AllPartialModels.BLAZE_INERT;
        }
        emit(head, yRot, headY, pose, buffer);

        if (goggles) {
            emit(head == AllPartialModels.BLAZE_INERT ? AllPartialModels.BLAZE_GOGGLES_SMALL
                : AllPartialModels.BLAZE_GOGGLES, yRot, headY + 0.5F, pose, buffer);
        }

        if (hat) {
            boolean small = head == AllPartialModels.BLAZE_INERT;
            pose.pushPose();
            pose.translate(0.5F, headY + (small ? 0.625F : 0.75F), 0.5F);
            pose.mulPose(new Quaternionf().rotateY(yRot + (float) Math.PI));
            if (small) {
                pose.scale(0.75F, 0.75F, 0.75F);
            }
            ModelBuffer.emit(AllPartialModels.LOGISTICS_HAT.get(), pose,
                buffer.getBuffer(PromptRenderTypes.BLOCK_CUTOUT_LIT), FULL_BRIGHT, 0);
            pose.popPose();
        }

        if (lively) {
            float first = MathHelper.sin((float) (phase + Math.PI)) * reach;
            float second = MathHelper.sin((float) (phase + Math.PI / 2)) * reach;
            emit(seething ? AllPartialModels.BLAZE_SUPER_RODS : AllPartialModels.BLAZE_RODS, 0,
                first + animation + 0.125F, pose, buffer);
            emit(seething ? AllPartialModels.BLAZE_SUPER_RODS_2 : AllPartialModels.BLAZE_RODS_2, 0,
                second + animation - 3 / 16.0F, pose, buffer);
        }

        if (flame && covered && lively) {
            drawFlame(seething ? AllSpriteShifts.SUPER_BURNER_FLAME : AllSpriteShifts.BURNER_FLAME,
                1 / 32.0F + heat.ordinal() / 64.0F, time, yRot, pose, buffer);
        }
    }

    /** The sheet holds the flame two by two, so it scrolls both ways without showing an edge. */
    private static void drawFlame(SpriteShift shift, float speed, float time, float yRot, PoseStack pose,
                                  MultiBufferSource buffer) {
        float uScroll = speed * time / 2 % 1 / 2;
        float vScroll = speed * time % 1 / 2;
        TextureAtlasSprite from = shift.original();

        pose.pushPose();
        turn(pose, yRot);
        ModelBuffer.emit(AllPartialModels.BLAZE_FLAME.get(), pose,
            buffer.getBuffer(PromptRenderTypes.sheet(shift.sheetTexture())), FULL_BRIGHT, 0, 0xFFFFFFFF,
            (u, v, out) -> {
                out[0] = from.getUnInterpolatedU(u) / 32.0F + uScroll;
                out[1] = from.getUnInterpolatedV(v) / 32.0F + vScroll;
            });
        pose.popPose();
    }

    private static void emit(PartialModel model, float yRot, float y, PoseStack pose,
                             MultiBufferSource buffer) {
        pose.pushPose();
        pose.translate(0, y, 0);
        turn(pose, yRot);
        ModelBuffer.emit(model.get(), pose, buffer.getBuffer(PromptRenderTypes.BLOCK_CUTOUT_LIT),
            FULL_BRIGHT, 0);
        pose.popPose();
    }

    private static void turn(PoseStack pose, float yRot) {
        pose.translate(0.5F, 0.5F, 0.5F);
        pose.mulPose(new Quaternionf().rotateY(yRot));
        pose.translate(-0.5F, -0.5F, -0.5F);
    }
}
