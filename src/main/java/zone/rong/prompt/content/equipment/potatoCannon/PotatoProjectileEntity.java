/*
 * Copyright (c) 2026 Rongmario
 * SPDX-License-Identifier: LGPL-3.0-only
 */

package zone.rong.prompt.content.equipment.potatoCannon;

import javax.annotation.Nullable;
import net.minecraft.entity.Entity;
import net.minecraft.entity.EntityLivingBase;
import net.minecraft.entity.projectile.EntityThrowable;
import net.minecraft.item.ItemStack;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.network.datasync.DataParameter;
import net.minecraft.network.datasync.DataSerializers;
import net.minecraft.network.datasync.EntityDataManager;
import net.minecraft.util.DamageSource;
import net.minecraft.util.EnumParticleTypes;
import net.minecraft.util.SoundCategory;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.RayTraceResult;
import net.minecraft.util.math.Vec3d;
import net.minecraft.init.SoundEvents;
import net.minecraft.world.World;

/**
 * A shot from the cannon. It carries the stack it was fired as, so both sides know what it looks
 * like and what it does where it lands.
 */
public class PotatoProjectileEntity extends EntityThrowable {

    private static final DataParameter<ItemStack> AMMO =
        EntityDataManager.createKey(PotatoProjectileEntity.class, DataSerializers.ITEM_STACK);

    /** The last shot of a spread is the only one that can be picked up again. */
    public float recoveryChance = 1.0F;

    public PotatoProjectileEntity(World world) {
        super(world);
    }

    public PotatoProjectileEntity(World world, EntityLivingBase thrower) {
        super(world, thrower);
    }

    @Override
    protected void entityInit() {
        this.dataManager.register(AMMO, ItemStack.EMPTY);
    }

    public ItemStack getAmmo() {
        return this.dataManager.get(AMMO);
    }

    public void setAmmo(ItemStack stack) {
        this.dataManager.set(AMMO, stack);
    }

    public PotatoProjectileType getType() {
        PotatoProjectileType type = AllPotatoProjectileTypes.find(this.getAmmo());
        return type != null ? type : AllPotatoProjectileTypes.FALLBACK;
    }

    @Override
    protected float getGravityVelocity() {
        return 0.05F;
    }

    @Override
    public void onUpdate() {
        super.onUpdate();
        if (this.world.isRemote) {
            Vec3d motion = new Vec3d(this.motionX, this.motionY, this.motionZ);
            this.world.spawnParticle(EnumParticleTypes.CRIT,
                this.posX - motion.x / 4.0D, this.posY - motion.y / 4.0D,
                this.posZ - motion.z / 4.0D, 0.0D, 0.0D, 0.0D);
        }
        if (this.ticksExisted > 200) {
            this.setDead();
        }
    }

    @Override
    protected void onImpact(RayTraceResult result) {
        if (this.world.isRemote) {
            return;
        }

        PotatoProjectileType type = this.getType();
        if (result.entityHit instanceof EntityLivingBase target) {
            this.hit(target, type);
        } else if (result.getBlockPos() != null) {
            this.land(result.getBlockPos(), type);
        }

        this.world.playSound(null, this.posX, this.posY, this.posZ,
            SoundEvents.ENTITY_GENERIC_SMALL_FALL, SoundCategory.NEUTRAL, 1.0F,
            type.getSoundPitch());
        this.setDead();
    }

    private void hit(EntityLivingBase target, PotatoProjectileType type) {
        Entity thrower = this.getThrower();
        DamageSource source = thrower != null
            ? DamageSource.causeThrownDamage(this, thrower) : DamageSource.GENERIC;
        if (!target.attackEntityFrom(source, type.getDamage())) {
            return;
        }
        Vec3d motion = new Vec3d(this.motionX, 0.0D, this.motionZ).normalize()
            .scale(type.getKnockback());
        target.addVelocity(motion.x, type.getKnockback() / 4.0D, motion.z);
        type.onEntityHit(target, this);
    }

    private void land(BlockPos pos, PotatoProjectileType type) {
        if (type.onBlockHit(this.world, pos)) {
            return;
        }
        if (this.recoveryChance > 0.0F && this.rand.nextFloat() < this.recoveryChance / 3.0F) {
            this.entityDropItem(this.getAmmo().copy(), 0.0F);
        }
    }

    @Override
    public void writeEntityToNBT(NBTTagCompound tag) {
        super.writeEntityToNBT(tag);
        tag.setTag("Ammo", this.getAmmo().writeToNBT(new NBTTagCompound()));
        tag.setFloat("Recovery", this.recoveryChance);
    }

    @Override
    public void readEntityFromNBT(NBTTagCompound tag) {
        super.readEntityFromNBT(tag);
        this.setAmmo(new ItemStack(tag.getCompoundTag("Ammo")));
        this.recoveryChance = tag.getFloat("Recovery");
    }

    @Nullable
    @Override
    public EntityLivingBase getThrower() {
        return super.getThrower();
    }
}
