/*
 * Copyright (c) 2026 Claude Fable 5.2 / Opus 5.5/5.6, Rongmario
 * SPDX-License-Identifier: MIT
 */

package zone.rong.prompt.content.fluids.hosePulley;

import zone.rong.prompt.foundation.utility.ServerSpeedProvider;
import net.minecraftforge.fml.relauncher.SideOnly;
import net.minecraftforge.fml.relauncher.Side;
import net.minecraft.util.math.AxisAlignedBB;
import zone.rong.prompt.foundation.advancement.AllAdvancements;
import java.util.List;

import org.jspecify.annotations.Nullable;

import net.minecraft.block.state.IBlockState;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.util.EnumFacing;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.text.ITextComponent;
import net.minecraftforge.common.capabilities.Capability;
import net.minecraftforge.fluids.capability.CapabilityFluidHandler;

import zone.rong.prompt.content.fluids.transfer.FluidDrainingBehaviour;
import zone.rong.prompt.content.fluids.transfer.FluidFillingBehaviour;
import zone.rong.prompt.content.kinetics.base.HorizontalKineticBlock;
import zone.rong.prompt.content.kinetics.base.KineticBlockEntity;
import zone.rong.prompt.foundation.blockEntity.behaviour.BlockEntityBehaviour;
import zone.rong.prompt.foundation.fluid.SmartFluidTank;
import zone.rong.prompt.foundation.item.TooltipHelper;

/**
 * Lowers a hose while the shaft turns one way and raises it the other. Once the hose is at rest,
 * fluid drawn from or pushed into the pulley comes out of or goes into the body it ends in.
 */
public class HosePulleyBlockEntity extends KineticBlockEntity {

    public static final int CAPACITY = 1500;

    private final SmartFluidTank tank = new SmartFluidTank(CAPACITY, fluid -> {
        this.markDirty();
        this.sendData();
    });

    private FluidDrainingBehaviour drainer;
    private FluidFillingBehaviour filler;
    private HosePulleyFluidHandler handler;

    private float offset;
    private float previousOffset;
    private boolean moving = true;
    private boolean infinite;

    public HosePulleyBlockEntity() {
        this.setLazyTickRate(10);
    }

    @Override
    public void addBehaviours(List<BlockEntityBehaviour> behaviours) {
        super.addBehaviours(behaviours);
        this.registerAwardables(behaviours, AllAdvancements.HOSE_PULLEY, AllAdvancements.HOSE_PULLEY_LAVA);
        behaviours.add(this.drainer = new FluidDrainingBehaviour(this));
        behaviours.add(this.filler = new FluidFillingBehaviour(this));
    }

    public float getOffset() {
        return this.offset;
    }

    public float getInterpolatedOffset(float partialTicks) {
        float at = this.previousOffset + (this.offset - this.previousOffset) * partialTicks;
        return Math.max(at, 3 / 16.0F);
    }

    @Override
    @SideOnly(Side.CLIENT)
    public AxisAlignedBB getRenderBoundingBox() {
        return new AxisAlignedBB(this.pos).expand(0, -this.offset, 0);
    }

    private BlockPos getRoot() {
        return this.pos.down((int) Math.ceil(this.offset));
    }

    private boolean canReach(float length) {
        BlockPos end = this.pos.down((int) Math.ceil(length));
        if (end.getY() < 0) {
            return false;
        }
        IBlockState state = this.world.getBlockState(end);
        return state.getMaterial().isReplaceable() || state.getMaterial().isLiquid();
    }

    @Override
    public void onSpeedChanged(float previousSpeed) {
        this.moving = true;
        if (this.getSpeed() == 0) {
            this.offset = Math.round(this.offset);
            this.moving = false;
        } else {
            float next = this.offset + this.getSpeed() / 512.0F;
            this.moving = next >= 0 && this.canReach(next);
            if (this.moving) {
                this.drainer.reset();
                this.filler.reset();
            }
        }
        super.onSpeedChanged(previousSpeed);
    }

    @Override
    public void tick() {
        super.tick();
        float speed = this.getSpeed() / 512.0F;
        if (this.world.isRemote) {
            speed *= ServerSpeedProvider.get();
        }
        this.previousOffset = this.offset;
        float next = this.offset + speed;
        if (next < 0) {
            next = 0;
            this.moving = false;
        }
        if (next > this.offset && !this.canReach(next)) {
            next = (int) next;
            this.moving = false;
        }
        if (this.getSpeed() == 0) {
            this.moving = false;
        }
        this.offset = next;
    }

    @Override
    public void lazyTick() {
        super.lazyTick();
        if (this.world.isRemote) {
            return;
        }
        boolean infiniteNow = this.drainer.isInfinite() || this.filler.isInfinite();
        if (!this.moving && this.getSpeed() > 0 && this.canReach(this.offset + this.getSpeed() / 512.0F)) {
            this.moving = true;
            this.drainer.reset();
            this.filler.reset();
        }
        if (infiniteNow != this.infinite) {
            this.infinite = infiniteNow;
        }
        this.sendData();
    }

    @Override
    public boolean addToGoggleTooltip(List<ITextComponent> tooltip, boolean sneaking) {
        boolean added = super.addToGoggleTooltip(tooltip, sneaking);
        if (this.infinite) {
            TooltipHelper.addHint(tooltip, "hint.hose_pulley");
            return true;
        }
        return added;
    }

    private boolean isPipeSide(@Nullable EnumFacing side) {
        if (side == null) {
            return true;
        }
        IBlockState state = this.getBlockState();
        return state.getBlock() instanceof HosePulleyBlock
            && state.getValue(HorizontalKineticBlock.HORIZONTAL_FACING).rotateYCCW() == side;
    }

    @Override
    public boolean hasCapability(Capability<?> capability, @Nullable EnumFacing side) {
        return capability == CapabilityFluidHandler.FLUID_HANDLER_CAPABILITY ? this.isPipeSide(side)
            : super.hasCapability(capability, side);
    }

    @Override
    public <T> @Nullable T getCapability(Capability<T> capability, @Nullable EnumFacing side) {
        if (capability == CapabilityFluidHandler.FLUID_HANDLER_CAPABILITY) {
            if (!this.isPipeSide(side)) {
                return null;
            }
            if (this.handler == null) {
                this.handler = new HosePulleyFluidHandler(this.tank, this.filler, this.drainer,
                    this::getRoot, () -> !this.moving);
            }
            return CapabilityFluidHandler.FLUID_HANDLER_CAPABILITY.cast(this.handler);
        }
        return super.getCapability(capability, side);
    }

    @Override
    protected NBTTagCompound write(NBTTagCompound tag, boolean clientPacket) {
        tag.setTag("Tank", this.tank.writeToNBT(new NBTTagCompound()));
        tag.setFloat("Offset", this.offset);
        tag.setBoolean("Infinite", this.infinite);
        return super.write(tag, clientPacket);
    }

    @Override
    protected void read(NBTTagCompound tag, boolean clientPacket) {
        super.read(tag, clientPacket);
        this.tank.readFromNBT(tag.getCompoundTag("Tank"));
        this.offset = tag.getFloat("Offset");
        this.infinite = tag.getBoolean("Infinite");
    }
}
