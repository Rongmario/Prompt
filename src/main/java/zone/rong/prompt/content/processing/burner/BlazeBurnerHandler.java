/*
 * Copyright (c) 2026 Claude Fable 5.2 / Opus 5.5/5.6, Rongmario
 * SPDX-License-Identifier: MIT
 */

package zone.rong.prompt.content.processing.burner;

import net.minecraft.entity.projectile.EntityEgg;
import net.minecraft.entity.projectile.EntityPotion;
import net.minecraft.init.PotionTypes;
import net.minecraft.init.SoundEvents;
import net.minecraft.item.ItemStack;
import net.minecraft.potion.PotionUtils;
import net.minecraft.util.EnumFacing;
import net.minecraft.util.SoundCategory;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.RayTraceResult;
import net.minecraft.world.World;
import net.minecraftforge.event.entity.ProjectileImpactEvent;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.fml.common.eventhandler.SubscribeEvent;
import zone.rong.prompt.AllBlocks;
import zone.rong.prompt.Prompt;

/** What a thrown egg does to a burner, and a thrown water bottle to a lit one. */
@Mod.EventBusSubscriber(modid = Prompt.ID)
public final class BlazeBurnerHandler {

    private BlazeBurnerHandler() {}

    @SubscribeEvent
    public static void onThrowableImpact(ProjectileImpactEvent.Throwable event) {
        RayTraceResult hit = event.getRayTraceResult();
        World world = event.getThrowable().world;
        if (hit.typeOfHit != RayTraceResult.Type.BLOCK) {
            return;
        }
        if (event.getThrowable() instanceof EntityEgg egg) {
            if (world.getTileEntity(hit.getBlockPos()) instanceof BlazeBurnerBlockEntity burner) {
                event.setCanceled(true);
                egg.setDead();
                if (!world.isRemote) {
                    burner.eatEgg();
                }
            }
        } else if (event.getThrowable() instanceof EntityPotion potion && !world.isRemote
            && isWater(potion.getPotion())) {
            extinguish(world, hit.getBlockPos());
            BlockPos beside = hit.getBlockPos().offset(hit.sideHit);
            extinguish(world, beside);
            for (EnumFacing side : EnumFacing.HORIZONTALS) {
                extinguish(world, beside.offset(side));
            }
        }
    }

    private static boolean isWater(ItemStack potion) {
        return PotionUtils.getPotionFromItem(potion) == PotionTypes.WATER
            && PotionUtils.getEffectsFromStack(potion).isEmpty();
    }

    private static void extinguish(World world, BlockPos pos) {
        if (world.getBlockState(pos).getBlock() == AllBlocks.LIT_BLAZE_BURNER.get()) {
            world.playSound(null, pos, SoundEvents.BLOCK_FIRE_EXTINGUISH, SoundCategory.BLOCKS,
                0.5F, 2.6F + (world.rand.nextFloat() - world.rand.nextFloat()) * 0.8F);
            world.setBlockState(pos, AllBlocks.BLAZE_BURNER.getDefaultState());
        }
    }
}
