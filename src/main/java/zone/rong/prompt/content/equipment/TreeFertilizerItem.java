/*
 * Copyright (c) 2026 Claude Fable 5.2 / Opus 5.5/5.6, Rongmario
 * SPDX-License-Identifier: MIT
 */

package zone.rong.prompt.content.equipment;

import java.util.HashMap;
import java.util.HashSet;
import java.util.Map;
import java.util.Set;
import net.minecraft.block.Block;
import net.minecraft.block.BlockSapling;
import net.minecraft.init.Blocks;
import zone.rong.level.LightSource;
import zone.rong.level.MapBlockStore;
import zone.rong.level.VirtualWorld;
import net.minecraft.block.IGrowable;
import net.minecraft.block.state.IBlockState;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.item.Item;
import net.minecraft.util.EnumActionResult;
import net.minecraft.util.EnumFacing;
import net.minecraft.util.EnumHand;
import net.minecraft.util.math.BlockPos;
import net.minecraft.world.World;

/**
 * Grows a sapling into a tree in one go. The tree grows in an overlay of the world where
 * everything above the ground is air, and whatever of it fits is then copied back.
 */
public class TreeFertilizerItem extends Item {

    public TreeFertilizerItem() {
        this.setMaxStackSize(16);
    }

    @Override
    public EnumActionResult onItemUse(EntityPlayer player, World world, BlockPos pos, EnumHand hand,
                                      EnumFacing facing, float hitX, float hitY, float hitZ) {
        IBlockState state = world.getBlockState(pos);
        if (!(state.getBlock() instanceof BlockSapling sapling)) {
            return EnumActionResult.PASS;
        }
        if (!world.isRemote && grow(world, pos, sapling, state) && !player.isCreative()) {
            player.getHeldItem(hand).shrink(1);
        }
        return EnumActionResult.SUCCESS;
    }

    private static boolean grow(World world, BlockPos pos, BlockSapling sapling, IBlockState state) {
        MapBlockStore store = new MapBlockStore();
        VirtualWorld dream = new VirtualWorld(world, store,
            (real, at) -> at.getY() < pos.getY() ? real.getBlockState(at) : Blocks.AIR.getDefaultState(),
            LightSource.delegate(world));
        Set<BlockPos> saplings = new HashSet<>();
        // The neighbours come along, since four together make one large tree.
        for (BlockPos at : BlockPos.getAllInBox(pos.add(-1, 0, -1), pos.add(1, 0, 1))) {
            IBlockState beside = world.getBlockState(at);
            if (beside.getBlock() == sapling) {
                store.setState(at, beside.withProperty(BlockSapling.STAGE, 1));
                saplings.add(at);
            }
        }
        sapling.grow(dream, pos, dream.getBlockState(pos), world.rand);
        if (dream.getBlockState(pos).getBlock() == sapling) {
            return false;
        }
        Map<BlockPos, IBlockState> grown = new HashMap<>();
        store.forEachBlock(grown::put);
        grown.forEach((at, next) -> {
            IBlockState old = world.getBlockState(at);
            boolean ownSapling = saplings.contains(at);
            if (old == next || ownSapling && next.getBlock() == sapling
                || old.getBlockHardness(world, at) < 0
                || !next.isNormalCube() && !ownSapling
                    && old.getCollisionBoundingBox(world, at) != Block.NULL_AABB) {
                return;
            }
            world.setBlockState(at, next);
        });
        return true;
    }
}
