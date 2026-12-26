/*
 * Copyright (c) 2026 Claude Fable 5.2 / Opus 5.5/5.6, Rongmario
 * SPDX-License-Identifier: MIT
 */

package zone.rong.prompt.content.logistics.chute;

import java.util.ArrayList;
import java.util.List;
import javax.annotation.Nullable;
import net.minecraft.block.Block;
import net.minecraft.entity.Entity;
import net.minecraft.init.SoundEvents;
import net.minecraft.item.Item;
import net.minecraft.util.SoundCategory;
import net.minecraft.util.math.RayTraceResult;
import net.minecraft.util.math.Vec3d;
import zone.rong.prompt.AllBlocks;
import java.util.EnumMap;
import java.util.Locale;
import java.util.Map;
import net.minecraft.block.properties.PropertyDirection;
import net.minecraft.block.properties.PropertyEnum;
import net.minecraft.block.state.BlockStateContainer;
import net.minecraft.block.state.IBlockState;
import net.minecraft.entity.EntityLivingBase;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.util.EnumActionResult;
import net.minecraft.util.EnumFacing;
import net.minecraft.util.EnumHand;
import net.minecraft.util.IStringSerializable;
import net.minecraft.util.math.AxisAlignedBB;
import net.minecraft.util.math.BlockPos;
import net.minecraft.world.IBlockAccess;
import net.minecraft.world.World;
import zone.rong.prompt.backport.block.BlockProperties;
import zone.rong.prompt.content.logistics.funnel.AbstractFunnelBlock;

/**
 * The chute. Running straight down it is a shaft; leaning on a neighbour it becomes diagonal, and
 * where chutes meet it widens into an intersection. Using industrial iron on it cases it.
 */
public class ChuteBlock extends AbstractChuteBlock {

    public static final PropertyEnum<Shape> SHAPE = PropertyEnum.create("shape", Shape.class);

    public static final PropertyDirection FACING =
        PropertyDirection.create("facing", facing -> facing != EnumFacing.UP);

    private static final AxisAlignedBB SHAFT =
        new AxisAlignedBB(2 / 16.0, 0, 2 / 16.0, 14 / 16.0, 1, 14 / 16.0);

    private static final List<AxisAlignedBB> FULL = List.of(FULL_BLOCK_AABB);

    private static final List<AxisAlignedBB> STRAIGHT = List.of(SHAFT,
        new AxisAlignedBB(1 / 16.0, 8 / 16.0, 1 / 16.0, 15 / 16.0, 1, 15 / 16.0));

    public ChuteBlock(BlockProperties properties) {
        super(properties);
        this.setDefaultState(this.blockState.getBaseState()
            .withProperty(SHAPE, Shape.NORMAL)
            .withProperty(FACING, EnumFacing.DOWN));
    }

    @Override
    protected BlockStateContainer createBlockState() {
        return new BlockStateContainer(this, SHAPE, FACING);
    }

    /**
     * Metadata is facing plus five times the shape. Only a straight chute has a window, so the
     * four values left by sideways windows, and the last one, hold the cased chutes.
     */
    @Override
    public IBlockState getStateFromMeta(int meta) {
        Shape shape = meta == 15 || meta > 5 && meta < 10 ? Shape.ENCASED : Shape.values()[meta / 5];
        return this.getDefaultState()
            .withProperty(FACING, meta == 15 ? EnumFacing.DOWN : FACINGS[meta % 5])
            .withProperty(SHAPE, shape);
    }

    @Override
    public int getMetaFromState(IBlockState state) {
        int facing = FACING_INDEX.get(state.getValue(FACING));
        Shape shape = state.getValue(SHAPE);
        if (shape == Shape.ENCASED) {
            return facing == 0 ? 15 : 5 + facing;
        }
        if (shape == Shape.WINDOW && facing != 0) {
            shape = Shape.NORMAL;
        }
        return facing + shape.ordinal() * 5;
    }

    private static final EnumFacing[] FACINGS = {
        EnumFacing.DOWN, EnumFacing.NORTH, EnumFacing.SOUTH, EnumFacing.WEST, EnumFacing.EAST
    };

    private static final Map<EnumFacing, Integer> FACING_INDEX = new EnumMap<>(EnumFacing.class);

    private static final Map<EnumFacing, List<AxisAlignedBB>> SLOPES = new EnumMap<>(EnumFacing.class);

    static {
        for (int index = 0; index < FACINGS.length; index++) {
            FACING_INDEX.put(FACINGS[index], index);
        }
        for (EnumFacing side : EnumFacing.Plane.HORIZONTAL) {
            List<AxisAlignedBB> steps = new ArrayList<>(16);
            for (int step = 0; step < 16; step++) {
                double low = Math.max(0, step - 15) / 16.0;
                double high = (step + 4) / 16.0;
                double near = step / 16.0;
                double far = (step + 1) / 16.0;
                // A chute facing south climbs towards the south.
                if (side.getAxisDirection() == EnumFacing.AxisDirection.NEGATIVE) {
                    near = 1 - far;
                    far = near + 1 / 16.0;
                }
                steps.add(side.getAxis() == EnumFacing.Axis.Z
                    ? new AxisAlignedBB(1 / 16.0, low, near, 15 / 16.0, high, far)
                    : new AxisAlignedBB(near, low, 1 / 16.0, far, high, 15 / 16.0));
            }
            SLOPES.put(side, steps);
        }
    }

    @Override
    public EnumFacing getFacing(IBlockState state) {
        return state.getValue(FACING);
    }

    @Override
    public boolean isOpen(IBlockState state) {
        return state.getValue(FACING) == EnumFacing.DOWN
            || state.getValue(SHAPE) == Shape.INTERSECTION;
    }

    @Override
    public boolean isTransparent(IBlockState state) {
        return state.getValue(SHAPE) == Shape.WINDOW;
    }

    private static List<AxisAlignedBB> boxes(IBlockState state) {
        Shape shape = state.getValue(SHAPE);
        if (shape == Shape.INTERSECTION || shape == Shape.ENCASED) {
            return FULL;
        }
        EnumFacing facing = state.getValue(FACING);
        return facing == EnumFacing.DOWN ? STRAIGHT : SLOPES.get(facing);
    }

    @Override
    public AxisAlignedBB getBoundingBox(IBlockState state, IBlockAccess world, BlockPos pos) {
        List<AxisAlignedBB> boxes = boxes(state);
        return boxes == STRAIGHT ? SHAFT : FULL_BLOCK_AABB;
    }

    @Override
    public void addCollisionBoxToList(IBlockState state, World world, BlockPos pos,
                                      AxisAlignedBB entityBox, List<AxisAlignedBB> boxes,
                                      @Nullable Entity entity, boolean isActualState) {
        boxes(state).forEach(box -> addCollisionBoxToList(pos, entityBox, boxes, box));
    }

    @Override
    public @Nullable RayTraceResult collisionRayTrace(IBlockState state, World world,
                                                      BlockPos pos, Vec3d start, Vec3d end) {
        RayTraceResult nearest = null;
        for (AxisAlignedBB box : boxes(state)) {
            RayTraceResult hit = this.rayTrace(pos, start, end, box);
            if (hit != null && (nearest == null
                || hit.hitVec.squareDistanceTo(start) < nearest.hitVec.squareDistanceTo(start))) {
                nearest = hit;
            }
        }
        return nearest;
    }

    @Override
    public boolean onBlockActivated(World world, BlockPos pos, IBlockState state,
                                    EntityPlayer player, EnumHand hand, EnumFacing facing,
                                    float hitX, float hitY, float hitZ) {
        Shape shape = state.getValue(SHAPE);
        if (player.getHeldItem(hand).getItem()
            != Item.getItemFromBlock(AllBlocks.INDUSTRIAL_IRON_BLOCK.get())
            || shape == Shape.INTERSECTION || shape == Shape.ENCASED) {
            return super.onBlockActivated(world, pos, state, player, hand, facing, hitX, hitY, hitZ);
        }
        if (!world.isRemote) {
            world.setBlockState(pos, state.withProperty(SHAPE, Shape.ENCASED));
            world.playSound(null, pos, SoundEvents.BLOCK_METAL_HIT, SoundCategory.BLOCKS, 0.5F, 1.05F);
        }
        return true;
    }

    @Override
    public IBlockState getStateForPlacement(World world, BlockPos pos, EnumFacing facing,
                                            float hitX, float hitY, float hitZ, int meta,
                                            EntityLivingBase placer, EnumHand hand) {
        IBlockState state = this.getDefaultState();
        // Clicking the side of a block below leans the chute into it.
        if (facing.getAxis().isHorizontal()
            && isChute(world.getBlockState(pos.down().offset(facing.getOpposite())))) {
            state = state.withProperty(FACING, facing);
        }
        return this.updateChuteState(state, world.getBlockState(pos.up()), world, pos);
    }

    @Override
    public EnumActionResult onWrenched(IBlockState state, World world, BlockPos pos,
                                       EnumFacing face, EntityPlayer player) {
        if (state.getValue(SHAPE) == Shape.INTERSECTION) {
            return EnumActionResult.PASS;
        }
        if (world.isRemote) {
            return EnumActionResult.SUCCESS;
        }
        if (state.getValue(SHAPE) == Shape.ENCASED) {
            world.setBlockState(pos, state.withProperty(SHAPE, Shape.NORMAL));
            world.playEvent(2001, pos,
                Block.getStateId(AllBlocks.INDUSTRIAL_IRON_BLOCK.get().getDefaultState()));
        } else if (state.getValue(FACING) == EnumFacing.DOWN) {
            world.setBlockState(pos, state.withProperty(SHAPE,
                state.getValue(SHAPE) != Shape.NORMAL ? Shape.NORMAL : Shape.WINDOW));
        }
        return EnumActionResult.SUCCESS;
    }

    @Override
    public IBlockState updateChuteState(IBlockState state, IBlockState above, IBlockAccess world,
                                        BlockPos pos) {
        if (!(state.getBlock() instanceof ChuteBlock)) {
            return state;
        }
        EnumFacing facing = state.getValue(FACING);
        boolean vertical = facing == EnumFacing.DOWN;

        // A diagonal chute with nothing to lean on straightens out.
        if (!vertical
            && !isChute(world.getBlockState(pos.down().offset(facing.getOpposite())))) {
            return state.withProperty(FACING, EnumFacing.DOWN).withProperty(SHAPE, Shape.NORMAL);
        }

        Map<EnumFacing, Boolean> connections = new EnumMap<>(EnumFacing.class);
        int connected = 0;
        for (EnumFacing direction : EnumFacing.Plane.HORIZONTAL) {
            IBlockState diagonal = world.getBlockState(pos.up().offset(direction));
            boolean feedsIn = diagonal.getBlock() instanceof ChuteBlock
                && diagonal.getValue(FACING) == direction;
            connections.put(direction, feedsIn);
            if (feedsIn) {
                connected++;
            }
        }

        if (vertical) {
            if (connected == 0) {
                return state.withProperty(SHAPE,
                    state.getValue(SHAPE) == Shape.INTERSECTION ? Shape.NORMAL
                        : state.getValue(SHAPE));
            }
            return state.withProperty(SHAPE, Shape.INTERSECTION);
        }
        if (connected == 0) {
            return state.withProperty(SHAPE, Shape.INTERSECTION);
        }
        if (connections.get(EnumFacing.NORTH) && connections.get(EnumFacing.SOUTH)
            || connections.get(EnumFacing.EAST) && connections.get(EnumFacing.WEST)) {
            return state.withProperty(SHAPE, Shape.INTERSECTION);
        }
        if (connected == 1 && connections.get(facing)
            && getChuteFacing(above) != EnumFacing.DOWN
            && AbstractFunnelBlock.getFunnelFacing(above) != EnumFacing.DOWN) {
            return state.withProperty(SHAPE,
                state.getValue(SHAPE) == Shape.ENCASED ? Shape.ENCASED : Shape.NORMAL);
        }
        return state.withProperty(SHAPE, Shape.INTERSECTION);
    }

    public enum Shape implements IStringSerializable {
        INTERSECTION,
        WINDOW,
        NORMAL,
        ENCASED;

        @Override
        public String getName() {
            return this.name().toLowerCase(Locale.ROOT);
        }
    }
}
