/*
 * Copyright (c) 2026 Rongmario
 * SPDX-License-Identifier: LGPL-3.0-only
 */

package zone.rong.prompt.content.equipment.toolbox;

import javax.annotation.Nullable;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.network.PacketBuffer;
import net.minecraft.tileentity.TileEntity;
import net.minecraft.util.math.BlockPos;
import zone.rong.prompt.infrastructure.network.PromptPacket;

/**
 * A player picked a compartment for a hotbar slot, or gave one back. A compartment of -1 is a
 * hand-back.
 */
public class ToolboxEquipPacket extends PromptPacket {

    private BlockPos pos;
    private int compartment;
    private int hotbarSlot;

    public ToolboxEquipPacket() {}

    public ToolboxEquipPacket(BlockPos pos, int compartment, int hotbarSlot) {
        this.pos = pos;
        this.compartment = compartment;
        this.hotbarSlot = hotbarSlot;
    }

    @Override
    public void write(PacketBuffer buffer) {
        buffer.writeBlockPos(this.pos);
        buffer.writeVarInt(this.compartment + 1);
        buffer.writeVarInt(this.hotbarSlot);
    }

    @Override
    public void read(PacketBuffer buffer) {
        this.pos = buffer.readBlockPos();
        this.compartment = buffer.readVarInt() - 1;
        this.hotbarSlot = buffer.readVarInt();
    }

    @Override
    public void handle(@Nullable EntityPlayer sender) {
        if (sender == null || this.hotbarSlot < 0 || this.hotbarSlot > 8) {
            return;
        }

        ToolboxHandler.unequip(sender, this.hotbarSlot, false);
        if (this.compartment < 0 || this.compartment >= ToolboxInventory.COMPARTMENTS
            || !ToolboxHandler.withinRange(sender, this.pos)) {
            return;
        }

        TileEntity blockEntity = sender.world.getTileEntity(this.pos);
        if (!(blockEntity instanceof ToolboxBlockEntity toolbox)) {
            return;
        }
        if (toolbox.inventory.filters.get(this.compartment).isEmpty()) {
            return;
        }

        ToolboxHandler.equip(sender, this.hotbarSlot, this.pos, this.compartment);
        toolbox.connectPlayer(this.compartment, sender, this.hotbarSlot);
    }
}
