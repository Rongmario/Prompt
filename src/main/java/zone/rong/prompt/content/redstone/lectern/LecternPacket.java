/*
 * Copyright (c) 2026 Claude Fable 5.2 / Opus 5.5/5.6, Rongmario
 * SPDX-License-Identifier: MIT
 */

package zone.rong.prompt.content.redstone.lectern;

import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.network.PacketBuffer;
import net.minecraft.util.math.BlockPos;
import net.minecraftforge.items.ItemHandlerHelper;
import zone.rong.prompt.infrastructure.network.BlockEntityConfigurationPacket;

/** A page turned, or with -1 the book taken. */
public class LecternPacket extends BlockEntityConfigurationPacket<LecternBlockEntity> {

    public static final int TAKE = -1;

    private int page;

    public LecternPacket() {
        super(LecternBlockEntity.class);
    }

    public LecternPacket(BlockPos pos, int page) {
        super(LecternBlockEntity.class, pos);
        this.page = page;
    }

    @Override
    protected void writeSettings(PacketBuffer buffer) {
        buffer.writeInt(this.page);
    }

    @Override
    protected void readSettings(PacketBuffer buffer) {
        this.page = buffer.readInt();
    }

    @Override
    protected void applySettings(EntityPlayer player, LecternBlockEntity lectern) {
        if (lectern.getBook().isEmpty()) {
            return;
        }
        if (this.page == TAKE) {
            ItemHandlerHelper.giveItemToPlayer(player, lectern.getBook());
            lectern.setBook(net.minecraft.item.ItemStack.EMPTY);
        } else {
            lectern.setPage(this.page);
        }
    }
}
