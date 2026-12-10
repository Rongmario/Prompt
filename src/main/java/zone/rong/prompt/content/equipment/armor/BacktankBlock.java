/*
 * Copyright (c) 2026 Rongmario
 * SPDX-License-Identifier: LGPL-3.0-only
 */

package zone.rong.prompt.content.equipment.armor;

import javax.annotation.Nullable;
import net.minecraft.block.state.IBlockState;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.tileentity.TileEntity;
import net.minecraft.util.EnumFacing;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.RayTraceResult;
import net.minecraft.world.World;
import net.minecraft.entity.player.EntityPlayer;
import zone.rong.prompt.backport.block.BlockProperties;
import zone.rong.prompt.content.kinetics.base.HorizontalKineticBlock;

/**
 * The tank in its placed form. Turning it fills it, and breaking it hands the air back with the
 * item.
 */
public class BacktankBlock extends HorizontalKineticBlock {

    private final boolean netherite;

    public BacktankBlock(BlockProperties properties, boolean netherite) {
        super(properties);
        this.netherite = netherite;
    }

    @Override
    protected net.minecraft.block.state.BlockStateContainer createBlockState() {
        return new net.minecraft.block.state.BlockStateContainer(this, HORIZONTAL_FACING);
    }

    @Override
    public IBlockState getStateFromMeta(int meta) {
        return this.getDefaultState()
            .withProperty(HORIZONTAL_FACING, EnumFacing.byHorizontalIndex(meta & 3));
    }

    @Override
    public int getMetaFromState(IBlockState state) {
        return state.getValue(HORIZONTAL_FACING).getHorizontalIndex();
    }

    @Override
    public IBlockState getStateForPlacement(World world, BlockPos pos, EnumFacing facing,
                                            float hitX, float hitY, float hitZ, int meta,
                                            net.minecraft.entity.EntityLivingBase placer,
                                            net.minecraft.util.EnumHand hand) {
        return this.getDefaultState()
            .withProperty(HORIZONTAL_FACING, placer.getHorizontalFacing().getOpposite());
    }

    @Override
    public boolean hasTileEntity(IBlockState state) {
        return true;
    }

    @Nullable
    @Override
    public TileEntity createTileEntity(World world, IBlockState state) {
        return new BacktankBlockEntity();
    }

    @Override
    public EnumFacing.Axis getRotationAxis(IBlockState state) {
        return EnumFacing.Axis.Y;
    }

    @Override
    public boolean hasShaftTowards(net.minecraft.world.IBlockAccess world, BlockPos pos,
                                   IBlockState state, EnumFacing face) {
        return face == EnumFacing.DOWN;
    }

    /** The item form, carrying whatever air the block had pumped. */
    public ItemStack asItem(World world, BlockPos pos) {
        ItemStack stack = new ItemStack(this.item());
        if (world.getTileEntity(pos) instanceof BacktankBlockEntity tank && tank.airLevel > 0) {
            BacktankUtil.setAir(stack, tank.airLevel);
        }
        return stack;
    }

    private Item item() {
        return this.netherite ? zone.rong.prompt.AllItems.NETHERITE_BACKTANK.get()
            : zone.rong.prompt.AllItems.COPPER_BACKTANK.get();
    }

    @Override
    public void breakBlock(World world, BlockPos pos, IBlockState state) {
        if (!world.isRemote) {
            spawnAsEntity(world, pos, this.asItem(world, pos));
        }
        super.breakBlock(world, pos, state);
    }

    @Override
    public boolean removedByPlayer(IBlockState state, World world, BlockPos pos,
                                   EntityPlayer player, boolean willHarvest) {
        // The air is in the block entity, so the drop has to be made before the block goes.
        return super.removedByPlayer(state, world, pos, player, willHarvest);
    }

    @Override
    public ItemStack getPickBlock(IBlockState state, RayTraceResult target, World world,
                                  BlockPos pos, EntityPlayer player) {
        return this.asItem(world, pos);
    }

    @Override
    public java.util.List<ItemStack> getDrops(net.minecraft.world.IBlockAccess world, BlockPos pos,
                                              IBlockState state, int fortune) {
        // The drop is spawned in breakBlock, where the block entity is still there to read.
        return java.util.Collections.emptyList();
    }
}
