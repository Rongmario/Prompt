/*
 * Copyright (c) 2026 Rongmario
 * SPDX-License-Identifier: LGPL-3.0-only
 */

package zone.rong.prompt.content.equipment.bell;

import javax.annotation.Nullable;
import net.minecraft.block.BlockHorizontal;
import net.minecraft.block.properties.PropertyDirection;
import net.minecraft.block.properties.PropertyEnum;
import net.minecraft.block.state.BlockFaceShape;
import net.minecraft.block.state.BlockStateContainer;
import net.minecraft.block.state.IBlockState;
import net.minecraft.entity.EntityLivingBase;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.util.EnumFacing;
import net.minecraft.util.EnumHand;
import net.minecraft.util.IStringSerializable;
import net.minecraft.util.math.AxisAlignedBB;
import net.minecraft.util.math.BlockPos;
import net.minecraft.world.IBlockAccess;
import net.minecraft.world.World;
import zone.rong.prompt.backport.block.BaseBlock;
import zone.rong.prompt.backport.block.BlockProperties;

/**
 * 1.12.2 has no bell of its own, so the mounting and the swing live here rather than in vanilla.
 */
public abstract class AbstractBellBlock extends BaseBlock {

    public static final PropertyEnum<Attachment> ATTACHMENT =
        PropertyEnum.create("attachment", Attachment.class);

    public static final PropertyDirection FACING = BlockHorizontal.FACING;

    private static final AxisAlignedBB SHAPE =
        new AxisAlignedBB(0.0D, 0.25D, 0.0D, 1.0D, 1.0D, 1.0D);

    protected AbstractBellBlock(BlockProperties properties) {
        super(properties);
        this.setDefaultState(this.blockState.getBaseState()
            .withProperty(ATTACHMENT, Attachment.FLOOR)
            .withProperty(FACING, EnumFacing.NORTH));
    }

    @Override
    protected BlockStateContainer createBlockState() {
        return new BlockStateContainer(this, ATTACHMENT, FACING);
    }

    @Override
    public IBlockState getStateFromMeta(int meta) {
        return this.getDefaultState()
            .withProperty(FACING, EnumFacing.byHorizontalIndex(meta & 3))
            .withProperty(ATTACHMENT, Attachment.values()[(meta >> 2) & 3]);
    }

    @Override
    public int getMetaFromState(IBlockState state) {
        return state.getValue(FACING).getHorizontalIndex()
            | state.getValue(ATTACHMENT).ordinal() << 2;
    }

    @Override
    public IBlockState getStateForPlacement(World world, BlockPos pos, EnumFacing facing,
                                            float hitX, float hitY, float hitZ, int meta,
                                            EntityLivingBase placer, EnumHand hand) {
        Attachment attachment = switch (facing) {
            case UP -> Attachment.FLOOR;
            case DOWN -> Attachment.CEILING;
            default -> canHangFrom(world, pos, facing)
                ? Attachment.DOUBLE_WALL : Attachment.SINGLE_WALL;
        };
        EnumFacing horizontal = facing.getAxis().isHorizontal()
            ? facing : placer.getHorizontalFacing();
        return this.getDefaultState()
            .withProperty(ATTACHMENT, attachment)
            .withProperty(FACING, horizontal);
    }

    @Override
    public AxisAlignedBB getBoundingBox(IBlockState state, IBlockAccess world, BlockPos pos) {
        return SHAPE;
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
    public boolean onBlockActivated(World world, BlockPos pos, IBlockState state,
                                    EntityPlayer player, EnumHand hand, EnumFacing facing,
                                    float hitX, float hitY, float hitZ) {
        if (!(world.getTileEntity(pos) instanceof AbstractBellBlockEntity bell)) {
            return false;
        }
        return isProperHit(state, facing, hitY) && bell.ring(world, pos, facing);
    }

    /** The clapper only swings one way, and the bar it hangs from does not ring. */
    private static boolean isProperHit(IBlockState state, EnumFacing side, float hitY) {
        if (side.getAxis() == EnumFacing.Axis.Y || hitY > 0.8124F) {
            return false;
        }
        boolean alongFacing = side.getAxis() == state.getValue(FACING).getAxis();
        return switch (state.getValue(ATTACHMENT)) {
            case FLOOR -> alongFacing;
            case SINGLE_WALL, DOUBLE_WALL -> !alongFacing;
            case CEILING -> true;
        };
    }

    @Override
    public boolean canPlaceBlockOnSide(World world, BlockPos pos, EnumFacing side) {
        return super.canPlaceBlockOnSide(world, pos, side)
            && canHangFrom(world, pos, side.getOpposite());
    }

    private static boolean canHangFrom(World world, BlockPos pos, EnumFacing direction) {
        BlockPos support = pos.offset(direction);
        BlockFaceShape shape = world.getBlockState(support)
            .getBlockFaceShape(world, support, direction.getOpposite());
        return direction.getAxis() == EnumFacing.Axis.Y
            ? shape != BlockFaceShape.UNDEFINED : shape == BlockFaceShape.SOLID;
    }

    /** The state left once a neighbour has changed, or null when nothing holds the bell up. */
    @Nullable
    private static IBlockState supported(World world, BlockPos pos, IBlockState state) {
        EnumFacing facing = state.getValue(FACING);
        return switch (state.getValue(ATTACHMENT)) {
            case FLOOR -> canHangFrom(world, pos, EnumFacing.DOWN) ? state : null;
            case CEILING -> canHangFrom(world, pos, EnumFacing.UP) ? state : null;
            case SINGLE_WALL -> canHangFrom(world, pos, facing.getOpposite()) ? state : null;
            case DOUBLE_WALL -> {
                boolean behind = canHangFrom(world, pos, facing.getOpposite());
                boolean ahead = canHangFrom(world, pos, facing);
                IBlockState single = state.withProperty(ATTACHMENT, Attachment.SINGLE_WALL);
                yield behind && ahead ? state : behind ? single
                    : ahead ? single.withProperty(FACING, facing.getOpposite()) : null;
            }
        };
    }

    @Override
    public void neighborChanged(IBlockState state, World world, BlockPos pos,
                                net.minecraft.block.Block block, BlockPos from) {
        if (world.isRemote) {
            return;
        }
        IBlockState supported = supported(world, pos, state);
        if (supported == null) {
            this.dropBlockAsItem(world, pos, state, 0);
            world.setBlockToAir(pos);
            return;
        }
        if (supported != state) {
            world.setBlockState(pos, supported, 3);
        }
        if (world.getTileEntity(pos) instanceof AbstractBellBlockEntity bell
            && bell.setPowered(world.isBlockPowered(pos))) {
            bell.ring(world, pos, state.getValue(FACING));
        }
    }

    /** Where the bell hangs, which is what picks its model. */
    public enum Attachment implements IStringSerializable {

        FLOOR, CEILING, SINGLE_WALL, DOUBLE_WALL;

        @Override
        public String getName() {
            return this.name().toLowerCase(java.util.Locale.ROOT);
        }
    }
}
