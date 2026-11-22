/*
 * Copyright (c) 2026 Rongmario
 * SPDX-License-Identifier: LGPL-3.0-only
 */

package zone.rong.prompt.content.kinetics;

import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.tileentity.TileEntity;
import net.minecraft.util.ITickable;
import net.minecraft.util.math.AxisAlignedBB;

/**
 * Holds a shaft's rotation. The kinetic network that would drive it is stage 4; for now it turns at
 * a fixed rate so the render path has something moving to draw.
 */
public class ShaftBlockEntity extends TileEntity implements ITickable {

    private float angle;
    private float lastAngle;

    public float angle(float partialTick) {
        return this.lastAngle + (this.angle - this.lastAngle) * partialTick;
    }

    @Override
    public void update() {
        this.lastAngle = this.angle;
        this.angle = (this.angle + 4.0F) % 360.0F;
    }

    @Override
    public void readFromNBT(NBTTagCompound tag) {
        super.readFromNBT(tag);
        this.angle = tag.getFloat("Angle");
        this.lastAngle = this.angle;
    }

    @Override
    public NBTTagCompound writeToNBT(NBTTagCompound tag) {
        super.writeToNBT(tag);
        tag.setFloat("Angle", this.angle);
        return tag;
    }

    @Override
    public AxisAlignedBB getRenderBoundingBox() {
        return new AxisAlignedBB(this.pos).grow(0.5D);
    }
}
