/*
 * Copyright (c) 2026 Claude Fable 5.2 / Opus 5.5/5.6, Rongmario
 * SPDX-License-Identifier: MIT
 */

package zone.rong.prompt.content.equipment.symmetryWand;

import javax.annotation.Nullable;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.item.ItemStack;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.network.PacketBuffer;
import net.minecraft.util.EnumHand;
import zone.rong.prompt.content.equipment.symmetryWand.mirror.SymmetryMirror;
import zone.rong.prompt.infrastructure.network.PromptPacket;

/**
 * The mirror a player picked in the wand's window.
 */
public class ConfigureSymmetryWandPacket extends PromptPacket {

    private EnumHand hand;

    private NBTTagCompound mirror;

    public ConfigureSymmetryWandPacket() {}

    public ConfigureSymmetryWandPacket(EnumHand hand, SymmetryMirror mirror) {
        this.hand = hand;
        this.mirror = mirror.write();
    }

    @Override
    public void write(PacketBuffer buffer) {
        buffer.writeBoolean(this.hand == EnumHand.MAIN_HAND);
        buffer.writeCompoundTag(this.mirror);
    }

    @Override
    public void read(PacketBuffer buffer) {
        this.hand = buffer.readBoolean() ? EnumHand.MAIN_HAND : EnumHand.OFF_HAND;
        try {
            this.mirror = buffer.readCompoundTag();
        } catch (java.io.IOException error) {
            this.mirror = new NBTTagCompound();
        }
    }

    @Override
    public void handle(@Nullable EntityPlayer sender) {
        if (sender == null) {
            return;
        }
        ItemStack wand = sender.getHeldItem(this.hand);
        if (!(wand.getItem() instanceof SymmetryWandItem)) {
            return;
        }
        SymmetryWandItem.setMirror(wand, SymmetryMirror.read(this.mirror));
        SymmetryWandItem.setEnabled(wand, true);
    }
}
