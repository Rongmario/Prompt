/*
 * Copyright (c) 2026 Claude Fable 5.2 / Opus 5.5/5.6, Rongmario
 * SPDX-License-Identifier: MIT
 */

package zone.rong.prompt.content.logistics.itemHatch;

import javax.annotation.Nullable;
import net.minecraft.entity.Entity;
import net.minecraft.util.math.RayTraceResult;
import net.minecraft.util.math.Vec3d;
import zone.rong.prompt.foundation.utility.AngleHelper;
import zone.rong.prompt.foundation.utility.VecHelper;
import zone.rong.prompt.AllSoundEvents;
import zone.rong.prompt.foundation.utility.PromptLang;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.block.properties.PropertyBool;
import net.minecraft.block.properties.PropertyDirection;
import net.minecraft.block.state.BlockStateContainer;
import net.minecraft.block.state.IBlockState;
import net.minecraft.entity.EntityLivingBase;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.entity.player.InventoryPlayer;
import net.minecraft.item.ItemStack;
import net.minecraft.tileentity.TileEntity;
import net.minecraft.util.EnumFacing;
import net.minecraft.util.EnumHand;
import net.minecraft.util.math.AxisAlignedBB;
import net.minecraft.util.math.BlockPos;
import net.minecraft.world.IBlockAccess;
import net.minecraft.world.World;
import net.minecraftforge.items.CapabilityItemHandler;
import net.minecraftforge.items.IItemHandler;
import net.minecraftforge.items.ItemHandlerHelper;
import zone.rong.prompt.backport.block.BaseBlock;
import zone.rong.prompt.backport.block.BlockProperties;
import zone.rong.prompt.content.equipment.wrench.IWrenchable;
import zone.rong.prompt.foundation.blockEntity.behaviour.BlockEntityBehaviour;
import zone.rong.prompt.foundation.blockEntity.behaviour.filtering.FilteringBehaviour;

/**
 * A hatch on the front of an inventory. Clicking it posts what the player is holding into the
 * block behind, and sneak-clicking posts everything but the hotbar.
 */
public class ItemHatchBlock extends BaseBlock implements IWrenchable {

    public static final PropertyDirection FACING =
        PropertyDirection.create("facing", EnumFacing.Plane.HORIZONTAL);

    public static final PropertyBool OPEN = PropertyBool.create("open");

    /** How long the flap stays open after a deposit, in ticks. */
    private static final int OPEN_TICKS = 10;

    /** Create's outline, lying against the north face. */
    private static final List<AxisAlignedBB> STEPS = List.of(
        new AxisAlignedBB(1 / 16.0, 0, 0, 15 / 16.0, 1, 2 / 16.0),
        new AxisAlignedBB(2 / 16.0, 2 / 16.0, 0, 14 / 16.0, 13 / 16.0, 3.8 / 16),
        new AxisAlignedBB(2 / 16.0, 4 / 16.0, 0, 14 / 16.0, 11 / 16.0, 5.8 / 16),
        new AxisAlignedBB(2 / 16.0, 6 / 16.0, 0, 14 / 16.0, 9 / 16.0, 7.8 / 16));

    public ItemHatchBlock(BlockProperties properties) {
        super(properties);
        this.setDefaultState(this.blockState.getBaseState()
            .withProperty(FACING, EnumFacing.NORTH)
            .withProperty(OPEN, false));
        this.setTickRandomly(false);
    }

    @Override
    protected BlockStateContainer createBlockState() {
        return new BlockStateContainer(this, FACING, OPEN);
    }

    @Override
    public IBlockState getStateFromMeta(int meta) {
        return this.getDefaultState()
            .withProperty(FACING, EnumFacing.byHorizontalIndex(meta & 3))
            .withProperty(OPEN, (meta & 4) != 0);
    }

    @Override
    public int getMetaFromState(IBlockState state) {
        return state.getValue(FACING).getHorizontalIndex() | (state.getValue(OPEN) ? 4 : 0);
    }

    @Override
    public boolean hasTileEntity(IBlockState state) {
        return true;
    }

    @Override
    public TileEntity createTileEntity(World world, IBlockState state) {
        return new ItemHatchBlockEntity();
    }

    @Override
    public IBlockState getStateForPlacement(World world, BlockPos pos, EnumFacing facing,
                                            float hitX, float hitY, float hitZ, int meta,
                                            EntityLivingBase placer, EnumHand hand) {
        EnumFacing horizontal = facing.getAxis().isHorizontal() ? facing.getOpposite()
            : placer == null ? EnumFacing.NORTH : placer.getHorizontalFacing();
        return this.getDefaultState().withProperty(FACING, horizontal).withProperty(OPEN, false);
    }

    @Override
    public AxisAlignedBB getBoundingBox(IBlockState state, IBlockAccess world, BlockPos pos) {
        // The first step is the widest and the last reaches furthest.
        List<AxisAlignedBB> steps = steps(state);
        return steps.get(0).union(steps.get(steps.size() - 1));
    }

    @Override
    public void addCollisionBoxToList(IBlockState state, World world, BlockPos pos,
                                      AxisAlignedBB entityBox, List<AxisAlignedBB> boxes,
                                      @Nullable Entity entity, boolean isActualState) {
        steps(state).forEach(step -> addCollisionBoxToList(pos, entityBox, boxes, step));
    }

    /** The hopper's stepped front is what a click lands on, and where the filter sits. */
    @Override
    public @Nullable RayTraceResult collisionRayTrace(IBlockState state, World world,
                                                      BlockPos pos, Vec3d start, Vec3d end) {
        RayTraceResult nearest = null;
        for (AxisAlignedBB step : steps(state)) {
            RayTraceResult hit = this.rayTrace(pos, start, end, step);
            if (hit != null && (nearest == null
                || hit.hitVec.squareDistanceTo(start) < nearest.hitVec.squareDistanceTo(start))) {
                nearest = hit;
            }
        }
        return nearest;
    }

    private static List<AxisAlignedBB> steps(IBlockState state) {
        float angle = AngleHelper.horizontalAngle(state.getValue(FACING).getOpposite());
        return STEPS.stream().map(step -> new AxisAlignedBB(
            VecHelper.rotateCentered(new Vec3d(step.minX, step.minY, step.minZ), angle,
                EnumFacing.Axis.Y),
            VecHelper.rotateCentered(new Vec3d(step.maxX, step.maxY, step.maxZ), angle,
                EnumFacing.Axis.Y))).toList();
    }

    @Override
    public boolean onBlockActivated(World world, BlockPos pos, IBlockState state,
                                    EntityPlayer player, EnumHand hand, EnumFacing facing,
                                    float hitX, float hitY, float hitZ) {
        if (world.isRemote) {
            return true;
        }
        ItemStack held = player.getHeldItem(hand);
        if (held.getItem() == zone.rong.prompt.AllItems.WRENCH.get()) {
            return false;
        }

        TileEntity target = world.getTileEntity(pos.offset(state.getValue(FACING)));
        if (target == null
            || !target.hasCapability(CapabilityItemHandler.ITEM_HANDLER_CAPABILITY, null)) {
            return true;
        }
        IItemHandler inventory =
            target.getCapability(CapabilityItemHandler.ITEM_HANDLER_CAPABILITY, null);
        FilteringBehaviour filtering =
            BlockEntityBehaviour.get(world, pos, FilteringBehaviour.TYPE);
        if (inventory == null || filtering == null) {
            return true;
        }

        boolean depositHeldOnly = !player.isSneaking();
        InventoryPlayer playerInventory = player.inventory;
        List<ItemStack> failed = new ArrayList<>();
        boolean anyInserted = false;

        for (int slot = 0; slot < playerInventory.mainInventory.size(); slot++) {
            // Clicking posts the held stack; sneak-clicking posts everything outside the hotbar.
            if (slot < InventoryPlayer.getHotbarSize() != depositHeldOnly) {
                continue;
            }
            if (depositHeldOnly && slot != playerInventory.currentItem) {
                continue;
            }
            ItemStack stack = playerInventory.getStackInSlot(slot);
            if (stack.isEmpty()
                || !filtering.getFilter().isEmpty() && !filtering.test(stack)) {
                continue;
            }
            ItemStack remainder = ItemHandlerHelper.insertItemStacked(inventory, stack, true);
            if (remainder.getCount() == stack.getCount()) {
                continue;
            }
            ItemStack extracted =
                playerInventory.decrStackSize(slot, stack.getCount() - remainder.getCount());
            remainder = ItemHandlerHelper.insertItemStacked(inventory, extracted, false);
            anyInserted = true;
            if (!remainder.isEmpty()) {
                failed.add(remainder);
            }
        }

        for (ItemStack stack : failed) {
            playerInventory.placeItemBackInInventory(world, stack);
        }
        if (anyInserted) {
            AllSoundEvents.ITEM_HATCH.playOnServer(world, pos);
            PromptLang.translate(depositHeldOnly
                ? "item_hatch.deposit_item" : "item_hatch.deposit_inventory").sendStatus(player);
            world.setBlockState(pos, state.withProperty(OPEN, true));
            world.scheduleUpdate(pos, this, OPEN_TICKS);
        }
        return true;
    }

    @Override
    public void updateTick(World world, BlockPos pos, IBlockState state, java.util.Random random) {
        if (!world.isRemote && state.getValue(OPEN)) {
            world.setBlockState(pos, state.withProperty(OPEN, false));
        }
    }
}
