/*
 * Copyright (c) 2026 Claude Fable 5.2 / Opus 5.5/5.6, Rongmario
 * SPDX-License-Identifier: MIT
 */

package zone.rong.prompt.content.fluids;

import net.minecraft.entity.Entity;
import net.minecraft.entity.EntityLivingBase;
import net.minecraft.init.Blocks;
import net.minecraft.init.Items;
import net.minecraft.init.MobEffects;
import net.minecraft.item.ItemStack;
import net.minecraft.potion.PotionEffect;
import net.minecraft.potion.PotionUtils;
import net.minecraft.util.math.AxisAlignedBB;
import net.minecraft.util.math.BlockPos;
import net.minecraft.world.World;
import net.minecraftforge.fluids.Fluid;
import net.minecraftforge.fluids.FluidRegistry;
import net.minecraftforge.fluids.FluidStack;

import zone.rong.prompt.AllFluids;
import zone.rong.prompt.content.fluids.potion.PotionFluid;

/** What a fluid does to whatever stands in front of a pipe pouring it. */
final class OpenPipeEffects {

    private OpenPipeEffects() {}

    static boolean has(Fluid fluid) {
        return fluid == FluidRegistry.WATER || fluid == FluidRegistry.LAVA || fluid == AllFluids.MILK
            || fluid == AllFluids.TEA || fluid == AllFluids.POTION;
    }

    static void apply(World world, AxisAlignedBB area, FluidStack fluid) {
        Fluid type = fluid.getFluid();
        if (type == AllFluids.POTION) {
            ItemStack bottle = PotionFluid.bottled(fluid);
            for (EntityLivingBase entity : world.getEntitiesWithinAABB(EntityLivingBase.class, area,
                EntityLivingBase::canBeHitWithPotion)) {
                for (PotionEffect effect : PotionUtils.getEffectsFromStack(bottle)) {
                    if (effect.getPotion().isInstant()) {
                        effect.getPotion().affectEntity(null, null, entity, effect.getAmplifier(), 0.5D);
                    } else {
                        entity.addPotionEffect(new PotionEffect(effect));
                    }
                }
            }
            return;
        }
        if (world.getTotalWorldTime() % 5 != 0) {
            return;
        }
        if (type == FluidRegistry.WATER) {
            for (Entity entity : world.getEntitiesWithinAABB(Entity.class, area, Entity::isBurning)) {
                entity.extinguish();
            }
            for (BlockPos pos : BlockPos.getAllInBox((int) area.minX, (int) area.minY, (int) area.minZ,
                (int) area.maxX - 1, (int) area.maxY - 1, (int) area.maxZ - 1)) {
                if (world.getBlockState(pos).getBlock() == Blocks.FIRE) {
                    world.setBlockToAir(pos);
                }
            }
        } else if (type == FluidRegistry.LAVA) {
            for (Entity entity : world.getEntitiesWithinAABB(Entity.class, area,
                entity -> !entity.isImmuneToFire())) {
                entity.setFire(3);
            }
        } else {
            for (EntityLivingBase entity : world.getEntitiesWithinAABB(EntityLivingBase.class, area,
                EntityLivingBase::canBeHitWithPotion)) {
                if (type == AllFluids.MILK) {
                    entity.curePotionEffects(new ItemStack(Items.MILK_BUCKET));
                } else {
                    entity.addPotionEffect(new PotionEffect(MobEffects.HASTE, 21, 0, false, false));
                }
            }
        }
    }
}
