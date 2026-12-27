/*
 * Copyright (c) 2026 Claude Fable 5.2 / Opus 5.5/5.6, Rongmario
 * SPDX-License-Identifier: MIT
 */

package zone.rong.prompt.content.schematics;

import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.entity.player.InventoryPlayer;
import net.minecraft.network.PacketBuffer;
import net.minecraft.util.Mirror;
import net.minecraft.util.Rotation;
import net.minecraft.util.math.BlockPos;
import org.jetbrains.annotations.Nullable;

import zone.rong.prompt.infrastructure.network.PromptPacket;

/** Writes where the player put a held schematic onto the item. */
public class SchematicSyncPacket extends PromptPacket {

    private int slot;
    private BlockPos anchor = BlockPos.ORIGIN;
    private Rotation rotation = Rotation.NONE;
    private Mirror mirror = Mirror.NONE;

    public SchematicSyncPacket() {}

    public SchematicSyncPacket(int slot, SchematicItem.Placement placement) {
        this.slot = slot;
        this.anchor = placement.anchor();
        this.rotation = placement.rotation();
        this.mirror = placement.mirror();
    }

    @Override
    public void write(PacketBuffer buffer) {
        buffer.writeVarInt(this.slot);
        buffer.writeBlockPos(this.anchor);
        buffer.writeEnumValue(this.rotation);
        buffer.writeEnumValue(this.mirror);
    }

    @Override
    public void read(PacketBuffer buffer) {
        this.slot = buffer.readVarInt();
        this.anchor = buffer.readBlockPos();
        this.rotation = buffer.readEnumValue(Rotation.class);
        this.mirror = buffer.readEnumValue(Mirror.class);
    }

    @Override
    public void handle(@Nullable EntityPlayer sender) {
        if (sender != null && InventoryPlayer.isHotbar(this.slot)) {
            SchematicItem.deploy(sender.inventory.getStackInSlot(this.slot),
                new SchematicItem.Placement(this.anchor, this.rotation, this.mirror));
        }
    }
}
