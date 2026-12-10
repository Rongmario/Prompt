/*
 * Copyright (c) 2026 Rongmario
 * SPDX-License-Identifier: LGPL-3.0-only
 */

package zone.rong.prompt.content.contraptions.actors.seat;

import net.minecraft.entity.Entity;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.util.math.BlockPos;
import net.minecraft.world.World;

/**
 * What a sitting player or mob actually rides. The seat block itself holds nothing, the entity is
 * the seat, and it disappears once the block under it is gone or nobody is sitting on it.
 */
public class SeatEntity extends Entity {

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

    /** A rider sits on the block's own surface, not inside the seat entity. */
    @Override
    public double getMountedYOffset() {
        return 0.25D;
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
