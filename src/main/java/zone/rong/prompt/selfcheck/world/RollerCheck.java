/*
 * Copyright (c) 2026 Claude Fable 5.2 / Opus 5.5/5.6, Rongmario
 * SPDX-License-Identifier: MIT
 */

package zone.rong.prompt.selfcheck.world;

import java.util.List;

import net.minecraft.entity.item.EntityItem;
import net.minecraft.init.Blocks;
import net.minecraft.item.ItemStack;
import net.minecraft.tileentity.TileEntityChest;
import net.minecraft.util.EnumFacing;
import net.minecraft.util.math.AxisAlignedBB;
import net.minecraft.util.math.BlockPos;
import net.minecraft.world.WorldServer;

import zone.rong.prompt.AllBlocks;
import zone.rong.prompt.content.contraptions.ControlledContraptionEntity;
import zone.rong.prompt.content.contraptions.actors.AttachedActorBlock;
import zone.rong.prompt.content.contraptions.actors.roller.RollingMode;
import zone.rong.prompt.foundation.blockEntity.SmartBlockEntity;
import zone.rong.prompt.foundation.blockEntity.behaviour.filtering.FilteringBehaviour;
import zone.rong.prompt.foundation.blockEntity.behaviour.scrollValue.ScrollValueBehaviour;
import zone.rong.prompt.selfcheck.WorldCheck;

/** Three rollers in a row clear and pave in each of their modes. */
public class RollerCheck implements WorldCheck {

    @Override
    public void build(WorldServer world, BlockPos plot) {}

    @Override
    public void read(WorldServer world, BlockPos plot, List<String> failures) {
        for (RollingMode mode : RollingMode.values()) {
            this.roll(world, plot.add(3, 60 + mode.ordinal() * 8, 8), mode, failures);
        }
    }

    /** @param ground the block of the surface under the first roller's chest */
    private void roll(WorldServer world, BlockPos ground, RollingMode mode, List<String> failures) {
        boolean clearing = mode == RollingMode.TUNNEL_PAVE;
        // Filling is tried over a two deep hole, clearing over grass with something in the way.
        for (int x = 0; x <= 12; x++) {
            for (int z = -3; z <= 3; z++) {
                BlockPos at = ground.add(x, 0, z);
                if (clearing) {
                    world.setBlockState(at, Blocks.GRASS.getDefaultState());
                } else {
                    world.setBlockState(at.down(2), Blocks.STONE.getDefaultState());
                }
            }
        }
        BlockPos obstacle = ground.add(5, 1, 0);
        if (clearing) {
            world.setBlockState(obstacle, Blocks.PLANKS.getDefaultState());
        }

        BlockPos chest = ground.up(2);
        world.setBlockState(chest, Blocks.CHEST.getDefaultState());
        ((TileEntityChest) world.getTileEntity(chest))
            .setInventorySlotContents(0, new ItemStack(Blocks.BRICK_BLOCK, 64));
        BlockPos[] rollers = { chest.east(), chest.east().north(), chest.east().south() };
        for (BlockPos roller : rollers) {
            world.setBlockState(roller, AllBlocks.MECHANICAL_ROLLER.getDefaultState()
                .withProperty(AttachedActorBlock.FACING, EnumFacing.EAST));
        }
        SmartBlockEntity first = (SmartBlockEntity) world.getTileEntity(rollers[0]);
        first.getBehaviour(FilteringBehaviour.TYPE).setFilter(new ItemStack(Blocks.BRICK_BLOCK));
        first.getBehaviour(ScrollValueBehaviour.TYPE).setValue(mode.ordinal());

        ControlledContraptionEntity entity = MachineMovementCheck.lift(world, chest, rollers);
        BlockPos anchor = entity.getContraption().anchor;
        double x = anchor.getX();
        for (int tick = 0; tick < 4000 && x < anchor.getX() + 8; tick++) {
            if (!entity.getContraption().stalled) {
                x += 0.1;
            }
            entity.setPosition(x, anchor.getY(), anchor.getZ());
            entity.onUpdate();
        }

        int bricks = 0;
        for (BlockPos at : BlockPos.getAllInBox(ground.add(0, -1, -3), ground.add(12, 0, 3))) {
            if (world.getBlockState(at).getBlock() == Blocks.BRICK_BLOCK) {
                bricks++;
            }
        }
        int left = entity.getContraption().getStorage().getItems().getStackInSlot(0).getCount();
        int holes = 0;
        for (int step = 3; step <= 7; step++) {
            for (int z = -1; z <= 1; z++) {
                BlockPos at = ground.add(step, 0, z);
                if (world.getBlockState(at).getBlock() != Blocks.BRICK_BLOCK
                    || !clearing && world.getBlockState(at.down()).getBlock() != Blocks.BRICK_BLOCK) {
                    holes++;
                }
            }
        }
        boolean widened = world.getBlockState(ground.add(5, -1, 2)).getBlock() == Blocks.BRICK_BLOCK;
        if (holes != 0 || bricks != 64 - left || widened != (mode == RollingMode.WIDE_FILL)
            || clearing && !world.isAirBlock(obstacle)) {
            failures.add("rollers in " + mode + " left " + holes + " gaps, placed " + bricks
                + " bricks for " + (64 - left) + " taken, widened " + widened + ", x " + (x - anchor.getX()));
        }
        world.getEntitiesWithinAABB(EntityItem.class, new AxisAlignedBB(ground).grow(16, 8, 8))
            .forEach(EntityItem::setDead);
        entity.setDead();
    }
}
