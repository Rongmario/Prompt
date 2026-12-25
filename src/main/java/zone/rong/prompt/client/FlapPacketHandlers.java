/*
 * Copyright (c) 2026 Claude Fable 5.2 / Opus 5.5/5.6, Rongmario
 * SPDX-License-Identifier: MIT
 */

package zone.rong.prompt.client;

import net.minecraft.client.Minecraft;
import net.minecraft.util.EnumFacing;
import net.minecraft.util.math.BlockPos;
import net.minecraft.world.World;
import net.minecraftforge.fml.relauncher.Side;
import net.minecraftforge.fml.relauncher.SideOnly;
import zone.rong.prompt.content.logistics.funnel.FunnelBlockEntity;
import zone.rong.prompt.content.logistics.tunnel.BeltTunnelBlockEntity;

/** Where the funnel and tunnel flap packets land, so the packets never name {@link Minecraft}. */
@SideOnly(Side.CLIENT)
public final class FlapPacketHandlers {

    private FlapPacketHandlers() {}

    public static void funnel(BlockPos pos, boolean inward) {
        World world = Minecraft.getMinecraft().world;
        if (world != null && world.getTileEntity(pos) instanceof FunnelBlockEntity funnel) {
            funnel.flap(inward);
        }
    }

    public static void tunnel(BlockPos pos, EnumFacing side, boolean inward) {
        World world = Minecraft.getMinecraft().world;
        if (world != null && world.getTileEntity(pos) instanceof BeltTunnelBlockEntity tunnel) {
            tunnel.flap(side, inward);
        }
    }
}
