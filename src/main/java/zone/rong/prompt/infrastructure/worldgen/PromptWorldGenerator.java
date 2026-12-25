/*
 * Copyright (c) 2026 Claude Fable 5.2 / Opus 5.5/5.6, Rongmario
 * SPDX-License-Identifier: MIT
 */

package zone.rong.prompt.infrastructure.worldgen;

import java.util.List;
import java.util.Random;

import net.minecraft.block.BlockStone;
import net.minecraft.block.state.IBlockState;
import net.minecraft.init.Blocks;
import net.minecraft.util.math.BlockPos;
import net.minecraft.world.DimensionType;
import net.minecraft.world.World;
import net.minecraft.world.chunk.IChunkProvider;
import net.minecraft.world.gen.IChunkGenerator;
import net.minecraft.world.gen.feature.WorldGenMinable;
import net.minecraftforge.fml.common.IWorldGenerator;
import zone.rong.prompt.AllBlocks;
import zone.rong.prompt.infrastructure.config.WorldgenConfig;
import zone.rong.prompt.infrastructure.worldgen.LayeredStoneGenerator.Layer;

/**
 * Zinc ore, copper ore and the layered pockets of stone.
 *
 * <p>Create spreads its veins down to height -63. A 1.12.2 world ends at 0, so the counts here keep
 * the number of veins that Create has above that.
 */
public class PromptWorldGenerator implements IWorldGenerator {

    private static final int LAYERED_CHANCE = 18;

    private static final IBlockState ANDESITE = stone(BlockStone.EnumType.ANDESITE);
    private static final IBlockState DIORITE = stone(BlockStone.EnumType.DIORITE);
    private static final IBlockState CALCITE = raw("calcite");
    private static final IBlockState DEEPSLATE = raw("deepslate");
    private static final IBlockState TUFF = raw("tuff");

    private static final List<List<Layer>> OVERWORLD = List.of(
        List.of(new Layer(2, 2, 5, raw("crimsite")), new Layer(2, 2, 3, TUFF, DEEPSLATE),
            new Layer(1, 1, 2, raw("limestone"))),
        List.of(new Layer(2, 2, 5, raw("asurine")), new Layer(2, 2, 3, TUFF, DEEPSLATE),
            new Layer(1, 1, 2, CALCITE)),
        List.of(new Layer(2, 2, 5, raw("ochrum")), new Layer(2, 2, 3, TUFF, DEEPSLATE),
            new Layer(2, 1, 2, raw("dripstone_block"))),
        List.of(new Layer(4, 2, 5, raw("veridium")), new Layer(4, 2, 3, TUFF, ANDESITE)),
        List.of(new Layer(2, 2, 5, raw("scoria")), new Layer(3, 2, 3, TUFF, ANDESITE),
            new Layer(1, 1, 2, DIORITE)),
        List.of(new Layer(1, 1, 1, Blocks.STONE.getDefaultState()), new Layer(2, 1, 1, CALCITE),
            new Layer(1, 1, 1, DIORITE), new Layer(2, 2, 4, raw("limestone"))));

    private static final IBlockState NETHERRACK = Blocks.NETHERRACK.getDefaultState();

    private static final List<List<Layer>> NETHER = List.of(
        List.of(new Layer(1, 1, 1, NETHERRACK), new Layer(2, 2, 5, raw("scoria"))),
        List.of(new Layer(4, 1, 1, NETHERRACK), new Layer(8, 2, 5, raw("scorchia")),
            new Layer(4, 1, 3, Blocks.SOUL_SAND.getDefaultState()),
            new Layer(1, 1, 1, Blocks.MAGMA.getDefaultState())));

    private final WorldGenMinable zinc = new WorldGenMinable(AllBlocks.ZINC_ORE.getDefaultState(), 12);
    private final WorldGenMinable copper = new WorldGenMinable(AllBlocks.COPPER_ORE.getDefaultState(), 10);
    private final LayeredStoneGenerator overworldLayers =
        new LayeredStoneGenerator(OVERWORLD, PromptWorldGenerator::isNaturalStone);
    private final LayeredStoneGenerator netherLayers =
        new LayeredStoneGenerator(NETHER, state -> state.getBlock() == Blocks.NETHERRACK);

    @Override
    public void generate(Random random, int chunkX, int chunkZ, World world, IChunkGenerator generator,
                         IChunkProvider provider) {
        if (WorldgenConfig.DISABLE_WORLD_GEN) {
            return;
        }
        BlockPos corner = new BlockPos(chunkX * 16, 0, chunkZ * 16);
        if (world.provider.getDimensionType() == DimensionType.NETHER) {
            if (random.nextInt(LAYERED_CHANCE) == 0) {
                this.netherLayers.generate(world, random, corner.add(16, 40 + random.nextInt(51), 16));
            }
        } else if (world.provider.isSurfaceWorld()) {
            // The layers come first, so that they do not swallow the ores.
            if (random.nextInt(LAYERED_CHANCE) == 0) {
                this.overworldLayers.generate(world, random, corner.add(16, 1 + random.nextInt(70), 16));
            }
            scatter(this.zinc, world, random, corner, 4, 1, 70);
            scatter(this.copper, world, random, corner, WorldgenConfig.COPPER_VEINS_PER_CHUNK, 30, 90);
        }
    }

    private static void scatter(WorldGenMinable vein, World world, Random random, BlockPos corner, int count,
                                int minY, int maxY) {
        for (int index = 0; index < count; index++) {
            vein.generate(world, random, corner.add(random.nextInt(16),
                minY + random.nextInt(maxY - minY + 1), random.nextInt(16)));
        }
    }

    private static boolean isNaturalStone(IBlockState state) {
        return state.getBlock() == Blocks.STONE && state.getValue(BlockStone.VARIANT).isNatural();
    }

    private static IBlockState stone(BlockStone.EnumType type) {
        return Blocks.STONE.getDefaultState().withProperty(BlockStone.VARIANT, type);
    }

    private static IBlockState raw(String name) {
        return AllBlocks.rawStone(name).getDefaultState();
    }
}
