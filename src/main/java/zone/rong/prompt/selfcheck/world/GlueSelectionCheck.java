/*
 * Copyright (c) 2026 Claude Fable 5.2 / Opus 5.5/5.6, Rongmario
 * SPDX-License-Identifier: MIT
 */

package zone.rong.prompt.selfcheck.world;

import java.util.List;

import net.minecraft.init.Blocks;
import net.minecraft.item.ItemStack;
import net.minecraft.util.EnumHand;
import net.minecraft.util.math.AxisAlignedBB;
import net.minecraft.util.math.BlockPos;
import net.minecraft.world.WorldServer;
import net.minecraftforge.common.util.FakePlayer;
import net.minecraftforge.common.util.FakePlayerFactory;

import zone.rong.prompt.AllItems;
import zone.rong.prompt.content.contraptions.glue.SuperGlueEntity;
import zone.rong.prompt.content.contraptions.glue.SuperGlueRemovalPacket;
import zone.rong.prompt.content.contraptions.glue.SuperGlueSelectionPacket;
import zone.rong.prompt.selfcheck.WorldCheck;

/** Gluing a dragged out box, refusing one with a gap, and taking glue off again. */
public class GlueSelectionCheck implements WorldCheck {

    @Override
    public void build(WorldServer world, BlockPos plot) {
        for (BlockPos pos : BlockPos.getAllInBox(plot.add(2, 1, 2), plot.add(5, 3, 3))) {
            world.setBlockState(pos, Blocks.STONE.getDefaultState());
        }
        world.setBlockState(plot.add(10, 1, 2), Blocks.STONE.getDefaultState());
        world.setBlockState(plot.add(12, 1, 2), Blocks.STONE.getDefaultState());
    }

    @Override
    public void read(WorldServer world, BlockPos plot, List<String> failures) {
        FakePlayer player = FakePlayerFactory.getMinecraft(world);
        ItemStack glue = new ItemStack(AllItems.SUPER_GLUE.get());
        player.setHeldItem(EnumHand.MAIN_HAND, glue);

        BlockPos from = plot.add(2, 1, 2);
        BlockPos to = plot.add(5, 3, 3);
        player.setPosition(plot.getX() + 3, plot.getY() + 1, plot.getZ());
        SuperGlueSelectionPacket.apply(player, from, to);
        List<SuperGlueEntity> made = glued(world, from);
        if (made.size() != 1 || !made.get(0).getEntityBoundingBox().equals(SuperGlueEntity.span(from, to))
            || glue.getItemDamage() != 1) {
            failures.add("gluing a wall made " + made.size() + " boxes and cost " + glue.getItemDamage());
        }

        BlockPos gapped = plot.add(10, 1, 2);
        player.setPosition(gapped.getX(), gapped.getY(), gapped.getZ() - 2);
        SuperGlueSelectionPacket.apply(player, gapped, gapped.east(2));
        if (!glued(world, gapped).isEmpty() || glue.getItemDamage() != 1) {
            failures.add("a selection with a gap in it was glued");
        }

        if (!made.isEmpty()) {
            player.setPosition(from.getX(), from.getY(), from.getZ() - 2);
            SuperGlueRemovalPacket.apply(player, made.get(0).getEntityId(), from);
            if (!made.get(0).isDead) {
                failures.add("glue could not be removed");
            }
        }
        player.setHeldItem(EnumHand.MAIN_HAND, ItemStack.EMPTY);
    }

    private static List<SuperGlueEntity> glued(WorldServer world, BlockPos pos) {
        return world.getEntitiesWithinAABB(SuperGlueEntity.class, new AxisAlignedBB(pos));
    }
}
