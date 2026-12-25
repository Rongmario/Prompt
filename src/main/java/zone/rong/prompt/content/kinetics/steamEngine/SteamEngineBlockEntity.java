/*
 * Copyright (c) 2026 Claude Fable 5.2 / Opus 5.5/5.6, Rongmario
 * SPDX-License-Identifier: MIT
 */

package zone.rong.prompt.content.kinetics.steamEngine;

import net.minecraft.util.text.ITextComponent;
import zone.rong.prompt.content.equipment.goggles.IHaveGoggleInformation;
import java.util.List;
import javax.annotation.Nullable;
import net.minecraft.block.state.IBlockState;
import net.minecraft.tileentity.TileEntity;
import net.minecraft.util.EnumFacing;
import net.minecraft.util.math.BlockPos;
import zone.rong.prompt.api.stress.BlockStressValues;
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
 * water.
 */
public class SteamEngineBlockEntity extends SmartBlockEntity
    implements IHaveGoggleInformation {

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
            if (shaft.isPoweredBy(this.pos)) {
                shaft.update(this.pos, 0, 0);
            }
            return;
        }
        int efficiency = this.heatUnder(tank);
        shaft.update(this.pos, efficiency,
            efficiency == 0 ? 0 : tank.getHeight()
                * (float) BlockStressValues.getCapacity(this.getBlockState().getBlock()));
    }

    /** How hot the hottest burner below the tank runs, as a multiplier on the engine's output. */
    private int heatUnder(FluidTankBlockEntity tank) {
        int hottest = 0;
        for (int x = 0; x < tank.getWidth(); x++) {
            for (int z = 0; z < tank.getWidth(); z++) {
                hottest = Math.max(hottest, this.heatAt(tank.getPos().add(x, -1, z)));
            }
        }
        return hottest;
    }

    private int heatAt(BlockPos below) {
        IBlockState state = this.world.getBlockState(below);
        if (!(state.getBlock() instanceof BlazeBurnerBlock)) {
            return 0;
        }
        HeatLevel heat = state.getValue(BlazeBurnerBlock.HEAT_LEVEL);
        if (!heat.isAtLeast(HeatLevel.SMOULDERING)) {
            return 0;
        }
        return heat.isAtLeast(HeatLevel.SEETHING) ? 4
            : heat.isAtLeast(HeatLevel.FADING) ? 2 : 1;
    }

    private @Nullable PoweredShaftBlockEntity findShaft() {
        IBlockState state = this.getBlockState();
        if (!(state.getBlock() instanceof SteamEngineBlock)) {
            return null;
        }
        TileEntity blockEntity = this.world.getTileEntity(SteamEngineBlock.getShaftPos(state, this.pos));
        return blockEntity instanceof PoweredShaftBlockEntity shaft && shaft.canBePoweredBy(this.pos)
            ? shaft : null;
    }

    private @Nullable FluidTankBlockEntity findTank() {
        IBlockState state = this.getBlockState();
        if (!(state.getBlock() instanceof SteamEngineBlock)) {
            return null;
        }
        EnumFacing facing = state.getValue(SteamEngineBlock.FACING);
        TileEntity blockEntity = this.world.getTileEntity(this.pos.offset(facing.getOpposite()));
        return blockEntity instanceof FluidTankBlockEntity tank ? tank.getControllerBlockEntity() : null;
    }

    /** An engine tells what the shaft it turns would. */
    @Override
    public boolean addToGoggleTooltip(List<ITextComponent> tooltip, boolean sneaking) {
        PoweredShaftBlockEntity shaft = this.findShaft();
        return shaft != null && shaft.addToEngineTooltip(tooltip, sneaking);
    }
}
