/*
 * Copyright (c) 2026 Claude Fable 5.2 / Opus 5.5/5.6, Rongmario
 * SPDX-License-Identifier: MIT
 */

package zone.rong.prompt.content.materials;

import net.minecraft.entity.item.EntityXPOrb;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.init.SoundEvents;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.util.ActionResult;
import net.minecraft.util.EnumActionResult;
import net.minecraft.util.EnumFacing;
import net.minecraft.util.EnumHand;
import net.minecraft.util.SoundCategory;
import net.minecraft.util.math.Vec3d;
import net.minecraft.world.World;
import zone.rong.prompt.foundation.utility.VecHelper;

/**
 * Bottled experience in solid form. Three points a nugget, the whole stack unless the player is
 * sneaking.
 */
public class ExperienceNuggetItem extends Item {

    private static final int VALUE = 3;

    public ExperienceNuggetItem() {
        this.setMaxStackSize(64);
    }

    @Override
    public boolean hasEffect(ItemStack stack) {
        return true;
    }

    @Override
    public ActionResult<ItemStack> onItemRightClick(World world, EntityPlayer player,
                                                    EnumHand hand) {
        ItemStack nuggets = player.getHeldItem(hand);
        if (world.isRemote) {
            world.playSound(player, player.getPosition(), SoundEvents.BLOCK_GLASS_BREAK, SoundCategory.PLAYERS,
                0.5F, 1.0F);
            return new ActionResult<>(EnumActionResult.SUCCESS, nuggets);
        }

        // A whole stack bursts into five orbs beside the player's hand.
        int used = player.isSneaking() ? 1 : nuggets.getCount();
        int total = VALUE * used;
        int orbs = used == 1 ? 1 : 5;
        int each = 1 + total / orbs;
        Vec3d look = player.getLookVec();
        Vec3d side = look.crossProduct(
            VecHelper.rotate(new Vec3d(-0.75D, 0, 0), -player.rotationYaw, EnumFacing.Axis.Y));
        Vec3d from = new Vec3d(player.posX, player.posY + player.getEyeHeight(), player.posZ)
            .add(look.scale(0.5D)).add(side);
        for (int i = 0; i < orbs && total > i * each; i++) {
            EntityXPOrb orb = new EntityXPOrb(world, from.x, from.y, from.z, Math.min(each, total - i * each));
            Vec3d motion = look.scale(0.2D).add(0, 0.2D, 0)
                .add(VecHelper.offsetRandomly(Vec3d.ZERO, world.rand, 1).normalize().scale(0.1D));
            orb.motionX = motion.x;
            orb.motionY = motion.y;
            orb.motionZ = motion.z;
            world.spawnEntity(orb);
        }
        nuggets.shrink(used);
        return new ActionResult<>(EnumActionResult.SUCCESS, nuggets);
    }
}
