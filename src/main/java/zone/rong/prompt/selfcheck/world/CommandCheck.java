/*
 * Copyright (c) 2026 Claude Fable 5.2 / Opus 5.5/5.6, Rongmario
 * SPDX-License-Identifier: MIT
 */

package zone.rong.prompt.selfcheck.world;

import java.util.List;

import net.minecraft.entity.item.EntityMinecartEmpty;
import net.minecraft.init.Blocks;
import net.minecraft.server.MinecraftServer;
import net.minecraft.tileentity.TileEntityCommandBlock;
import net.minecraft.util.math.BlockPos;
import net.minecraft.world.WorldServer;
import zone.rong.prompt.content.contraptions.glue.SuperGlueEntity;
import zone.rong.prompt.content.contraptions.minecart.capability.CapabilityMinecartController;
import zone.rong.prompt.content.contraptions.minecart.capability.MinecartController;
import zone.rong.prompt.selfcheck.WorldCheck;

/** The commands that change the world do what they say. */
public final class CommandCheck implements WorldCheck {

    private EntityMinecartEmpty first;
    private EntityMinecartEmpty second;

    /** The carts stand a few ticks before they are coupled, as the world only knows them by then. */
    @Override
    public void build(WorldServer world, BlockPos plot) {
        BlockPos rail = plot.up(4);
        for (int x = 0; x < 5; x++) {
            world.setBlockState(rail.add(x, 0, 0), Blocks.STONE.getDefaultState(), 2);
        }
        this.first = new EntityMinecartEmpty(world, rail.getX() + 0.5, rail.getY() + 1, rail.getZ() + 0.5);
        this.second = new EntityMinecartEmpty(world, this.first.posX + 3, this.first.posY, this.first.posZ);
        world.spawnEntity(this.first);
        world.spawnEntity(this.second);
    }

    @Override
    public void read(WorldServer world, BlockPos plot, List<String> failures) {
        MinecraftServer server = world.getMinecraftServer();
        BlockPos source = plot.up(2);
        BlockPos copy = source.south(3);
        world.setBlockState(source, Blocks.STONE.getDefaultState(), 2);
        world.setBlockState(source.east(), Blocks.COMMAND_BLOCK.getDefaultState(), 2);
        ((TileEntityCommandBlock) world.getTileEntity(source.east())).getCommandBlockLogic().setCommand("say left");

        run(server, "create util replaceInCommandBlocks " + at(source) + at(source.east()) + "left right");
        run(server, "create glue " + at(source) + at(source.east()));
        run(server, "c clone " + at(source) + at(source.east()) + at(copy));

        if (world.getBlockState(copy).getBlock() != Blocks.STONE
            || !(world.getTileEntity(copy.east()) instanceof TileEntityCommandBlock copied)
            || !copied.getCommandBlockLogic().getCommand().equals("say right")) {
            failures.add("clone did not copy the blocks, or the command block was not edited first");
        }
        int glued = world.getEntitiesWithinAABB(SuperGlueEntity.class,
            SuperGlueEntity.span(copy, copy.east())).size();
        if (glued != 1) {
            failures.add("clone left " + glued + " glue boxes on the copy, not 1");
        }

        run(server, "create coupling add " + this.first.getUniqueID() + " " + this.second.getUniqueID());
        MinecartController controller = CapabilityMinecartController.getIfPresent(world, this.first.getUniqueID());
        if (controller == null || !controller.isLeadingCoupling() && !controller.isConnectedToCoupling()) {
            failures.add("/create coupling add did not couple the carts");
        } else {
            run(server, "create coupling removeAll " + this.first.getUniqueID());
            if (controller.isLeadingCoupling() || controller.isConnectedToCoupling()) {
                failures.add("/create coupling removeAll left the cart coupled");
            }
        }
        this.first.setDead();
        this.second.setDead();
        if (run(server, "create trains") != 1) {
            failures.add("/create trains did not run");
        }
    }

    private static int run(MinecraftServer server, String command) {
        return server.getCommandManager().executeCommand(server, command);
    }

    private static String at(BlockPos pos) {
        return pos.getX() + " " + pos.getY() + " " + pos.getZ() + " ";
    }
}
