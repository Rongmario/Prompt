/*
 * Copyright (c) 2026 Claude Fable 5.2 / Opus 5.5/5.6, Rongmario
 * SPDX-License-Identifier: MIT
 */

package zone.rong.prompt.content.processing.burner;

import java.util.Random;
import net.minecraft.client.Minecraft;
import net.minecraft.entity.Entity;
import net.minecraft.item.ItemStack;
import net.minecraft.util.EnumParticleTypes;
import net.minecraft.util.math.Vec3d;
import net.minecraftforge.fml.relauncher.Side;
import net.minecraftforge.fml.relauncher.SideOnly;
import org.jspecify.annotations.Nullable;
import zone.rong.prompt.api.behaviour.MovementBehaviour;
import zone.rong.prompt.backport.animation.LerpedFloat;
import zone.rong.prompt.backport.animation.LerpedFloat.Chaser;
import zone.rong.prompt.backport.render.MultiBufferSource;
import zone.rong.prompt.backport.render.PoseStack;
import zone.rong.prompt.client.BlazeBurnerRenderer;
import zone.rong.prompt.content.contraptions.ContraptionWorld;
import zone.rong.prompt.content.contraptions.behaviour.MovementContext;
import zone.rong.prompt.foundation.utility.AngleHelper;

/** The blaze of a burner that rides a structure, still watching the player. */
public class BlazeBurnerMovementBehaviour implements MovementBehaviour {

    @Override
    public @Nullable ItemStack canBeDisabledVia(MovementContext context) {
        return null;
    }

    @Override
    public boolean disableBlockEntityRendering() {
        return true;
    }

    @Override
    public void tick(MovementContext context) {
        if (!context.world.isRemote || heatOf(context) == HeatLevel.NONE || context.position == null) {
            return;
        }
        Random random = context.world.rand;
        if (random.nextInt(3) == 0 && context.motion.length() < 1 / 64.0D) {
            context.world.spawnParticle(EnumParticleTypes.SMOKE_LARGE,
                context.position.x + (random.nextDouble() - 0.5D) * 0.25D, context.position.y,
                context.position.z + (random.nextDouble() - 0.5D) * 0.25D, 0, 0, 0);
        }
        turnHead(context);
    }

    @SideOnly(Side.CLIENT)
    private static void turnHead(MovementContext context) {
        LerpedFloat head = headAngle(context);
        float angle = head.getValue();
        head.chase(angle + AngleHelper.shortestAngleDiff(angle, lookingAt(context)), 0.5D, Chaser.exp(5));
        head.tickChaser();
    }

    @SideOnly(Side.CLIENT)
    private static LerpedFloat headAngle(MovementContext context) {
        if (!(context.temporaryData instanceof LerpedFloat)) {
            context.temporaryData = LerpedFloat.angular().startWithValue(lookingAt(context));
        }
        return (LerpedFloat) context.temporaryData;
    }

    @SideOnly(Side.CLIENT)
    private static float lookingAt(MovementContext context) {
        Entity camera = Minecraft.getMinecraft().getRenderViewEntity();
        if (camera == null || camera.isInvisible() || context.position == null
            || context.contraption.entity == null) {
            return 0;
        }
        Vec3d towards = context.contraption.entity.reverseRotation(
            camera.getPositionVector().subtract(context.position), 1.0F);
        return (float) Math.toDegrees(-Math.atan2(towards.z, towards.x)) - 90;
    }

    private static HeatLevel heatOf(MovementContext context) {
        return context.state.getBlock() instanceof BlazeBurnerBlock
            ? context.state.getValue(BlazeBurnerBlock.HEAT_LEVEL) : HeatLevel.NONE;
    }

    /** A burner on the move never looks banked down. */
    @Override
    @SideOnly(Side.CLIENT)
    public void renderInContraption(MovementContext context, ContraptionWorld renderWorld, PoseStack pose,
                                    MultiBufferSource buffer, float partialTick, int packedLight) {
        HeatLevel heat = heatOf(context);
        if (heat == HeatLevel.NONE) {
            return;
        }
        BlazeBurnerRenderer.draw(heat.isAtLeast(HeatLevel.FADING) ? heat : HeatLevel.FADING, 0,
            headAngle(context).getValue(partialTick),
            context.blockEntityData != null && context.blockEntityData.getBoolean("Goggles"), false, false,
            context.localPos.hashCode(), partialTick, pose, buffer);
    }
}
