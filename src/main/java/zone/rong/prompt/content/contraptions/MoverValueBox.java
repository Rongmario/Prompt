/*
 * Copyright (c) 2026 Claude Fable 5.2 / Opus 5.5/5.6, Rongmario
 * SPDX-License-Identifier: MIT
 */

package zone.rong.prompt.content.contraptions;

import java.util.function.BiPredicate;

import javax.annotation.Nullable;

import net.minecraft.block.properties.IProperty;
import net.minecraft.block.state.IBlockState;
import net.minecraft.util.EnumFacing;
import net.minecraft.util.math.Vec3d;

import zone.rong.prompt.foundation.blockEntity.behaviour.ValueBoxTransform;

/** A setting slot in the middle of each side that allows one. */
public class MoverValueBox extends ValueBoxTransform.Sided {

    private final BiPredicate<IBlockState, EnumFacing> sides;
    private final @Nullable IProperty<EnumFacing> insetFrom;

    public MoverValueBox(BiPredicate<IBlockState, EnumFacing> sides) {
        this(8, 15.5, sides, null);
    }

    public MoverValueBox(double y, double z, BiPredicate<IBlockState, EnumFacing> sides) {
        this(y, z, sides, null);
    }

    private MoverValueBox(double y, double z, BiPredicate<IBlockState, EnumFacing> sides,
                          @Nullable IProperty<EnumFacing> insetFrom) {
        super(8, y, z);
        this.sides = sides;
        this.insetFrom = insetFrom;
    }

    /** The sides of a mover's barrel, set back from the end it pushes from. */
    public static MoverValueBox behind(IProperty<EnumFacing> facing,
                                       BiPredicate<IBlockState, EnumFacing> sides) {
        return new MoverValueBox(8, 15.5,
            sides.and((state, side) -> side.getAxis() != state.getValue(facing).getAxis()), facing);
    }

    @Override
    public boolean isSideActive(IBlockState state, EnumFacing side) {
        return this.sides.test(state, side);
    }

    @Override
    public Vec3d getLocalOffset(IBlockState state, EnumFacing side) {
        Vec3d offset = super.getLocalOffset(state, side);
        if (this.insetFrom == null) {
            return offset;
        }
        return offset.add(new Vec3d(state.getValue(this.insetFrom).getDirectionVec()).scale(-2 / 16.0));
    }
}
