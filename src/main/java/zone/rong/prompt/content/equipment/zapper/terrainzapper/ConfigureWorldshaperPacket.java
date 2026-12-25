/*
 * Copyright (c) 2026 Claude Fable 5.2 / Opus 5.5/5.6, Rongmario
 * SPDX-License-Identifier: MIT
 */

package zone.rong.prompt.content.equipment.zapper.terrainzapper;

import javax.annotation.Nullable;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.item.ItemStack;
import net.minecraft.network.PacketBuffer;
import net.minecraft.util.EnumHand;
import zone.rong.prompt.infrastructure.network.PromptPacket;

/**
 * The brush, tool and width a player picked in the shaper's window.
 */
public class ConfigureWorldshaperPacket extends PromptPacket {

    private EnumHand hand;

    private TerrainBrush brush;

    private TerrainTool tool;

    private int size;

    public ConfigureWorldshaperPacket() {}

    public ConfigureWorldshaperPacket(EnumHand hand, TerrainBrush brush, TerrainTool tool,
                                      int size) {
        this.hand = hand;
        this.brush = brush;
        this.tool = tool;
        this.size = size;
    }

    @Override
    public void write(PacketBuffer buffer) {
        buffer.writeBoolean(this.hand == EnumHand.MAIN_HAND);
        buffer.writeVarInt(this.brush.ordinal());
        buffer.writeVarInt(this.tool.ordinal());
        buffer.writeVarInt(this.size);
    }

    @Override
    public void read(PacketBuffer buffer) {
        this.hand = buffer.readBoolean() ? EnumHand.MAIN_HAND : EnumHand.OFF_HAND;
        this.brush = TerrainBrush.values()[buffer.readVarInt() % TerrainBrush.values().length];
        this.tool = TerrainTool.values()[buffer.readVarInt() % TerrainTool.values().length];
        this.size = buffer.readVarInt();
    }

    @Override
    public void handle(@Nullable EntityPlayer sender) {
        if (sender == null) {
            return;
        }
        ItemStack shaper = sender.getHeldItem(this.hand);
        if (shaper.getItem() instanceof WorldshaperItem) {
            WorldshaperItem.configure(shaper, this.brush, this.tool, this.size);
        }
    }
}
