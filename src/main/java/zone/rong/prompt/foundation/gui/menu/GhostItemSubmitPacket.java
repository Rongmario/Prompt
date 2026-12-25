/*
 * Copyright (c) 2026 Claude Fable 5.2 / Opus 5.5/5.6, Rongmario
 * SPDX-License-Identifier: MIT
 */

package zone.rong.prompt.foundation.gui.menu;

import javax.annotation.Nullable;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.item.ItemStack;
import net.minecraft.network.PacketBuffer;
import net.minecraftforge.fml.common.network.ByteBufUtils;
import zone.rong.prompt.infrastructure.network.PromptPacket;

/** A ghost dragged in from HEI, which no click on the server stands for. */
public class GhostItemSubmitPacket extends PromptPacket {

    private int slot;

    private ItemStack stack;

    public GhostItemSubmitPacket() {}

    public GhostItemSubmitPacket(int slot, ItemStack stack) {
        this.slot = slot;
        this.stack = stack;
    }

    @Override
    public void write(PacketBuffer buffer) {
        buffer.writeVarInt(this.slot);
        ByteBufUtils.writeItemStack(buffer, this.stack);
    }

    @Override
    public void read(PacketBuffer buffer) {
        this.slot = buffer.readVarInt();
        this.stack = ByteBufUtils.readItemStack(buffer);
    }

    @Override
    public void handle(@Nullable EntityPlayer sender) {
        if (sender != null && sender.openContainer instanceof GhostItemContainer menu
            && this.slot >= 0 && this.slot < menu.ghostSlots() && menu.isEditable(this.slot)) {
            menu.setGhost(this.slot, this.stack);
        }
    }
}
