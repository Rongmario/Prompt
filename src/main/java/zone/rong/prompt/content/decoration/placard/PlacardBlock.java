/*
 * Copyright (c) 2026 Rongmario
 * SPDX-License-Identifier: LGPL-3.0-only
 */

package zone.rong.prompt.content.decoration.placard;

import net.minecraft.block.BlockHorizontal;
import net.minecraft.block.properties.PropertyBool;
import net.minecraft.block.properties.PropertyDirection;
import net.minecraft.block.state.BlockStateContainer;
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
import net.minecraftforge.items.ItemHandlerHelper;
import zone.rong.prompt.backport.block.BaseBlock;
import zone.rong.prompt.backport.block.BlockProperties;

/**
 * A placard. It hangs on a wall, holds one item and pulses when that item changes.
 *
 * <p>Create's placard can also sit on a floor or a ceiling, which with its facing and its power
 * is twenty-four blockstates. Prompt hangs it on walls only, for eight. See
 * {@code docs/divergences.md}.
 */
public class PlacardBlock extends BaseBlock {

    public static final PropertyDirection FACING = BlockHorizontal.FACING;

    public static final PropertyBool POWERED = PropertyBool.create("powered");

    public PlacardBlock(BlockProperties properties) {
        super(properties);
        this.setDefaultState(this.blockState.getBaseState()
            .withProperty(FACING, EnumFacing.NORTH)
            .withProperty(POWERED, false));
    }

    @Override
    protected BlockStateContainer createBlockState() {
        return new BlockStateContainer(this, FACING, POWERED);
    }

    @Override
    public IBlockState getStateFromMeta(int meta) {
        return this.getDefaultState()
            .withProperty(FACING, EnumFacing.byHorizontalIndex(meta & 3))
            .withProperty(POWERED, (meta & 4) != 0);
    }

    @Override
    public int getMetaFromState(IBlockState state) {
        return state.getValue(FACING).getHorizontalIndex() | (state.getValue(POWERED) ? 4 : 0);
    }

    @Override
    public boolean hasTileEntity(IBlockState state) {
        return true;
    }

    @Override
    public TileEntity createTileEntity(World world, IBlockState state) {
        return new PlacardBlockEntity();
    }

    @Override
    public IBlockState getStateForPlacement(World world, BlockPos pos, EnumFacing facing,
                                            float hitX, float hitY, float hitZ, int meta,
                                            EntityLivingBase placer, EnumHand hand) {
        EnumFacing horizontal = facing.getAxis().isHorizontal() ? facing
            : placer == null ? EnumFacing.NORTH : placer.getHorizontalFacing();
        return this.getDefaultState().withProperty(FACING, horizontal);
    }

    @Override
    public AxisAlignedBB getBoundingBox(IBlockState state, IBlockAccess world, BlockPos pos) {
        double depth = 2 / 16.0D;
        switch (state.getValue(FACING)) {
            case NORTH: return new AxisAlignedBB(0, 0, 0, 1, 1, depth);
            case SOUTH: return new AxisAlignedBB(0, 0, 1 - depth, 1, 1, 1);
            case WEST: return new AxisAlignedBB(0, 0, 0, depth, 1, 1);
            default: return new AxisAlignedBB(1 - depth, 0, 0, 1, 1, 1);
        }
    }

    @Override
    public boolean isFullCube(IBlockState state) {
        return false;
    }

    @Override
    public boolean isOpaqueCube(IBlockState state) {
        return false;
    }

    /** An empty placard takes the held item, a full one hands it back. Either sends a pulse. */
    @Override
    public boolean onBlockActivated(World world, BlockPos pos, IBlockState state,
                                    EntityPlayer player, EnumHand hand, EnumFacing facing,
                                    float hitX, float hitY, float hitZ) {
        TileEntity blockEntity = world.getTileEntity(pos);
        if (!(blockEntity instanceof PlacardBlockEntity placard)) {
            return false;
        }
        if (world.isRemote) {
            return true;
        }
        ItemStack held = player.getHeldItem(hand);
        if (placard.getHeldItem().isEmpty()) {
            if (held.isEmpty()) {
                return false;
            }
            placard.setHeldItem(ItemHandlerHelper.copyStackWithSize(held, 1));
            if (!player.capabilities.isCreativeMode) {
                held.shrink(1);
            }
        } else {
            ItemHandlerHelper.giveItemToPlayer(player, placard.getHeldItem());
            placard.setHeldItem(ItemStack.EMPTY);
        }
        placard.pulse();
        return true;
    }

    @Override
    public boolean canProvidePower(IBlockState state) {
        return true;
    }

    @Override
    public int getWeakPower(IBlockState state, IBlockAccess world, BlockPos pos, EnumFacing side) {
        return state.getValue(POWERED) ? 15 : 0;
    }

    @Override
    public void breakBlock(World world, BlockPos pos, IBlockState state) {
        TileEntity blockEntity = world.getTileEntity(pos);
        if (blockEntity instanceof PlacardBlockEntity placard
            && !placard.getHeldItem().isEmpty()) {
            net.minecraft.inventory.InventoryHelper.spawnItemStack(world,
                pos.getX() + 0.5, pos.getY() + 0.5, pos.getZ() + 0.5, placard.getHeldItem());
        }
        super.breakBlock(world, pos, state);
    }
}
