/*
 * Copyright (c) 2026 Claude Fable 5.2 / Opus 5.5/5.6, Rongmario
 * SPDX-License-Identifier: MIT
 */

package zone.rong.prompt.content.equipment.potatoCannon;

import java.util.ArrayList;
import java.util.List;
import java.util.function.BiConsumer;
import javax.annotation.Nullable;
import net.minecraft.entity.EntityLivingBase;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.util.math.BlockPos;
import net.minecraft.world.World;

/**
 * What one kind of ammunition does: how hard it hits, how fast it flies, and what happens where it
 * lands.
 */
public class PotatoProjectileType {

    private final List<Item> items = new ArrayList<>();

    private float damage = 1.0F;

    private float knockback = 1.0F;

    private int reloadTicks = 10;

    private float velocity = 1.0F;

    private float soundPitch = 1.0F;

    private int split = 1;

    @Nullable
    private BiConsumer<EntityLivingBase, PotatoProjectileEntity> entityHit;

    @Nullable
    private BlockHit blockHit;

    public List<Item> getItems() {
        return this.items;
    }

    public float getDamage() {
        return this.damage;
    }

    public float getKnockback() {
        return this.knockback;
    }

    public int getReloadTicks() {
        return this.reloadTicks;
    }

    public float getVelocity() {
        return this.velocity;
    }

    public float getSoundPitch() {
        return this.soundPitch;
    }

    public int getSplit() {
        return this.split;
    }

    public void onEntityHit(EntityLivingBase target, PotatoProjectileEntity projectile) {
        if (this.entityHit != null) {
            this.entityHit.accept(target, projectile);
        }
    }

    public boolean onBlockHit(World world, BlockPos pos) {
        return this.blockHit != null && this.blockHit.apply(world, pos);
    }

    /** What a shot does to the block it lands on, and whether that counted. */
    public interface BlockHit {

        boolean apply(World world, BlockPos pos);
    }

    public static class Builder {

        private final PotatoProjectileType type = new PotatoProjectileType();

        public Builder damage(float damage) {
            this.type.damage = damage;
            return this;
        }

        public Builder knockback(float knockback) {
            this.type.knockback = knockback;
            return this;
        }

        public Builder reloadTicks(int ticks) {
            this.type.reloadTicks = ticks;
            return this;
        }

        public Builder velocity(float velocity) {
            this.type.velocity = velocity;
            return this;
        }

        public Builder soundPitch(float pitch) {
            this.type.soundPitch = pitch;
            return this;
        }

        public Builder split(int split) {
            this.type.split = split;
            return this;
        }

        public Builder onEntityHit(BiConsumer<EntityLivingBase, PotatoProjectileEntity> action) {
            this.type.entityHit = action;
            return this;
        }

        public Builder onBlockHit(BlockHit action) {
            this.type.blockHit = action;
            return this;
        }

        public Builder items(Item... items) {
            for (Item item : items) {
                this.type.items.add(item);
            }
            return this;
        }

        public PotatoProjectileType build() {
            return this.type;
        }
    }

    public static ItemStack display(PotatoProjectileType type) {
        return type.items.isEmpty() ? ItemStack.EMPTY : new ItemStack(type.items.get(0));
    }
}
