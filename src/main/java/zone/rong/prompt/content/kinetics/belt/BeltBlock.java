/*
 * Copyright (c) 2026 Rongmario
 * SPDX-License-Identifier: LGPL-3.0-only
 */

package zone.rong.prompt.content.kinetics.belt;

import java.util.LinkedList;
import java.util.List;

import net.minecraft.block.Block;
import net.minecraft.block.properties.PropertyEnum;
import net.minecraft.block.state.BlockStateContainer;
import net.minecraft.block.state.IBlockState;
import net.minecraft.entity.Entity;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.init.Blocks;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.tileentity.TileEntity;
import net.minecraft.util.EnumBlockRenderType;
import net.minecraft.util.EnumFacing;
import net.minecraft.util.Rotation;
import net.minecraft.util.math.AxisAlignedBB;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.RayTraceResult;
import net.minecraft.util.math.Vec3d;
import net.minecraft.world.IBlockAccess;
import net.minecraft.world.World;
import zone.rong.prompt.AllBlocks;
import zone.rong.prompt.AllItems;
import zone.rong.prompt.backport.block.BlockProperties;
import zone.rong.prompt.backport.shape.Shapes;
import zone.rong.prompt.backport.shape.VoxelShape;
import zone.rong.prompt.content.contraptions.Contraption;
import zone.rong.prompt.content.contraptions.StructureTransform;
import zone.rong.prompt.content.contraptions.TransformableBlock;
import zone.rong.prompt.content.kinetics.base.HorizontalKineticBlock;
import zone.rong.prompt.content.kinetics.base.KineticBlockEntity;
import zone.rong.prompt.content.kinetics.simpleRelays.ShaftBlock;

/**
 * One block of a belt run. A run is created by the belt connector between two shafts, never placed
 * block by block.
 *
 * <p>Create keeps the slope in the block state alongside the facing and the part, which is eighty
 * states. 1.12.2 stores four bits per block, so Prompt registers one belt block per slope instead
 * and keeps facing and part in metadata, which fills those four bits exactly. {@link #getSlope}
 * reads the slope off the block rather than the state, and {@link #withSlope} swaps block rather
 * than setting a property. Everything else ports as written.
 */
public class BeltBlock extends HorizontalKineticBlock implements TransformableBlock {

    public static final PropertyEnum<BeltPart> PART = PropertyEnum.create("part", BeltPart.class);

    /** A run longer than this is refused, which is Create's own server config default. */
    public static final int MAX_LENGTH = 20;

    /** A walk along a run gives up past this, so a corrupted chain cannot hang the server. */
    private static final int CHAIN_LIMIT = 1000;

    private static final int PART_SHIFT = 2;

    private static final VoxelShape SHAPE_FLAT = Shapes.boxPixels(0, 0, 0, 16, 11, 16);

    private final BeltSlope slope;

    public BeltBlock(BlockProperties properties, BeltSlope slope) {
        super(properties);
        this.slope = slope;
        this.setDefaultState(this.blockState.getBaseState()
            .withProperty(HORIZONTAL_FACING, EnumFacing.NORTH)
            .withProperty(PART, BeltPart.START));
    }

    public static boolean isBelt(IBlockState state) {
        return state.getBlock() instanceof BeltBlock;
    }

    public static BeltSlope getSlope(IBlockState state) {
        return state.getBlock() instanceof BeltBlock belt ? belt.slope : BeltSlope.HORIZONTAL;
    }

    /**
     * The same facing and part on the block that carries the wanted slope.
     */
    public static IBlockState withSlope(IBlockState state, BeltSlope slope) {
        return AllBlocks.belt(slope).getDefaultState()
            .withProperty(HORIZONTAL_FACING, state.getValue(HORIZONTAL_FACING))
            .withProperty(PART, state.getValue(PART));
    }

    /**
     * Whether a run can carry items along its surface. A vertical or sideways run only passes
     * rotation.
     */
    public static boolean canTransportObjects(IBlockState state) {
        if (!isBelt(state)) {
            return false;
        }
        BeltSlope slope = getSlope(state);
        return slope != BeltSlope.VERTICAL && slope != BeltSlope.SIDEWAYS;
    }

    /**
     * The next block along the run, or null at the end of it.
     */
    public static BlockPos nextSegmentPosition(IBlockState state, BlockPos pos, boolean forward) {
        EnumFacing direction = state.getValue(HORIZONTAL_FACING);
        BeltSlope slope = getSlope(state);
        BeltPart part = state.getValue(PART);

        int offset = forward ? 1 : -1;

        if (part == BeltPart.END && forward || part == BeltPart.START && !forward) {
            return null;
        }
        if (slope == BeltSlope.VERTICAL) {
            return pos.up(direction.getAxisDirection() == EnumFacing.AxisDirection.POSITIVE ? offset : -offset);
        }
        pos = pos.offset(direction, offset);
        if (slope != BeltSlope.HORIZONTAL && slope != BeltSlope.SIDEWAYS) {
            return pos.up(slope == BeltSlope.UPWARD ? offset : -offset);
        }
        return pos;
    }

    public static List<BlockPos> getBeltChain(IBlockAccess world, BlockPos controllerPos) {
        List<BlockPos> positions = new LinkedList<>();
        if (!isBelt(world.getBlockState(controllerPos))) {
            return positions;
        }

        int limit = CHAIN_LIMIT;
        BlockPos current = controllerPos;
        while (limit-- > 0 && current != null) {
            IBlockState state = world.getBlockState(current);
            if (!isBelt(state)) {
                break;
            }
            positions.add(current);
            current = nextSegmentPosition(state, current, true);
        }
        return positions;
    }

    /**
     * Walks back to the start of the run, then hands every segment its controller, its index and
     * the run's length. A run that cannot be walked destroys itself, which is how Create refuses a
     * half-built belt.
     */
    public static void initBelt(World world, BlockPos pos) {
        if (world.isRemote) {
            return;
        }
        if (!isBelt(world.getBlockState(pos))) {
            return;
        }

        int limit = CHAIN_LIMIT;
        BlockPos currentPos = pos;
        while (limit-- > 0) {
            IBlockState currentState = world.getBlockState(currentPos);
            if (!isBelt(currentState)) {
                world.destroyBlock(pos, true);
                return;
            }
            BlockPos previous = nextSegmentPosition(currentState, currentPos, false);
            if (previous == null) {
                break;
            }
            if (!world.isBlockLoaded(previous)) {
                return;
            }
            currentPos = previous;
        }

        List<BlockPos> beltChain = getBeltChain(world, currentPos);
        if (beltChain.size() < 2) {
            world.destroyBlock(currentPos, true);
            return;
        }

        int index = 0;
        for (BlockPos beltPos : beltChain) {
            TileEntity blockEntity = world.getTileEntity(beltPos);
            if (!(blockEntity instanceof BeltBlockEntity belt) || !isBelt(world.getBlockState(beltPos))) {
                world.destroyBlock(currentPos, true);
                return;
            }
            belt.setController(currentPos);
            belt.beltLength = beltChain.size();
            belt.index = index;
            belt.attachKinetics();
            belt.markDirty();
            belt.sendData();
            index++;
        }
    }

    @Override
    public EnumFacing.Axis getRotationAxis(IBlockState state) {
        if (this.slope == BeltSlope.SIDEWAYS) {
            return EnumFacing.Axis.Y;
        }
        return state.getValue(HORIZONTAL_FACING).rotateY().getAxis();
    }

    @Override
    public boolean hasShaftTowards(IBlockAccess world, BlockPos pos, IBlockState state, EnumFacing face) {
        if (face.getAxis() != this.getRotationAxis(state)) {
            return false;
        }
        BeltBlockEntity belt = BeltHelper.getSegmentBE(world, pos);
        return belt != null && belt.hasPulley();
    }

    /**
     * Whichever segment is broken gives the connector back, and a pulley segment its shaft too.
     */
    @Override
    public void getDrops(net.minecraft.util.NonNullList<ItemStack> drops, IBlockAccess world, BlockPos pos,
                         IBlockState state, int fortune) {
        drops.add(new ItemStack(AllItems.BELT_CONNECTOR.get()));
        if (state.getValue(PART) != BeltPart.MIDDLE) {
            drops.add(AllBlocks.SHAFT.asStack());
        }
    }

    @Override
    public ItemStack getPickBlock(IBlockState state, RayTraceResult target, World world, BlockPos pos,
                                  EntityPlayer player) {
        return new ItemStack(AllItems.BELT_CONNECTOR.get());
    }

    @Override
    public boolean areStatesKineticallyEquivalent(IBlockState oldState, IBlockState newState) {
        return super.areStatesKineticallyEquivalent(oldState, newState)
            && oldState.getValue(PART) == newState.getValue(PART);
    }

    @Override
    protected BlockStateContainer createBlockState() {
        return new BlockStateContainer(this, HORIZONTAL_FACING, PART);
    }

    @Override
    public IBlockState getStateFromMeta(int meta) {
        return this.getDefaultState()
            .withProperty(HORIZONTAL_FACING, EnumFacing.byHorizontalIndex(meta & 3))
            .withProperty(PART, BeltPart.values()[(meta >> PART_SHIFT) & 3]);
    }

    @Override
    public int getMetaFromState(IBlockState state) {
        return state.getValue(HORIZONTAL_FACING).getHorizontalIndex()
            | state.getValue(PART).ordinal() << PART_SHIFT;
    }

    /**
     * Nothing is drawn by the chunk renderer. The belt surface scrolls, so it is all one renderer's
     * job, which is also how Create draws an uncased belt.
     */
    @Override
    public EnumBlockRenderType getRenderType(IBlockState state) {
        return EnumBlockRenderType.ENTITYBLOCK_ANIMATED;
    }

    @Override
    public void addCollisionBoxToList(IBlockState state, World world, BlockPos pos, AxisAlignedBB area,
                                      List<AxisAlignedBB> boxes, Entity entity, boolean isActualState) {
        SHAPE_FLAT.addBoxesTo(pos, area, boxes);
    }

    @Override
    public RayTraceResult collisionRayTrace(IBlockState state, World world, BlockPos pos, Vec3d start,
                                            Vec3d end) {
        return SHAPE_FLAT.clip(start, end, pos);
    }

    @Override
    public AxisAlignedBB getBoundingBox(IBlockState state, IBlockAccess world, BlockPos pos) {
        return SHAPE_FLAT.bounds();
    }

    /**
     * Putting a shaft into a middle segment turns it into a pulley, and a wrench takes it back out.
     */
    @Override
    public boolean onBlockActivated(World world, BlockPos pos, IBlockState state, EntityPlayer player,
                                    net.minecraft.util.EnumHand hand, EnumFacing facing, float hitX,
                                    float hitY, float hitZ) {
        ItemStack held = player.getHeldItem(hand);
        if (player.isSneaking() || held.isEmpty()) {
            return false;
        }
        if (held.getItem() != Item.getItemFromBlock(AllBlocks.SHAFT.get())) {
            return false;
        }
        if (state.getValue(PART) != BeltPart.MIDDLE) {
            return false;
        }
        if (world.isRemote) {
            return true;
        }
        if (!player.isCreative()) {
            held.shrink(1);
        }
        KineticBlockEntity.switchToBlockState(world, pos, state.withProperty(PART, BeltPart.PULLEY));
        return true;
    }

    /**
     * Breaking one segment takes the whole run with it, leaving the shafts that held it up. The
     * run's items come off when the break reaches the segment that holds them.
     */
    @Override
    public void breakBlock(World world, BlockPos pos, IBlockState state) {
        if (world.getTileEntity(pos) instanceof BeltBlockEntity belt) {
            belt.brokenState = state;
        }
        super.breakBlock(world, pos, state);
        if (world.isRemote || Contraption.isLifting()) {
            return;
        }

        for (boolean forward : new boolean[] { true, false }) {
            BlockPos currentPos = nextSegmentPosition(state, pos, forward);
            if (currentPos == null) {
                continue;
            }
            IBlockState currentState = world.getBlockState(currentPos);
            if (!isBelt(currentState)) {
                continue;
            }

            boolean hasPulley = currentState.getValue(PART) != BeltPart.MIDDLE;
            IBlockState replacement = hasPulley
                ? AllBlocks.SHAFT.getDefaultState()
                    .withProperty(zone.rong.prompt.content.kinetics.base.RotatedPillarKineticBlock.AXIS,
                        getRotationAxisOf(currentState))
                : Blocks.AIR.getDefaultState();
            world.setBlockState(currentPos, replacement, 3);
            world.playEvent(2001, currentPos, Block.getStateId(currentState));
        }
    }

    @Override
    public TileEntity createTileEntity(World world, IBlockState state) {
        return new BeltBlockEntity();
    }

    private static EnumFacing.Axis getRotationAxisOf(IBlockState state) {
        return ((BeltBlock) state.getBlock()).getRotationAxis(state);
    }

    /**
     * The facing of a vertical run says whether its end is at the top or the bottom, so a turn that
     * flips the sign of the facing swaps the two ends.
     */
    @Override
    public IBlockState withRotation(IBlockState state, Rotation rotation) {
        IBlockState rotated = super.withRotation(state, rotation);
        if (this.slope != BeltSlope.VERTICAL
            || state.getValue(HORIZONTAL_FACING).getAxisDirection()
                == rotated.getValue(HORIZONTAL_FACING).getAxisDirection()) {
            return rotated;
        }
        return switch (state.getValue(PART)) {
            case START -> rotated.withProperty(PART, BeltPart.END);
            case END -> rotated.withProperty(PART, BeltPart.START);
            default -> rotated;
        };
    }

    @Override
    public IBlockState transform(IBlockState state, StructureTransform transform) {
        if (transform.mirror != null) {
            state = state.withMirror(transform.mirror);
        }
        if (transform.rotationAxis == EnumFacing.Axis.Y) {
            return state.withRotation(transform.rotation);
        }
        if (this.slope.isDiagonal()
            && state.getValue(HORIZONTAL_FACING).getAxis() == transform.rotationAxis) {
            // A quarter turn would have the run climb sideways, and there is no such belt.
            return transform.rotation == Rotation.CLOCKWISE_180 ? withOtherSlope(state) : state;
        }
        for (int turn = 0; turn < transform.rotation.ordinal(); turn++) {
            state = quarterTurn(state, transform.rotationAxis);
        }
        return state;
    }

    /** One clockwise quarter about X or Z, which can move a run onto another slope's block. */
    private static IBlockState quarterTurn(IBlockState state, EnumFacing.Axis axis) {
        EnumFacing facing = state.getValue(HORIZONTAL_FACING);
        boolean alongAxis = facing.getAxis() == axis;
        boolean alongZ = facing.getAxis() == EnumFacing.Axis.Z;
        BeltSlope slope = getSlope(state);

        return switch (slope) {
            case HORIZONTAL -> alongAxis ? withSlope(state, BeltSlope.SIDEWAYS)
                : withSlope(alongZ ? state : reversed(state), BeltSlope.VERTICAL);
            case VERTICAL -> alongAxis
                ? withSlope(state.withProperty(HORIZONTAL_FACING, facing.rotateYCCW()), BeltSlope.SIDEWAYS)
                : withSlope(alongZ ? reversed(state) : state, BeltSlope.HORIZONTAL);
            case SIDEWAYS -> alongAxis ? withSlope(state, BeltSlope.HORIZONTAL)
                : withSlope(state.withProperty(HORIZONTAL_FACING, facing.rotateYCCW()), BeltSlope.VERTICAL);
            case UPWARD, DOWNWARD ->
                facing.getAxisDirection() == EnumFacing.AxisDirection.POSITIVE
                    ^ slope == BeltSlope.DOWNWARD ^ alongZ ? withOtherSlope(state) : reversed(state);
        };
    }

    private static IBlockState withOtherSlope(IBlockState state) {
        return withSlope(state,
            getSlope(state) == BeltSlope.UPWARD ? BeltSlope.DOWNWARD : BeltSlope.UPWARD);
    }

    private static IBlockState reversed(IBlockState state) {
        return state.withProperty(HORIZONTAL_FACING, state.getValue(HORIZONTAL_FACING).getOpposite());
    }

    /**
     * Not ported: the belt slicer, casing, covers and dyeing, which all need interactions Prompt
     * has no items for yet.
     */
    public static boolean isShaft(IBlockState state) {
        return state.getBlock() instanceof ShaftBlock;
    }
}
