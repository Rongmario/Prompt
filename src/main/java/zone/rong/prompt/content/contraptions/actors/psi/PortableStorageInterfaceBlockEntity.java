/*
 * Copyright (c) 2026 Claude Fable 5.2 / Opus 5.5/5.6, Rongmario
 * SPDX-License-Identifier: MIT
 */

package zone.rong.prompt.content.contraptions.actors.psi;

import zone.rong.prompt.foundation.advancement.AllAdvancements;
import java.util.List;

import javax.annotation.Nullable;

import net.minecraft.entity.Entity;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.util.EnumFacing;
import net.minecraft.util.math.AxisAlignedBB;
import net.minecraft.util.math.BlockPos;
import net.minecraftforge.common.capabilities.Capability;
import net.minecraftforge.items.CapabilityItemHandler;
import net.minecraftforge.items.IItemHandlerModifiable;
import net.minecraftforge.items.ItemStackHandler;

import zone.rong.prompt.backport.animation.LerpedFloat;
import zone.rong.prompt.content.contraptions.AbstractContraptionEntity;
import zone.rong.prompt.content.contraptions.Contraption;
import zone.rong.prompt.foundation.blockEntity.SmartBlockEntity;
import zone.rong.prompt.foundation.blockEntity.behaviour.BlockEntityBehaviour;
import zone.rong.prompt.infrastructure.config.LogisticsConfig;

/**
 * The standing half of a pair. It passes items to and from a contraption only while the other half,
 * riding the structure, faces it and holds the structure still.
 */
public class PortableStorageInterfaceBlockEntity extends SmartBlockEntity {

    public static final int ANIMATION = 4;

    protected int transferTimer;
    protected float distance;
    protected int keepAlive;
    protected boolean powered;
    protected @Nullable Entity connectedEntity;

    private final LerpedFloat connectionAnimation = LerpedFloat.linear().startWithValue(0);
    private IItemHandlerModifiable items = new InterfaceItemHandler(this, new ItemStackHandler(0));

    @Override
    public void addBehaviours(List<BlockEntityBehaviour> behaviours) {
        this.registerAwardables(behaviours, AllAdvancements.PSI);
    }

    @Override
    public void initialize() {
        super.initialize();
        this.powered = this.world.isBlockPowered(this.pos);
        if (!this.powered) {
            this.notifyContraptions();
        }
    }

    protected void startTransferringTo(Contraption contraption, AbstractContraptionEntity entity,
                                       float distance) {
        if (this.connectedEntity == entity) {
            return;
        }
        this.distance = Math.min(2, distance);
        this.connectedEntity = entity;
        this.connect(contraption);
        this.transferTimer = 6 + ANIMATION * 2;
        this.notifyNeighbours();
        this.sendData();
    }

    protected void stopTransferring() {
        this.connectedEntity = null;
        this.disconnect();
        this.notifyNeighbours();
    }

    /** Points what this block hands out at the structure's storage. */
    protected void connect(Contraption contraption) {
        this.items = new InterfaceItemHandler(this, contraption.getStorage().getItems());
    }

    protected void disconnect() {
        this.items = new InterfaceItemHandler(this, new ItemStackHandler(0));
    }

    private void notifyNeighbours() {
        if (!this.world.isRemote) {
            this.world.notifyNeighborsOfStateChange(this.pos, this.getBlockType(), false);
            this.world.updateComparatorOutputLevel(this.pos, this.getBlockType());
        }
    }

    public boolean canTransfer() {
        if (this.connectedEntity != null && this.connectedEntity.isDead) {
            this.stopTransferring();
        }
        return this.connectedEntity != null && this.isConnected();
    }

    @Override
    public void tick() {
        super.tick();
        boolean wasConnected = this.isConnected();
        int timeout = LogisticsConfig.PSI_TIMEOUT;

        if (this.keepAlive > 0) {
            this.keepAlive--;
            if (this.keepAlive == 0 && !this.world.isRemote) {
                this.stopTransferring();
                this.transferTimer = ANIMATION - 1;
                this.sendData();
                return;
            }
        }

        this.transferTimer = Math.min(this.transferTimer, ANIMATION * 2 + timeout);
        boolean countsDown = this.transferTimer > ANIMATION || this.transferTimer > 0
            && this.keepAlive == 0 && (!this.world.isRemote || this.transferTimer != ANIMATION);
        if (countsDown) {
            this.transferTimer--;
            if (this.transferTimer == ANIMATION - 1) {
                this.sendData();
            }
            if ((this.transferTimer <= 0 || this.powered) && this.connectedEntity != null) {
                this.stopTransferring();
            }
        }

        if (wasConnected != this.isConnected() && !this.world.isRemote) {
            this.markDirty();
            this.world.updateComparatorOutputLevel(this.pos, this.getBlockType());
        }

        float progress = 0;
        if (this.isConnected()) {
            progress = 1;
        } else if (this.transferTimer >= timeout + ANIMATION) {
            progress = 1 - (this.transferTimer - timeout - ANIMATION) / (float) ANIMATION;
        } else if (this.transferTimer < ANIMATION) {
            progress = this.transferTimer / (float) ANIMATION;
        }
        this.connectionAnimation.setValue(progress);
    }

    public boolean isConnected() {
        return this.transferTimer >= ANIMATION
            && this.transferTimer <= LogisticsConfig.PSI_TIMEOUT + ANIMATION;
    }

    public boolean isPowered() {
        return this.powered;
    }

    public float getExtensionDistance(float partialTicks) {
        return (float) (Math.pow(this.connectionAnimation.getValue(partialTicks), 2) * this.distance / 2);
    }

    /** Something passed, so the pair stays together for another timeout. */
    protected void onContentTransferred() {
        this.award(AllAdvancements.PSI);
        this.transferTimer = LogisticsConfig.PSI_TIMEOUT + ANIMATION;
        this.sendData();
    }

    @Override
    public void onNeighborChanged(BlockPos neighborPos) {
        super.onNeighborChanged(neighborPos);
        boolean now = this.world.isBlockPowered(this.pos);
        if (now == this.powered) {
            return;
        }
        this.powered = now;
        if (now) {
            this.stopTransferring();
        } else {
            this.notifyContraptions();
        }
        this.sendData();
    }

    /** A structure that already stands here looks again, since it only looks when it moves. */
    private void notifyContraptions() {
        this.world.getEntitiesWithinAABB(AbstractContraptionEntity.class,
            new AxisAlignedBB(this.pos).grow(3)).forEach(AbstractContraptionEntity::refreshInterfaces);
    }

    @Override
    protected void read(NBTTagCompound tag, boolean clientPacket) {
        super.read(tag, clientPacket);
        this.transferTimer = tag.getInteger("Timer");
        this.distance = tag.getFloat("Distance");
        boolean wasPowered = this.powered;
        this.powered = tag.getBoolean("Powered");
        if (clientPacket && wasPowered && !this.powered) {
            this.notifyContraptions();
        }
    }

    @Override
    protected NBTTagCompound write(NBTTagCompound tag, boolean clientPacket) {
        tag.setInteger("Timer", this.transferTimer);
        tag.setFloat("Distance", this.distance);
        tag.setBoolean("Powered", this.powered);
        return super.write(tag, clientPacket);
    }

    @Override
    public AxisAlignedBB getRenderBoundingBox() {
        return new AxisAlignedBB(this.pos).grow(2);
    }

    @Override
    public boolean hasCapability(Capability<?> capability, @Nullable EnumFacing side) {
        return capability == CapabilityItemHandler.ITEM_HANDLER_CAPABILITY
            || super.hasCapability(capability, side);
    }

    @Override
    @SuppressWarnings("unchecked")
    public <T> T getCapability(Capability<T> capability, @Nullable EnumFacing side) {
        return capability == CapabilityItemHandler.ITEM_HANDLER_CAPABILITY
            ? (T) this.items : super.getCapability(capability, side);
    }
}
