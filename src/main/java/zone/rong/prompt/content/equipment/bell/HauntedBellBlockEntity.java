/*
 * Copyright (c) 2026 Rongmario
 * SPDX-License-Identifier: LGPL-3.0-only
 */

package zone.rong.prompt.content.equipment.bell;

import java.util.List;
import net.minecraft.entity.monster.EntityMob;
import net.minecraft.init.MobEffects;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.potion.PotionEffect;
import net.minecraft.util.EnumFacing;
import net.minecraft.util.math.AxisAlignedBB;
import net.minecraft.util.math.BlockPos;
import net.minecraft.world.World;

/**
 * Its pulse lights up every mob within ten blocks, which is Prompt's stand-in for Create's
 * spawn-spot overlay.
 */
public class HauntedBellBlockEntity extends AbstractBellBlockEntity {

    public static final int DISTANCE = 10;

    public static final int EFFECT_TICKS = 200;

    /** How long after one pulse the bell can give another. */
    private static final int RECHARGE_TICKS = 65;

    public int effectTicks;

    @Override
    public void tick() {
        super.tick();
        if (this.effectTicks > 0) {
            this.effectTicks--;
        }
    }

    @Override
    public boolean ring(World world, BlockPos pos, EnumFacing direction) {
        if (this.effectTicks > EFFECT_TICKS - RECHARGE_TICKS) {
            return false;
        }
        if (!world.isRemote) {
            AxisAlignedBB range = new AxisAlignedBB(pos).grow(DISTANCE);
            List<EntityMob> mobs = world.getEntitiesWithinAABB(EntityMob.class, range);
            for (EntityMob mob : mobs) {
                mob.addPotionEffect(new PotionEffect(MobEffects.GLOWING, EFFECT_TICKS, 0));
            }
        }
        this.effectTicks = EFFECT_TICKS;
        return super.ring(world, pos, direction);
    }

    @Override
    protected NBTTagCompound write(NBTTagCompound tag, boolean clientPacket) {
        NBTTagCompound result = super.write(tag, clientPacket);
        result.setInteger("EffectTicks", this.effectTicks);
        return result;
    }

    @Override
    protected void read(NBTTagCompound tag, boolean clientPacket) {
        super.read(tag, clientPacket);
        this.effectTicks = tag.getInteger("EffectTicks");
    }
}
