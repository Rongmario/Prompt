/*
 * Copyright (c) 2026 Claude Fable 5.2 / Opus 5.5/5.6, Rongmario
 * SPDX-License-Identifier: MIT
 */

package zone.rong.prompt.content.logistics.stockTicker;

import java.io.IOException;
import java.util.ArrayList;
import java.util.List;
import javax.annotation.Nullable;

import io.netty.handler.codec.DecoderException;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.network.PacketBuffer;
import net.minecraft.util.math.BlockPos;
import zone.rong.prompt.client.StockPacketHandlers;
import zone.rong.prompt.content.logistics.BigItemStack;
import zone.rong.prompt.infrastructure.network.PromptPacket;

/** One part of a network's stock list. */
public class LogisticalStockResponsePacket extends PromptPacket {

    /** Stacks in one packet, which keeps a large network under the size limit. */
    public static final int PART = 100;

    private BlockPos pos;

    private List<BigItemStack> stacks;

    private boolean last;

    public LogisticalStockResponsePacket() {}

    public LogisticalStockResponsePacket(BlockPos pos, List<BigItemStack> stacks, boolean last) {
        this.pos = pos;
        this.stacks = new ArrayList<>(stacks);
        this.last = last;
    }

    @Override
    public void write(PacketBuffer buffer) {
        buffer.writeBlockPos(this.pos);
        buffer.writeBoolean(this.last);
        buffer.writeVarInt(this.stacks.size());
        for (BigItemStack entry : this.stacks) {
            buffer.writeItemStack(entry.stack);
            buffer.writeVarInt(entry.count);
        }
    }

    @Override
    public void read(PacketBuffer buffer) {
        this.pos = buffer.readBlockPos();
        this.last = buffer.readBoolean();
        int size = buffer.readVarInt();
        if (size < 0 || size > PART) {
            throw new DecoderException("Stock list part of " + size + " stacks");
        }
        this.stacks = new ArrayList<>(size);
        try {
            for (int index = 0; index < size; index++) {
                this.stacks.add(new BigItemStack(buffer.readItemStack(), buffer.readVarInt()));
            }
        } catch (IOException exception) {
            throw new DecoderException(exception);
        }
    }

    @Override
    public void handle(@Nullable EntityPlayer sender) {
        StockPacketHandlers.stock(this.pos, this.stacks, this.last);
    }
}
