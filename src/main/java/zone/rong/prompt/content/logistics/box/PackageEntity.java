/*
 * Copyright (c) 2026 Claude Fable 5.2 / Opus 5.5/5.6, Rongmario
 * SPDX-License-Identifier: MIT
 */

package zone.rong.prompt.content.logistics.box;

import io.netty.buffer.ByteBuf;
import java.util.Collections;
import javax.annotation.Nullable;
import net.minecraft.entity.Entity;
import net.minecraft.entity.EntityLivingBase;
import net.minecraft.entity.item.EntityItem;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.init.SoundEvents;
import net.minecraft.inventory.EntityEquipmentSlot;
import net.minecraft.item.ItemStack;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.util.DamageSource;
import net.minecraft.util.EnumHand;
import net.minecraft.util.EnumHandSide;
import net.minecraft.util.SoundCategory;
import net.minecraft.util.math.Vec3d;
import net.minecraft.world.World;
import net.minecraftforge.fml.common.network.ByteBufUtils;
import net.minecraftforge.fml.common.registry.IEntityAdditionalSpawnData;
import zone.rong.prompt.foundation.utility.AngleHelper;

/**
 * A package in the world: it falls, is pushed along by other packages, and is picked up by hand.
 *
 * <p>It is a living entity for the same reason Create's is, namely that nothing else is pushed
 * about by its neighbours. Nothing drives it, so the equipment slots stay empty.
 */
public class PackageEntity extends EntityLivingBase implements IEntityAdditionalSpawnData {

    /** Ticks a package resists being pulled into an inventory after it appears. */
    private static final int INSERTION_DELAY = 30;

    private ItemStack box = ItemStack.EMPTY;

    private int insertionDelay = INSERTION_DELAY;

    public PackageEntity(World world) {
        super(world);
        this.setSize(1.0F, 1.0F);
        this.rotationYaw = this.rand.nextFloat() * 360.0F;
        this.rotationYawHead = this.rotationYaw;
        this.prevRotationYaw = this.rotationYaw;
    }

    public static PackageEntity fromDroppedItem(World world, Entity original, ItemStack stack) {
        PackageEntity box = new PackageEntity(world);
        box.setPosition(original.posX, original.posY, original.posZ);
        box.setBox(stack);
        box.motionX = original.motionX * 1.5;
        box.motionY = original.motionY * 1.5;
        box.motionZ = original.motionZ * 1.5;
        return box;
    }

    public static PackageEntity fromItemStack(World world, Vec3d position, ItemStack stack) {
        PackageEntity box = new PackageEntity(world);
        box.setPosition(position.x, position.y, position.z);
        box.setBox(stack);
        return box;
    }

    public ItemStack getBox() {
        return this.box;
    }

    public void setBox(ItemStack box) {
        this.box = box.copy();
        this.setSize(PackageItem.getWidth(this.box), PackageItem.getHeight(this.box));
    }

    public String getAddress() {
        return PackageItem.getAddress(this.box);
    }

    /** Pulls the package towards a spot and reports whether it is ready to be taken in. */
    public static boolean centerPackage(Entity entity, @Nullable Vec3d target) {
        return !(entity instanceof PackageEntity packageEntity)
            || packageEntity.decreaseInsertionTimer(target);
    }

    public boolean decreaseInsertionTimer(@Nullable Vec3d targetSpot) {
        if (targetSpot != null) {
            this.motionX *= 0.75;
            this.motionY *= 0.1875;
            this.motionZ *= 0.75;
            this.setPosition(this.posX + (targetSpot.x - this.posX) * 0.2,
                this.posY + (targetSpot.y - this.posY) * 0.2,
                this.posZ + (targetSpot.z - this.posZ) * 0.2);
            float yawTarget = (int) this.rotationYaw / 90 * 90;
            this.rotationYaw = AngleHelper.angleLerp(0.5F, this.rotationYaw, yawTarget);
        }
        this.insertionDelay = Math.max(this.insertionDelay - 3, 0);
        return this.insertionDelay == 0;
    }

    @Override
    public void onUpdate() {
        this.insertionDelay = Math.min(this.insertionDelay + 1, INSERTION_DELAY);
        super.onUpdate();
        if (!this.world.isRemote && !PackageItem.isPackage(this.box)) {
            this.setDead();
        }
    }

    @Override
    public boolean canBePushed() {
        return true;
    }

    @Override
    public boolean canBeCollidedWith() {
        return true;
    }

    /** Only a package resting lower than this one is nudged, so stacks do not jitter apart. */
    @Override
    public void applyEntityCollision(Entity entity) {
        if (entity instanceof PackageEntity) {
            if (entity.getEntityBoundingBox().minY < this.getEntityBoundingBox().maxY) {
                super.applyEntityCollision(entity);
            }
            return;
        }
        if (entity.getEntityBoundingBox().minY <= this.getEntityBoundingBox().minY) {
            super.applyEntityCollision(entity);
        }
    }

    @Override
    public boolean processInitialInteract(EntityPlayer player, EnumHand hand) {
        if (!player.getHeldItem(hand).isEmpty()) {
            return false;
        }
        if (this.world.isRemote) {
            return true;
        }
        player.setHeldItem(hand, this.box);
        this.world.playSound(null, this.getPosition(), SoundEvents.ENTITY_ITEM_PICKUP,
            SoundCategory.PLAYERS, 0.2F, 0.75F + this.world.rand.nextFloat());
        this.setDead();
        return true;
    }

    @Override
    public boolean attackEntityFrom(DamageSource source, float amount) {
        if (this.world.isRemote || this.isDead) {
            return false;
        }
        if (source == DamageSource.FALL || source == DamageSource.IN_WALL) {
            return false;
        }
        this.destroy();
        return true;
    }

    /** Breaking a package spills what it held. */
    private void destroy() {
        for (ItemStack stack : PackageItem.getContentsAsList(this.box)) {
            this.entityDropItem(stack, 0.0F);
        }
        this.setDead();
    }

    @Override
    public void readEntityFromNBT(NBTTagCompound tag) {
        super.readEntityFromNBT(tag);
        this.setBox(new ItemStack(tag.getCompoundTag("Box")));
        this.insertionDelay = tag.getInteger("InsertionDelay");
    }

    @Override
    public void writeEntityToNBT(NBTTagCompound tag) {
        super.writeEntityToNBT(tag);
        tag.setTag("Box", this.box.writeToNBT(new NBTTagCompound()));
        tag.setInteger("InsertionDelay", this.insertionDelay);
    }

    @Override
    public void writeSpawnData(ByteBuf buffer) {
        ByteBufUtils.writeItemStack(buffer, this.box);
    }

    @Override
    public void readSpawnData(ByteBuf buffer) {
        this.setBox(ByteBufUtils.readItemStack(buffer));
    }

    @Override
    public Iterable<ItemStack> getArmorInventoryList() {
        return Collections.emptyList();
    }

    @Override
    public ItemStack getItemStackFromSlot(EntityEquipmentSlot slot) {
        return ItemStack.EMPTY;
    }

    @Override
    public void setItemStackToSlot(EntityEquipmentSlot slot, ItemStack stack) {}

    @Override
    public EnumHandSide getPrimaryHand() {
        return EnumHandSide.RIGHT;
    }
}
