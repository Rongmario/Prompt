/*
 * Copyright (c) 2026 Claude Fable 5.2 / Opus 5.5/5.6, Rongmario
 * SPDX-License-Identifier: MIT
 */

package zone.rong.prompt.content.equipment.potatoCannon;

import net.minecraft.entity.monster.IMob;
import net.minecraft.entity.player.EntityPlayer;
import zone.rong.prompt.foundation.advancement.AllAdvancements;
import net.minecraft.enchantment.EnchantmentHelper;
import net.minecraft.entity.Entity;
import net.minecraft.entity.boss.EntityWither;
import net.minecraft.entity.monster.EntityEnderman;
import net.minecraft.init.Enchantments;
import net.minecraft.item.Item;
import net.minecraft.util.math.Rotations;
import net.minecraft.world.WorldServer;
import zone.rong.prompt.AllEnchantments;
import javax.annotation.Nullable;
import net.minecraft.entity.EntityLivingBase;
import net.minecraft.entity.projectile.EntityThrowable;
import net.minecraft.item.ItemStack;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.network.datasync.DataParameter;
import net.minecraft.network.datasync.DataSerializers;
import net.minecraft.network.datasync.EntityDataManager;
import net.minecraft.util.DamageSource;
import net.minecraft.util.EnumParticleTypes;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.RayTraceResult;
import net.minecraft.util.math.Vec3d;
import net.minecraft.world.World;
import zone.rong.prompt.AllSoundEvents;
import zone.rong.prompt.foundation.damageTypes.PromptDamageSources;

/**
 * A shot from the cannon. It carries the stack it was fired as, so both sides know what it looks
 * like and what it does where it lands.
 */
public class PotatoProjectileEntity extends EntityThrowable {

    private static final DataParameter<ItemStack> AMMO =
        EntityDataManager.createKey(PotatoProjectileEntity.class, DataSerializers.ITEM_STACK);

    private static final DataParameter<Integer> STUCK_TO =
        EntityDataManager.createKey(PotatoProjectileEntity.class, DataSerializers.VARINT);

    private static final DataParameter<Rotations> STUCK_AT =
        EntityDataManager.createKey(PotatoProjectileEntity.class, DataSerializers.ROTATIONS);

    /** The chance that a shot comes back, from Potato Recovery. */
    public float recoveryChance;

    private float damageMultiplier = 1.0F;

    private float extraKnockback;

    private double slideSpeed;

    public PotatoProjectileEntity(World world) {
        super(world);
        this.setSize(0.25F, 0.25F);
    }

    public PotatoProjectileEntity(World world, EntityLivingBase thrower) {
        super(world, thrower);
        this.setSize(0.25F, 0.25F);
    }

    @Override
    protected void entityInit() {
        this.dataManager.register(AMMO, ItemStack.EMPTY);
        this.dataManager.register(STUCK_TO, -1);
        this.dataManager.register(STUCK_AT, new Rotations(0, 0, 0));
    }

    public ItemStack getAmmo() {
        return this.dataManager.get(AMMO);
    }

    public void setAmmo(ItemStack stack) {
        this.dataManager.set(AMMO, stack);
    }

    /** Power hits harder, Punch knocks further, Flame burns and Potato Recovery gives back. */
    public void setEnchantments(ItemStack cannon) {
        this.damageMultiplier = 1 + 0.2F
            * EnchantmentHelper.getEnchantmentLevel(Enchantments.POWER, cannon);
        this.extraKnockback = 0.5F
            * EnchantmentHelper.getEnchantmentLevel(Enchantments.PUNCH, cannon);
        if (EnchantmentHelper.getEnchantmentLevel(Enchantments.FLAME, cannon) > 0) {
            this.setFire(100);
        }
        int recovery = EnchantmentHelper.getEnchantmentLevel(AllEnchantments.POTATO_RECOVERY,
            cannon);
        this.recoveryChance = recovery > 0 ? 0.125F + recovery * 0.125F : 0.0F;
    }

    public PotatoProjectileType getType() {
        PotatoProjectileType type = AllPotatoProjectileTypes.find(this.getAmmo());
        return type != null ? type : AllPotatoProjectileTypes.FALLBACK;
    }

    @Nullable
    private Entity getStuckTo() {
        int id = this.dataManager.get(STUCK_TO);
        return id < 0 ? null : this.world.getEntityByID(id);
    }

    @Override
    protected float getGravityVelocity() {
        return 0.05F;
    }

    @Override
    public void onUpdate() {
        if (this.dataManager.get(STUCK_TO) >= 0) {
            this.slide();
            return;
        }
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

    /** Rides on what it stuck to, sinking until it drops off the bottom. */
    private void slide() {
        this.onEntityUpdate();
        Entity target = this.getStuckTo();
        if (target == null || !target.isEntityAlive() || this.posY < target.posY - 0.1) {
            if (!this.world.isRemote) {
                this.pop();
            }
            return;
        }
        Rotations at = this.dataManager.get(STUCK_AT);
        this.slideSpeed += 0.007;
        float height = at.getY() - (float) this.slideSpeed;
        this.setPosition(target.posX + at.getX(), target.posY + height, target.posZ + at.getZ());
        if (!this.world.isRemote) {
            this.dataManager.set(STUCK_AT, new Rotations(at.getX(), height, at.getZ()));
        }
    }

    /** Shots in the air can strike one another, and a player can bat one down. */
    @Override
    public boolean canBeCollidedWith() {
        return !this.isDead && this.dataManager.get(STUCK_TO) < 0;
    }

    @Override
    public boolean attackEntityFrom(DamageSource source, float amount) {
        if (source.isFireDamage() || this.isEntityInvulnerable(source)) {
            return false;
        }
        if (!this.world.isRemote) {
            this.pop();
        }
        return true;
    }

    private void pop() {
        AllSoundEvents.POTATO_HIT.playOnServer(this.world, this.getPosition());
        if (this.world instanceof WorldServer server && !this.getAmmo().isEmpty()) {
            server.spawnParticle(EnumParticleTypes.ITEM_CRACK, this.posX, this.posY, this.posZ, 7,
                0.0, 0.0, 0.0, 0.1, Item.getIdFromItem(this.getAmmo().getItem()),
                this.getAmmo().getMetadata());
        }
        this.setDead();
    }

    @Override
    protected void onImpact(RayTraceResult result) {
        if (this.world.isRemote) {
            return;
        }
        PotatoProjectileType type = this.getType();
        if (result.entityHit != null) {
            this.hit(result.entityHit, type);
        } else if (result.getBlockPos() != null) {
            if (!type.onBlockHit(this.world, result)) {
                this.recover(type);
            }
            this.pop();
        }
    }

    private void hit(Entity target, PotatoProjectileType type) {
        // The pellets of one spread start inside one another.
        if (target instanceof PotatoProjectileEntity && this.ticksExisted < 10
            && target.ticksExisted < 10) {
            return;
        }
        if (target instanceof PotatoProjectileEntity other && other.getType() != type) {
            if (this.getThrower() instanceof EntityPlayer player) {
                AllAdvancements.POTATO_CANNON_COLLIDE.awardTo(player);
            }
            if (other.getThrower() instanceof EntityPlayer player) {
                AllAdvancements.POTATO_CANNON_COLLIDE.awardTo(player);
            }
        }
        if (target instanceof EntityWither wither && wither.isArmored()) {
            this.pop();
            return;
        }
        boolean burning = target.isBurning();
        if (!(target instanceof EntityEnderman)) {
            int seconds = Math.max(type.getFireSeconds(), this.isBurning() ? 5 : 0);
            if (seconds > 0) {
                target.setFire(seconds);
            }
        }
        DamageSource source = PromptDamageSources.potatoCannon(this, this.getThrower());
        if (!target.attackEntityFrom(source, type.getDamage() * this.damageMultiplier)) {
            if (!burning) {
                target.extinguish();
            }
            this.pop();
            return;
        }
        if (!(target instanceof EntityLivingBase living)) {
            this.recover(type);
            this.pop();
            return;
        }
        if (this.getThrower() instanceof EntityPlayer player
            && (!target.isEntityAlive() && target instanceof IMob
                || target instanceof EntityPlayer && target != player)) {
            AllAdvancements.POTATO_CANNON.awardTo(player);
        }
        if (!type.onEntityHit(living, this)) {
            this.recover(type);
        }
        // Fast ammunition lands again sooner than a hurt entity would normally allow.
        if (type.getReloadTicks() < 10) {
            living.hurtResistantTime = type.getReloadTicks() + 10;
        }
        float knockback = type.getKnockback() + this.extraKnockback;
        if (knockback > 0 && this.motionX * this.motionX + this.motionZ * this.motionZ > 0) {
            living.knockBack(this, knockback * 0.6F, -this.motionX, -this.motionZ);
            living.velocityChanged = true;
        }
        if (type.isSticky() && living.isEntityAlive()) {
            AllSoundEvents.POTATO_HIT.playOnServer(this.world, this.getPosition());
            this.dataManager.set(STUCK_AT, new Rotations((float) (this.posX - living.posX),
                (float) (this.posY - living.posY), (float) (this.posZ - living.posZ)));
            this.dataManager.set(STUCK_TO, living.getEntityId());
            this.motionX = this.motionY = this.motionZ = 0;
        } else {
            this.pop();
        }
    }

    private void recover(PotatoProjectileType type) {
        ItemStack left = this.rand.nextFloat() < this.recoveryChance
            ? this.getAmmo().copy() : type.getDropStack();
        if (!left.isEmpty()) {
            this.entityDropItem(left, 0.0F);
        }
    }

    @Override
    public void writeEntityToNBT(NBTTagCompound tag) {
        super.writeEntityToNBT(tag);
        tag.setTag("Ammo", this.getAmmo().writeToNBT(new NBTTagCompound()));
        tag.setFloat("Recovery", this.recoveryChance);
        tag.setFloat("DamageMultiplier", this.damageMultiplier);
        tag.setFloat("Knockback", this.extraKnockback);
    }

    @Override
    public void readEntityFromNBT(NBTTagCompound tag) {
        super.readEntityFromNBT(tag);
        this.setAmmo(new ItemStack(tag.getCompoundTag("Ammo")));
        this.recoveryChance = tag.getFloat("Recovery");
        this.damageMultiplier = tag.hasKey("DamageMultiplier")
            ? tag.getFloat("DamageMultiplier") : 1.0F;
        this.extraKnockback = tag.getFloat("Knockback");
    }

    @Nullable
    @Override
    public EntityLivingBase getThrower() {
        return super.getThrower();
    }
}
