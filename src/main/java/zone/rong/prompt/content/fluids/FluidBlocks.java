/*
 * Copyright (c) 2026 Claude Fable 5.2 / Opus 5.5/5.6, Rongmario
 * SPDX-License-Identifier: MIT
 */

package zone.rong.prompt.content.fluids;

import net.minecraft.block.Block;
import net.minecraft.block.BlockLiquid;
import net.minecraft.block.state.IBlockState;
import net.minecraft.init.Blocks;
import net.minecraft.init.SoundEvents;
import net.minecraft.util.SoundCategory;
import net.minecraft.util.math.BlockPos;
import net.minecraft.world.World;
import net.minecraftforge.fluids.BlockFluidBase;
import net.minecraftforge.fluids.Fluid;
import net.minecraftforge.fluids.FluidRegistry;
import net.minecraftforge.fluids.IFluidBlock;
import org.jspecify.annotations.Nullable;
import zone.rong.prompt.content.fluids.transfer.FluidSplashPacket;
import zone.rong.prompt.infrastructure.network.PromptNetwork;

/** Fluids as they lie in the world. */
public final class FluidBlocks {

    private FluidBlocks() {}

    public static @Nullable Fluid fluidOf(IBlockState state) {
        Block block = state.getBlock();
        if (block == Blocks.WATER || block == Blocks.FLOWING_WATER) {
            return FluidRegistry.WATER;
        }
        if (block == Blocks.LAVA || block == Blocks.FLOWING_LAVA) {
            return FluidRegistry.LAVA;
        }
        return block instanceof IFluidBlock fluid ? fluid.getFluid() : null;
    }

    public static boolean isSource(IBlockState state) {
        if (state.getBlock() instanceof BlockLiquid) {
            return state.getValue(BlockLiquid.LEVEL) == 0;
        }
        return state.getBlock() instanceof BlockFluidBase
            && state.getValue(BlockFluidBase.LEVEL) == 0;
    }

    /** Lets a fluid placed or left without updates start to move again. */
    public static void wake(World world, BlockPos pos) {
        IBlockState state = world.getBlockState(pos);
        if (fluidOf(state) != null) {
            world.neighborChanged(pos, state.getBlock(), pos);
        }
    }

    public static void playSound(World world, BlockPos pos, Fluid fluid, boolean fill) {
        world.playSound(null, pos, fill ? fluid.getFillSound() : fluid.getEmptySound(),
            SoundCategory.BLOCKS, 0.3F, 1.0F);
        if (!world.isRemote) {
            PromptNetwork.sendToClientsTracking(world, pos, new FluidSplashPacket(pos, fluid.getName()));
        }
    }

    /** Water put somewhere too hot for it. */
    public static void fizz(World world, BlockPos pos) {
        world.playSound(null, pos, SoundEvents.BLOCK_FIRE_EXTINGUISH,
            SoundCategory.BLOCKS, 0.5F,
            2.6F + (world.rand.nextFloat() - world.rand.nextFloat()) * 0.8F);
    }
}
