/*
 * Copyright (c) 2026 Claude Fable 5.2 / Opus 5.5/5.6, Rongmario
 * SPDX-License-Identifier: MIT
 */

package zone.rong.prompt.content.logistics.filter;

import java.io.IOException;
import javax.annotation.Nullable;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.network.PacketBuffer;
import zone.rong.prompt.infrastructure.network.PromptPacket;

/** One button of a filter screen, with the attribute it adds if it adds one. */
public class FilterScreenPacket extends PromptPacket {

    private Option option;

    private NBTTagCompound data;

    public FilterScreenPacket() {}

    public FilterScreenPacket(Option option, NBTTagCompound data) {
        this.option = option;
        this.data = data;
    }

    @Override
    public void write(PacketBuffer buffer) {
        buffer.writeEnumValue(this.option);
        buffer.writeCompoundTag(this.data);
    }

    @Override
    public void read(PacketBuffer buffer) {
        this.option = buffer.readEnumValue(Option.class);
        try {
            this.data = buffer.readCompoundTag();
        } catch (IOException e) {
            throw new IllegalStateException(e);
        }
    }

    @Override
    public void handle(@Nullable EntityPlayer sender) {
        if (sender != null && sender.openContainer instanceof AbstractFilterContainer menu) {
            menu.configure(this.option, this.data);
        }
    }

    public enum Option {
        ALLOW, ALLOW_ALL, DENY, RESPECT_DATA, IGNORE_DATA, ADD, ADD_INVERTED, CLEAR, UPDATE_ADDRESS
    }
}
