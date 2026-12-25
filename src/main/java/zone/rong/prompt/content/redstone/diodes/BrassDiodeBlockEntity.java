/*
 * Copyright (c) 2026 Claude Fable 5.2 / Opus 5.5/5.6, Rongmario
 * SPDX-License-Identifier: MIT
 */

package zone.rong.prompt.content.redstone.diodes;

import java.util.List;
import net.minecraft.block.state.IBlockState;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.util.math.MathHelper;
import zone.rong.prompt.foundation.blockEntity.SmartBlockEntity;
import zone.rong.prompt.foundation.blockEntity.behaviour.BlockEntityBehaviour;
import zone.rong.prompt.foundation.utility.PromptLang;

/**
 * The count a brass diode keeps, and the interval it counts to.
 *
 * <p>Create scrolls the interval on a value box. Sneak-clicking steps through a handful of preset
 * intervals instead. See {@code docs/divergences.md}.
 */
public abstract class BrassDiodeBlockEntity extends SmartBlockEntity {

    private static final int[] INTERVALS = {2, 5, 10, 20, 40, 100, 200, 600, 1200};

    protected int state;

    protected int maxState = 2;

    private boolean powered;

    @Override
    public void addBehaviours(List<BlockEntityBehaviour> behaviours) {}

    protected int defaultValue() {
        return 2;
    }

    public int getMaxState() {
        return this.maxState;
    }

    public boolean isPowered() {
        return this.powered;
    }

    void setPowered(boolean powered) {
        this.powered = powered;
        this.notifyUpdate();
    }

    /** Older worlds have no input saved, so the diode looks for itself once it loads. */
    @Override
    public void initialize() {
        super.initialize();
        if (!this.world.isRemote && this.getBlockState().getBlock() instanceof BrassDiodeBlock diode) {
            diode.updateInput(this.world, this.pos, this.getBlockState());
        }
    }

    public float getProgress() {
        int max = Math.max(2, this.maxState);
        return MathHelper.clamp(this.state, 0, max) / (float) max;
    }

    public boolean isIdle() {
        return this.state == 0;
    }

    public void cycleInterval(EntityPlayer player) {
        int next = 0;
        for (int index = 0; index < INTERVALS.length; index++) {
            if (INTERVALS[index] == this.maxState) {
                next = (index + 1) % INTERVALS.length;
                break;
            }
        }
        this.maxState = INTERVALS[next];
        this.state = MathHelper.clamp(this.state, 0, this.maxState);
        this.markDirty();
        this.sendData();
        PromptLang.labelled("logistics.redstone_interval", format(this.maxState)).sendStatus(player);
    }

    @Override
    public void tick() {
        super.tick();
        boolean powering = this.getBlockState().getValue(BrassDiodeBlock.POWERING);
        this.updateState(this.powered, powering, this.state >= this.maxState, this.state <= 0);
    }

    @Override
    public void onBlockChanged(IBlockState oldState) {
        super.onBlockChanged(oldState);
        if (!this.world.isRemote) {
            AbstractDiodeBlock.notifyInFront(this.world, this.pos, this.getBlockState());
        }
    }

    protected abstract void updateState(boolean powered, boolean powering, boolean atMax,
                                        boolean atMin);

    private static String format(int ticks) {
        if (ticks < 60) {
            return ticks + "t";
        }
        return ticks < 20 * 60 ? ticks / 20 + "s" : ticks / 20 / 60 + "m";
    }

    @Override
    protected NBTTagCompound write(NBTTagCompound tag, boolean clientPacket) {
        tag.setInteger("State", this.state);
        tag.setInteger("MaxState", this.maxState);
        tag.setBoolean("Powered", this.powered);
        return super.write(tag, clientPacket);
    }

    @Override
    protected void read(NBTTagCompound tag, boolean clientPacket) {
        super.read(tag, clientPacket);
        this.state = tag.getInteger("State");
        this.powered = tag.getBoolean("Powered");
        this.maxState = tag.hasKey("MaxState") ? tag.getInteger("MaxState") : this.defaultValue();
    }
}
