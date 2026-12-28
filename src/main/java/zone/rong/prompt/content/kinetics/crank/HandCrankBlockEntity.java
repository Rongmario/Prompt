/*
 * Copyright (c) 2026 Claude Fable 5.2 / Opus 5.5/5.6, Rongmario
 * SPDX-License-Identifier: MIT
 */

package zone.rong.prompt.content.kinetics.crank;

import net.minecraft.block.Block;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraftforge.fml.relauncher.Side;
import net.minecraftforge.fml.relauncher.SideOnly;
import zone.rong.prompt.AllBlocks;
import zone.rong.prompt.AllSoundEvents;
import zone.rong.prompt.backport.animation.AnimationTickHolder;
import zone.rong.prompt.content.kinetics.base.GeneratingKineticBlockEntity;
import zone.rong.prompt.content.kinetics.base.KineticBlockEntity;

public class HandCrankBlockEntity extends GeneratingKineticBlockEntity {

    /** Ticks of drive left from the last click. */
    public int inUse;

    public boolean backwards;

    /**
     * The handle's own angle, in degrees. It keeps turning after the network has stopped, so it
     * cannot be derived from the speed the way every other kinetic model's angle is.
     */
    public float independentAngle;

    public float chasingAngularVelocity;

    public void turn(boolean back) {
        boolean update = this.getGeneratedSpeed() == 0 || back != this.backwards;
        this.inUse = 10;
        this.backwards = back;
        if (update && !this.world.isRemote) {
            this.updateGeneratedRotation();
        }
    }

    public float getIndependentAngle(float partialTicks) {
        return this.independentAngle + partialTicks * this.chasingAngularVelocity;
    }

    @Override
    public float getGeneratedSpeed() {
        if (!(this.getBlockState().getBlock() instanceof HandCrankBlock crank)) {
            return 0;
        }
        int speed = (this.inUse == 0 ? 0 : this.clockwise() ? -1 : 1) * crank.getRotationSpeed();
        return convertToDirection(speed, this.getBlockState().getValue(HandCrankBlock.FACING));
    }

    protected boolean clockwise() {
        return this.backwards;
    }

    @Override
    public void tick() {
        super.tick();

        float target = KineticBlockEntity.convertToAngular(this.getSpeed());
        this.chasingAngularVelocity += (target - this.chasingAngularVelocity) / 4.0F;
        this.independentAngle += this.chasingAngularVelocity;

        if (this.inUse > 0) {
            this.inUse--;
            if (this.inUse == 0 && !this.world.isRemote) {
                this.updateGeneratedRotation();
            }
        }
    }

    @Override
    protected NBTTagCompound write(NBTTagCompound tag, boolean clientPacket) {
        tag.setInteger("InUse", this.inUse);
        tag.setBoolean("Backwards", this.backwards);
        return super.write(tag, clientPacket);
    }

    @Override
    protected void read(NBTTagCompound tag, boolean clientPacket) {
        this.inUse = tag.getInteger("InUse");
        this.backwards = tag.getBoolean("Backwards");
        super.read(tag, clientPacket);
    }

    /**
     * Every valve handle shares the copper one's numbers, as in Create.
     */
    @Override
    protected Block getStressConfigKey() {
        Block block = this.getBlockState().getBlock();
        if (block instanceof ValveHandleBlock) {
            return AllBlocks.COPPER_VALVE_HANDLE.get();
        }
        return block;
    }

    @Override
    @SideOnly(Side.CLIENT)
    protected void tickAudio() {
        super.tickAudio();
        if (this.inUse > 0 && AnimationTickHolder.getTicks() % 10 == 0
            && this.getBlockState().getBlock() == AllBlocks.HAND_CRANK.get()) {
            AllSoundEvents.CRANKING.playAt(this.world, this.pos, this.inUse / 2.5F,
                0.65F + (10 - this.inUse) / 10.0F, true);
        }
    }
}
