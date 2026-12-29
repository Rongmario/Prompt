/*
 * Copyright (c) 2026 Claude Fable 5.2 / Opus 5.5/5.6, Rongmario
 * SPDX-License-Identifier: MIT
 */

package zone.rong.prompt.content.decoration.girder;

import java.util.List;

import net.minecraft.block.Block;
import net.minecraft.block.BlockWall;
import net.minecraft.block.properties.PropertyBool;
import net.minecraft.block.properties.PropertyEnum;
import net.minecraft.block.state.BlockFaceShape;
import net.minecraft.block.state.BlockStateContainer;
import net.minecraft.block.state.IBlockState;
import net.minecraft.entity.Entity;
import net.minecraft.entity.EntityLivingBase;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.util.EnumActionResult;
import net.minecraft.util.EnumFacing;
import net.minecraft.util.EnumHand;
import net.minecraft.util.math.AxisAlignedBB;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.RayTraceResult;
import net.minecraft.util.math.Vec3d;
import net.minecraft.world.IBlockAccess;
import net.minecraft.world.World;
import zone.rong.prompt.AllBlocks;
import zone.rong.prompt.AllSoundEvents;
import zone.rong.prompt.backport.block.BaseBlock;
import zone.rong.prompt.backport.block.BlockProperties;
import zone.rong.prompt.backport.block.Surroundings;
import zone.rong.prompt.backport.shape.Shapes;
import zone.rong.prompt.backport.shape.VoxelShape;
import zone.rong.prompt.content.decoration.placard.PlacardBlock;
import zone.rong.prompt.content.equipment.wrench.IWrenchable;
import zone.rong.prompt.content.kinetics.base.KineticBlockEntity;
import zone.rong.prompt.content.redstone.nixieTube.NixieTubeBlock;
import zone.rong.prompt.content.trains.display.FlapDisplayBlock;
import zone.rong.prompt.content.trains.track.TrackBlock;
import zone.rong.prompt.content.trains.track.TrackShape;
import zone.rong.prompt.foundation.blockEntity.behaviour.BlockEntityBehaviour;

/**
 * A metal girder. It runs along the axis it was set on, joins whatever runs into it from the side and
 * braces itself to what stands above or below.
 *
 * <p>The metadata keeps the axis and the two braces. Which ways it runs is read off the neighbours.
 */
public class GirderBlock extends BaseBlock implements IWrenchable {

    public static final PropertyBool X = PropertyBool.create("x");
    public static final PropertyBool Z = PropertyBool.create("z");
    public static final PropertyBool TOP = PropertyBool.create("top");
    public static final PropertyBool BOTTOM = PropertyBool.create("bottom");
    public static final PropertyEnum<EnumFacing.Axis> AXIS = PropertyEnum.create("axis", EnumFacing.Axis.class);

    /** The order in the metadata, where zero is the pole an old save holds. */
    private static final EnumFacing.Axis[] AXES = { EnumFacing.Axis.Y, EnumFacing.Axis.X, EnumFacing.Axis.Z };

    /** How far a run is walked for what turns a girder into a beam. */
    private static final int RUN_LIMIT = 32;

    private static final VoxelShape POLE = Shapes.boxPixels(4, 0, 4, 12, 16, 12);
    private static final VoxelShape BEAM_X = Shapes.boxPixels(0, 2, 4, 16, 14, 12);
    private static final VoxelShape BEAM_Z = Shapes.boxPixels(4, 2, 0, 12, 14, 16);
    private static final VoxelShape CROSS = Shapes.or(Shapes.boxPixels(3, 0, 3, 13, 16, 13), BEAM_X, BEAM_Z);

    public GirderBlock(BlockProperties properties) {
        super(properties);
        this.setDefaultState(this.blockState.getBaseState()
            .withProperty(X, false).withProperty(Z, false)
            .withProperty(TOP, false).withProperty(BOTTOM, false)
            .withProperty(AXIS, EnumFacing.Axis.Y));
    }

    @Override
    protected BlockStateContainer createBlockState() {
        return Surroundings.container(this, X, Z, TOP, BOTTOM, AXIS);
    }

    @Override
    public IBlockState getStateFromMeta(int meta) {
        return this.getDefaultState()
            .withProperty(AXIS, AXES[Math.min(meta & 3, 2)])
            .withProperty(TOP, (meta & 4) != 0)
            .withProperty(BOTTOM, (meta & 8) != 0);
    }

    @Override
    public int getMetaFromState(IBlockState state) {
        int axis = switch (state.getValue(AXIS)) {
            case Y -> 0;
            case X -> 1;
            case Z -> 2;
        };
        return axis | (state.getValue(TOP) ? 4 : 0) | (state.getValue(BOTTOM) ? 8 : 0);
    }

    @Override
    public IBlockState getActualState(IBlockState state, IBlockAccess world, BlockPos pos) {
        return state
            .withProperty(X, runs(state, world, pos, EnumFacing.Axis.X))
            .withProperty(Z, runs(state, world, pos, EnumFacing.Axis.Z));
    }

    private static boolean runs(IBlockState state, IBlockAccess world, BlockPos pos, EnumFacing.Axis axis) {
        if (state.getValue(AXIS) == axis) {
            return true;
        }
        for (EnumFacing side : EnumFacing.VALUES) {
            if (side.getAxis() != axis) {
                continue;
            }
            BlockPos current = pos;
            for (int step = 0; step < RUN_LIMIT; step++) {
                if (joins(world, current, side)) {
                    return true;
                }
                current = current.offset(side);
                if (!(world.getBlockState(current).getBlock() instanceof GirderBlock)) {
                    break;
                }
            }
        }
        return false;
    }

    /** Whether what lies on one side of a girder turns it that way. */
    private static boolean joins(IBlockAccess world, BlockPos pos, EnumFacing side) {
        BlockPos beside = pos.offset(side);
        IBlockState neighbour = world.getBlockState(beside);
        Block block = neighbour.getBlock();
        if (block instanceof GirderBlock) {
            return neighbour.getValue(AXIS) == side.getAxis();
        }
        if (block instanceof GirderEncasedShaftBlock) {
            return neighbour.getValue(GirderEncasedShaftBlock.AXIS) != side.getAxis();
        }
        if (block instanceof NixieTubeBlock && neighbour.getValue(NixieTubeBlock.FACING) == side) {
            return true;
        }
        if (block instanceof PlacardBlock && PlacardBlock.getConnectedDirection(neighbour) == side) {
            return true;
        }
        if (facesBracket(world, beside, side)) {
            return true;
        }
        // A track running the same way above and beside the girder rests on it.
        for (EnumFacing aside : EnumFacing.HORIZONTALS) {
            if (aside.getAxis() == side.getAxis()) {
                continue;
            }
            IBlockState above = world.getBlockState(pos.up().offset(aside));
            if (above.getBlock() instanceof TrackBlock && above.getValue(TrackBlock.SHAPE)
                == (side.getAxis() == EnumFacing.Axis.X ? TrackShape.XO : TrackShape.ZO)) {
                return true;
            }
        }
        return false;
    }

    /** Whether what stands above or below gives a girder something to brace against. */
    private static boolean braces(IBlockState state, IBlockAccess world, BlockPos pos, EnumFacing side) {
        if (state.getValue(AXIS) == EnumFacing.Axis.Y) {
            return true;
        }
        BlockPos beside = pos.offset(side);
        IBlockState neighbour = world.getBlockState(beside);
        Block block = neighbour.getBlock();
        return block instanceof GirderBlock || block instanceof GirderEncasedShaftBlock
            || block instanceof FlapDisplayBlock
            || block instanceof BlockWall && neighbour.getActualState(world, beside).getValue(BlockWall.UP)
            || block instanceof PlacardBlock && PlacardBlock.getConnectedDirection(neighbour) == side
            || facesBracket(world, beside, side)
            || neighbour.getBlockFaceShape(world, beside, side.getOpposite()) == BlockFaceShape.CENTER_SMALL;
    }

    /** A shaft, cogwheel or pipe whose bracket stands on the girder's side of it. */
    private static boolean facesBracket(IBlockAccess world, BlockPos beside, EnumFacing side) {
        BracketedBlockEntityBehaviour held =
            BlockEntityBehaviour.get(world, beside, BracketedBlockEntityBehaviour.TYPE);
        return held != null && held.getBracket() != null
            && held.getBracket().getValue(BracketBlock.FACING) == side;
    }

    /** A girder as it is set down, braced to whatever is already there. */
    public IBlockState placed(IBlockAccess world, BlockPos pos, EnumFacing.Axis axis) {
        IBlockState state = this.getDefaultState().withProperty(AXIS, axis);
        return state
            .withProperty(TOP, braces(state, world, pos, EnumFacing.UP))
            .withProperty(BOTTOM, braces(state, world, pos, EnumFacing.DOWN));
    }

    @Override
    public IBlockState getStateForPlacement(World world, BlockPos pos, EnumFacing facing, float hitX,
                                            float hitY, float hitZ, int meta, EntityLivingBase placer,
                                            EnumHand hand) {
        return this.placed(world, pos, facing.getAxis());
    }

    @Override
    public void neighborChanged(IBlockState state, World world, BlockPos pos, Block block, BlockPos fromPos) {
        if (world.isRemote || fromPos.getX() != pos.getX() || fromPos.getZ() != pos.getZ()) {
            return;
        }
        EnumFacing side = fromPos.getY() > pos.getY() ? EnumFacing.UP : EnumFacing.DOWN;
        PropertyBool brace = side == EnumFacing.UP ? TOP : BOTTOM;
        IBlockState updated = state;
        if (braces(state, world, pos, side)) {
            updated = state.withProperty(brace, true);
        } else if (world.isAirBlock(fromPos)) {
            updated = state.withProperty(brace, false);
        }
        if (updated != state) {
            world.setBlockState(pos, updated, 2);
        }
    }

    /** A shaft in hand runs one through the girder, across the way it lies. */
    @Override
    public boolean onBlockActivated(World world, BlockPos pos, IBlockState state, EntityPlayer player,
                                    EnumHand hand, EnumFacing facing, float hitX, float hitY, float hitZ) {
        if (Block.getBlockFromItem(player.getHeldItem(hand).getItem()) != AllBlocks.SHAFT.get()) {
            return false;
        }
        if (world.isRemote) {
            return true;
        }
        IBlockState actual = state.getActualState(world, pos);
        KineticBlockEntity.switchToBlockState(world, pos, AllBlocks.METAL_GIRDER_ENCASED_SHAFT.getDefaultState()
            .withProperty(GirderEncasedShaftBlock.AXIS, actual.getValue(X) || facing.getAxis() == EnumFacing.Axis.Z
                ? EnumFacing.Axis.Z : EnumFacing.Axis.X)
            .withProperty(GirderEncasedShaftBlock.TOP, state.getValue(TOP))
            .withProperty(GirderEncasedShaftBlock.BOTTOM, state.getValue(BOTTOM)));
        AllSoundEvents.WRENCH_ROTATE.playOnServer(world, pos, 0.5F, 1.25F);
        if (!player.isCreative()) {
            player.getHeldItem(hand).shrink(1);
        }
        return true;
    }

    /** The wrench adds or takes the brace on the side of a beam that was clicked near. */
    @Override
    public EnumActionResult onWrenched(IBlockState state, World world, BlockPos pos,
                                                          EnumFacing face, EntityPlayer player) {
        IBlockState actual = state.getActualState(world, pos);
        if (!actual.getValue(X) && !actual.getValue(Z)) {
            return EnumActionResult.PASS;
        }
        RayTraceResult ray = player.rayTrace(player.getEntityAttribute(EntityPlayer.REACH_DISTANCE)
            .getAttributeValue(), 1.0F);
        boolean top = ray != null && ray.getBlockPos().equals(pos) ? ray.hitVec.y - pos.getY() > 0.5
            : face == EnumFacing.UP;
        if (!world.isRemote) {
            world.setBlockState(pos, state.cycleProperty(top ? TOP : BOTTOM), 2);
            IWrenchable.playRotateSound(world, pos);
        }
        return EnumActionResult.SUCCESS;
    }

    public VoxelShape shapeFor(IBlockState actual) {
        boolean x = actual.getValue(X);
        boolean z = actual.getValue(Z);
        return x ? z ? CROSS : BEAM_X : z ? BEAM_Z : POLE;
    }

    @Override
    public void addCollisionBoxToList(IBlockState state, World world, BlockPos pos, AxisAlignedBB area,
                                      List<AxisAlignedBB> boxes, Entity entity, boolean isActualState) {
        this.shapeFor(isActualState ? state : state.getActualState(world, pos)).addBoxesTo(pos, area, boxes);
    }

    @Override
    public RayTraceResult collisionRayTrace(IBlockState state, World world, BlockPos pos, Vec3d start,
                                            Vec3d end) {
        return this.shapeFor(state.getActualState(world, pos)).clip(start, end, pos);
    }

    @Override
    public AxisAlignedBB getBoundingBox(IBlockState state, IBlockAccess world, BlockPos pos) {
        return this.shapeFor(state.getActualState(world, pos)).bounds();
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
    public boolean shouldSideBeRendered(IBlockState state, IBlockAccess world, BlockPos pos,
                                        EnumFacing side) {
        return true;
    }
}
