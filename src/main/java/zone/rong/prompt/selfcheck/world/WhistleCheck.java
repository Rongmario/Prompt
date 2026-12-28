/*
 * Copyright (c) 2026 Claude Fable 5.2 / Opus 5.5/5.6, Rongmario
 * SPDX-License-Identifier: MIT
 */

package zone.rong.prompt.selfcheck.world;

import java.util.List;

import net.minecraft.block.state.IBlockState;
import net.minecraft.entity.player.EntityPlayerMP;
import net.minecraft.init.Blocks;
import net.minecraft.item.ItemStack;
import net.minecraft.util.EnumFacing;
import net.minecraft.util.EnumHand;
import net.minecraft.util.math.BlockPos;
import net.minecraft.world.WorldServer;
import zone.rong.prompt.AllBlocks;
import zone.rong.prompt.content.contraptions.AssemblyException;
import zone.rong.prompt.content.kinetics.steamWhistle.WhistleBlock;
import zone.rong.prompt.content.kinetics.steamWhistle.WhistleBlockEntity;
import zone.rong.prompt.content.kinetics.steamWhistle.WhistleExtensionBlock;
import zone.rong.prompt.content.processing.burner.BlazeBurnerBlock;
import zone.rong.prompt.content.processing.burner.HeatLevel;
import zone.rong.prompt.content.trains.entity.ArrivalSoundQueue;
import zone.rong.prompt.content.trains.entity.CarriageContraption;
import zone.rong.prompt.foundation.advancement.AllAdvancements;
import zone.rong.prompt.selfcheck.WorldCheck;

/** A whistle on a warm tank sounds while powered, and each half block of extension lowers it. */
public final class WhistleCheck implements WorldCheck {

    @Override
    public void build(WorldServer world, BlockPos plot) {
        EntityPlayerMP player = world.getMinecraftServer().getPlayerList().getPlayers().get(0);
        BlockPos tank = plot.add(2, 1, 2);
        world.setBlockState(tank.down(), AllBlocks.BLAZE_BURNER.getDefaultState()
            .withProperty(BlazeBurnerBlock.HEAT_LEVEL, HeatLevel.SMOULDERING));
        world.setBlockState(tank, AllBlocks.FLUID_TANK.getDefaultState());

        BlockPos whistle = tank.east();
        ItemStack held = player.getHeldItemMainhand();
        ItemStack stack = new ItemStack(AllBlocks.STEAM_WHISTLE.get(), 2);
        player.setHeldItem(EnumHand.MAIN_HAND, stack);
        stack.onItemUse(player, world, tank, EnumHand.MAIN_HAND, EnumFacing.EAST, 1.0F, 0.5F, 0.5F);
        for (int i = 0; i < 3; i++) {
            AllBlocks.STEAM_WHISTLE.get().onBlockActivated(world, whistle, world.getBlockState(whistle), player,
                EnumHand.MAIN_HAND, EnumFacing.EAST, 1.0F, 0.5F, 0.5F);
        }
        player.setHeldItem(EnumHand.MAIN_HAND, held);
        world.setBlockState(whistle.east(), Blocks.REDSTONE_BLOCK.getDefaultState());
    }

    @Override
    public void read(WorldServer world, BlockPos plot, List<String> failures) {
        BlockPos tank = plot.add(2, 1, 2);
        BlockPos pos = tank.east();
        IBlockState state = world.getBlockState(pos);
        if (!(world.getTileEntity(pos) instanceof WhistleBlockEntity whistle)) {
            failures.add("a whistle used on the side of a tank left " + state);
            return;
        }
        if (!state.getValue(WhistleBlock.WALL) || state.getValue(WhistleBlock.FACING) != EnumFacing.WEST
            || !state.getValue(WhistleBlock.POWERED)) {
            failures.add("a powered whistle on the east of a tank is " + state);
        }
        if (!whistle.isSounding()) {
            failures.add("a powered whistle on a tank over a blaze burner is silent");
        }
        IBlockState lower = world.getBlockState(pos.up());
        IBlockState upper = world.getBlockState(pos.up(2));
        if (!isExtension(lower, WhistleExtensionBlock.Shape.DOUBLE_CONNECTED)
            || !isExtension(upper, WhistleExtensionBlock.Shape.SINGLE)) {
            failures.add("three clicks with a whistle built " + lower + " under " + upper);
        }
        if (whistle.getPitch() != 3) {
            failures.add("three half blocks of extension lower the note " + whistle.getPitch() + " steps");
        }
        EntityPlayerMP player = world.getMinecraftServer().getPlayerList().getPlayers().get(0);
        if (!AllAdvancements.STEAM_WHISTLE.isAlreadyAwardedTo(player)) {
            failures.add("a powered whistle the player placed earned them nothing");
        }

        checkSoundQueue(world, plot.add(6, 1, 6), failures);

        whistle.cycleSize();
        IBlockState resized = world.getBlockState(pos.up(2));
        if (!resized.getPropertyKeys().contains(WhistleBlock.SIZE)
            || resized.getValue(WhistleBlock.SIZE) != WhistleBlock.WhistleSize.LARGE) {
            failures.add("the top extension of a large whistle is " + resized);
        }
        world.setBlockToAir(tank);
        if (!world.isAirBlock(pos) || !world.isAirBlock(pos.up()) || !world.isAirBlock(pos.up(2))) {
            failures.add("a whistle stayed up without its tank: " + world.getBlockState(pos));
        }
    }

    /** A carriage lines up its note blocks and whistles from back to front, and keeps the order. */
    private static void checkSoundQueue(WorldServer world, BlockPos base, List<String> failures) {
        world.setBlockState(base, Blocks.SLIME_BLOCK.getDefaultState());
        world.setBlockState(base.west(), Blocks.NOTEBLOCK.getDefaultState());
        world.setBlockState(base.east(), Blocks.NOTEBLOCK.getDefaultState());
        world.setBlockState(base.up(), AllBlocks.FLUID_TANK.getDefaultState());
        world.setBlockState(base.up().east(), AllBlocks.STEAM_WHISTLE.getDefaultState()
            .withProperty(WhistleBlock.WALL, true)
            .withProperty(WhistleBlock.FACING, EnumFacing.WEST));

        CarriageContraption contraption = new CarriageContraption(EnumFacing.EAST);
        try {
            contraption.searchMovedStructure(world, base, null);
        } catch (AssemblyException exception) {
            failures.add("a carriage of note blocks did not assemble: " + exception.component);
            return;
        }
        ArrivalSoundQueue queue = new ArrivalSoundQueue();
        queue.read(contraption.soundQueue.write());
        if (queue.size() != 3 || queue.firstTick() == null || queue.firstTick() != -1 || queue.lastTick() != 1) {
            failures.add("two note blocks and a whistle queued " + queue.size() + " sounds from "
                + queue.firstTick() + " to " + queue.lastTick());
        }
        ArrivalSoundQueue.Whistle whistle = queue.firstWhistle(contraption.getBlocks());
        if (whistle == null || whistle.low() || whistle.semitones() != 0) {
            failures.add("the horn of a carriage with a medium whistle is " + whistle);
        }
    }

    private static boolean isExtension(IBlockState state, WhistleExtensionBlock.Shape shape) {
        return state.getBlock() instanceof WhistleExtensionBlock
            && state.getValue(WhistleExtensionBlock.SHAPE) == shape;
    }
}
