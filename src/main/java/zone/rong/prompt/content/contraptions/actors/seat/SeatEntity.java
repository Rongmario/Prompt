/*
 * Copyright (c) 2026 Claude Fable 5.2 / Opus 5.5/5.6, Rongmario
 * SPDX-License-Identifier: MIT
 */

package zone.rong.prompt.content.contraptions.actors.seat;

import net.minecraft.entity.Entity;
import net.minecraft.entity.monster.EntitySkeleton;
import net.minecraft.entity.monster.EntitySpider;
import net.minecraft.entity.passive.EntityOcelot;
import net.minecraft.entity.passive.EntityParrot;
import net.minecraft.entity.passive.EntityTameable;
import net.minecraft.entity.passive.EntityWolf;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.MathHelper;
import net.minecraft.world.World;
import zone.rong.prompt.content.logistics.box.PackageEntity;

/**
 * What a sitting player or mob actually rides. The seat block itself holds nothing, the entity is
 * the seat, and it disappears once the block under it is gone or nobody is sitting on it.
 */
public class SeatEntity extends Entity {

    private static final double CUSHION_HEIGHT = 0.4125D;

    public SeatEntity(World world) {
        super(world);
        this.setSize(0.25F, 0.35F);
        this.noClip = true;
    }

    @Override
    protected void entityInit() {}

    @Override
    public void onUpdate() {
        super.onUpdate();
        if (this.world.isRemote) {
            return;
        }
        BlockPos pos = new BlockPos(this);
        if (!(this.world.getBlockState(pos).getBlock() instanceof SeatBlock)
            || this.getPassengers().isEmpty()) {
            this.setDead();
        }
    }

    @Override
    public void updatePassenger(Entity passenger) {
        if (!this.isPassenger(passenger)) {
            return;
        }
        passenger.setPosition(this.posX, MathHelper.floor(this.posY) + riderHeight(passenger), this.posZ);
    }

    /** A rider's feet, or what a rider that bends its legs sits on, rest on the cushion. */
    public static double riderHeight(Entity passenger) {
        double hips = passenger instanceof EntityPlayer ? 0.6D
            : passenger.getYOffset() < 0 ? 0.7D : 0.0D;
        return CUSHION_HEIGHT - hips + riderOffset(passenger);
    }

    /** What some models need on top, because they sit lower than their own feet. */
    private static double riderOffset(Entity passenger) {
        if (passenger instanceof EntityParrot || passenger instanceof EntityOcelot) {
            return 1 / 12.0D;
        }
        if (passenger instanceof EntityWolf) {
            return 1 / 16.0D;
        }
        if (passenger instanceof EntitySkeleton || passenger instanceof EntitySpider) {
            return 1 / 8.0D;
        }
        return passenger instanceof PackageEntity ? 3 / 32.0D : 0.0D;
    }

    @Override
    protected void removePassenger(Entity passenger) {
        super.removePassenger(passenger);
        if (passenger instanceof EntityTameable tameable) {
            tameable.setSitting(false);
        }
    }

    @Override
    public boolean canBeCollidedWith() {
        return false;
    }

    @Override
    public boolean canBePushed() {
        return false;
    }

    @Override
    public boolean shouldDismountInWater(Entity rider) {
        return false;
    }

    @Override
    protected void readEntityFromNBT(NBTTagCompound tag) {}

    @Override
    protected void writeEntityToNBT(NBTTagCompound tag) {}
}
