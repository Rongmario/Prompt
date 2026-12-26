/*
 * Copyright (c) 2026 Claude Fable 5.2 / Opus 5.5/5.6, Rongmario
 * SPDX-License-Identifier: MIT
 */

package zone.rong.prompt.content.redstone.diodes;

import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.util.EnumFacing;
import zone.rong.prompt.content.equipment.clipboard.ClipboardCloneable;
import java.util.List;
import net.minecraft.block.state.IBlockState;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.util.math.MathHelper;
import zone.rong.prompt.foundation.blockEntity.SmartBlockEntity;
import zone.rong.prompt.foundation.blockEntity.behaviour.BlockEntityBehaviour;

/** The count a brass diode keeps, and the interval it counts to. */
public abstract class BrassDiodeBlockEntity extends SmartBlockEntity implements ClipboardCloneable {

    protected int state;

    private boolean powered;

    private BrassDiodeScrollValueBehaviour interval;

    @Override
    public void addBehaviours(List<BlockEntityBehaviour> behaviours) {
        behaviours.add(this.interval = new BrassDiodeScrollValueBehaviour(this));
        this.interval.withCallback(ticks -> this.state = MathHelper.clamp(this.state, 0, ticks));
        this.interval.restore(this.defaultValue());
    }

    protected int defaultValue() {
        return 2;
    }

    public int getMaxState() {
        return this.interval.getValue();
    }

    public BrassDiodeScrollValueBehaviour getInterval() {
        return this.interval;
    }

    public boolean isPowered() {
        return this.powered;
    }

    void setPowered(boolean powered) {
        this.powered = powered;
        this.notifyUpdate();
    }

    @Override
    public String getClipboardKey() {
        return "Block";
    }

    @Override
    public boolean writeToClipboard(NBTTagCompound tag, EnumFacing side) {
        tag.setBoolean("Inverted", this.getBlockState().getValue(BrassDiodeBlock.INVERTED));
        return true;
    }

    @Override
    public boolean readFromClipboard(NBTTagCompound tag, EntityPlayer player, EnumFacing side,
                                     boolean simulate) {
        if (!tag.hasKey("Inverted")) {
            return false;
        }
        if (!simulate) {
            this.world.setBlockState(this.pos, this.getBlockState()
                .withProperty(BrassDiodeBlock.INVERTED, tag.getBoolean("Inverted")));
        }
        return true;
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
        int max = Math.max(2, this.getMaxState());
        return MathHelper.clamp(this.state, 0, max) / (float) max;
    }

    public boolean isIdle() {
        return this.state == 0;
    }

    @Override
    public void tick() {
        super.tick();
        boolean powering = this.getBlockState().getValue(BrassDiodeBlock.POWERING);
        this.updateState(this.powered, powering, this.state >= this.getMaxState(), this.state <= 0);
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

    @Override
    protected NBTTagCompound write(NBTTagCompound tag, boolean clientPacket) {
        tag.setInteger("State", this.state);
        tag.setBoolean("Powered", this.powered);
        return super.write(tag, clientPacket);
    }

    @Override
    protected void read(NBTTagCompound tag, boolean clientPacket) {
        super.read(tag, clientPacket);
        this.state = tag.getInteger("State");
        boolean wasPowered = this.powered;
        this.powered = tag.getBoolean("Powered");
        if (!tag.hasKey("ScrollValue")) {
            this.interval.restore(tag.hasKey("MaxState") ? tag.getInteger("MaxState")
                : this.defaultValue());
        }
        if (clientPacket && wasPowered != this.powered) {
            this.world.markBlockRangeForRenderUpdate(this.pos, this.pos);
        }
    }
}
