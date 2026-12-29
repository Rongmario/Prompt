/*
 * Copyright (c) 2026 Claude Fable 5.2 / Opus 5.5/5.6, Rongmario
 * SPDX-License-Identifier: MIT
 */

package zone.rong.prompt.content.contraptions.actors.controls;

import net.minecraftforge.fml.relauncher.Side;
import net.minecraftforge.fml.relauncher.SideOnly;
import zone.rong.prompt.api.behaviour.MovementBehaviour;
import zone.rong.prompt.backport.animation.LerpedFloat;
import zone.rong.prompt.backport.render.MultiBufferSource;
import zone.rong.prompt.backport.render.PoseStack;
import zone.rong.prompt.client.ControlsRenderer;
import zone.rong.prompt.content.contraptions.ContraptionWorld;
import zone.rong.prompt.content.contraptions.behaviour.MovementContext;

/** Draws the cover and the two levers of train controls, which move while someone drives. */
public class ControlsMovementBehaviour implements MovementBehaviour {

    public static class LeverAngles {

        public final LerpedFloat steering = LerpedFloat.linear();

        public final LerpedFloat speed = LerpedFloat.linear();

        public final LerpedFloat equip = LerpedFloat.linear();
    }

    public static LeverAngles angles(MovementContext context) {
        if (!(context.temporaryData instanceof LeverAngles)) {
            context.temporaryData = new LeverAngles();
        }
        return (LeverAngles) context.temporaryData;
    }

    @Override
    public void tick(MovementContext context) {
        if (context.world.isRemote) {
            LeverAngles angles = angles(context);
            angles.steering.tickChaser();
            angles.speed.tickChaser();
            angles.equip.tickChaser();
        }
    }

    @Override
    @SideOnly(Side.CLIENT)
    public void renderInContraption(MovementContext context, ContraptionWorld renderWorld,
                                    PoseStack pose, MultiBufferSource buffer, float partialTick,
                                    int packedLight) {
        ControlsRenderer.renderInContraption(context, pose, buffer, partialTick, packedLight);
    }
}
