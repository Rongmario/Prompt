/*
 * Copyright (c) 2026 Claude Fable 5.2 / Opus 5.5/5.6, Rongmario
 * SPDX-License-Identifier: MIT
 */

package zone.rong.prompt.content.equipment.potatoCannon;

import com.mojang.authlib.GameProfile;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;
import javax.annotation.Nullable;
import net.minecraft.block.Block;
import net.minecraft.block.BlockCrops;
import net.minecraft.entity.item.EntityFallingBlock;
import net.minecraft.entity.monster.EntityZombieVillager;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.init.Blocks;
import net.minecraft.init.Items;
import net.minecraft.init.MobEffects;
import net.minecraft.init.SoundEvents;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.util.EnumFacing;
import net.minecraft.util.EnumHand;
import net.minecraft.util.SoundCategory;
import net.minecraft.util.math.BlockPos;
import net.minecraft.world.WorldServer;
import net.minecraftforge.common.util.FakePlayerFactory;
import zone.rong.prompt.AllItems;

public final class AllPotatoProjectileTypes {

    private static final List<PotatoProjectileType> ALL = new ArrayList<>();

    private static final GameProfile CURER =
        new GameProfile(UUID.fromString("be12d3dc-27d3-4992-8c97-66be53fd49c5"), "Converter");

    public static final PotatoProjectileType FALLBACK = register(new PotatoProjectileType.Builder()
        .damage(0.0F).build());

    static {
        register(new PotatoProjectileType.Builder()
            .damage(5.0F).reloadTicks(15).velocity(1.25F).knockback(1.5F)
            .onBlockHit(plant(Blocks.POTATOES))
            .items(Items.POTATO).build());
        register(new PotatoProjectileType.Builder()
            .damage(5.0F).reloadTicks(15).velocity(1.25F).knockback(0.5F).fire(3)
            .items(Items.BAKED_POTATO).build());
        register(new PotatoProjectileType.Builder()
            .damage(4.0F).reloadTicks(12).velocity(1.45F).knockback(0.3F).soundPitch(1.5F)
            .onBlockHit(plant(Blocks.CARROTS))
            .towardMotion(1)
            .items(Items.CARROT).build());
        register(new PotatoProjectileType.Builder()
            .damage(12.0F).reloadTicks(15).velocity(1.45F).knockback(0.5F).soundPitch(1.5F)
            .towardMotion(2)
            .items(Items.GOLDEN_CARROT).build());
        register(new PotatoProjectileType.Builder()
            .damage(5.0F).reloadTicks(15).velocity(1.25F).knockback(0.05F)
            .effects(false, MobEffects.POISON, 160, 0)
            .items(Items.POISONOUS_POTATO).build());
        register(new PotatoProjectileType.Builder()
            .damage(3.0F).reloadTicks(15).velocity(1.2F).knockback(0.05F)
            .onEntityHit((target, shot) -> teleport(target))
            .items(Items.CHORUS_FRUIT).build());
        register(new PotatoProjectileType.Builder()
            .damage(5.0F).velocity(1.45F).knockback(0.5F).soundPitch(1.1F)
            .items(Items.APPLE).build());
        register(new PotatoProjectileType.Builder()
            .damage(6.0F).reloadTicks(15).velocity(1.35F).knockback(0.1F).soundPitch(1.1F)
            .effects(false, MobEffects.SLOWNESS, 160, 1)
            .items(AllItems.HONEYED_APPLE.get()).build());
        register(new PotatoProjectileType.Builder()
            .reloadTicks(100).velocity(1.45F).knockback(0.05F).soundPitch(1.1F)
            .onEntityHit((target, shot) -> goldenApple(target))
            .items(Items.GOLDEN_APPLE).metas(0).build());
        register(new PotatoProjectileType.Builder()
            .reloadTicks(100).velocity(1.45F).knockback(0.05F).soundPitch(1.1F)
            .effects(true, MobEffects.REGENERATION, 400, 1)
            .effects(true, MobEffects.RESISTANCE, 6000, 0)
            .effects(true, MobEffects.FIRE_RESISTANCE, 6000, 0)
            .effects(true, MobEffects.ABSORPTION, 2400, 3)
            .items(Items.GOLDEN_APPLE).metas(1).build());
        register(new PotatoProjectileType.Builder()
            .damage(2.0F).reloadTicks(5).velocity(1.6F).knockback(0.1F).soundPitch(1.6F)
            .towardMotion(2)
            .items(Items.BEETROOT).build());
        register(new PotatoProjectileType.Builder()
            .damage(3.0F).reloadTicks(8).velocity(1.45F).knockback(0.1F).soundPitch(1.5F)
            .items(Items.MELON).build());
        register(new PotatoProjectileType.Builder()
            .damage(5.0F).reloadTicks(8).velocity(1.45F).knockback(0.1F).soundPitch(1.5F)
            .effects(false, MobEffects.GLOWING, 100, 0)
            .items(Items.SPECKLED_MELON).build());
        register(new PotatoProjectileType.Builder()
            .damage(8.0F).reloadTicks(20).velocity(0.95F).knockback(2.0F).soundPitch(0.9F)
            .onBlockHit(place(Blocks.MELON_BLOCK))
            .items(Item.getItemFromBlock(Blocks.MELON_BLOCK)).build());
        register(new PotatoProjectileType.Builder()
            .damage(6.0F).reloadTicks(15).velocity(0.95F).knockback(2.0F).soundPitch(0.9F)
            .onBlockHit(place(Blocks.PUMPKIN))
            .items(Item.getItemFromBlock(Blocks.PUMPKIN)).build());
        register(new PotatoProjectileType.Builder()
            .damage(7.0F).reloadTicks(15).velocity(1.1F).knockback(0.05F).soundPitch(1.1F).sticky()
            .items(Items.PUMPKIN_PIE).build());
        register(new PotatoProjectileType.Builder()
            .damage(8.0F).reloadTicks(15).velocity(1.1F).knockback(0.1F).sticky()
            .items(Items.CAKE).build());
        register(new PotatoProjectileType.Builder()
            .damage(15.0F).reloadTicks(20).velocity(1.1F).knockback(0.3F).fire(12).sticky()
            .items(AllItems.BLAZE_CAKE.get()).build());
        register(new PotatoProjectileType.Builder()
            .damage(4.0F).velocity(1.05F).knockback(0.2F).soundPitch(1.25F).split(3)
            .items(AllItems.CHOCOLATE_GLAZED_BERRIES.get()).build());
        // Raw cod, salmon and clownfish. The fourth fish is the pufferfish.
        register(new PotatoProjectileType.Builder()
            .damage(4.0F).velocity(1.3F).knockback(0.6F).soundPitch(1.3F).sticky()
            .towardMotion(1)
            .items(Items.FISH).metas(0, 1, 2).build());
        register(new PotatoProjectileType.Builder()
            .damage(4.0F).velocity(1.3F).knockback(0.6F).soundPitch(1.3F).sticky()
            .towardMotion(1)
            .items(Items.COOKED_FISH).build());
        register(new PotatoProjectileType.Builder()
            .damage(4.0F).velocity(1.1F).knockback(0.4F).soundPitch(1.1F).sticky()
            .effects(true, MobEffects.POISON, 1200, 1)
            .effects(true, MobEffects.HUNGER, 300, 2)
            .effects(true, MobEffects.NAUSEA, 300, 0)
            .towardMotion(1)
            .items(Items.FISH).metas(3).build());
    }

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
            if (type.matches(stack)) {
                return type;
            }
        }
        return null;
    }

    private static boolean teleport(net.minecraft.entity.EntityLivingBase target) {
        double x = target.posX;
        double y = target.posY;
        double z = target.posZ;
        for (int attempt = 0; attempt < 16; attempt++) {
            if (target.attemptTeleport(x + (target.getRNG().nextDouble() - 0.5) * 20,
                Math.max(0, y + target.getRNG().nextInt(20) - 10),
                z + (target.getRNG().nextDouble() - 0.5) * 20)) {
                target.dismountRidingEntity();
                target.world.playSound(null, x, y, z, SoundEvents.ITEM_CHORUS_FRUIT_TELEPORT,
                    SoundCategory.PLAYERS, 1.0F, 1.0F);
                return true;
            }
        }
        return false;
    }

    /** Cures a weakened zombie villager, and otherwise feeds whatever it hits. */
    private static boolean goldenApple(net.minecraft.entity.EntityLivingBase target) {
        if (target instanceof EntityZombieVillager zombie
            && zombie.isPotionActive(MobEffects.WEAKNESS)) {
            EntityPlayer curer = FakePlayerFactory.get((WorldServer) zombie.world, CURER);
            curer.setHeldItem(EnumHand.MAIN_HAND, new ItemStack(Items.GOLDEN_APPLE));
            zombie.processInteract(curer, EnumHand.MAIN_HAND);
            return true;
        }
        target.addPotionEffect(new net.minecraft.potion.PotionEffect(MobEffects.REGENERATION, 100, 1));
        target.addPotionEffect(new net.minecraft.potion.PotionEffect(MobEffects.ABSORPTION, 2400, 0));
        return true;
    }

    private static PotatoProjectileType.BlockHit plant(Block crop) {
        return (world, hit) -> {
            BlockPos above = hit.getBlockPos().up();
            if (hit.sideHit != EnumFacing.UP || !world.getBlockState(above).getBlock()
                .isReplaceable(world, above) || !crop.canPlaceBlockAt(world, above)) {
                return false;
            }
            world.setBlockState(above, ((BlockCrops) crop).withAge(0));
            return true;
        };
    }

    /** Sets the block on a top face, and lets it fall from any other. */
    private static PotatoProjectileType.BlockHit place(Block block) {
        return (world, hit) -> {
            BlockPos at = hit.getBlockPos().offset(hit.sideHit);
            if (!world.getBlockState(at).getBlock().isReplaceable(world, at)) {
                return false;
            }
            if (hit.sideHit == EnumFacing.UP) {
                world.setBlockState(at, block.getDefaultState());
                return true;
            }
            double y = hit.hitVec.y - 0.5;
            if (!world.isAirBlock(at.up())) {
                y = Math.min(y, at.getY());
            }
            if (!world.isAirBlock(at.down())) {
                y = Math.max(y, at.getY());
            }
            EntityFallingBlock falling = new EntityFallingBlock(world, at.getX() + 0.5, y,
                at.getZ() + 0.5, block.getDefaultState());
            // A block that has not yet fallen a tick expects to find itself where it started.
            falling.fallTime = 1;
            world.spawnEntity(falling);
            return true;
        };
    }
}
