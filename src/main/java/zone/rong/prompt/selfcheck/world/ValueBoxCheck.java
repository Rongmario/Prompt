/*
 * Copyright (c) 2026 Claude Fable 5.2 / Opus 5.5/5.6, Rongmario
 * SPDX-License-Identifier: MIT
 */

package zone.rong.prompt.selfcheck.world;

import java.util.List;

import net.minecraft.block.state.IBlockState;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.init.Blocks;
import net.minecraft.util.EnumFacing;
import net.minecraft.util.math.BlockPos;
import net.minecraft.world.WorldServer;

import zone.rong.prompt.AllBlocks;
import zone.rong.prompt.content.contraptions.chassis.ChassisBlockEntity;
import zone.rong.prompt.foundation.blockEntity.SmartBlockEntity;
import zone.rong.prompt.foundation.blockEntity.behaviour.ValueSettings;
import zone.rong.prompt.foundation.blockEntity.behaviour.scrollValue.ScrollValueBehaviour;
import zone.rong.prompt.selfcheck.WorldCheck;

/** Every mover has a setting slot that can be hit, and Ctrl sets a whole chassis group. */
public class ValueBoxCheck implements WorldCheck {

    @Override
    public void build(WorldServer world, BlockPos plot) {}

    @Override
    public void read(WorldServer world, BlockPos plot, List<String> failures) {
        List<IBlockState> movers = List.of(
            AllBlocks.MECHANICAL_BEARING.getDefaultState(),
            AllBlocks.WINDMILL_BEARING.getDefaultState(),
            AllBlocks.CLOCKWORK_BEARING.getDefaultState(),
            AllBlocks.MECHANICAL_PISTON.getDefaultState(),
            AllBlocks.ROPE_PULLEY.getDefaultState(),
            AllBlocks.CART_ASSEMBLER.getDefaultState(),
            AllBlocks.LINEAR_CHASSIS.getDefaultState());
        BlockPos at = plot.add(4, 2, 4);
        // The assembler is a rail, and drops without something under it.
        world.setBlockState(at.down(), Blocks.STONE.getDefaultState(), 2);
        for (IBlockState mover : movers) {
            world.setBlockState(at, mover, 2);
            ScrollValueBehaviour setting = behaviour(world, at);
            if (setting == null || !hittable(setting, world.getBlockState(at))) {
                failures.add(mover.getBlock().getRegistryName() + " has no setting slot to hit");
            }
            world.setBlockToAir(at);
        }

        for (int i = 0; i < 5; i++) {
            world.setBlockState(at.up(i), AllBlocks.LINEAR_CHASSIS.getDefaultState(), 2);
        }
        EntityPlayer player = world.playerEntities.get(0);
        behaviour(world, at).setValueSettings(player, new ValueSettings(0, 3), true);
        for (int i = 0; i < 5; i++) {
            int range = ((ChassisBlockEntity) world.getTileEntity(at.up(i))).getRange();
            if (range != 3) {
                failures.add("a Ctrl scroll left chassis " + i + " of a line at range " + range);
            }
            world.setBlockToAir(at.up(i));
        }
    }

    private static ScrollValueBehaviour behaviour(WorldServer world, BlockPos pos) {
        return world.getTileEntity(pos) instanceof SmartBlockEntity smart
            ? smart.getBehaviour(ScrollValueBehaviour.TYPE) : null;
    }

    private static boolean hittable(ScrollValueBehaviour setting, IBlockState state) {
        for (EnumFacing side : EnumFacing.VALUES) {
            if (setting.getSlotPositioning().shouldRender(state, side)) {
                return true;
            }
        }
        return false;
    }
}
