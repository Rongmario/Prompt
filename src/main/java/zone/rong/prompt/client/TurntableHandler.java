/*
 * Copyright (c) 2026 Claude Fable 5.2 / Opus 5.5/5.6, Rongmario
 * SPDX-License-Identifier: MIT
 */

package zone.rong.prompt.client;

import net.minecraft.client.Minecraft;
import net.minecraft.client.entity.EntityPlayerSP;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.MathHelper;
import net.minecraftforge.fml.relauncher.Side;
import net.minecraftforge.fml.relauncher.SideOnly;
import zone.rong.prompt.content.kinetics.turntable.TurntableBlockEntity;
import zone.rong.prompt.foundation.utility.VecHelper;

/** Turns the player's view along with the turntable they stand on, less so towards its rim. */
@SideOnly(Side.CLIENT)
public final class TurntableHandler {

    private TurntableHandler() {}

    public static void onRenderFrame(float partialTick) {
        Minecraft client = Minecraft.getMinecraft();
        EntityPlayerSP player = client.player;
        if (player == null || !player.onGround || client.isGamePaused()) {
            return;
        }
        BlockPos pos = new BlockPos(player.posX, player.posY - 1.0E-5D, player.posZ);
        if (!(client.world.getTileEntity(pos) instanceof TurntableBlockEntity turntable)) {
            return;
        }

        float speed = turntable.getSpeed() * 2 / 3.0F * client.getTickLength();
        double fromCentre = player.getPositionVector().distanceTo(VecHelper.getCenterOf(pos));
        if (fromCentre > 1 / 4.0D) {
            speed *= (float) MathHelper.clamp((1 / 2.0D - fromCentre) * 2, 0, 1);
        }

        float turn = speed * partialTick;
        player.rotationYaw -= turn;
        // The camera blends from the previous yaw, which would trail behind a turn made mid-tick.
        player.prevRotationYaw -= turn;
        player.renderYawOffset -= turn;
    }
}
