/*
 * Copyright (c) 2026 Rongmario
 * SPDX-License-Identifier: LGPL-3.0-only
 */

package zone.rong.prompt.content.equipment.symmetryWand;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import net.minecraft.block.Block;
import net.minecraft.block.state.IBlockState;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.init.Blocks;
import net.minecraft.init.Items;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.tileentity.TileEntity;
import net.minecraft.util.ActionResult;
import net.minecraft.util.EnumActionResult;
import net.minecraft.util.EnumFacing;
import net.minecraft.util.EnumHand;
import net.minecraft.util.math.AxisAlignedBB;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Vec3d;
import net.minecraft.world.World;
import net.minecraftforge.common.MinecraftForge;
import net.minecraftforge.common.util.BlockSnapshot;
import net.minecraftforge.event.ForgeEventFactory;
import net.minecraftforge.event.world.BlockEvent;
import zone.rong.prompt.content.equipment.symmetryWand.mirror.CrossPlaneMirror;
import zone.rong.prompt.content.equipment.symmetryWand.mirror.EmptyMirror;
import zone.rong.prompt.content.equipment.symmetryWand.mirror.PlaneMirror;
import zone.rong.prompt.content.equipment.symmetryWand.mirror.SymmetryMirror;

/**
 * Places a mirror in the world, then copies anything built on one side of it to the other.
 */
public class SymmetryWandItem extends Item {

    private static final String MIRROR = "Mirror";

    private static final String ENABLED = "Enabled";

    /** Create's own limit, so one wand cannot reach across a world. */
    public static final double RANGE = 50.0D;

    public SymmetryWandItem() {
        this.setMaxStackSize(1);
    }

    public static SymmetryMirror getMirror(ItemStack wand) {
        NBTTagCompound tag = wand.getTagCompound();
        return tag != null && tag.hasKey(MIRROR)
            ? SymmetryMirror.read(tag.getCompoundTag(MIRROR))
            : new EmptyMirror(Vec3d.ZERO);
    }

    public static void setMirror(ItemStack wand, SymmetryMirror mirror) {
        NBTTagCompound tag = wand.hasTagCompound() ? wand.getTagCompound() : new NBTTagCompound();
        tag.setTag(MIRROR, mirror.write());
        wand.setTagCompound(tag);
    }

    public static boolean isEnabled(ItemStack wand) {
        NBTTagCompound tag = wand.getTagCompound();
        return tag != null && tag.getBoolean(ENABLED)
            && !(getMirror(wand) instanceof EmptyMirror);
    }

    public static void setEnabled(ItemStack wand, boolean enabled) {
        NBTTagCompound tag = wand.hasTagCompound() ? wand.getTagCompound() : new NBTTagCompound();
        tag.setBoolean(ENABLED, enabled);
        wand.setTagCompound(tag);
    }

    @Override
    public EnumActionResult onItemUse(EntityPlayer player, World world, BlockPos pos, EnumHand hand,
                                      EnumFacing facing, float hitX, float hitY, float hitZ) {
        ItemStack wand = player.getHeldItem(hand);
        player.getCooldownTracker().setCooldown(this, 5);
        if (player.isSneaking()) {
            if (world.isRemote) {
                SymmetryWandScreens.open(player, hand);
            }
            return EnumActionResult.SUCCESS;
        }
        if (world.isRemote || hand != EnumHand.MAIN_HAND) {
            return EnumActionResult.SUCCESS;
        }

        BlockPos placed = pos.offset(facing);
        Vec3d at = new Vec3d(placed.getX(), placed.getY(), placed.getZ());
        SymmetryMirror mirror = getMirror(wand);
        if (mirror instanceof EmptyMirror) {
            mirror = new PlaneMirror(at);
        } else {
            mirror.setPosition(at);
        }
        orient(mirror, player);
        setMirror(wand, mirror);
        setEnabled(wand, true);
        return EnumActionResult.SUCCESS;
    }

    /** A plane lines up with the way the player is looking, a cross plane snaps to the diagonal. */
    private static void orient(SymmetryMirror mirror, EntityPlayer player) {
        if (mirror instanceof PlaneMirror) {
            EnumFacing facing = player.getHorizontalFacing();
            mirror.setOrientation(facing.getAxis() == EnumFacing.Axis.Z
                ? PlaneMirror.Align.XY.ordinal() : PlaneMirror.Align.YZ.ordinal());
        }
        if (mirror instanceof CrossPlaneMirror) {
            float angle = Math.abs(player.rotationYawHead % 90.0F);
            mirror.setOrientation(angle > 22.0F && angle < 67.0F
                ? CrossPlaneMirror.Align.D.ordinal() : CrossPlaneMirror.Align.Y.ordinal());
        }
    }

    @Override
    public ActionResult<ItemStack> onItemRightClick(World world, EntityPlayer player,
                                                    EnumHand hand) {
        ItemStack wand = player.getHeldItem(hand);
        if (player.isSneaking()) {
            if (world.isRemote) {
                SymmetryWandScreens.open(player, hand);
            }
            return new ActionResult<>(EnumActionResult.SUCCESS, wand);
        }
        setEnabled(wand, false);
        return new ActionResult<>(EnumActionResult.SUCCESS, wand);
    }

    /** Mirrors a block a player just placed, taking the copies out of their inventory. */
    public static List<BlockPos> apply(World world, ItemStack wand, EntityPlayer player,
                                       BlockPos pos, IBlockState state) {
        List<BlockPos> placed = new ArrayList<>();
        if (!isEnabled(wand)) {
            return placed;
        }

        SymmetryMirror mirror = getMirror(wand);
        if (mirror.getPosition().distanceTo(new Vec3d(pos.getX(), pos.getY(), pos.getZ())) > RANGE) {
            return placed;
        }

        Map<BlockPos, IBlockState> blocks = new HashMap<>();
        blocks.put(pos, state);
        mirror.process(blocks);

        for (Map.Entry<BlockPos, IBlockState> entry : blocks.entrySet()) {
            BlockPos target = entry.getKey();
            if (target.equals(pos) || !world.getBlockState(target).getBlock()
                .isReplaceable(world, target)) {
                continue;
            }
            IBlockState copy = entry.getValue();
            AxisAlignedBB box = copy.getCollisionBoundingBox(world, target);
            if (box != Block.NULL_AABB && !world.checkNoEntityCollision(box.offset(target))) {
                continue;
            }
            int source = player.capabilities.isCreativeMode ? -1 : findItem(player, copy);
            if (source == -1 && !player.capabilities.isCreativeMode) {
                continue;
            }

            BlockSnapshot before = BlockSnapshot.getBlockSnapshot(world, target);
            world.setBlockState(target, copy, 3);
            if (ForgeEventFactory.onPlayerBlockPlace(player, before, EnumFacing.UP,
                EnumHand.MAIN_HAND).isCanceled()) {
                before.restore(true, false);
                continue;
            }
            if (source != -1) {
                player.inventory.decrStackSize(source, 1);
            }
            placed.add(target);
        }
        return placed;
    }

    /**
     * Removes the mirrored copies of a block a player is breaking. In survival a copy has to be the
     * same block, and it is harvested with the tool in hand.
     */
    public static List<BlockPos> remove(World world, ItemStack wand, EntityPlayer player,
                                        BlockPos pos) {
        List<BlockPos> removed = new ArrayList<>();
        if (!isEnabled(wand)) {
            return removed;
        }

        SymmetryMirror mirror = getMirror(wand);
        if (mirror.getPosition().distanceTo(new Vec3d(pos.getX(), pos.getY(), pos.getZ())) > RANGE) {
            return removed;
        }

        Map<BlockPos, IBlockState> blocks = new HashMap<>();
        blocks.put(pos, Blocks.AIR.getDefaultState());
        mirror.process(blocks);

        boolean creative = player.capabilities.isCreativeMode;
        Block broken = world.getBlockState(pos).getBlock();
        for (BlockPos target : blocks.keySet()) {
            IBlockState state = world.getBlockState(target);
            Block block = state.getBlock();
            if (target.equals(pos) || world.isAirBlock(target) || !creative && block != broken
                || MinecraftForge.EVENT_BUS.post(
                    new BlockEvent.BreakEvent(world, target, state, player))) {
                continue;
            }

            TileEntity blockEntity = world.getTileEntity(target);
            boolean harvest = !creative && block.canHarvestBlock(world, target, player);
            if (!block.removedByPlayer(state, world, target, player, harvest)) {
                continue;
            }
            block.onPlayerDestroy(world, target, state);
            if (harvest) {
                block.harvestBlock(world, player, target, state, blockEntity,
                    player.getHeldItemMainhand().copy());
            }
            removed.add(target);
        }
        return removed;
    }

    /** The inventory slot holding the item that places this exact state, or -1. */
    private static int findItem(EntityPlayer player, IBlockState state) {
        Item item = Item.getItemFromBlock(state.getBlock());
        if (item == Items.AIR) {
            return -1;
        }
        int damage = state.getBlock().damageDropped(state);
        for (int slot = 0; slot < player.inventory.getSizeInventory(); slot++) {
            ItemStack stack = player.inventory.getStackInSlot(slot);
            if (stack.getItem() == item
                && (!item.getHasSubtypes() || stack.getMetadata() == damage)) {
                return slot;
            }
        }
        return -1;
    }
}
