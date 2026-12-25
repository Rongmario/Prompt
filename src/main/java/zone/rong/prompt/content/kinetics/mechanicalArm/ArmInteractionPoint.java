/*
 * Copyright (c) 2026 Claude Fable 5.2 / Opus 5.5/5.6, Rongmario
 * SPDX-License-Identifier: MIT
 */

package zone.rong.prompt.content.kinetics.mechanicalArm;

import net.minecraft.block.Block;
import net.minecraft.block.BlockJukebox;
import net.minecraft.block.state.IBlockState;
import net.minecraft.init.Blocks;
import net.minecraft.item.Item;
import net.minecraft.item.ItemRecord;
import net.minecraftforge.common.ForgeHooks;
import zone.rong.prompt.AllItems;
import zone.rong.prompt.content.kinetics.belt.BeltBlock;
import zone.rong.prompt.content.logistics.tunnel.BeltTunnelBlock;
import zone.rong.prompt.content.logistics.funnel.FunnelBlock;
import zone.rong.prompt.content.logistics.funnel.BeltFunnelBlock;
import zone.rong.prompt.content.logistics.funnel.AbstractFunnelBlock;
import zone.rong.prompt.content.kinetics.saw.SawBlock;
import zone.rong.prompt.content.kinetics.saw.SawBlockEntity;
import zone.rong.prompt.content.processing.burner.BlazeBurnerBlockEntity;
import zone.rong.prompt.content.kinetics.crafter.MechanicalCrafterBlockEntity;
import zone.rong.prompt.content.kinetics.crafter.MechanicalCrafterBlock;
import zone.rong.prompt.content.kinetics.crusher.CrushingWheelControllerBlock;
import zone.rong.prompt.content.kinetics.deployer.DeployerBlock;
import zone.rong.prompt.content.logistics.depot.DepotBlock;
import zone.rong.prompt.content.logistics.depot.EjectorBlock;
import zone.rong.prompt.content.logistics.chute.AbstractChuteBlock;
import zone.rong.prompt.foundation.item.SmartInventory;
import zone.rong.prompt.content.kinetics.belt.behaviour.TransportedItemStackHandlerBehaviour;
import zone.rong.prompt.foundation.blockEntity.behaviour.BlockEntityBehaviour;
import zone.rong.prompt.content.kinetics.base.HorizontalKineticBlock;
import zone.rong.prompt.content.kinetics.base.DirectionalKineticBlock;
import javax.annotation.Nullable;
import net.minecraft.item.ItemStack;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.tileentity.TileEntity;
import net.minecraft.util.EnumFacing;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Vec3d;
import net.minecraftforge.items.CapabilityItemHandler;
import net.minecraftforge.items.IItemHandler;
import net.minecraft.world.World;
import zone.rong.prompt.foundation.utility.VecHelper;

/**
 * One block the arm works with, as an inventory it reaches into from above.
 *
 * <p>Create has a registry of point types, so a belt is grabbed at a segment, a deployer at its
 * held item, a crafter at its one slot, a blaze burner by dropping fuel in, and so on. Prompt
 * takes any block with an item handler and reaches into it from the top.
 */
public class ArmInteractionPoint {

    public final BlockPos pos;

    public ArmInteractionPoint(BlockPos pos) {
        this.pos = pos;
    }

    public BlockPos getPos() {
        return this.pos;
    }

    /**
     * The block decides where the claw reaches and what it can do there. Anything else is used
     * through its item handler.
     */
    private Block block(World world) {
        return world.getBlockState(this.pos).getBlock();
    }

    @Nullable
    private IItemHandler getHandler(World world) {
        TileEntity blockEntity = world.getTileEntity(this.pos);
        if (blockEntity == null) {
            return null;
        }
        // A crafter's own handler takes items in and never gives them up.
        if (blockEntity instanceof MechanicalCrafterBlockEntity crafter) {
            return crafter.getInventory();
        }
        for (EnumFacing side : new EnumFacing[] {EnumFacing.UP, EnumFacing.DOWN,
            EnumFacing.NORTH, EnumFacing.SOUTH, EnumFacing.WEST, EnumFacing.EAST}) {
            if (blockEntity.hasCapability(CapabilityItemHandler.ITEM_HANDLER_CAPABILITY, side)) {
                return blockEntity.getCapability(CapabilityItemHandler.ITEM_HANDLER_CAPABILITY,
                    side);
            }
        }
        return null;
    }

    public boolean isValid(World world) {
        IBlockState state = world.getBlockState(this.pos);
        Block block = state.getBlock();
        if (block instanceof BeltBlock) {
            return BeltBlock.canTransportObjects(state)
                && !(world.getBlockState(this.pos.up()).getBlock() instanceof BeltTunnelBlock);
        }
        if (block instanceof FunnelBlock) {
            return !state.getValue(FunnelBlock.EXTRACTING);
        }
        if (block instanceof BeltFunnelBlock) {
            return state.getValue(BeltFunnelBlock.SHAPE) != BeltFunnelBlock.Shape.PUSHING;
        }
        if (block instanceof SawBlock) {
            return state.getValue(SawBlock.FACING) == EnumFacing.UP
                && world.getTileEntity(this.pos) instanceof SawBlockEntity saw && saw.getSpeed() != 0;
        }
        if (block == Blocks.JUKEBOX) {
            return true;
        }
        if (world.getTileEntity(this.pos) instanceof BlazeBurnerBlockEntity) {
            return true;
        }
        return this.getHandler(world) != null;
    }

    public int getSlotCount(World world) {
        if (this.block(world) == Blocks.JUKEBOX) {
            return 1;
        }
        if (this.isDepositOnly(world)) {
            return 0;
        }
        IItemHandler handler = this.getHandler(world);
        return handler == null ? 0 : handler.getSlots();
    }

    public boolean isDepositOnly(World world) {
        Block block = this.block(world);
        return block instanceof AbstractFunnelBlock || block instanceof CrushingWheelControllerBlock
            || world.getTileEntity(this.pos) instanceof BlazeBurnerBlockEntity;
    }

    public boolean isPlayingRecord(World world) {
        IBlockState state = world.getBlockState(this.pos);
        return state.getBlock() == Blocks.JUKEBOX && state.getValue(BlockJukebox.HAS_RECORD);
    }

    public ItemStack extract(World world, int slot, int amount, boolean simulate) {
        if (this.block(world) == Blocks.JUKEBOX) {
            return this.takeRecord(world, simulate);
        }
        IItemHandler handler = this.getHandler(world);
        if (handler instanceof SmartInventory inventory && this.block(world) instanceof MechanicalCrafterBlock) {
            inventory.allowExtraction();
            ItemStack extracted = handler.extractItem(slot, amount, simulate);
            inventory.forbidExtraction();
            return extracted;
        }
        return handler == null ? ItemStack.EMPTY : handler.extractItem(slot, amount, simulate);
    }

    public ItemStack insert(World world, ItemStack stack, boolean simulate) {
        Block block = this.block(world);
        if (block == Blocks.JUKEBOX) {
            return this.putRecord(world, stack, simulate);
        }
        if (block instanceof AbstractFunnelBlock) {
            return world.isBlockPowered(this.pos) ? stack
                : AbstractFunnelBlock.tryInsert(world, this.pos, stack.copy(), simulate);
        }
        if (world.getTileEntity(this.pos) instanceof BlazeBurnerBlockEntity burner) {
            return this.feed(world, burner, stack, simulate);
        }
        IItemHandler handler = this.getHandler(world);
        // What goes into a crafter may land in any slot joined to it.
        if (world.getTileEntity(this.pos) instanceof MechanicalCrafterBlockEntity crafter) {
            handler = crafter.getCapability(CapabilityItemHandler.ITEM_HANDLER_CAPABILITY, null);
        }
        if (handler == null) {
            return stack;
        }
        ItemStack remainder = stack;
        for (int slot = 0; slot < handler.getSlots() && !remainder.isEmpty(); slot++) {
            remainder = handler.insertItem(slot, remainder, simulate);
        }
        return remainder;
    }

    private ItemStack feed(World world, BlazeBurnerBlockEntity burner, ItemStack stack, boolean simulate) {
        if (simulate ? !burner.canFeed(stack) : !burner.tryFeed(stack, false)) {
            return stack;
        }
        if (stack.getItem() == AllItems.CREATIVE_BLAZE_CAKE.get()) {
            return stack;
        }
        ItemStack remainder = stack.copy();
        remainder.shrink(1);
        if (!simulate) {
            ItemStack container = ForgeHooks.getContainerItem(stack);
            if (!container.isEmpty()) {
                Block.spawnAsEntity(world, this.pos, container);
            }
        }
        return remainder;
    }

    private ItemStack takeRecord(World world, boolean simulate) {
        if (!(world.getTileEntity(this.pos) instanceof BlockJukebox.TileEntityJukebox jukebox)) {
            return ItemStack.EMPTY;
        }
        ItemStack record = jukebox.getRecord();
        if (record.isEmpty() || simulate) {
            return record.copy();
        }
        world.playEvent(1010, this.pos, 0);
        world.playRecord(this.pos, null);
        jukebox.setRecord(ItemStack.EMPTY);
        world.setBlockState(this.pos,
            world.getBlockState(this.pos).withProperty(BlockJukebox.HAS_RECORD, false), 2);
        return record;
    }

    private ItemStack putRecord(World world, ItemStack stack, boolean simulate) {
        IBlockState state = world.getBlockState(this.pos);
        if (!(stack.getItem() instanceof ItemRecord) || state.getValue(BlockJukebox.HAS_RECORD)) {
            return stack;
        }
        ItemStack remainder = stack.copy();
        ItemStack record = remainder.splitStack(1);
        if (!simulate) {
            ((BlockJukebox) Blocks.JUKEBOX).insertRecord(world, this.pos, state, record);
            world.playEvent(null, 1010, this.pos, Item.getIdFromItem(record.getItem()));
        }
        return remainder;
    }

    /** Holds the first item on a belt still while the claw is on its way to it. */
    public void keepAlive(World world) {
        if (!(this.block(world) instanceof BeltBlock)) {
            return;
        }
        TransportedItemStackHandlerBehaviour transport =
            BlockEntityBehaviour.get(world, this.pos, TransportedItemStackHandlerBehaviour.TYPE);
        if (transport == null) {
            return;
        }
        boolean[] found = new boolean[1];
        transport.handleProcessingOnAllItems(transported -> {
            if (!found[0]) {
                transported.lockedExternally = true;
                found[0] = true;
            }
            return null;
        });
    }

    public ArmAngleTarget getTargetAngles(World world, BlockPos armPos, boolean ceiling) {
        IBlockState state = world.getBlockState(this.pos);
        Block block = state.getBlock();
        EnumFacing claw = EnumFacing.DOWN;
        Vec3d target = VecHelper.getCenterOf(this.pos);
        if (block instanceof MechanicalCrafterBlock) {
            claw = state.getValue(HorizontalKineticBlock.HORIZONTAL_FACING).getOpposite();
            target = target.add(new Vec3d(claw.getDirectionVec()).scale(0.5));
        } else if (block instanceof DeployerBlock) {
            claw = state.getValue(DirectionalKineticBlock.FACING).getOpposite();
            target = target.add(new Vec3d(claw.getDirectionVec()).scale(0.65));
        } else if (block instanceof AbstractFunnelBlock) {
            EnumFacing facing = AbstractFunnelBlock.getFunnelFacing(state);
            claw = facing.getOpposite();
            target = target.add(new Vec3d(facing.getDirectionVec()).scale(-0.15));
        } else if (block instanceof BeltBlock || block instanceof SawBlock || block instanceof DepotBlock
            || block instanceof EjectorBlock) {
            target = target.add(0, 6 / 16.0, 0);
        } else if (block instanceof AbstractChuteBlock || block instanceof CrushingWheelControllerBlock
            || block == Blocks.JUKEBOX) {
            target = target.add(0, 0.5, 0);
        }
        return new ArmAngleTarget(armPos, target, claw, ceiling);
    }

    /** Saved as an offset from the arm, so an arm set down elsewhere still reaches its neighbours. */
    public NBTTagCompound write(BlockPos armPos) {
        NBTTagCompound tag = new NBTTagCompound();
        tag.setLong("Offset", this.pos.subtract(armPos).toLong());
        return tag;
    }

    public static ArmInteractionPoint read(NBTTagCompound tag, BlockPos armPos) {
        // Older saves hold the position itself.
        return new ArmInteractionPoint(tag.hasKey("Offset")
            ? armPos.add(BlockPos.fromLong(tag.getLong("Offset")))
            : BlockPos.fromLong(tag.getLong("Pos")));
    }
}
