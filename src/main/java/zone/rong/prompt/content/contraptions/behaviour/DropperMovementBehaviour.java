/*
 * Copyright (c) 2026 Claude Fable 5.2 / Opus 5.5/5.6, Rongmario
 * SPDX-License-Identifier: MIT
 */

package zone.rong.prompt.content.contraptions.behaviour;

import java.util.ArrayList;
import java.util.List;

import net.minecraft.block.BlockDispenser;
import net.minecraft.block.state.IBlockState;
import net.minecraft.dispenser.BehaviorDefaultDispenseItem;
import net.minecraft.dispenser.IBehaviorDispenseItem;
import net.minecraft.dispenser.IBlockSource;
import net.minecraft.entity.Entity;
import net.minecraft.inventory.IInventory;
import net.minecraft.item.ItemStack;
import net.minecraft.tileentity.TileEntity;
import net.minecraft.tileentity.TileEntityDispenser;
import net.minecraft.tileentity.TileEntityHopper;
import net.minecraft.util.EnumFacing;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Vec3d;
import net.minecraft.world.World;
import net.minecraftforge.items.ItemHandlerHelper;

import zone.rong.prompt.api.behaviour.MovementBehaviour;
import zone.rong.prompt.api.contraption.storage.MountedItemStorage;
import zone.rong.prompt.foundation.item.ExtractionCountMode;
import zone.rong.prompt.foundation.item.ItemHelper;

/**
 * A dropper on a contraption drops one item out of its own slots at each new block it reaches. It
 * feeds a container it faces instead, as a standing one does.
 */
public class DropperMovementBehaviour implements MovementBehaviour {

    private static final IBehaviorDispenseItem DROP = new BehaviorDefaultDispenseItem();

    @Override
    public void visitNewPosition(MovementContext context, BlockPos pos) {
        World world = context.world;
        MountedItemStorage storage = context.getItemStorage();
        if (world.isRemote || storage == null) {
            return;
        }
        int slot = this.pickSlot(context, storage);
        if (slot == -1) {
            world.playEvent(1001, pos, 0);
            return;
        }

        Vec3d direction = context.rotation.apply(
            new Vec3d(context.state.getValue(BlockDispenser.FACING).getDirectionVec())).normalize();
        EnumFacing facing = EnumFacing.getFacingFromVector(
            (float) direction.x, (float) direction.y, (float) direction.z);
        ItemStack stack = storage.getStackInSlot(slot).copy();

        IInventory container = TileEntityHopper.getInventoryAtPosition(world,
            pos.getX() + facing.getXOffset() + 0.5, pos.getY() + facing.getYOffset() + 0.5,
            pos.getZ() + facing.getZOffset() + 0.5);
        if (container != null) {
            ItemStack one = stack.copy();
            one.setCount(1);
            if (TileEntityHopper.putStackInInventoryAllSlots(null, container, one, facing.getOpposite())
                .isEmpty()) {
                stack.shrink(1);
                storage.setStackInSlot(slot, stack);
            }
            return;
        }

        Source source = new Source(world, pos,
            context.state.withProperty(BlockDispenser.FACING, facing));
        int before = world.loadedEntityList.size();
        storage.setStackInSlot(slot, this.behaviourFor(stack).dispense(source, stack));

        // Whatever came out carries the contraption's own speed with it.
        List<Entity> launched = new ArrayList<>(
            world.loadedEntityList.subList(before, world.loadedEntityList.size()));
        for (Entity entity : launched) {
            entity.motionX += context.motion.x;
            entity.motionY += context.motion.y;
            entity.motionZ += context.motion.z;
            entity.velocityChanged = true;
        }

        // A behaviour may put something back, such as a filled bucket off a stack of empty ones.
        for (int i = 0; i < source.inventory.getSizeInventory(); i++) {
            ItemStack left = source.inventory.getStackInSlot(i);
            left = ItemHandlerHelper.insertItem(storage, left, false);
            left = ItemHandlerHelper.insertItem(context.contraption.getStorage().getItems(), left, false);
            if (!left.isEmpty()) {
                DROP.dispense(source, left);
            }
        }
    }

    protected IBehaviorDispenseItem behaviourFor(ItemStack stack) {
        return DROP;
    }

    /**
     * A random filled slot. A stack down to its last item is topped up from the rest of the
     * contraption, and is left alone if nothing there matches.
     */
    private int pickSlot(MovementContext context, MountedItemStorage storage) {
        List<Integer> filled = new ArrayList<>();
        for (int i = 0; i < storage.getSlots(); i++) {
            ItemStack stack = storage.getStackInSlot(i);
            if (stack.isEmpty()) {
                continue;
            }
            if (stack.getCount() == 1 && stack.getMaxStackSize() != 1) {
                ItemStack last = stack;
                ItemStack more = ItemHelper.extract(context.contraption.getStorage().getItems(),
                    other -> ItemHandlerHelper.canItemStacksStack(last, other),
                    ExtractionCountMode.UPTO, stack.getMaxStackSize() - 1, false);
                if (more.isEmpty()) {
                    continue;
                }
                more.grow(1);
                storage.setStackInSlot(i, more);
            }
            filled.add(i);
        }
        return filled.isEmpty() ? -1 : filled.get(context.world.rand.nextInt(filled.size()));
    }

    /** What vanilla behaviours read in place of a standing dispenser. */
    private static final class Source implements IBlockSource {

        private final World world;
        private final BlockPos pos;
        private final IBlockState state;
        private final TileEntityDispenser inventory = new TileEntityDispenser();

        private Source(World world, BlockPos pos, IBlockState state) {
            this.world = world;
            this.pos = pos;
            this.state = state;
        }

        @Override
        public World getWorld() {
            return this.world;
        }

        @Override
        public double getX() {
            return this.pos.getX() + 0.5;
        }

        @Override
        public double getY() {
            return this.pos.getY() + 0.5;
        }

        @Override
        public double getZ() {
            return this.pos.getZ() + 0.5;
        }

        @Override
        public BlockPos getBlockPos() {
            return this.pos;
        }

        @Override
        public IBlockState getBlockState() {
            return this.state;
        }

        @Override
        @SuppressWarnings("unchecked")
        public <T extends TileEntity> T getBlockTileEntity() {
            return (T) this.inventory;
        }
    }
}
