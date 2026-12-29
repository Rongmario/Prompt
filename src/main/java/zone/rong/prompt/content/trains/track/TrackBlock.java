/*
 * Copyright (c) 2026 Claude Fable 5.2 / Opus 5.5/5.6, Rongmario
 * SPDX-License-Identifier: MIT
 */

package zone.rong.prompt.content.trains.track;

import org.jspecify.annotations.Nullable;
import net.minecraft.util.math.RayTraceResult;
import zone.rong.prompt.backport.shape.VoxelShape;
import zone.rong.prompt.foundation.block.IHaveBigOutline;
import net.minecraft.client.particle.ParticleManager;
import net.minecraftforge.fml.relauncher.Side;
import net.minecraftforge.fml.relauncher.SideOnly;
import zone.rong.prompt.client.DestroyEffects;
import zone.rong.prompt.foundation.block.IMultiPosDestruction;
import java.util.Collection;
import zone.rong.prompt.content.trains.station.StationBlockEntity;
import net.minecraft.tileentity.TileEntity;
import java.util.List;
import java.util.Random;

import net.minecraft.block.material.EnumPushReaction;
import net.minecraft.block.properties.PropertyEnum;
import net.minecraft.block.state.BlockStateContainer;
import net.minecraft.block.state.IBlockState;
import net.minecraft.entity.EntityLivingBase;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.util.EnumFacing;
import net.minecraft.util.EnumHand;
import net.minecraft.util.Mirror;
import net.minecraft.util.Rotation;
import net.minecraft.util.math.AxisAlignedBB;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.MathHelper;
import net.minecraft.util.math.Vec3d;
import net.minecraft.world.IBlockAccess;
import net.minecraft.world.World;
import zone.rong.prompt.AllBlocks;
import zone.rong.prompt.backport.block.BaseBlock;
import zone.rong.prompt.backport.block.BlockProperties;
import zone.rong.prompt.content.trains.bogey.AbstractBogeyBlock;
import zone.rong.prompt.foundation.utility.VecHelper;

/**
 * Train track. The block holds which way its track runs, and the graph is rebuilt around it
 * whenever one is placed or broken. Curves between distant blocks hang off {@link TrackTurnBlock}.
 */
public class TrackBlock extends BaseBlock
    implements ITrackBlock, IMultiPosDestruction, IHaveBigOutline {

    public static final PropertyEnum<TrackShape> SHAPE =
        PropertyEnum.create("shape", TrackShape.class);

    private static final AxisAlignedBB FLAT_BOX = new AxisAlignedBB(0, 0, 0, 1, 4 / 16.0D, 1);
    private static final AxisAlignedBB SLOPE_BOX = new AxisAlignedBB(0, 0, 0, 1, 1, 1);
    private static final AxisAlignedBB COLLISION_BOX = new AxisAlignedBB(0, 0, 0, 1, 2 / 16.0D, 1);

    private final TrackMaterial material;

    public TrackBlock(BlockProperties properties) {
        this(properties, TrackMaterial.ANDESITE);
    }

    public TrackBlock(BlockProperties properties, TrackMaterial material) {
        super(properties);
        this.material = material;
        this.setDefaultState(this.blockState.getBaseState().withProperty(SHAPE, TrackShape.ZO));
    }

    public static boolean isTrack(IBlockState state) {
        return state.getBlock() instanceof TrackBlock;
    }

    /**
     * Laid along the way the player is looking, and turned into a slope when the block it would run
     * into is solid and the one above that is not.
     */
    @Override
    public TrackMaterial getTrackMaterial(IBlockAccess world, BlockPos pos) {
        return this.material;
    }

    @Override
    public IBlockState getStateForPlacement(World world, BlockPos pos, EnumFacing facing,
                                            float hitX, float hitY, float hitZ, int meta,
                                            EntityLivingBase placer) {
        Vec3d look = placer == null ? new Vec3d(0, 0, 1) : placer.getLookVec();
        look = new Vec3d(look.x, 0, look.z);
        if (look.lengthSquared() < 1.0E-4D) {
            look = new Vec3d(0, 0, 1);
        }
        look = look.normalize();

        TrackShape best = TrackShape.ZO;
        double bestDistance = Double.MAX_VALUE;
        for (TrackShape shape : TrackShape.values()) {
            if (shape == TrackShape.NONE || shape.isJunction() || shape.isAscending()) {
                continue;
            }
            Vec3d axis = shape.getAxes().get(0).normalize();
            double distance = Math.min(axis.squareDistanceTo(look),
                axis.scale(-1).squareDistanceTo(look));
            if (distance < bestDistance) {
                bestDistance = distance;
                best = shape;
            }
        }

        Vec3d bestAxis = best.getAxes().get(0);
        if (bestAxis.lengthSquared() == 1) {
            for (int sign : new int[] { 1, -1 }) {
                BlockPos ahead = pos.add(bestAxis.x * sign, 0, bestAxis.z * sign);
                if (!world.isSideSolid(ahead, EnumFacing.UP)
                    || world.isSideSolid(ahead.up(), EnumFacing.DOWN)) {
                    continue;
                }
                if (best == TrackShape.XO) {
                    best = sign < 0 ? TrackShape.AW : TrackShape.AE;
                } else if (best == TrackShape.ZO) {
                    best = sign < 0 ? TrackShape.AN : TrackShape.AS;
                }
            }
        }

        return this.getDefaultState().withProperty(SHAPE, best);
    }

    /** Track crossing track on the same block becomes one of the crossing shapes. */
    @Override
    public void onBlockPlacedBy(World world, BlockPos pos, IBlockState state,
                                EntityLivingBase placer, ItemStack stack) {
        super.onBlockPlacedBy(world, pos, state, placer, stack);
        if (!world.isRemote) {
            TrackPropagator.onRailAdded(world, pos, state);
        }
    }

    @Override
    public void onBlockAdded(World world, BlockPos pos, IBlockState state) {
        super.onBlockAdded(world, pos, state);
        if (!world.isRemote && state.getBlock() == AllBlocks.TRACK.get()) {
            world.scheduleUpdate(pos, this, 1);
        }
    }

    /** A tick after it is laid, so that whatever placed it has finished. */
    @Override
    public void updateTick(World world, BlockPos pos, IBlockState state, Random random) {
        PortalTracks.connect(world, pos, state);
    }

    @Override
    public void breakBlock(World world, BlockPos pos, IBlockState state) {
        // Gaining or losing a curve swaps between the two track blocks and leaves the run alone.
        IBlockState now = world.getBlockState(pos);
        boolean sameRun = isTrack(now) && now.getValue(SHAPE) == state.getValue(SHAPE);
        if (!world.isRemote && !sameRun) {
            TrackPropagator.onRailRemoved(world, pos, state);
        }
        super.breakBlock(world, pos, state);
    }

    /**
     * A railway casing clicked onto track becomes a bogey standing on it.
     *
     * <p>Create only allows this while a station assembles. Prompt has no assembly screen, so
     * the casing works on any straight flat track, and follows a station's rules where one is
     * assembling.
     */
    @Override
    public boolean onBlockActivated(World world, BlockPos pos, IBlockState state,
                                    EntityPlayer player, EnumHand hand, EnumFacing facing,
                                    float hitX, float hitY, float hitZ) {
        ItemStack held = player.getHeldItem(hand);
        if (held.getItem() != Item.getItemFromBlock(AllBlocks.RAILWAY_CASING.get())) {
            return false;
        }
        TrackShape shape = state.getValue(SHAPE);
        if (shape != TrackShape.XO && shape != TrackShape.ZO) {
            return false;
        }
        if (world.isRemote) {
            return true;
        }

        IBlockState anchor = this.getBogeyAnchor(world, pos, state);
        BlockPos up = new BlockPos(this.getUpNormal(world, pos, state));
        // Looking up at the track hangs a bogey that can under it.
        boolean upsideDown = player.rotationPitch < 0
            && anchor.getBlock() instanceof AbstractBogeyBlock bogey && bogey.canBeUpsideDown();
        if (upsideDown) {
            anchor = ((AbstractBogeyBlock) anchor.getBlock()).getVersion(anchor, true);
        }
        BlockPos bogeyPos = upsideDown ? pos.subtract(up) : pos.add(up);
        for (TileEntity tile : world.loadedTileEntityList) {
            if (tile instanceof StationBlockEntity station && station.coversAssemblyTrack(pos)
                && !station.allowsBogey(pos, player)) {
                return true;
            }
        }
        if (!world.isAirBlock(bogeyPos)) {
            return true;
        }

        world.setBlockState(bogeyPos, anchor, 3);
        if (!player.isCreative()) {
            held.shrink(1);
        }
        return true;
    }

    @Override
    public boolean canPlaceBlockAt(World world, BlockPos pos) {
        return super.canPlaceBlockAt(world, pos)
            && !isTrack(world.getBlockState(pos.down()));
    }

    @Override
    public EnumPushReaction getPushReaction(IBlockState state) {
        return EnumPushReaction.BLOCK;
    }

    @Override
    public AxisAlignedBB getBoundingBox(IBlockState state, IBlockAccess world, BlockPos pos) {
        return state.getValue(SHAPE).isAscending() ? SLOPE_BOX : FLAT_BOX;
    }

    @Override
    public VoxelShape getOutline(IBlockState state) {
        return TrackVoxelShapes.of(state.getValue(SHAPE));
    }

    @Override
    public AxisAlignedBB getSelectedBoundingBox(IBlockState state, World world, BlockPos pos) {
        return this.getOutline(state).bounds().offset(pos);
    }

    @Override
    public @Nullable RayTraceResult collisionRayTrace(IBlockState state, World world, BlockPos pos,
                                                      Vec3d start, Vec3d end) {
        return this.getOutline(state).clip(start, end, pos);
    }

    /** A slope has no collision at all, so a carriage riding up it is not stopped by its own rail. */
    @Override
    public AxisAlignedBB getCollisionBoundingBox(IBlockState state, IBlockAccess world,
                                                 BlockPos pos) {
        return state.getValue(SHAPE).isAscending() ? NULL_AABB : COLLISION_BOX;
    }

    @Override
    public boolean isOpaqueCube(IBlockState state) {
        return false;
    }

    @Override
    public boolean isFullCube(IBlockState state) {
        return false;
    }

    @Override
    public Vec3d getUpNormal(IBlockAccess world, BlockPos pos, IBlockState state) {
        return state.getValue(SHAPE).getNormal();
    }

    @Override
    public List<Vec3d> getTrackAxes(IBlockAccess world, BlockPos pos, IBlockState state) {
        return state.getValue(SHAPE).getAxes();
    }

    @Override
    public IBlockState getBogeyAnchor(IBlockAccess world, BlockPos pos, IBlockState state) {
        return AllBlocks.SMALL_BOGEY.getDefaultState().withProperty(AbstractBogeyBlock.AXIS,
            state.getValue(SHAPE) == TrackShape.XO ? EnumFacing.Axis.X : EnumFacing.Axis.Z);
    }

    @Override
    public boolean trackEquals(IBlockState first, IBlockState second) {
        return isTrack(first) && isTrack(second)
            && first.getValue(SHAPE) == second.getValue(SHAPE);
    }

    /** Where the track meets the block's edge along {@code axis}, which is where a curve would start. */
    public Vec3d getCurveStart(BlockPos pos, IBlockState state, Vec3d axis) {
        boolean vertical = axis.y != 0;
        return VecHelper.getCenterOf(pos)
            .add(0, vertical ? 0 : -0.5D, 0)
            .add(axis.scale(0.5D));
    }

    @Override
    public IBlockState withRotation(IBlockState state, Rotation rotation) {
        return state.withProperty(SHAPE, state.getValue(SHAPE).rotate(rotation));
    }

    @Override
    public IBlockState withMirror(IBlockState state, Mirror mirror) {
        return state.withProperty(SHAPE, state.getValue(SHAPE).mirror(mirror));
    }

    @Override
    public IBlockState getStateFromMeta(int meta) {
        TrackShape[] shapes = TrackShape.values();
        return this.getDefaultState()
            .withProperty(SHAPE, shapes[MathHelper.clamp(meta, 0, shapes.length - 1)]);
    }

    @Override
    public int getMetaFromState(IBlockState state) {
        return state.getValue(SHAPE).ordinal();
    }

    @Override
    protected BlockStateContainer createBlockState() {
        return new BlockStateContainer(this, SHAPE);
    }

    @Override
    public Collection<BlockPos> getExtraDestructionPositions(World world, BlockPos pos, IBlockState state) {
        return world.getTileEntity(pos) instanceof TrackBlockEntity track
            ? track.getConnections().keySet() : List.of();
    }

    @Override
    @SideOnly(Side.CLIENT)
    public boolean addDestroyEffects(World world, BlockPos pos, ParticleManager manager) {
        return DestroyEffects.addDestroyParticles(world, pos, manager);
    }
}
