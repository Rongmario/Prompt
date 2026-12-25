/*
 * Copyright (c) 2026 Claude Fable 5.2 / Opus 5.5/5.6, Rongmario
 * SPDX-License-Identifier: MIT
 */

package zone.rong.prompt.content.logistics.factoryBoard;

import java.util.UUID;
import net.minecraft.block.Block;
import net.minecraft.block.properties.PropertyBool;
import net.minecraft.block.properties.PropertyDirection;
import net.minecraft.block.state.BlockStateContainer;
import net.minecraft.block.state.IBlockState;
import net.minecraft.entity.EntityLivingBase;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.item.ItemStack;
import net.minecraft.tileentity.TileEntity;
import net.minecraft.util.EnumActionResult;
import net.minecraft.util.EnumFacing;
import net.minecraft.util.EnumHand;
import net.minecraft.util.math.AxisAlignedBB;
import net.minecraft.util.math.BlockPos;
import net.minecraft.world.IBlockAccess;
import net.minecraft.world.World;
import zone.rong.prompt.backport.block.BaseBlock;
import zone.rong.prompt.backport.block.BlockProperties;
import zone.rong.prompt.content.equipment.wrench.IWrenchable;
import zone.rong.prompt.content.logistics.packagerLink.LogisticallyLinkedBlockItem;

/**
 * The factory gauge. It sits flat against the inventory it keeps stocked.
 */
public class FactoryPanelBlock extends BaseBlock implements IWrenchable {

    public static final PropertyDirection FACING = PropertyDirection.create("facing");

    public static final PropertyBool POWERED = PropertyBool.create("powered");

    private static final AxisAlignedBB[] SHAPES = new AxisAlignedBB[6];

    static {
        double thickness = 2 / 16.0D;
        SHAPES[EnumFacing.DOWN.getIndex()] = new AxisAlignedBB(0, 0, 0, 1, thickness, 1);
        SHAPES[EnumFacing.UP.getIndex()] = new AxisAlignedBB(0, 1 - thickness, 0, 1, 1, 1);
        SHAPES[EnumFacing.NORTH.getIndex()] = new AxisAlignedBB(0, 0, 0, 1, 1, thickness);
        SHAPES[EnumFacing.SOUTH.getIndex()] = new AxisAlignedBB(0, 0, 1 - thickness, 1, 1, 1);
        SHAPES[EnumFacing.WEST.getIndex()] = new AxisAlignedBB(0, 0, 0, thickness, 1, 1);
        SHAPES[EnumFacing.EAST.getIndex()] = new AxisAlignedBB(1 - thickness, 0, 0, 1, 1, 1);
    }

    public FactoryPanelBlock(BlockProperties properties) {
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
            .withProperty(FACING, EnumFacing.byIndex(meta & 7))
            .withProperty(POWERED, (meta & 8) != 0);
    }

    @Override
    public int getMetaFromState(IBlockState state) {
        return state.getValue(FACING).getIndex() | (state.getValue(POWERED) ? 8 : 0);
    }

    @Override
    public AxisAlignedBB getBoundingBox(IBlockState state, IBlockAccess world, BlockPos pos) {
        return SHAPES[state.getValue(FACING).getIndex()];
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
    public boolean hasTileEntity(IBlockState state) {
        return true;
    }

    @Override
    public TileEntity createTileEntity(World world, IBlockState state) {
        return new FactoryPanelBlockEntity();
    }

    @Override
    public IBlockState getStateForPlacement(World world, BlockPos pos, EnumFacing facing,
                                            float hitX, float hitY, float hitZ, int meta,
                                            EntityLivingBase placer, EnumHand hand) {
        return this.getDefaultState().withProperty(FACING, facing.getOpposite());
    }

    @Override
    public void onBlockPlacedBy(World world, BlockPos pos, IBlockState state,
                                EntityLivingBase placer, ItemStack stack) {
        super.onBlockPlacedBy(world, pos, state, placer, stack);
        TileEntity blockEntity = world.getTileEntity(pos);
        if (world.isRemote || !(blockEntity instanceof FactoryPanelBlockEntity panel)) {
            return;
        }
        UUID frequency = LogisticallyLinkedBlockItem.getFrequency(stack);
        panel.behaviour.setFrequency(frequency == null ? UUID.randomUUID() : frequency);
    }

    /** A powered panel stops ordering, the way Create's does. */
    @Override
    public void neighborChanged(IBlockState state, World world, BlockPos pos, Block block,
                                BlockPos fromPos) {
        if (world.isRemote) {
            return;
        }
        boolean powered = world.isBlockPowered(pos);
        if (state.getValue(POWERED) != powered) {
            world.setBlockState(pos, state.withProperty(POWERED, powered), 2);
        }
    }

    @Override
    public boolean onBlockActivated(World world, BlockPos pos, IBlockState state,
                                    EntityPlayer player, EnumHand hand, EnumFacing facing,
                                    float hitX, float hitY, float hitZ) {
        TileEntity blockEntity = world.getTileEntity(pos);
        if (!(blockEntity instanceof FactoryPanelBlockEntity panel)) {
            return false;
        }
        ItemStack held = player.getHeldItem(hand);
        if (held.getItem() instanceof LogisticallyLinkedBlockItem) {
            if (!world.isRemote) {
                LogisticallyLinkedBlockItem.setFrequency(held, panel.behaviour.freqId);
            }
            return true;
        }
        if (held.isEmpty() && !player.isSneaking()) {
            if (!world.isRemote) {
                panel.reportState(player);
            }
            return true;
        }
        return panel.getFiltering().handleInteraction(player, hand);
    }

    @Override
    public EnumActionResult onWrenched(IBlockState state, World world, BlockPos pos,
                                       EnumFacing side, EntityPlayer player) {
        if (!world.isRemote) {
            world.setBlockState(pos, state.withProperty(FACING,
                EnumFacing.byIndex((state.getValue(FACING).getIndex() + 1) % 6)));
        }
        return EnumActionResult.SUCCESS;
    }
}
