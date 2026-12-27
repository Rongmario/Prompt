/*
 * Copyright (c) 2026 Claude Fable 5.2 / Opus 5.5/5.6, Rongmario
 * SPDX-License-Identifier: MIT
 */

package zone.rong.prompt.content.schematics;

import java.util.ArrayList;
import java.util.List;
import java.util.Random;

import net.minecraft.block.Block;
import net.minecraft.block.BlockBed;
import net.minecraft.block.BlockDoor;
import net.minecraft.block.BlockDoublePlant;
import net.minecraft.block.BlockPistonExtension;
import net.minecraft.block.BlockPistonMoving;
import net.minecraft.block.BlockSlab;
import net.minecraft.block.state.IBlockState;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.init.Blocks;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.nbt.NBTUtil;
import net.minecraft.util.EnumFacing;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.RayTraceResult;
import net.minecraft.util.math.Vec3d;
import net.minecraft.world.World;
import org.jetbrains.annotations.Nullable;

import zone.rong.prompt.AllBlocks;
import zone.rong.prompt.AllItems;
import zone.rong.prompt.Prompt;
import zone.rong.prompt.content.kinetics.belt.BeltBlock;
import zone.rong.prompt.content.kinetics.belt.BeltPart;

/** What it costs to print a block. */
public final class ItemRequirement {

    private ItemRequirement() {}

    /** Whether a block comes with the one that places it, such as the upper half of a door. */
    public static boolean isSecondHalf(IBlockState state) {
        Block block = state.getBlock();
        return block instanceof BlockDoor && state.getValue(BlockDoor.HALF) == BlockDoor.EnumDoorHalf.UPPER
            || block instanceof BlockDoublePlant && state.getValue(BlockDoublePlant.HALF) == BlockDoublePlant.EnumBlockHalf.UPPER
            || block instanceof BlockBed && state.getValue(BlockBed.PART) == BlockBed.EnumPartType.HEAD
            || block instanceof BlockPistonExtension || block instanceof BlockPistonMoving;
    }

    /**
     * The items a block is made of, or null when nothing can pay for it.
     *
     * @param data the block entity data a print of it would take over
     */
    public static @Nullable List<ItemStack> of(IBlockState state, World schematic, BlockPos pos,
                                               EntityPlayer player, @Nullable NBTTagCompound data) {
        Block block = state.getBlock();
        if (block == Blocks.AIR || isSecondHalf(state)) {
            return List.of();
        }
        List<ItemStack> items = new ArrayList<>();
        if (block instanceof BeltBlock) {
            BeltPart part = state.getValue(BeltBlock.PART);
            if (part == BeltPart.START) {
                items.add(AllItems.BELT_CONNECTOR.asStack());
            }
            if (part != BeltPart.MIDDLE) {
                items.add(new ItemStack(AllBlocks.SHAFT.get()));
            }
            return items;
        }
        if (block instanceof BlockSlab slab && slab.isDouble()) {
            ItemStack half = new ItemStack(block.getItemDropped(state, RANDOM, 0), 2, block.damageDropped(state));
            return half.isEmpty() ? null : List.of(half);
        }
        ItemStack item;
        try {
            item = block.getPickBlock(state, new RayTraceResult(new Vec3d(pos), EnumFacing.UP, pos), schematic, pos,
                player);
        } catch (RuntimeException e) {
            Prompt.LOGGER.warn("Could not tell what {} is made of", state, e);
            return null;
        }
        if (item.isEmpty()) {
            return null;
        }
        items.add(item);
        if (data != null && data.hasKey("Item")) {
            ItemStack material = new ItemStack(data.getCompoundTag("Item"));
            if (!material.isEmpty()) {
                items.add(material);
            }
        }
        if (data != null && data.hasKey("Bracket")) {
            Item bracket = Item.getItemFromBlock(NBTUtil.readBlockState(data.getCompoundTag("Bracket")).getBlock());
            items.add(new ItemStack(bracket));
        }
        return items;
    }

    private static final Random RANDOM = new Random();
}
