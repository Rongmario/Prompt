/*
 * Copyright (c) 2026 Claude Fable 5.2 / Opus 5.5/5.6, Rongmario
 * SPDX-License-Identifier: MIT
 */

package zone.rong.prompt.selfcheck.world;

import net.minecraft.block.BlockRailBase;
import net.minecraft.entity.Entity;
import zone.rong.prompt.content.contraptions.mounted.CartAssembleRailType;
import zone.rong.prompt.content.contraptions.mounted.CartAssemblerBlock;
import zone.rong.prompt.content.contraptions.mounted.CartAssemblerBlockEntity;
import zone.rong.prompt.content.contraptions.mounted.ControllerCartAssemblerBlock;
import java.util.List;
import java.util.UUID;

import net.minecraft.entity.item.EntityMinecart;
import net.minecraft.entity.item.EntityMinecartEmpty;
import net.minecraft.init.Blocks;
import net.minecraft.util.math.BlockPos;
import net.minecraft.world.WorldServer;

import zone.rong.prompt.api.contraption.BlockMovementChecks;
import zone.rong.prompt.content.contraptions.minecart.CouplingHandler;
import zone.rong.prompt.content.contraptions.minecart.capability.CapabilityMinecartController;
import zone.rong.prompt.selfcheck.WorldCheck;

/** A chain with an unloaded cart takes no new coupling, and obsidian stays put. */
public class CouplingAndSettingsCheck implements WorldCheck {

    @Override
    public void build(WorldServer world, BlockPos plot) {}

    @Override
    public void read(WorldServer world, BlockPos plot, List<String> failures) {
        EntityMinecart first = new EntityMinecartEmpty(world, plot.getX() + 4.5, plot.getY() + 1,
            plot.getZ() + 4.5);
        EntityMinecart second = new EntityMinecartEmpty(world, plot.getX() + 8.5, plot.getY() + 1,
            plot.getZ() + 4.5);
        world.spawnEntity(first);
        world.spawnEntity(second);
        CapabilityMinecartController.tick(world);
        var controller = CapabilityMinecartController.getIfPresent(world, first.getUniqueID());
        if (controller == null) {
            failures.add("a spawned cart had no controller");
        } else {
            controller.coupleWith(true, UUID.randomUUID(), 4, true);
            if (CouplingHandler.tryToCoupleCarts(null, world, second.getEntityId(),
                first.getEntityId())) {
                failures.add("a chain with an unloaded cart was coupled to");
            }
        }
        first.setDead();
        second.setDead();

        this.checkControllerAssembler(world, plot.add(4, 1, 12), failures);

        BlockPos at = plot.add(12, 1, 12);
        world.setBlockState(at, Blocks.OBSIDIAN.getDefaultState());
        if (BlockMovementChecks.isMovementAllowed(world.getBlockState(at), world, at)) {
            failures.add("a contraption may move obsidian");
        }
        world.setBlockToAir(at);
    }

    private void checkControllerAssembler(WorldServer world, BlockPos pos, List<String> failures) {
        world.setBlockState(pos.down(), Blocks.STONE.getDefaultState());
        world.setBlockState(pos.east(), Blocks.REDSTONE_BLOCK.getDefaultState());
        for (boolean backwards : new boolean[] { false, true }) {
            world.setBlockState(pos, CartAssemblerBlock
                .stateFor(CartAssembleRailType.CONTROLLER_RAIL,
                    BlockRailBase.EnumRailDirection.NORTH_SOUTH)
                .withProperty(CartAssemblerBlock.POWERED, true)
                .withProperty(ControllerCartAssemblerBlock.BACKWARDS, backwards), 2);
            world.setBlockState(pos.up(), Blocks.PLANKS.getDefaultState(), 2);
            EntityMinecart cart = new EntityMinecartEmpty(world, pos.getX() + 0.5, pos.getY(),
                pos.getZ() + 0.5);
            world.spawnEntity(cart);
            for (int tick = 0; tick < 25; tick++) {
                ((CartAssemblerBlockEntity) world.getTileEntity(pos)).update();
            }
            ((CartAssemblerBlockEntity) world.getTileEntity(pos)).tryAssemble(cart);
            if (cart.getPassengers().isEmpty() || Math.signum(cart.motionZ) != (backwards ? 1 : -1)) {
                failures.add("a controller rail assembler, backwards " + backwards
                    + ", sent a cart off at " + cart.motionZ);
            }
            cart.getPassengers().forEach(Entity::setDead);
            cart.setDead();
        }
        world.setBlockToAir(pos);
        world.setBlockToAir(pos.east());
    }
}
