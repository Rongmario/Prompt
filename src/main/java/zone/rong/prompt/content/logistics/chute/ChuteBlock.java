/*
 * Copyright (c) 2026 Claude Fable 5.2 / Opus 5.5/5.6, Rongmario
 * SPDX-License-Identifier: MIT
 */

package zone.rong.prompt.content.logistics.chute;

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
 * where chutes meet it widens into an intersection.
 *
 * <p>Create has a fourth shape for a chute wrapped in industrial iron casing. Five facings and
 * four shapes would need twenty metadata values, so the casing is left out. See
 * {@code docs/divergences.md}.
 */
public class ChuteBlock extends AbstractChuteBlock {

    public static final PropertyEnum<Shape> SHAPE = PropertyEnum.create("shape", Shape.class);

    public static final PropertyDirection FACING =
        PropertyDirection.create("facing", facing -> facing != EnumFacing.UP);

    private static final AxisAlignedBB SHAFT =
        new AxisAlignedBB(2 / 16.0, 0, 2 / 16.0, 14 / 16.0, 1, 14 / 16.0);

    private static final AxisAlignedBB WIDE = new AxisAlignedBB(0, 0, 0, 1, 1, 1);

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

    @Override
    public IBlockState getStateFromMeta(int meta) {
        return this.getDefaultState()
            .withProperty(FACING, FACINGS[meta % 5])
            .withProperty(SHAPE, Shape.values()[meta / 5]);
    }

    @Override
    public int getMetaFromState(IBlockState state) {
        return FACING_INDEX.get(state.getValue(FACING)) + state.getValue(SHAPE).ordinal() * 5;
    }

    private static final EnumFacing[] FACINGS = {
        EnumFacing.DOWN, EnumFacing.NORTH, EnumFacing.SOUTH, EnumFacing.WEST, EnumFacing.EAST
    };

    private static final Map<EnumFacing, Integer> FACING_INDEX = new EnumMap<>(EnumFacing.class);

    static {
        for (int index = 0; index < FACINGS.length; index++) {
            FACING_INDEX.put(FACINGS[index], index);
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

    @Override
    public AxisAlignedBB getBoundingBox(IBlockState state, IBlockAccess world, BlockPos pos) {
        return state.getValue(SHAPE) == Shape.INTERSECTION
            || state.getValue(FACING) != EnumFacing.DOWN ? WIDE : SHAFT;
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
        if (state.getValue(FACING) == EnumFacing.DOWN) {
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
            return state.withProperty(SHAPE, Shape.NORMAL);
        }
        return state.withProperty(SHAPE, Shape.INTERSECTION);
    }

    public enum Shape implements IStringSerializable {
        INTERSECTION,
        WINDOW,
        NORMAL;

        @Override
        public String getName() {
            return this.name().toLowerCase(Locale.ROOT);
        }
    }
}
