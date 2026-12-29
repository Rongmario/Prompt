/*
 * Copyright (c) 2026 Claude Fable 5.2 / Opus 5.5/5.6, Rongmario
 * SPDX-License-Identifier: MIT
 */

package zone.rong.prompt.selfcheck.world;

import java.util.List;

import net.minecraft.block.Block;
import net.minecraft.block.BlockLadder;
import net.minecraft.block.state.IBlockState;
import net.minecraft.init.Blocks;
import net.minecraft.item.ItemStack;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.util.EnumFacing;
import net.minecraft.util.EnumHand;
import net.minecraft.util.ResourceLocation;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Vec3d;
import net.minecraft.world.WorldServer;
import net.minecraftforge.common.ForgeHooks;
import net.minecraftforge.common.util.FakePlayer;
import net.minecraftforge.common.util.FakePlayerFactory;
import net.minecraftforge.fml.common.registry.ForgeRegistries;
import zone.rong.prompt.AllBlocks;
import zone.rong.prompt.Prompt;
import zone.rong.prompt.content.decoration.girder.BracketedBlockEntityBehaviour;
import zone.rong.prompt.content.decoration.girder.GirderBlock;
import zone.rong.prompt.content.decoration.palettes.ScaffoldBlock;
import zone.rong.prompt.content.fluids.pipes.FluidPipeBlock;
import zone.rong.prompt.content.fluids.pipes.FluidPipeBlockEntity;
import zone.rong.prompt.content.kinetics.base.RotatedPillarKineticBlock;
import zone.rong.prompt.content.kinetics.base.SimpleKineticBlockEntity;
import zone.rong.prompt.content.kinetics.simpleRelays.CogWheelBlock;
import zone.rong.prompt.content.kinetics.simpleRelays.ShaftBlock;
import zone.rong.prompt.selfcheck.WorldCheck;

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

        decoration(world, plot, player, failures);
    }

    /** The girder, the hanging ladder and the scaffold. */
    private static void decoration(WorldServer world, BlockPos plot, FakePlayer player, List<String> failures) {
        GirderBlock girder = AllBlocks.METAL_GIRDER.get();
        BlockPos beam = plot.add(10, 1, 8);
        world.setBlockState(beam, girder.placed(world, beam, EnumFacing.Axis.X));
        click(world, player, girder, beam, 0.9, 1.0, 0.5);
        IBlockState extended = world.getBlockState(beam.east()).getActualState(world, beam.east());
        if (extended.getBlock() != girder || !extended.getValue(GirderBlock.X)) {
            failures.add("clicking a beam with a girder did not extend it");
        }
        player.setHeldItem(EnumHand.MAIN_HAND, new ItemStack(AllBlocks.SHAFT.get()));
        girder.onBlockActivated(world, beam, world.getBlockState(beam), player, EnumHand.MAIN_HAND, EnumFacing.UP,
            0.5F, 1.0F, 0.5F);
        player.setHeldItem(EnumHand.MAIN_HAND, ItemStack.EMPTY);
        if (world.getBlockState(beam).getBlock() != AllBlocks.METAL_GIRDER_ENCASED_SHAFT.get()) {
            failures.add("a shaft did not run into a girder");
        }

        BlockPos relay = plot.add(14, 1, 2);
        world.setBlockState(relay, AllBlocks.SHAFT.getDefaultState());
        ItemStack bracket = new ItemStack(AllBlocks.METAL_BRACKET.get(), 2);
        player.setHeldItem(EnumHand.MAIN_HAND, bracket);
        bracket.onItemUse(player, world, relay, EnumHand.MAIN_HAND, EnumFacing.WEST, 0.0F, 0.5F, 0.5F);
        player.setHeldItem(EnumHand.MAIN_HAND, ItemStack.EMPTY);
        SimpleKineticBlockEntity bracketed = (SimpleKineticBlockEntity) world.getTileEntity(relay);
        if (bracketed.getBehaviour(BracketedBlockEntityBehaviour.TYPE).getBracket() == null
            || !bracketed.writeToNBT(new NBTTagCompound()).hasKey("Bracket") || bracket.getCount() != 1) {
            failures.add("a bracket did not go onto a shaft");
        }
        ((ShaftBlock) AllBlocks.SHAFT.get()).onWrenched(world.getBlockState(relay), world, relay, EnumFacing.UP,
            player);
        if (bracketed.getBehaviour(BracketedBlockEntityBehaviour.TYPE).getBracket() != null || world.getBlockState(relay).getBlock() != AllBlocks.SHAFT.get()) {
            failures.add("a wrench did not take the bracket off a shaft");
        }

        BlockPos pipe = plot.add(14, 1, 5);
        world.setBlockState(pipe.down(), Blocks.STONE.getDefaultState());
        world.setBlockState(pipe, AllBlocks.FLUID_PIPE.getDefaultState());
        world.setBlockState(pipe.east(), AllBlocks.FLUID_PIPE.getDefaultState());
        player.setHeldItem(EnumHand.MAIN_HAND, bracket);
        bracket.onItemUse(player, world, pipe, EnumHand.MAIN_HAND, EnumFacing.UP, 0.5F, 1.0F, 0.5F);
        player.setHeldItem(EnumHand.MAIN_HAND, ItemStack.EMPTY);
        world.setBlockState(pipe.south(), AllBlocks.FLUID_PIPE.getDefaultState());
        IBlockState held = world.getBlockState(pipe).getActualState(world, pipe);
        if (!((FluidPipeBlockEntity) world.getTileEntity(pipe)).isBracketed()
            || held.getValue(FluidPipeBlock.SOUTH) || !held.getValue(FluidPipeBlock.EAST)) {
            failures.add("a bracket did not hold a straight pipe to its line");
        }
        world.destroyBlock(pipe.south(), false);
        world.destroyBlock(pipe.east(), false);
        world.destroyBlock(pipe, false);

        Block ladder = ForgeRegistries.BLOCKS.getValue(new ResourceLocation(Prompt.ID, "brass_ladder"));
        BlockPos wall = plot.add(12, 2, 11);
        world.setBlockState(wall, Blocks.STONE.getDefaultState());
        world.setBlockState(wall.south(), ladder.getDefaultState()
            .withProperty(BlockLadder.FACING, EnumFacing.SOUTH));
        player.rotationPitch = 45;
        world.setBlockToAir(wall.south().down());
        click(world, player, ladder, wall.south(), 0.5, 0.5, 0.5);
        world.notifyNeighborsOfStateChange(wall.south().down(), Blocks.AIR, false);
        if (world.getBlockState(wall.south().down()).getBlock() != ladder) {
            failures.add("a ladder did not hang from the one above");
        }

        Block scaffold = ForgeRegistries.BLOCKS.getValue(new ResourceLocation(Prompt.ID, "brass_scaffolding"));
        BlockPos column = plot.add(3, 1, 12);
        world.setBlockState(column, scaffold.getDefaultState());
        click(world, player, scaffold, column, 0.5, 0.5, 0.5, EnumFacing.NORTH);
        if (world.getBlockState(column.up()).getBlock() != scaffold
            || world.getBlockState(column.up()).getActualState(world, column.up()).getValue(ScaffoldBlock.BOTTOM)) {
            failures.add("scaffolding did not grow a supported block on top");
        }
    }

    private static ItemStack click(WorldServer world, FakePlayer player, Block block, BlockPos pos, double x,
                                   double y, double z) {
        return click(world, player, block, pos, x, y, z, EnumFacing.UP);
    }

    private static ItemStack click(WorldServer world, FakePlayer player, Block block, BlockPos pos, double x,
                                   double y, double z, EnumFacing face) {
        ItemStack held = new ItemStack(block, 4);
        player.setHeldItem(EnumHand.MAIN_HAND, held);
        ForgeHooks.onRightClickBlock(player, EnumHand.MAIN_HAND, pos, face,
            new Vec3d(pos).add(x, y, z));
        player.setHeldItem(EnumHand.MAIN_HAND, ItemStack.EMPTY);
        return held;
    }
}
