/*
 * Copyright (c) 2026 Claude Fable 5.2 / Opus 5.5/5.6, Rongmario
 * SPDX-License-Identifier: MIT
 */

package zone.rong.prompt.content.equipment.potatoCannon;

import java.util.ArrayList;
import java.util.List;
import javax.annotation.Nullable;
import net.minecraft.block.BlockCrops;
import net.minecraft.init.Blocks;
import net.minecraft.init.Items;
import net.minecraft.init.MobEffects;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.potion.PotionEffect;
import net.minecraft.util.math.BlockPos;
import net.minecraft.world.World;
import zone.rong.prompt.AllItems;

/**
 * Every kind of ammunition the cannon fires. Create's list, minus what 1.12.2 has no item for.
 */
public final class AllPotatoProjectileTypes {

    private static final List<PotatoProjectileType> ALL = new ArrayList<>();

    public static final PotatoProjectileType FALLBACK = register(new PotatoProjectileType.Builder()
        .damage(10.0F).reloadTicks(10).velocity(1.0F).knockback(0.5F).build());

    public static final PotatoProjectileType POTATO = register(new PotatoProjectileType.Builder()
        .damage(5.0F).reloadTicks(10).velocity(1.25F).knockback(0.5F)
        .items(Items.POTATO).build());

    public static final PotatoProjectileType BAKED_POTATO =
        register(new PotatoProjectileType.Builder()
            .damage(5.0F).reloadTicks(15).velocity(1.25F).knockback(0.5F)
            .onEntityHit((target, projectile) -> target.setFire(3))
            .items(Items.BAKED_POTATO).build());

    public static final PotatoProjectileType CARROT = register(new PotatoProjectileType.Builder()
        .damage(4.0F).reloadTicks(12).velocity(1.45F).knockback(0.3F).soundPitch(1.5F)
        .onBlockHit(plant(Blocks.CARROTS))
        .items(Items.CARROT).build());

    public static final PotatoProjectileType GOLDEN_CARROT =
        register(new PotatoProjectileType.Builder()
            .damage(12.0F).reloadTicks(15).velocity(1.45F).knockback(0.3F).soundPitch(1.5F)
            .items(Items.GOLDEN_CARROT).build());

    public static final PotatoProjectileType POISON_POTATO =
        register(new PotatoProjectileType.Builder()
            .damage(5.0F).reloadTicks(15).velocity(1.25F).knockback(0.5F)
            .onEntityHit((target, projectile) ->
                target.addPotionEffect(new PotionEffect(MobEffects.POISON, 160, 1)))
            .items(Items.POISONOUS_POTATO).build());

    public static final PotatoProjectileType CHORUS_FRUIT =
        register(new PotatoProjectileType.Builder()
            .damage(3.0F).reloadTicks(15).velocity(1.2F).knockback(0.05F)
            .onEntityHit((target, projectile) -> {
                if (target.world.isRemote) {
                    return;
                }
                // Create teleports the victim; the chorus fruit's own jump is the nearest thing
                // 1.12 offers without rewriting it.
                target.attemptTeleport(target.posX + (target.world.rand.nextDouble() - 0.5D) * 16.0D,
                    target.posY + target.world.rand.nextInt(16) - 8,
                    target.posZ + (target.world.rand.nextDouble() - 0.5D) * 16.0D);
            })
            .items(Items.CHORUS_FRUIT).build());

    public static final PotatoProjectileType APPLE = register(new PotatoProjectileType.Builder()
        .damage(5.0F).reloadTicks(10).velocity(1.45F).knockback(0.5F).soundPitch(1.1F)
        .items(Items.APPLE).build());

    public static final PotatoProjectileType HONEYED_APPLE =
        register(new PotatoProjectileType.Builder()
            .damage(6.0F).reloadTicks(15).velocity(1.35F).knockback(0.1F).soundPitch(1.1F)
            .onEntityHit((target, projectile) ->
                target.addPotionEffect(new PotionEffect(MobEffects.SLOWNESS, 160, 2)))
            .items(AllItems.HONEYED_APPLE.get()).build());

    public static final PotatoProjectileType GOLDEN_APPLE =
        register(new PotatoProjectileType.Builder()
            .damage(1.0F).reloadTicks(100).velocity(1.45F).knockback(0.05F).soundPitch(1.1F)
            .onEntityHit((target, projectile) ->
                target.addPotionEffect(new PotionEffect(MobEffects.REGENERATION, 100, 1)))
            .items(Items.GOLDEN_APPLE).build());

    public static final PotatoProjectileType BEETROOT = register(new PotatoProjectileType.Builder()
        .damage(2.0F).reloadTicks(5).velocity(1.6F).knockback(0.1F).soundPitch(1.6F)
        .onBlockHit(plant(Blocks.BEETROOTS))
        .items(Items.BEETROOT).build());

    public static final PotatoProjectileType MELON_SLICE =
        register(new PotatoProjectileType.Builder()
            .damage(3.0F).reloadTicks(8).velocity(1.45F).knockback(0.1F).soundPitch(1.5F)
            .items(Items.MELON).build());

    public static final PotatoProjectileType GLISTERING_MELON =
        register(new PotatoProjectileType.Builder()
            .damage(5.0F).reloadTicks(8).velocity(1.45F).knockback(0.1F).soundPitch(1.5F)
            .onEntityHit((target, projectile) ->
                target.addPotionEffect(new PotionEffect(MobEffects.GLOWING, 100, 1)))
            .items(Items.SPECKLED_MELON).build());

    public static final PotatoProjectileType MELON_BLOCK =
        register(new PotatoProjectileType.Builder()
            .damage(8.0F).reloadTicks(20).velocity(0.95F).knockback(2.0F).soundPitch(0.9F)
            .onBlockHit(place(Blocks.MELON_BLOCK))
            .items(Item.getItemFromBlock(Blocks.MELON_BLOCK)).build());

    public static final PotatoProjectileType PUMPKIN_BLOCK =
        register(new PotatoProjectileType.Builder()
            .damage(6.0F).reloadTicks(15).velocity(0.95F).knockback(2.0F).soundPitch(0.9F)
            .onBlockHit(place(Blocks.PUMPKIN))
            .items(Item.getItemFromBlock(Blocks.PUMPKIN)).build());

    public static final PotatoProjectileType PUMPKIN_PIE =
        register(new PotatoProjectileType.Builder()
            .damage(7.0F).reloadTicks(15).velocity(1.1F).knockback(0.5F).soundPitch(1.1F)
            .items(Items.PUMPKIN_PIE).build());

    public static final PotatoProjectileType CAKE = register(new PotatoProjectileType.Builder()
        .damage(1.0F).reloadTicks(20).velocity(0.95F).knockback(2.0F).soundPitch(0.9F)
        .items(Items.CAKE).build());

    /** 1.12 keeps every fish under one item, so one type covers them all. */
    public static final PotatoProjectileType FISH = register(new PotatoProjectileType.Builder()
        .damage(4.0F).reloadTicks(10).velocity(1.0F).knockback(0.5F).soundPitch(1.2F)
        .items(Items.FISH).build());

    private AllPotatoProjectileTypes() {}

    private static PotatoProjectileType register(PotatoProjectileType type) {
        ALL.add(type);
        return type;
    }

    @Nullable
    public static PotatoProjectileType find(ItemStack stack) {
        if (stack.isEmpty()) {
            return null;
        }
        for (PotatoProjectileType type : ALL) {
            if (type.getItems().contains(stack.getItem())) {
                return type;
            }
        }
        return null;
    }

    private static PotatoProjectileType.BlockHit plant(net.minecraft.block.Block crop) {
        return (world, pos) -> {
            BlockPos above = pos.up();
            if (!world.isAirBlock(above)
                || !crop.canPlaceBlockAt(world, above)) {
                return false;
            }
            world.setBlockState(above, ((BlockCrops) crop).withAge(0));
            return true;
        };
    }

    private static PotatoProjectileType.BlockHit place(net.minecraft.block.Block block) {
        return (world, pos) -> {
            BlockPos above = pos.up();
            if (!world.isAirBlock(above)) {
                return false;
            }
            world.setBlockState(above, block.getDefaultState());
            return true;
        };
    }
}
