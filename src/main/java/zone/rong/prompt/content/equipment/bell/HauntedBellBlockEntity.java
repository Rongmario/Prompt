/*
 * Copyright (c) 2026 Claude Fable 5.2 / Opus 5.5/5.6, Rongmario
 * SPDX-License-Identifier: MIT
 */

package zone.rong.prompt.content.equipment.bell;

import java.util.List;
import net.minecraft.entity.monster.EntityMob;
import net.minecraft.init.MobEffects;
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

    /** How long a mob glows. */
    public static final int EFFECT_TICKS = 200;

    /** How far into one ring the bell can start another. */
    private static final int RECHARGE_TICKS = 65;

    @Override
    public boolean ring(World world, BlockPos pos, EnumFacing direction) {
        if (this.isRinging && this.ringingTicks < RECHARGE_TICKS) {
            return false;
        }
        if (!world.isRemote) {
            AxisAlignedBB range = new AxisAlignedBB(pos).grow(DISTANCE);
            List<EntityMob> mobs = world.getEntitiesWithinAABB(EntityMob.class, range);
            for (EntityMob mob : mobs) {
                mob.addPotionEffect(new PotionEffect(MobEffects.GLOWING, EFFECT_TICKS, 0));
            }
        }
        return super.ring(world, pos, direction);
    }
}
