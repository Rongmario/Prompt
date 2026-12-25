/*
 * Copyright (c) 2026 Claude Fable 5.2 / Opus 5.5/5.6, Rongmario
 * SPDX-License-Identifier: MIT
 */

package zone.rong.prompt.content.redstone.displayLink;

import java.util.Map;
import net.minecraft.block.Block;
import net.minecraft.block.properties.PropertyBool;
import net.minecraft.block.properties.PropertyDirection;
import net.minecraft.block.state.BlockStateContainer;
import net.minecraft.block.state.IBlockState;
import net.minecraft.entity.EntityLivingBase;
import net.minecraft.entity.player.EntityPlayer;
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
import zone.rong.prompt.backport.shape.Shapes;
import zone.rong.prompt.backport.shape.VoxelShape;
import zone.rong.prompt.content.equipment.wrench.IWrenchable;
import zone.rong.prompt.content.redstone.displayLink.source.RedstonePowerDisplaySource;

/**
 * The display link. It reads the block behind it and writes what it reads to the first display it
 * finds in front.
 */
public class DisplayLinkBlock extends BaseBlock implements IWrenchable {

    public static final PropertyDirection FACING = PropertyDirection.create("facing");

    public static final PropertyBool POWERED = PropertyBool.create("powered");

    private static final Map<EnumFacing, VoxelShape> SHAPES =
        Shapes.forDirectional(Shapes.boxPixels(1, 0, 1, 15, 9, 15));

    public DisplayLinkBlock(BlockProperties properties) {
        super(properties);
        this.setDefaultState(this.blockState.getBaseState()
            .withProperty(FACING, EnumFacing.UP)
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
    public boolean hasTileEntity(IBlockState state) {
        return true;
    }

    @Override
    public TileEntity createTileEntity(World world, IBlockState state) {
        return new DisplayLinkBlockEntity();
    }

    @Override
    public AxisAlignedBB getBoundingBox(IBlockState state, IBlockAccess world, BlockPos pos) {
        return SHAPES.get(state.getValue(FACING)).bounds();
    }

    @Override
    public IBlockState getStateForPlacement(World world, BlockPos pos, EnumFacing facing,
                                            float hitX, float hitY, float hitZ, int meta,
                                            EntityLivingBase placer, EnumHand hand) {
        IBlockState placed = this.getDefaultState().withProperty(FACING, facing);
        return placed.withProperty(POWERED, shouldBePowered(placed, world, pos));
    }

    @Override
    public void neighborChanged(IBlockState state, World world, BlockPos pos, Block block,
                                BlockPos fromPos) {
        if (world.isRemote) {
            return;
        }
        if (fromPos.equals(pos.offset(state.getValue(FACING).getOpposite()))
            && world.getTileEntity(pos) instanceof DisplayLinkBlockEntity link
            && link.getActiveSource() instanceof RedstonePowerDisplaySource) {
            link.tickSource();
        }
        boolean powered = shouldBePowered(state, world, pos);
        if (state.getValue(POWERED) != powered) {
            world.setBlockState(pos, state.withProperty(POWERED, powered), 2);
            if (!powered) {
                TileEntity blockEntity = world.getTileEntity(pos);
                if (blockEntity instanceof DisplayLinkBlockEntity link) {
                    link.onNoLongerPowered();
                }
            }
        }
    }

    private static boolean shouldBePowered(IBlockState state, World world, BlockPos pos) {
        for (EnumFacing side : EnumFacing.VALUES) {
            if (side.getOpposite() == state.getValue(FACING)) {
                continue;
            }
            if (world.getRedstonePower(pos.offset(side), side) > 0) {
                return true;
            }
        }
        return false;
    }

    /** Tells any link reading this block that what it shows has changed. */
    public static void notifyGatherers(World world, BlockPos pos) {
        for (EnumFacing side : EnumFacing.VALUES) {
            BlockPos offsetPos = pos.offset(side);
            IBlockState state = world.getBlockState(offsetPos);
            if (!(state.getBlock() instanceof DisplayLinkBlock)
                || state.getValue(FACING) != side) {
                continue;
            }
            TileEntity blockEntity = world.getTileEntity(offsetPos);
            if (blockEntity instanceof DisplayLinkBlockEntity link) {
                link.tickSource();
            }
        }
    }

    @Override
    public boolean onBlockActivated(World world, BlockPos pos, IBlockState state,
                                    EntityPlayer player, EnumHand hand, EnumFacing facing,
                                    float hitX, float hitY, float hitZ) {
        TileEntity blockEntity = world.getTileEntity(pos);
        if (!(blockEntity instanceof DisplayLinkBlockEntity link)) {
            return false;
        }
        if (!world.isRemote) {
            if (player.isSneaking()) {
                link.cycleTargetLine(player);
            } else {
                link.cycleSource(player);
            }
        }
        return true;
    }

    /** The wrench turns the link, which also sends it looking for a new target. */
    @Override
    public EnumActionResult onWrenched(IBlockState state, World world, BlockPos pos,
                                       EnumFacing side, EntityPlayer player) {
        if (world.isRemote) {
            return EnumActionResult.SUCCESS;
        }
        EnumFacing facing = state.getValue(FACING);
        world.setBlockState(pos, state.withProperty(FACING,
            EnumFacing.byIndex((facing.getIndex() + 1) % 6)));
        TileEntity blockEntity = world.getTileEntity(pos);
        if (blockEntity instanceof DisplayLinkBlockEntity link) {
            link.scanForTarget();
        }
        return EnumActionResult.SUCCESS;
    }
}
