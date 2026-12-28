/*
 * Copyright (c) 2026 Claude Fable 5.2 / Opus 5.5/5.6, Rongmario
 * SPDX-License-Identifier: MIT
 */

package zone.rong.prompt.content.fluids.valve;

import zone.rong.prompt.foundation.advancement.AllAdvancements;
import java.util.List;
import net.minecraft.util.EnumFacing;
import net.minecraftforge.fluids.FluidStack;
import zone.rong.prompt.content.fluids.pipes.StraightPipeBlockEntity;
import zone.rong.prompt.foundation.blockEntity.behaviour.BlockEntityBehaviour;
import net.minecraft.block.state.IBlockState;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.util.math.MathHelper;
import zone.rong.prompt.backport.animation.LerpedFloat;
import zone.rong.prompt.content.kinetics.base.KineticBlockEntity;

/**
 * A fluid valve. Turning its shaft one way moves the pointer to open, the other way to shut, and the
 * valve follows once the pointer gets there.
 */
public class FluidValveBlockEntity extends KineticBlockEntity {

    private final LerpedFloat pointer =
        LerpedFloat.linear().startWithValue(0).chase(0, 0, LerpedFloat.Chaser.LINEAR);

    @Override
    public void addBehaviours(List<BlockEntityBehaviour> behaviours) {
        this.registerAwardables(behaviours, AllAdvancements.WATER_SUPPLY, AllAdvancements.CROSS_STREAMS);
        behaviours.add(new StraightPipeBlockEntity.StraightTransport(this, (state, side) ->
            state.getBlock() instanceof FluidValveBlock
                && FluidValveBlock.getPipeAxis(state) == side.getAxis()) {
            @Override
            public boolean canPullFluidFrom(FluidStack fluid, IBlockState state, EnumFacing side) {
                return FluidValveBlock.isOpen(state);
            }
        });
    }

    @Override
    public void onSpeedChanged(float previousSpeed) {
        super.onSpeedChanged(previousSpeed);
        float speed = this.getSpeed();
        this.pointer.chase(speed > 0 ? 1 : 0, MathHelper.clamp(Math.abs(speed) / 16 / 20, 0, 1),
            LerpedFloat.Chaser.LINEAR);
        this.sendData();
    }

    @Override
    public void tick() {
        super.tick();
        this.pointer.tickChaser();
        IBlockState state = this.getBlockState();
        if (this.world.isRemote || !(state.getBlock() instanceof FluidValveBlock)) {
            return;
        }
        boolean open = state.getValue(FluidValveBlock.ENABLED);
        if (this.pointer.getValue() == (open ? 0 : 1)) {
            switchToBlockState(this.world, this.pos,
                state.withProperty(FluidValveBlock.ENABLED, !open));
        }
    }

    /** From 0 for shut to 1 for open. */
    public float getPointer(float partialTicks) {
        return this.pointer.getValue(partialTicks);
    }

    @Override
    protected NBTTagCompound write(NBTTagCompound tag, boolean clientPacket) {
        this.pointer.forceNextSync();
        tag.setTag("Pointer", this.pointer.writeNBT());
        return super.write(tag, clientPacket);
    }

    @Override
    protected void read(NBTTagCompound tag, boolean clientPacket) {
        super.read(tag, clientPacket);
        this.pointer.readNBT(tag.getCompoundTag("Pointer"), clientPacket);
    }
}
