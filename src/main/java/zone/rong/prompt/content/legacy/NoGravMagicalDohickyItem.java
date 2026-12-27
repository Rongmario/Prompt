/*
 * Copyright (c) 2026 Claude Fable 5.2 / Opus 5.5/5.6, Rongmario
 * SPDX-License-Identifier: MIT
 */

package zone.rong.prompt.content.legacy;

import net.minecraft.entity.item.EntityItem;
import net.minecraft.item.Item;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.util.EnumParticleTypes;
import net.minecraft.util.math.MathHelper;
import net.minecraft.util.math.Vec3d;
import net.minecraft.world.World;
import zone.rong.prompt.foundation.utility.VecHelper;

/**
 * An item that floats where it is dropped, shedding sparks, and makes an entrance when it has just
 * been made.
 */
public class NoGravMagicalDohickyItem extends Item {

    @Override
    public boolean onEntityItemUpdate(EntityItem entity) {
        World world = entity.world;
        NBTTagCompound data = entity.getEntityData();
        if (world.isRemote) {
            Vec3d at = entity.getPositionVector();
            if (world.rand.nextFloat() < this.idleParticleChance(entity)) {
                Vec3d spark = VecHelper.offsetRandomly(at, world.rand, 0.5F);
                world.spawnParticle(EnumParticleTypes.END_ROD, spark.x, at.y, spark.z, 0, -0.1D, 0);
            }
            // Silence is how the server says this one is new.
            if (entity.isSilent() && !data.getBoolean("PlayEffects")) {
                world.spawnParticle(EnumParticleTypes.EXPLOSION_NORMAL, at.x, at.y, at.z, 0, 0, 0);
                for (int i = 0; i < 20; i++) {
                    Vec3d motion = VecHelper.offsetRandomly(new Vec3d(0, 1, 0), world.rand, 1);
                    world.spawnParticle(EnumParticleTypes.SPELL_WITCH, at.x, at.y, at.z,
                        motion.x, motion.y, motion.z);
                    world.spawnParticle(EnumParticleTypes.END_ROD, at.x, at.y, at.z,
                        motion.x, motion.y, motion.z);
                }
                data.setBoolean("PlayEffects", true);
            }
            return false;
        }
        entity.setNoGravity(true);
        if (data.getBoolean("JustCreated")) {
            this.onCreated(entity);
        }
        return false;
    }

    protected float idleParticleChance(EntityItem entity) {
        return MathHelper.clamp(entity.getItem().getCount() - 10, 5, 100) / 64.0F;
    }

    protected void onCreated(EntityItem entity) {
        entity.lifespan = 6000;
        entity.getEntityData().removeTag("JustCreated");
        entity.setSilent(true);
    }
}
