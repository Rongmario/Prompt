/*
 * Copyright (c) 2026 Claude Fable 5.2 / Opus 5.5/5.6, Rongmario
 * SPDX-License-Identifier: MIT
 */

package zone.rong.prompt.client;

import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.GlStateManager;
import net.minecraft.entity.Entity;
import net.minecraft.util.math.RayTraceResult;
import net.minecraft.util.math.Vec3d;
import net.minecraftforge.client.event.EntityViewRenderEvent;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.fml.common.eventhandler.SubscribeEvent;
import net.minecraftforge.fml.common.gameevent.TickEvent;
import net.minecraftforge.fml.relauncher.Side;
import zone.rong.prompt.Prompt;
import zone.rong.prompt.backport.animation.LerpedFloat;
import zone.rong.prompt.content.trains.entity.CarriageContraptionEntity;
import zone.rong.prompt.infrastructure.config.ClientConfig;

/** Moves the third person camera back while riding a train. */
@Mod.EventBusSubscriber(modid = Prompt.ID, value = Side.CLIENT)
public final class CameraDistanceModifier {

    /** How far behind the player the game holds the third person camera. */
    private static final double VANILLA_DISTANCE = 4;

    private static final LerpedFloat MULTIPLIER = LerpedFloat.linear().startWithValue(1);

    private CameraDistanceModifier() {}

    @SubscribeEvent
    public static void onTick(TickEvent.ClientTickEvent event) {
        if (event.phase != TickEvent.Phase.END) {
            return;
        }
        Entity player = Minecraft.getMinecraft().player;
        boolean riding = player != null && player.getRidingEntity() instanceof CarriageContraptionEntity;
        MULTIPLIER.chase(riding ? ClientConfig.MOUNTED_ZOOM : 1, riding ? 0.075 : 0.1, LerpedFloat.Chaser.EXP);
        MULTIPLIER.tickChaser();
    }

    @SubscribeEvent
    public static void onCameraSetup(EntityViewRenderEvent.CameraSetup event) {
        int view = Minecraft.getMinecraft().gameSettings.thirdPersonView;
        float multiplier = MULTIPLIER.getValue((float) event.getRenderPartialTicks());
        if (view == 0 || Math.abs(multiplier - 1) < 0.001F) {
            return;
        }
        Entity entity = event.getEntity();
        float partialTick = (float) event.getRenderPartialTicks();
        Vec3d eye = entity.getPositionEyes(partialTick);
        Vec3d back = entity.getLook(partialTick).scale(view == 2 ? 1 : -1);
        double extra = clip(entity, eye, back, VANILLA_DISTANCE * multiplier)
            - clip(entity, eye, back, VANILLA_DISTANCE);
        // The front view has already turned half way round, so backwards is the other way there.
        GlStateManager.translate(0, 0, view == 2 ? extra : -extra);
    }

    private static double clip(Entity entity, Vec3d eye, Vec3d direction, double distance) {
        RayTraceResult hit = entity.world.rayTraceBlocks(eye, eye.add(direction.scale(distance)),
            false, true, false);
        return hit == null ? distance : Math.max(0, hit.hitVec.distanceTo(eye) - 0.2);
    }
}
