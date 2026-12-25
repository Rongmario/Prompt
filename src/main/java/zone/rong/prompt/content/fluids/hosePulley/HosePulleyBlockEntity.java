/*
 * Copyright (c) 2026 Claude Fable 5.2 / Opus 5.5/5.6, Rongmario
 * SPDX-License-Identifier: MIT
 */

package zone.rong.prompt.content.fluids.hosePulley;

import java.util.List;
import javax.annotation.Nullable;
import net.minecraft.block.Block;
import net.minecraft.block.BlockLiquid;
import net.minecraft.block.state.IBlockState;
import net.minecraft.init.Blocks;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.util.EnumFacing;
import net.minecraft.util.math.BlockPos;
import net.minecraftforge.common.capabilities.Capability;
import net.minecraftforge.fluids.Fluid;
import net.minecraftforge.fluids.FluidRegistry;
import net.minecraftforge.fluids.FluidStack;
import net.minecraftforge.fluids.IFluidBlock;
import net.minecraftforge.fluids.capability.CapabilityFluidHandler;
import zone.rong.prompt.content.kinetics.base.KineticBlockEntity;
import zone.rong.prompt.foundation.fluid.SmartFluidTank;

/**
 * A hose pulley. Turning it lets the hose down, and the hose end drinks up the pool it hangs in,
 * or pours the tank back out when the pulley runs the other way.
 *
 * <p>Create drains and fills a whole body of fluid, finding every connected block and treating an
 * ocean as endless. Prompt works one block at a time from the hose end downwards. See
 * {@code docs/divergences.md}.
 */
public class HosePulleyBlockEntity extends KineticBlockEntity {

    public static final int CAPACITY = 1500;

    /** How far the hose may reach down. */
    private static final int MAX_LENGTH = 128;

    private final SmartFluidTank tank = new SmartFluidTank(CAPACITY, fluid -> {
        this.markDirty();
        this.sendData();
    });

    private float offset;

    public HosePulleyBlockEntity() {
        this.setLazyTickRate(10);
    }

    public float getOffset() {
        return this.offset;
    }

    @Override
    public void tick() {
        super.tick();
        if (this.world.isRemote) {
            return;
        }
        float speed = this.getSpeed();
        if (speed == 0) {
            return;
        }
        float moved = this.offset + speed / 512.0F;
        this.offset = Math.max(0, Math.min(MAX_LENGTH, moved));
    }

    @Override
    public void lazyTick() {
        super.lazyTick();
        if (this.world.isRemote || this.getSpeed() == 0) {
            return;
        }
        BlockPos end = this.pos.down(Math.max(1, (int) Math.ceil(this.offset)));
        if (this.getSpeed() > 0) {
            this.drain(end);
        } else {
            this.fill(end);
        }
    }

    private void drain(BlockPos end) {
        FluidStack pool = fluidAt(this.world.getBlockState(end));
        if (pool == null || this.tank.fillInternal(pool, false) != pool.amount) {
            return;
        }
        this.tank.fillInternal(pool, true);
        this.world.setBlockToAir(end);
    }

    private void fill(BlockPos end) {
        FluidStack held = this.tank.getFluid();
        if (held == null || held.amount < Fluid.BUCKET_VOLUME
            || !this.world.isAirBlock(end)) {
            return;
        }
        Block block = held.getFluid().getBlock();
        if (block == null) {
            return;
        }
        this.tank.drainInternal(Fluid.BUCKET_VOLUME, true);
        this.world.setBlockState(end, block.getDefaultState(), 3);
    }

    /** The fluid a source block holds, or null when the block is not a full source. */
    private static @Nullable FluidStack fluidAt(IBlockState state) {
        Block block = state.getBlock();
        if (block instanceof IFluidBlock fluidBlock) {
            return state.getValue(BlockLiquid.LEVEL) != 0 ? null
                : new FluidStack(fluidBlock.getFluid(), Fluid.BUCKET_VOLUME);
        }
        if (block == Blocks.WATER || block == Blocks.FLOWING_WATER) {
            return state.getValue(BlockLiquid.LEVEL) != 0 ? null
                : new FluidStack(FluidRegistry.WATER, Fluid.BUCKET_VOLUME);
        }
        if (block == Blocks.LAVA || block == Blocks.FLOWING_LAVA) {
            return state.getValue(BlockLiquid.LEVEL) != 0 ? null
                : new FluidStack(FluidRegistry.LAVA, Fluid.BUCKET_VOLUME);
        }
        return null;
    }

    @Override
    public boolean hasCapability(Capability<?> capability, @Nullable EnumFacing side) {
        return capability == CapabilityFluidHandler.FLUID_HANDLER_CAPABILITY
            || super.hasCapability(capability, side);
    }

    @Override
    @SuppressWarnings("unchecked")
    public <T> T getCapability(Capability<T> capability, @Nullable EnumFacing side) {
        if (capability == CapabilityFluidHandler.FLUID_HANDLER_CAPABILITY) {
            return (T) this.tank;
        }
        return super.getCapability(capability, side);
    }

    @Override
    protected NBTTagCompound write(NBTTagCompound tag, boolean clientPacket) {
        tag.setTag("Tank", this.tank.writeToNBT(new NBTTagCompound()));
        tag.setFloat("Offset", this.offset);
        return super.write(tag, clientPacket);
    }

    @Override
    protected void read(NBTTagCompound tag, boolean clientPacket) {
        super.read(tag, clientPacket);
        this.tank.readFromNBT(tag.getCompoundTag("Tank"));
        this.offset = tag.getFloat("Offset");
    }
}
