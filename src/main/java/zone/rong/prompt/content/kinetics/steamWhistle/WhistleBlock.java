/*
 * Copyright (c) 2026 Claude Fable 5.2 / Opus 5.5/5.6, Rongmario
 * SPDX-License-Identifier: MIT
 */

package zone.rong.prompt.content.kinetics.steamWhistle;

import net.minecraft.block.Block;
import net.minecraft.block.BlockHorizontal;
import net.minecraft.block.SoundType;
import net.minecraft.block.properties.PropertyBool;
import net.minecraft.block.properties.PropertyDirection;
import net.minecraft.block.properties.PropertyEnum;
import net.minecraft.block.state.BlockStateContainer;
import net.minecraft.block.state.IBlockState;
import net.minecraft.entity.Entity;
import net.minecraft.entity.EntityLivingBase;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.init.SoundEvents;
import net.minecraft.item.Item;
import net.minecraft.tileentity.TileEntity;
import net.minecraft.util.EnumActionResult;
import net.minecraft.util.EnumFacing;
import net.minecraft.util.EnumHand;
import net.minecraft.util.IStringSerializable;
import net.minecraft.util.SoundCategory;
import net.minecraft.util.math.AxisAlignedBB;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.RayTraceResult;
import net.minecraft.util.math.Vec3d;
import net.minecraft.world.IBlockAccess;
import net.minecraft.world.World;
import org.jspecify.annotations.Nullable;
import zone.rong.prompt.AllBlocks;
import zone.rong.prompt.backport.block.BaseBlock;
import zone.rong.prompt.backport.block.BlockProperties;
import zone.rong.prompt.backport.shape.Shapes;
import zone.rong.prompt.backport.shape.VoxelShape;
import zone.rong.prompt.content.equipment.wrench.IWrenchable;
import zone.rong.prompt.content.fluids.tank.FluidTankBlock;
import zone.rong.prompt.content.fluids.tank.FluidTankBlockEntity;

import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Random;

/**
 * A steam whistle on the side or top of a fluid tank. It sounds while powered and the boiler under
 * it has heat.
 */
public class WhistleBlock extends BaseBlock implements IWrenchable {

    public static final PropertyDirection FACING = BlockHorizontal.FACING;
    public static final PropertyBool WALL = PropertyBool.create("wall");
    public static final PropertyBool POWERED = PropertyBool.create("powered");
    public static final PropertyEnum<WhistleSize> SIZE = PropertyEnum.create("size", WhistleSize.class);

    private static final VoxelShape BASE = Shapes.or(Shapes.boxPixels(1, 0, 1, 15, 3, 15),
        Shapes.boxPixels(5, 0, 5, 11, 8, 11));

    private static final VoxelShape[] BODIES = {
        Shapes.boxPixels(4, 3, 4, 12, 16, 12),
        Shapes.boxPixels(3, 3, 3, 13, 16, 13),
        Shapes.boxPixels(2, 3, 2, 14, 16, 14) };

    private static final VoxelShape[] FLOOR_SHAPES = new VoxelShape[3];
    private static final Map<EnumFacing, VoxelShape>[] WALL_SHAPES = wallShapes();

    static {
        for (int i = 0; i < FLOOR_SHAPES.length; i++) {
            FLOOR_SHAPES[i] = Shapes.or(BODIES[i], BASE);
        }
    }

    @SuppressWarnings("unchecked")
    private static Map<EnumFacing, VoxelShape>[] wallShapes() {
        Map<EnumFacing, VoxelShape>[] shapes = new Map[3];
        VoxelShape back = Shapes.forDirectional(BASE).get(EnumFacing.NORTH);
        for (int i = 0; i < shapes.length; i++) {
            shapes[i] = Shapes.forHorizontal(Shapes.or(BODIES[i], back));
        }
        return shapes;
    }

    public WhistleBlock(BlockProperties properties) {
        super(properties);
        this.setDefaultState(this.blockState.getBaseState()
            .withProperty(FACING, EnumFacing.NORTH)
            .withProperty(WALL, false)
            .withProperty(POWERED, false)
            .withProperty(SIZE, WhistleSize.MEDIUM));
    }

    /** The side of the whistle that the tank is on. */
    public static EnumFacing getAttachedDirection(IBlockState state) {
        return state.getValue(WALL) ? state.getValue(FACING) : EnumFacing.DOWN;
    }

    @Override
    protected BlockStateContainer createBlockState() {
        return new BlockStateContainer(this, FACING, WALL, POWERED, SIZE);
    }

    @Override
    public IBlockState getStateFromMeta(int meta) {
        return this.getDefaultState()
            .withProperty(FACING, EnumFacing.byHorizontalIndex(meta & 3))
            .withProperty(WALL, (meta & 4) != 0)
            .withProperty(POWERED, (meta & 8) != 0);
    }

    @Override
    public int getMetaFromState(IBlockState state) {
        return state.getValue(FACING).getHorizontalIndex() | (state.getValue(WALL) ? 4 : 0)
            | (state.getValue(POWERED) ? 8 : 0);
    }

    /** The size does not fit in the metadata, so the block entity holds it. */
    @Override
    public IBlockState getActualState(IBlockState state, IBlockAccess world, BlockPos pos) {
        return world.getTileEntity(pos) instanceof WhistleBlockEntity whistle
            ? state.withProperty(SIZE, whistle.getSize()) : state;
    }

    @Override
    public boolean hasTileEntity(IBlockState state) {
        return true;
    }

    @Override
    public TileEntity createTileEntity(World world, IBlockState state) {
        return new WhistleBlockEntity();
    }

    @Override
    public IBlockState getStateForPlacement(World world, BlockPos pos, EnumFacing facing,
                                            float hitX, float hitY, float hitZ, int meta,
                                            EntityLivingBase placer, EnumHand hand) {
        boolean wall = facing.getAxis().isHorizontal();
        EnumFacing towards = wall ? facing.getOpposite()
            : placer == null ? EnumFacing.NORTH : placer.getHorizontalFacing();
        return this.getDefaultState()
            .withProperty(FACING, towards)
            .withProperty(WALL, wall)
            .withProperty(POWERED, world.isBlockPowered(pos));
    }

    @Override
    public boolean canPlaceBlockOnSide(World world, BlockPos pos, EnumFacing side) {
        return side != EnumFacing.DOWN && super.canPlaceBlockOnSide(world, pos, side)
            && isTank(world, pos.offset(side == EnumFacing.UP ? EnumFacing.DOWN : side.getOpposite()));
    }

    private static boolean isTank(World world, BlockPos pos) {
        return world.getBlockState(pos).getBlock() instanceof FluidTankBlock;
    }

    @Override
    public void onBlockAdded(World world, BlockPos pos, IBlockState state) {
        updateBoiler(world, pos, state);
        queuePitchUpdate(world, pos);
    }

    @Override
    public void breakBlock(World world, BlockPos pos, IBlockState state) {
        super.breakBlock(world, pos, state);
        updateBoiler(world, pos, state);
    }

    private static void updateBoiler(World world, BlockPos pos, IBlockState state) {
        if (!world.isRemote && world.getTileEntity(pos.offset(getAttachedDirection(state)))
            instanceof FluidTankBlockEntity tank) {
            tank.updateBoilerState();
        }
    }

    @Override
    public void neighborChanged(IBlockState state, World world, BlockPos pos, Block block, BlockPos fromPos) {
        if (world.isRemote) {
            return;
        }
        if (!isTank(world, pos.offset(getAttachedDirection(state)))) {
            this.dropBlockAsItem(world, pos, state, 0);
            world.setBlockToAir(pos);
            return;
        }
        super.neighborChanged(state, world, pos, block, fromPos);
        boolean powered = world.isBlockPowered(pos);
        if (powered != state.getValue(POWERED)) {
            world.setBlockState(pos, state.withProperty(POWERED, powered), 2);
        }
    }

    public static void queuePitchUpdate(World world, BlockPos pos) {
        if (!world.isRemote && world.getBlockState(pos).getBlock() instanceof WhistleBlock whistle) {
            world.scheduleUpdate(pos, whistle, 1);
        }
    }

    @Override
    public void updateTick(World world, BlockPos pos, IBlockState state, Random random) {
        if (world.getTileEntity(pos) instanceof WhistleBlockEntity whistle) {
            whistle.updatePitch();
        }
    }

    /** A wrench changes the size, and the extensions above follow. */
    @Override
    public EnumActionResult onWrenched(IBlockState state, World world, BlockPos pos, EnumFacing face,
                                       EntityPlayer player) {
        if (!world.isRemote && world.getTileEntity(pos) instanceof WhistleBlockEntity whistle) {
            whistle.cycleSize();
            IWrenchable.playRotateSound(world, pos);
        }
        return EnumActionResult.SUCCESS;
    }

    @Override
    public boolean onBlockActivated(World world, BlockPos pos, IBlockState state, EntityPlayer player,
                                    EnumHand hand, EnumFacing facing, float hitX, float hitY, float hitZ) {
        if (player.getHeldItem(hand).getItem() != Item.getItemFromBlock(this)) {
            return false;
        }
        if (!world.isRemote) {
            incrementSize(world, pos);
        }
        return true;
    }

    /** Grows the pipe on top by half a block, which lowers the note. */
    public static void incrementSize(World world, BlockPos pos) {
        IBlockState base = world.getBlockState(pos);
        if (!(base.getBlock() instanceof WhistleBlock)) {
            return;
        }
        WhistleSize size = base.getActualState(world, pos).getValue(SIZE);
        BlockPos current = pos.up();
        for (int i = 1; i <= 6 && !world.isOutsideBuildHeight(current); i++) {
            IBlockState state = world.getBlockState(current);
            if (state.getBlock() == AllBlocks.STEAM_WHISTLE_EXTENSION.get()) {
                if (state.getValue(WhistleExtensionBlock.SHAPE) == WhistleExtensionBlock.Shape.SINGLE) {
                    world.setBlockState(current,
                        state.withProperty(WhistleExtensionBlock.SHAPE, WhistleExtensionBlock.Shape.DOUBLE), 3);
                    queuePitchUpdate(world, pos);
                    playGrowSounds(world, current, i * 2);
                    return;
                }
                current = current.up();
                continue;
            }
            if (!state.getBlock().isReplaceable(world, current)) {
                return;
            }
            world.setBlockState(current, AllBlocks.STEAM_WHISTLE_EXTENSION.get().getDefaultState()
                .withProperty(SIZE, size), 3);
            playGrowSounds(world, current, i * 2 - 1);
            return;
        }
    }

    private static void playGrowSounds(World world, BlockPos pos, int semitones) {
        float volume = (SoundType.METAL.getVolume() + 1.0F) / 2.0F;
        float pitch = (float) Math.pow(2, -semitones / 12.0);
        world.playSound(null, pos, SoundEvents.BLOCK_NOTE_XYLOPHONE, SoundCategory.BLOCKS, volume / 4, pitch);
        world.playSound(null, pos, SoundType.METAL.getHitSound(), SoundCategory.BLOCKS, volume, pitch);
    }

    private VoxelShape shape(IBlockState state, IBlockAccess world, BlockPos pos) {
        IBlockState actual = state.getActualState(world, pos);
        int size = actual.getValue(SIZE).ordinal();
        return actual.getValue(WALL) ? WALL_SHAPES[size].get(actual.getValue(FACING)) : FLOOR_SHAPES[size];
    }

    @Override
    public AxisAlignedBB getBoundingBox(IBlockState state, IBlockAccess world, BlockPos pos) {
        return this.shape(state, world, pos).bounds();
    }

    @Override
    public void addCollisionBoxToList(IBlockState state, World world, BlockPos pos, AxisAlignedBB area,
                                      List<AxisAlignedBB> boxes, @Nullable Entity entity,
                                      boolean isActualState) {
        this.shape(state, world, pos).addBoxesTo(pos, area, boxes);
    }

    @Override
    public @Nullable RayTraceResult collisionRayTrace(IBlockState state, World world, BlockPos pos,
                                                      Vec3d start, Vec3d end) {
        return this.shape(state, world, pos).clip(start, end, pos);
    }

    @Override
    public boolean isFullCube(IBlockState state) {
        return false;
    }

    @Override
    public boolean isOpaqueCube(IBlockState state) {
        return false;
    }

    public enum WhistleSize implements IStringSerializable {
        SMALL, MEDIUM, LARGE;

        @Override
        public String getName() {
            return this.name().toLowerCase(Locale.ROOT);
        }
    }
}
