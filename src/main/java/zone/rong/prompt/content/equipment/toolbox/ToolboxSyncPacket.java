/*
 * Copyright (c) 2026 Claude Fable 5.2 / Opus 5.5/5.6, Rongmario
 * SPDX-License-Identifier: MIT
 */

package zone.rong.prompt.content.equipment.toolbox;

import javax.annotation.Nullable;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.network.PacketBuffer;
import net.minecraftforge.fml.common.network.ByteBufUtils;
import zone.rong.prompt.client.ToolboxSyncHandler;
import zone.rong.prompt.infrastructure.network.PromptPacket;

/** Tells a player which of their hotbar slots are on loan from a toolbox. */
public class ToolboxSyncPacket extends PromptPacket {

    private NBTTagCompound slots;

    public ToolboxSyncPacket() {}

    public ToolboxSyncPacket(NBTTagCompound slots) {
        this.slots = slots;
    }

    @Override
    public void write(PacketBuffer buffer) {
        ByteBufUtils.writeTag(buffer, this.slots);
    }

    @Override
    public void read(PacketBuffer buffer) {
        this.slots = ByteBufUtils.readTag(buffer);
    }

    @Override
    public void handle(@Nullable EntityPlayer sender) {
        ToolboxSyncHandler.accept(this.slots);
    }
}
