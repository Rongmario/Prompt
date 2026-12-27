/*
 * Copyright (c) 2026 Claude Fable 5.2 / Opus 5.5/5.6, Rongmario
 * SPDX-License-Identifier: MIT
 */

package zone.rong.prompt.content.schematics;

import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.entity.player.InventoryPlayer;
import net.minecraft.network.PacketBuffer;
import net.minecraft.util.math.BlockPos;
import org.jetbrains.annotations.Nullable;
import zone.rong.prompt.infrastructure.network.PromptPacket;

/** Builds the held schematic at once, which only a creative player may ask for. */
public class SchematicPlacePacket extends PromptPacket {

    private int slot;

    public SchematicPlacePacket() {}

    public SchematicPlacePacket(int slot) {
        this.slot = slot;
    }

    @Override
    public void write(PacketBuffer buffer) {
        buffer.writeVarInt(this.slot);
    }

    @Override
    public void read(PacketBuffer buffer) {
        this.slot = buffer.readVarInt();
    }

    @Override
    public void handle(@Nullable EntityPlayer sender) {
        if (sender == null || !sender.isCreative() || !InventoryPlayer.isHotbar(this.slot)) {
            return;
        }
        SchematicPrinter printer = SchematicPrinter.load(sender.world, sender.inventory.getStackInSlot(this.slot));
        if (printer == null) {
            return;
        }
        for (int i = 0; i < printer.size(); i++) {
            BlockPos pos = printer.target(i);
            if (printer.canPlace(pos)) {
                printer.place(pos);
            }
        }
        for (PrintedEntity entity : printer.entities()) {
            if (sender.world.isBlockLoaded(entity.pos()) && entity.canSpawn(sender.world)) {
                PrintedEntity.spawn(sender.world, entity.data());
            }
        }
    }
}
