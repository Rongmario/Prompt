/*
 * Copyright (c) 2026 Claude Fable 5.2 / Opus 5.5/5.6, Rongmario
 * SPDX-License-Identifier: MIT
 */

package zone.rong.prompt.content.logistics.chainConveyor;

import net.minecraft.block.state.IBlockState;
import net.minecraft.entity.EntityLivingBase;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.item.ItemStack;
import net.minecraft.tileentity.TileEntity;
import net.minecraft.util.EnumFacing;
import net.minecraft.util.EnumHand;
import net.minecraft.util.math.AxisAlignedBB;
import net.minecraft.util.math.BlockPos;
import net.minecraft.world.IBlockAccess;
import net.minecraft.world.World;
import zone.rong.prompt.backport.block.BlockProperties;
import zone.rong.prompt.content.kinetics.base.AbstractSimpleShaftBlock;
import zone.rong.prompt.content.logistics.box.PackageItem;

/**
 * A chain conveyor wheel. Chains run between wheels and carry packages along them.
 *
 * <p>Create also rides players on its chains and routes packages by address. Prompt carries a
 * package to the next wheel and hands it to whatever is next to it. See
 * {@code docs/divergences.md}.
 */
public class ChainConveyorBlock extends AbstractSimpleShaftBlock {

    /** The rim overhangs the block by ten pixels on each side. */
    private static final AxisAlignedBB OUTLINE =
        new AxisAlignedBB(-10 / 16.0D, 0, -10 / 16.0D, 26 / 16.0D, 1, 26 / 16.0D);

    public ChainConveyorBlock(BlockProperties properties) {
        super(properties);
    }

    @Override
    public TileEntity createTileEntity(World world, IBlockState state) {
        return new ChainConveyorBlockEntity();
    }

    /** Two wheels cannot stand next to each other, because their rims would meet. */
    @Override
    public boolean canPlaceBlockAt(World world, BlockPos pos) {
        for (int x = -1; x <= 1; x++) {
            for (int z = -1; z <= 1; z++) {
                if (world.getBlockState(pos.add(x, 0, z)).getBlock() == this) {
                    return false;
                }
            }
        }
        return super.canPlaceBlockAt(world, pos);
    }

    /** A wheel always lies flat, whatever it is placed against. */
    @Override
    public IBlockState getStateForPlacement(World world, BlockPos pos, EnumFacing facing, float hitX,
                                            float hitY, float hitZ, int meta, EntityLivingBase placer,
                                            EnumHand hand) {
        return this.getDefaultState();
    }

    @Override
    public IBlockState getRotatedBlockState(IBlockState state, EnumFacing face) {
        return this.getDefaultState();
    }

    @Override
    public boolean onBlockActivated(World world, BlockPos pos, IBlockState state,
                                    EntityPlayer player, EnumHand hand, EnumFacing facing,
                                    float hitX, float hitY, float hitZ) {
        ItemStack held = player.getHeldItem(hand);
        if (ChainConveyorConnections.isChain(held)) {
            return ChainConveyorConnections.onClickedWithChain(world, pos, player, held);
        }

        if (!PackageItem.isPackage(held)) {
            return false;
        }

        TileEntity entity = world.getTileEntity(pos);
        if (!(entity instanceof ChainConveyorBlockEntity wheel)) {
            return false;
        }
        BlockPos chain = wheel.firstConnection();
        if (chain == null) {
            return false;
        }
        if (!world.isRemote && wheel.put(chain, held.splitStack(1))) {
            return true;
        }
        return !world.isRemote;
    }

    @Override
    public void breakBlock(World world, BlockPos pos, IBlockState state) {
        TileEntity entity = world.getTileEntity(pos);
        if (entity instanceof ChainConveyorBlockEntity wheel) {
            ChainConveyorConnections.tearDown(world, pos, wheel);
        }
        super.breakBlock(world, pos, state);
    }

    @Override
    public AxisAlignedBB getBoundingBox(IBlockState state, IBlockAccess world, BlockPos pos) {
        return FULL_BLOCK_AABB;
    }

    @Override
    public AxisAlignedBB getSelectedBoundingBox(IBlockState state, World world, BlockPos pos) {
        return OUTLINE.offset(pos);
    }

    @Override
    public boolean isFullCube(IBlockState state) {
        return false;
    }

    @Override
    public boolean isOpaqueCube(IBlockState state) {
        return false;
    }
}
