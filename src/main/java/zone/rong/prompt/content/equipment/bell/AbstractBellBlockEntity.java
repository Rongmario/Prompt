/*
 * Copyright (c) 2026 Claude Fable 5.2 / Opus 5.5/5.6, Rongmario
 * SPDX-License-Identifier: MIT
 */

package zone.rong.prompt.content.equipment.bell;

import java.util.List;
import net.minecraft.init.SoundEvents;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.util.EnumFacing;
import net.minecraft.util.SoundCategory;
import net.minecraft.util.math.BlockPos;
import net.minecraft.world.World;
import zone.rong.prompt.foundation.blockEntity.SmartBlockEntity;
import zone.rong.prompt.foundation.blockEntity.behaviour.BlockEntityBehaviour;

/**
 * The swing. It counts the ticks since the bell was struck so the renderer can rock it.
 */
public abstract class AbstractBellBlockEntity extends SmartBlockEntity {

    public static final int RING_TICKS = 74;

    public boolean isRinging;

    public int ringingTicks;

    public EnumFacing ringDirection = EnumFacing.NORTH;

    /** Kept here because the mount and the facing already fill the metadata. */
    private boolean powered;

    /** Remembers the signal, and says whether it has just come on. */
    public boolean setPowered(boolean powered) {
        boolean rising = powered && !this.powered;
        if (powered != this.powered) {
            this.powered = powered;
            this.markDirty();
        }
        return rising;
    }

    @Override
    public void addBehaviours(List<BlockEntityBehaviour> behaviours) {}

    @Override
    public void tick() {
        super.tick();
        if (!this.isRinging) {
            return;
        }
        this.ringingTicks++;
        if (this.ringingTicks >= RING_TICKS) {
            this.isRinging = false;
            this.ringingTicks = 0;
        }
    }

    public boolean ring(World world, BlockPos pos, EnumFacing direction) {
        this.isRinging = true;
        this.ringingTicks = 0;
        this.ringDirection = direction;
        world.playSound(null, pos, SoundEvents.BLOCK_NOTE_CHIME, SoundCategory.BLOCKS, 2.0F, 1.0F);
        this.sendData();
        return true;
    }

    @Override
    protected NBTTagCompound write(NBTTagCompound tag, boolean clientPacket) {
        NBTTagCompound result = super.write(tag, clientPacket);
        result.setBoolean("Ringing", this.isRinging);
        result.setBoolean("Powered", this.powered);
        result.setInteger("Ticks", this.ringingTicks);
        result.setInteger("Direction", this.ringDirection.getIndex());
        return result;
    }

    @Override
    protected void read(NBTTagCompound tag, boolean clientPacket) {
        super.read(tag, clientPacket);
        this.isRinging = tag.getBoolean("Ringing");
        this.powered = tag.getBoolean("Powered");
        this.ringingTicks = tag.getInteger("Ticks");
        this.ringDirection = EnumFacing.byIndex(tag.getInteger("Direction"));
    }
}
