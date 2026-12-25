/*
 * Copyright (c) 2026 Claude Fable 5.2 / Opus 5.5/5.6, Rongmario
 * SPDX-License-Identifier: MIT
 */

package zone.rong.prompt.content.kinetics.clock;

import net.minecraft.init.SoundEvents;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.util.SoundCategory;
import zone.rong.prompt.content.kinetics.base.KineticBlockEntity;

/**
 * A cuckoo clock. While it turns, its hands follow the time of day and it chimes at noon and at
 * dusk.
 *
 * <p>Create opens the clock's doors for a pig at noon and a creeper at dusk, and the mysterious
 * clock explodes. Prompt plays the chime and moves the hands. See {@code docs/divergences.md}.
 */
public class CuckooClockBlockEntity extends KineticBlockEntity {

    /** Minecraft's day starts at six in the morning. */
    private static final int DAY_START_HOUR = 6;

    private int hours;

    private int minutes;

    private boolean chimed;

    public int getHours() {
        return this.hours;
    }

    public int getMinutes() {
        return this.minutes;
    }

    @Override
    public void tick() {
        super.tick();
        if (this.getSpeed() == 0) {
            return;
        }
        int dayTime = (int) (this.world.getWorldTime() % 24000L);
        this.hours = (dayTime / 1000 + DAY_START_HOUR) % 24;
        this.minutes = dayTime % 1000 * 60 / 1000;

        if (this.world.isRemote) {
            return;
        }
        boolean onTheHour = this.minutes < 2 && (this.hours == 12 || this.hours == 18);
        if (onTheHour && !this.chimed) {
            this.chimed = true;
            this.world.playSound(null, this.pos, SoundEvents.BLOCK_NOTE_BELL,
                SoundCategory.BLOCKS, 1.0F, this.hours == 12 ? 1.0F : 0.75F);
        } else if (!onTheHour) {
            this.chimed = false;
        }
    }

    @Override
    protected NBTTagCompound write(NBTTagCompound tag, boolean clientPacket) {
        tag.setInteger("Hours", this.hours);
        tag.setInteger("Minutes", this.minutes);
        return super.write(tag, clientPacket);
    }

    @Override
    protected void read(NBTTagCompound tag, boolean clientPacket) {
        super.read(tag, clientPacket);
        this.hours = tag.getInteger("Hours");
        this.minutes = tag.getInteger("Minutes");
    }
}
