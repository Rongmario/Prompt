/*
 * Copyright (c) 2026 Claude Fable 5.2 / Opus 5.5/5.6, Rongmario
 * SPDX-License-Identifier: MIT
 */

package zone.rong.prompt.content.equipment.potatoCannon;

import java.util.ArrayList;
import java.util.List;
import java.util.function.BiPredicate;
import net.minecraft.entity.EntityLivingBase;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.potion.Potion;
import net.minecraft.potion.PotionEffect;
import net.minecraft.util.math.RayTraceResult;
import net.minecraft.world.World;

/** How one kind of ammunition flies and what it does where it lands. */
public class PotatoProjectileType {

    private final List<Item> items = new ArrayList<>();

    /** The item variants that count, or null for all of them. */
    private int[] metas;

    private float damage = 1.0F;

    private float knockback = 1.0F;

    private int reloadTicks = 10;

    private float velocity = 1.0F;

    private float soundPitch = 1.0F;

    private int split = 1;

    private int fireSeconds;

    private boolean sticky;
    private int flightSpin;

    private ItemStack dropStack = ItemStack.EMPTY;

    private BiPredicate<EntityLivingBase, PotatoProjectileEntity> entityHit = (target, shot) -> false;

    private BlockHit blockHit = (world, hit) -> false;

    public boolean matches(ItemStack stack) {
        if (!this.items.contains(stack.getItem())) {
            return false;
        }
        if (this.metas == null) {
            return true;
        }
        for (int meta : this.metas) {
            if (meta == stack.getMetadata()) {
                return true;
            }
        }
        return false;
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

    /** How long a target burns, set before the blow so a kill drops cooked meat. */
    public int getFireSeconds() {
        return this.fireSeconds;
    }

    /** Whether a shot clings to what it hits and slides off. */
    public boolean isSticky() {
        return this.sticky;
    }

    /** Zero for ammunition that tumbles. */
    public int getFlightSpin() {
        return this.flightSpin;
    }

    /** What an unrecovered shot leaves behind, such as the bowl of a stew. */
    public ItemStack getDropStack() {
        return this.dropStack.copy();
    }

    /** True when the target has used the ammunition up. */
    public boolean onEntityHit(EntityLivingBase target, PotatoProjectileEntity projectile) {
        return this.entityHit.test(target, projectile);
    }

    public boolean onBlockHit(World world, RayTraceResult hit) {
        return this.blockHit.apply(world, hit);
    }

    /** What a shot does to the block it lands on, and whether that used it up. */
    public interface BlockHit {

        boolean apply(World world, RayTraceResult hit);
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

        public Builder fire(int seconds) {
            this.type.fireSeconds = seconds;
            return this;
        }

        /** Flies point first, spinning this fast about its length, where other ammunition tumbles. */
        public Builder towardMotion(int spin) {
            this.type.flightSpin = spin;
            return this;
        }

        public Builder sticky() {
            this.type.sticky = true;
            return this;
        }

        public Builder onEntityHit(BiPredicate<EntityLivingBase, PotatoProjectileEntity> action) {
            this.type.entityHit = action;
            return this;
        }

        /** Effects on whatever is hit, which keep the ammunition unless it is consumed. */
        public Builder effects(boolean consumed, Potion potion, int ticks, int amplifier) {
            var before = this.type.entityHit;
            this.type.entityHit = (target, shot) -> {
                before.test(target, shot);
                target.addPotionEffect(new PotionEffect(potion, ticks, amplifier));
                return consumed;
            };
            return this;
        }

        public Builder onBlockHit(BlockHit action) {
            this.type.blockHit = action;
            return this;
        }

        public Builder items(Item... items) {
            this.type.items.addAll(List.of(items));
            return this;
        }

        public Builder metas(int... metas) {
            this.type.metas = metas;
            return this;
        }

        public PotatoProjectileType build() {
            return this.type;
        }
    }
}
