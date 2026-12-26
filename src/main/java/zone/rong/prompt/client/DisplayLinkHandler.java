/*
 * Copyright (c) 2026 Claude Fable 5.2 / Opus 5.5/5.6, Rongmario
 * SPDX-License-Identifier: MIT
 */

package zone.rong.prompt.client;

import net.minecraft.client.Minecraft;
import net.minecraft.item.ItemStack;
import net.minecraft.util.math.BlockPos;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.fml.common.eventhandler.SubscribeEvent;
import net.minecraftforge.fml.common.gameevent.TickEvent;
import net.minecraftforge.fml.relauncher.Side;
import zone.rong.prompt.Prompt;
import zone.rong.prompt.content.redstone.displayLink.AllDisplayBehaviours;
import zone.rong.prompt.content.redstone.displayLink.DisplayLinkBlockItem;
import zone.rong.prompt.foundation.blockEntity.behaviour.display.DisplayTarget;
import zone.rong.prompt.foundation.outliner.Outliner;

/** Outlines the block a held link has picked to write to. */
@Mod.EventBusSubscriber(modid = Prompt.ID, value = Side.CLIENT)
public final class DisplayLinkHandler {

    private static final int COLOUR = 0xFFCB74;

    private DisplayLinkHandler() {}

    @SubscribeEvent
    public static void onClientTick(TickEvent.ClientTickEvent event) {
        Minecraft mc = Minecraft.getMinecraft();
        if (event.phase != TickEvent.Phase.END || mc.player == null) {
            return;
        }
        ItemStack held = mc.player.getHeldItemMainhand();
        if (!(held.getItem() instanceof DisplayLinkBlockItem)) {
            return;
        }
        BlockPos selected = DisplayLinkBlockItem.selected(held, mc.world);
        if (selected == null) {
            return;
        }
        DisplayTarget target = AllDisplayBehaviours.targetFor(mc.world.getTileEntity(selected));
        Outliner.getInstance()
            .showAABB("displayLinkTarget", target != null ? target.bounds(mc.world, selected)
                : mc.world.getBlockState(selected).getSelectedBoundingBox(mc.world, selected))
            .colored(COLOUR)
            .lineWidth(1 / 16.0F);
    }
}
