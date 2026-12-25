/*
 * Copyright (c) 2026 Claude Fable 5.2 / Opus 5.5/5.6, Rongmario
 * SPDX-License-Identifier: MIT
 */

package zone.rong.prompt.content.fluids.drain;

import net.minecraft.util.math.MathHelper;
import zone.rong.prompt.foundation.fluid.SmartFluidTank;
import net.minecraftforge.fluids.capability.IFluidHandler;
import zone.rong.prompt.content.fluids.bucket.FluidBucketItem;
import zone.rong.prompt.content.fluids.transfer.ItemFluids;
import zone.rong.prompt.content.kinetics.belt.behaviour.DirectBeltInputBehaviour;
import zone.rong.prompt.foundation.blockEntity.behaviour.BlockEntityBehaviour;
import net.minecraft.util.SoundCategory;
import net.minecraft.entity.item.EntityItem;
import net.minecraft.entity.Entity;
import net.minecraft.block.state.IBlockState;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.item.ItemStack;
import net.minecraft.tileentity.TileEntity;
import net.minecraft.util.EnumFacing;
import net.minecraft.util.EnumHand;
import net.minecraft.util.math.AxisAlignedBB;
import net.minecraft.util.math.BlockPos;
import net.minecraft.world.IBlockAccess;
import net.minecraft.world.World;
import net.minecraftforge.items.ItemHandlerHelper;
import zone.rong.prompt.backport.block.BaseBlock;
import zone.rong.prompt.backport.block.BlockProperties;

/**
 * The item drain. Clicking it with a container puts it on the grate, clicking it empty takes it
 * back.
 */
public class ItemDrainBlock extends BaseBlock {

    private static final AxisAlignedBB SHAPE =
        new AxisAlignedBB(0, 0, 0, 1, 13 / 16.0D, 1);

    public ItemDrainBlock(BlockProperties properties) {
        super(properties);
    }

    @Override
    public boolean hasTileEntity(IBlockState state) {
        return true;
    }

    @Override
    public TileEntity createTileEntity(World world, IBlockState state) {
        return new ItemDrainBlockEntity();
    }

    @Override
    public AxisAlignedBB getBoundingBox(IBlockState state, IBlockAccess world, BlockPos pos) {
        return SHAPE;
    }

    @Override
    public boolean hasComparatorInputOverride(IBlockState state) {
        return true;
    }

    @Override
    public int getComparatorInputOverride(IBlockState state, World world, BlockPos pos) {
        if (!(world.getTileEntity(pos) instanceof ItemDrainBlockEntity entity)) {
            return 0;
        }
        SmartFluidTank tank = entity.getTank().getPrimaryHandler();
        double full = (double) tank.getFluidAmount() / tank.getCapacity();
        return MathHelper.floor(full * 14 + (full > 0 ? 1 : 0));
    }

    @Override
    public boolean isFullCube(IBlockState state) {
        return false;
    }

    @Override
    public boolean isOpaqueCube(IBlockState state) {
        return false;
    }

    @Override
    public boolean onBlockActivated(World world, BlockPos pos, IBlockState state,
                                    EntityPlayer player, EnumHand hand, EnumFacing facing,
                                    float hitX, float hitY, float hitZ) {
        TileEntity blockEntity = world.getTileEntity(pos);
        if (!(blockEntity instanceof ItemDrainBlockEntity drain)) {
            return false;
        }
        if (world.isRemote) {
            return true;
        }
        ItemStack held = player.getHeldItem(hand);
        if (!held.isEmpty()) {
            if (emptyByHand(world, pos, player, hand, drain)) {
                return true;
            }
            IFluidHandler tank = drain.getTank().getPrimaryHandler();
            if (FluidBucketItem.interact(player, hand, tank)) {
                return true;
            }
        }
        ItemStack taken = drain.takeHeldItem();
        if (!taken.isEmpty()) {
            ItemHandlerHelper.giveItemToPlayer(player, taken);
        }
        return true;
    }

    /** A full container pours straight into the drain instead of being laid on the grate. */
    private static boolean emptyByHand(World world, BlockPos pos, EntityPlayer player, EnumHand hand,
                                       ItemDrainBlockEntity drain) {
        ItemStack held = player.getHeldItem(hand);
        ItemFluids.Emptied emptied = ItemFluids.empty(held, world.rand);
        if (emptied == null) {
            return false;
        }
        IFluidHandler tank = drain.getTank().getPrimaryHandler();
        drain.getTank().allowInsertion();
        boolean fits = tank.fill(emptied.fluid().copy(), false) == emptied.fluid().amount;
        if (fits) {
            tank.fill(emptied.fluid().copy(), true);
        }
        drain.getTank().forbidInsertion();
        if (!fits) {
            return true;
        }
        world.playSound(null, pos, emptied.fluid().getFluid().getEmptySound(emptied.fluid()),
            SoundCategory.BLOCKS, 1.0F, 1.0F);
        if (!player.isCreative()) {
            held.shrink(1);
            ItemHandlerHelper.giveItemToPlayer(player, emptied.container());
        }
        return true;
    }

    /** A dropped item rolls onto the grate the way it was moving. */
    @Override
    public void onEntityCollision(World world, BlockPos pos, IBlockState state, Entity entity) {
        if (world.isRemote || !(entity instanceof EntityItem item) || !entity.isEntityAlive()) {
            return;
        }
        DirectBeltInputBehaviour input = BlockEntityBehaviour.get(world, pos, DirectBeltInputBehaviour.TYPE);
        if (input == null) {
            return;
        }
        EnumFacing direction = entity.motionX == 0 && entity.motionZ == 0 ? EnumFacing.NORTH
            : EnumFacing.getFacingFromVector((float) entity.motionX, 0, (float) entity.motionZ);
        ItemStack remainder = input.handleInsertion(item.getItem(), direction, false);
        if (remainder.isEmpty()) {
            entity.setDead();
        } else {
            item.setItem(remainder);
        }
    }
}
