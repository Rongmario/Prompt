/*
 * Copyright (c) 2026 Claude Fable 5.2 / Opus 5.5/5.6, Rongmario
 * SPDX-License-Identifier: MIT
 */

package zone.rong.prompt.client;

import zone.rong.prompt.content.logistics.factoryBoard.PanelSlot;
import java.util.UUID;

import net.minecraft.block.state.IBlockState;
import net.minecraft.client.Minecraft;
import net.minecraft.item.ItemStack;
import net.minecraft.tileentity.TileEntity;
import net.minecraft.util.EnumFacing;
import net.minecraft.util.math.BlockPos;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.fml.common.eventhandler.SubscribeEvent;
import net.minecraftforge.fml.common.gameevent.TickEvent;
import net.minecraftforge.fml.relauncher.Side;
import net.minecraftforge.fml.relauncher.SideOnly;
import zone.rong.prompt.AllSoundEvents;
import zone.rong.prompt.Prompt;
import zone.rong.prompt.content.logistics.factoryBoard.FactoryPanelBehaviour;
import zone.rong.prompt.content.logistics.factoryBoard.FactoryPanelBlockEntity;
import zone.rong.prompt.content.logistics.packagerLink.LogisticallyLinkedBehaviour;
import zone.rong.prompt.content.logistics.packagerLink.LogisticallyLinkedBlockItem;
import zone.rong.prompt.content.logistics.packagerLink.PackagerLinkBlock;
import zone.rong.prompt.content.logistics.packagerLink.PackagerLinkBlockEntity;
import zone.rong.prompt.foundation.blockEntity.behaviour.BlockEntityBehaviour;
import zone.rong.prompt.foundation.outliner.Outliner;

/** The outlines around a held item's network and the signal a link gives off. */
@SideOnly(Side.CLIENT)
@Mod.EventBusSubscriber(value = Side.CLIENT, modid = Prompt.ID)
public final class LogisticsLinkEffects {

    private static final int RANGE = 64;

    private static int ticks;

    private LogisticsLinkEffects() {}

    public static void signal(BlockPos pos) {
        Minecraft mc = Minecraft.getMinecraft();
        if (mc.world == null) {
            return;
        }
        double x = pos.getX() + 0.5;
        double y = pos.getY() + 0.5;
        double z = pos.getZ() + 0.5;
        boolean downward = false;
        if (mc.world.getTileEntity(pos) instanceof PackagerLinkBlockEntity link) {
            link.pulse();
            IBlockState state = link.getBlockState();
            downward = state.getBlock() instanceof PackagerLinkBlock
                && state.getValue(PackagerLinkBlock.FACING) == EnumFacing.UP;
        }
        AllSoundEvents.STOCK_LINK.playAt(mc.world, pos, 0.75F, 1.25F, false);
        mc.effectRenderer.addEffect(
            new WiFiParticle(mc.world, x, y + (downward ? -1 : 1), z, downward));
    }

    @SubscribeEvent
    public static void onTick(TickEvent.ClientTickEvent event) {
        Minecraft mc = Minecraft.getMinecraft();
        if (event.phase != TickEvent.Phase.END || mc.world == null || mc.player == null
            || mc.isGamePaused()) {
            return;
        }
        ItemStack held = mc.player.getHeldItemMainhand();
        if (!(held.getItem() instanceof LogisticallyLinkedBlockItem)) {
            return;
        }
        UUID network = LogisticallyLinkedBlockItem.getFrequency(held);
        if (network == null) {
            return;
        }
        int color = ticks++ % 16 < 8 ? 0x708DAD : 0x90ADCD;
        for (TileEntity entity : mc.world.loadedTileEntityList) {
            BlockPos pos = entity.getPos();
            if (mc.player.getDistanceSqToCenter(pos) > RANGE * RANGE || !linked(entity, network)) {
                continue;
            }
            Outliner.getInstance()
                .chaseAABB("linked" + pos.toLong(),
                    mc.world.getBlockState(pos).getBoundingBox(mc.world, pos).offset(pos))
                .colored(color).lineWidth(1 / 32.0F);
        }
    }

    private static boolean linked(TileEntity entity, UUID network) {
        if (entity instanceof FactoryPanelBlockEntity gauge) {
            for (PanelSlot slot : PanelSlot.values()) {
                FactoryPanelBehaviour panel = gauge.getPanel(slot);
                if (panel.active && network.equals(panel.network)) {
                    return true;
                }
            }
            return false;
        }
        LogisticallyLinkedBehaviour link =
            BlockEntityBehaviour.get(entity, LogisticallyLinkedBehaviour.TYPE);
        return link != null && network.equals(link.freqId);
    }
}
