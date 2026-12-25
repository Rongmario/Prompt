/*
 * Copyright (c) 2026 Claude Fable 5.2 / Opus 5.5/5.6, Rongmario
 * SPDX-License-Identifier: MIT
 */

package zone.rong.prompt.content.kinetics.steamEngine;

import zone.rong.prompt.AllBlocks;
import zone.rong.prompt.api.stress.BlockStressValues;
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

    /** Where the engine stands, as an offset from the shaft so a contraption can carry both. */
    private @Nullable BlockPos enginePos;

    /** The share of its full output the engine can give. */
    private float engineEfficiency;

    /** The engine reports in with what it can give, or with nothing when it goes cold. */
    public void update(BlockPos engine, float efficiency) {
        this.enginePos = engine.subtract(this.pos);
        if (this.engineEfficiency == efficiency) {
            return;
        }
        this.engineEfficiency = efficiency;
        this.updateGeneratedRotation();
    }

    /** Lets go of an engine that is gone, if this is the one that drove the shaft. */
    public void remove(BlockPos engine) {
        if (!this.isPoweredBy(engine)) {
            return;
        }
        this.update(engine, 0);
        this.enginePos = null;
    }

    public boolean canBePoweredBy(BlockPos engine) {
        return this.enginePos == null || this.isPoweredBy(engine);
    }

    public boolean isPoweredBy(BlockPos engine) {
        return engine.subtract(this.pos).equals(this.enginePos);
    }

    /** The less an engine gets, the slower it turns, in four steps. */
    private int getSpeedModifier() {
        return 1 + (this.engineEfficiency >= 1 ? 3 : Math.min(2, (int) (this.engineEfficiency * 4)));
    }

    @Override
    public float getGeneratedSpeed() {
        return this.engineEfficiency > 0 ? 16.0F * this.getSpeedModifier() : 0;
    }

    @Override
    public float calculateAddedStressCapacity() {
        this.lastCapacityProvided = (float) (this.engineEfficiency
            * BlockStressValues.getCapacity(AllBlocks.STEAM_ENGINE.get()) / this.getSpeedModifier());
        return this.lastCapacityProvided;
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
            tag.setFloat("Efficiency", this.engineEfficiency);
        }
        return super.write(tag, clientPacket);
    }

    @Override
    protected void read(NBTTagCompound tag, boolean clientPacket) {
        super.read(tag, clientPacket);
        this.enginePos = tag.hasKey("EnginePos") ? BlockPos.fromLong(tag.getLong("EnginePos")) : null;
        this.engineEfficiency = tag.getFloat("Efficiency");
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
