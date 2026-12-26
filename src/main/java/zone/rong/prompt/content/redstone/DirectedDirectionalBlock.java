/*
 * Copyright (c) 2026 Claude Fable 5.2 / Opus 5.5/5.6, Rongmario
 * SPDX-License-Identifier: MIT
 */

package zone.rong.prompt.content.redstone;

import java.util.Arrays;
import java.util.Comparator;
import java.util.Locale;
import net.minecraft.block.BlockHorizontal;
import net.minecraft.block.properties.PropertyDirection;
import net.minecraft.block.properties.PropertyEnum;
import net.minecraft.block.state.IBlockState;
import net.minecraft.entity.EntityLivingBase;
import net.minecraft.util.EnumFacing;
import net.minecraft.util.EnumHand;
import net.minecraft.util.IStringSerializable;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Vec3d;
import net.minecraft.world.World;
import zone.rong.prompt.backport.block.BaseBlock;
import zone.rong.prompt.backport.block.BlockProperties;
import zone.rong.prompt.content.equipment.wrench.IWrenchable;

/**
 * A block stuck to a floor, wall or ceiling that reads whatever is on that side. On a wall the
 * facing points at what is read.
 */
public abstract class DirectedDirectionalBlock extends BaseBlock implements IWrenchable {

    public static final PropertyDirection FACING = BlockHorizontal.FACING;

    public static final PropertyEnum<Target> TARGET = PropertyEnum.create("target", Target.class);

    protected DirectedDirectionalBlock(BlockProperties properties) {
        super(properties);
    }

    @Override
    public IBlockState getStateFromMeta(int meta) {
        return this.getDefaultState()
            .withProperty(FACING, EnumFacing.byHorizontalIndex(meta & 3))
            .withProperty(TARGET, Target.values()[Math.min(meta >> 2, 2)]);
    }

    @Override
    public int getMetaFromState(IBlockState state) {
        return state.getValue(TARGET).ordinal() << 2 | state.getValue(FACING).getHorizontalIndex();
    }

    public static EnumFacing getTargetDirection(IBlockState state) {
        return switch (state.getValue(TARGET)) {
            case CEILING -> EnumFacing.UP;
            case FLOOR -> EnumFacing.DOWN;
            case WALL -> state.getValue(FACING);
        };
    }

    /** Whether placement should turn toward what is here. */
    protected abstract boolean canDetect(World world, BlockPos pos);

    @Override
    public IBlockState getStateForPlacement(World world, BlockPos pos, EnumFacing facing,
                                            float hitX, float hitY, float hitZ, int meta,
                                            EntityLivingBase placer, EnumHand hand) {
        if (placer == null) {
            return this.withTarget(this.getDefaultState(), facing.getOpposite());
        }
        Vec3d look = placer.getLookVec();
        EnumFacing[] nearest = EnumFacing.values();
        Arrays.sort(nearest, Comparator.comparingDouble(
            side -> -look.dotProduct(new Vec3d(side.getDirectionVec()))));
        EnumFacing target = Arrays.stream(nearest)
            .filter(side -> this.canDetect(world, pos.offset(side)))
            .findFirst()
            .orElse(placer.isSneaking() ? nearest[0] : nearest[0].getOpposite());
        return this.withTarget(
            this.getDefaultState().withProperty(FACING, placer.getHorizontalFacing()), target);
    }

    private IBlockState withTarget(IBlockState state, EnumFacing target) {
        return target.getAxis().isVertical()
            ? state.withProperty(TARGET, target == EnumFacing.UP ? Target.CEILING : Target.FLOOR)
            : state.withProperty(TARGET, Target.WALL).withProperty(FACING, target);
    }

    @Override
    public IBlockState getRotatedBlockState(IBlockState state, EnumFacing face) {
        if (face.getAxis() == EnumFacing.Axis.Y) {
            return state.withProperty(FACING, state.getValue(FACING).rotateY());
        }
        return this.withTarget(state,
            IWrenchable.rotate(getTargetDirection(state), face.getAxis()));
    }

    public enum Target implements IStringSerializable {
        CEILING, WALL, FLOOR;

        @Override
        public String getName() {
            return this.name().toLowerCase(Locale.ROOT);
        }
    }
}
