/*
 * Copyright (c) 2026 Claude Fable 5.2 / Opus 5.5/5.6, Rongmario
 * SPDX-License-Identifier: MIT
 */

package zone.rong.prompt.content.kinetics.steamEngine;

import zone.rong.prompt.foundation.utility.VecHelper;
import zone.rong.prompt.foundation.utility.AngleHelper;
import zone.rong.prompt.client.SteamJetParticle;
import zone.rong.prompt.client.KineticBlockEntityRenderer;
import net.minecraft.util.math.Vec3d;
import net.minecraft.util.math.AxisAlignedBB;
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

    /** Client only. The crank's last angle, to tell when it passes the point it puffs at. */
    private float previousCrank;

    public SteamEngineBlockEntity() {
        this.setLazyTickRate(5);
    }

    @Override
    public void tick() {
        super.tick();
        if (this.world.isRemote) {
            this.puff();
        }
    }

    /** The axis of the shaft this engine turns, or null without one. */
    public @Nullable EnumFacing.Axis getShaftAxis() {
        PoweredShaftBlockEntity shaft = this.findShaft();
        return shaft == null ? null : KineticBlockEntityRenderer.axisOf(shaft.getBlockState());
    }

    /**
     * Client only. How far round the crank stands in degrees, turned the way the engine faces, or
     * null when there is no shaft to work.
     */
    public @Nullable Float getCrankAngle(float partialTick) {
        PoweredShaftBlockEntity shaft = this.findShaft();
        if (shaft == null) {
            return null;
        }
        EnumFacing facing = this.getBlockState().getValue(SteamEngineBlock.FACING);
        EnumFacing.Axis axis = KineticBlockEntityRenderer.axisOf(shaft.getBlockState());
        if (axis == facing.getAxis()) {
            return null;
        }
        float angle = (KineticBlockEntityRenderer.angle(partialTick, shaft.getSpeed())
            + KineticBlockEntityRenderer.shaftOffset(shaft, axis)) % 360;
        if (axis.isHorizontal()
            && (facing.getAxis() == EnumFacing.Axis.X ^ facing.getAxisDirection() == EnumFacing.AxisDirection.POSITIVE)) {
            angle = -angle;
        }
        return axis == EnumFacing.Axis.X && facing == EnumFacing.DOWN ? -angle : angle;
    }

    /** A jet of steam and its hiss, once a turn of a shaft this engine drives. */
    private void puff() {
        Float angle = this.getCrankAngle(0);
        PoweredShaftBlockEntity shaft = this.findShaft();
        if (angle == null || shaft == null || shaft.getSpeed() == 0 || !shaft.isPoweredBy(this.pos)) {
            return;
        }
        float crank = (angle + (angle < 0 ? -105 : 285)) % 360;
        boolean passed = crank >= 0 ? this.previousCrank > 180 && crank < 180
            : this.previousCrank < -180 && crank > -180;
        this.previousCrank = crank;
        FluidTankBlockEntity tank = this.findTank();
        if (!passed || tank == null) {
            return;
        }
        EnumFacing facing = this.getBlockState().getValue(SteamEngineBlock.FACING);
        tank.getBoiler().queuePuff(this.pos, facing);

        Vec3d spread = VecHelper.offsetRandomly(Vec3d.ZERO, this.world.rand, 1);
        Vec3d offset = new Vec3d(spread.x, spread.y, 0).normalize().scale(0.5D).add(0, 0, 1);
        offset = VecHelper.rotate(offset, AngleHelper.verticalAngle(facing), EnumFacing.Axis.X);
        offset = VecHelper.rotate(offset, AngleHelper.horizontalAngle(facing), EnumFacing.Axis.Y);
        SteamJetParticle.spawn(this.world, VecHelper.getCenterOf(this.pos).add(offset.scale(0.5D)),
            offset.subtract(new Vec3d(facing.getDirectionVec()).scale(0.75D)));
    }

    /** The piston and rod reach out to the shaft, two blocks off. */
    @Override
    public AxisAlignedBB getRenderBoundingBox() {
        return new AxisAlignedBB(this.pos).grow(2);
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
