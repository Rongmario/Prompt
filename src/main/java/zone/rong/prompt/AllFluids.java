/*
 * Copyright (c) 2026 Rongmario
 * SPDX-License-Identifier: LGPL-3.0-only
 */

package zone.rong.prompt;

import net.minecraft.block.material.Material;
import net.minecraft.util.ResourceLocation;
import net.minecraftforge.fluids.BlockFluidClassic;
import net.minecraftforge.fluids.Fluid;
import net.minecraftforge.fluids.FluidRegistry;
import net.minecraftforge.fluids.UniversalBucket;
import zone.rong.prompt.backport.block.BlockProperties;

/**
 * Create's own fluids. Honey and chocolate are thick and slow, and both pour from the spout and
 * ride the pipes like any other fluid.
 */
public final class AllFluids {

    public static final Fluid HONEY = fluid("honey", 0xFFF2A317, 1400, 2000);

    public static final Fluid CHOCOLATE = fluid("chocolate", 0xFF68300D, 1400, 1500);

    private AllFluids() {}

    private static Fluid fluid(String name, int colour, int density, int viscosity) {
        Fluid fluid = new Fluid(name,
            new ResourceLocation(Prompt.NAMESPACE, "fluid/" + name + "_still"),
            new ResourceLocation(Prompt.NAMESPACE, "fluid/" + name + "_flow"))
            .setDensity(density)
            .setViscosity(viscosity)
            .setColor(colour)
            .setUnlocalizedName(Prompt.NAMESPACE + "." + name);
        FluidRegistry.registerFluid(fluid);
        FluidRegistry.addBucketForFluid(fluid);
        return fluid;
    }

    /** The flowing block for a fluid, registered alongside Prompt's blocks. */
    public static class FluidBlock extends BlockFluidClassic {

        public FluidBlock(BlockProperties properties, Fluid fluid) {
            super(fluid, Material.WATER);
            properties.applyTo(this);
            // Create's drops two of its eight levels a block, so it reaches half as far as water.
            this.setQuantaPerBlock(4);
            this.setTickRate(25);
        }
    }
}
