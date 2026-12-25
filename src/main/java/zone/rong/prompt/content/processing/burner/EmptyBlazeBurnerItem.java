/*
 * Copyright (c) 2026 Claude Fable 5.2 / Opus 5.5/5.6, Rongmario
 * SPDX-License-Identifier: MIT
 */

package zone.rong.prompt.content.processing.burner;

import net.minecraft.block.state.IBlockState;
import net.minecraft.entity.Entity;
import net.minecraft.entity.EntityList;
import net.minecraft.entity.EntityLivingBase;
import net.minecraft.entity.monster.EntityBlaze;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.init.SoundEvents;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.nbt.NBTTagList;
import net.minecraft.tileentity.TileEntityMobSpawner;
import net.minecraft.util.EnumActionResult;
import net.minecraft.util.EnumFacing;
import net.minecraft.util.EnumHand;
import net.minecraft.util.EnumParticleTypes;
import net.minecraft.util.ResourceLocation;
import net.minecraft.util.SoundCategory;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Vec3d;
import net.minecraft.world.World;
import net.minecraftforge.common.util.Constants;
import net.minecraftforge.items.ItemHandlerHelper;
import zone.rong.prompt.AllBlocks;
import zone.rong.prompt.foundation.utility.VecHelper;

/**
 * An empty blaze burner. It places the burner without a blaze, and catches one when it is used on a
 * blaze or on a spawner that makes them.
 */
public class EmptyBlazeBurnerItem extends Item {

    public EmptyBlazeBurnerItem() {
        this.setMaxStackSize(64);
    }

    @Override
    public EnumActionResult onItemUse(EntityPlayer player, World world, BlockPos pos,
                                      EnumHand hand, EnumFacing facing, float hitX, float hitY,
                                      float hitZ) {
        ItemStack held = player.getHeldItem(hand);
        if (world.getTileEntity(pos) instanceof TileEntityMobSpawner spawner
            && spawnsBlazes(spawner)) {
            this.capture(player, held, hand, VecHelper.getCenterOf(pos));
            return EnumActionResult.SUCCESS;
        }

        BlockPos placeAt = world.getBlockState(pos).getBlock().isReplaceable(world, pos)
            ? pos : pos.offset(facing);
        if (!player.canPlayerEdit(placeAt, facing, held)
            || !world.mayPlace(AllBlocks.BLAZE_BURNER.get(), placeAt, false, facing, player)) {
            return EnumActionResult.FAIL;
        }
        if (!world.isRemote) {
            IBlockState state = AllBlocks.BLAZE_BURNER.get().getDefaultState()
                .withProperty(BlazeBurnerBlock.HEAT_LEVEL, HeatLevel.NONE);
            world.setBlockState(placeAt, state, 3);
        }
        held.shrink(1);
        return EnumActionResult.SUCCESS;
    }

    @Override
    public boolean itemInteractionForEntity(ItemStack held, EntityPlayer player,
                                            EntityLivingBase target, EnumHand hand) {
        if (!(target instanceof EntityBlaze)) {
            return false;
        }
        this.capture(player, held, hand, target.getPositionVector());
        if (!player.world.isRemote) {
            target.setDead();
        }
        // The server empties the hand after a true here if the stack ran out, and with it the
        // burner that was just put there.
        return player.world.isRemote;
    }

    /** The potentials are private, and the saved form lists the only mob where there are none. */
    private static boolean spawnsBlazes(TileEntityMobSpawner spawner) {
        NBTTagList potentials = spawner.getSpawnerBaseLogic().writeToNBT(new NBTTagCompound())
            .getTagList("SpawnPotentials", Constants.NBT.TAG_COMPOUND);
        for (int i = 0; i < potentials.tagCount(); i++) {
            Class<? extends Entity> type = EntityList.getClass(new ResourceLocation(
                potentials.getCompoundTagAt(i).getCompoundTag("Entity").getString("id")));
            if (type != null && EntityBlaze.class.isAssignableFrom(type)) {
                return true;
            }
        }
        return false;
    }

    private void capture(EntityPlayer player, ItemStack held, EnumHand hand, Vec3d at) {
        World world = player.world;
        if (world.isRemote) {
            for (int i = 0; i < 40; i++) {
                Vec3d motion = new Vec3d(world.rand.nextDouble() - 0.5D,
                    world.rand.nextDouble() - 0.5D, world.rand.nextDouble() - 0.5D).scale(0.25D);
                world.spawnParticle(EnumParticleTypes.FLAME, at.x, at.y, at.z, motion.x, motion.y,
                    motion.z);
            }
            return;
        }

        BlockPos pos = new BlockPos(at);
        world.playSound(null, pos, SoundEvents.ENTITY_BLAZE_HURT, SoundCategory.HOSTILE, 0.25F,
            0.75F);
        world.playSound(null, pos, SoundEvents.BLOCK_FIRE_EXTINGUISH, SoundCategory.HOSTILE, 0.5F,
            0.75F);

        ItemStack filled = AllBlocks.BLAZE_BURNER.asStack();
        if (!player.capabilities.isCreativeMode) {
            held.shrink(1);
        }
        if (held.isEmpty()) {
            player.setHeldItem(hand, filled);
        } else {
            ItemHandlerHelper.giveItemToPlayer(player, filled);
        }
    }
}
