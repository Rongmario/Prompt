/*
 * Copyright (c) 2026 Claude Fable 5.2 / Opus 5.5/5.6, Rongmario
 * SPDX-License-Identifier: MIT
 */

package zone.rong.prompt.content.kinetics.steamEngine;

import zone.rong.prompt.foundation.advancement.AllAdvancements;
import net.minecraft.util.math.MathHelper;
import net.minecraft.util.text.ITextComponent;
import zone.rong.prompt.content.equipment.goggles.IHaveGoggleInformation;
import java.util.List;
import javax.annotation.Nullable;
import net.minecraft.block.state.IBlockState;
import net.minecraft.tileentity.TileEntity;
import net.minecraft.util.EnumFacing;
import zone.rong.prompt.api.stress.BlockStressValues;
import zone.rong.prompt.content.fluids.tank.FluidTankBlockEntity;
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
    public void addBehaviours(List<BlockEntityBehaviour> behaviours) {
        this.registerAwardables(behaviours, AllAdvancements.STEAM_ENGINE);
    }

    public SteamEngineBlockEntity() {
        this.setLazyTickRate(5);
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
                shaft.update(this.pos, 0);
            }
            return;
        }
        float efficiency = MathHelper.clamp(tank.getBoiler()
            .getEngineEfficiency(tank.getWidth() * tank.getWidth() * tank.getHeight()), 0, 1);
        shaft.update(this.pos, efficiency);
        if (efficiency > 0) {
            this.award(AllAdvancements.STEAM_ENGINE);
        }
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
