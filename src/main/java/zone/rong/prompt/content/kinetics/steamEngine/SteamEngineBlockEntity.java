/*
 * Copyright (c) 2026 Rongmario
 * SPDX-License-Identifier: LGPL-3.0-only
 */

package zone.rong.prompt.content.kinetics.steamEngine;

import java.util.List;
import javax.annotation.Nullable;
import net.minecraft.block.state.IBlockState;
import net.minecraft.tileentity.TileEntity;
import net.minecraft.util.EnumFacing;
import net.minecraft.util.math.BlockPos;
import zone.rong.prompt.content.fluids.tank.FluidTankBlockEntity;
import zone.rong.prompt.content.processing.burner.BlazeBurnerBlock;
import zone.rong.prompt.content.processing.burner.HeatLevel;
import zone.rong.prompt.foundation.blockEntity.SmartBlockEntity;
import zone.rong.prompt.foundation.blockEntity.behaviour.BlockEntityBehaviour;

/**
 * A steam engine. It sits on a fluid tank and drives the shaft in front of it.
 *
 * <p>Create works out its power from the water in the tank and the heat under it, burning the
 * water as it runs. Prompt reads the tank's height and the burner's heat and never consumes the
 * water. See {@code docs/divergences.md}.
 */
public class SteamEngineBlockEntity extends SmartBlockEntity {

    /** How much stress capacity one engine adds for each block of tank it stands on. */
    public static final float CAPACITY_PER_BLOCK = 1024.0F;

    @Override
    public void addBehaviours(List<BlockEntityBehaviour> behaviours) {}

    public SteamEngineBlockEntity() {
        this.setLazyTickRate(20);
    }

    @Override
    public void lazyTick() {
        super.lazyTick();
        if (this.world.isRemote) {
            return;
        }
        PoweredShaftBlockEntity shaft = this.findShaft();
        if (shaft == null) {
            return;
        }
        FluidTankBlockEntity tank = this.findTank();
        if (tank == null) {
            shaft.update(this.pos, 0, 0);
            return;
        }
        int efficiency = this.heatUnder(tank);
        shaft.update(this.pos, efficiency,
            efficiency == 0 ? 0 : tank.getColumnHeight() * CAPACITY_PER_BLOCK);
    }

    /** How hot the burner below the tank column runs, as a multiplier on the engine's output. */
    private int heatUnder(FluidTankBlockEntity tank) {
        BlockPos below = tank.getPos().down();
        IBlockState state = this.world.getBlockState(below);
        if (!(state.getBlock() instanceof BlazeBurnerBlock)) {
            return 0;
        }
        HeatLevel heat = state.getValue(BlazeBurnerBlock.HEAT_LEVEL);
        if (!heat.isAtLeast(HeatLevel.SMOULDERING)) {
            return 0;
        }
        return heat.isAtLeast(HeatLevel.SEETHING) ? 4
            : heat.isAtLeast(HeatLevel.KINDLED) ? 2 : 1;
    }

    private @Nullable PoweredShaftBlockEntity findShaft() {
        IBlockState state = this.getBlockState();
        if (!(state.getBlock() instanceof SteamEngineBlock)) {
            return null;
        }
        EnumFacing facing = state.getValue(SteamEngineBlock.FACING);
        for (int distance = 1; distance <= 2; distance++) {
            TileEntity blockEntity = this.world.getTileEntity(this.pos.offset(facing, distance));
            if (blockEntity instanceof PoweredShaftBlockEntity shaft) {
                return shaft;
            }
        }
        return null;
    }

    private @Nullable FluidTankBlockEntity findTank() {
        IBlockState state = this.getBlockState();
        if (!(state.getBlock() instanceof SteamEngineBlock)) {
            return null;
        }
        EnumFacing facing = state.getValue(SteamEngineBlock.FACING);
        TileEntity blockEntity = this.world.getTileEntity(this.pos.offset(facing.getOpposite()));
        return blockEntity instanceof FluidTankBlockEntity tank ? tank.getController() : null;
    }

    @Override
    public void remove() {
        PoweredShaftBlockEntity shaft = this.findShaft();
        if (shaft != null && !this.world.isRemote) {
            shaft.update(this.pos, 0, 0);
        }
        super.remove();
    }
}
