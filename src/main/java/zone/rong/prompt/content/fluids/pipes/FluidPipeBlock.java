/*
 * Copyright (c) 2026 Claude Fable 5.2 / Opus 5.5/5.6, Rongmario
 * SPDX-License-Identifier: MIT
 */

package zone.rong.prompt.content.fluids.pipes;

import zone.rong.prompt.content.decoration.girder.BracketedBlockEntityBehaviour;
import zone.rong.prompt.backport.block.Surroundings;
import zone.rong.prompt.foundation.blockEntity.behaviour.BlockEntityBehaviour;
import zone.rong.prompt.foundation.advancement.AllAdvancements;
import net.minecraft.block.SoundType;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.util.EnumActionResult;
import net.minecraft.util.EnumHand;
import net.minecraft.util.SoundCategory;
import zone.rong.prompt.AllBlocks;
import zone.rong.prompt.content.equipment.wrench.IWrenchable;
import zone.rong.prompt.content.fluids.PipeConnection;
import net.minecraft.init.Blocks;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import org.jspecify.annotations.Nullable;
import net.minecraft.block.Block;
import net.minecraft.entity.Entity;
import net.minecraft.entity.EntityLivingBase;
import net.minecraft.item.ItemStack;
import net.minecraft.tileentity.TileEntity;
import net.minecraft.util.math.RayTraceResult;
import net.minecraft.util.math.Vec3d;
import net.minecraft.world.World;
import zone.rong.prompt.backport.shape.Shapes;
import zone.rong.prompt.backport.shape.VoxelShape;
import zone.rong.prompt.content.fluids.FluidPropagator;
import zone.rong.prompt.content.fluids.FluidTransportBehaviour;
import net.minecraft.block.properties.PropertyBool;
import net.minecraft.block.state.BlockStateContainer;
import net.minecraft.block.state.IBlockState;
import net.minecraft.util.EnumFacing;
import net.minecraft.util.math.AxisAlignedBB;
import net.minecraft.util.math.BlockPos;
import net.minecraft.world.IBlockAccess;
import zone.rong.prompt.backport.block.BaseBlock;
import zone.rong.prompt.backport.block.BlockProperties;

/**
 * A fluid pipe. It carries no fluid of its own, it is the pumps on it that move fluid between the
 * tanks at its ends.
 *
 * <p>Create simulates a pressure wave through every pipe segment, each with its own flow and a
 * rendered column of fluid, and lets a wrench block a connection. Prompt treats a run of pipe as a
 * graph a pump walks, so the pipe keeps no state and a connection is made wherever something can
 * take fluid. Six connection flags will not fit in metadata either, so they are computed from the
 * world the way vanilla's panes and fences are.
 */
public class FluidPipeBlock extends BaseBlock implements IWrenchable {

    public static final PropertyBool NORTH = PropertyBool.create("north");
    public static final PropertyBool SOUTH = PropertyBool.create("south");
    public static final PropertyBool EAST = PropertyBool.create("east");
    public static final PropertyBool WEST = PropertyBool.create("west");
    public static final PropertyBool UP = PropertyBool.create("up");
    public static final PropertyBool DOWN = PropertyBool.create("down");

    private static final VoxelShape CORE = Shapes.boxPixels(4, 4, 4, 12, 12, 12);
    private static final Map<EnumFacing, VoxelShape> ARMS =
        Shapes.forDirectional(Shapes.boxPixels(4, 12, 4, 12, 16, 12));
    private static final VoxelShape[] SHAPES = new VoxelShape[64];

    public FluidPipeBlock(BlockProperties properties) {
        super(properties);
        this.setDefaultState(this.blockState.getBaseState()
            .withProperty(NORTH, false).withProperty(SOUTH, false)
            .withProperty(EAST, false).withProperty(WEST, false)
            .withProperty(UP, false).withProperty(DOWN, false));
    }

    public static PropertyBool propertyOf(EnumFacing side) {
        switch (side) {
            case NORTH: return NORTH;
            case SOUTH: return SOUTH;
            case EAST: return EAST;
            case WEST: return WEST;
            case UP: return UP;
            default: return DOWN;
        }
    }

    @Override
    protected BlockStateContainer createBlockState() {
        return Surroundings.container(this, NORTH, SOUTH, EAST, WEST, UP, DOWN);
    }

    @Override
    public IBlockState getStateFromMeta(int meta) {
        return this.getDefaultState();
    }

    @Override
    public int getMetaFromState(IBlockState state) {
        return 0;
    }

    @Override
    public boolean hasTileEntity(IBlockState state) {
        return true;
    }

    @Override
    public TileEntity createTileEntity(World world, IBlockState state) {
        return new FluidPipeBlockEntity();
    }

    @Override
    public void onBlockAdded(World world, BlockPos pos, IBlockState state) {
        updateOpenSides(world, pos, null, null);
    }

    /** A pipe with nothing to join lies along the placer's view. */
    @Override
    public void onBlockPlacedBy(World world, BlockPos pos, IBlockState state, EntityLivingBase placer,
                                ItemStack stack) {
        if (!world.isRemote && world.getTileEntity(pos) instanceof FluidPipeBlockEntity pipe) {
            Vec3d look = placer.getLookVec();
            EnumFacing looking =
                EnumFacing.getFacingFromVector((float) look.x, (float) look.y, (float) look.z);
            pipe.setOpenSides(computeOpenSides(world, pos, 0, looking, null));
        }
    }

    @Override
    public void neighborChanged(IBlockState state, World world, BlockPos pos, Block block, BlockPos fromPos) {
        EnumFacing side = EnumFacing.getFacingFromVector(fromPos.getX() - pos.getX(),
            fromPos.getY() - pos.getY(), fromPos.getZ() - pos.getZ());
        updateOpenSides(world, pos, side.getOpposite(), side);
        super.neighborChanged(state, world, pos, block, fromPos);
    }

    /** Copper casing closes a pipe in, joins and all, without being used up. */
    @Override
    public boolean onBlockActivated(World world, BlockPos pos, IBlockState state, EntityPlayer player,
                                    EnumHand hand, EnumFacing facing, float hitX, float hitY,
                                    float hitZ) {
        if (Block.getBlockFromItem(player.getHeldItem(hand).getItem()) != AllBlocks.COPPER_CASING.get()) {
            return false;
        }
        if (!world.isRemote) {
            encase(world, pos);
        }
        return true;
    }

    public static void encase(World world, BlockPos pos) {
        int open = openSides(world, pos);
        IBlockState casing = AllBlocks.ENCASED_FLUID_PIPE.getDefaultState();
        swap(world, pos, casing);
        if (world.getTileEntity(pos) instanceof FluidPipeBlockEntity pipe) {
            pipe.lock(open);
        }
        SoundType sound = casing.getBlock().getSoundType(casing, world, pos, null);
        world.playSound(null, pos, sound.getPlaceSound(), SoundCategory.BLOCKS,
            (sound.getVolume() + 1) / 2, sound.getPitch() * 0.8F);
    }

    /** Puts one kind of pipe where another was without stopping what runs through it. */
    static void swap(World world, BlockPos pos, IBlockState next) {
        Map<EnumFacing, PipeConnection> flows = FluidPropagator.getPipe(world, pos).takeFlows();
        world.setBlockState(pos, next);
        FluidPropagator.getPipe(world, pos).putFlows(flows);
    }

    /** Turns a length of pipe into glass, along the line the wrench points at on a bent one. */
    @Override
    public EnumActionResult onWrenched(IBlockState state, World world, BlockPos pos, EnumFacing face,
                                       @Nullable EntityPlayer player) {
        if (player != null && BracketedBlockEntityBehaviour.tryRemove(world, pos, player)) {
            return EnumActionResult.SUCCESS;
        }
        EnumFacing.Axis axis = FluidPropagator.getStraightPipeAxis(openSides(world, pos));
        if (axis == null && player != null) {
            Vec3d eyes = player.getPositionEyes(1);
            RayTraceResult hit = this.collisionRayTrace(state, world, pos, eyes,
                eyes.add(player.getLookVec().scale(8)));
            if (hit != null) {
                Vec3d local = hit.hitVec.subtract(pos.getX() + 0.5, pos.getY() + 0.5, pos.getZ() + 0.5);
                double furthest = -Double.MAX_VALUE;
                for (EnumFacing side : EnumFacing.VALUES) {
                    double along = local.x * side.getXOffset() + local.y * side.getYOffset()
                        + local.z * side.getZOffset();
                    if (side.getAxis() != face.getAxis() && along > furthest) {
                        furthest = along;
                        axis = side.getAxis();
                    }
                }
            }
        }
        if (axis == null || face.getAxis() == axis) {
            return EnumActionResult.PASS;
        }
        if (!world.isRemote) {
            FluidTransportBehaviour transport = BlockEntityBehaviour.get(world, pos, FluidTransportBehaviour.TYPE);
            if (player != null && transport != null && transport.hasAnyFlow()) {
                AllAdvancements.GLASS_PIPE.awardTo(player);
            }
            swap(world, pos, AllBlocks.GLASS_FLUID_PIPE.getDefaultState()
                .withProperty(GlassFluidPipeBlock.AXIS, axis));
            IWrenchable.playRotateSound(world, pos);
        }
        return EnumActionResult.SUCCESS;
    }

    /** Back to a plain pipe that joins what is around it, starting from the sides given. */
    static void toPlain(World world, BlockPos pos, int previous, EnumFacing preferred) {
        swap(world, pos, AllBlocks.FLUID_PIPE.getDefaultState());
        if (world.getTileEntity(pos) instanceof FluidPipeBlockEntity pipe) {
            pipe.setOpenSides(computeOpenSides(world, pos, previous, preferred, null));
        }
    }

    static int ends(EnumFacing.Axis axis) {
        return bit(EnumFacing.getFacingFromAxis(EnumFacing.AxisDirection.POSITIVE, axis))
            | bit(EnumFacing.getFacingFromAxis(EnumFacing.AxisDirection.NEGATIVE, axis));
    }

    public static void updateOpenSides(World world, BlockPos pos, @Nullable EnumFacing ignore,
                                       @Nullable EnumFacing preferred) {
        if (world.isRemote || !(world.getTileEntity(pos) instanceof FluidPipeBlockEntity pipe)
            || pipe.isLocked() || pipe.isBracketed()) {
            return;
        }
        int previous = pipe.getOpenSides();
        int open = computeOpenSides(world, pos, previous, preferred, ignore);
        if (open != previous) {
            pipe.setOpenSides(open);
            FluidTransportBehaviour transport = pipe.getBehaviour(FluidTransportBehaviour.TYPE);
            transport.scheduleRunUpdate();
        }
    }

    /**
     * Every side with something to join. A single join runs straight through, and a pipe with
     * none keeps the line it had, or takes the preferred one where there is one.
     *
     * @param ignore a side that stays as it was
     */
    private static int computeOpenSides(IBlockAccess world, BlockPos pos, int previous,
                                        @Nullable EnumFacing preferred, @Nullable EnumFacing ignore) {
        int open = 0;
        for (EnumFacing side : EnumFacing.VALUES) {
            if (side == ignore ? (previous & bit(side)) != 0 : canConnectTo(world, pos, side)) {
                open |= bit(side);
            }
        }
        if (Integer.bitCount(open) > 1) {
            return open;
        }
        if (open != 0) {
            EnumFacing only = EnumFacing.byIndex(Integer.numberOfTrailingZeros(open));
            return open | bit(only.getOpposite());
        }
        if (Integer.bitCount(previous) == 2) {
            return previous;
        }
        return preferred == null ? 0 : bit(preferred) | bit(preferred.getOpposite());
    }

    private static int bit(EnumFacing side) {
        return 1 << side.getIndex();
    }

    /** The joins of the pipe at a position, worked out afresh where none are stored yet. */
    static int openSides(IBlockAccess world, BlockPos pos) {
        return world.getTileEntity(pos) instanceof FluidPipeBlockEntity pipe && pipe.hasOpenSides()
            ? pipe.getOpenSides() : computeOpenSides(world, pos, 0, null, null);
    }

    /** The line a pipe lies along, or null where it bends or branches. */
    public static EnumFacing.@Nullable Axis straightAxis(IBlockAccess world, BlockPos pos) {
        return FluidPropagator.getStraightPipeAxis(openSides(world, pos));
    }

    static IBlockState withOpenSides(IBlockState state, int open) {
        for (EnumFacing side : EnumFacing.VALUES) {
            state = state.withProperty(propertyOf(side), (open & bit(side)) != 0);
        }
        return state;
    }

    @Override
    public IBlockState getActualState(IBlockState state, IBlockAccess world, BlockPos pos) {
        return withOpenSides(state, openSides(world, pos));
    }

    /** A pipe reaches for any neighbour that can take or give fluid. */
    public static boolean canConnectTo(IBlockAccess world, BlockPos pos, EnumFacing side) {
        BlockPos neighbourPos = pos.offset(side);
        if (FluidPropagator.hasFluidCapability(world, neighbourPos, side.getOpposite())) {
            return true;
        }
        IBlockState neighbour = world.getBlockState(neighbourPos);
        if (neighbour.getBlock() instanceof FluidPipeBlock) {
            // A bracketed pipe only joins along its own line.
            return !(world.getTileEntity(neighbourPos) instanceof FluidPipeBlockEntity pipe && pipe.isBracketed())
                || straightAxis(world, neighbourPos) == side.getAxis();
        }
        if (neighbour.getBlock() == Blocks.CAULDRON) {
            return true;
        }
        FluidTransportBehaviour transport = FluidPropagator.getPipe(world, neighbourPos);
        return transport != null && transport.canHaveFlowToward(neighbour, side.getOpposite());
    }

    static VoxelShape shape(int open) {
        VoxelShape shape = SHAPES[open];
        if (shape == null) {
            List<VoxelShape> arms = new ArrayList<>();
            for (EnumFacing side : EnumFacing.VALUES) {
                if ((open & bit(side)) != 0) {
                    arms.add(ARMS.get(side));
                }
            }
            SHAPES[open] = shape = Shapes.or(CORE, arms.toArray(new VoxelShape[0]));
        }
        return shape;
    }

    @Override
    public AxisAlignedBB getBoundingBox(IBlockState state, IBlockAccess world, BlockPos pos) {
        return shape(openSides(world, pos)).bounds();
    }

    @Override
    public void addCollisionBoxToList(IBlockState state, World world, BlockPos pos, AxisAlignedBB area,
                                      List<AxisAlignedBB> boxes, @Nullable Entity entity,
                                      boolean isActualState) {
        shape(openSides(world, pos)).addBoxesTo(pos, area, boxes);
    }

    @Override
    public @Nullable RayTraceResult collisionRayTrace(IBlockState state, World world, BlockPos pos,
                                                      Vec3d start, Vec3d end) {
        return shape(openSides(world, pos)).clip(start, end, pos);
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
