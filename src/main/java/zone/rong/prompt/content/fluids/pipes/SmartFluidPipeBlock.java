/*
 * Copyright (c) 2026 Claude Fable 5.2 / Opus 5.5/5.6, Rongmario
 * SPDX-License-Identifier: MIT
 */

package zone.rong.prompt.content.fluids.pipes;

import zone.rong.prompt.backport.block.Surroundings;
import java.util.List;
import java.util.Map;

import org.jspecify.annotations.Nullable;

import net.minecraft.block.properties.PropertyDirection;
import net.minecraft.block.properties.PropertyEnum;
import net.minecraft.block.state.BlockStateContainer;
import net.minecraft.block.state.IBlockState;
import net.minecraft.entity.Entity;
import net.minecraft.entity.EntityLivingBase;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.tileentity.TileEntity;
import net.minecraft.util.EnumFacing;
import net.minecraft.util.EnumHand;
import net.minecraft.util.math.AxisAlignedBB;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.RayTraceResult;
import net.minecraft.util.math.Vec3d;
import net.minecraft.world.IBlockAccess;
import net.minecraft.world.World;

import zone.rong.prompt.backport.block.BaseBlock;
import zone.rong.prompt.backport.block.BlockProperties;
import zone.rong.prompt.backport.shape.Shapes;
import zone.rong.prompt.backport.shape.VoxelShape;
import zone.rong.prompt.content.kinetics.base.HorizontalKineticBlock;
import zone.rong.prompt.content.redstone.analogLever.AnalogLeverBlock;
import zone.rong.prompt.content.redstone.analogLever.AnalogLeverBlock.Face;
import zone.rong.prompt.content.equipment.wrench.IWrenchable;

/**
 * A filtered length of pipe on a floor, wall or ceiling mount. It runs upright on a wall and along
 * its facing otherwise.
 */
public class SmartFluidPipeBlock extends BaseBlock implements IWrenchable {

    public static final PropertyEnum<Face> FACE = AnalogLeverBlock.FACE;
    public static final PropertyDirection FACING = HorizontalKineticBlock.HORIZONTAL_FACING;

    private static final Map<EnumFacing, VoxelShape> FLOOR_SHAPES = Shapes.forHorizontal(Shapes.or(
        Shapes.boxPixels(4, 4, 0, 12, 12, 16), Shapes.boxPixels(3, 3, 3, 13, 13, 13),
        Shapes.boxPixels(5, 13, 3, 11, 14, 11), Shapes.boxPixels(5, 14, 4, 11, 15, 10),
        Shapes.boxPixels(5, 15, 5, 11, 16, 9), Shapes.boxPixels(5, 16, 6, 11, 17, 8)));
    private static final Map<EnumFacing, VoxelShape> WALL_SHAPES = Shapes.forHorizontal(Shapes.or(
        Shapes.boxPixels(4, 0, 4, 12, 16, 12), Shapes.boxPixels(3, 3, 3, 13, 13, 13),
        Shapes.boxPixels(5, 5, 13, 11, 13, 14), Shapes.boxPixels(5, 6, 14, 11, 12, 15),
        Shapes.boxPixels(5, 7, 15, 11, 11, 16), Shapes.boxPixels(5, 8, 16, 11, 10, 17)));
    private static final Map<EnumFacing, VoxelShape> CEILING_SHAPES = Shapes.forHorizontal(Shapes.or(
        Shapes.boxPixels(4, 4, 0, 12, 12, 16), Shapes.boxPixels(3, 3, 3, 13, 13, 13),
        Shapes.boxPixels(5, 2, 3, 11, 3, 11), Shapes.boxPixels(5, 1, 4, 11, 2, 10),
        Shapes.boxPixels(5, 0, 5, 11, 1, 9), Shapes.boxPixels(5, -1, 6, 11, 0, 8)));

    public SmartFluidPipeBlock(BlockProperties properties) {
        super(properties);
        this.setDefaultState(this.blockState.getBaseState()
            .withProperty(FACE, Face.FLOOR)
            .withProperty(FACING, EnumFacing.NORTH));
    }

    public static EnumFacing.Axis getPipeAxis(IBlockState state) {
        return state.getValue(FACE) == Face.WALL ? EnumFacing.Axis.Y : state.getValue(FACING).getAxis();
    }

    @Override
    protected BlockStateContainer createBlockState() {
        return Surroundings.container(this, FACE, FACING);
    }

    @Override
    public IBlockState getStateFromMeta(int meta) {
        return this.getDefaultState()
            .withProperty(FACING, EnumFacing.byHorizontalIndex(meta & 3))
            .withProperty(FACE, Face.values()[(meta >> 2) % 3]);
    }

    @Override
    public int getMetaFromState(IBlockState state) {
        return state.getValue(FACING).getHorizontalIndex() | state.getValue(FACE).ordinal() << 2;
    }

    @Override
    public boolean hasTileEntity(IBlockState state) {
        return true;
    }

    @Override
    public TileEntity createTileEntity(World world, IBlockState state) {
        return new SmartFluidPipeBlockEntity();
    }

    /** Mounted on the clicked face, then turned to line up with what there is to join. */
    @Override
    public IBlockState getStateForPlacement(World world, BlockPos pos, EnumFacing facing,
                                            float hitX, float hitY, float hitZ, int meta,
                                            EntityLivingBase placer, EnumHand hand) {
        Face face = facing == EnumFacing.UP ? Face.FLOOR
            : facing == EnumFacing.DOWN ? Face.CEILING : Face.WALL;
        EnumFacing horizontal = face == Face.WALL ? facing : placer.getHorizontalFacing();

        EnumFacing.Axis preferred = null;
        for (EnumFacing side : EnumFacing.VALUES) {
            if (!FluidPipeBlock.canConnectTo(world, pos, side)) {
                continue;
            }
            if (preferred != null && preferred != side.getAxis()) {
                preferred = null;
                break;
            }
            preferred = side.getAxis();
        }
        if (preferred == EnumFacing.Axis.Y) {
            face = Face.WALL;
            horizontal = horizontal.getOpposite();
        } else if (preferred != null) {
            face = face == Face.WALL ? Face.FLOOR : face;
            Vec3d look = placer.getLookVec();
            double along = preferred == EnumFacing.Axis.X ? look.x : look.z;
            horizontal = EnumFacing.getFacingFromAxis(along > 0
                ? EnumFacing.AxisDirection.NEGATIVE : EnumFacing.AxisDirection.POSITIVE, preferred);
        }
        return this.getDefaultState().withProperty(FACE, face).withProperty(FACING, horizontal);
    }

    private static VoxelShape shape(IBlockState state) {
        return (switch (state.getValue(FACE)) {
            case FLOOR -> FLOOR_SHAPES;
            case WALL -> WALL_SHAPES;
            case CEILING -> CEILING_SHAPES;
        }).get(state.getValue(FACING));
    }

    @Override
    public AxisAlignedBB getBoundingBox(IBlockState state, IBlockAccess world, BlockPos pos) {
        return shape(state).bounds();
    }

    @Override
    public void addCollisionBoxToList(IBlockState state, World world, BlockPos pos, AxisAlignedBB area,
                                      List<AxisAlignedBB> boxes, @Nullable Entity entity,
                                      boolean actualState) {
        shape(state).addBoxesTo(pos, area, boxes);
    }

    @Override
    public @Nullable RayTraceResult collisionRayTrace(IBlockState state, World world, BlockPos pos,
                                                      Vec3d from, Vec3d to) {
        return shape(state).clip(from, to, pos);
    }

    /** Clicking it with an item sets what the pipe will pass. */
    @Override
    public boolean onBlockActivated(World world, BlockPos pos, IBlockState state,
                                    EntityPlayer player, EnumHand hand, EnumFacing facing,
                                    float hitX, float hitY, float hitZ) {
        TileEntity blockEntity = world.getTileEntity(pos);
        return blockEntity instanceof SmartFluidPipeBlockEntity pipe
            && pipe.getFiltering().handleInteraction(player, hand);
    }
}
