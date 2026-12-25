/*
 * Copyright (c) 2026 Claude Fable 5.2 / Opus 5.5/5.6, Rongmario
 * SPDX-License-Identifier: MIT
 */

package zone.rong.prompt;

import org.jspecify.annotations.Nullable;
import net.minecraft.block.state.IBlockState;
import net.minecraft.block.Block;
import net.minecraft.block.material.Material;
import net.minecraft.init.Blocks;
import net.minecraft.util.EnumFacing;
import net.minecraft.util.ResourceLocation;
import net.minecraft.util.math.BlockPos;
import net.minecraft.world.World;
import net.minecraftforge.event.world.BlockEvent;
import net.minecraftforge.fluids.BlockFluidClassic;
import net.minecraftforge.fluids.Fluid;
import net.minecraftforge.fluids.FluidRegistry;
import net.minecraftforge.fluids.UniversalBucket;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.fml.common.eventhandler.SubscribeEvent;
import zone.rong.prompt.content.fluids.potion.PotionFluid;
import zone.rong.prompt.backport.block.BlockProperties;

/**
 * Create's own fluids. Honey and chocolate are thick and slow, and can be poured into the world.
 * Tea and milk only ever sit in tanks and pipes.
 */
@Mod.EventBusSubscriber(modid = Prompt.ID)
public final class AllFluids {

    public static final Fluid HONEY = withBucket(fluid("honey", 0xFFF2A317, 1400, 2000));

    public static final Fluid CHOCOLATE = withBucket(fluid("chocolate", 0xFF68300D, 1400, 1500));

    public static final Fluid TEA = fluid("tea", 0xFFFFFFFF, 1000, 1000);

    /** Forge empties and fills the vanilla milk bucket once a fluid of this name exists. */
    public static final Fluid MILK = fluid("milk", 0xFFFFFFFF, 1024, 1024);

    /** Carries its effects in the stack's data, and only ever sits in tanks and pipes. */
    public static final Fluid POTION = register(new PotionFluid().setUnlocalizedName(Prompt.ID + ".potion"));

    private AllFluids() {}

    private static Fluid fluid(String name, int colour, int density, int viscosity) {
        Fluid fluid = new Fluid(name,
            new ResourceLocation(Prompt.ID, "fluid/" + name + "_still"),
            new ResourceLocation(Prompt.ID, "fluid/" + name + "_flow"))
            .setDensity(density)
            .setViscosity(viscosity)
            .setColor(colour)
            .setUnlocalizedName(Prompt.ID + "." + name);
        return register(fluid);
    }

    private static Fluid register(Fluid fluid) {
        FluidRegistry.registerFluid(fluid);
        return fluid;
    }

    private static Fluid withBucket(Fluid fluid) {
        FluidRegistry.addBucketForFluid(fluid);
        return fluid;
    }

    /** The stone that lava meeting this fluid leaves, or null where it leaves none of Prompt's. */
    public static @Nullable IBlockState lavaInteraction(Fluid fluid) {
        String stone = fluid == HONEY ? "limestone" : fluid == CHOCOLATE ? "scoria" : null;
        return stone == null ? null
            : Block.REGISTRY.getObject(new ResourceLocation(Prompt.ID, stone)).getDefaultState();
    }

    /** Honey turns flowing lava to limestone and chocolate turns it to scoria. */
    @SubscribeEvent
    public static void onLavaMixes(BlockEvent.FluidPlaceBlockEvent event) {
        World world = event.getWorld();
        BlockPos pos = event.getPos();
        Block made = event.getNewState().getBlock();
        FluidBlock mixed = null;
        if (made == Blocks.STONE) {
            // Lava that falls onto the fluid takes its place.
            mixed = world.getBlockState(pos).getBlock() instanceof FluidBlock block ? block : null;
        } else if (made == Blocks.COBBLESTONE) {
            for (EnumFacing side : EnumFacing.VALUES) {
                if (side != EnumFacing.DOWN
                    && world.getBlockState(pos.offset(side)).getBlock() instanceof FluidBlock block) {
                    mixed = block;
                }
            }
        }
        if (mixed != null) {
            event.setNewState(lavaInteraction(mixed.getFluid()));
        }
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
