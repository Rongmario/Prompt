/*
 * Copyright (c) 2026 Claude Fable 5.2 / Opus 5.5/5.6, Rongmario
 * SPDX-License-Identifier: MIT
 */

package zone.rong.prompt.selfcheck.world;

import net.minecraft.block.Block;
import net.minecraft.block.state.IBlockState;
import net.minecraft.init.Blocks;
import net.minecraft.item.ItemStack;
import net.minecraft.util.EnumFacing;
import net.minecraft.util.EnumHand;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Vec3d;
import net.minecraft.world.WorldServer;
import net.minecraftforge.common.ForgeHooks;
import net.minecraftforge.common.util.FakePlayer;
import net.minecraftforge.common.util.FakePlayerFactory;
import zone.rong.prompt.AllBlocks;
import zone.rong.prompt.content.kinetics.base.RotatedPillarKineticBlock;
import zone.rong.prompt.content.kinetics.simpleRelays.CogWheelBlock;
import zone.rong.prompt.selfcheck.WorldCheck;

import java.util.List;

/** Clicking a block with its own kind, through the placement helpers. */
public class PlacementCheck implements WorldCheck {

    @Override
    public void build(WorldServer world, BlockPos plot) {
        for (int x = 0; x < 16; x++) {
            for (int z = 0; z < 16; z++) {
                world.setBlockState(plot.add(x, 0, z), Blocks.STONE.getDefaultState());
            }
        }
    }

    @Override
    public void read(WorldServer world, BlockPos plot, List<String> failures) {
        FakePlayer player = FakePlayerFactory.getMinecraft(world);
        player.setPosition(plot.getX(), plot.getY() + 2, plot.getZ());

        IBlockState shaft = AllBlocks.SHAFT.getDefaultState()
            .withProperty(RotatedPillarKineticBlock.AXIS, EnumFacing.Axis.X);
        for (int x = 1; x <= 5; x++) {
            world.setBlockState(plot.add(x, 1, 1), shaft);
        }
        ItemStack held = click(world, player, AllBlocks.SHAFT.get(), plot.add(1, 1, 1), 0.75, 1.0, 0.5);
        if (world.getBlockState(plot.add(6, 1, 1)) != shaft || held.getCount() != 3) {
            failures.add("clicking a line of shafts did not extend it by one and use one item");
        }

        IBlockState cog = AllBlocks.COGWHEEL.getDefaultState();
        world.setBlockState(plot.add(2, 1, 4), cog);
        click(world, player, AllBlocks.COGWHEEL.get(), plot.add(2, 1, 4), 0.95, 0.5, 0.5);
        if (world.getBlockState(plot.add(3, 1, 4)) != cog) {
            failures.add("a small cogwheel did not go beside the one clicked");
        }

        world.setBlockState(plot.add(7, 1, 4), cog);
        click(world, player, AllBlocks.LARGE_COGWHEEL.get(), plot.add(7, 1, 4), 0.95, 0.5, 0.8);
        if (world.getBlockState(plot.add(8, 1, 5)).getBlock() != AllBlocks.LARGE_COGWHEEL.get()) {
            failures.add("a large cogwheel did not mesh diagonally with a small one");
        }

        world.setBlockState(plot.add(12, 1, 4), AllBlocks.LARGE_COGWHEEL.getDefaultState());
        if (CogWheelBlock.isValidPosition(true, world, plot.add(13, 1, 4), EnumFacing.Axis.Y)) {
            failures.add("two large cogwheels may stand side by side");
        }

        IBlockState pole = AllBlocks.PISTON_EXTENSION_POLE.getDefaultState();
        for (int z = 7; z <= 9; z++) {
            world.setBlockState(plot.add(2, 1, z), pole.getBlock().getStateFromMeta(EnumFacing.SOUTH.getIndex()));
        }
        click(world, player, pole.getBlock(), plot.add(2, 1, 7), 0.5, 1.0, 0.75);
        if (world.getBlockState(plot.add(2, 1, 10)) != world.getBlockState(plot.add(2, 1, 9))) {
            failures.add("clicking a run of piston poles did not extend it");
        }

        IBlockState sail = AllBlocks.SAIL.getDefaultState();
        world.setBlockState(plot.add(6, 1, 8), sail);
        click(world, player, sail.getBlock(), plot.add(6, 1, 8), 0.9, 1.0, 0.5);
        if (world.getBlockState(plot.add(7, 1, 8)) != sail) {
            failures.add("a sail did not go beside the one clicked");
        }
    }

    private static ItemStack click(WorldServer world, FakePlayer player, Block block, BlockPos pos, double x,
                                   double y, double z) {
        ItemStack held = new ItemStack(block, 4);
        player.setHeldItem(EnumHand.MAIN_HAND, held);
        ForgeHooks.onRightClickBlock(player, EnumHand.MAIN_HAND, pos, EnumFacing.UP,
            new Vec3d(pos).add(x, y, z));
        player.setHeldItem(EnumHand.MAIN_HAND, ItemStack.EMPTY);
        return held;
    }
}
