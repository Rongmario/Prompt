/*
 * Copyright (c) 2026 Claude Fable 5.2 / Opus 5.5/5.6, Rongmario
 * SPDX-License-Identifier: MIT
 */

package zone.rong.prompt.content.equipment.symmetryWand;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import net.minecraft.block.Block;
import net.minecraft.block.BlockBanner;
import net.minecraft.block.BlockBed;
import net.minecraft.block.BlockDoor;
import net.minecraft.block.BlockDoublePlant;
import net.minecraft.block.BlockSkull;
import net.minecraft.block.BlockSlab;
import net.minecraft.block.state.IBlockState;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.entity.player.InventoryPlayer;
import net.minecraft.init.Blocks;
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
import net.minecraftforge.common.util.FakePlayer;
import net.minecraftforge.common.util.BlockSnapshot;
import net.minecraftforge.event.ForgeEventFactory;
import net.minecraftforge.event.world.BlockEvent;
import zone.rong.prompt.content.contraptions.mounted.CartAssembleRailType;
import zone.rong.prompt.content.contraptions.mounted.CartAssemblerBlock;
import zone.rong.prompt.content.equipment.symmetryWand.mirror.CrossPlaneMirror;
import zone.rong.prompt.content.equipment.symmetryWand.mirror.EmptyMirror;
import zone.rong.prompt.content.equipment.symmetryWand.mirror.PlaneMirror;
import zone.rong.prompt.content.equipment.symmetryWand.mirror.SymmetryMirror;
import zone.rong.prompt.infrastructure.config.EquipmentConfig;
import zone.rong.prompt.infrastructure.network.PromptNetwork;

/**
 * Places a mirror in the world, then copies anything built on one side of it to the other.
 */
public class SymmetryWandItem extends Item {

    private static final String MIRROR = "Mirror";

    private static final String ENABLED = "Enabled";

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
        // The server tells the client of a cooldown, and a deployer has no client.
        if (!(player instanceof FakePlayer)) {
            player.getCooldownTracker().setCooldown(this, 5);
        }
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

    /**
     * Mirrors a block a player just placed. In creative the copies replace whatever is there. In
     * survival they only go where the block could be placed, and come out of the inventory.
     */
    public static List<BlockPos> apply(World world, ItemStack wand, EntityPlayer player,
                                       BlockPos pos, IBlockState state) {
        List<BlockPos> placed = new ArrayList<>();
        ItemStack required = requiredItem(world, pos, state);
        if (!isEnabled(wand) || required.isEmpty()) {
            return placed;
        }

        SymmetryMirror mirror = getMirror(wand);
        if (mirror.getPosition().distanceTo(new Vec3d(pos.getX(), pos.getY(), pos.getZ()))
            > EquipmentConfig.MAX_SYMMETRY_WAND_RANGE) {
            return placed;
        }

        Map<BlockPos, IBlockState> blocks = new HashMap<>();
        blocks.put(pos, state);
        mirror.process(blocks);

        for (Map.Entry<BlockPos, IBlockState> entry : blocks.entrySet()) {
            BlockPos target = entry.getKey();
            if (target.equals(pos)) {
                continue;
            }
            IBlockState copy = entry.getValue();
            AxisAlignedBB box = copy.getCollisionBoundingBox(world, target);
            if (box != Block.NULL_AABB && !world.checkNoEntityCollision(box.offset(target))) {
                continue;
            }
            if (player.capabilities.isCreativeMode) {
                if (SymmetryHandler.placeOver(world, target, copy, player)) {
                    placed.add(target);
                }
                continue;
            }

            Block block = copy.getBlock();
            if (!world.getBlockState(target).getBlock().isReplaceable(world, target)
                || !block.canPlaceBlockAt(world, target)) {
                continue;
            }
            if (block instanceof CartAssemblerBlock) {
                CartAssembleRailType rail = copy.getValue(CartAssemblerBlock.RAIL_TYPE);
                if (!take(player, new ItemStack(rail.getItem()), 1)) {
                    continue;
                }
                if (!take(player, required, 1)) {
                    copy = rail.getRailState(copy.getValue(CartAssemblerBlock.RAIL_SHAPE));
                }
            } else if (!take(player, required,
                block instanceof BlockSlab slab && slab.isDouble() ? 2 : 1)) {
                continue;
            }

            BlockSnapshot before = BlockSnapshot.getBlockSnapshot(world, target);
            world.setBlockState(target, copy, 3);
            if (ForgeEventFactory.onPlayerBlockPlace(player, before, EnumFacing.UP,
                EnumHand.MAIN_HAND).isCanceled()) {
                before.restore(true, false);
                continue;
            }
            placed.add(target);
        }
        sendEffect(world, mirror, pos, placed);
        return placed;
    }

    /**
     * Removes the mirrored copies of a block a player is breaking. In survival a copy has to be the
     * same block. It wears the tool in hand and, as in Create, drops whether or not that tool suits
     * it.
     */
    public static List<BlockPos> remove(World world, ItemStack wand, EntityPlayer player,
                                        BlockPos pos) {
        List<BlockPos> removed = new ArrayList<>();
        if (!isEnabled(wand)) {
            return removed;
        }

        SymmetryMirror mirror = getMirror(wand);
        if (mirror.getPosition().distanceTo(new Vec3d(pos.getX(), pos.getY(), pos.getZ()))
            > EquipmentConfig.MAX_SYMMETRY_WAND_RANGE) {
            return removed;
        }

        Map<BlockPos, IBlockState> blocks = new HashMap<>();
        blocks.put(pos, Blocks.AIR.getDefaultState());
        mirror.process(blocks);

        boolean survival = !player.capabilities.isCreativeMode;
        Block broken = world.getBlockState(pos).getBlock();
        for (BlockPos target : blocks.keySet()) {
            IBlockState state = world.getBlockState(target);
            Block block = state.getBlock();
            if (target.equals(pos) || world.isAirBlock(target) || survival && block != broken) {
                continue;
            }

            BlockEvent.BreakEvent event = SymmetryHandler.askToBreak(world, target, state, player);
            if (event == null) {
                continue;
            }
            int experience = event.getExpToDrop();
            TileEntity blockEntity = world.getTileEntity(target);
            world.playEvent(2001, target, Block.getStateId(state));
            if (!block.removedByPlayer(state, world, target, player, survival)) {
                continue;
            }
            block.onPlayerDestroy(world, target, state);
            if (survival) {
                ItemStack tool = player.getHeldItemMainhand();
                ItemStack used = tool.copy();
                if (!tool.isEmpty()) {
                    tool.onBlockDestroyed(world, state, target, player);
                }
                block.harvestBlock(world, player, target, state, blockEntity, used);
                block.dropXpOnBlockBreak(world, target, experience);
            }
            removed.add(target);
        }
        sendEffect(world, mirror, pos, removed);
        return removed;
    }

    /** Lights up the way from the mirror to the block the player changed and to each copy. */
    private static void sendEffect(World world, SymmetryMirror mirror, BlockPos pos,
                                   List<BlockPos> copies) {
        List<BlockPos> positions = new ArrayList<>(copies);
        positions.add(pos);
        PromptNetwork.sendToClientsTracking(world, pos,
            new SymmetryEffectPacket(new BlockPos(mirror.getPosition()), positions));
    }

    /**
     * What a player has to carry to place a state, or nothing when the wand cannot copy it. A door,
     * a bed or a tall plant is more than one block, and skulls and banners keep what they look like
     * in their block entities.
     */
    static ItemStack requiredItem(World world, BlockPos pos, IBlockState state) {
        Block block = state.getBlock();
        if (block instanceof BlockDoor || block instanceof BlockBed
            || block instanceof BlockDoublePlant || block instanceof BlockSkull
            || block instanceof BlockBanner) {
            return ItemStack.EMPTY;
        }
        return block == Blocks.FARMLAND || block == Blocks.GRASS_PATH ? new ItemStack(Blocks.DIRT)
            : block.getItem(world, pos, state);
    }

    static boolean isRequired(ItemStack required, ItemStack stack) {
        return stack.getItem() == required.getItem()
            && (!required.getHasSubtypes() || stack.getMetadata() == required.getMetadata());
    }

    /** Takes an item out of the inventory, the selected stack first, or takes nothing at all. */
    private static boolean take(EntityPlayer player, ItemStack required, int amount) {
        InventoryPlayer inventory = player.inventory;
        int carried = 0;
        for (int slot = 0; slot < inventory.getSizeInventory(); slot++) {
            ItemStack stack = inventory.getStackInSlot(slot);
            carried += isRequired(required, stack) ? stack.getCount() : 0;
        }
        if (carried < amount) {
            return false;
        }
        for (int slot = -1; amount > 0; slot++) {
            int source = slot == -1 ? inventory.currentItem : slot;
            if (isRequired(required, inventory.getStackInSlot(source))) {
                amount -= inventory.decrStackSize(source, amount).getCount();
            }
        }
        return true;
    }
}
