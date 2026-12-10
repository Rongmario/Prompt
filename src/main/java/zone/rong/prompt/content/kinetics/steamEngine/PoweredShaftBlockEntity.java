/*
 * Copyright (c) 2026 Rongmario
 * SPDX-License-Identifier: LGPL-3.0-only
 */

package zone.rong.prompt.content.kinetics.steamEngine;

import java.util.HashMap;
import java.util.Map;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.util.math.BlockPos;
import zone.rong.prompt.content.kinetics.base.GeneratingKineticBlockEntity;

/**
 * The shaft a steam engine drives. Every engine against it adds speed and stress capacity.
 */
public class PoweredShaftBlockEntity extends GeneratingKineticBlockEntity {

    /** How fast one engine turns the shaft at full heat. */
    public static final float SPEED_PER_ENGINE = 16.0F;

    private final Map<BlockPos, Engine> engines = new HashMap<>();

    /** What one engine contributes: how hot it runs and how much stress it can carry. */
    private record Engine(int efficiency, float capacity) {}

    /** An engine reports in with what it can give, or with nothing when it goes cold. */
    public void update(BlockPos enginePos, int efficiency, float capacity) {
        BlockPos local = enginePos.subtract(this.pos);
        Engine previous = this.engines.get(local);
        if (efficiency == 0) {
            if (previous == null) {
                return;
            }
            this.engines.remove(local);
        } else {
            if (previous != null && previous.efficiency() == efficiency
                && previous.capacity() == capacity) {
                return;
            }
            this.engines.put(local, new Engine(efficiency, capacity));
        }
        this.updateGeneratedRotation();
        this.markDirty();
    }

    @Override
    public float getGeneratedSpeed() {
        int efficiency = 0;
        for (Engine engine : this.engines.values()) {
            efficiency = Math.max(efficiency, engine.efficiency());
        }
        return efficiency == 0 ? 0 : SPEED_PER_ENGINE * efficiency;
    }

    @Override
    public float calculateAddedStressCapacity() {
        float capacity = 0;
        for (Engine engine : this.engines.values()) {
            capacity += engine.capacity();
        }
        this.lastCapacityProvided = capacity;
        return capacity;
    }

    @Override
    protected NBTTagCompound write(NBTTagCompound tag, boolean clientPacket) {
        NBTTagCompound engineTag = new NBTTagCompound();
        this.engines.forEach((local, engine) -> {
            NBTTagCompound entry = new NBTTagCompound();
            entry.setInteger("Efficiency", engine.efficiency());
            entry.setFloat("Capacity", engine.capacity());
            engineTag.setTag(local.toLong() + "", entry);
        });
        tag.setTag("Engines", engineTag);
        return super.write(tag, clientPacket);
    }

    @Override
    protected void read(NBTTagCompound tag, boolean clientPacket) {
        super.read(tag, clientPacket);
        this.engines.clear();
        NBTTagCompound engineTag = tag.getCompoundTag("Engines");
        for (String key : engineTag.getKeySet()) {
            NBTTagCompound entry = engineTag.getCompoundTag(key);
            this.engines.put(BlockPos.fromLong(Long.parseLong(key)),
                new Engine(entry.getInteger("Efficiency"), entry.getFloat("Capacity")));
        }
    }
}
