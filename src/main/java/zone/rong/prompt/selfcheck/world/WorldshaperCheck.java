/*
 * Copyright (c) 2026 Claude Fable 5.2 / Opus 5.5/5.6, Rongmario
 * SPDX-License-Identifier: MIT
 */

package zone.rong.prompt.selfcheck.world;

import java.util.List;
import net.minecraft.init.Blocks;
import net.minecraft.util.EnumFacing;
import net.minecraft.util.math.BlockPos;
import net.minecraft.world.WorldServer;
import zone.rong.prompt.content.equipment.zapper.terrainzapper.PlacementPattern;
import zone.rong.prompt.content.equipment.zapper.terrainzapper.TerrainBrush;
import zone.rong.prompt.content.equipment.zapper.terrainzapper.TerrainTool;
import zone.rong.prompt.selfcheck.WorldCheck;

/** The worldshaper's shapes, the brushes that follow terrain, its patterns and flattening. */
public class WorldshaperCheck implements WorldCheck {

    @Override
    public void build(WorldServer world, BlockPos plot) {
        for (int x = 0; x < 16; x++) {
            for (int z = 0; z < 16; z++) {
                world.setBlockState(plot.add(x, 0, z), Blocks.STONE.getDefaultState());
            }
        }
        // A spike for the flatten tool to take down.
        for (int y = 1; y <= 3; y++) {
            world.setBlockState(plot.add(12, y, 12), Blocks.STONE.getDefaultState());
        }
    }

    @Override
    public void read(WorldServer world, BlockPos plot, List<String> failures) {
        int cuboid = TerrainBrush.CUBOID.gather(world, plot, EnumFacing.UP, new int[] { 4, 2, 3 },
            TerrainTool.FILL).size();
        if (cuboid != 24) {
            failures.add("a 4 by 2 by 3 cuboid held " + cuboid + " blocks");
        }

        BlockPos floor = plot.add(3, 0, 3);
        world.setBlockState(floor.east(), Blocks.DIRT.getDefaultState());
        List<BlockPos> same = TerrainBrush.SURFACE.gather(world, floor, EnumFacing.UP,
            new int[] { 2, 1, 1 }, TerrainTool.REPLACE);
        if (same.size() != 8 || same.contains(floor.east())) {
            failures.add("a surface search found " + same.size() + " blocks around a dirt block");
        }
        List<BlockPos> under = TerrainBrush.SURFACE.gather(world, floor, EnumFacing.UP,
            new int[] { 2, 1, 1 }, TerrainTool.OVERLAY);
        TerrainTool.OVERLAY.apply(world, under, EnumFacing.UP, Blocks.GLASS.getDefaultState(),
            null);
        if (world.getBlockState(floor.up()).getBlock() != Blocks.GLASS
            || world.getBlockState(floor.east().up()).getBlock() == Blocks.GLASS) {
            failures.add("an overlay did not cover only the surface it was aimed at");
        }

        List<BlockPos> half = TerrainBrush.CUBOID.gather(world, plot, EnumFacing.UP,
            new int[] { 4, 1, 4 }, TerrainTool.FILL);
        PlacementPattern.CHECKERED.apply(half, world.rand);
        if (half.size() != 8) {
            failures.add("a checkered pattern kept " + half.size() + " of 16 blocks");
        }

        BlockPos spike = plot.add(12, 1, 12);
        TerrainTool.FLATTEN.apply(world, TerrainBrush.CUBOID.gather(world, spike, EnumFacing.UP,
            new int[] { 7, 7, 7 }, TerrainTool.FLATTEN), EnumFacing.UP,
            Blocks.STONE.getDefaultState(), null);
        if (!world.isAirBlock(spike.up(2)) || world.isAirBlock(spike.down())) {
            failures.add("flattening did not level a spike onto its floor");
        }
    }
}
