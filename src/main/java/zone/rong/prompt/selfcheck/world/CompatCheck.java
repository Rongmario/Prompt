/*
 * Copyright (c) 2026 Claude Fable 5.2 / Opus 5.5/5.6, Rongmario
 * SPDX-License-Identifier: MIT
 */

package zone.rong.prompt.selfcheck.world;

import java.util.List;

import net.minecraft.block.Block;
import net.minecraft.util.ResourceLocation;
import net.minecraft.util.math.BlockPos;
import net.minecraft.world.WorldServer;
import net.minecraftforge.fluids.FluidRegistry;
import net.minecraftforge.fluids.FluidStack;
import net.minecraftforge.fml.common.Loader;
import net.minecraftforge.fml.common.registry.ForgeRegistries;
import zone.rong.prompt.AllBlocks;
import zone.rong.prompt.content.fluids.spout.SpoutBlockEntity;
import zone.rong.prompt.content.processing.recipe.ProcessingRecipes;
import zone.rong.prompt.selfcheck.WorldCheck;

/** What Prompt does for other mods. Each part is skipped without its mod, see {@code -Pcompatmods}. */
public final class CompatCheck implements WorldCheck {

    @Override
    public void build(WorldServer world, BlockPos plot) {
        if (Loader.isModLoaded("tconstruct")) {
            // The basin, which needs no cast to take iron.
            Block casting = ForgeRegistries.BLOCKS.getValue(new ResourceLocation("tconstruct", "casting"));
            world.setBlockState(plot, casting.getStateFromMeta(1));
            world.setBlockState(plot.up(2), AllBlocks.SPOUT.getDefaultState());
            SpoutBlockEntity spout = (SpoutBlockEntity) world.getTileEntity(plot.up(2));
            spout.getTank().getPrimaryHandler().fill(new FluidStack(FluidRegistry.getFluid("iron"), 1000), true);
        }
    }

    @Override
    public void read(WorldServer world, BlockPos plot, List<String> failures) {
        if (Loader.isModLoaded("tconstruct")) {
            SpoutBlockEntity spout = (SpoutBlockEntity) world.getTileEntity(plot.up(2));
            for (int tick = 0; tick < 40; tick++) {
                spout.tick();
            }
            if (spout.getTank().getPrimaryHandler().getFluidAmount() != 0) {
                failures.add("a spout poured nothing into a casting basin");
            }
        }
        expect(failures, "immersiveengineering", ProcessingRecipes.FILLING, "prompt:filling/treated_wood");
        expect(failures, "appliedenergistics2", ProcessingRecipes.MIXING, "prompt:mixing/fluix_crystal");
        expect(failures, "aether_legacy", ProcessingRecipes.CRUSHING, "prompt:crushing/zanite_ore");
    }

    private static void expect(List<String> failures, String mod, ProcessingRecipes machine, String recipe) {
        if (Loader.isModLoaded(mod) && ProcessingRecipes.get(new ResourceLocation(recipe)) == null) {
            failures.add("with " + mod + " there is no " + recipe);
        }
    }
}
