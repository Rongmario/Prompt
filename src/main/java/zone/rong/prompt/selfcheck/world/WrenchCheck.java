/*
 * Copyright (c) 2026 Claude Fable 5.2 / Opus 5.5/5.6, Rongmario
 * SPDX-License-Identifier: MIT
 */

package zone.rong.prompt.selfcheck.world;

import java.util.List;

import net.minecraft.block.Block;
import net.minecraft.block.BlockRailBase;
import net.minecraft.block.state.IBlockState;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.entity.player.EntityPlayerMP;
import net.minecraft.init.Blocks;
import net.minecraft.item.ItemStack;
import net.minecraft.util.EnumFacing;
import net.minecraft.util.math.BlockPos;
import net.minecraft.world.GameType;
import net.minecraft.world.WorldServer;

import zone.rong.prompt.AllBlocks;
import zone.rong.prompt.content.contraptions.mounted.CartAssembleRailType;
import zone.rong.prompt.content.contraptions.mounted.CartAssemblerBlock;
import zone.rong.prompt.content.equipment.wrench.IWrenchable;
import zone.rong.prompt.selfcheck.WorldCheck;

/** A sneaking wrench takes a contraption block back, and a plain one never breaks a mover. */
public class WrenchCheck implements WorldCheck {

    @Override
    public void build(WorldServer world, BlockPos plot) {}

    @Override
    public void read(WorldServer world, BlockPos plot, List<String> failures) {
        BlockPos at = plot.add(4, 2, 4);
        // The break event answers a player's connection, so the client's own player wrenches.
        EntityPlayerMP player = (EntityPlayerMP) world.playerEntities.get(0);
        GameType before = player.interactionManager.getGameType();
        player.setGameType(GameType.SURVIVAL);
        player.inventory.clear();
        world.setBlockState(at.down(), Blocks.STONE.getDefaultState(), 2);

        List<Block> blocks = List.of(AllBlocks.LINEAR_CHASSIS.get(), AllBlocks.RADIAL_CHASSIS.get(),
            AllBlocks.STICKER.get(), AllBlocks.SAIL.get(), AllBlocks.PISTON_EXTENSION_POLE.get(),
            AllBlocks.MECHANICAL_HARVESTER.get(), AllBlocks.MECHANICAL_PLOUGH.get(),
            AllBlocks.CONTROLS.get());
        for (Block block : blocks) {
            world.setBlockState(at, block.getDefaultState(), 2);
            if (!(block instanceof IWrenchable wrenchable)) {
                failures.add(block.getRegistryName() + " does not take a wrench");
                continue;
            }
            for (EnumFacing face : EnumFacing.VALUES) {
                wrenchable.onWrenched(world.getBlockState(at), world, at, face, player);
            }
            wrenchable.onSneakWrenched(world.getBlockState(at), world, at, player);
            expectHeld(player, block, failures);
            world.setBlockToAir(at);
        }

        IBlockState assembler = CartAssemblerBlock.stateFor(CartAssembleRailType.REGULAR,
            BlockRailBase.EnumRailDirection.NORTH_SOUTH);
        world.setBlockState(at, assembler, 2);
        ((IWrenchable) assembler.getBlock())
            .onSneakWrenched(world.getBlockState(at), world, at, player);
        expectHeld(player, AllBlocks.CART_ASSEMBLER.get(), failures);
        if (world.getBlockState(at).getBlock() != Blocks.RAIL) {
            failures.add("a wrenched cart assembler left " + world.getBlockState(at));
        }
        world.setBlockToAir(at);
        player.setGameType(before);
    }

    private static void expectHeld(EntityPlayer player, Block block, List<String> failures) {
        boolean held = player.inventory.mainInventory.stream()
            .map(ItemStack::getItem)
            .anyMatch(item -> Block.getBlockFromItem(item) == block);
        if (!held) {
            failures.add("sneak-wrenching " + block.getRegistryName() + " gave nothing back");
        }
        player.inventory.clear();
    }
}
