/*
 * Copyright (c) 2026 Claude Fable 5.2 / Opus 5.5/5.6, Rongmario
 * SPDX-License-Identifier: MIT
 */

package zone.rong.prompt.content.equipment.potatoCannon;

import zone.rong.prompt.foundation.utility.PromptLang;
import zone.rong.prompt.client.PotatoCannonItemRenderer;
import net.minecraftforge.fml.relauncher.SideOnly;
import net.minecraftforge.fml.relauncher.Side;
import net.minecraft.util.text.TextFormatting;
import net.minecraft.util.math.MathHelper;
import net.minecraft.client.util.ITooltipFlag;
import net.minecraft.client.Minecraft;
import java.util.List;
import net.minecraft.util.EnumParticleTypes;
import zone.rong.prompt.foundation.utility.VecHelper;
import zone.rong.prompt.client.AirParticle;
import java.util.Map;
import net.minecraft.enchantment.Enchantment;
import net.minecraft.enchantment.EnchantmentHelper;
import net.minecraft.init.Enchantments;
import net.minecraft.item.ItemEnchantedBook;
import net.minecraftforge.event.AnvilUpdateEvent;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.fml.common.eventhandler.SubscribeEvent;
import zone.rong.prompt.AllEnchantments;
import zone.rong.prompt.Prompt;
import zone.rong.prompt.client.AirToolBar;
import zone.rong.prompt.content.equipment.armor.BacktankUtil;
import zone.rong.prompt.infrastructure.config.EquipmentConfig;
import javax.annotation.Nullable;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.util.ActionResult;
import net.minecraft.util.EnumActionResult;
import net.minecraft.util.EnumHand;
import net.minecraft.util.math.Vec3d;
import net.minecraft.world.World;
import net.minecraftforge.common.util.FakePlayer;
import zone.rong.prompt.AllSoundEvents;

/**
 * Fires whatever ammunition the player is carrying. The ammunition decides the damage, the speed
 * and how long the cannon takes to reload.
 */
@Mod.EventBusSubscriber(modid = Prompt.ID)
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
    @SideOnly(Side.CLIENT)
    public void addInformation(ItemStack stack, @Nullable World world, List<String> tooltip, ITooltipFlag flag) {
        EntityPlayer player = Minecraft.getMinecraft().player;
        ItemStack ammo = player == null ? null : findAmmo(player);
        if (ammo == null) {
            return;
        }
        PotatoProjectileType type = AllPotatoProjectileTypes.find(ammo);
        int power = EnchantmentHelper.getEnchantmentLevel(Enchantments.POWER, stack);
        int punch = EnchantmentHelper.getEnchantmentLevel(Enchantments.PUNCH, stack);
        float damage = type.getDamage() * (1 + 0.2F * power);
        // Green marks what an enchantment has raised.
        tooltip.add("");
        tooltip.add(TextFormatting.GRAY + ammo.getDisplayName() + ":");
        tooltip.add(" " + stat("attack_damage",
            boosted(power > 0, damage == MathHelper.floor(damage) ? Integer.toString((int) damage) : Float.toString(damage))));
        tooltip.add(" " + stat("reload_ticks", type.getReloadTicks()));
        tooltip.add(" " + stat("knockback", boosted(punch > 0, Float.toString(type.getKnockback() + 0.5F * punch))));
    }

    private static String stat(String name, Object value) {
        return TextFormatting.DARK_GREEN
            + PromptLang.translate("potato_cannon.ammo." + name, value).string();
    }

    private static String boosted(boolean raised, String value) {
        return raised ? TextFormatting.GREEN + value + TextFormatting.DARK_GREEN : value;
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
            PotatoCannonItemRenderer.shoot(hand);
            // The muzzle throws crumbs of the shot ahead of a puff of air.
            Vec3d ahead = player.getLookVec();
            Vec3d muzzle = player.getPositionEyes(1).add(ahead).subtract(0, 0.25D, 0);
            Vec3d thrown = ahead.scale(2.0F * type.getVelocity());
            for (int i = 0; i < 2; i++) {
                Vec3d crumb = VecHelper.offsetRandomly(thrown.scale(0.1D), world.rand, 0.025F);
                world.spawnParticle(EnumParticleTypes.ITEM_CRACK, muzzle.x, muzzle.y, muzzle.z,
                    crumb.x, crumb.y, crumb.z, Item.getIdFromItem(ammo.getItem()), ammo.getMetadata());
                AirParticle.spawn(world, muzzle,
                    VecHelper.offsetRandomly(thrown.scale(2), world.rand, 0.5F), 1, 0.25F);
            }
            return new ActionResult<>(EnumActionResult.SUCCESS, cannon);
        }

        Vec3d look = player.getLookVec();
        Vec3d motion = look.scale(2.0F * type.getVelocity());
        // A spread leaves in a ring about the line of sight.
        Vec3d right = look.crossProduct(Math.abs(look.y) > 0.99
            ? new Vec3d(1, 0, 0) : new Vec3d(0, 1, 0)).normalize();
        Vec3d up = right.crossProduct(look);
        double turn = world.rand.nextDouble() * Math.PI * 2;
        ItemStack shot = ammo.copy();
        shot.setCount(1);
        for (int pellet = 0; pellet < type.getSplit(); pellet++) {
            PotatoProjectileEntity projectile = new PotatoProjectileEntity(world, player);
            projectile.setAmmo(shot);
            projectile.setEnchantments(cannon);
            if (pellet != 0) {
                projectile.recoveryChance = 0.0F;
            }
            Vec3d velocity = motion;
            if (type.getSplit() > 1) {
                double angle = turn + Math.PI * 2 * pellet / type.getSplit()
                    + (world.rand.nextDouble() - 0.5) * Math.toRadians(40);
                velocity = motion.add(right.scale(0.1 * Math.cos(angle)))
                    .add(up.scale(0.1 * Math.sin(angle)));
            }
            projectile.motionX = velocity.x;
            projectile.motionY = velocity.y;
            projectile.motionZ = velocity.z;
            world.spawnEntity(projectile);
        }

        if (!player.capabilities.isCreativeMode) {
            ammo.shrink(1);
            if (!BacktankUtil.canAbsorbDamage(player, EquipmentConfig.MAX_POTATO_CANNON_SHOTS)) {
                cannon.damageItem(1, player);
            }
        }
        // The server tells the client of a cooldown, and a deployer has no client.
        if (!(player instanceof FakePlayer)) {
            player.getCooldownTracker().setCooldown(this, type.getReloadTicks());
        }
        AllSoundEvents.FWOOMP.playOnServer(world, player.getPosition(), 1.0F,
            type.getSoundPitch() + (world.rand.nextFloat() - 0.5F) / 4);
        return new ActionResult<>(EnumActionResult.SUCCESS, cannon);
    }

    @Override
    public int getItemEnchantability() {
        return 1;
    }

    @Override
    public boolean isEnchantable(ItemStack stack) {
        return true;
    }

    @Override
    public boolean canApplyAtEnchantingTable(ItemStack stack, Enchantment enchantment) {
        return takes(enchantment);
    }

    private static boolean takes(Enchantment enchantment) {
        return enchantment == Enchantments.POWER || enchantment == Enchantments.PUNCH
            || enchantment == Enchantments.FLAME || enchantment == Enchantments.LOOTING
            || enchantment == AllEnchantments.POTATO_RECOVERY;
    }

    /** An anvil asks the enchantment, and the bow ones only know bows. */
    @SubscribeEvent
    public static void enchantOnAnvil(AnvilUpdateEvent event) {
        ItemStack cannon = event.getLeft();
        if (!(cannon.getItem() instanceof PotatoCannonItem)
            || !(event.getRight().getItem() instanceof ItemEnchantedBook)) {
            return;
        }
        Map<Enchantment, Integer> enchantments = EnchantmentHelper.getEnchantments(cannon);
        int cost = 0;
        for (var entry : EnchantmentHelper.getEnchantments(event.getRight()).entrySet()) {
            Enchantment enchantment = entry.getKey();
            if (!takes(enchantment)) {
                continue;
            }
            int held = enchantments.getOrDefault(enchantment, 0);
            int level = Math.min(enchantment.getMaxLevel(), held == entry.getValue()
                ? held + 1 : Math.max(held, entry.getValue()));
            if (level > held) {
                enchantments.put(enchantment, level);
                cost += level;
            }
        }
        if (cost == 0) {
            return;
        }
        ItemStack output = cannon.copy();
        EnchantmentHelper.setEnchantments(enchantments, output);
        event.setOutput(output);
        event.setCost(cost);
    }

    @Override
    public boolean showDurabilityBar(ItemStack stack) {
        return EquipmentConfig.MAX_POTATO_CANNON_SHOTS > 0 && AirToolBar.isShown(stack);
    }

    @Override
    public double getDurabilityForDisplay(ItemStack stack) {
        return AirToolBar.missing(stack);
    }
}
