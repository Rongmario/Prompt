/*
 * Copyright (c) 2026 Claude Fable 5.2 / Opus 5.5/5.6, Rongmario
 * SPDX-License-Identifier: MIT
 */

package zone.rong.prompt.content.equipment.sandPaper;

import net.minecraft.util.SoundCategory;
import java.util.List;
import java.util.Random;
import net.minecraft.entity.EntityLivingBase;
import net.minecraft.entity.item.EntityItem;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.util.ActionResult;
import net.minecraft.item.EnumAction;
import net.minecraft.util.EnumActionResult;
import net.minecraft.util.EnumHand;
import net.minecraft.util.EnumParticleTypes;
import net.minecraft.util.math.AxisAlignedBB;
import net.minecraft.util.math.RayTraceResult;
import net.minecraft.util.math.Vec3d;
import net.minecraft.world.World;
import net.minecraftforge.common.ForgeHooks;
import zone.rong.prompt.AllSoundEvents;
import zone.rong.prompt.content.processing.recipe.ProcessingRecipe;
import zone.rong.prompt.content.processing.recipe.ProcessingRecipes;

/**
 * Polishes what the other hand holds, or an item lying where the player looks. What is being
 * polished rides along in the paper's own tag while the player holds the button down.
 */
public class SandPaperItem extends Item {

    private static final String POLISHING = "Polishing";

    private static final int USE_TICKS = 32;

    private static final double PICKUP_RANGE = 3.0D;

    public SandPaperItem() {
        this.setMaxStackSize(1);
        this.setMaxDamage(8);
    }

    /** The item a paper is working on, empty when it is idle. */
    public static ItemStack polishing(ItemStack paper) {
        NBTTagCompound tag = paper.getTagCompound();
        return tag != null && tag.hasKey(POLISHING)
            ? new ItemStack(tag.getCompoundTag(POLISHING)) : ItemStack.EMPTY;
    }

    private static void setPolishing(ItemStack paper, ItemStack polishing) {
        NBTTagCompound tag = paper.hasTagCompound() ? paper.getTagCompound() : new NBTTagCompound();
        if (polishing.isEmpty()) {
            tag.removeTag(POLISHING);
        } else {
            tag.setTag(POLISHING, polishing.writeToNBT(new NBTTagCompound()));
        }
        paper.setTagCompound(tag);
    }

    public static boolean canPolish(ItemStack stack) {
        return !stack.isEmpty() && ProcessingRecipes.POLISHING.find(stack) != null;
    }

    @Override
    public ActionResult<ItemStack> onItemRightClick(World world, EntityPlayer player, EnumHand hand) {
        ItemStack paper = player.getHeldItem(hand);
        if (!polishing(paper).isEmpty()) {
            player.setActiveHand(hand);
            return new ActionResult<>(EnumActionResult.PASS, paper);
        }

        EnumHand otherHand = hand == EnumHand.MAIN_HAND ? EnumHand.OFF_HAND : EnumHand.MAIN_HAND;
        ItemStack other = player.getHeldItem(otherHand);
        if (canPolish(other)) {
            ItemStack taken = other.splitStack(1);
            player.setActiveHand(hand);
            setPolishing(paper, taken);
            return new ActionResult<>(EnumActionResult.SUCCESS, paper);
        }

        EntityItem nearby = this.findAimedAt(world, player);
        if (nearby == null) {
            return new ActionResult<>(EnumActionResult.FAIL, paper);
        }

        player.setActiveHand(hand);
        if (!world.isRemote) {
            ItemStack stack = nearby.getItem();
            setPolishing(paper, stack.splitStack(1));
            if (stack.isEmpty()) {
                nearby.setDead();
            } else {
                nearby.setItem(stack);
            }
        }
        return new ActionResult<>(EnumActionResult.SUCCESS, paper);
    }

    /** The first item to polish near where the player's view meets a block or runs out of reach. */
    private EntityItem findAimedAt(World world, EntityPlayer player) {
        RayTraceResult hit = this.rayTrace(world, player, false);
        Vec3d aim = hit != null ? hit.hitVec : player.getPositionEyes(1.0F).add(
            player.getLookVec().scale(player.getEntityAttribute(EntityPlayer.REACH_DISTANCE)
                .getAttributeValue()));
        AxisAlignedBB box = new AxisAlignedBB(aim, aim).grow(1.0D);
        List<EntityItem> items = world.getEntitiesWithinAABB(EntityItem.class, box);
        for (EntityItem item : items) {
            if (item.isEntityAlive() && item.getDistanceSq(player) <= PICKUP_RANGE * PICKUP_RANGE
                && canPolish(item.getItem())) {
                return item;
            }
        }
        return null;
    }

    @Override
    public ItemStack onItemUseFinish(ItemStack paper, World world, EntityLivingBase entity) {
        ItemStack toPolish = polishing(paper);
        if (toPolish.isEmpty() || !(entity instanceof EntityPlayer player)) {
            return paper;
        }

        if (world.isRemote) {
            spawnParticles(world, entity, toPolish);
            return paper;
        }

        ProcessingRecipe recipe = ProcessingRecipes.POLISHING.find(toPolish);
        if (recipe != null) {
            for (ItemStack result : recipe.rollResults(new Random())) {
                give(player, result);
            }
            give(player, ForgeHooks.getContainerItem(toPolish));
        } else {
            give(player, toPolish);
        }
        setPolishing(paper, ItemStack.EMPTY);
        paper.damageItem(1, player);
        AllSoundEvents.SANDING_SHORT.playOnServer(world, player.getPosition());
        return paper;
    }

    /** Grit flies off what is being polished, and the sanding is heard every seventh tick. */
    @Override
    public void onUsingTick(ItemStack paper, EntityLivingBase entity, int count) {
        ItemStack polished = polishing(paper);
        if (!entity.world.isRemote || polished.isEmpty()) {
            return;
        }
        Vec3d look = entity.getLookVec();
        Vec3d at = entity.getPositionEyes(1.0F).add(look.scale(0.5)).subtract(0, 0.2, 0);
        entity.world.spawnParticle(EnumParticleTypes.ITEM_CRACK, at.x, at.y, at.z,
            look.x * 0.1 + (entity.world.rand.nextDouble() - 0.5) * 0.1, 0.05,
            look.z * 0.1 + (entity.world.rand.nextDouble() - 0.5) * 0.1,
            Item.getIdFromItem(polished.getItem()), polished.getMetadata());
        if ((USE_TICKS - count - 6) % 7 == 0) {
            entity.world.playSound(entity.posX, entity.posY, entity.posZ,
                AllSoundEvents.SANDING_SHORT.getMainEvent(), SoundCategory.PLAYERS,
                0.9F + 0.2F * entity.world.rand.nextFloat(), 0.9F + 0.2F * entity.world.rand.nextFloat(), false);
        }
    }

    /** Letting go early hands the item back unpolished. */
    @Override
    public void onPlayerStoppedUsing(ItemStack paper, World world, EntityLivingBase entity,
                                     int timeLeft) {
        ItemStack unfinished = polishing(paper);
        if (world.isRemote || unfinished.isEmpty() || !(entity instanceof EntityPlayer player)) {
            return;
        }
        setPolishing(paper, ItemStack.EMPTY);
        give(player, unfinished);
    }

    private static void give(EntityPlayer player, ItemStack stack) {
        if (!stack.isEmpty() && !player.inventory.addItemStackToInventory(stack)) {
            player.dropItem(stack, false);
        }
    }

    private static void spawnParticles(World world, EntityLivingBase entity, ItemStack polished) {
        Random random = world.rand;
        for (int i = 0; i < 20; i++) {
            world.spawnParticle(EnumParticleTypes.ITEM_CRACK,
                entity.posX, entity.posY + entity.getEyeHeight(), entity.posZ,
                (random.nextDouble() - 0.5D) / 8.0D, (random.nextDouble() - 0.5D) / 8.0D,
                (random.nextDouble() - 0.5D) / 8.0D,
                Item.getIdFromItem(polished.getItem()), polished.getMetadata());
        }
    }

    @Override
    public EnumAction getItemUseAction(ItemStack stack) {
        return EnumAction.BOW;
    }

    @Override
    public int getItemEnchantability() {
        return 1;
    }

    @Override
    public int getMaxItemUseDuration(ItemStack stack) {
        return USE_TICKS;
    }
}
