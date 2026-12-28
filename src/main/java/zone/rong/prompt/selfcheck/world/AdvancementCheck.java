/*
 * Copyright (c) 2026 Claude Fable 5.2 / Opus 5.5/5.6, Rongmario
 * SPDX-License-Identifier: MIT
 */

package zone.rong.prompt.selfcheck.world;

import java.util.List;
import java.util.stream.StreamSupport;

import net.minecraft.advancements.AdvancementManager;
import net.minecraft.entity.player.EntityPlayerMP;
import net.minecraft.init.Items;
import net.minecraft.item.ItemStack;
import net.minecraft.util.EnumFacing;
import net.minecraft.util.EnumHand;
import net.minecraft.util.math.BlockPos;
import net.minecraft.world.WorldServer;
import zone.rong.prompt.AllBlocks;
import zone.rong.prompt.Prompt;
import zone.rong.prompt.content.kinetics.base.DirectionalKineticBlock;
import zone.rong.prompt.content.kinetics.millstone.MillstoneBlockEntity;
import zone.rong.prompt.content.kinetics.motor.CreativeMotorBlockEntity;
import zone.rong.prompt.foundation.advancement.AllAdvancements;
import zone.rong.prompt.selfcheck.WorldCheck;

/**
 * Every advancement loads, and a millstone the player places earns theirs once it grinds.
 */
public final class AdvancementCheck implements WorldCheck {

    private static final int FILES = 100;

    @Override
    public void build(WorldServer world, BlockPos plot) {
        EntityPlayerMP player = world.getMinecraftServer().getPlayerList().getPlayers().get(0);
        BlockPos motor = plot.add(2, 0, 2);
        world.setBlockState(motor, AllBlocks.CREATIVE_MOTOR.getDefaultState()
            .withProperty(DirectionalKineticBlock.FACING, EnumFacing.UP));

        ItemStack held = player.getHeldItemMainhand();
        ItemStack stack = new ItemStack(AllBlocks.MILLSTONE.get());
        player.setHeldItem(EnumHand.MAIN_HAND, stack);
        stack.onItemUse(player, world, motor, EnumHand.MAIN_HAND, EnumFacing.UP, 0.5F, 1.0F, 0.5F);
        player.setHeldItem(EnumHand.MAIN_HAND, held);

        // Fast enough that the grinding is done well before the plot is read.
        ((CreativeMotorBlockEntity) world.getTileEntity(motor)).setGeneratedSpeed(64);
        if (world.getTileEntity(motor.up()) instanceof MillstoneBlockEntity millstone) {
            millstone.inputInv.setStackInSlot(0, new ItemStack(Items.WHEAT, 4));
        }
    }

    @Override
    public void read(WorldServer world, BlockPos plot, List<String> failures) {
        AdvancementManager manager = world.getMinecraftServer().getAdvancementManager();
        for (AllAdvancements advancement : AllAdvancements.values()) {
            if (manager.getAdvancement(advancement.id()) == null) {
                failures.add("the advancement " + advancement.id() + " did not load");
            }
        }
        long loaded = StreamSupport.stream(manager.getAdvancements().spliterator(), false)
            .filter(advancement -> advancement.getId().getNamespace().equals(Prompt.ID))
            .count();
        if (loaded != FILES) {
            failures.add(loaded + " of " + FILES + " advancements loaded");
        }
        EntityPlayerMP player = world.getMinecraftServer().getPlayerList().getPlayers().get(0);
        if (!AllAdvancements.MILLSTONE.isAlreadyAwardedTo(player)) {
            failures.add("a millstone the player placed ground wheat and earned them nothing");
        }
    }
}
