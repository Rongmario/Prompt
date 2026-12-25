/*
 * Copyright (c) 2026 Claude Fable 5.2 / Opus 5.5/5.6, Rongmario
 * SPDX-License-Identifier: MIT
 */

package zone.rong.prompt.content.redstone.analogLever;

import java.util.Locale;
import java.util.Map;
import java.util.Random;
import net.minecraft.block.Block;
import net.minecraft.block.properties.PropertyDirection;
import net.minecraft.block.properties.PropertyEnum;
import net.minecraft.block.state.BlockStateContainer;
import net.minecraft.block.state.IBlockState;
import net.minecraft.entity.EntityLivingBase;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.init.SoundEvents;
import net.minecraft.tileentity.TileEntity;
import net.minecraft.util.EnumFacing;
import net.minecraft.util.EnumHand;
import net.minecraft.util.EnumParticleTypes;
import net.minecraft.util.IStringSerializable;
import net.minecraft.util.SoundCategory;
import net.minecraft.util.math.AxisAlignedBB;
import net.minecraft.util.math.BlockPos;
import net.minecraft.world.IBlockAccess;
import net.minecraft.world.World;
import zone.rong.prompt.backport.block.BaseBlock;
import zone.rong.prompt.backport.block.BlockProperties;
import zone.rong.prompt.backport.shape.Shapes;
import zone.rong.prompt.backport.shape.VoxelShape;
import zone.rong.prompt.content.contraptions.Contraption;

/**
 * A lever that holds any strength from 0 to 15. Clicking it winds the strength up and
 * sneak-clicking winds it down, and the output follows a tick and a half later.
 */
public class AnalogLeverBlock extends BaseBlock {

    public static final PropertyEnum<Face> FACE = PropertyEnum.create("face", Face.class);

    public static final PropertyDirection FACING =
        PropertyDirection.create("facing", EnumFacing.Plane.HORIZONTAL);

    private static final Map<EnumFacing, VoxelShape> WALL_SHAPES =
        Shapes.forHorizontal(Shapes.boxPixels(5, 4, 0, 11, 12, 6));

    private static final Map<EnumFacing, VoxelShape> FLOOR_SHAPES =
        Shapes.forHorizontal(Shapes.boxPixels(5, 0, 4, 11, 6, 12));

    private static final Map<EnumFacing, VoxelShape> CEILING_SHAPES =
        Shapes.forHorizontal(Shapes.boxPixels(5, 10, 4, 11, 16, 12));

    public AnalogLeverBlock(BlockProperties properties) {
        super(properties);
        this.setDefaultState(this.blockState.getBaseState()
            .withProperty(FACE, Face.WALL)
            .withProperty(FACING, EnumFacing.NORTH));
    }

    @Override
    protected BlockStateContainer createBlockState() {
        return new BlockStateContainer(this, FACE, FACING);
    }

    @Override
    public IBlockState getStateFromMeta(int meta) {
        return this.getDefaultState()
            .withProperty(FACING, EnumFacing.byHorizontalIndex(meta & 3))
            .withProperty(FACE, Face.values()[(meta >> 2) % 3]);
    }

    @Override
    public int getMetaFromState(IBlockState state) {
        return state.getValue(FACING).getHorizontalIndex()
            | state.getValue(FACE).ordinal() << 2;
    }

    @Override
    public boolean hasTileEntity(IBlockState state) {
        return true;
    }

    @Override
    public TileEntity createTileEntity(World world, IBlockState state) {
        return new AnalogLeverBlockEntity();
    }

    @Override
    public IBlockState getStateForPlacement(World world, BlockPos pos, EnumFacing facing,
                                            float hitX, float hitY, float hitZ, int meta,
                                            EntityLivingBase placer, EnumHand hand) {
        EnumFacing horizontal =
            placer == null ? EnumFacing.NORTH : placer.getHorizontalFacing().getOpposite();
        return switch (facing) {
            case UP -> this.getDefaultState().withProperty(FACE, Face.FLOOR)
                .withProperty(FACING, horizontal);
            case DOWN -> this.getDefaultState().withProperty(FACE, Face.CEILING)
                .withProperty(FACING, horizontal);
            default -> this.getDefaultState().withProperty(FACE, Face.WALL)
                .withProperty(FACING, facing);
        };
    }

    /** Which way the lever's own face points, so a signal leaves through the block behind it. */
    public static EnumFacing getConnectedDirection(IBlockState state) {
        return switch (state.getValue(FACE)) {
            case CEILING -> EnumFacing.DOWN;
            case FLOOR -> EnumFacing.UP;
            case WALL -> state.getValue(FACING);
        };
    }

    @Override
    public AxisAlignedBB getBoundingBox(IBlockState state, IBlockAccess world, BlockPos pos) {
        Map<EnumFacing, VoxelShape> shapes = switch (state.getValue(FACE)) {
            case FLOOR -> FLOOR_SHAPES;
            case CEILING -> CEILING_SHAPES;
            case WALL -> WALL_SHAPES;
        };
        return shapes.get(state.getValue(FACING)).bounds();
    }

    private static boolean canSurvive(World world, BlockPos pos, EnumFacing facing) {
        return world.isSideSolid(pos.offset(facing.getOpposite()), facing);
    }

    @Override
    public boolean canPlaceBlockOnSide(World world, BlockPos pos, EnumFacing side) {
        return super.canPlaceBlockOnSide(world, pos, side) && canSurvive(world, pos, side);
    }

    @Override
    public void neighborChanged(IBlockState state, World world, BlockPos pos, Block block,
                                BlockPos fromPos) {
        super.neighborChanged(state, world, pos, block, fromPos);
        EnumFacing facing = getConnectedDirection(state);
        if (!world.isRemote && fromPos.equals(pos.offset(facing.getOpposite()))
            && !canSurvive(world, pos, facing)) {
            this.dropBlockAsItem(world, pos, state, 0);
            world.setBlockToAir(pos);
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

    @Override
    public boolean onBlockActivated(World world, BlockPos pos, IBlockState state,
                                    EntityPlayer player, EnumHand hand, EnumFacing facing,
                                    float hitX, float hitY, float hitZ) {
        if (world.isRemote) {
            addParticles(state, world, pos);
            return true;
        }
        TileEntity blockEntity = world.getTileEntity(pos);
        if (!(blockEntity instanceof AnalogLeverBlockEntity lever)) {
            return false;
        }
        lever.changeState(player.isSneaking());
        world.playSound(null, pos, SoundEvents.BLOCK_LEVER_CLICK, SoundCategory.BLOCKS, 0.2F,
            0.25F + (lever.getState() + 5) / 15.0F * 0.5F);
        return true;
    }

    @Override
    public boolean canProvidePower(IBlockState state) {
        return true;
    }

    @Override
    public int getWeakPower(IBlockState state, IBlockAccess world, BlockPos pos, EnumFacing side) {
        TileEntity blockEntity = world.getTileEntity(pos);
        return blockEntity instanceof AnalogLeverBlockEntity lever ? lever.getState() : 0;
    }

    @Override
    public int getStrongPower(IBlockState state, IBlockAccess world, BlockPos pos,
                              EnumFacing side) {
        return getConnectedDirection(state) == side
            ? this.getWeakPower(state, world, pos, side) : 0;
    }

    @Override
    public void randomDisplayTick(IBlockState state, World world, BlockPos pos, Random random) {
        TileEntity blockEntity = world.getTileEntity(pos);
        if (blockEntity instanceof AnalogLeverBlockEntity lever && lever.getState() != 0
            && random.nextFloat() < 0.25F) {
            addParticles(state, world, pos);
        }
    }

    @Override
    public void breakBlock(World world, BlockPos pos, IBlockState state) {
        TileEntity blockEntity = world.getTileEntity(pos);
        boolean wasPowered = blockEntity instanceof AnalogLeverBlockEntity lever
            && lever.getState() != 0;
        super.breakBlock(world, pos, state);
        if (wasPowered && !Contraption.isLifting()) {
            updateNeighbours(state, world, pos);
        }
    }

    static void updateNeighbours(IBlockState state, World world, BlockPos pos) {
        world.notifyNeighborsOfStateChange(pos, state.getBlock(), false);
        world.notifyNeighborsOfStateChange(pos.offset(getConnectedDirection(state).getOpposite()),
            state.getBlock(), false);
    }

    private static void addParticles(IBlockState state, World world, BlockPos pos) {
        EnumFacing facing = state.getValue(FACING).getOpposite();
        EnumFacing connected = getConnectedDirection(state).getOpposite();
        world.spawnParticle(EnumParticleTypes.REDSTONE,
            pos.getX() + 0.5 + 0.1 * facing.getXOffset() + 0.2 * connected.getXOffset(),
            pos.getY() + 0.5 + 0.1 * facing.getYOffset() + 0.2 * connected.getYOffset(),
            pos.getZ() + 0.5 + 0.1 * facing.getZOffset() + 0.2 * connected.getZOffset(),
            0, 0, 0);
    }

    public enum Face implements IStringSerializable {
        FLOOR,
        WALL,
        CEILING;

        @Override
        public String getName() {
            return this.name().toLowerCase(Locale.ROOT);
        }
    }
}
