/*
 * Copyright (c) 2026 Claude Fable 5.2 / Opus 5.5/5.6, Rongmario
 * SPDX-License-Identifier: MIT
 */

package zone.rong.prompt.content.equipment.zapper.terrainzapper;

import java.util.List;
import net.minecraft.block.state.IBlockState;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.util.ActionResult;
import net.minecraft.util.EnumActionResult;
import net.minecraft.util.EnumFacing;
import net.minecraft.util.EnumHand;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.RayTraceResult;
import net.minecraft.util.math.Vec3d;
import net.minecraft.world.World;
import net.minecraftforge.common.util.FakePlayer;
import zone.rong.prompt.foundation.utility.RaycastHelper;

/**
 * The creative terrain tool. It carries a brush, a tool and the block it works with, and reshapes
 * what the player is looking at.
 */
public class WorldshaperItem extends Item {

    public static final int RANGE = 128;

    private static final String BRUSH = "Brush";

    private static final String TOOL = "Tool";

    private static final String SIZE = "Size";

    private static final String BLOCK = "Block";

    public WorldshaperItem() {
        this.setMaxStackSize(1);
    }

    public static TerrainBrush getBrush(ItemStack stack) {
        NBTTagCompound tag = stack.getTagCompound();
        return tag == null ? TerrainBrush.CUBOID
            : TerrainBrush.values()[Math.min(tag.getInteger(BRUSH), TerrainBrush.values().length - 1)];
    }

    public static TerrainTool getTool(ItemStack stack) {
        NBTTagCompound tag = stack.getTagCompound();
        return tag == null ? TerrainTool.FILL
            : TerrainTool.values()[Math.min(tag.getInteger(TOOL), TerrainTool.values().length - 1)];
    }

    public static int getSize(ItemStack stack) {
        NBTTagCompound tag = stack.getTagCompound();
        int size = tag == null ? 3 : tag.getInteger(SIZE);
        return size < 1 ? 3 : Math.min(size, 16);
    }

    public static void configure(ItemStack stack, TerrainBrush brush, TerrainTool tool, int size) {
        NBTTagCompound tag = stack.hasTagCompound() ? stack.getTagCompound() : new NBTTagCompound();
        tag.setInteger(BRUSH, brush.ordinal());
        tag.setInteger(TOOL, tool.ordinal());
        tag.setInteger(SIZE, Math.max(1, Math.min(size, 16)));
        stack.setTagCompound(tag);
    }

    /** The block the shaper places, picked by sneak-clicking one in the world. */
    public static IBlockState getBlock(ItemStack stack, World world) {
        NBTTagCompound tag = stack.getTagCompound();
        if (tag == null || !tag.hasKey(BLOCK)) {
            return net.minecraft.init.Blocks.STONE.getDefaultState();
        }
        net.minecraft.block.Block block = net.minecraft.block.Block
            .getBlockFromName(tag.getString(BLOCK));
        return block == null ? net.minecraft.init.Blocks.STONE.getDefaultState()
            : block.getStateFromMeta(tag.getInteger("Meta"));
    }

    private static void setBlock(ItemStack stack, IBlockState state) {
        NBTTagCompound tag = stack.hasTagCompound() ? stack.getTagCompound() : new NBTTagCompound();
        tag.setString(BLOCK, String.valueOf(state.getBlock().getRegistryName()));
        tag.setInteger("Meta", state.getBlock().getMetaFromState(state));
        stack.setTagCompound(tag);
    }

    /** Takes the block the player looks at, however far the shaper reaches. */
    public static void pickTarget(ItemStack stack, EntityPlayer player) {
        if (player.isSneaking()) {
            return;
        }
        Vec3d origin = player.getPositionEyes(1.0F);
        RayTraceResult hit = player.world.rayTraceBlocks(origin,
            RaycastHelper.getTraceTarget(player, RANGE, origin), false, false, false);
        if (hit != null && hit.typeOfHit == RayTraceResult.Type.BLOCK) {
            setBlock(stack, player.world.getBlockState(hit.getBlockPos()));
        }
    }

    @Override
    public EnumActionResult onItemUse(EntityPlayer player, World world, BlockPos pos, EnumHand hand,
                                      EnumFacing facing, float hitX, float hitY, float hitZ) {
        if (!player.isSneaking()) {
            return EnumActionResult.PASS;
        }
        if (!world.isRemote) {
            setBlock(player.getHeldItem(hand), world.getBlockState(pos));
        }
        return EnumActionResult.SUCCESS;
    }

    @Override
    public ActionResult<ItemStack> onItemRightClick(World world, EntityPlayer player,
                                                    EnumHand hand) {
        ItemStack shaper = player.getHeldItem(hand);
        if (player.isSneaking()) {
            if (world.isRemote) {
                WorldshaperScreens.open(player, hand);
            }
            return new ActionResult<>(EnumActionResult.SUCCESS, shaper);
        }
        if (world.isRemote) {
            return new ActionResult<>(EnumActionResult.SUCCESS, shaper);
        }

        net.minecraft.util.math.Vec3d origin = player.getPositionEyes(1.0F);
        RayTraceResult hit = world.rayTraceBlocks(origin,
            RaycastHelper.getTraceTarget(player, RANGE, origin), false, false, false);
        if (hit == null || hit.typeOfHit != RayTraceResult.Type.BLOCK) {
            return new ActionResult<>(EnumActionResult.FAIL, shaper);
        }

        int size = getSize(shaper);
        List<BlockPos> positions = getBrush(shaper).gather(hit.getBlockPos(), size, size, size);
        getTool(shaper).apply(world, positions, getBlock(shaper, world));
        // The server tells the client of a cooldown, and a deployer has no client.
        if (!(player instanceof FakePlayer)) {
            player.getCooldownTracker().setCooldown(this, 2);
        }
        return new ActionResult<>(EnumActionResult.SUCCESS, shaper);
    }
}
