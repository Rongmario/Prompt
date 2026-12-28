/*
 * Copyright (c) 2026 Claude Fable 5.2 / Opus 5.5/5.6, Rongmario
 * SPDX-License-Identifier: MIT
 */

package zone.rong.prompt.content.fluids;

import zone.rong.prompt.foundation.advancement.AdvancementBehaviour;
import zone.rong.prompt.foundation.advancement.AllAdvancements;
import net.minecraft.block.state.IBlockState;
import net.minecraft.init.Blocks;
import net.minecraft.util.math.BlockPos;
import net.minecraft.world.World;
import net.minecraftforge.fluids.Fluid;
import net.minecraftforge.fluids.FluidRegistry;

import zone.rong.prompt.AllFluids;

/** What happens where unlike fluids meet, inside a pipe or at its open end. */
public final class FluidReactions {

    private FluidReactions() {}

    /** Two streams in one pipe break it, and leave stone behind where one of them is lava. */
    public static void pipeCollision(World world, BlockPos pos, Fluid first, Fluid second) {
        AdvancementBehaviour.tryAward(world, pos, AllAdvancements.CROSS_STREAMS);
        world.destroyBlock(pos, true);
        IBlockState made = null;
        if (first == FluidRegistry.LAVA) {
            made = second == FluidRegistry.WATER ? Blocks.COBBLESTONE.getDefaultState()
                : AllFluids.lavaInteraction(second);
        } else if (second == FluidRegistry.LAVA) {
            made = first == FluidRegistry.WATER ? Blocks.COBBLESTONE.getDefaultState()
                : AllFluids.lavaInteraction(first);
        }
        if (made != null) {
            world.setBlockState(pos, made);
        }
    }

    /** A pipe spilling into another fluid. */
    public static void spillCollision(World world, BlockPos pos, Fluid pipe, IBlockState present) {
        Fluid found = FluidBlocks.fluidOf(present);
        boolean source = FluidBlocks.isSource(present);
        IBlockState made = null;
        if (pipe == FluidRegistry.WATER && found == FluidRegistry.LAVA) {
            made = (source ? Blocks.OBSIDIAN : Blocks.COBBLESTONE).getDefaultState();
        } else if (pipe == FluidRegistry.LAVA) {
            made = found == FluidRegistry.WATER
                ? (source ? Blocks.STONE : Blocks.COBBLESTONE).getDefaultState()
                : AllFluids.lavaInteraction(found);
        } else if (found == FluidRegistry.LAVA && !source) {
            made = AllFluids.lavaInteraction(pipe);
        }
        if (made != null) {
            world.setBlockState(pos, made);
        }
    }
}
