/*
 * Copyright (c) 2026 Claude Fable 5.2 / Opus 5.5/5.6, Rongmario
 * SPDX-License-Identifier: MIT
 */

package zone.rong.prompt.content.kinetics.fan;

import zone.rong.prompt.foundation.blockEntity.behaviour.BlockEntityBehaviour;
import java.util.List;
import zone.rong.prompt.foundation.advancement.AllAdvancements;
import javax.annotation.Nullable;

import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.util.EnumFacing;
import net.minecraft.util.math.AxisAlignedBB;
import zone.rong.prompt.content.logistics.chute.ChuteBlockEntity;
import zone.rong.prompt.content.kinetics.base.DirectionalKineticBlock;
import zone.rong.prompt.content.kinetics.base.KineticBlockEntity;
import zone.rong.prompt.infrastructure.config.KineticsConfig;

/**
 * Owns the air current and keeps it current. The column is only rebuilt when something could have
 * changed it, plus a slow check in case a block changed without notifying.
 */
public class EncasedFanBlockEntity extends KineticBlockEntity {

    private static final int ENTITY_SEARCH_RATE = 5;

    public final AirCurrent airCurrent = new AirCurrent(this);

    private int blockCheckCooldown;
    private int entitySearchCooldown;
    private boolean updateAirFlow = true;

    public EnumFacing getAirflowOriginSide() {
        return this.getBlockState().getValue(DirectionalKineticBlock.FACING);
    }

    /**
     * Which way the air moves. A fan turning backwards pulls instead of pushing.
     */
    public @Nullable EnumFacing getAirFlowDirection() {
        float speed = this.getSpeed();
        if (speed == 0) {
            return null;
        }
        EnumFacing facing = this.getAirflowOriginSide();
        return convertToDirection(speed, facing) > 0 ? facing : facing.getOpposite();
    }

    public void blockInFrontChanged() {
        this.updateAirFlow = true;
    }

    @Override
    public void addBehaviours(List<BlockEntityBehaviour> behaviours) {
        super.addBehaviours(behaviours);
        this.registerAwardables(behaviours, AllAdvancements.ENCASED_FAN, AllAdvancements.FAN_PROCESSING);
    }

    @Override
    public void onSpeedChanged(float previousSpeed) {
        super.onSpeedChanged(previousSpeed);
        this.updateAirFlow = true;
        this.updateChute();
    }

    /** A chute on an upright fan takes its speed as suction or lift. */
    private void updateChute() {
        EnumFacing facing = this.getAirflowOriginSide();
        if (this.world != null && !this.world.isRemote && facing.getAxis().isVertical()
            && this.world.getTileEntity(this.pos.offset(facing)) instanceof ChuteBlockEntity chute) {
            if (facing == EnumFacing.DOWN) {
                chute.updatePull();
            } else {
                chute.updatePush(1);
            }
        }
    }

    @Override
    public void tick() {
        super.tick();

        if (this.world == null) {
            return;
        }

        if (!this.world.isRemote && this.blockCheckCooldown-- <= 0) {
            this.blockCheckCooldown = KineticsConfig.FAN_BLOCK_CHECK_RATE;
            this.updateAirFlow = true;
        }

        if (this.updateAirFlow) {
            this.updateAirFlow = false;
            this.airCurrent.rebuild();
            if (!this.world.isRemote) {
                if (this.airCurrent.getMaxDistance() > 0) {
                    this.award(AllAdvancements.ENCASED_FAN);
                }
                this.sendData();
            }
        }

        if (this.getSpeed() == 0) {
            return;
        }

        if (this.entitySearchCooldown-- <= 0) {
            this.entitySearchCooldown = ENTITY_SEARCH_RATE;
            this.airCurrent.findEntities();
        }

        this.airCurrent.tick();
    }

    @Override
    protected void read(NBTTagCompound tag, boolean clientPacket) {
        super.read(tag, clientPacket);
        if (clientPacket) {
            this.airCurrent.rebuild();
        }
    }

    /**
     * Only the propeller and the shaft stub are drawn, both inside the block. The current itself
     * is particles, which the block entity pass does not bound.
     */
    @Override
    public AxisAlignedBB getRenderBoundingBox() {
        return new AxisAlignedBB(this.pos);
    }
}
