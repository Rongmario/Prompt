/*
 * Copyright (c) 2026 Claude Fable 5.2 / Opus 5.5/5.6, Rongmario
 * SPDX-License-Identifier: MIT
 */

package zone.rong.prompt.content.fluids;

import zone.rong.prompt.foundation.advancement.AdvancementBehaviour;
import zone.rong.prompt.foundation.advancement.AllAdvancements;
import net.minecraft.util.EnumFacing;
import net.minecraft.util.math.AxisAlignedBB;
import org.jspecify.annotations.Nullable;

import net.minecraft.block.Block;
import net.minecraft.block.BlockCauldron;
import net.minecraft.block.state.IBlockState;
import net.minecraft.init.Blocks;
import net.minecraft.util.math.BlockPos;
import net.minecraft.world.World;
import net.minecraftforge.fluids.Fluid;
import net.minecraftforge.fluids.FluidRegistry;
import net.minecraftforge.fluids.FluidStack;
import net.minecraftforge.fluids.FluidTank;
import net.minecraftforge.fluids.IFluidBlock;
import net.minecraftforge.fluids.capability.IFluidHandler;

import zone.rong.prompt.foundation.utility.BlockFace;
import zone.rong.prompt.infrastructure.config.FluidsConfig;

/**
 * A pipe that ends in the open. It drinks source blocks and full cauldrons and pours sources out,
 * through a bucket's worth of buffer.
 */
public final class OpenEndedPipe extends FlowSource {

    private final World world;
    private final BlockPos pipePos;
    private final BlockPos outputPos;
    private final AxisAlignedBB effectArea;
    final FluidTank buffer = new Buffer();

    OpenEndedPipe(World world, BlockFace face) {
        super(face);
        this.world = world;
        this.pipePos = face.pos();
        this.outputPos = face.connectedPos();
        this.effectArea = new AxisAlignedBB(this.outputPos)
            .expand(0, face.face() == EnumFacing.DOWN ? -2 : -1, 0);
    }

    @Override
    public boolean isEndpoint() {
        return true;
    }

    @Override
    public IFluidHandler provideHandler(World world) {
        return this.buffer;
    }

    /** A thousand millibuckets out of the block in front, or nothing. */
    private @Nullable FluidStack takeFromSpace(boolean execute) {
        if (!this.world.isBlockLoaded(this.outputPos)) {
            return null;
        }
        IBlockState state = this.world.getBlockState(this.outputPos);
        if (state.getBlock() == Blocks.CAULDRON) {
            if (state.getValue(BlockCauldron.LEVEL) < 3) {
                return null;
            }
            if (execute) {
                this.world.setBlockState(this.outputPos, state.withProperty(BlockCauldron.LEVEL, 0));
            }
            return new FluidStack(FluidRegistry.WATER, Fluid.BUCKET_VOLUME);
        }
        Fluid fluid = FluidBlocks.fluidOf(state);
        if (fluid == null || !FluidBlocks.isSource(state)) {
            return null;
        }
        if (execute) {
            if (state.getBlock() instanceof IFluidBlock block) {
                return block.drain(this.world, this.outputPos, true);
            }
            this.world.setBlockToAir(this.outputPos);
        }
        return new FluidStack(fluid, Fluid.BUCKET_VOLUME);
    }

    /** Puts a source in front, or answers whether one could be put. */
    private boolean pourIntoSpace(FluidStack fluid, boolean execute) {
        if (!this.world.isBlockLoaded(this.outputPos)) {
            return false;
        }
        IBlockState state = this.world.getBlockState(this.outputPos);
        Block block = fluid.getFluid().getBlock();
        boolean replaceable = state.getBlock().isReplaceable(this.world, this.outputPos)
            || state.getMaterial().isReplaceable();
        if (!replaceable) {
            return false;
        }
        if (block == null) {
            return true;
        }
        Fluid present = FluidBlocks.fluidOf(state);
        if (present != null && present != fluid.getFluid()) {
            FluidReactions.spillCollision(this.world, this.outputPos, fluid.getFluid(), state);
            return false;
        }
        if (present != null && FluidBlocks.isSource(state)) {
            return false;
        }
        if (execute && fluid.getFluid() == FluidRegistry.WATER) {
            AdvancementBehaviour.tryAward(this.world, this.pipePos, AllAdvancements.WATER_SUPPLY);
        }
        if (!execute || !FluidsConfig.PIPES_PLACE_FLUID_SOURCE_BLOCKS) {
            return true;
        }
        if (this.world.provider.doesWaterVaporize() && fluid.getFluid().doesVaporize(fluid)) {
            FluidBlocks.fizz(this.world, this.outputPos);
            return true;
        }
        if (present == null && !this.world.isAirBlock(this.outputPos)) {
            this.world.destroyBlock(this.outputPos, true);
        }
        // Vanilla's still liquids would sit until something nudged them.
        Block placed = block == Blocks.WATER ? Blocks.FLOWING_WATER
            : block == Blocks.LAVA ? Blocks.FLOWING_LAVA : block;
        this.world.setBlockState(this.outputPos, placed.getDefaultState(), 11);
        this.world.neighborChanged(this.outputPos, placed, this.outputPos);
        return true;
    }

    private final class Buffer extends FluidTank {

        private Buffer() {
            super(Fluid.BUCKET_VOLUME);
        }

        @Override
        public int fill(FluidStack resource, boolean doFill) {
            if (resource == null || resource.amount <= 0 || !OpenEndedPipe.this.pourIntoSpace(resource, false)) {
                return 0;
            }
            if (this.fluid != null && !this.fluid.isFluidEqual(resource)) {
                this.fluid = null;
            }
            boolean hasBlock = resource.getFluid().getBlock() != null;
            if (!hasBlock) {
                resource = new FluidStack(resource, 1);
            }
            int filled = super.fill(resource, doFill);
            if (doFill && OpenPipeEffects.has(resource.getFluid())) {
                OpenPipeEffects.apply(OpenEndedPipe.this.world, OpenEndedPipe.this.effectArea, resource.copy());
            }
            if (doFill && this.fluid != null && (this.fluid.amount == this.capacity || !hasBlock)
                && OpenEndedPipe.this.pourIntoSpace(this.fluid, true)) {
                this.fluid = null;
            }
            return filled;
        }

        @Override
        public @Nullable FluidStack drain(FluidStack resource, boolean doDrain) {
            return this.draw(resource.amount, resource, doDrain);
        }

        @Override
        public @Nullable FluidStack drain(int maxDrain, boolean doDrain) {
            return this.draw(maxDrain, null, doDrain);
        }

        private @Nullable FluidStack draw(int amount, @Nullable FluidStack wanted, boolean doDrain) {
            amount = Math.min(amount, this.capacity);
            if (amount <= 0) {
                return null;
            }
            if (this.fluid != null && this.fluid.amount > 0) {
                return wanted != null && !this.fluid.isFluidEqual(wanted)
                    ? null : super.drain(amount, doDrain);
            }
            FluidStack found = OpenEndedPipe.this.takeFromSpace(false);
            if (found == null || wanted != null && !found.isFluidEqual(wanted)) {
                return null;
            }
            if (doDrain) {
                found = OpenEndedPipe.this.takeFromSpace(true);
                if (found == null) {
                    return null;
                }
                if (found.amount > amount) {
                    this.fluid = new FluidStack(found, found.amount - amount);
                }
            }
            return new FluidStack(found, Math.min(amount, found.amount));
        }
    }
}
