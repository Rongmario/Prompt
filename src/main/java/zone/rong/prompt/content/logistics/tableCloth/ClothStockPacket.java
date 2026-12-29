/*
 * Copyright (c) 2026 Claude Fable 5.2 / Opus 5.5/5.6, Rongmario
 * SPDX-License-Identifier: MIT
 */

package zone.rong.prompt.content.logistics.tableCloth;

import javax.annotation.Nullable;

import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.network.PacketBuffer;
import net.minecraft.util.math.BlockPos;
import zone.rong.prompt.client.TableClothOverlayRenderer;
import zone.rong.prompt.infrastructure.network.PromptPacket;

public class ClothStockPacket extends PromptPacket {

    private BlockPos pos;
    private int orders;

    public ClothStockPacket() {}

    public ClothStockPacket(BlockPos pos, int orders) {
        this.pos = pos;
        this.orders = orders;
    }

    @Override
    public void write(PacketBuffer buffer) {
        buffer.writeBlockPos(this.pos);
        buffer.writeVarInt(this.orders);
    }

    @Override
    public void read(PacketBuffer buffer) {
        this.pos = buffer.readBlockPos();
        this.orders = buffer.readVarInt();
    }

    @Override
    public void handle(@Nullable EntityPlayer sender) {
        TableClothOverlayRenderer.stock(this.pos, this.orders);
    }
}
