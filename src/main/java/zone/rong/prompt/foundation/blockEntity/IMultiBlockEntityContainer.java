/*
 * Copyright (c) 2026 Claude Fable 5.2 / Opus 5.5/5.6, Rongmario
 * SPDX-License-Identifier: MIT
 */

package zone.rong.prompt.foundation.blockEntity;

import net.minecraft.block.properties.PropertyDirection;
import net.minecraft.block.properties.PropertyEnum;
import net.minecraft.block.state.IBlockState;
import net.minecraft.tileentity.TileEntity;
import net.minecraft.util.EnumFacing;
import net.minecraft.util.math.BlockPos;
import net.minecraftforge.fluids.FluidStack;
import net.minecraftforge.fluids.FluidTank;

/**
 * One block of a multiblock that merges with its neighbours, such as the item vault. One part is
 * the controller and owns the contents; the rest point at it.
 */
public interface IMultiBlockEntityContainer {

    BlockPos getController();

    <T extends TileEntity & IMultiBlockEntityContainer> T getControllerBlockEntity();

    boolean isController();

    void setController(BlockPos pos);

    void removeController(boolean keepContents);

    BlockPos getLastKnownPos();

    void preventConnectivityUpdate();

    void notifyMultiUpdated();

    EnumFacing.Axis getMainConnectionAxis();

    int getMaxLength(EnumFacing.Axis longAxis, int width);

    int getMaxWidth();

    int getHeight();

    void setHeight(int height);

    int getWidth();

    void setWidth(int width);

    /**
     * The axis a part lies along, taken from whichever directional property its block declares.
     */
    default EnumFacing.Axis getMainAxisOf(TileEntity blockEntity) {
        IBlockState state = blockEntity.getWorld().getBlockState(blockEntity.getPos());
        for (net.minecraft.block.properties.IProperty<?> property
            : state.getPropertyKeys()) {
            if (property instanceof PropertyDirection direction) {
                return state.getValue(direction).getAxis();
            }
            if (property instanceof PropertyEnum<?> enumProperty
                && enumProperty.getValueClass() == EnumFacing.Axis.class) {
                return (EnumFacing.Axis) state.getValue(enumProperty);
            }
        }
        return EnumFacing.Axis.Y;
    }

    interface Fluid extends IMultiBlockEntityContainer {
        FluidTank getTank();

        /** Sizes the tank to this many blocks, losing what no longer fits. */
        void setTankSize(int blocks);

        /** Takes in what another part held when it joins this one. */
        default void takeFluid(FluidStack fluid) {
            this.getTank().fill(fluid.copy(), true);
        }
    }

    interface Inventory extends IMultiBlockEntityContainer {
        default boolean hasInventory() {
            return false;
        }
    }
}
