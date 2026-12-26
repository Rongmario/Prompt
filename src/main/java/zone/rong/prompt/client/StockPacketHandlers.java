/*
 * Copyright (c) 2026 Claude Fable 5.2 / Opus 5.5/5.6, Rongmario
 * SPDX-License-Identifier: MIT
 */

package zone.rong.prompt.client;

import net.minecraft.util.EnumParticleTypes;
import zone.rong.prompt.AllSoundEvents;
import java.util.List;

import net.minecraft.client.Minecraft;
import net.minecraft.util.math.BlockPos;
import net.minecraft.world.World;
import net.minecraftforge.fml.relauncher.Side;
import net.minecraftforge.fml.relauncher.SideOnly;
import zone.rong.prompt.content.logistics.BigItemStack;
import zone.rong.prompt.content.logistics.stockTicker.StockTickerBlockEntity;

/** Where stock ticker and requester packets land, so the packets never name {@link Minecraft}. */
@SideOnly(Side.CLIENT)
public final class StockPacketHandlers {

    private StockPacketHandlers() {}

    public static void stock(BlockPos pos, List<BigItemStack> stacks, boolean last) {
        World world = Minecraft.getMinecraft().world;
        if (world != null && world.getTileEntity(pos) instanceof StockTickerBlockEntity ticker) {
            ticker.receiveStock(stacks, last);
        }
    }

    public static void requesterEffect(BlockPos pos, boolean success) {
        World world = Minecraft.getMinecraft().world;
        if (world == null) {
            return;
        }
        if (success) {
            AllSoundEvents.CONFIRM.playAt(world, pos, 0.5F, 1.5F, false);
            AllSoundEvents.STOCK_LINK.playAt(world, pos, 1, 1, false);
            return;
        }
        AllSoundEvents.DENY.playAt(world, pos, 0.5F, 1, false);
        world.spawnParticle(EnumParticleTypes.CRIT_MAGIC, pos.getX() + 0.5, pos.getY() + 1.5,
            pos.getZ() + 0.5, 0, 0, 0);
    }
}
