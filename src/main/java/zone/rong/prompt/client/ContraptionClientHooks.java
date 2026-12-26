/*
 * Copyright (c) 2026 Claude Fable 5.2 / Opus 5.5/5.6, Rongmario
 * SPDX-License-Identifier: MIT
 */

package zone.rong.prompt.client;

import net.minecraft.client.Minecraft;
import net.minecraft.entity.Entity;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.util.math.Vec3d;
import net.minecraftforge.fml.relauncher.Side;
import net.minecraftforge.fml.relauncher.SideOnly;
import zone.rong.prompt.content.contraptions.sync.ClientMotionPacket;
import zone.rong.prompt.infrastructure.network.PromptNetwork;

/**
 * The two things contraption collision needs to know about the client that common code cannot ask.
 *
 * <p>Only ever called behind a {@code world.isRemote} check, which is what keeps
 * {@link Minecraft} off a dedicated server's class path.
 */
@SideOnly(Side.CLIENT)
public final class ContraptionClientHooks {

    private ContraptionClientHooks() {}

    /**
     * Another player on this client. Their own client resolves their collision and tells the
     * server, so this one must not move them too.
     */
    public static boolean isOtherPlayer(Entity entity) {
        return entity instanceof EntityPlayer && entity != Minecraft.getMinecraft().player;
    }

    /**
     * Tells the server where the local player ended up. The client's answer is the one that
     * counts, because the server cannot see the structure's blocks at all.
     */
    public static void reportMotion(Entity entity, Vec3d motion, boolean onGround, float limbSwing) {
        if (entity != Minecraft.getMinecraft().player) {
            return;
        }
        PromptNetwork.sendToServer(new ClientMotionPacket(motion, onGround, limbSwing));
    }
}
