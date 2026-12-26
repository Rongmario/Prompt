/*
 * Copyright (c) 2026 Claude Fable 5.2 / Opus 5.5/5.6, Rongmario
 * SPDX-License-Identifier: MIT
 */

package zone.rong.prompt.content.trains.schedule;

import java.io.IOException;

import javax.annotation.Nullable;

import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.item.ItemStack;
import net.minecraft.nbt.NBTBase;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.nbt.NBTTagList;
import net.minecraft.network.PacketBuffer;
import net.minecraft.util.EnumHand;
import net.minecraft.util.ResourceLocation;

import zone.rong.prompt.infrastructure.network.PromptNetwork;
import zone.rong.prompt.infrastructure.network.PromptPacket;

/** The editor closed. The schedule replaces the held item's, if it makes sense. */
public class ScheduleEditPacket extends PromptPacket {

    private static final int MAX_ENTRIES = 64;
    private static final int MAX_CONDITIONS = 16;

    private EnumHand hand = EnumHand.MAIN_HAND;
    private @Nullable NBTTagCompound schedule;

    public ScheduleEditPacket() {}

    public ScheduleEditPacket(EnumHand hand, NBTTagCompound schedule) {
        this.hand = hand;
        this.schedule = schedule;
    }

    @Override
    public void write(PacketBuffer buffer) {
        buffer.writeEnumValue(this.hand);
        buffer.writeCompoundTag(this.schedule);
    }

    @Override
    public void read(PacketBuffer buffer) {
        this.hand = buffer.readEnumValue(EnumHand.class);
        try {
            this.schedule = buffer.readCompoundTag();
        } catch (IOException exception) {
            this.schedule = null;
        }
    }

    @Override
    public void handle(@Nullable EntityPlayer sender) {
        if (sender == null) {
            return;
        }
        ItemStack held = sender.getHeldItem(this.hand);
        if (!(held.getItem() instanceof ScheduleItem) || !isValid(this.schedule)) {
            return;
        }
        Schedule read = Schedule.fromTag(this.schedule);
        ScheduleItem.setSchedule(held, read.entries.isEmpty() ? null : read);
    }

    /** Whether every stop and condition is of a known kind and there are not too many. */
    public static boolean isValid(@Nullable NBTTagCompound tag) {
        if (tag == null || !tag.hasKey("Entries", 9)) {
            return false;
        }
        NBTTagList entries = tag.getTagList("Entries", 10);
        if (entries.tagCount() > MAX_ENTRIES) {
            return false;
        }
        for (int i = 0; i < entries.tagCount(); i++) {
            NBTTagCompound entry = entries.getCompoundTagAt(i);
            if (!Schedule.INSTRUCTION_TYPES.containsKey(
                new ResourceLocation(entry.getCompoundTag("Instruction").getString("Id")))) {
                return false;
            }
            if (!(entry.getTag("Conditions") instanceof NBTTagList columns)) {
                continue;
            }
            if (columns.tagCount() > MAX_CONDITIONS) {
                return false;
            }
            for (NBTBase column : columns) {
                if (!(column instanceof NBTTagList conditions)
                    || conditions.tagCount() > MAX_CONDITIONS) {
                    return false;
                }
                for (int j = 0; j < conditions.tagCount(); j++) {
                    if (!Schedule.CONDITION_TYPES.containsKey(new ResourceLocation(
                        conditions.getCompoundTagAt(j).getString("Id")))) {
                        return false;
                    }
                }
            }
        }
        return true;
    }
}
