/*
 * Copyright (c) 2026 Claude Fable 5.2 / Opus 5.5/5.6, Rongmario
 * SPDX-License-Identifier: MIT
 */

package zone.rong.prompt.content.trains.signal;

import net.minecraft.util.math.AxisAlignedBB;
import net.minecraftforge.fml.relauncher.Side;
import net.minecraftforge.fml.relauncher.SideOnly;
import java.util.List;
import java.util.Locale;

import javax.annotation.Nullable;

import net.minecraft.block.state.IBlockState;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.util.IStringSerializable;
import zone.rong.prompt.content.trains.graph.EdgePointType;
import zone.rong.prompt.content.trains.track.TrackTargetingBehaviour;
import zone.rong.prompt.foundation.blockEntity.SmartBlockEntity;
import zone.rong.prompt.foundation.blockEntity.behaviour.BlockEntityBehaviour;

/**
 * One signal lamp. The state it shows belongs to the boundary on the track, not to this block, so
 * two lamps facing opposite ways down the same spot each show their own side of it.
 */
public class SignalBlockEntity extends SmartBlockEntity {

    /** How long a signal stays green after a train has entered the block it guards. */
    private static final int LINGER_TICKS = 15;

    public enum SignalState implements IStringSerializable {

        RED, GREEN, INVALID, YELLOW;

        @Override
        public String getName() {
            return this.name().toLowerCase(Locale.ROOT);
        }
    }

    /** Whether this lamp is the one that draws the marker on its target track. */
    public enum OverlayState {
        RENDER, SKIP, DUAL
    }

    public TrackTargetingBehaviour<SignalBoundary> edgePoint;

    private SignalState state = SignalState.INVALID;
    private OverlayState overlay = OverlayState.SKIP;
    private int switchToRedAfterTrainEntered;
    private boolean lastReportedPower;

    @Override
    public void addBehaviours(List<BlockEntityBehaviour> behaviours) {
        this.edgePoint = new TrackTargetingBehaviour<>(this, EdgePointType.SIGNAL);
        behaviours.add(this.edgePoint);
    }

    public @Nullable SignalBoundary getSignal() {
        return this.edgePoint.getEdgePoint();
    }

    public SignalState getState() {
        return this.state;
    }

    public OverlayState getOverlay() {
        return this.overlay;
    }

    public boolean getReportedPower() {
        return this.lastReportedPower;
    }

    public boolean isRed() {
        return this.state == SignalState.RED;
    }

    @Override
    public void tick() {
        super.tick();
        if (this.world.isRemote) {
            return;
        }

        SignalBoundary boundary = this.getSignal();
        if (boundary == null) {
            this.enterState(SignalState.INVALID);
            this.overlay = OverlayState.RENDER;
            return;
        }

        IBlockState state = this.getBlockState();
        if (state.getBlock() instanceof SignalBlock) {
            boolean powered = state.getValue(SignalBlock.POWERED);
            if (this.lastReportedPower != powered) {
                this.lastReportedPower = powered;
                boundary.updateBlockEntityPower(this);
                this.notifyUpdate();
            }
        }

        SignalType type = boundary.getTypeFor(this.pos);
        IBlockState current = this.getBlockState();
        if (current.getBlock() instanceof SignalBlock
            && current.getValue(SignalBlock.TYPE) != type) {
            this.world.setBlockState(this.pos, current.withProperty(SignalBlock.TYPE, type), 3);
        }
        this.enterState(boundary.getStateFor(this.pos));
        this.overlay = boundary.getOverlayFor(this.pos);
    }

    /**
     * A signal that has just gone red because the train in front of it entered its block holds
     * green a moment longer, so the train the signal is for does not brake on top of it.
     */
    private void enterState(SignalState state) {
        if (this.switchToRedAfterTrainEntered > 0) {
            this.switchToRedAfterTrainEntered--;
        }
        if (this.state == state) {
            return;
        }
        if (state == SignalState.RED && this.switchToRedAfterTrainEntered > 0) {
            return;
        }
        this.state = state;
        this.switchToRedAfterTrainEntered = state == SignalState.GREEN ? LINGER_TICKS : 0;
        this.applyStateToBlock();
        this.notifyUpdate();
        this.computer.queue("train_signal_state_change", state.name());
    }

    private void applyStateToBlock() {
        IBlockState blockState = this.getBlockState();
        if (!(blockState.getBlock() instanceof SignalBlock)) {
            return;
        }
        if (blockState.getValue(SignalBlock.STATE) != this.state) {
            this.world.setBlockState(this.pos,
                blockState.withProperty(SignalBlock.STATE, this.state), 3);
        }
    }

    @Override
    protected void read(NBTTagCompound tag, boolean clientPacket) {
        super.read(tag, clientPacket);
        this.state = SignalState.values()[Math.min(tag.getInteger("State"),
            SignalState.values().length - 1)];
        this.overlay = OverlayState.values()[Math.min(tag.getInteger("Overlay"),
            OverlayState.values().length - 1)];
        this.lastReportedPower = tag.getBoolean("Power");
    }

    @Override
    protected NBTTagCompound write(NBTTagCompound tag, boolean clientPacket) {
        tag.setInteger("State", this.state.ordinal());
        tag.setInteger("Overlay", this.overlay.ordinal());
        tag.setBoolean("Power", this.lastReportedPower);
        return super.write(tag, clientPacket);
    }

    /** The marker sits on the track, which may be some way off. */
    @Override
    @SideOnly(Side.CLIENT)
    public AxisAlignedBB getRenderBoundingBox() {
        return INFINITE_EXTENT_AABB;
    }
}
