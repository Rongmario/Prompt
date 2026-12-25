/*
 * Copyright (c) 2026 Claude Fable 5.2 / Opus 5.5/5.6, Rongmario
 * SPDX-License-Identifier: MIT
 */

package zone.rong.prompt.infrastructure.network;

import javax.annotation.Nullable;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.item.ItemStack;
import net.minecraft.network.PacketBuffer;
import net.minecraftforge.event.entity.player.PlayerInteractEvent;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.fml.common.eventhandler.SubscribeEvent;
import net.minecraftforge.fml.relauncher.Side;
import zone.rong.prompt.Prompt;
import zone.rong.prompt.content.equipment.zapper.terrainzapper.WorldshaperItem;

/** The player swung at thin air, which Forge only tells the client about. */
@Mod.EventBusSubscriber(value = Side.CLIENT, modid = Prompt.ID)
public class LeftClickPacket extends PromptPacket {

    @SubscribeEvent
    public static void onLeftClickEmpty(PlayerInteractEvent.LeftClickEmpty event) {
        if (event.getItemStack().getItem() instanceof WorldshaperItem) {
            PromptNetwork.sendToServer(new LeftClickPacket());
        }
    }

    @Override
    public void write(PacketBuffer buffer) {}

    @Override
    public void read(PacketBuffer buffer) {}

    @Override
    public void handle(@Nullable EntityPlayer sender) {
        if (sender == null) {
            return;
        }
        ItemStack held = sender.getHeldItemMainhand();
        if (held.getItem() instanceof WorldshaperItem) {
            WorldshaperItem.pickTarget(held, sender);
        }
    }
}
