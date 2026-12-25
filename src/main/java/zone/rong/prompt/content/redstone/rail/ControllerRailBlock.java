/*
 * Copyright (c) 2026 Claude Fable 5.2 / Opus 5.5/5.6, Rongmario
 * SPDX-License-Identifier: MIT
 */

package zone.rong.prompt.content.redstone.rail;

import javax.annotation.Nullable;

import net.minecraft.block.Block;
import net.minecraft.block.BlockRailBase;
import net.minecraft.block.BlockRailPowered;
import net.minecraft.block.properties.IProperty;
import net.minecraft.block.properties.PropertyBool;
import net.minecraft.block.properties.PropertyEnum;
import net.minecraft.block.state.BlockStateContainer;
import net.minecraft.block.state.IBlockState;
import net.minecraft.entity.EntityLivingBase;
import net.minecraft.entity.item.EntityMinecart;
import net.minecraft.entity.item.EntityMinecartFurnace;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.init.Blocks;
import net.minecraft.tileentity.TileEntity;
import net.minecraft.util.EnumActionResult;
import net.minecraft.util.EnumFacing;
import net.minecraft.util.Mirror;
import net.minecraft.util.Rotation;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.MathHelper;
import net.minecraft.util.math.Vec3d;
import net.minecraft.util.math.Vec3i;
import net.minecraft.world.IBlockAccess;
import net.minecraft.world.World;
import zone.rong.prompt.backport.block.BlockProperties;
import zone.rong.prompt.content.equipment.wrench.IWrenchable;

/**
 * A rail that drives carts along it at a speed set by redstone, and only in the one direction it
 * points. A signal anywhere on a run is spread along the run and interpolated between two sources,
 * so a long stretch holds one speed.
 *
 * <p>The power lives on {@link ControllerRailBlockEntity}, because the shape and the direction
 * already fill 1.12.2's four metadata bits. See {@code docs/divergences.md}.
 */
public class ControllerRailBlock extends BlockRailBase implements IWrenchable {

    public static final PropertyEnum<BlockRailBase.EnumRailDirection> SHAPE =
        PropertyEnum.create("shape", BlockRailBase.EnumRailDirection.class,
            direction -> direction != BlockRailBase.EnumRailDirection.NORTH_EAST
                && direction != BlockRailBase.EnumRailDirection.NORTH_WEST
                && direction != BlockRailBase.EnumRailDirection.SOUTH_EAST
                && direction != BlockRailBase.EnumRailDirection.SOUTH_WEST);

    public static final PropertyBool BACKWARDS = PropertyBool.create("backwards");

    private static final int BACKWARDS_BIT = 1 << 3;

    /** How far a signal is carried along a run, and how far two sources are interpolated over. */
    private static final int SIGNAL_RANGE = 8;

    public ControllerRailBlock(BlockProperties properties) {
        super(true);
        properties.applyTo(this);
        this.setDefaultState(this.blockState.getBaseState()
            .withProperty(SHAPE, BlockRailBase.EnumRailDirection.NORTH_SOUTH)
            .withProperty(BACKWARDS, false));
    }

    public static Vec3i getAccelerationVector(IBlockState state) {
        EnumFacing pointingTo = getPointingTowards(state);
        return (isStateBackwards(state) ? pointingTo.getOpposite() : pointingTo).getDirectionVec();
    }

    public static boolean isStateBackwards(IBlockState state) {
        return state.getValue(BACKWARDS) ^ isReversedSlope(state);
    }

    public static boolean isReversedSlope(IBlockState state) {
        BlockRailBase.EnumRailDirection shape = state.getValue(SHAPE);
        return shape == BlockRailBase.EnumRailDirection.ASCENDING_SOUTH
            || shape == BlockRailBase.EnumRailDirection.ASCENDING_EAST;
    }

    private static EnumFacing getPointingTowards(IBlockState state) {
        return switch (state.getValue(SHAPE)) {
            case ASCENDING_WEST, EAST_WEST -> EnumFacing.WEST;
            case ASCENDING_EAST -> EnumFacing.EAST;
            case ASCENDING_SOUTH -> EnumFacing.SOUTH;
            default -> EnumFacing.NORTH;
        };
    }

    public static int getPower(IBlockAccess world, BlockPos pos) {
        TileEntity be = world.getTileEntity(pos);
        return be instanceof ControllerRailBlockEntity rail ? rail.getPower() : 0;
    }

    @Override
    public IProperty<BlockRailBase.EnumRailDirection> getShapeProperty() {
        return SHAPE;
    }

    @Override
    public boolean hasTileEntity(IBlockState state) {
        return true;
    }

    @Override
    public TileEntity createTileEntity(World world, IBlockState state) {
        return new ControllerRailBlockEntity();
    }

    @Override
    public IBlockState getStateForPlacement(World world, BlockPos pos, EnumFacing facing,
                                            float hitX, float hitY, float hitZ, int meta,
                                            EntityLivingBase placer) {
        // Placed pointing away from whoever put it down.
        boolean backwards = placer != null
            && placer.getHorizontalFacing().getAxisDirection() == EnumFacing.AxisDirection.POSITIVE;
        return this.getDefaultState().withProperty(BACKWARDS, backwards);
    }

    /**
     * A rail snapping onto one that runs at ninety degrees to it takes over that rail's direction,
     * so a corner does not reverse the run.
     */
    @Override
    protected IBlockState updateDir(World world, BlockPos pos, IBlockState state, boolean placing) {
        IBlockState updated = super.updateDir(world, pos, state, placing);
        if (updated.getValue(SHAPE) == state.getValue(SHAPE)) {
            return updated;
        }
        if (getPointingTowards(state).getAxis() == getPointingTowards(updated).getAxis()) {
            return updated;
        }

        IBlockState reversed = updated;
        for (boolean opposite : new boolean[] { true, false }) {
            EnumFacing offset = getPointingTowards(updated);
            if (opposite) {
                offset = offset.getOpposite();
            }
            BlockPos base = pos.offset(offset);
            for (BlockPos neighbour : new BlockPos[] { base, base.down(), base.up() }) {
                IBlockState neighbourState = world.getBlockState(neighbour);
                if (!(neighbourState.getBlock() instanceof ControllerRailBlock)) {
                    continue;
                }
                if (getPointingTowards(neighbourState).getAxis() != offset.getAxis()) {
                    continue;
                }
                if (neighbourState.getValue(BACKWARDS) != reversed.getValue(BACKWARDS)) {
                    reversed = reversed.cycleProperty(BACKWARDS);
                }
            }
        }

        if (reversed != updated) {
            world.setBlockState(pos, reversed);
        }
        return reversed;
    }

    @Override
    public void onMinecartPass(World world, EntityMinecart cart, BlockPos pos) {
        if (world.isRemote) {
            return;
        }
        IBlockState state = world.getBlockState(pos);
        if (!(state.getBlock() instanceof ControllerRailBlock)) {
            return;
        }

        Vec3i acceleration = getAccelerationVector(state);
        Vec3d accelerationVec =
            new Vec3d(acceleration.getX(), acceleration.getY(), acceleration.getZ());
        double targetSpeed = cart.getMaxCartSpeedOnRail() * getPower(world, pos) / 15.0F;

        if (cart instanceof EntityMinecartFurnace furnace) {
            furnace.pushX = accelerationVec.x;
            furnace.pushZ = accelerationVec.z;
        }

        Vec3d motion = new Vec3d(cart.motionX, cart.motionY, cart.motionZ);
        if (targetSpeed > 0
            && (motion.dotProduct(accelerationVec) >= 0 || motion.lengthSquared() < 0.0001D)) {
            cart.motionX = accelerationVec.x * targetSpeed;
            cart.motionY = accelerationVec.y * targetSpeed;
            cart.motionZ = accelerationVec.z * targetSpeed;
            return;
        }
        decelerateCart(pos, cart);
    }

    /** Unpowered, the rail pulls a cart back towards its centre and holds it there. */
    private static void decelerateCart(BlockPos pos, EntityMinecart cart) {
        cart.motionX = (pos.getX() + 0.5D - cart.posX) / 16.0D;
        cart.motionY = 0.0D;
        cart.motionZ = (pos.getZ() + 0.5D - cart.posZ) / 16.0D;

        if (cart instanceof EntityMinecartFurnace furnace) {
            furnace.pushX = 0.0D;
            furnace.pushZ = 0.0D;
        }
    }

    @Override
    protected void updateState(IBlockState state, World world, BlockPos pos, Block block) {
        int power = this.calculatePower(world, pos);
        if (world.getTileEntity(pos) instanceof ControllerRailBlockEntity rail
            && rail.getPower() != power) {
            rail.setPower(power);
            world.updateComparatorOutputLevel(pos, this);
            this.notifyRun(state, world, pos);
        }
    }

    /** Reaches the next rail along the run as well, which may sit a block lower or higher. */
    private void notifyRun(IBlockState state, World world, BlockPos pos) {
        world.notifyNeighborsOfStateChange(pos, this, false);
        world.notifyNeighborsOfStateChange(pos.down(), this, false);
        if (state.getValue(SHAPE).isAscending()) {
            world.notifyNeighborsOfStateChange(pos.up(), this, false);
        }
    }

    /** The wrench turns the rail to the next direction it has support for. */
    @Override
    public EnumActionResult onWrenched(IBlockState state, World world, BlockPos pos,
                                       EnumFacing face, EntityPlayer player) {
        if (world.isRemote) {
            return EnumActionResult.SUCCESS;
        }
        IBlockState turned = state.cycleProperty(BACKWARDS);
        for (Rotation rotation : new Rotation[] { Rotation.CLOCKWISE_90, Rotation.CLOCKWISE_180,
            Rotation.COUNTERCLOCKWISE_90 }) {
            IBlockState candidate = this.withRotation(state, rotation);
            if (isStableWith(candidate, world, pos)) {
                turned = candidate;
                break;
            }
        }
        world.setBlockState(pos, turned, 3);
        this.notifyRun(turned, world, pos);
        return EnumActionResult.SUCCESS;
    }

    private static boolean isStableWith(IBlockState state, World world, BlockPos pos) {
        return world.isSideSolid(pos.down(), EnumFacing.UP)
            && (!state.getValue(SHAPE).isAscending()
                || world.isSideSolid(pos.offset(getPointingTowards(state)), EnumFacing.UP));
    }

    /**
     * A signal of its own wins. Otherwise the run is walked both ways, and a signal at each end is
     * interpolated by how far away it is.
     */
    private int calculatePower(World world, BlockPos pos) {
        int ownPower = world.getRedstonePowerFromNeighbors(pos);
        if (ownPower != 0) {
            return ownPower;
        }

        int forwardDistance = 0;
        int backwardDistance = 0;
        int forwardPower = 0;
        int backwardPower = 0;
        BlockPos lastForward = pos;
        BlockPos lastBackward = pos;

        for (int i = 0; i < 15; i++) {
            BlockPos next = findNextRail(lastForward, world, false);
            if (next == null) {
                break;
            }
            forwardDistance++;
            lastForward = next;
            forwardPower = world.getRedstonePowerFromNeighbors(next);
            if (forwardPower != 0) {
                break;
            }
        }
        for (int i = 0; i < 15; i++) {
            BlockPos next = findNextRail(lastBackward, world, true);
            if (next == null) {
                break;
            }
            backwardDistance++;
            lastBackward = next;
            backwardPower = world.getRedstonePowerFromNeighbors(next);
            if (backwardPower != 0) {
                break;
            }
        }

        if (forwardDistance > SIGNAL_RANGE && backwardDistance > SIGNAL_RANGE) {
            return 0;
        }
        if (backwardPower == 0 && forwardDistance <= SIGNAL_RANGE) {
            return forwardPower;
        }
        if (forwardPower == 0 && backwardDistance <= SIGNAL_RANGE) {
            return backwardPower;
        }
        if (backwardPower != 0 && forwardPower != 0) {
            return MathHelper.ceil((backwardPower * forwardDistance
                + forwardPower * backwardDistance) / (double) (forwardDistance + backwardDistance));
        }
        return 0;
    }

    private static @Nullable BlockPos findNextRail(BlockPos from, World world, boolean reversed) {
        IBlockState current = world.getBlockState(from);
        if (!(current.getBlock() instanceof ControllerRailBlock)) {
            return null;
        }

        Vec3i acceleration = getAccelerationVector(current);
        BlockPos base = reversed ? from.subtract(acceleration) : from.add(acceleration);
        for (BlockPos candidate : new BlockPos[] { base, base.down(), base.up() }) {
            if (candidate.getY() > from.getY() && !current.getValue(SHAPE).isAscending()) {
                continue;
            }
            IBlockState candidateState = world.getBlockState(candidate);
            if (candidateState.getBlock() instanceof ControllerRailBlock
                && getAccelerationVector(candidateState).equals(acceleration)) {
                return candidate;
            }
        }
        return null;
    }

    @Override
    public boolean hasComparatorInputOverride(IBlockState state) {
        return true;
    }

    @Override
    public int getComparatorInputOverride(IBlockState state, World world, BlockPos pos) {
        return getPower(world, pos);
    }

    @Override
    public IBlockState withRotation(IBlockState state, Rotation rotation) {
        if (rotation == Rotation.NONE) {
            return state;
        }
        state = state.withProperty(SHAPE, rotatedShape(state.getValue(SHAPE), rotation));
        if (rotation == Rotation.CLOCKWISE_180
            || (getPointingTowards(state).getAxis() == EnumFacing.Axis.Z)
            == (rotation == Rotation.COUNTERCLOCKWISE_90)) {
            return state.cycleProperty(BACKWARDS);
        }
        return state;
    }

    @Override
    public IBlockState withMirror(IBlockState state, Mirror mirror) {
        if (mirror == Mirror.NONE) {
            return state;
        }
        state = state.withProperty(SHAPE, mirroredShape(state.getValue(SHAPE), mirror));
        if ((getPointingTowards(state).getAxis() == EnumFacing.Axis.Z)
            == (mirror == Mirror.LEFT_RIGHT)) {
            return state.cycleProperty(BACKWARDS);
        }
        return state;
    }

    /** The powered rail knows how a straight shape turns, so there is no table to keep here. */
    private static BlockRailBase.EnumRailDirection rotatedShape(
        BlockRailBase.EnumRailDirection shape, Rotation rotation) {
        return Blocks.GOLDEN_RAIL.getDefaultState()
            .withProperty(BlockRailPowered.SHAPE, shape)
            .withRotation(rotation)
            .getValue(BlockRailPowered.SHAPE);
    }

    private static BlockRailBase.EnumRailDirection mirroredShape(
        BlockRailBase.EnumRailDirection shape, Mirror mirror) {
        return Blocks.GOLDEN_RAIL.getDefaultState()
            .withProperty(BlockRailPowered.SHAPE, shape)
            .withMirror(mirror)
            .getValue(BlockRailPowered.SHAPE);
    }

    @Override
    public IBlockState getStateFromMeta(int meta) {
        return this.getDefaultState()
            .withProperty(SHAPE, BlockRailBase.EnumRailDirection.byMetadata(meta & 7))
            .withProperty(BACKWARDS, (meta & BACKWARDS_BIT) != 0);
    }

    @Override
    public int getMetaFromState(IBlockState state) {
        return state.getValue(SHAPE).getMetadata()
            | (state.getValue(BACKWARDS) ? BACKWARDS_BIT : 0);
    }

    @Override
    protected BlockStateContainer createBlockState() {
        return new BlockStateContainer(this, SHAPE, BACKWARDS);
    }
}
