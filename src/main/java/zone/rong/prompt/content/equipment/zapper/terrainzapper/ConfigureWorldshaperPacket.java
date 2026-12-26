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
import net.minecraft.util.math.BlockPos;
import zone.rong.prompt.infrastructure.network.PromptPacket;

public class ConfigureWorldshaperPacket extends PromptPacket {

    private EnumHand hand;

    private TerrainBrush brush;

    private TerrainTool tool;

    private PlacementOption placement;

    private PlacementPattern pattern;

    private BlockPos params;

    public ConfigureWorldshaperPacket() {}

    public ConfigureWorldshaperPacket(EnumHand hand, TerrainBrush brush, TerrainTool tool,
                                      PlacementOption placement, PlacementPattern pattern,
                                      int[] params) {
        this.hand = hand;
        this.brush = brush;
        this.tool = tool;
        this.placement = placement;
        this.pattern = pattern;
        this.params = new BlockPos(params[0], params[1], params[2]);
    }

    @Override
    public void write(PacketBuffer buffer) {
        buffer.writeEnumValue(this.hand);
        buffer.writeEnumValue(this.brush);
        buffer.writeEnumValue(this.tool);
        buffer.writeEnumValue(this.placement);
        buffer.writeEnumValue(this.pattern);
        buffer.writeBlockPos(this.params);
    }

    @Override
    public void read(PacketBuffer buffer) {
        this.hand = buffer.readEnumValue(EnumHand.class);
        this.brush = buffer.readEnumValue(TerrainBrush.class);
        this.tool = buffer.readEnumValue(TerrainTool.class);
        this.placement = buffer.readEnumValue(PlacementOption.class);
        this.pattern = buffer.readEnumValue(PlacementPattern.class);
        this.params = buffer.readBlockPos();
    }

    @Override
    public void handle(@Nullable EntityPlayer sender) {
        if (sender == null) {
            return;
        }
        ItemStack shaper = sender.getHeldItem(this.hand);
        if (shaper.getItem() instanceof WorldshaperItem) {
            WorldshaperItem.configure(shaper, this.brush, this.tool, this.placement, this.pattern,
                this.params.getX(), this.params.getY(), this.params.getZ());
        }
    }
}
