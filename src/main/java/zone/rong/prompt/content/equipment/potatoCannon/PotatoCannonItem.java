/*
 * Copyright (c) 2026 Rongmario
 * SPDX-License-Identifier: LGPL-3.0-only
 */

package zone.rong.prompt.content.equipment.potatoCannon;

import javax.annotation.Nullable;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.util.ActionResult;
import net.minecraft.util.EnumActionResult;
import net.minecraft.util.EnumHand;
import net.minecraft.util.SoundCategory;
import net.minecraft.util.math.Vec3d;
import net.minecraft.init.SoundEvents;
import net.minecraft.world.World;
import net.minecraftforge.common.util.FakePlayer;

/**
 * Fires whatever ammunition the player is carrying. The ammunition decides the damage, the speed
 * and how long the cannon takes to reload.
 */
public class PotatoCannonItem extends Item {

    public PotatoCannonItem() {
        this.setMaxStackSize(1);
        this.setMaxDamage(250);
    }

    /** The first stack in the inventory the cannon knows how to fire. */
    @Nullable
    public static ItemStack findAmmo(EntityPlayer player) {
        for (int slot = 0; slot < player.inventory.getSizeInventory(); slot++) {
            ItemStack stack = player.inventory.getStackInSlot(slot);
            if (AllPotatoProjectileTypes.find(stack) != null) {
                return stack;
            }
        }
        return null;
    }

    @Override
    public ActionResult<ItemStack> onItemRightClick(World world, EntityPlayer player,
                                                    EnumHand hand) {
        ItemStack cannon = player.getHeldItem(hand);
        ItemStack ammo = findAmmo(player);
        if (ammo == null) {
            return new ActionResult<>(EnumActionResult.PASS, cannon);
        }

        PotatoProjectileType type = AllPotatoProjectileTypes.find(ammo);
        if (world.isRemote) {
            return new ActionResult<>(EnumActionResult.SUCCESS, cannon);
        }

        Vec3d look = player.getLookVec();
        ItemStack shot = ammo.copy();
        shot.setCount(1);
        for (int pellet = 0; pellet < type.getSplit(); pellet++) {
            PotatoProjectileEntity projectile = new PotatoProjectileEntity(world, player);
            projectile.setAmmo(shot);
            if (pellet != 0) {
                projectile.recoveryChance = 0.0F;
            }
            projectile.shoot(look.x, look.y, look.z, 2.0F * type.getVelocity(),
                type.getSplit() > 1 ? 8.0F : 1.0F);
            world.spawnEntity(projectile);
        }

        if (!player.capabilities.isCreativeMode) {
            ammo.shrink(1);
            cannon.damageItem(1, player);
        }
        // The server tells the client of a cooldown, and a deployer has no client.
        if (!(player instanceof FakePlayer)) {
            player.getCooldownTracker().setCooldown(this, type.getReloadTicks());
        }
        world.playSound(null, player.posX, player.posY, player.posZ,
            SoundEvents.BLOCK_PISTON_EXTEND, SoundCategory.PLAYERS, 1.0F, type.getSoundPitch());
        return new ActionResult<>(EnumActionResult.SUCCESS, cannon);
    }
}
