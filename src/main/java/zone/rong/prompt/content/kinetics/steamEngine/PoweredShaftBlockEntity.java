/*
 * Copyright (c) 2026 Claude Fable 5.2 / Opus 5.5/5.6, Rongmario
 * SPDX-License-Identifier: MIT
 */

package zone.rong.prompt.content.kinetics.steamEngine;

import java.util.List;
import net.minecraft.util.text.ITextComponent;
import javax.annotation.Nullable;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.util.EnumFacing;
import net.minecraft.util.math.BlockPos;
import zone.rong.prompt.content.kinetics.base.GeneratingKineticBlockEntity;

/**
 * The shaft a steam engine drives. One engine at a time gives it speed and stress capacity, and
 * another can only take over once that engine is gone.
 */
public class PoweredShaftBlockEntity extends GeneratingKineticBlockEntity {

    /** How fast an engine turns the shaft at its lowest heat. */
    public static final float SPEED_PER_LEVEL = 16.0F;

    /** Where the engine stands, as an offset from the shaft so a contraption can carry both. */
    private @Nullable BlockPos enginePos;

    private int engineEfficiency;

    private float engineCapacity;

    /** The engine reports in with what it can give, or with nothing when it goes cold. */
    public void update(BlockPos engine, int efficiency, float capacity) {
        this.enginePos = engine.subtract(this.pos);
        if (this.engineEfficiency == efficiency && this.engineCapacity == capacity) {
            return;
        }
        this.engineEfficiency = efficiency;
        this.engineCapacity = capacity;
        this.updateGeneratedRotation();
    }

    /** Lets go of an engine that is gone, if this is the one that drove the shaft. */
    public void remove(BlockPos engine) {
        if (!this.isPoweredBy(engine)) {
            return;
        }
        this.update(engine, 0, 0);
        this.enginePos = null;
    }

    public boolean canBePoweredBy(BlockPos engine) {
        return this.enginePos == null || this.isPoweredBy(engine);
    }

    public boolean isPoweredBy(BlockPos engine) {
        return engine.subtract(this.pos).equals(this.enginePos);
    }

    @Override
    public float getGeneratedSpeed() {
        return SPEED_PER_LEVEL * this.engineEfficiency;
    }

    @Override
    public float calculateAddedStressCapacity() {
        this.lastCapacityProvided = this.engineCapacity;
        return this.engineCapacity;
    }

    /** Two powered shafts in a row hold their cranks on opposite sides. */
    @Override
    public int getRotationAngleOffset(EnumFacing.Axis axis) {
        int along = switch (axis) {
            case X -> this.pos.getX();
            case Y -> this.pos.getY();
            case Z -> this.pos.getZ();
        };
        return along % 2 == 0 ? 180 : 0;
    }

    @Override
    protected NBTTagCompound write(NBTTagCompound tag, boolean clientPacket) {
        if (this.enginePos != null) {
            tag.setLong("EnginePos", this.enginePos.toLong());
            tag.setInteger("Efficiency", this.engineEfficiency);
            tag.setFloat("EngineCapacity", this.engineCapacity);
        }
        return super.write(tag, clientPacket);
    }

    @Override
    protected void read(NBTTagCompound tag, boolean clientPacket) {
        super.read(tag, clientPacket);
        this.enginePos = tag.hasKey("EnginePos") ? BlockPos.fromLong(tag.getLong("EnginePos")) : null;
        this.engineEfficiency = tag.getInteger("Efficiency");
        this.engineCapacity = tag.getFloat("EngineCapacity");
    }

    /** The shaft says nothing of its own, and leaves its numbers to the engine. */
    @Override
    public boolean addToGoggleTooltip(List<ITextComponent> tooltip, boolean sneaking) {
        return false;
    }

    boolean addToEngineTooltip(List<ITextComponent> tooltip, boolean sneaking) {
        return super.addToGoggleTooltip(tooltip, sneaking);
    }
}
